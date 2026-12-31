// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.plugins.dexcomg7

import app.aaps.core.interfaces.source.CgmReportedLifecycle

/**
 * The lifecycle of the sensor in use as the shared [CgmReportedLifecycle], for the sensor countdown
 * on the overview and the watch. `DexcomG7Staging.computeLifecycle` fills the reported fields: only
 * what the sensor said, never an assumed length.
 */
internal fun DexcomG7SensorLifecycle.toReported(): CgmReportedLifecycle = CgmReportedLifecycle(
    startedAtEpochMs = startedAtEpochMs,
    sessionLengthMs = sessionLengthMs,
    gracePeriodMs = gracePeriodMs,
    confirmedStartEpochMs = confirmedStartEpochMs,
)
