// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.plugins.sync.wear

import kotlin.test.Test
import kotlin.test.assertEquals

class LastGoodLoopRunTest {

    private val minute = 60_000L
    private val t0 = 1_000_000_000L

    @Test
    fun `before the first good run there is no time`() {
        val run = LastGoodLoopRun()
        assertEquals(LastGoodLoopRun.NONE, run.remember(enactedAt = 0L, ranAt = t0, nothingToChange = false))
    }

    @Test
    fun `a run that needed no change counts with its run time`() {
        val run = LastGoodLoopRun()
        assertEquals(t0, run.remember(enactedAt = 0L, ranAt = t0, nothingToChange = true))
    }

    @Test
    fun `a long stretch of no temp required keeps the time fresh`() {
        val run = LastGoodLoopRun()
        run.remember(enactedAt = t0, ranAt = t0, nothingToChange = false)
        // oref leaves the temp alone, run after run: each run is good, the age never grows past 5 minutes
        for (i in 1..6) {
            val ranAt = t0 + i * 5 * minute
            assertEquals(ranAt, run.remember(enactedAt = 0L, ranAt = ranAt, nothingToChange = true))
        }
    }

    @Test
    fun `a run in progress keeps the time of the run before`() {
        val run = LastGoodLoopRun()
        assertEquals(t0, run.remember(enactedAt = t0, ranAt = t0, nothingToChange = false))
        // The next run asked for a temp and waits for the pod: enact time 0
        assertEquals(t0, run.remember(enactedAt = 0L, ranAt = t0 + 5 * minute, nothingToChange = false))
        // Confirmed: the new time
        assertEquals(t0 + 5 * minute + 3_000L, run.remember(enactedAt = t0 + 5 * minute + 3_000L, ranAt = t0 + 5 * minute, nothingToChange = false))
    }

    @Test
    fun `runs whose change fails keep the old time so it ages`() {
        val run = LastGoodLoopRun()
        run.remember(enactedAt = t0, ranAt = t0, nothingToChange = false)
        for (i in 1..6) assertEquals(t0, run.remember(enactedAt = 0L, ranAt = t0 + i * 5 * minute, nothingToChange = false))
    }

    @Test
    fun `an older time never replaces a newer one`() {
        val run = LastGoodLoopRun()
        run.remember(enactedAt = t0 + 10 * minute, ranAt = t0 + 10 * minute, nothingToChange = false)
        assertEquals(t0 + 10 * minute, run.remember(enactedAt = t0, ranAt = t0, nothingToChange = true))
    }

    @Test
    fun `a zero run time does not count`() {
        val run = LastGoodLoopRun()
        assertEquals(LastGoodLoopRun.NONE, run.remember(enactedAt = 0L, ranAt = 0L, nothingToChange = true))
    }
}
