package com.huanchengfly.tieba.post.arch

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Pure-JVM fixture used to pin [BaseViewModel]'s lifecycle behavior.
 *
 * The rule replaces Android `Dispatchers.Main` before a ViewModel is constructed so
 * `viewModelScope` runs on a scheduler owned by the test. It deliberately does not
 * replace [BaseViewModel]'s internal `Dispatchers.IO`; that keeps coverage close to
 * the production pipeline.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelMainDispatcherRule(
    val scheduler: TestCoroutineScheduler = TestCoroutineScheduler(),
    val dispatcher: TestDispatcher = StandardTestDispatcher(scheduler),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

/**
 * Wait for work crossing from the controlled `viewModelScope` scheduler to the
 * production `Dispatchers.IO` segment without changing that production dispatcher.
 */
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
 * inside the flow rather than in the ViewModel constructor, preserving real upstream
 * emission semantics.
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

class FlowTestViewModel(seed: String = "construction-seed") :
    BaseViewModel<FlowTestIntent, FlowTestPartialChange, FlowTestState, FlowTestEvent>() {

    val producer = RecordingPartialChangeProducer()

    override fun createInitialState(): FlowTestState = FlowTestState(seed = "initial-state")

    override fun createPartialChangeProducer() = producer

    override fun dispatchEvent(partialChange: FlowTestPartialChange): FlowTestEvent? =
        when (partialChange) {
            is FlowTestPartialChange.Init -> null
            is FlowTestPartialChange.Replace ->
                FlowTestEvent.Replaced(partialChange.item)
                    .takeIf { partialChange.item == "event" }
        }
}
