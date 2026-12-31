// ============================================================================================
// PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
// Own file: keep upstream files to small hooks that call into here.
// ============================================================================================
package app.aaps.plugins.sync.wear

import app.aaps.core.interfaces.rx.weardata.EventData
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/**
 * The broadcast tests of upstream's `WearPluginTest`. The rest of that test is about upstream's
 * resend debounce, which the personal resend timing replaces (see `WearResendSchedule`), so the
 * file itself is not kept.
 */
class WearPluginBroadcastTest {

    private fun bg(dataset: Int) = EventData.SingleBg(dataset = dataset, timeStamp = 1_000L, sgvString = "110", sgv = 110.0, high = 180.0, low = 70.0)

    private fun status(dataset: Int) = EventData.Status(
        dataset = dataset, externalStatus = "st", iobSum = "1", iobDetail = "2", cob = "3", currentBasal = "4",
        battery = "5", rigBattery = "6", openApsStatus = 7L, bgi = "8", batteryLevel = 9,
        tempTarget = "t", tempTargetLevel = 1, reservoirString = "r", reservoir = 11.0, reservoirLevel = 0
    )

    @Test
    fun `the data of this client goes out with the number of this client`() {
        val sentBg = WearPlugin.payloadForBroadcast(bg(dataset = 0), client = 1) as EventData.SingleBg
        assertThat(sentBg.dataset).isEqualTo(1)
        assertThat(sentBg.sgvString).isEqualTo("110")

        val sentStatus = WearPlugin.payloadForBroadcast(status(dataset = 0), client = 2) as EventData.Status
        assertThat(sentStatus.dataset).isEqualTo(2)
        assertThat(sentStatus.iobSum).isEqualTo("1")
    }

    // Issue #5887: AAPSClient got the data of AAPSClient2 through the receiver and sent it out again as its own.
    // AAPS then showed the person of AAPSClient2 in the place of the person of AAPSClient on its watch.
    @Test
    fun `the data of another client does not go out again`() {
        assertThat(WearPlugin.payloadForBroadcast(bg(dataset = 2), client = 1)).isNull()
        assertThat(WearPlugin.payloadForBroadcast(status(dataset = 2), client = 1)).isNull()
        assertThat(WearPlugin.payloadForBroadcast(bg(dataset = 3), client = 1)).isNull()
    }

    @Test
    fun `the data of this client is not changed by the broadcast`() {
        val own = bg(dataset = 0)

        WearPlugin.payloadForBroadcast(own, client = 1)

        // The same object goes to the watch of this app, where it is the data of the first person
        assertThat(own.dataset).isEqualTo(0)
    }

    @Test
    fun `data without a dataset goes out as it is`() {
        val ping = EventData.ActionPing(1_000L)

        assertThat(WearPlugin.payloadForBroadcast(ping, client = 1)).isSameInstanceAs(ping)
    }
}
