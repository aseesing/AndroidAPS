<h1 align="center">AndroidAPS · personal edition</h1>

<p align="center">
  <b>Watch faces that wake up.</b> Rain, glitch bands and a beating heart when you raise your wrist.<br>
  A live preview of the watch face in AAPS on the phone. The Dexcom ONE+ / G7 read without xDrip+.<br>
  New versions of the watch app go from the phone to the watch with one button, no adb.
</p>

<table align="center">
<tr>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/cyberpunk_tech.gif" width="220" alt="Cyberpunk Tech: falling rain, a beating heart"><br><b>Cyberpunk Tech</b><br><sub>falling rain, a beating heart</sub></td>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/cyberpunk_weather.gif" width="220" alt="Cyberpunk Weather: glitch bands, the weather of your place"><br><b>Cyberpunk Weather</b><br><sub>glitch bands, the weather of your place</sub></td>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/cyberpunk_yellow.gif" width="220" alt="Cyberpunk Yellow: glitch bands, a low battery blinks"><br><b>Cyberpunk Yellow</b><br><sub>glitch bands, a low battery blinks</sub></td>
</tr>
<tr>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/wilds_weather.gif" width="220" alt="Wilds Weather: a beating heart, sun and weather"><br><b>Wilds Weather</b><br><sub>a beating heart, sun and weather</sub></td>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/grand_complication_day.gif" width="220" alt="Grand Complication Day: a dress watch, the real sun and moon over a horizon"><br><b>Grand Complication Day</b><br><sub>a dress watch, the real sun and moon</sub></td>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/grand_complication_night.gif" width="220" alt="Grand Complication Night: midnight blue and gold, a low battery hand blinks"><br><b>Grand Complication Night</b><br><sub>midnight blue and gold, a low battery blinks</sub></td>
</tr>
<tr>
<td></td>
<td align="center" width="33%"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/d2.gif" width="220" alt="D2: steel and glass, a big trend arrow, a graph of the whole day"><br><b>D2</b><br><sub>steel and glass, a big trend arrow</sub></td>
<td align="center" width="33%"><a href="https://github.com/aseesing/aaps-watchfaces/blob/main/docs/bg-reactor.md"><img src="https://raw.githubusercontent.com/aseesing/aaps-watchfaces/main/images/bg_reactor/wake_good_rising_slow.gif" width="220" alt="BG Reactor: a neon reactor in the colour of the glucose, moving with the trend"></a><br><b><a href="https://github.com/aseesing/aaps-watchfaces/blob/main/docs/bg-reactor.md">BG Reactor</a></b><br><sub>the colour of your glucose, moves with the trend</sub></td>
</tr>
<tr>
<td align="center" colspan="3"><sub>Each picture is drawn by the watch's own code, wake-up animation and all, by <code>ReadmeAnimationsTest</code> in <a href="https://github.com/aseesing/aaps-watchfaces">aaps-watchfaces</a>. The same code draws the live preview on the phone.</sub></td>
</tr>
</table>

A personal fork of [nightscout/AndroidAPS](https://github.com/nightscout/AndroidAPS), made for the
OnePlus Watch 2R and other round Wear OS watches.

## Features

| | Feature | What it does |
|---|---|---|
| 🎬 | **Wake-up animation** | Rain, glitch bands and a heart that beats at your heart rate, when you raise your wrist. A design builds it from layers and formulas: [the manual, with a live picture for every example](https://htmlpreview.github.io/?https://github.com/aseesing/AndroidAPS/blob/local/personal/docs/watchface-animation.html). |
| 📱 | **Live preview in AAPS** | The phone shows your watch face as it looks on the watch now, animation and all. |
| ⚙️ | **Watch face settings in AAPS** | Set up the watch face on the phone and see it at once. Changes on the watch come back. |
| 🌗 | **Day face and night face** | One face for the day, one for the night, with the weather, the sun and the moon. |
| 🎨 | **Eight designs** | Cyberpunk Tech, Weather and Yellow, Wilds Weather, the analog Grand Complication for day and night, D2 and [BG Reactor](https://github.com/aseesing/aaps-watchfaces/blob/main/docs/bg-reactor.md). |
| ⚛️ | **BG Reactor** | The whole face fades through the colour of your glucose, from red through green and blue to orange. On a wrist raise it moves up, down or round with the trend. It has neon digits, IOB and COB bars scaled to your own Max IOB and carb ratio, and complication pods that can show the date or the time. [Its page](https://github.com/aseesing/aaps-watchfaces/blob/main/docs/bg-reactor.md) shows it at different glucose values and trends. |
| 📈 | **Log time graph** | The last hour in detail and the whole day behind it, with the time ago along the graph. On every face with a graph. |
| 〰️ | **Glucose as a line** | A design can draw the glucose as a line instead of dots, with its own width and colour (`graphLineWidth`, `graphLineColor`). The Cyberpunk and Wilds faces do. |
| 🌙 | **The real sun and moon** | They rise and set over a horizon as in the sky, the moon in its real phase, worked out on the watch. The watch draws the moon from a NASA photo, lit and turned as you see it in your sky. |
| 🔋 | **Battery on the face** | Phone and watch battery side by side. A low one blinks. |
| 🪫 | **Longer watch battery** | Fewer redraws and fewer messages from the phone. |
| ⚡ | **Fast wake** | The watch face is there the moment you raise your wrist. |
| 🩸 | **Dexcom ONE+ / G7 without xDrip+** | AAPS reads the sensor itself, even straight to the watch. |
| 🚗 | **Glucose in the car** | AAPS says your glucose value over the car speakers. |
| 🚦 | **Status lights count down** | The sensor and pod lights show the time that is really left. |
| 📄 | **Logs to Downloads** | Save the logs without email. |
| ⌚ | **Update the watch from the phone** | The phone app carries the watch app. One button sends it to the watch, which installs it after you confirm. After the first install, no more debugging on the watch. |

> [!WARNING]
> **Not an official AAPS release.** Not reviewed by the AAPS team. AAPS doses insulin: use this
> only if you understand the code and the risk. This build follows upstream `dev41`, the
> development line of AAPS 4.1, not a release. The Dexcom G7 / ONE+ driver (pull request
> [#5761](https://github.com/nightscout/AndroidAPS/pull/5761), merged into `dev41`) and the Omnipod
> Dash driver come from there.

## Install

1. Build `local/personal`: first `:wear:assembleFullRelease` and sign it, then
   `:app:assembleFullRelease -PembedWearApk=<signed watch APK>` for the phone, which then carries the watch app.
2. Sign the phone app with the same key as the AAPS you have now, and install with `adb install -r`, so
   your data and settings stay. Install the watch app once with adb and allow it to install updates:
   `adb shell appops set info.nightscout.androidaps REQUEST_INSTALL_PACKAGES allow`. Later updates:
   AAPS → Wear → **Update watch app** → **Send to watch** (several minutes, keep the watch close), then
   confirm on the watch.
3. In AAPS, load a design zip as the day face, and another one as the night face if you like. The
   designs are in [aaps-watchfaces](https://github.com/aseesing/aaps-watchfaces) (folder `cwf-designs`).

## Version

Based on upstream `dev41` (AAPS 4.1 development) at `de07822c09` (2026-12-25), which holds AAPS 4.0.1 and the Dexcom G7 driver of pull request #5761; new `dev41` and release commits are merged in.

## Credits

The photo of the moon that the watch draws the moon from is by NASA's Scientific Visualization Studio
([Moon Phase and Libration, 2026](https://svs.gsfc.nasa.gov/5587)), public domain.
