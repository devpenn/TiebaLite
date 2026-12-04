package com.huanchengfly.tieba.post.arch

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Pure-JVM fixture used to pin [BaseViewModel]'s lifecycle behavior.
 *
 * The rule replaces Android `Dispatchers.Main` before a ViewModel is constructed and
 * keeps [BaseViewModel]'s internal `Dispatchers.IO`, so the production hot-flow bridge
 * is exercised without weakening it for test convenience.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelMainDispatcherRule(
    val scheduler: TestCoroutineScheduler = TestCoroutineScheduler(),
) : TestWatcher() {

    private val mainDispatcher = QueuedMainCoroutineDispatcher()

    override fun starting(description: Description) {
        Dispatchers.setMain(mainDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }

    /** Runs the constructor-side [BaseViewModel.send] task queued by the fixture. */
    fun runNextViewModelStartupTask() {
        mainDispatcher.runNextTask()
    }

    fun runQueuedViewModelTasks() {
        mainDispatcher.runAllTasks()
    }

    fun pendingViewModelTaskCount(): Int = mainDispatcher.pendingTaskCount()
}

/**
 * A queue-backed Main immediate dispatcher. Android Main work is serialized; this test
 * queue makes the constructor-side emission observable without exposing production state.
 */
private class QueuedMainCoroutineDispatcher : MainCoroutineDispatcher() {
    private val lock = Any()
    private val pendingTasks = ArrayDeque<Runnable>()

    override val immediate: MainCoroutineDispatcher
        get() = this

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = true

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        synchronized(lock) {
            pendingTasks.addLast(block)
        }
    }

    fun pendingTaskCount(): Int = synchronized(lock) {
        pendingTasks.size
    }

    fun runNextTask(): Boolean {
        val task = synchronized(lock) {
            pendingTasks.removeFirstOrNull()
        }
        task?.run()
        return task != null
    }

    fun runAllTasks() {
        while (runNextTask()) {
            // Tasks may dispatch continuations back to this queue while running.
        }
    }
}

/** Waits for work crossing the controlled Main queue to the production `Dispatchers.IO`. */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun TestCoroutineScheduler.awaitViewModelWork(
    timeoutMillis: Long = 5_000,
    condition: () -> Boolean,
) {
    val deadline = System.currentTimeMillis() + timeoutMillis
    while (!condition()) {
        advanceUntilIdle()
        if (condition()) return

        delay(10)
        check(System.currentTimeMillis() < deadline) {
            "ViewModel work did not settle within $timeoutMillis ms"
        }
    }
}

data class FlowTestState(
    val seed: String,
    val items: List<String> = emptyList(),
) : UiState

sealed interface FlowTestIntent : UiIntent {
    data class Init(val seed: String) : FlowTestIntent
    data class Replace(val item: String) : FlowTestIntent
}

sealed interface FlowTestPartialChange : PartialChange<FlowTestState> {
    data class Init(val seed: String) : FlowTestPartialChange {
        override fun reduce(oldState: FlowTestState): FlowTestState =
            oldState.copy(seed = seed)
    }

    data class Replace(val item: String) : FlowTestPartialChange {
        override fun reduce(oldState: FlowTestState): FlowTestState =
            if (item in oldState.items) {
                oldState
            } else {
                oldState.copy(items = oldState.items + item)
            }
    }
}

sealed interface FlowTestEvent : UiEvent {
    data class Replaced(val item: String) : FlowTestEvent
}

/**
 * Records the exact [Flow] handed to the producer by [BaseViewModel]. Recording happens
 * inside the flow rather than in the ViewModel constructor, preserving upstream semantics.
 */
class RecordingPartialChangeProducer :
    PartialChangeProducer<FlowTestIntent, FlowTestPartialChange, FlowTestState> {

    @Volatile
    private var capturedIntentFlow: Flow<FlowTestIntent>? = null

    val receivedIntents = ConcurrentLinkedQueue<FlowTestIntent>()
    val producedChanges = ConcurrentLinkedQueue<FlowTestPartialChange>()

    val intentFlow: Flow<FlowTestIntent>
        get() = requireNotNull(capturedIntentFlow) {
            "BaseViewModel has not initialized its partial change producer yet"
        }

    override fun toPartialChangeFlow(
        intentFlow: Flow<FlowTestIntent>,
    ): Flow<FlowTestPartialChange> {
        capturedIntentFlow = intentFlow
        return intentFlow
            .onEach(receivedIntents::add)
            .map { intent ->
                when (intent) {
                    is FlowTestIntent.Init -> FlowTestPartialChange.Init(intent.seed)
                    is FlowTestIntent.Replace -> FlowTestPartialChange.Replace(intent.item)
                }
            }
            .onEach(producedChanges::add)
    }
}

class FlowTestViewModel(
    seed: String = "construction-seed",
) : BaseViewModel<FlowTestIntent, FlowTestPartialChange, FlowTestState, FlowTestEvent>() {

    lateinit var producer: RecordingPartialChangeProducer

    init {
        send(FlowTestIntent.Init(seed))
    }

    override fun createInitialState(): FlowTestState = FlowTestState(seed = "initial-state")

    override fun createPartialChangeProducer() =
        RecordingPartialChangeProducer().also { producer = it }

    override fun dispatchEvent(partialChange: FlowTestPartialChange): FlowTestEvent? =
        when (partialChange) {
            is FlowTestPartialChange.Init -> null
            is FlowTestPartialChange.Replace ->
                FlowTestEvent.Replaced(partialChange.item)
                    .takeIf { partialChange.item == "event" }
        }
}

object BaseViewModelTestHooks {
    fun intentSubscriptionCount(viewModel: BaseViewModel<*, *, *, *>): Int {
        val field = BaseViewModel::class.java.getDeclaredField("_intentFlow")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val intentFlow = field.get(viewModel) as MutableSharedFlow<UiIntent>
        return intentFlow.subscriptionCount.value
    }
}

/**
 * `stateIn(Eagerly)` starts the upstream synchronously in the JVM test. Await its
 * subscription, then release the queued constructor-side send: this avoids racing
 * `Dispatchers.IO` while never subscribing to [BaseViewModel.uiState] in the test.
 */
suspend fun ViewModelMainDispatcherRule.startViewModelWithEagerUpstream(
    viewModel: BaseViewModel<*, *, *, *>,
) {
    check(pendingViewModelTaskCount() >= 1) {
        "ViewModel constructor did not queue its Init send"
    }
    scheduler.awaitViewModelWork {
        BaseViewModelTestHooks.intentSubscriptionCount(viewModel) >= 1
    }
    runNextViewModelStartupTask()
}
