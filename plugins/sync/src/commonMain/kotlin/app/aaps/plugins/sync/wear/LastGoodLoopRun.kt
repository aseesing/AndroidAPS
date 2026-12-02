// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.plugins.sync.wear

import app.aaps.core.data.model.RM
import app.aaps.core.interfaces.aps.Loop

/**
 * The time of the last loop run that worked, kept across loop runs, for the watch
 * (`EventData.Status.openApsStatus`).
 *
 * A loop run worked when:
 * - it needed no change: oref said "no temp required" (the running temp, or the profile basal, is close
 *   to what it wants). Nothing goes to the pump, so the run has no enact time. Its run time counts.
 * - it asked for a temp basal and the pump confirmed it. Its enact time counts.
 *
 * A run that asked for a change that is not done (still waiting for the pump, failed, or skipped) does
 * not move the time. A run while the loop is paused or disabled does not move it either. So a loop that
 * stops working is still seen: its age grows and the watch warns once it is old.
 *
 * Upstream sends the enact time of the last run only. That is 0 for every run that needed no change, so
 * the watch got "no time" ("LOOP --"). Keeping the newest enact time alone was not enough: with no temp
 * needed for 15 minutes or more, the watch showed an old loop while the loop was fine.
 *
 * Read and written from the one coroutine that sends the status to the watch.
 */
class LastGoodLoopRun {

    private var newest = NONE

    /**
     * Takes the loop's last run and the running mode now, and gives the time of the newest run that
     * worked, or [NONE] when there was none since the app started.
     */
    fun remember(lastRun: Loop.LastRun?, mode: RM.Mode): Long {
        if (lastRun == null) return newest
        // The test isChangeRequested makes in closed loop. Not isChangeRequested itself: it asks the
        // constraints, and on a dev build SafetyPlugin posts a notification for each ask. In open loop it
        // also drops small changes; such a run is not counted here, so in open loop the age can grow.
        val result = lastRun.constraintsProcessed
        val nothingToChange = mode.isLoopRunning() && result != null && !result.isTempBasalRequested && !result.isBolusRequested
        return remember(enactedAt = lastRun.lastTBREnact, ranAt = lastRun.lastAPSRun, nothingToChange = nothingToChange)
    }

    /**
     * [enactedAt]: when the temp basal of the run was confirmed (0: nothing enacted, or not yet).
     * [ranAt]: when the run calculated its result. It counts only when [nothingToChange].
     */
    fun remember(enactedAt: Long, ranAt: Long, nothingToChange: Boolean): Long {
        // Only a real time: 0 would read as a loop run in 1970
        if (enactedAt > 0L && enactedAt > newest) newest = enactedAt
        if (nothingToChange && ranAt > 0L && ranAt > newest) newest = ranAt
        return newest
    }

    companion object {

        /** No good run seen: what the watch reads as "no loop time". */
        const val NONE = -1L
    }
}
