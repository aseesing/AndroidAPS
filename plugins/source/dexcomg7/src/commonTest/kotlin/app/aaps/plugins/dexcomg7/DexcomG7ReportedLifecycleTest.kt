// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.plugins.dexcomg7

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The reported session in the lifecycle, for the countdown on the overview and the watch. */
class DexcomG7ReportedLifecycleTest {

    private val now = 1_000_000_000_000L
    private val hour = 60L * 60L * 1000L

    @Test
    fun theLifecycleCarriesTheLengthTheSensorReportedAndItsGracePeriod() {
        val fifteenDays = 15L * 24L * hour + 12L * hour
        val lc = DexcomG7Staging.computeLifecycle(now - hour, now, fifteenDays)!!
        assertEquals(fifteenDays, lc.sessionLengthMs)
        assertEquals(DexcomG7Staging.SENSOR_GRACE_MS, lc.gracePeriodMs)
    }

    @Test
    fun theLifecycleCarriesNoLengthWhenTheSensorDidNotReportOne() {
        val lc = DexcomG7Staging.computeLifecycle(now - hour, now, null)!!
        assertNull(lc.sessionLengthMs)
        assertNull(lc.gracePeriodMs)
    }

    @Test
    fun theStartIsConfirmedOnlyWhenTheStoreSaysItIsSettled() {
        val start = now - hour
        assertEquals(start, DexcomG7Staging.computeLifecycle(start, now, startConfirmed = true)!!.confirmedStartEpochMs)
        assertNull(DexcomG7Staging.computeLifecycle(start, now)!!.confirmedStartEpochMs)
    }

    @Test
    fun theReportedLifecycleIsTheSameSession() {
        val start = now - hour
        val lc = DexcomG7Staging.computeLifecycle(start, now, 252L * hour, startConfirmed = true)!!
        val reported = lc.toReported()
        assertEquals(start, reported.startedAtEpochMs)
        assertEquals(252L * hour, reported.sessionLengthMs)
        assertEquals(DexcomG7Staging.SENSOR_GRACE_MS, reported.gracePeriodMs)
        assertEquals(start, reported.confirmedStartEpochMs)
    }
}
