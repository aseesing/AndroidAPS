// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.core.interfaces.source

/**
 * The session of the sensor in use as its glucose source read it from the sensor itself. Times are
 * in ms. A field is null when the source does not know it. [CgmReportedSession] makes a countdown
 * from it.
 *
 * @property startedAtEpochMs the start of the session the source works with. It can be the time
 *   AAPS connected to the sensor or started it, so it is not always the real start.
 * @property sessionLengthMs the whole session as the sensor reported it, grace period included (a
 *   Dexcom ONE+ / G7 says 10.5 days, or 15.5 days for a 15 day G7). Null when the sensor did not
 *   report it: the source must not put a length here that it only assumes.
 * @property gracePeriodMs the last part of [sessionLengthMs] that is the grace period (12 hours for
 *   a Dexcom ONE+ / G7). Null together with [sessionLengthMs], or when the source does not know it.
 * @property confirmedStartEpochMs the session start when the source is sure of it: the sensor
 *   reported it, or the user set it by hand. Null when [startedAtEpochMs] is only the time AAPS
 *   connected to the sensor or started it.
 */
data class CgmReportedLifecycle(
    val startedAtEpochMs: Long?,
    val sessionLengthMs: Long?,
    val gracePeriodMs: Long?,
    val confirmedStartEpochMs: Long?,
)

/**
 * A glucose source that reads the session from its own sensor. Upstream has no shared interface for
 * this (it keeps the lifecycle inside the Dexcom plugin), so the plugin implements this one.
 */
interface CgmReportedLifecycleSource {

    /** The session of the sensor in use, or null when the source does not know its start. */
    val reportedLifecycle: CgmReportedLifecycle?
}
