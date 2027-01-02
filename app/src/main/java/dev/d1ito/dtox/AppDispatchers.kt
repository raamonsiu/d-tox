package dev.d1ito.dtox

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Coroutine dispatchers used by the app, injected so tests can replace them.
 *
 * @property io blocking file and stream work.
 * @property computation CPU-bound work such as pagination.
 * @property main UI state updates, e.g. in ViewModels.
 */
data class AppDispatchers(
    val io: CoroutineDispatcher,
    val computation: CoroutineDispatcher,
    val main: CoroutineDispatcher,
) {
    /**
     * @return a scope of its own for the state of one screen; its owner cancels it. One failed
     *   coroutine does not stop the others.
     */
    fun newMainScope(): CoroutineScope = CoroutineScope(SupervisorJob() + main)

    companion object {
        /** The production dispatchers. */
        val Production =
            AppDispatchers(
                io = Dispatchers.IO,
                computation = Dispatchers.Default,
                main = Dispatchers.Main.immediate,
            )
    }
}
