package com.sporttracker.app.feature.workout.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerStateHolderTest {

    @Test
    fun `start and tick count down using elapsedRealtime and finish at zero`() {
        val holder = RestTimerStateHolder()

        holder.start(
            durationSeconds = 60,
            elapsedRealtimeMs = 10_000L,
            exerciseName = "Жим лёжа",
            setInfo = "Подход 1 из 3",
        )
        assertTrue(holder.state.value.isRunning)
        assertFalse(holder.state.value.isFinished)
        assertEquals(60, holder.state.value.remainingSeconds)
        assertEquals(70_000L, holder.state.value.endElapsedRealtimeMs)

        // 15.2s elapsed -> 44.8s remaining -> ceiling = 45s
        val finishedMidway = holder.tick(elapsedRealtimeMs = 25_200L)
        assertFalse(finishedMidway)
        assertEquals(45, holder.state.value.remainingSeconds)
        assertTrue(holder.state.value.isRunning)

        // Exactly at end -> finished
        val finishedAtEnd = holder.tick(elapsedRealtimeMs = 70_000L)
        assertTrue(finishedAtEnd)
        assertFalse(holder.state.value.isRunning)
        assertTrue(holder.state.value.isFinished)
        assertEquals(0, holder.state.value.remainingSeconds)
    }

    @Test
    fun `addSeconds extends end time and remainingSeconds`() {
        val holder = RestTimerStateHolder()
        holder.start(durationSeconds = 30, elapsedRealtimeMs = 1_000L)

        holder.tick(elapsedRealtimeMs = 11_000L)
        assertEquals(20, holder.state.value.remainingSeconds)

        holder.addSeconds(extraSeconds = 15, elapsedRealtimeMs = 11_000L)
        assertEquals(45, holder.state.value.totalSeconds)
        assertEquals(35, holder.state.value.remainingSeconds)
        assertEquals(46_000L, holder.state.value.endElapsedRealtimeMs)
    }

    @Test
    fun `skip resets timer state to idle`() {
        val holder = RestTimerStateHolder()
        holder.start(durationSeconds = 90, elapsedRealtimeMs = 5_000L)

        holder.skip()

        assertFalse(holder.state.value.isRunning)
        assertFalse(holder.state.value.isFinished)
        assertEquals(0, holder.state.value.remainingSeconds)
        assertEquals(0, holder.state.value.totalSeconds)
    }
}
