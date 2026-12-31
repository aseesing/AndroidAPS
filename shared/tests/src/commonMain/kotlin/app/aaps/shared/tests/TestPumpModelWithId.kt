// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.shared.tests

import app.aaps.core.data.pump.defs.PumpModel
import app.aaps.core.data.pump.defs.PumpModelId

/**
 * A test pump with the model id [name], as the driver of that pump defines it (for example
 * "OMNIPOD_DASH"). Upstream moved the driver pumps out of `PumpType`, and a shared module cannot
 * reach the driver modules. The limits are those of [TestPatchPump].
 */
fun testPumpModelWithId(name: String): PumpModel = object : PumpModel by TestPatchPump {
    override val id = PumpModelId(name)
}
