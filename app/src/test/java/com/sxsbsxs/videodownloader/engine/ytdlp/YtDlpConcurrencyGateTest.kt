package com.sxsbsxs.videodownloader.engine.ytdlp

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class YtDlpConcurrencyGateTest {
    @Test
    fun supportsConfiguredTenConcurrentTasks() = runBlocking {
        val active = AtomicInteger(0)
        val peak = AtomicInteger(0)
        val release = CompletableDeferred<Unit>()
        val tenStarted = CompletableDeferred<Unit>()
        val jobs = (1..12).map {
            async {
                YtDlpConcurrencyGate.withPermit(10) {
                    val current = active.incrementAndGet()
                    peak.updateAndGet { old -> maxOf(old, current) }
                    if (current == 10) tenStarted.complete(Unit)
                    try {
                        release.await()
                    } finally {
                        active.decrementAndGet()
                    }
                }
            }
        }
        tenStarted.await()
        assertEquals(10, peak.get())
        release.complete(Unit)
        jobs.forEach { it.await() }
        assertEquals(10, peak.get())
    }

    @Test
    fun neverExceedsConfiguredConcurrency() = runBlocking {
        val active = AtomicInteger(0)
        val peak = AtomicInteger(0)
        val release = CompletableDeferred<Unit>()

        val jobs = (1..6).map {
            async {
                YtDlpConcurrencyGate.withPermit(2) {
                    val current = active.incrementAndGet()
                    peak.updateAndGet { old -> maxOf(old, current) }
                    try {
                        release.await()
                    } finally {
                        active.decrementAndGet()
                    }
                }
            }
        }

        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()
        release.complete(Unit)
        jobs.forEach { it.await() }
        assertEquals(2, peak.get())
    }
}
