package com.ochedarts.app

import com.ochedarts.app.ui.screens.match.MatchUiState
import com.ochedarts.app.ui.screens.match.saveMatchChange
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MatchSaveTest {
    private val ui = MutableStateFlow(MatchUiState(inputBuffer = "40"))

    @Test
    fun completionWaitsForWriteAndRejectsDuplicateSubmission() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val committed = CompletableDeferred<Unit>()
        val job = launch {
            ui.saveMatchChange({
                started.complete(Unit)
                committed.await()
            }) {
                MatchUiState(matchCompletedId = 7)
            }
        }
        started.await()
        assertTrue(ui.value.isSaving)
        assertNull(ui.value.matchCompletedId)
        ui.saveMatchChange({ fail("Duplicate write") }) { error("Duplicate completion") }
        committed.complete(Unit)
        job.join()
        assertEquals(7L, ui.value.matchCompletedId)
        assertFalse(ui.value.isSaving)
    }

    @Test
    fun failedWriteRetainsInputAndAllowsRetry() = runBlocking {
        ui.saveMatchChange({ error("Write failed") }) { error("Unexpected completion") }
        assertTrue(ui.value.bannerIsError)
        assertEquals("40", ui.value.inputBuffer)
        assertFalse(ui.value.isSaving)
        ui.saveMatchChange({}) { MatchUiState(matchCompletedId = 7) }
        assertEquals(7L, ui.value.matchCompletedId)
    }

    @Test
    fun cancellationRestoresInputWithoutReportingAWriteFailure() = runBlocking {
        val before = ui.value
        val started = CompletableDeferred<Unit>()
        val job = launch {
            ui.saveMatchChange({
                started.complete(Unit)
                awaitCancellation()
            }) { error("Cancelled save completed") }
        }
        started.await()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertEquals(before, ui.value)
    }
}
