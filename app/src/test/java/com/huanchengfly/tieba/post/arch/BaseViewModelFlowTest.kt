package com.huanchengfly.tieba.post.arch

import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelFlowTest {

    @get:Rule
    val mainDispatcherRule = ViewModelMainDispatcherRule()

    private val scheduler
        get() = mainDispatcherRule.scheduler

    @Test
    fun `constructor init intent is preserved by eager sharing without test subscription`() =
        runBlocking {
            val viewModel = FlowTestViewModel(seed = "construction-seed")

            // The test never subscribes to uiState before the constructor-side send.
            // Eager sharing is the only upstream collector; reaching this business state
            // proves the construction intent was retained rather than dropped.
            mainDispatcherRule.startViewModelWithEagerUpstream(viewModel)
            scheduler.awaitViewModelWork {
                mainDispatcherRule.runQueuedViewModelTasks()
                viewModel.producer.receivedIntents.size == 1 &&
                    viewModel.uiState.value.seed == "construction-seed"
            }

            assertEquals(
                listOf(FlowTestIntent.Init(seed = "construction-seed")),
                viewModel.producer.receivedIntents.toList(),
            )
            assertEquals(
                FlowTestState(seed = "construction-seed", items = emptyList()),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `intent flows through partial change producer reduce and state`() = runBlocking {
        val viewModel = FlowTestViewModel(seed = "business-path")
        mainDispatcherRule.startViewModelWithEagerUpstream(viewModel)
        scheduler.awaitViewModelWork {
            mainDispatcherRule.runQueuedViewModelTasks()
            viewModel.uiState.value.seed == "business-path"
        }

        viewModel.send(FlowTestIntent.Replace(item = "first-item"))
        scheduler.awaitViewModelWork {
            mainDispatcherRule.runQueuedViewModelTasks()
            viewModel.uiState.value == FlowTestState(
                seed = "business-path",
                items = listOf("first-item"),
            )
        }

        assertEquals(
            listOf(
                FlowTestIntent.Init(seed = "business-path"),
                FlowTestIntent.Replace(item = "first-item"),
            ),
            viewModel.producer.receivedIntents.toList(),
        )
        assertEquals(
            listOf(
                FlowTestPartialChange.Init(seed = "business-path"),
                FlowTestPartialChange.Replace(item = "first-item"),
            ),
            viewModel.producer.producedChanges.toList(),
        )
        assertEquals(
            FlowTestState(seed = "business-path", items = listOf("first-item")),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `identical resulting state is deduplicated and different state updates`() =
        runBlocking {
            val viewModel = FlowTestViewModel(seed = "dedupe")
            mainDispatcherRule.startViewModelWithEagerUpstream(viewModel)
            scheduler.awaitViewModelWork {
                mainDispatcherRule.runQueuedViewModelTasks()
                viewModel.uiState.value.seed == "dedupe"
            }

            val observedStates = mutableListOf<FlowTestState>()
            val stateCollector = launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.uiState.collect(observedStates::add)
            }

            try {
                viewModel.send(FlowTestIntent.Replace(item = "one"))
                scheduler.awaitViewModelWork {
                    mainDispatcherRule.runQueuedViewModelTasks()
                    observedStates.lastOrNull() == FlowTestState(
                        seed = "dedupe",
                        items = listOf("one"),
                    )
                }

                viewModel.send(FlowTestIntent.Replace(item = "one"))
                scheduler.awaitViewModelWork {
                    mainDispatcherRule.runQueuedViewModelTasks()
                    viewModel.producer.producedChanges.size >= 3
                }

                // Both partial changes were processed, but the second reducer result
                // equals the current StateFlow value and must be deduplicated.
                assertEquals(
                    listOf(
                        FlowTestState(seed = "dedupe", items = emptyList()),
                        FlowTestState(seed = "dedupe", items = listOf("one")),
                    ),
                    observedStates,
                )

                viewModel.send(FlowTestIntent.Replace(item = "two"))
                scheduler.awaitViewModelWork {
                    mainDispatcherRule.runQueuedViewModelTasks()
                    observedStates.lastOrNull() == FlowTestState(
                        seed = "dedupe",
                        items = listOf("one", "two"),
                    )
                }

                assertEquals(
                    listOf(
                        FlowTestState(seed = "dedupe", items = emptyList()),
                        FlowTestState(seed = "dedupe", items = listOf("one")),
                        FlowTestState(seed = "dedupe", items = listOf("one", "two")),
                    ),
                    observedStates,
                )
            } finally {
                stateCollector.cancel()
            }
        }

    @Test
    fun `non-null dispatched event is observed and null event is not emitted`() =
        runBlocking {
            val viewModel = FlowTestViewModel(seed = "events")
            mainDispatcherRule.startViewModelWithEagerUpstream(viewModel)
            scheduler.awaitViewModelWork {
                mainDispatcherRule.runQueuedViewModelTasks()
                viewModel.uiState.value.seed == "events"
            }

            val observedEvents = ConcurrentLinkedQueue<FlowTestEvent>()
            val eventCollector = launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.uiEventFlow
                    .filterIsInstance<FlowTestEvent>()
                    .collect(observedEvents::add)
            }

            try {
                // A subscriber exists only for this intent; otherwise the zero-buffer
                // event emit would suspend the state pipeline and prove nothing.
                viewModel.send(FlowTestIntent.Replace(item = "event"))
                scheduler.awaitViewModelWork {
                    mainDispatcherRule.runQueuedViewModelTasks()
                    observedEvents.toList() == listOf(FlowTestEvent.Replaced(item = "event"))
                }

                viewModel.send(FlowTestIntent.Replace(item = "quiet"))
                scheduler.awaitViewModelWork {
                    mainDispatcherRule.runQueuedViewModelTasks()
                    viewModel.uiState.value == FlowTestState(
                        seed = "events",
                        items = listOf("event", "quiet"),
                    )
                }

                assertEquals(
                    listOf(FlowTestEvent.Replaced(item = "event")),
                    observedEvents.toList(),
                )
            } finally {
                eventCollector.cancel()
            }
        }

    @Test
    fun `intent source keeps replay zero after an earlier constructor emission`() =
        runBlocking {
            val viewModel = FlowTestViewModel(seed = "replay-zero")
            mainDispatcherRule.startViewModelWithEagerUpstream(viewModel)

            scheduler.awaitViewModelWork {
                viewModel.producer.receivedIntents.size == 1
            }

            assertEquals(
                listOf(FlowTestIntent.Init(seed = "replay-zero")),
                viewModel.producer.receivedIntents.toList(),
            )

            val lateIntents = ConcurrentLinkedQueue<FlowTestIntent>()
            val lateCollector = launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.producer.intentFlow.collect(lateIntents::add)
            }

            try {
                viewModel.send(FlowTestIntent.Replace(item = "after-replay"))
                scheduler.awaitViewModelWork {
                    mainDispatcherRule.runQueuedViewModelTasks()
                    lateIntents.toList() == listOf(
                        FlowTestIntent.Replace(item = "after-replay"),
                    )
                }

                assertEquals(
                    listOf(
                        FlowTestIntent.Init(seed = "replay-zero"),
                        FlowTestIntent.Replace(item = "after-replay"),
                    ),
                    viewModel.producer.receivedIntents.toList(),
                )
                assertEquals(
                    listOf(FlowTestIntent.Replace(item = "after-replay")),
                    lateIntents.toList(),
                )
                assertEquals(
                    FlowTestState(seed = "replay-zero", items = listOf("after-replay")),
                    viewModel.uiState.value,
                )
            } finally {
                lateCollector.cancel()
            }
        }
}
