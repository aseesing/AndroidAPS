<!-- ============================================================================================
     PERSONAL PATCH - not part of upstream AAPS (branch local/personal, see .github/README.md).
     Own file: keep upstream files to small hooks that call into here.
     ============================================================================================ -->
# Keeping local/personal up to date with upstream

Moved here from `.github/README.md`, which is now kept short. Read this before merging a new upstream
version into `local/personal`. Keep the "Base" part current after each merge; the README itself only
has one sentence about the base.

## Base and branches

The changes 1 to 8 are made on top of upstream **4.0.0** (`master` at `f77abd9b82`). Merged since:
upstream **4.0.1** (`master` at `9c8787bc00`, 2026-11-30), upstream **4.0.2** (`master` at `0ea8a1a175`,
2026-12-30) and the Dexcom G7 / ONE+ driver.

The driver first came from pull request #5431 (built on upstream `dev`). That pull request was closed
on 2026-12-14 and replaced by pull request #5761 ("Dexcom native", built on upstream `dev41`). On
2026-12-17 `local/personal` switched to #5761 at `0b2275fce1` (2026-12-17). That merge used the old
#5431 head `9540936c90` as its base, so the old driver went out and the new one came in. It also
brought upstream `dev41` (4.1 development). So the base of `local/personal` is upstream `dev41`, not
4.0.1. Later changes are made on top of that.

On 2026-12-17 upstream merged #5761 into `dev41`. Since 2026-12-25 (user decision) `local/personal`
follows upstream `dev41` itself, together with upstream `master` for releases. The merge of `dev41`
at `de07822c09` (2026-12-25) brought a large rework of the Omnipod Dash driver (shared code with
Omnipod 5, Kotlin Multiplatform, no Bluetooth bonding). Last merged: `dev41` at `3ece869ecb`
(2026-12-31) and `master` 4.0.2 at `0ea8a1a175` (2026-12-30). In that `dev41` the drivers define
their own pump models (`PumpModelId`, no longer `PumpType`) and the Dexcom plugin keeps its sensor
lifecycle to itself, so the sensor countdown reads our own `CgmReportedLifecycleSource`.

Upstream `dev41` calls itself `4.1.0-dev-a`. AAPS sees the `-dev` and then turns the closed loop off
unless engineering mode is on. This fork sets the version to the newest upstream release, now **`4.0.2`**,
so the closed loop works as before.

| Branch | What it holds |
|---|---|
| `local/personal` | **The branch to build.** All changes below, merged. |
| `local/wear-battery` | Less battery use on the watch, fewer messages from the phone |
| `local/wear-hr-steps-design` | Heart rate and steps on the watch face (its design *AAPS HR Steps* was removed later) |
| `local/wear-wake-animation` | Wake-up animation, design *AAPS Tech* (now *Cyberpunk*), and later design updates |
| `local/wear-day-night` | Day and weather looks, sun and moon on the edge |
| `local/wear-day-night-faces` | A day face and a night face, chosen in AAPS; the four Cyberpunk and Wilds designs |
| `local/status-and-logs` | Phone: status lights count down to the real end, save logs to Downloads |
| `local/wear-fast-wake` | Fast first frame after a wake, and the header that marks our own files |
| `local/wear-phone-battery` | Phone and watch battery icons on the Cyberpunk and Wilds designs, blinking when low |
| `local/wear-live-preview` | Phone: live preview of the Custom watch face, its settings set on the phone and synced with the watch |
| `local/wear-grand-complication` | The analog *Grand Complication* designs (day and night, Bodoni Moda), the real sun and moon (`sun_cycle`, `moon_cycle`); *AAPS HR Steps* removed |
| `local/wear-preview-slots` | Phone: the live preview draws the complication slots where the watch's system draws them. A slot shows the default of the watch (the watch's own heart rate and steps as stand-ins in slots 1 and 2, COB in 3, IOB in 4) or a source the caller chooses (`CwfPreviewRenderer.slotSources`, used by the face editor) |
| `local/wear-loop-time` | Phone: the loop time sent to the watch is kept across loop runs, so the face does not show "LOOP --" while a run waits for the pump |
| `local/wear-design-import` | Phone: a button in the list of watch face designs imports zips from Google Drive (file picker) into AAPS/export, replacing the old ones |
| `local/wear-log-graph` | The glucose graph of every watch face on a log time scale: a whole day, the last minutes in detail, lines and labels for 1, 3, 6 and 12 hours ago; a watch setting, also in AAPS; the phone then sends a day of history, thinned further back |
| `local/wear-d2` | The digital design *D2* (glucose and trend scales, three complications, weather, sunrise and sunset, sensor and pump time left, a BG graph); a main and a second colour, chosen on the watch or in AAPS; the phone offers every setting of the watch face menu by itself; the wake-up animation can swing hands, shake hands, draw a view in and slide a light over the face; a picture in the seconds that turns each second, drawn smaller with 12 hours; sensor and pump time left up to 4 days on a log scale; raised steel strips with pins and screws between the panels; the wake-up animation can also slide a view (the month mark); a cut-down font (D2 Text) |
| `local/watch-app-update` | The phone updates the watch app over the Wear OS connection, no adb on the watch: build the phone with `-PembedWearApk=<signed watch APK>`. Made upstream-ready on `origin/master`, without our other changes, for a pull request |
| `local/wear-graph-top-labels` | The time labels of the log graph go on its top edge when the round screen cuts its bottom edge; the graph of the Cyberpunk and Wilds designs sits higher |
| `local/wear-glucose-line` | A design can draw the glucose of the graph as a line, with its own width and colour (`GlucoseLine`); the Cyberpunk and Wilds designs do |
| `local/wear-anim-layers` | One generic wake-up animation engine: a design's `animation.layers` are pictures, shapes or views whose properties are safe math formulas (copies, strips, points, masks, still layers after the wake); the old effects (rain, glitch, pulse, blink, sweep, slide, wobble, trace, glint) are short forms of it. All designs and their generators moved out to [aaps-watchfaces](https://github.com/aseesing/aaps-watchfaces) |
| `local/wear-preview-line-spacing` | The phone preview places text lines as the watch does: the watch app targets Android 11, where a one-line text starts at the top of the font box, so each text view in the preview gets fallback line spacing off for one line and on for more (`WatchLineSpacing`) |
| `local/wear-design-manage` | Phone: a delete button for each design in the list of watch face designs; a loading indicator while a new face goes to the watch; the watch face settings button on the night face card too |
| `local/wear-start-after-unlock` | The watch app waits for the unlock of the watch before it starts: Android may start it earlier after a boot, and it then crashed again and again until the unlock |
| `local/wear-log-download` | Phone: a "Download watch log" page on the Wear screen saves the log of the watch app as a zip in Downloads, over Wi-Fi (all files) or Bluetooth (the newest 10); it reuses the Wi-Fi path of the watch app update |
| `local/wear-anim-generic` | Watch: one generic layer engine for the wake-up animation and the drawing of the personal designs. A layer is an image, a named app picture (`@moon`), a shape or a view, with formulas for every number; the old effects (rain, glitch, pulse and so on) are built-in templates; day and weather looks are one list of `looks`. Old design keys are still read (`LegacyDesign`). What is left is in `ANIMATION_TODO.md` |
| `local/wear-anim-manual` | The manual of the layer engine for people who write designs: `docs/watchface-animation.html`, one page with a live picture for every example, linked from `.github/README.md`. A change to the engine's logic changes this page in the same commit |
| `local/wear-anim-manual-edit` | The JSON of every example in the manual of the layer engine can be changed in the page: the picture follows the typing, a broken text keeps the last good picture and shows the error under it, and a Reset button brings the text of the page back |
| `local/wear-anim-no-old-keys` | Watch: the old design keys (`rain`, `dayLook`, `orbit`, `moonLight` and so on) are no longer read. The zips of `aaps-watchfaces` from 2026-11-19 on are written in the new form; an older zip must be sent to the watch again |
| `local/wear-no-builtin-templates` | Watch: the app has no built-in templates and no formula functions `f32`, `settle` and `pulse`; a design brings every template it uses in `animation.templates`. The manual has the nine old templates as examples to copy. Built on `local/wear-anim-no-old-keys`. A zip of `aaps-watchfaces` made before branch `no-builtin-templates` there loses its effects until it is sent again |
| `local/wear-moon-template` | Watch: the moon is no longer drawn by its own code. A design builds it from plain layers (the photo `@moon`, four circles) with a template it brings itself; the manual has that template to copy (chapter 13) and the design repo embeds it. New values `moon_lit`, `moon_limb` and `moon_north`; `@moon` is only the plain photo. New generic keys: a layer `group` with the blends `erase` and `inside`, and a template as the picture of a view (`"image": {"use": "moon"}`). The old pixel shading (`MoonPicture`) is deleted. Not merged yet |
| `local/watch-update-receiver` | Watch: the receiver of the watch app update has its injection entry again (it was lost on 2026-11-18, so the watch crashed and never asked to install an update), and a test guards the entries of receivers |
| `local/wear-value-keys` | Value keys for IOB (`iob`, `iob_bolus`, `iob_basal`), COB (`cob`), the basal rate (`basalRate`), BGI (`bgi`), each also with `_Ext1` and `_Ext2`, and the heart rate (`heart_rate`) and steps (`steps`) of the watch, for `v_` in formulas and looks and for `dynData`. The phone sends IOB, basal rate and BGI as numbers at the end of `EventData.Status` (`StatusNumbers`) |
| `local/wear-design-options` | A design can declare up to 4 options (`options`, 2 to 8 choices each) that the wearer picks on the watch or the phone; the design reads them as `v_opt_<name>`. Fixed keys `cwf_option_1` to `4`, so no sync change per design |
| `local/wear-text-layers` | Text layers of the layer engine (`"text"`: a formula that gives a text, drawn at its exact place, in a font of the zip), texts in formulas (`'a' & b`, spreadsheet style text functions, `clock()`, `date()`, `glucose()`), and own functions of a design (`functions`). A text is worked out again only when a value it reads changed |
| `local/wear-pulse-heart-rate` | The AAPS heart rate and steps complications are gone (the watch's own health complications do this better, also in Watch Face Format faces). The watch asks Health Services for the heart rate only while the design uses `bpm`; a notification asks for the permission. Slots 1 to 4 default to the watch's own heart rate and steps (system sources) and to COB and IOB, as on a Watch Face Format face (`CustomSlotDefaults.kt`); the value keys `heart_rate` and `steps` are gone |
| `local/wear-options-and-limits` | A design can offer up to 8 options (keys `cwf_option_1` to `8`). New value keys for scales, also with `_Ext1` and `_Ext2`: `ic` (carb ratio now, g/U), `isf` (mg/dl per U), `max_iob` (the max IOB setting of the active APS, U) and `max_carbs` (g). The phone sends them at the end of `EventData.Status` (`WearRatiosAndLimits`); unknown or 0 is missing on the watch |

`master` of this fork is a plain copy of upstream `master`.

## Tests

All changes have JVM / Robolectric tests in the `wear`, `plugins/sync` and `ui` modules. The designs
live in their own repository, `aaps-watchfaces`, beside AAPS. It includes AAPS as a composite build,
and its tests (`CwfTechDesignTest`, `CwfGrandDayDesignTest`, ...) build the design zips with the
real watch face code (`:wear:cwfrender`). These tests check, for example, that no text is cut off, that all values in the table line up, that
the rain does not make the table hard to read, and that the glucose hand points at the value.

## Updating to a new upstream version

The version check of AAPS is not changed, so the app still tells you when a new AAPS version is
out. The changes are kept small so they can be moved to a new version: mostly new files, small
hooks in existing files, and their own strings file. Our own files start with a
`PERSONAL PATCH` header; newer hooks in upstream files are marked with a `// PERSONAL PATCH`
comment.

`local/personal` holds a merge of upstream `dev41`. A rebase onto a new `master` would have to move
all those `dev41` commits too, so **merge** instead:

1. Fetch upstream: `git fetch origin` (`origin` is nightscout/AndroidAPS).
2. Merge `origin/dev41` into `local/personal`, then `origin/master` when it has a new release. Solve
   conflicts where git stops. Keep `appVersion` in `buildSrc/src/main/kotlin/Versions.kt` without
   `-dev`, or AAPS turns the closed loop off.
3. Run the `wear`, `plugins/sync`, `plugins/source` and `ui` tests, build, and push with a normal
   `git push` (a merge does not rewrite commits).
4. Change the base in "Base and branches" above, and the one "Version" sentence at the end of `.github/README.md`.

Before the driver, the branches were moved with
`git rebase --rebase-merges --onto <new master> f77abd9b82 local/personal`, and the `local/wear-*`
branches were pointed at their moved commits.
