package app.aaps.wear.watchfaces

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.FontRes
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withRotation
import androidx.core.view.forEach
import androidx.core.view.isVisible
import androidx.viewbinding.ViewBinding
import androidx.wear.watchface.ComplicationSlot
import androidx.wear.watchface.ComplicationSlotsManager
import androidx.wear.watchface.TapType
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.complications.ComplicationSlotBounds
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.style.CurrentUserStyleRepository
import androidx.wear.watchface.style.UserStyleSchema
import app.aaps.core.interfaces.InterfacesStringIds
import app.aaps.core.interfaces.logging.LTag
import app.aaps.core.interfaces.rx.events.EventUpdateSelectedWatchface
import app.aaps.core.interfaces.rx.events.EventWearToMobile
import app.aaps.core.interfaces.rx.weardata.CUSTOM_VERSION
import app.aaps.core.interfaces.rx.weardata.CwfData
import app.aaps.core.interfaces.rx.weardata.CwfMetadataKey
import app.aaps.core.interfaces.rx.weardata.CwfMetadataMap
import app.aaps.core.interfaces.rx.weardata.CwfResDataMap
import app.aaps.core.interfaces.rx.weardata.DayNightRule
import app.aaps.core.interfaces.rx.weardata.EventData
import app.aaps.core.interfaces.rx.weardata.ResData
import app.aaps.core.interfaces.rx.weardata.ResFormat
import app.aaps.core.interfaces.rx.weardata.isEquals
import app.aaps.core.keys.interfaces.TextRef
import app.aaps.shared.impl.weardata.CwfPlaceNeeds
import app.aaps.shared.impl.weardata.JsonKeyValues
import app.aaps.shared.impl.weardata.JsonKeys
import app.aaps.shared.impl.weardata.ResFileMap
import app.aaps.shared.impl.weardata.ViewKeys
import app.aaps.shared.impl.weardata.ZipWatchfaceFormat
import app.aaps.shared.impl.weardata.toDrawable
import app.aaps.shared.impl.weardata.toTypeface
import app.aaps.wear.R
import app.aaps.wear.complications.cwf.CwfRenderTarget
import app.aaps.wear.databinding.ActivityCustomBinding
import app.aaps.wear.health.HealthValues
import app.aaps.wear.utils.toVisibility
import app.aaps.wear.watchfaces.CustomWatchface.Companion.PROVISIONAL_RING_WIDTH
import app.aaps.wear.watchfaces.CustomWatchface.Companion.TEMPLE_RESOLUTION
import app.aaps.wear.watchfaces.CustomWatchface.Companion.complicationSlots
import app.aaps.wear.watchfaces.animation.LayerSlot
import app.aaps.wear.watchfaces.animation.WakeAnimationJson
import app.aaps.wear.watchfaces.animation.WakeAnimationSpec
import app.aaps.wear.watchfaces.animation.WakeAnimator
import app.aaps.wear.watchfaces.animation.ViewRest
import app.aaps.wear.watchfaces.animation.WakeLength
import app.aaps.wear.watchfaces.colour.ColourLooks
import app.aaps.wear.watchfaces.options.DesignOption // PERSONAL PATCH
import app.aaps.wear.watchfaces.options.DesignOptions // PERSONAL PATCH
import app.aaps.wear.watchfaces.daynight.DayNightChoice
import app.aaps.wear.watchfaces.daynight.DayNightClock
import app.aaps.wear.watchfaces.daynight.GeoPoint
import app.aaps.wear.watchfaces.daynight.MoonPhase
import app.aaps.wear.watchfaces.daynight.MoonLight
import app.aaps.wear.watchfaces.daynight.MoonPhoto
import app.aaps.wear.watchfaces.daynight.NightFace
import app.aaps.wear.watchfaces.daynight.SkyTimes
import app.aaps.wear.watchfaces.daynight.StoredWeather
import app.aaps.wear.watchfaces.design.Looks
import app.aaps.wear.watchfaces.daynight.placeOf
import app.aaps.wear.watchfaces.utils.BaseWatchFace
import app.aaps.wear.watchfaces.utils.ComplicationImageFit
import app.aaps.wear.watchfaces.utils.ComplicationRender
import app.aaps.wear.watchfaces.utils.ComplicationSlotInfo
import app.aaps.wear.watchfaces.utils.ComplicationStyleValues
import app.aaps.wear.watchfaces.utils.ComplicationTypePriority
import app.aaps.wear.watchfaces.utils.DesignTimeText
import app.aaps.wear.watchfaces.utils.GlucoseLine
import app.aaps.wear.watchfaces.utils.FrameLayers
import app.aaps.wear.watchfaces.utils.LayeredFrameCache
import app.aaps.wear.watchfaces.utils.FrameParts
import app.aaps.wear.watchfaces.utils.LogTimeGraph
import app.aaps.wear.watchfaces.utils.ParsedJsonCache
import app.aaps.wear.watchfaces.utils.PartTimeLeft
import app.aaps.wear.watchfaces.utils.WatchBatteryLevel
import app.aaps.wear.watchfaces.utils.WatchFaceTexts // PERSONAL PATCH
import app.aaps.wear.watchfaces.utils.drawWithHidden
import app.aaps.wear.watchfaces.values.FaceValues
import app.aaps.wear.watchfaces.values.StatusValues
import app.aaps.wear.watchfaces.utils.WatchFaceComplicationSlots
import app.aaps.wear.watchfaces.utils.WatchFaceComplications
import app.aaps.wear.watchfaces.utils.WatchFaceSettingRow
import app.aaps.wear.watchfaces.utils.WatchFaceSettings
import app.aaps.wear.watchfaces.utils.WatchfaceViewAdapter.Companion.SelectedWatchFace
import app.aaps.wear.watchfaces.utils.DynamicImages
import app.aaps.wear.watchfaces.utils.ViewTemplates
import app.aaps.wear.watchfaces.utils.ViewImages
import app.aaps.wear.watchfaces.utils.secondVisibility
import dev.zacsweers.metro.Inject
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.WeekFields
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The Custom watch face: a design described by a zip the wearer sends from the phone, drawn by this
 * code.
 *
 * It serves two callers now. It is still the real watch face people wear, and it is also used as a
 * renderer by the Watch Face Format port, which draws it into an image and publishes that image as a
 * complication (see `CwfFramePipeline`).
 *
 * **That second caller must never change what the first one does.** Additions for the render path are
 * fine - [styleId], [prepareLayout], [renderLayer], [setRenderInstant], [setRenderAmbient] exist only
 * for it. Changing what the live face does is not, even to make the render path easier: someone is
 * wearing this today.
 *
 * A fix to shared behaviour is allowed only when the result is provably the same in the live path,
 * and the proof is written down - see "Two rules" in `_docs/CWF_WFF_Prompt.md`, which records the two
 * that qualified and why.
 */
@SuppressLint("Deprecated")
class CustomWatchface : BaseWatchFace(), CwfRenderTarget {

    @Inject lateinit var context: Context
    @Inject lateinit var healthValues: HealthValues // PERSONAL PATCH: the heart rate of the wake-up animation
    private lateinit var binding: ActivityCustomBinding
    private var zoomFactor = 1.0
    private var lowBatColor = Color.RED
    /** The pictures the views use: those of the zip, with the pictures of the looks in their place (see [Looks]). */
    private var resDataMap: CwfResDataMap = mutableMapOf()
    /** The pictures of the zip as they came, to see whether a new zip arrived. */
    private var sourceResData: CwfResDataMap = mutableMapOf()
    /** The design the views use: that of the zip, with its looks laid over it (see [Looks]). */
    private var json = JSONObject()
    private var jsonString = ""
    private val parsedJson = ParsedJsonCache()
    /** Private patch: the night face's design, kept apart so a switch at sunset does not parse again. */
    private val parsedNightJson = ParsedJsonCache()
    /** PERSONAL PATCH: the looks of the main face and of the night face (see [Looks]), and which looks the views carry. */
    private val looks = Looks()
    private val nightLooks = Looks()
    private var styleLook: List<Boolean> = emptyList()
    private val colourLooks = ColourLooks() // PERSONAL PATCH: the colours chosen on the watch
    private val designOptions = DesignOptions() // PERSONAL PATCH: the options of the design
    private var optionsNow: List<DesignOption?> = emptyList() // PERSONAL PATCH: the options of the design on the face, for v_opt_<name>
    private var styleColours: List<String> = emptyList() // PERSONAL PATCH

    /**
     * Day or night, for the choice between the main face and the night face (see `CwfNight`).
     * PERSONAL PATCH: also the sun and the moon of the personal designs, by the same rule ([skyRule]).
     */
    private val dayNight = DayNightClock(skyRule = { skyRule })

    /** True while the views carry the night face. Always false without a night face. */
    private var styleShowsNightFace = false

    /**
     * PERSONAL PATCH: the rule for when it is day that the watch keeps, as read in [setWatchfaceStyle];
     * null when nothing on the watch needs it. The day look, the sun and the moon of the personal designs
     * follow it, see `SkyTimes`. The place is on the watch only while it has a night face or its design
     * needs the place, see `PlaceRuleKeeping`.
     */
    private var skyRule: DayNightRule? = null

    /** PERSONAL PATCH: the place for the moon, from [skyRule]; null without a place. */
    private fun skyPlace(): GeoPoint? = placeOf(skyRule)

    // PERSONAL PATCH: the pictures that come with the watch app, like the photo of the full moon
    // (`"image": "@moon"` of a view or a layer, see MoonPhoto): one photo, one picture per size
    private val dynamicImages = DynamicImages(mapOf(MoonPhoto.NAME to MoonPhoto { BitmapFactory.decodeResource(resources, R.drawable.personal_moon_full) }))
    private val viewTemplates by lazy(LazyThreadSafetyMode.NONE) { ViewTemplates(resources, { json -> readWakeAnimation(json) { key -> resDataMap[key]?.toDrawable(resources) } }, { json.optJSONObject(WakeAnimationSpec.JSON_KEY)?.optJSONObject(WakeAnimationJson.TEMPLATES) }, ::dynamicImage, ::designValue, { json.optJSONObject(WakeAnimationSpec.JSON_KEY)?.optJSONObject(WakeAnimationJson.FUNCTIONS) }, faceTexts) } // PERSONAL PATCH: a template as the `image` of a view
    private val viewImages by lazy(LazyThreadSafetyMode.NONE) { ViewImages(resources, dynamicImages, viewTemplates) } // PERSONAL PATCH: the `image` of a view

    /** PERSONAL PATCH: how the moon looks now, seen from the place of [skyRule] (north up without one): the values `moon_lit`, `moon_limb` and `moon_north`. */
    private fun moonLook(): MoonLight.Look = MoonLight.at(renderNow(), skyPlace())

    private fun viewImage(key: String, view: JSONObject?, width: Int, height: Int): Drawable? = viewImages.drawable(key, view, width, height, renderNow(), resDataMap)

    /** PERSONAL PATCH: a picture the watch draws itself ([name], like `moon`) at [epochMs] in a square of [size] pixels, for a wake layer; internal for the phone preview. */
    internal fun dynamicImage(name: String, epochMs: Long, size: Int): Bitmap? = dynamicImages.bitmap(name, epochMs, size)

    /** The weather the phone sent last (see `EventData.Weather`), or null when there is none or it is too old. */
    private fun storedWeather(): String? {
        val kind = sp.getString(R.string.key_weather_kind, "").takeIf { it.isNotEmpty() } ?: return null
        val age = renderNow() - sp.getLong(R.string.key_weather_time, 0L)
        return kind.takeIf { age in 0..WEATHER_MAX_AGE_MS }
    }

    /** Private patch: the temperature the phone sent with the weather, in °C; null when there is none or the weather is too old. */
    private fun storedTemperature(): Double? = if (storedWeather() != null) StoredWeather.temperature(sp) else null
    /**
     * A real [ImageView] for background, deliberately not part of `activity_custom.xml`: background
     * must paint before complications and everything in that layout paints after them (see
     * [deferMainLayoutDraw]). Unattached - measured and laid out by hand in
     * [resolveBackgroundDrawable], drawn onto the Canvas in [onDraw] - so background goes through the
     * same [ViewMap.customizeImageView] as every other image.
     *
     * Per engine instance, never enum state: the editor runs a second, headless CustomWatchface.
     */
    private val backgroundView by lazy { ImageView(this) }

    /**
     * The complication types slot [slotId] accepts, in preference order - see
     * [ComplicationTypePriority].
     *
     * The priority comes from preferences, not the CWF json: the negotiated type is stored by the
     * system per (watch face, slot) and survives CWF reloads, so it is user state. A slot's own
     * setting wins, `null` means "use the default one".
     *
     * Read at slot creation only, but a change does not need the engine recreated - the editor builds
     * its own instance when the picker opens. It does need the data source to actually change, since
     * the system skips renegotiation when the same provider is picked again.
     */
    private fun complicationSupportedTypes(slotId: Int): List<ComplicationType> {
        val slot = ComplicationMap.entries.firstOrNull { it.id == slotId }
        val priority = slot?.let { typePriority(it.typePriorityPrefKey) } ?: typePriority(null)
        return priority.supportedTypes()
    }

    /**
     * The priority stored under [prefKey], falling back to the all-slots default and then to
     * [ComplicationTypePriority.VALUE].
     */
    private fun typePriority(@StringRes prefKey: Int?): ComplicationTypePriority {
        val stored = prefKey?.let { sp.getString(it, USE_DEFAULT_TYPE_PRIORITY) }?.takeIf { it != USE_DEFAULT_TYPE_PRIORITY }
            ?: sp.getString(R.string.key_complication_type_priority_default, ComplicationTypePriority.VALUE.name)
        return ComplicationTypePriority.entries.firstOrNull { it.name == stored } ?: ComplicationTypePriority.VALUE
    }


    /**
     * The generic complication plumbing for *this* engine instance - see [WatchFaceComplications].
     * The slot list comes straight from [ComplicationMap], so adding a slot means one new entry there
     * (plus the [ViewMap] entry carrying its geometry) and nothing here.
     *
     * An instance field, never enum state: it holds live objects bound to this one engine (a
     * `ComplicationDrawable` with its renderer and invalidate callback), and the editor runs a second,
     * headless CustomWatchface at the same time. That is also why [ComplicationMap] carries slot
     * identity only and never a drawable.
     */
    private val complications = WatchFaceComplications(
        context = this,
        slotIds = complicationSlots.map { it.id },
        supportedTypesFor = ::complicationSupportedTypes,
        layoutSettingLabel = R.string.cwf_complication_layout,
        layoutSettingDescription = R.string.cwf_complication_layout_description,
        defaultSourceFor = { slotId -> customSlotDefaultSource(this, slotId) }
    )

    /** The CWF-wide `complicationStyle` values, decoded once per [setWatchfaceStyle] pass. */
    private val complicationStyle = ComplicationGlobalStyle(this)

    // internal, not public: [complicationSlots] hands out an internal type.
    internal companion object : WatchFaceComplicationSlots, WatchFaceSettings {

        /**
         * The instance that last initialised the shared enum state - see the note in
         * [setWatchfaceStyle].
         *
         * Deliberately process-wide, because the state it guards is: `ViewMap`, `FontMap`,
         * `TrendArrowMap` and `DynProvider` all hang their per-view state off enum entries, which are
         * singletons for the whole process even though several `CustomWatchface` instances can exist
         * at once.
         *
         * Only ever compared by identity, never dereferenced, so it keeps a dead instance
         * recognisable without keeping it usable.
         */
        private var styleOwner: CustomWatchface? = null

        /**
         * This watch face's half of the [WatchFaceComplicationSlots] contract: one data source picker
         * per slot, in screen order. Keeps [ViewMap] and the CWF json out of the settings screens.
         */
        override val complicationSlots: List<ComplicationSlotInfo> = ComplicationMap.entries

        /**
         * This watch face's settings screen, built from the enums that already define its behaviour
         * rather than from a settings xml kept in step by hand.
         *
         * Which rows are relevant depends on the loaded CWF, and deciding that is this class's job -
         * only this class may read the CWF json.
         */
        override fun settingRows(storedConfiguration: String?, systemEditor: Boolean, hasNightFace: Boolean): List<WatchFaceSettingRow> {
            val json = storedConfiguration?.let {
                try {
                    JSONObject(it)
                } catch (_: JSONException) {
                    null
                }
            }
            return buildList {
                // Rows about what the dial shows: kept only while the CWF has something for them to
                // act on.
                listOf(PrefMap.SHOW_SECOND, PrefMap.SHOW_WEEK_NUMBER, PrefMap.PREF_DARK, PrefMap.PREF_MATCH_DIVIDER, PrefMap.SHOW_DATE)
                    .filter { it.isUsedBy(json) }
                    .forEach { pref -> pref.toggle()?.let { add(it) } }
                // Meaningless unless the CWF draws external views. Keyed on the views themselves,
                // not on a PrefMap: no single preference gates them, they carry [ViewMap.external].
                if (json == null || ViewMap.entries.any { it.external > 0 && it.isShownBy(json) })
                    add(WatchFaceSettingRow.Toggle(R.string.key_switch_external, R.string.pref_switch_external, false))
                // Complication slots and the simplified view belong to the code-based watch face, and
                // only the system's editor can act on them: a slot is assigned through an
                // `EditorSession`, and the Watch Face Format face has no slots for the wearer at all.
                // Shown in the AAPS menu they would be settings with nothing behind them - the
                // ambient and charging choices for that face live in the document's own settings,
                // reached by long-pressing it.
                if (systemEditor) {
                    // Each slot the CWF draws contributes a pair: the toggle that shows it, then the
                    // picker that chooses what it shows, greyed while the toggle is off.
                    ComplicationMap.entries.filter { it.showPref.isUsedBy(json) }.forEach { slot ->
                        slot.showPref.toggle()?.let { add(it) }
                        add(WatchFaceSettingRow.Action(slot.preferenceKey, slot.preferenceTitle, dependencyKey = slot.showPref.prefKey))
                    }
                    // Never filtered by the json: it configures the system's provider binding, not
                    // the template.
                    add(WatchFaceSettingRow.SubScreen(R.string.key_complication_type_priority_screen, R.string.pref_complication_type_priority))
                    add(
                        WatchFaceSettingRow.Choice(
                            key = R.string.key_simplify_ui,
                            title = R.string.pref_simplify_ui,
                            entries = R.array.watchface_simplify_ui_name,
                            entryValues = R.array.watchface_simplify_ui_values,
                            // The same literal SimpleUi.isEnabled() defaults to when the key is unset.
                            defaultValue = "off"
                        )
                    )
                }
                add(WatchFaceSettingRow.Toggle(R.string.key_include_external, R.string.pref_include_external, false))
                // Wake-up animation (private patch): only for a design that has one
                if (json == null || json.has(WakeAnimationSpec.JSON_KEY)) add(WakeLength.row())
                // Day face and night face: only when there is a night face to choose
                // PERSONAL PATCH: also for a design with a look of the day, and with no design read
                if (hasNightFace || json == null || Looks.reads(json, ValueMap.IS_DAY.key)) {
                    add(DayNightChoice.activeRow())
                    add(DayNightChoice.alwaysOnRow())
                }
                addAll(ColourLooks.rows(json)) // PERSONAL PATCH: colours, only those the design offers
                addAll(DesignOptions.rows(json)) // PERSONAL PATCH: options, only those the design offers
                if (json == null || ViewMap.CHART.isShownBy(json)) add(LogTimeGraph.row()) // PERSONAL PATCH: log time graph
            }
        }

        /**
         * This preference as an on/off row. Null for a preference with no label, which is one with no
         * row at all (see [PrefMap.title]).
         */
        private fun PrefMap.toggle(): WatchFaceSettingRow.Toggle? =
            title?.let { WatchFaceSettingRow.Toggle(prefKey, it, defaultValue as Boolean) }

        /**
         * The "Complication type priority" screen: a warning, one default for every slot, then one
         * override per slot. Every slot is listed whatever the loaded CWF draws, since this configures
         * the system's provider binding rather than the template.
         */
        override fun subScreenRows(@StringRes subScreenKey: Int): List<WatchFaceSettingRow> {
            if (subScreenKey != R.string.key_complication_type_priority_screen) return emptyList()
            return buildList {
                add(WatchFaceSettingRow.Info(R.string.key_complication_type_priority_warning, R.string.pref_complication_type_priority_warning))
                add(
                    WatchFaceSettingRow.Choice(
                        key = R.string.key_complication_type_priority_default,
                        title = R.string.pref_complication_type_priority_all,
                        entries = R.array.complication_type_priority_name,
                        entryValues = R.array.complication_type_priority_values,
                        defaultValue = ComplicationTypePriority.VALUE.name
                    )
                )
                ComplicationMap.entries.forEach { slot ->
                    add(
                        WatchFaceSettingRow.Choice(
                            key = slot.typePriorityPrefKey,
                            title = slot.preferenceTitle,
                            entries = R.array.complication_type_priority_slot_name,
                            entryValues = R.array.complication_type_priority_slot_values,
                            defaultValue = USE_DEFAULT_TYPE_PRIORITY
                        )
                    )
                }
            }
        }

        /**
         * Whether the loaded CWF gives this preference anything to act on: a view it gates that the
         * zip asks to show, or a `dynPref` block keyed on it. The second arm matters - a CWF often
         * drives colours from a preference no view names, `key_dark` through one dynPref block being
         * the usual case.
         *
         * No json - nothing loaded, or unparsable - keeps every row.
         */
        private fun PrefMap.isUsedBy(json: JSONObject?): Boolean {
            json ?: return true
            return ViewMap.entries.any { it.visibilityPref == this && it.isShownBy(json) } ||
                json.optJSONObject(JsonKeys.DYNPREF.key).keysOn(key)
        }

        /**
         * Whether the CWF declares this view and asks for it to be shown. Reads the json alone, never
         * [ViewMap.prefVisibility] - a row that vanished when the user switched it off could never be
         * switched back on.
         */
        private fun ViewMap.isShownBy(json: JSONObject): Boolean =
            json.optJSONObject(key)?.optString(JsonKeys.VISIBILITY.key, JsonKeyValues.GONE.key) == JsonKeyValues.VISIBLE.key

        /** Whether this json, or any object nested in it, is a `dynPref` block keyed on [prefKey]. */
        private fun JSONObject?.keysOn(prefKey: String): Boolean {
            val json = this ?: return false
            if (json.optString(JsonKeys.PREFKEY.key) == prefKey) return true
            return json.keys().asSequence().any { json.optJSONObject(it).keysOn(prefKey) }
        }

        /**
         * The fixed coordinate space every CWF json declares its geometry in. A companion constant so
         * code with no [CustomWatchface] instance to hand can reach it.
         */
        /** Weather older than this is not shown (private patch): the phone sends it every half hour. */
        private const val WEATHER_MAX_AGE_MS = 3 * 60 * 60 * 1000L

        private const val TEMPLE_RESOLUTION = 400

        /**
         * A typeface combining a `FONT` key with a `FONTSTYLE` one, for the complication properties
         * that take a single [Typeface] and have no separate style argument.
         *
         * Not fully equivalent to `TextView.setTypeface(tf, style)` for a single-weight custom font:
         * `TextView` also sets `fakeBoldText`/`textSkewX` on its paint, and `ComplicationStyle`
         * exposes no paint, so bold on a one-weight font resource yields the unstyled face.
         */
        private fun typefaceOf(json: JSONObject?, fontKey: String, styleKey: String, default: Typeface): Typeface {
            val base = json?.optString(fontKey)?.takeIf { it.isNotEmpty() }?.let { FontMap.font(it) } ?: default
            val style = json?.optString(styleKey)?.takeIf { it.isNotEmpty() }?.let { StyleMap.style(it) } ?: return base
            return Typeface.create(base, style)
        }


        /**
         * Ring thickness used when a CWF declares no `RINGWIDTH`, in the CWF's 400x400 space like the
         * key itself. Eyeballed against an OEM watch face, not an upstream guideline - see
         * [ViewMap.ringWidthPx]. A CWF wanting the ring to scale with the slot sets `RINGWIDTH`.
         */
        private const val PROVISIONAL_RING_WIDTH = 9

        /**
         * Border thickness used when a CWF sets `BORDERCOLOR` but no `BORDERWIDTH`, in the CWF's
         * 400x400 space like every other dimension. Close to androidx's own effective default of
         * `1dp`. Safe to tune: it takes part in no layout decision.
         */
        private const val DEFAULT_BORDER_WIDTH = 2

        /**
         * Value meaning "this slot follows the all-slots default", and the initial value of every
         * per-slot type priority. Not a [ComplicationTypePriority] name, so "follow the default" stays
         * distinguishable from "happens to match it today".
         */
        internal const val USE_DEFAULT_TYPE_PRIORITY = "default"

        /**
         * PERSONAL PATCH: every on/off preference that a design can carry in its metadata, with that
         * metadata entry, as the watch labels it. The phone offers all of them (`CwfSyncedSettings`).
         */
        internal fun metadataToggles(): List<Pair<CwfMetadataKey, WatchFaceSettingRow.Toggle>> =
            PrefMap.entries.mapNotNull { pref -> pref.metadataKey?.let { key -> pref.toggle()?.let { key to it } } }
    }

    override fun createUserStyleSchema(): UserStyleSchema = complications.createUserStyleSchema()

    // Must never throw: this can run before BaseWatchFace's Dagger injection has completed, and it is
    // the first thing the framework calls on a headless instance, which never gets an onCreate. Hence
    // ensureInjected() first, so the editor's headless instance builds slots from the real CWF json.
    // injectionComplete is checked rather than catching UninitializedPropertyAccessException,
    // which would also mask unrelated lateinit bugs; with no injection we fall back to each slot's
    // default bounds, same as a fresh install.
    override fun createComplicationSlotsManager(currentUserStyleRepository: CurrentUserStyleRepository): ComplicationSlotsManager {
        ensureInjected()
        // Read here rather than in WatchFaceComplications: ensureInjected / injectionComplete
        // are protected members of BaseWatchFace. The generic layer only needs the resulting bounds.
        val storedJson = if (injectionComplete) {
            storeReads.wait(aapsLogger, "Reading the design for the slots") { // PERSONAL PATCH: a time limit, see StoreReads.kt
                complicationDataRepository.getCustomWatchface() ?: complicationDataRepository.getCustomWatchface(true)
            }.value?.json?.let { JSONObject(it) } // PERSONAL PATCH
        } else {
            null
        }
        return complications.createSlotsManager(currentUserStyleRepository) { slotId ->
            slotBounds(storedJson?.optJSONObject(ViewMap.entries.firstOrNull { it.complication?.id == slotId }?.key))
        }
    }

    /**
     * Bounds/visibility/rotation for [slot] as of *this* frame, so a complication behaves like every
     * other CWF-driven view instead of being frozen at what the json said when the engine was created.
     *
     * Nothing is recomputed here: `customizeViewCommon` already re-derives the placeholder
     * [FrameLayout]'s size, margins, rotation and visibility from the current json plus [DynProvider],
     * and [BaseWatchFace.onDraw] re-lays-out `mainLayout` every frame before complications are drawn.
     * Reading the laid-out placeholder therefore inherits every dynamic behaviour the other views have.
     *
     * Falls back to [ComplicationRender.Declared] when there is no usable layout to read - the editor's
     * headless instance never inflates one.
     */
    override fun complicationRender(slot: ComplicationSlot): ComplicationRender {
        val view = complicationPlaceholder(slot.id) ?: return ComplicationRender.Declared
        if (view.width == 0 || view.height == 0) return ComplicationRender.Declared
        if (!view.isVisible) return ComplicationRender.Skip
        // simpleUi replaces the whole layout (BaseWatchFace.drawMainLayout skips it), so painting
        // complications over it would leave them floating on a screen nothing else is drawn on.
        if (simpleUi.isEnabled(currentWatchMode)) return ComplicationRender.Skip
        return ComplicationRender.At(Rect(view.left, view.top, view.right, view.bottom), view.rotation)
    }

    /**
     * Placeholder views by slot id, resolved once per inflate. Cached because the lookup is on the
     * render path - per slot per frame, plus `syncSlotGeometry` - and `findViewById` would walk a
     * ~90-view tree several times a frame. Empty before inflate, which every caller already handles.
     */
    private var complicationPlaceholders: Map<Int, FrameLayout> = emptyMap()

    private fun complicationPlaceholder(slotId: Int): FrameLayout? = complicationPlaceholders[slotId]

    /**
     * Where [slotId] is actually drawn this frame, as fractional unit-square (canvas-relative) bounds,
     * or null when hidden. Handed to [WatchFaceComplications.syncGeometry] so the slot's *declared*
     * bounds - what taps are tested against - follow what the CWF draws.
     *
     * Read from the laid-out placeholder, not recomputed from json, so any `DynProvider` offset is
     * already included.
     */
    private fun visibleSlotBounds(slotId: Int): RectF? {
        val width = getWidth().toFloat()
        val height = getHeight().toFloat()
        if (width <= 0f || height <= 0f) return null
        val view = complicationPlaceholder(slotId)?.takeIf { it.isVisible && it.width > 0 && it.height > 0 } ?: return null
        return RectF(view.left / width, view.top / height, view.right / width, view.bottom / height)
    }

    /**
     * The one and only way a slot's **declared** bounds are produced from CWF json; the no-json
     * fallback lives inside, so there is no second "default bounds" to choose between.
     *
     * `ComplicationSlotBounds` are fractional unit-square (canvas-relative) while the json's
     * WIDTH/HEIGHT/TOPMARGIN/LEFTMARGIN are in the fixed 400x400 [TEMPLE_RESOLUTION] space, so dividing
     * by it converts directly - `zoomFactor` cancels out, a fraction being resolution-independent.
     *
     * The fallback is an empty rect on purpose: a slot no CWF has positioned must draw nothing and be
     * hit-tested against nothing, rather than showing a box somewhere no watch face asked for.
     *
     * A fresh `RectF` per call, never a stored one: `ComplicationSlotBounds(bounds)` associates the
     * same instance with every type and never copies it.
     */
    private fun slotBounds(slotJson: JSONObject?): ComplicationSlotBounds {
        val width = (slotJson?.optInt(JsonKeys.WIDTH.key) ?: 0) / TEMPLE_RESOLUTION.toFloat()
        val height = (slotJson?.optInt(JsonKeys.HEIGHT.key) ?: 0) / TEMPLE_RESOLUTION.toFloat()
        if (width <= 0f || height <= 0f) return ComplicationSlotBounds(RectF(0f, 0f, 0f, 0f))
        val left = (slotJson?.optInt(JsonKeys.LEFTMARGIN.key) ?: 0) / TEMPLE_RESOLUTION.toFloat()
        val top = (slotJson?.optInt(JsonKeys.TOPMARGIN.key) ?: 0) / TEMPLE_RESOLUTION.toFloat()
        return ComplicationSlotBounds(RectF(left, top, left + width, top + height))
    }

    /**
     * The CWF-wide `complicationStyle` json section, decoded once per [setWatchfaceStyle] pass.
     *
     * A transversal section like `metadata` or `dynPref`, so it is decoded here, outside [ViewMap], at
     * the level the json places it. Per-slot keys stay in [ViewMap.customizeComplicationView]; these
     * are only the values a slot falls back to when it declares nothing of its own.
     */
    private class ComplicationGlobalStyle(private val cwf: CustomWatchface) {

        private var json: JSONObject? = null

        /**
         * `DYNPREF`/`DYNDATA` declared on the section itself, so one CWF-wide value (BG level, say) can
         * drive complication style across every slot at once. Only font colour, background colour and
         * text size can be driven - `DynProvider` exposes a per-step getter for no other value.
         */
        private var dynData: DynProvider? = null

        /**
         * Adopts the `complicationStyle` section of a newly loaded CWF, or null when it declares none -
         * every value below then resolves to its own default, so a CWF without the section resets
         * cleanly instead of inheriting the previous one's style.
         */
        fun init(json: JSONObject?) {
            this.json = json
            // Built here rather than by customizeViewCommon, which only serves entries with a View.
            // 0,0 for width/height is safe while nothing here is drawable-backed - those arguments only
            // scale drawable steps - so wiring BACKGROUND in would need a real size first.
            //
            // COMPLICATIONSTYLE's key doubles as getDyn's `defaultViewKey`, and no ValueMap is named
            // "complicationStyle", so a global dyn block must declare VALUEKEY explicitly: unlike a
            // per-view block it has no view name to fall back on.
            dynData = DynProvider.getDyn(
                cwf, json?.optString(JsonKeys.DYNPREF.key) ?: "", json?.optString(JsonKeys.DYNDATA.key) ?: "",
                0, 0, JsonKeys.COMPLICATIONSTYLE.key
            )
        }

        // Computed on every read, like ViewMap's own visibility()/drawable(), so a value always
        // reflects the loaded CWF and the live DynProvider step. Each chain ends in a concrete default,
        // never null: the ComplicationDrawable outlives the CWF and would keep the previous value.
        val fontColor: Int
            get() = dynData?.getFontColorStep(cwf) ?: cwf.getColor(json?.optString(JsonKeys.FONTCOLOR.key) ?: "", Color.WHITE)

        val titleColor: Int
            get() = cwf.getColor(json?.optString(JsonKeys.FONTTITLECOLOR.key) ?: "", Color.LTGRAY)

        /** Falls back to [fontColor]. */
        val iconColor: Int
            get() = cwf.getColor(json?.optString(JsonKeys.ICONCOLOR.key) ?: "", fontColor)

        val backgroundColor: Int
            get() = dynData?.getColorStep(cwf)
                ?: json?.let { if (it.has(JsonKeys.COLOR.key)) cwf.getColor(it.optString(JsonKeys.COLOR.key)) else null }
                ?: Color.TRANSPARENT

        val font: Typeface
            get() = typefaceOf(json, JsonKeys.FONT.key, JsonKeys.FONTSTYLE.key, FontMap.DEFAULT.font)

        val titleFont: Typeface
            get() = typefaceOf(json, JsonKeys.FONTTITLE.key, JsonKeys.TITLESTYLE.key, FontMap.DEFAULT.font)

        val borderRadius: Int
            get() = ((json?.optInt(JsonKeys.BORDERRADIUS.key) ?: 0) * cwf.zoomFactor).toInt().coerceAtLeast(0)

        /** Transparent when absent, which is what "no border" means - see [ComplicationStyleValues.borderColor]. */
        val borderColor: Int
            get() = cwf.getColor(json?.optString(JsonKeys.BORDERCOLOR.key) ?: "", Color.TRANSPARENT)

        val borderWidth: Int
            get() = ((json?.optInt(JsonKeys.BORDERWIDTH.key)?.takeIf { it > 0 } ?: DEFAULT_BORDER_WIDTH) * cwf.zoomFactor)
                .toInt().coerceAtLeast(0)

        val textSize: Int
            get() = (dynData?.getTextSizeStep(cwf) ?: json?.optInt(JsonKeys.TEXTSIZE.key)?.takeIf { it > 0 })
                ?.let { (it * cwf.zoomFactor).toInt() } ?: ComplicationStyleValues.TEXT_SIZE_FIT_BOX

        val titleSize: Int
            get() = json?.optInt(JsonKeys.TITLESIZE.key)?.takeIf { it > 0 }
                ?.let { (it * cwf.zoomFactor).toInt() } ?: ComplicationStyleValues.TEXT_SIZE_FIT_BOX

        /**
         * Nullable, unlike every other value here: absent means "no width was given", which
         * [ViewMap.ringWidthPx] answers with [PROVISIONAL_RING_WIDTH]. The pixel value it produces is
         * always written, so nothing persists across CWF loads.
         */
        val ringWidth: Int?
            get() = json?.optInt(JsonKeys.RINGWIDTH.key)?.takeIf { it > 0 }

        val ringPrimaryColor: Int
            get() = cwf.getColor(json?.optString(JsonKeys.RINGPRIMARYCOLOR.key) ?: "", Color.WHITE)

        val ringSecondaryColor: Int
            get() = cwf.getColor(json?.optString(JsonKeys.RINGSECONDARYCOLOR.key) ?: "", ComplicationStyleValues.RING_SECONDARY_COLOR_DEFAULT)

        /** Defaults to the library's own behaviour. */
        val imageFit: ComplicationImageFit
            get() = ImageFitMap.fit(json?.optString(JsonKeys.IMAGEFIT.key), ComplicationImageFit.FIT_CENTER)

        /**
         * Whether the CWF-wide block names an icon colour at all - not which one. Separate from
         * [iconColor] because only an explicit request justifies dropping a provider's own small image
         * so the tintable icon can be used instead.
         */
        val iconColorRequested: Boolean
            get() = json?.optString(JsonKeys.ICONCOLOR.key)?.isNotEmpty() == true
    }

    private fun bgColor(dataSet: Int): Int = when (singleBg[dataSet].sgvLevel) {
        1L   -> highColor
        0L   -> midColor
        -1L  -> lowColor
        else -> midColor
    }

    private fun tempTargetColor(dataSet: Int): Int = when (status[dataSet].tempTargetLevel) {
        0   -> tempTargetProfileColor
        1   -> tempTargetLoopColor
        2  -> tempTargetColor
        else -> tempTargetProfileColor
    }

    private fun reservoirColor(dataSet: Int): Int = when (status[dataSet].reservoirLevel) {
        0    -> reservoirColor
        1    -> reservoirWarningColor
        2    -> reservoirUrgentColor
        else -> reservoirColor
    }

    override fun inflateLayout(inflater: LayoutInflater): ViewBinding {
        // Only a real watch face may claim to be the selected one. A render-only instance draws the
        // same layout into a Bitmap for an image complication, so recording it as the user's
        // selection - or telling the rest of the app that the selection changed - would be a lie.
        if (!isRenderOnly) {
            sp.putInt(R.string.key_last_selected_watchface, SelectedWatchFace.CUSTOM.ordinal)
            rxBus.send(EventUpdateSelectedWatchface())
        }
        binding = ActivityCustomBinding.inflate(inflater)
        // Resolved from the ViewMap entries that declare a slot id, so a new slot needs no change
        // here - only its entry and the matching FrameLayout in activity_custom.xml.
        complicationPlaceholders = ViewMap.entries
            .mapNotNull { view -> view.complication?.let { slot -> binding.root.findViewById<FrameLayout>(view.id)?.let { slot.id to it } } }
            .toMap()
        setDefaultColors()
        // The built-in default watch face has to be stored, or there is nothing to draw: the style
        // pass reads it back and a missing one leaves every view at its raw layout value - no zoom,
        // no colours from the zip, and a second hand shown even when seconds are switched off.
        //
        // This used to be left to the live watch face, on the assumption that it always runs first.
        // That assumption fails exactly where this code matters: on Galaxy Watch 7 and later the
        // code-based watch face cannot run at all, so nobody would ever store it. Reproduced on a
        // Wear OS 6 emulator, where the face drew as an unstyled layout.
        //
        // A render-only instance still avoids rewriting the same values on every render - it only
        // steps in when nothing is stored yet.
        val defaults = storeReads.wait(aapsLogger, "Reading the default design") { complicationDataRepository.getCustomWatchface(true) } // PERSONAL PATCH: a time limit, see StoreReads.kt
        val defaultsMissing = defaults.inTime && defaults.value == null // PERSONAL PATCH
        if (!isRenderOnly || defaultsMissing)
            storeReads.wait(aapsLogger, "Storing the default design") { // PERSONAL PATCH: a time limit
                complicationDataRepository.storeCustomWatchface(
                    customWatchface = defaultWatchface(false).customWatchfaceData,
                    customWatchfaceFull = defaultWatchface(true).customWatchfaceData,
                    isDefault = true
                )
            }
        // The surface being drawn, not the screen: identical for a live watch face, but a render
        // may target a bitmap of a different size and must scale to that instead.
        zoomFactor = canvasWidth.toDouble() / TEMPLE_RESOLUTION.toDouble()
        return binding
    }

    // Defers mainLayout's own draw until after complications have rendered, so complications land
    // behind cover_chart and the analog hands instead of on top of them. background is not part of
    // mainLayout at all (see resolveBackgroundDrawable()/onDraw()), so it paints first.
    override fun deferMainLayoutDraw(): Boolean = true

    /**
     * The face cut into layers, at every point in paint order where the refresh rate changes.
     *
     * Grouping views by how often they change is not enough on its own: paint order decides what
     * covers what, and a slow view can sit above a fast one. So the stack is cut wherever the class
     * changes, and stacking the layers back in this order reproduces the design exactly.
     *
     * Cutting finely is affordable. Measured on a Galaxy Watch 4, blending one more full-screen layer
     * costs about **1 ms**, while redrawing the views it replaces costs 3 to 31 ms for a hand and
     * about 30 ms for a 400x400 image. So the rule is to cut wherever the class changes and stop
     * counting layers - see `_docs/CWF_WFF_Prompt.md` section 10.6.
     *
     * [SECOND_HAND] being last is luck rather than design: nothing has to be blended above it.
     */
    enum class RenderLayer(val refresh: Refresh) {

        /** Background, chart, complications and every value that follows the data, up to `status`. */
        DATA_BASE(Refresh.DATA),

        /** `time`, `hour`, `minute` and `second` - four text views, about 1 ms together. */
        CLOCK_TEXT(Refresh.TICK),

        /** The date run, the loop, the trend arrow, the age and the glucose, up to the cover plate. */
        MIDDLE(Refresh.MINUTE),

        /** The hour and minute hands, which move once a minute. */
        HANDS(Refresh.MINUTE),

        /** The second hand alone, on top of everything. */
        SECOND_HAND(Refresh.TICK);

        /** What makes a layer stale. A [TICK] layer is redrawn every frame and never cached. */
        enum class Refresh { DATA, MINUTE, TICK }
    }

    /** The view ids of [layer], in paint order. For the test that the layers cover the layout exactly. */
    internal fun layerViewIds(layer: RenderLayer): List<Int> = layerViews(layer).map { it.id }

    /** The views each layer draws, in paint order, cut where the refresh rate changes. */
    private fun layerViews(layer: RenderLayer): List<ViewMap> {
        val all = ViewMap.entries
        return when (layer) {
            RenderLayer.DATA_BASE   -> all.takeWhile { it != ViewMap.TIME }
            RenderLayer.CLOCK_TEXT  -> listOf(ViewMap.TIME, ViewMap.HOUR, ViewMap.MINUTE, ViewMap.SECOND)
            RenderLayer.MIDDLE      -> all.dropWhile { it != ViewMap.TIMEPERIOD }.takeWhile { it != ViewMap.HOUR_HAND }
            RenderLayer.HANDS       -> listOf(ViewMap.HOUR_HAND, ViewMap.MINUTE_HAND)
            RenderLayer.SECOND_HAND -> listOf(ViewMap.SECOND_HAND)
        }
    }

    /** Set only for the duration of a draw that must leave the background out; see [onDraw]. */
    private var renderSkipBackground = false

    /**
     * Inflates the layout if it does not exist yet.
     *
     * Anything that reads or writes the views - the clock, the seconds' visibility - throws
     * `UninitializedPropertyAccessException` before the first render, because `binding` is `lateinit`
     * and only the first draw creates it. That used to be hidden: every path happened to draw
     * something before touching a view. When one stopped doing so, **every frame failed for the first
     * thirty seconds after an install** and the face showed nothing new in that time.
     *
     * So a caller that means to touch the views says so, instead of relying on having drawn first.
     */
    override fun prepareLayout(width: Int, height: Int) {
        if (!::binding.isInitialized) renderToBitmap(width, height).recycle()
        else if (width != layoutWidth) layOutAgain(width, height) // PERSONAL PATCH: another size, see layOutAgain
    }

    /**
     * Draws one [layer] on its own at [width] x [height], transparent wherever its views do not paint.
     *
     * Only [RenderLayer.DATA_BASE] paints the background, which lives outside `mainLayout`. Every
     * other layer leaves it out, so the layers beneath show through.
     */
    override fun renderLayer(width: Int, height: Int, layer: RenderLayer): Bitmap {
        val drawn = layerViews(layer).toSet()
        return renderHiding(width, height, ViewMap.entries - drawn, skipBackground = layer != RenderLayer.DATA_BASE)
    }

    /**
     * Draws the face at [width] x [height] with every view in [toHide] left unpainted, and the
     * background skipped when [skipBackground].
     *
     * Views are hidden with `INVISIBLE` rather than `GONE`: `GONE` would change the layout of
     * everything around them, while `INVISIBLE` only skips the draw, so every layer is laid out
     * exactly as the whole face would be and the pieces line up when stacked.
     */
    private fun renderHiding(width: Int, height: Int, toHide: Collection<ViewMap>, skipBackground: Boolean): Bitmap {
        // The first render inflates the layout; hiding views needs them to exist already
        if (!::binding.isInitialized) renderToBitmap(width, height)
        val hidden = toHide.mapNotNull { view ->
            binding.root.findViewById<View>(view.id)?.takeIf { it.visibility == View.VISIBLE }
        }
        hidden.forEach { it.visibility = View.INVISIBLE }
        renderSkipBackground = skipBackground
        try {
            return renderToBitmap(width, height)
        } finally {
            renderSkipBackground = false
            hidden.forEach { it.visibility = View.VISIBLE }
        }
    }

    /**
     * The instant the next render should depict, or null to use the current time.
     *
     * Frames are prepared before they are needed, so a frame must be drawn for the second it will be
     * *shown* in rather than the second it is built in. Read by the two places that depict the clock:
     * [setSecond] for the text and [updateClockHands] for the hands. Everything else that reads the
     * time is a "minutes ago" figure, where a few seconds either way is invisible.
     */
    @Volatile private var renderInstant: Long? = null

    override fun setRenderInstant(millis: Long?) {
        renderInstant = millis
    }

    /**
     * Which design the views currently carry, as a number that changes when the design does.
     *
     * A cache of drawn layers keeps the value it was built with and compares: different means the
     * layers belong to the previous zip and must be redrawn. That comparison needs no event, no
     * repository read and nobody noticing anything - which matters, because when a new zip arrived
     * and nothing noticed, the wearer kept the old background behind the new watch face for minutes,
     * with only the layers that happen to be rebuilt every minute following the change.
     */
    override val styleId: Int get() = styleGeneration

    @Volatile private var styleGeneration = 0

    /** The instant this render depicts. */
    private fun renderNow(): Long = renderInstant ?: dateUtil.now()

    override fun frameTime(): Long = renderNow() // PERSONAL PATCH: the fields of the base class show the render instant too

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Nothing of the CWF is drawn in simpleUi mode - mainLayout is skipped by drawMainLayout() and
        // complications by complicationRender(). background is drawn here rather than inside
        // mainLayout, so it needs the same check or it would paint over the simple UI.
        if (simpleUi.isEnabled(currentWatchMode)) return
        // Draws the view's background colour and its image. View.draw() does not care that the view
        // has no parent, only that resolveBackgroundDrawable() measured and laid it out.
        // It does not apply the view's rotation though: a View's transform is applied by its parent
        // in drawChild(), and this one deliberately has no parent. So rotate the canvas instead,
        // about the pivot a parent would have used - View defaults pivotX/pivotY to its centre -
        // otherwise the json's ROTATION and DynProvider's rotationOffset are silently dropped for
        // background alone, while working on every other view.
        // Skipped entirely for the upper half of a split render, which must stay transparent behind
        // its own views so the lower half shows through - see [renderBlock].
        if (!renderSkipBackground)
            canvas.withRotation(backgroundView.rotation, backgroundView.pivotX, backgroundView.pivotY) {
                backgroundView.draw(this)
            }
        if (!renderSkipBackground) drawRestLayers(canvas, canvasWidth, renderNow()) // PERSONAL PATCH: wake layers that stay on the face
        if (!renderSkipBackground) slotPainter?.invoke(canvas) // PERSONAL PATCH: the phone preview's slots, where the system draws them on the watch
        // super.onDraw() has just laid out mainLayout, so the placeholders hold this frame's geometry
        // and the slots' declared bounds can follow it. Not in complicationRender(): that runs per
        // slot, while one pushed option covers every slot at once.
        complications.syncGeometry(::visibleSlotBounds)
    }

    override fun onDrawOverlay(canvas: Canvas) {
        drawMainLayout(canvas)
        if (!renderSkipBackground) restAboveViews(canvas) // PERSONAL PATCH: wake layers of the views and front slots that stay on the face
    }

    /** Pictures of the parts that do not change every second, see [drawLayeredFrame]. */
    private val layeredFrames = LayeredFrameCache()

    /** Per layer, the views of mainLayout that are not in it, hidden while that layer draws. */
    private val viewsOutsideLayer = HashMap<RenderLayer, List<View>>()

    /** Draws the views of [layer] only, where they sit in the whole face. */
    private fun drawLayer(canvas: Canvas, layer: RenderLayer) {
        val hide = viewsOutsideLayer.getOrPut(layer) {
            (ViewMap.entries - layerViews(layer).toSet()).mapNotNull { binding.mainLayout.findViewById<View>(it.id) }
        }
        drawWithHidden(binding.mainLayout, hide, canvas)
    }

    /** PERSONAL PATCH: pictures of the parts that do not change every second, for the normal and the wake frames, see [personalFrame]. */
    private val frameLayers = FrameLayers()

    /**
     * PERSONAL PATCH: the frame of [drawLayeredFrame] in the personal build. Wake frames and frames with
     * a running second hand come from one frame cache ([FrameLayers]), which also knows the layers that
     * stay on the face. It always gives an answer, so the upstream code below it in [drawLayeredFrame]
     * (kept as it is, for easy merges) does not run.
     */
    private fun personalFrame(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime): Boolean? {
        slotTime = zonedDateTime
        if (drawWakeFrame(canvas, bounds, zonedDateTime)) return true
        if (isRenderOnly || !isLayoutReady || !showSecond || simpleUi.isEnabled(currentWatchMode)) {
            // The normal frame does not use the pictures. Freed on the always-on screen; else kept, so
            // the next wake does not make three full-screen bitmaps again on its first frame
            if (isAmbient) frameLayers.release() else frameLayers.invalidate()
            return false
        }
        frameLayers.drawNormal(canvas, bounds.width(), bounds.height(), epochMs(zonedDateTime), layeredFrameContent(), complicationDataNow(), faceFrame)
        return true
    }

    /**
     * A frame with a running second hand, without drawing the whole face every second.
     *
     * The face is cut into the same layers the Watch Face Format face uses ([RenderLayer]). Everything
     * up to the clock text, with the background and the complications, is kept as one picture, and
     * everything between the clock text and the second hand as another (see [LayeredFrameCache]). A
     * frame pastes those and draws only the clock text and the second hand. Stacked in paint order, the
     * layers give the same picture as the normal frame.
     *
     * Only while seconds are shown on the watch; in every other case - ambient, no seconds, the simple
     * face, a render for an image - false sends the frame the normal way, once a minute.
     */
    override fun drawLayeredFrame(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime): Boolean {
        personalFrame(canvas, bounds, zonedDateTime)?.let { return it } // PERSONAL PATCH: the frame of the personal build, see personalFrame
        if (isRenderOnly || !isLayoutReady || !showSecond || simpleUi.isEnabled(currentWatchMode)) {
            layeredFrames.invalidate()
            return false
        }
        layoutMainLayout()
        val width = bounds.width()
        val height = bounds.height()
        // The frame's own time, the one onTimeChanged saw when it filled the views for a new minute
        val now = zonedDateTime.toInstant().toEpochMilli()
        val content = layeredFrameContent()
        val base = layeredFrames.base(width, height, now, content, complicationDataNow()) { layer ->
            layer.withRotation(backgroundView.rotation, backgroundView.pivotX, backgroundView.pivotY) {
                backgroundView.draw(this)
            }
            complications.syncGeometry(::visibleSlotBounds)
            drawComplicationSlots(layer, zonedDateTime)
            drawLayer(layer, RenderLayer.DATA_BASE)
        }
        val top = layeredFrames.top(width, height, now, content) { layer ->
            drawLayer(layer, RenderLayer.MIDDLE)
            drawLayer(layer, RenderLayer.HANDS)
        }
        canvas.drawBitmap(base, 0f, 0f, null)
        drawLayer(canvas, RenderLayer.CLOCK_TEXT)
        canvas.drawBitmap(top, 0f, 0f, null)
        drawLayer(canvas, RenderLayer.SECOND_HAND)
        return true
    }

    /**
     * What the kept pictures of [drawLayeredFrame] depend on, besides the time and the complication
     * data: every change announced through `invalidate()` and every frame drawn the normal way
     * (`contentVersion`), the design (`styleGeneration`), and a complication that asked to be drawn
     * again on its own (`WatchFaceComplications.redrawRequestCount`). A new value draws them again.
     */
    internal fun layeredFrameContent(): List<Int> = listOf(contentVersion, styleGeneration, complications.redrawRequestCount)

    override fun onDestroy() {
        layeredFrames.release()
        frameLayers.release() // PERSONAL PATCH
        wake.release() // PERSONAL PATCH: the wake-up animation
        dynamicImages.release() // PERSONAL PATCH
        viewTemplates.release() // PERSONAL PATCH
        super.onDestroy()
    }

    // ---- Wake-up animation (private patch): rain and a beating heart after a wrist raise ----

    /** PERSONAL PATCH: the fonts and the watch settings for the text layers, see [WatchFaceTexts]. Internal for the design tests. */
    internal val faceTexts by lazy(LazyThreadSafetyMode.NONE) { WatchFaceTexts(this, { sp }) { FontMap.font(it) } }

    /** Plays the optional `animation` of the design; see [WakeAnimator]. */
    private val wake = WakeAnimator(
        heartRate = { healthValues.heartRate() },
        chosenLengthMs = { WakeLength.parse(sp.getString(R.string.key_wake_animation_length, WakeLength.AS_DESIGN)) },
        value = ::designValue,
        images = ::dynamicImage, // PERSONAL PATCH: the `@moon` layers
        texts = faceTexts, // PERSONAL PATCH: the text layers
        layers = frameLayers
    )

    /** The values of the value keys (see [FaceValues]); one reader per key, made at its first read. */
    private val faceValues = FaceValues(ValueMap.entries.map { it.key }) { index -> DynProvider(this, JSONObject(), ValueMap.entries[index], 0, 0).let { reader -> { reader.dataValue(this) } } }

    /** The value of [key] (for example `uploader_battery`), or null: the `v_<key>` of a formula and of a look condition. Internal for the phone preview. */
    internal fun designValue(key: String): Double? =
        DesignOptions.value(optionsNow, key) { k, default -> sp.getString(k, default) } ?: faceValues.value(key) // PERSONAL PATCH: options

    /** The battery of the watch itself, for the value `watch_battery` (private patch). */
    private val watchBattery by lazy(LazyThreadSafetyMode.NONE) { WatchBatteryLevel(this) }

    /** The time of the frame the kept pictures draw, for the complication slots. */
    private var slotTime: ZonedDateTime? = null

    /** The parts of this face for the kept frames, see [FaceFrame]. */
    private val faceFrame = FaceFrame(
        layout = ::layoutMainLayout,
        drawBackground = { canvas -> canvas.withRotation(backgroundView.rotation, backgroundView.pivotX, backgroundView.pivotY) { backgroundView.draw(this) } },
        drawSlots = { canvas ->
            complications.syncGeometry(::visibleSlotBounds)
            slotTime?.let { drawComplicationSlots(canvas, it) }
            slotPainter?.invoke(canvas) // PERSONAL PATCH: the phone preview's slots
        },
        drawRest = { canvas, nowMs, slot -> drawRestLayers(canvas, canvas.width, nowMs, slot) }
    )

    /** The parts of this face for a wake frame. Internal so a test can draw the real views with its own clock. */
    internal val wakeParts: FrameParts get() = faceFrame

    /** A frame of the wake-up animation, or false to draw the frame as without it. */
    private fun drawWakeFrame(canvas: Canvas, bounds: Rect, zonedDateTime: ZonedDateTime): Boolean =
        wake.drawFrame(
            canvas, bounds.width(), bounds.height(), epochMs(zonedDateTime), layeredFrameContent(),
            complicationDataNow(), faceFrame, allowed = !isRenderOnly && !simpleUi.isEnabled(currentWatchMode), ready = isLayoutReady
        )

    /** [time] in epoch ms, without an `Instant` made for it. */
    private fun epochMs(time: ZonedDateTime): Long = time.toEpochSecond() * 1000 + time.nano / 1_000_000

    override fun getInteractiveModeUpdateRate(): Long = wake.updateDelay(super.getInteractiveModeUpdateRate())

    override fun onWatchStateReady(watchState: WatchState) = wake.watch(watchState)

    override fun onTapCommand(tapType: Int, x: Int, y: Int, eventTime: Long) {
        super.onTapCommand(tapType, x, y, eventTime)
        if (tapType == TapType.UP && wake.wakeOnTap()) requestFrame() // PERSONAL PATCH: a frame, not new content
    }

    /** Reads the optional `animation` key of the design [json]; [image] finds a picture of the zip by its key. See [WakeAnimationJson]. */
    internal fun readWakeAnimation(json: JSONObject, image: (String) -> Drawable?): WakeAnimationSpec? = WakeAnimationJson(::getColor, image).read(json)

    override fun onTimeChanged(oldTime: app.aaps.wear.watchfaces.utils.WatchFaceTime, newTime: app.aaps.wear.watchfaces.utils.WatchFaceTime) {
        super.onTimeChanged(oldTime, newTime)
        // Update analog clock hands every second for smooth movement
        if (::binding.isInitialized && newTime.hasSecondChanged(oldTime)) {
            updateClockHands()
        }
    }

    private fun updateClockHands() {
        // From the render instant, not the wall clock, so a prepared frame carries the hands of the
        // second it will be shown in - see [setRenderInstant]. Not LocalTime.ofInstant: it needs API 31, and
        // the watch runs on API 30 too (Wear OS 3), where it threw NoSuchMethodError.
        val now = Instant.ofEpochMilli(renderNow()).atZone(ZoneId.systemDefault()).toLocalTime()
        binding.secondHand.rotation = now.second * 6f
        binding.minuteHand.rotation = now.minute * 6f + now.second * 0.1f
        binding.hourHand.rotation = now.hour * 30f + now.minute * 0.5f + now.second * (0.5f / 60f)
    }

    override fun setDataFields() {
        super.setDataFields()
        binding.direction.setImageDrawable(TrendArrowMap.drawable(singleBg[0]))
        binding.directionExt1.setImageDrawable(TrendArrowMap.drawable(singleBg[1]))
        binding.directionExt2.setImageDrawable(TrendArrowMap.drawable(singleBg[2]))
        // Update analog clock hands
        updateClockHands()
    }

    override fun setColorDark() {
        setWatchfaceStyle()
        if ((ViewMap.TEMP_TARGET.dynData?.stepFontColor ?: 0) <= 0)
            binding.tempTarget.setTextColor(tempTargetColor(0))
        if ((ViewMap.RESERVOIR.dynData?.stepFontColor ?: 0) <= 0)
            binding.reservoir.setTextColor(reservoirColor(0))
        if ((ViewMap.SGV.dynData?.stepFontColor ?: 0) <= 0)
            binding.sgv.setTextColor(bgColor(0))
        if ((ViewMap.DIRECTION.dynData?.stepColor ?: 0) <= 0)
            binding.direction.colorFilter = changeDrawableColor(bgColor(0))
        if (ageLevel() != 1 && (ViewMap.TIMESTAMP.dynData?.stepFontColor ?: 0) <= 0)
            binding.timestamp.setTextColor(ContextCompat.getColor(this, R.color.dark_TimestampOld))
        if (status[0].batteryLevel != 1 && (ViewMap.UPLOADER_BATTERY.dynData?.stepFontColor ?: 0) <= 0)
            binding.uploaderBattery.setTextColor(lowBatColor)
        if ((ViewMap.LOOP.dynData?.stepDraw ?: 0) <= 0)     // Apply automatic background image only if no dynData or no step images
            when (loopLevel) {
                -1   -> binding.loop.setBackgroundResource(R.drawable.loop_grey_25)
                1    -> binding.loop.setBackgroundResource(R.drawable.loop_green_25)
                else -> binding.loop.setBackgroundResource(R.drawable.loop_red_25)
            }
        //Management of External data 1
        if ((ViewMap.TEMP_TARGET_EXT1.dynData?.stepFontColor ?: 0) <= 0)
            binding.tempTargetExt1.setTextColor(tempTargetColor(1))
        if ((ViewMap.RESERVOIR_EXT1.dynData?.stepFontColor ?: 0) <= 0)
            binding.reservoirExt1.setTextColor(reservoirColor(1))
        if ((ViewMap.SGV_EXT1.dynData?.stepFontColor ?: 0) <= 0)
            binding.sgvExt1.setTextColor(bgColor(1))
        if ((ViewMap.DIRECTION_EXT1.dynData?.stepColor ?: 0) <= 0)
            binding.directionExt1.colorFilter = changeDrawableColor(bgColor(1))
        if (ageLevel(id = 1) != 1 && (ViewMap.TIMESTAMP_EXT1.dynData?.stepFontColor ?: 0) <= 0)
            binding.timestampExt1.setTextColor(ContextCompat.getColor(this, R.color.dark_TimestampOld))
        if ((ViewMap.LOOP_EXT1.dynData?.stepDraw ?: 0) <= 0)     // Apply automatic background image only if no dynData or no step images
            when (loopLevelExt1) {
                -1   -> binding.loopExt1.setBackgroundResource(R.drawable.loop_grey_25)
                1    -> binding.loopExt1.setBackgroundResource(R.drawable.loop_green_25)
                else -> binding.loopExt1.setBackgroundResource(R.drawable.loop_red_25)
            }
        //Management of External data 2
        if ((ViewMap.TEMP_TARGET_EXT1.dynData?.stepFontColor ?: 0) <= 0)
            binding.tempTargetExt2.setTextColor(tempTargetColor(2))
        if ((ViewMap.RESERVOIR_EXT2.dynData?.stepFontColor ?: 0) <= 0)
            binding.reservoirExt2.setTextColor(reservoirColor(2))
        if ((ViewMap.SGV_EXT2.dynData?.stepFontColor ?: 0) <= 0)
            binding.sgvExt2.setTextColor(bgColor(2))
        if ((ViewMap.DIRECTION_EXT2.dynData?.stepColor ?: 0) <= 0)
            binding.directionExt2.colorFilter = changeDrawableColor(bgColor(2))
        if (ageLevel(id = 2) != 1 && (ViewMap.TIMESTAMP_EXT2.dynData?.stepFontColor ?: 0) <= 0)
            binding.timestampExt2.setTextColor(ContextCompat.getColor(this, R.color.dark_TimestampOld))
        if ((ViewMap.LOOP_EXT2.dynData?.stepDraw ?: 0) <= 0)     // Apply automatic background image only if no dynData or no step images
            when (loopLevelExt2) {
                -1   -> binding.loopExt2.setBackgroundResource(R.drawable.loop_grey_25)
                1    -> binding.loopExt2.setBackgroundResource(R.drawable.loop_green_25)
                else -> binding.loopExt2.setBackgroundResource(R.drawable.loop_red_25)
            }
        //******************************
        setupCharts()
    }

    override fun setColorBright() {
        setColorDark()
    }

    override fun setColorLowRes() {
        setColorDark()
    }

    override fun setSecond() {
        // Every field from the same instant, so a render that straddles a second boundary cannot show
        // one second in the text and another in the seconds field. See [setRenderInstant].
        val now = renderNow()
        binding.time.text = if (showSecond)
            getString(R.string.hour_minute_second, dateUtil.hourString(now), dateUtil.minuteString(now), dateUtil.secondString(now))
        else
            getString(R.string.hour_minute, dateUtil.hourString(now), dateUtil.minuteString(now))
        binding.second.text = dateUtil.secondString(now)
        // Update analog clock hands for smooth movement
        updateClockHands()
    }

    /**
     * Shows or hides the seconds, from the zip's own declaration and the current mode.
     *
     * **Not** from what the views happen to show now. It used to read `binding.second.isVisible`,
     * which made it a one-way latch: once hidden it could never restore anything, because the value
     * it was reading was the one it had just written. That worked only by accident, because the live
     * watch face always ran it just after the views had been rebuilt from the json. Called anywhere
     * else - once a frame, say - it locked the second hand off and left the face missing most of the
     * time on a Galaxy Watch 4.
     *
     * Asking [ViewMap] instead makes it idempotent: the same inputs always give the same answer, so
     * it can be called as often as a frame needs without the result depending on the order of calls.
     */
    override fun updateSecondVisibility() {
        binding.second.visibility = secondVisibility(ViewMap.SECOND.visibility(this) == View.VISIBLE, showSecond)
        binding.secondHand.visibility = secondVisibility(ViewMap.SECOND_HAND.visibility(this) == View.VISIBLE, showSecond)
    }

    /**
     * Gives the design to draw instead of the stored one, for an instance that only draws pictures:
     * the data picture of a Watch Face Format face (`WffDataPicture`). Set before the first draw.
     * PERSONAL PATCH: such a face never shows the night face (`NightFace`), which is a whole design with all its art.
     */
    internal var designFilter: ((CwfData) -> CwfData)? = null

    private fun setWatchfaceStyle() {
        val stored = storeReads.wait(aapsLogger, "Reading the design") { // PERSONAL PATCH: a time limit, see StoreReads.kt
            complicationDataRepository.getCustomWatchface() ?: complicationDataRepository.getCustomWatchface(true)
        }
        if (!stored.inTime) return // PERSONAL PATCH: keep the style of now and try again at the next refresh; never store the default over a design that was not read in time
        var customWatchfaceData = stored.value // PERSONAL PATCH
        if (customWatchfaceData == null) {
            // Neither the user's watch face nor the default was stored yet, so store the default and
            // read it back. This used to call super.onCreate(), which never did that job: onCreate
            // re-runs injection and re-subscribes, and nothing in it writes a watch face. It was
            // also fatal here - onCreate calls AndroidInjection.inject(this), which needs a started
            // Service, and this class is also built as a plain object to render images for the Watch
            // Face Format face. In that mode there is no application attached, so it threw a
            // NullPointerException, the render never produced a frame, and the face stayed black for
            // good. Reproduced on a Wear OS 6 emulator on a fresh install, where no watch face has
            // been stored yet - the same state a new user is in.
            if (!storeReads.wait(aapsLogger, "Storing the default design") { complicationDataRepository.setDefaultWatchface() }.inTime) return // PERSONAL PATCH: a time limit
            customWatchfaceData = storeReads.wait(aapsLogger, "Reading the default design") { complicationDataRepository.getCustomWatchface(true) }.value // PERSONAL PATCH: a time limit
        }
        customWatchfaceData = customWatchfaceData?.let { stored -> designFilter?.invoke(stored) ?: stored }
        // The night face, when one is stored, shows instead of the main face at night (see CwfNight)
        val night = storeReads.wait(aapsLogger, "Reading the night face") { complicationDataRepository.getNightWatchfaceData() }.value ?: return // PERSONAL PATCH: a time limit; keep the style of now
        skyRule = night.dayNightRule // PERSONAL PATCH: the sun and the moon of the personal designs
        var showsNightFace = false
        customWatchfaceData?.let { main ->
            updatePref(main.metadata)
            try {
                // Day or night as the wearer chose, separately for the active and the always-on
                // screen. Only worked out when there is a night face.
                // PERSONAL PATCH: decided once, for the choice of face and for the day look
                val showDay by lazy(LazyThreadSafetyMode.NONE) {
                    DayNightChoice.showDay(
                        active = sp.getString(R.string.key_day_night_look, DayNightChoice.AUTO),
                        alwaysOn = sp.getString(R.string.key_day_night_always_on, DayNightChoice.AS_ACTIVE),
                        ambient = isAmbient,
                        isDayNow = { dayNight.isDay(renderNow(), night.dayNightRule) }
                    )
                }
                val face = if (designFilter != null) main else NightFace.choose(main, night.customWatchfaceNight) { showDay } // PERSONAL PATCH: a face with a designFilter (the WFF data picture) never shows the night face
                showsNightFace = face !== main
                // A swap between the day face and the night face is not a new zip
                val daySwap = showsNightFace != styleShowsNightFace
                styleShowsNightFace = showsNightFace
                val colours = ColourLooks.choices { key, default -> sp.getString(key, default) } // PERSONAL PATCH
                val parsed = (if (showsNightFace) parsedNightJson else parsedJson).parse(face.json)
                optionsNow = designOptions.of(parsed) // PERSONAL PATCH: options
                val design = colourLooks.apply(parsed, colours) // PERSONAL PATCH: colours
                // PERSONAL PATCH: the looks whose conditions are true now (day, weather), see Looks
                val look = (if (showsNightFace) nightLooks else looks).apply(design) { key -> if (key == ValueMap.IS_DAY.key) (if (showDay) 1.0 else 0.0) else designValue(key) }
                json = look.json
                // ViewMap, FontMap, TrendArrowMap and DynProvider keep their state on enum entries,
                // which are process-wide, while several CustomWatchface instances can exist at once -
                // the live watch face, the editor's headless instance, and the one a complication
                // provider keeps warm to draw into a bitmap. Whoever initialised that state last owns
                // it, and it reflects *their* preferences: a render-only instance reports complication
                // slots as off (see prefBoolean), a live one does not.
                //
                // So an instance that finds it is not the owner cannot trust the cached state, however
                // unchanged its own json looks. Clearing jsonString forces the full re-init below.
                // Without this, switching between the code-based watch face and a WFF face leaves
                // whichever renders next drawing with the other one's configuration.
                if (styleOwner !== this) {
                    jsonString = ""
                    styleOwner = this
                }
                if (!sourceResData.isEquals(face.resData) || jsonString != face.json || styleLook != look.active || styleColours != colours) { // PERSONAL PATCH: colours, looks
                    sourceResData = face.resData
                    resDataMap = look.pictures(face.resData) // PERSONAL PATCH: looks
                    jsonString = face.json
                    styleLook = look.active // PERSONAL PATCH
                    styleColours = colours // PERSONAL PATCH
                    // The views now carry a different design. Anything holding pictures drawn from
                    // the previous one can tell by comparing this, without having to be told - see
                    // [styleId].
                    styleGeneration++
                    DynProvider.init(this, json)
                    FontMap.init(this)
                    ViewMap.init(this)
                    TrendArrowMap.init(this)
                    faceViewsChanged() // PERSONAL PATCH: the views of each layer, for the kept frames
                    binding.freetext1.text = ""
                    binding.freetext2.text = ""
                    binding.freetext3.text = ""
                    binding.freetext4.text = ""
                    // A different zip means the dial looks like something else, which the style
                    // schema the system caches its preview from does not say. Asked for inside this
                    // block, which only runs on a real change, since the system rate limits requests.
                    // Not for a swap between the day face and the night face: the preview shows the
                    // main face, and a swap happens at sunrise, at sunset and with the always-on look.
                    if (!daySwap) requestPreviewImageUpdate()
                    wake.setDesign(readWakeAnimation(json) { key -> resDataMap[key]?.toDrawable(resources) })
                    healthValues.faceWantsHeartRate = wake.readsHeartRate // PERSONAL PATCH: heart rate from the watch only for a design with `bpm`
                }
                if (checkPref()) {
                    DynProvider.init(this, json)
                }

                enableSecond = json.optBoolean(JsonKeys.ENABLESECOND.key) && sp.getBoolean(PrefMap.SHOW_SECOND.prefKey, PrefMap.SHOW_SECOND.defaultValue as Boolean)
                pointSize = json.optInt(JsonKeys.POINTSIZE.key, 2)
                dayNameFormat = json.optString(JsonKeys.DAYNAMEFORMAT.key, "E").takeIf { it.matches(Regex("E{1,4}")) } ?: "E"
                monthFormat = json.optString(JsonKeys.MONTHFORMAT.key, "MMM").takeIf { it.matches(Regex("M{1,4}")) } ?: "MMM"
                binding.dayName.text = dateUtil.dayNameString(renderNow(), dayNameFormat).substringBeforeLast(".") // Update dayName and month according to format on cwf loading // PERSONAL PATCH: renderNow
                binding.month.text = dateUtil.monthString(renderNow(), monthFormat).substringBeforeLast(".") // PERSONAL PATCH: renderNow
                val jsonColor = dynPref[json.optString(JsonKeys.DYNPREFCOLOR.key)] ?: json
                highColor = getColor(jsonColor.optString(JsonKeys.HIGHCOLOR.key), ContextCompat.getColor(this, R.color.dark_highColor))
                midColor = getColor(jsonColor.optString(JsonKeys.MIDCOLOR.key), ContextCompat.getColor(this, R.color.inrange))
                lowColor = getColor(jsonColor.optString(JsonKeys.LOWCOLOR.key), ContextCompat.getColor(this, R.color.low))
                lowBatColor = getColor(jsonColor.optString(JsonKeys.LOWBATCOLOR.key), ContextCompat.getColor(this, R.color.dark_uploaderBatteryEmpty))
                carbColor = getColor(jsonColor.optString(JsonKeys.CARBCOLOR.key), ContextCompat.getColor(this, R.color.carbs))
                basalBackgroundColor = getColor(jsonColor.optString(JsonKeys.BASALBACKGROUNDCOLOR.key), ContextCompat.getColor(this, R.color.basal_dark))
                basalCenterColor = getColor(jsonColor.optString(JsonKeys.BASALCENTERCOLOR.key), ContextCompat.getColor(this, R.color.basal_light))
                gridColor = getColor(jsonColor.optString(JsonKeys.GRIDCOLOR.key), Color.WHITE)
                glucoseLine = GlucoseLine.of(json.optInt(GlucoseLine.WIDTH_KEY), jsonColor.optString(GlucoseLine.COLOUR_KEY).takeIf { it.isNotEmpty() }?.let { getColor(it, midColor) }) // PERSONAL PATCH
                tempTargetProfileColor = getColor(jsonColor.optString(JsonKeys.TEMPTARGETPROFILECOLOR.key), Color.WHITE)
                tempTargetLoopColor = getColor(jsonColor.optString(JsonKeys.TEMPTARGETLOOPCOLOR.key), ContextCompat.getColor(this, R.color.dark_tempTarget_Loop))
                tempTargetColor = getColor(jsonColor.optString(JsonKeys.TEMPTARGETCOLOR.key), ContextCompat.getColor(this, R.color.dark_tempTarget))
                reservoirColor = getColor(jsonColor.optString(JsonKeys.RESERVOIRCOLOR.key), Color.WHITE)
                reservoirWarningColor = getColor(jsonColor.optString(JsonKeys.RESERVOIRWARNINGCOLOR.key), ContextCompat.getColor(this, R.color.dark_warning))
                reservoirUrgentColor = getColor(jsonColor.optString(JsonKeys.RESERVOIRURGENTCOLOR.key), ContextCompat.getColor(this, R.color.dark_alarm))
                // With the other CWF-wide values: `complicationStyle` is a transversal json section
                // like `metadata` or `dynPref`. Per-slot keys are read in customizeComplicationView.
                complicationStyle.init(json.optJSONObject(JsonKeys.COMPLICATIONSTYLE.key))
                enableExt1 = false
                enableExt2 = false
                binding.mainLayout.forEach { view ->
                    ViewMap.fromId(view.id)?.let { viewMap ->
                        when (view) {
                            is TextView                                 -> viewMap.customizeTextView(view, this)
                            is ImageView                                -> viewMap.customizeImageView(view, this)
                            is lecho.lib.hellocharts.view.LineChartView -> viewMap.customizeGraphView(view, this)
                            is FrameLayout                              -> viewMap.customizeComplicationView(view, this)
                            else                                        -> viewMap.customizeViewCommon(view, this)
                        }
                        if (viewMap.external == 1 && view.isVisible)
                            enableExt1 = true

                        if (viewMap.external == 2 && view.isVisible)
                            enableExt2 = true
                    }
                }
                manageSpecificViews()
            } catch (_: Exception) {
                aapsLogger.debug(LTag.WEAR, "Crash during Custom watch load")
                storeReads.wait(aapsLogger, "Recovering from a broken design") { // PERSONAL PATCH: a time limit
                    // A broken night face is dropped, the main face stays, and the phone is told
                    if (showsNightFace) {
                        complicationDataRepository.clearNightWatchface()
                        rxBus.send(EventWearToMobile(EventData.ActionClearNightWatchface(System.currentTimeMillis())))
                    } else if (designFilter == null) complicationDataRepository.storeCustomWatchface(defaultWatchface(true).customWatchfaceData, isDefault = false) // PERSONAL PATCH: designFilter, the broken design is then not the stored one, so the wearer's own design stays
                } // reload correct values to avoid crash of watchface
            }
        }
    }

    private fun updatePref(metadata: CwfMetadataMap) {
        val cwfAuthorization = metadata[CwfMetadataKey.CWF_AUTHORIZATION]?.toBooleanStrictOrNull()
        cwfAuthorization?.let { authorization ->
            if (authorization) {
                PrefMap.entries.forEach { pref ->
                    metadata[pref.metadataKey]?.toBooleanStrictOrNull()?.let { wanted ->
                        // Only when it actually changes. Writing a preference fires
                        // EventWearPreferenceChange, which asks for a refresh, which re-applies the
                        // style, which writes the preference again - a loop that produced 29
                        // preference events and 20 full layer rebuilds in a few minutes on a watch.
                        if (sp.getBoolean(pref.prefKey, pref.defaultValue as Boolean) != wanted)
                            sp.putBoolean(pref.prefKey, wanted)
                    }
                }
            }
        }
    }

    private fun defaultWatchface(externalViews: Boolean): EventData.ActionSetCustomWatchface {
        val metadata = JSONObject()
            .put(CwfMetadataKey.CWF_NAME.key, getString(app.aaps.core.interfaces.R.string.wear_default_watchface))
            .put(CwfMetadataKey.CWF_FILENAME.key, getString(app.aaps.core.interfaces.R.string.wear_default_watchface))
            .put(CwfMetadataKey.CWF_AUTHOR.key, "Philoul")
            .put(CwfMetadataKey.CWF_CREATED_AT.key, dateUtil.dateString(dateUtil.now()))
            .put(CwfMetadataKey.CWF_AUTHOR_VERSION.key, CUSTOM_VERSION)
            .put(CwfMetadataKey.CWF_VERSION.key, CUSTOM_VERSION)
            .put(CwfMetadataKey.CWF_COMMENT.key, if (externalViews) getString(app.aaps.core.interfaces.R.string.default_custom_watchface_external_comment) else getString(app.aaps.core.interfaces.R.string.default_custom_watchface_comment))
        val json = JSONObject()
            .put(JsonKeys.METADATA.key, metadata)
            .put(JsonKeys.HIGHCOLOR.key, String.format("#%06X", 0xFFFFFF and highColor))
            .put(JsonKeys.MIDCOLOR.key, String.format("#%06X", 0xFFFFFF and midColor))
            .put(JsonKeys.LOWCOLOR.key, String.format("#%06X", 0xFFFFFF and lowColor))
            .put(JsonKeys.LOWBATCOLOR.key, String.format("#%06X", 0xFFFFFF and lowBatColor))
            .put(JsonKeys.CARBCOLOR.key, String.format("#%06X", 0xFFFFFF and carbColor))
            .put(JsonKeys.BASALBACKGROUNDCOLOR.key, String.format("#%06X", 0xFFFFFF and basalBackgroundColor))
            .put(JsonKeys.BASALCENTERCOLOR.key, String.format("#%06X", 0xFFFFFF and basalCenterColor))
            .put(JsonKeys.GRIDCOLOR.key, String.format("#%06X", 0xFFFFFF and Color.WHITE))
            .put(JsonKeys.TEMPTARGETPROFILECOLOR.key, String.format("#%06X", 0xFFFFFF and Color.WHITE))
            .put(JsonKeys.TEMPTARGETLOOPCOLOR.key, String.format("#%06X", 0xFFFFFF and ContextCompat.getColor(this, R.color.dark_tempTarget_Loop)))
            .put(JsonKeys.TEMPTARGETCOLOR.key, String.format("#%06X", 0xFFFFFF and ContextCompat.getColor(this, R.color.dark_tempTarget)))
            .put(JsonKeys.RESERVOIRCOLOR.key, String.format("#%06X", 0xFFFFFF and Color.WHITE))
            .put(JsonKeys.RESERVOIRWARNINGCOLOR.key, String.format("#%06X", 0xFFFFFF and ContextCompat.getColor(this, R.color.dark_warning)))
            .put(JsonKeys.RESERVOIRURGENTCOLOR.key, String.format("#%06X", 0xFFFFFF and ContextCompat.getColor(this, R.color.dark_alarm)))
            .put(JsonKeys.POINTSIZE.key, 2)
            .put(JsonKeys.ENABLESECOND.key, true)
            .put(JsonKeys.COMPLICATIONSTYLE.key, JSONObject())

        binding.mainLayout.forEach { view ->
            val params = view.layoutParams as FrameLayout.LayoutParams
            ViewMap.fromId(view.id)?.let {
                if (it.external == 0 || externalViews) {
                    when (view) {
                        is TextView                                 ->
                            json.put(
                                it.key,
                                JSONObject()
                                    .put(JsonKeys.WIDTH.key, (params.width / zoomFactor).toInt())
                                    .put(JsonKeys.HEIGHT.key, (params.height / zoomFactor).toInt())
                                    .put(JsonKeys.TOPMARGIN.key, (params.topMargin / zoomFactor).toInt())
                                    .put(JsonKeys.LEFTMARGIN.key, (params.leftMargin / zoomFactor).toInt())
                                    .put(JsonKeys.ROTATION.key, view.rotation.toInt())
                                    .put(JsonKeys.VISIBILITY.key, getVisibility(view.visibility))
                                    .put(JsonKeys.TEXTSIZE.key, view.textSize.toInt())
                                    .put(JsonKeys.GRAVITY.key, GravityMap.key(view.gravity))
                                    .put(JsonKeys.FONT.key, FontMap.key())
                                    .put(JsonKeys.FONTSTYLE.key, StyleMap.key(view.typeface.style))
                                    .put(JsonKeys.FONTCOLOR.key, String.format("#%06X", 0xFFFFFF and view.currentTextColor))
                            )

                        // Complication placeholders (FrameLayout) get position/size/visibility here
                        // like any other view.
                        is ImageView, is FrameLayout, is lecho.lib.hellocharts.view.LineChartView ->
                            json.put(
                                it.key,
                                JSONObject()
                                    .put(JsonKeys.WIDTH.key, (params.width / zoomFactor).toInt())
                                    .put(JsonKeys.HEIGHT.key, (params.height / zoomFactor).toInt())
                                    .put(JsonKeys.TOPMARGIN.key, (params.topMargin / zoomFactor).toInt())
                                    .put(JsonKeys.LEFTMARGIN.key, (params.leftMargin / zoomFactor).toInt())
                                    .put(JsonKeys.VISIBILITY.key, getVisibility(view.visibility))
                            )
                    }
                }
            }
        }
        json.put(JsonKeys.DYNPREF.key, JSONObject())
        json.put(JsonKeys.DYNDATA.key, JSONObject())
        val metadataMap = ZipWatchfaceFormat.loadMetadata(json)
        val drawableDataMap: CwfResDataMap = mutableMapOf()
        getResourceByteArray(R.drawable.watchface_custom)?.let {
            drawableDataMap[ResFileMap.CUSTOM_WATCHFACE.fileName] = ResData(it, ResFormat.PNG)
        }
        return EventData.ActionSetCustomWatchface(CwfData(json.toString(4), metadataMap, drawableDataMap))
    }

    private fun setDefaultColors() {
        highColor = "#FFFF00".toColorInt()
        midColor = "#00FF00".toColorInt()
        lowColor = "#FF0000".toColorInt()
        carbColor = ContextCompat.getColor(this, R.color.carbs)
        basalBackgroundColor = ContextCompat.getColor(this, R.color.basal_dark)
        basalCenterColor = ContextCompat.getColor(this, R.color.basal_light)
        lowBatColor = ContextCompat.getColor(this, R.color.dark_uploaderBatteryEmpty)
        tempTargetProfileColor =  Color.WHITE
        tempTargetLoopColor =  ContextCompat.getColor(this, R.color.dark_tempTarget_Loop)
        tempTargetColor =  ContextCompat.getColor(this, R.color.dark_tempTarget)
        reservoirColor = Color.WHITE
        reservoirWarningColor = ContextCompat.getColor(this, R.color.dark_warning)
        reservoirUrgentColor = ContextCompat.getColor(this, R.color.dark_alarm)
        gridColor = Color.WHITE
    }

    /**
     * Reads a boolean watch preference, with one deliberate exception: a **render-only** instance
     * always reports the "Show complication N" toggles as **off**.
     *
     * A render-only instance draws into a Bitmap for an image complication and therefore has no
     * complication slots at all - the system only creates and feeds slots for a watch face it has
     * bound (see `_docs/CWF_WFF_Prompt.md`, section 7f). Reporting the toggles as off is simply
     * true for that instance, not a workaround.
     *
     * It matters far beyond hiding an empty box. The `complicationN` views in `activity_custom.xml`
     * are empty placeholders whose **visibility is the bridge** into the CWF design: a watch face
     * can use `dynPref` to show other views in the same place when a complication is switched off.
     * So this must be the single answer every reader gets, or the two halves disagree - the box
     * would vanish while its replacements stayed hidden, or the replacements would appear behind a
     * box that is still there. The three readers are [ViewMap.prefVisibility], [buildDynPrefs] and
     * [checkPref].
     */
    /**
     * The zip's own picture of itself, as stored bytes, or null if none is loaded yet.
     *
     * Every valid zip has one: `ZipWatchfaceFormat.loadCustomWatchface` rejects a zip whose
     * resources lack [ResFileMap.CUSTOM_WATCHFACE], because that is the image the phone's watch face
     * list shows. It is therefore the natural preview for anything that needs to depict this watch
     * face without drawing it - a complication picker, for instance, which must not trigger a render.
     *
     * Returned as encoded bytes rather than a decoded bitmap so the caller can hand them straight to
     * `Icon.createWithData` and skip decoding entirely.
     */
    fun previewImageBytes(): ByteArray? = resDataMap[ResFileMap.CUSTOM_WATCHFACE.fileName]?.value

    private fun prefBoolean(prefMap: PrefMap): Boolean =
        if (isRenderOnly && slotPainter == null && ComplicationMap.entries.any { it.showPref == prefMap }) false // PERSONAL PATCH: slotPainter, the phone preview draws its slots
        else sp.getBoolean(prefMap.prefKey, prefMap.defaultValue as Boolean)

    private fun setVisibility(visibility: String, pref: Boolean = true): Int = when (visibility) {
        JsonKeyValues.VISIBLE.key -> pref.toVisibility()
        else                      -> View.GONE
    }

    private fun getVisibility(visibility: Int): String = when (visibility) {
        View.VISIBLE -> JsonKeyValues.VISIBLE.key
        else         -> JsonKeyValues.GONE.key
    }

    private fun getResourceByteArray(resourceId: Int): ByteArray? {
        val inputStream = resources.openRawResource(resourceId)
        val byteArrayOutputStream = ByteArrayOutputStream()

        val buffer = ByteArray(1024)
        var count: Int
        while (inputStream.read(buffer).also { count = it } != -1) {
            byteArrayOutputStream.write(buffer, 0, count)
        }
        byteArrayOutputStream.close()
        inputStream.close()

        return byteArrayOutputStream.toByteArray()
    }

    private fun changeDrawableColor(color: Int): ColorFilter {
        val colorMatrix = ColorMatrix()
        colorMatrix.setSaturation(0f)

        colorMatrix.postConcat(
            ColorMatrix(
                floatArrayOf(
                    Color.red(color) / 255f, 0f, 0f, 0f, 0f,
                    0f, Color.green(color) / 255f, 0f, 0f, 0f,
                    0f, 0f, Color.blue(color) / 255f, 0f, 0f,
                    0f, 0f, 0f, Color.alpha(color) / 255f, 0f
                )
            )
        )
        return ColorMatrixColorFilter(colorMatrix)
    }

    // Matched on the part before '#' so a BG colour key can carry an alpha suffix - see
    // withDeclaredAlpha. A plain hex colour starts with '#', so its prefix is empty and never matches.
    private fun getColor(color: String, defaultColor: Int = Color.GRAY): Int =
        when (color.substringBefore('#')) {
            JsonKeyValues.BGCOLOR.key      -> bgColor(0).withDeclaredAlpha(color)
            JsonKeyValues.BGCOLOR_EXT1.key -> bgColor(1).withDeclaredAlpha(color)
            JsonKeyValues.BGCOLOR_EXT2.key -> bgColor(2).withDeclaredAlpha(color)
            else                           ->
                try {
                    color.toColorInt()
                } catch (_: Exception) {
                    defaultColor
                }
        }

    /**
     * This BG colour with the alpha a CWF appended to the key, or unchanged when it appended none:
     * `bgColor#80` is the BG colour at 50% opacity, plain `bgColor` keeps its own opacity.
     *
     * The alpha replaces rather than scales. A suffix that is not exactly two hex digits is ignored
     * rather than refused, like [getColor]'s own `catch`.
     */
    private fun Int.withDeclaredAlpha(color: String): Int =
        color.substringAfter('#', "").takeIf { it.length == 2 }?.toIntOrNull(16)
            ?.let { ColorUtils.setAlphaComponent(this, it) } ?: this

    private fun manageSpecificViews() {
        resolveBackgroundDrawable()
        updateSecondVisibility()
        setSecond() // Update second visibility for time view
        binding.timePeriod.visibility = (binding.timePeriod.isVisible && DateFormat.is24HourFormat(this).not()).toVisibility()
    }

    // background is drawn on the Canvas by onDraw() from a View kept outside mainLayout, so it paints
    // before complications without disturbing mainLayout's own draw order - see [backgroundView].
    // Resolved in the same setWatchfaceStyle() pass as everything else, so its BG-level-dependent
    // image never lags a tick behind the rest of the dial; onDraw() just paints the last result.
    private fun resolveBackgroundDrawable() {
        // Styled by the same call as every other image view, not a second implementation of it.
        ViewMap.BACKGROUND.customizeImageView(backgroundView, this)
        // Then forced to fill the dial and laid out by hand, since it has no parent to measure it. A
        // CWF must not be able to shrink or hide the layer that stops the previous frame ghosting.
        val size = (TEMPLE_RESOLUTION * zoomFactor).toInt()
        val spec = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        backgroundView.measure(spec, spec)
        backgroundView.layout(0, 0, size, size)
    }

    /**
     * Identity of each complication slot this watch face hosts: the [id] the framework knows it by and
     * the [preferenceKey] of the settings row that opens its data source picker. [ViewMap] points at
     * an entry instead of repeating an id, and the settings screens get the list through
     * [complicationSlots] instead of hardcoding rows of their own.
     *
     * **The ids are a stable public contract** - the system persists the chosen data source per (watch
     * face component, slot id) - so they must never change once shipped, and never be derived from an
     * enum ordinal.
     *
     * Identity only. Live per-slot state (a `ComplicationDrawable` and its invalidate callback) must
     * not live on an enum: entries are process-wide singletons while the editor runs a second, headless
     * CustomWatchface, so the two would share one drawable. That state stays in `ComplicationSlotState`.
     */
    private enum class ComplicationMap(
        override val id: Int,
        @StringRes override val preferenceKey: Int,
        @StringRes override val preferenceTitle: Int,
        /** The "Show Complication N" toggle that decides whether this slot is drawn at all. */
        val showPref: PrefMap,
        /**
         * Key of this slot's own [ComplicationTypePriority]. Separate from [preferenceKey], which
         * chooses *what* the slot shows, where this chooses *which kind of content* is asked for first.
         */
        @StringRes val typePriorityPrefKey: Int
    ) : ComplicationSlotInfo {

        COMPLICATION1(101, R.string.key_complication_1, R.string.pref_complication_1, PrefMap.SHOW_COMPLICATION_1, R.string.key_complication_type_priority_1),
        COMPLICATION2(102, R.string.key_complication_2, R.string.pref_complication_2, PrefMap.SHOW_COMPLICATION_2, R.string.key_complication_type_priority_2),
        COMPLICATION3(103, R.string.key_complication_3, R.string.pref_complication_3, PrefMap.SHOW_COMPLICATION_3, R.string.key_complication_type_priority_3),
        COMPLICATION4(104, R.string.key_complication_4, R.string.pref_complication_4, PrefMap.SHOW_COMPLICATION_4, R.string.key_complication_type_priority_4),
        COMPLICATION5(105, R.string.key_complication_5, R.string.pref_complication_5, PrefMap.SHOW_COMPLICATION_5, R.string.key_complication_type_priority_5)
    }

    private enum class ViewMap(
        val key: String,
        @IdRes val id: Int,
        val pref: PrefMap? = null,                  // PreMap key should be typeBool == true to manage visibility of associated View
        @IdRes val defaultDrawable: Int? = null,
        val customDrawable: ResFileMap? = null,
        val customHigh: ResFileMap? = null,
        val customLow: ResFileMap? = null,
        val external: Int = 0,
        /**
         * The complication slot this entry carries the geometry for, or null for every ordinary view.
         * Non-null marks the entry as a complication placeholder. [WatchFaceComplications] gets its
         * slot list from [ComplicationMap], so a new slot is one entry there plus one here.
         */
        val complication: ComplicationMap? = null
    ) {

        BACKGROUND(
            key = ViewKeys.BACKGROUND.key,
            // NO_ID because its View is not in mainLayout, so the loop that customizes views by id
            // must not find it - resolveBackgroundDrawable() styles it instead.
            id = View.NO_ID,
            defaultDrawable = R.drawable.background,
            customDrawable = ResFileMap.BACKGROUND,
            customHigh = ResFileMap.BACKGROUND_HIGH,
            customLow = ResFileMap.BACKGROUND_LOW
        ),
        // Plain FrameLayout placeholders carrying position/size/visibility/rotation for the real
        // ComplicationSlots (see customizeComplicationView). They draw nothing themselves - the
        // framework renders the complication onto the Canvas. Slot identity lives in ComplicationMap.
        COMPLICATION1(ViewKeys.COMPLICATION1.key, R.id.complication1, complication = ComplicationMap.COMPLICATION1),
        COMPLICATION2(ViewKeys.COMPLICATION2.key, R.id.complication2, complication = ComplicationMap.COMPLICATION2),
        COMPLICATION3(ViewKeys.COMPLICATION3.key, R.id.complication3, complication = ComplicationMap.COMPLICATION3),
        COMPLICATION4(ViewKeys.COMPLICATION4.key, R.id.complication4, complication = ComplicationMap.COMPLICATION4),
        COMPLICATION5(ViewKeys.COMPLICATION5.key, R.id.complication5, complication = ComplicationMap.COMPLICATION5),
        CHART(ViewKeys.CHART.key, R.id.chart),
        COVER_CHART(
            key = ViewKeys.COVER_CHART.key,
            id = R.id.cover_chart,
            customDrawable = ResFileMap.COVER_CHART,
            customHigh = ResFileMap.COVER_CHART_HIGH,
            customLow = ResFileMap.COVER_CHART_LOW
        ),
        FREETEXT1(ViewKeys.FREETEXT1.key, R.id.freetext1),
        FREETEXT2(ViewKeys.FREETEXT2.key, R.id.freetext2),
        FREETEXT3(ViewKeys.FREETEXT3.key, R.id.freetext3),
        FREETEXT4(ViewKeys.FREETEXT4.key, R.id.freetext4),
        PATIENT_NAME_EXT1(ViewKeys.PATIENT_NAME_EXT1.key, R.id.patient_name_ext1, external = 1),
        IOB1_EXT1(ViewKeys.IOB1_EXT1.key, R.id.iob1_ext1, PrefMap.SHOW_IOB, external = 1),
        IOB2_EXT1(ViewKeys.IOB2_EXT1.key, R.id.iob2_ext1, PrefMap.SHOW_IOB, external = 1),
        COB1_EXT1(ViewKeys.COB1_EXT1.key, R.id.cob1_ext1,PrefMap.SHOW_COB, external = 1),
        COB2_EXT1(ViewKeys.COB2_EXT1.key, R.id.cob2_ext1,PrefMap.SHOW_COB, external = 1),
        DELTA_EXT1(ViewKeys.DELTA_EXT1.key, R.id.delta_ext1,PrefMap.SHOW_DELTA, external = 1),
        AVG_DELTA_EXT1(ViewKeys.AVG_DELTA_EXT1.key, R.id.avg_delta_ext1, PrefMap.SHOW_AVG_DELTA, external = 1),
        TEMP_TARGET_EXT1(ViewKeys.TEMP_TARGET_EXT1.key, R.id.temp_target_ext1, PrefMap.SHOW_TEMP_TARGET, external = 1),
        RESERVOIR_EXT1(ViewKeys.RESERVOIR_EXT1.key, R.id.reservoir_ext1, PrefMap.SHOW_RESERVOIR_LEVEL, external = 1),
        RIG_BATTERY_EXT1(ViewKeys.RIG_BATTERY_EXT1.key, R.id.rig_battery_ext1, PrefMap.SHOW_RIG_BATTERY, external = 1),
        BASALRATE_EXT1(ViewKeys.BASALRATE_EXT1.key, R.id.basalRate_ext1, PrefMap.SHOW_TEMP_BASAL, external = 1),
        BGI_EXT1(ViewKeys.BGI_EXT1.key, R.id.bgi_ext1, PrefMap.SHOW_BGI, external = 1),
        STATUS_EXT1(ViewKeys.STATUS_EXT1.key, R.id.status_ext1, PrefMap.SHOW_LOOP_STATUS, external = 1),
        LOOP_EXT1(ViewKeys.LOOP_EXT1.key, R.id.loop_ext1, PrefMap.SHOW_LOOP_STATUS, external = 1),
        DIRECTION_EXT1(ViewKeys.DIRECTION_EXT1.key, R.id.direction_ext1, PrefMap.SHOW_DIRECTION, external = 1),
        TIMESTAMP_EXT1(ViewKeys.TIMESTAMP_EXT1.key, R.id.timestamp_ext1, PrefMap.SHOW_AGO, external = 1),
        SGV_EXT1(ViewKeys.SGV_EXT1.key, R.id.sgv_ext1, PrefMap.SHOW_BG, external = 1),
        PATIENT_NAME_EXT2(ViewKeys.PATIENT_NAME_EXT2.key, R.id.patient_name_ext2, external = 2),
        IOB1_EXT2(ViewKeys.IOB1_EXT2.key, R.id.iob1_ext2, PrefMap.SHOW_IOB, external = 2),
        IOB2_EXT2(ViewKeys.IOB2_EXT2.key, R.id.iob2_ext2, PrefMap.SHOW_IOB, external = 2),
        COB1_EXT2(ViewKeys.COB1_EXT2.key, R.id.cob1_ext2, PrefMap.SHOW_COB, external = 2),
        COB2_EXT2(ViewKeys.COB2_EXT2.key, R.id.cob2_ext2, PrefMap.SHOW_COB, external = 2),
        DELTA_EXT2(ViewKeys.DELTA_EXT2.key, R.id.delta_ext2, PrefMap.SHOW_DELTA, external = 2),
        AVG_DELTA_EXT2(ViewKeys.AVG_DELTA_EXT2.key, R.id.avg_delta_ext2, PrefMap.SHOW_AVG_DELTA, external = 2),
        TEMP_TARGET_EXT2(ViewKeys.TEMP_TARGET_EXT2.key, R.id.temp_target_ext2, PrefMap.SHOW_TEMP_TARGET, external = 2),
        RESERVOIR_EXT2(ViewKeys.RESERVOIR_EXT2.key, R.id.reservoir_ext2, PrefMap.SHOW_RESERVOIR_LEVEL, external = 2),
        RIG_BATTERY_EXT2(ViewKeys.RIG_BATTERY_EXT2.key, R.id.rig_battery_ext2, PrefMap.SHOW_RIG_BATTERY, external = 2),
        BASALRATE_EXT2(ViewKeys.BASALRATE_EXT2.key, R.id.basalRate_ext2, PrefMap.SHOW_TEMP_BASAL, external = 2),
        BGI_EXT2(ViewKeys.BGI_EXT2.key, R.id.bgi_ext2, PrefMap.SHOW_BGI, external = 2),
        STATUS_EXT2(ViewKeys.STATUS_EXT2.key, R.id.status_ext2, PrefMap.SHOW_LOOP_STATUS, external = 2),
        LOOP_EXT2(ViewKeys.LOOP_EXT2.key, R.id.loop_ext2, PrefMap.SHOW_LOOP_STATUS, external = 2),
        DIRECTION_EXT2(ViewKeys.DIRECTION_EXT2.key, R.id.direction_ext2, PrefMap.SHOW_DIRECTION, external = 2),
        TIMESTAMP_EXT2(ViewKeys.TIMESTAMP_EXT2.key, R.id.timestamp_ext2, PrefMap.SHOW_AGO, external = 2),
        SGV_EXT2(ViewKeys.SGV_EXT2.key, R.id.sgv_ext2, PrefMap.SHOW_BG, external = 2),
        PATIENT_NAME(ViewKeys.PATIENT_NAME.key, R.id.patient_name),
        IOB1(ViewKeys.IOB1.key, R.id.iob1, PrefMap.SHOW_IOB),
        IOB2(ViewKeys.IOB2.key, R.id.iob2, PrefMap.SHOW_IOB),
        COB1(ViewKeys.COB1.key, R.id.cob1, PrefMap.SHOW_COB),
        COB2(ViewKeys.COB2.key, R.id.cob2, PrefMap.SHOW_COB),
        DELTA(ViewKeys.DELTA.key, R.id.delta, PrefMap.SHOW_DELTA),
        AVG_DELTA(ViewKeys.AVG_DELTA.key, R.id.avg_delta, PrefMap.SHOW_AVG_DELTA),
        TEMP_TARGET(ViewKeys.TEMP_TARGET.key, R.id.temp_target, PrefMap.SHOW_TEMP_TARGET),
        RESERVOIR(ViewKeys.RESERVOIR.key, R.id.reservoir, PrefMap.SHOW_RESERVOIR_LEVEL),
        UPLOADER_BATTERY(ViewKeys.UPLOADER_BATTERY.key, R.id.uploader_battery, PrefMap.SHOW_UPLOADER_BATTERY),
        RIG_BATTERY(ViewKeys.RIG_BATTERY.key, R.id.rig_battery, PrefMap.SHOW_RIG_BATTERY),
        BASALRATE(ViewKeys.BASALRATE.key, R.id.basalRate, PrefMap.SHOW_TEMP_BASAL),
        BGI(ViewKeys.BGI.key, R.id.bgi, PrefMap.SHOW_BGI),
        STATUS(ViewKeys.STATUS.key, R.id.status, PrefMap.SHOW_LOOP_STATUS),
        TIME(ViewKeys.TIME.key, R.id.time),
        HOUR(ViewKeys.HOUR.key, R.id.hour),
        MINUTE(ViewKeys.MINUTE.key, R.id.minute),
        SECOND(ViewKeys.SECOND.key, R.id.second, PrefMap.SHOW_SECOND),
        TIMEPERIOD(ViewKeys.TIMEPERIOD.key, R.id.timePeriod),
        DAY_NAME(ViewKeys.DAY_NAME.key, R.id.day_name, PrefMap.SHOW_DATE),
        DAY(ViewKeys.DAY.key, R.id.day, PrefMap.SHOW_DATE),
        WEEK_NUMBER(ViewKeys.WEEK_NUMBER.key, R.id.week_number, PrefMap.SHOW_WEEK_NUMBER),
        MONTH(ViewKeys.MONTH.key, R.id.month, PrefMap.SHOW_DATE),
        LOOP(ViewKeys.LOOP.key, R.id.loop, PrefMap.SHOW_LOOP_STATUS),
        DIRECTION(ViewKeys.DIRECTION.key, R.id.direction, PrefMap.SHOW_DIRECTION),
        TIMESTAMP(ViewKeys.TIMESTAMP.key, R.id.timestamp, PrefMap.SHOW_AGO),
        SGV(ViewKeys.SGV.key, R.id.sgv, PrefMap.SHOW_BG),
        COVER_PLATE(
            key = ViewKeys.COVER_PLATE.key,
            id = R.id.cover_plate,
            defaultDrawable = R.drawable.simplified_dial,
            customDrawable = ResFileMap.COVER_PLATE,
            customHigh = ResFileMap.COVER_PLATE_HIGH,
            customLow = ResFileMap.COVER_PLATE_LOW
        ),
        HOUR_HAND(
            key = ViewKeys.HOUR_HAND.key,
            id = R.id.hour_hand,
            defaultDrawable = R.drawable.hour_hand,
            customDrawable = ResFileMap.HOUR_HAND,
            customHigh = ResFileMap.HOUR_HAND_HIGH,
            customLow = ResFileMap.HOUR_HAND_LOW
        ),
        MINUTE_HAND(
            key = ViewKeys.MINUTE_HAND.key,
            id = R.id.minute_hand,
            defaultDrawable = R.drawable.minute_hand,
            customDrawable = ResFileMap.MINUTE_HAND,
            customHigh = ResFileMap.MINUTE_HAND_HIGH,
            customLow = ResFileMap.MINUTE_HAND_LOW
        ),
        SECOND_HAND(
            key = ViewKeys.SECOND_HAND.key,
            id = R.id.second_hand,
            pref = PrefMap.SHOW_SECOND,
            defaultDrawable = R.drawable.second_hand,
            customDrawable = ResFileMap.SECOND_HAND,
            customHigh = ResFileMap.SECOND_HAND_HIGH,
            customLow = ResFileMap.SECOND_HAND_LOW
        );

        companion object {

            const val TRANSPARENT = "#00000000"
            fun init(cwf: CustomWatchface) = entries.forEach { view ->
                // load all customized drawable when new watchface is loaded
                view.rangeCustom = view.customDrawable?.let { cd -> cwf.resDataMap[cd.fileName]?.toDrawable(cwf.resources) }
                view.highCustom = view.customHigh?.let { cd -> cwf.resDataMap[cd.fileName]?.toDrawable(cwf.resources) }
                view.lowCustom = view.customLow?.let { cd -> cwf.resDataMap[cd.fileName]?.toDrawable(cwf.resources) }
                view.textDrawable = null // textDrawable not initialized here because it requires update of width and height first
                view.viewJson = cwf.json.optJSONObject(view.key)
                view.twinView = view.viewJson?.let { viewJson -> ViewMap.fromKey(viewJson.optString(JsonKeys.TWINVIEW.key)) }
            }

            fun fromId(id: Int): ViewMap? = entries.firstOrNull { it.id == id }
            fun fromKey(key: String?): ViewMap? = entries.firstOrNull { it.key == key }

            /**
             * Ring thickness in physical pixels for `RANGED_VALUE`/`GOAL_PROGRESS`, so a CWF can declare
             * it instead of getting the library's fixed hairline. Pure arithmetic - the json reads that
             * feed it happen in [customizeComplicationView], like every other key in that block.
             *
             * One unit convention: [ringWidth], [PROVISIONAL_RING_WIDTH] and [declaredWidth] are all
             * ints in the CWF's 400x400 space, so all take [zoomFactor] and nothing else, the same
             * conversion [customizeViewCommon] applies to every other view.
             * `ComplicationStyle.rangedValueRingWidth` is `@Px`, so the result is already in the right
             * unit. [ComplicationStyleValues.MIN_RING_WIDTH_PX] is in that unit too and is **not**
             * scaled: an absolute floor, not a design value.
             *
             * Do not switch the default to the library's `2dp`: `dp` is Android's own device conversion
             * and multiplying it by [zoomFactor] would apply two unrelated scaling schemes, while using
             * it unscaled would make ring width the one CWF dimension that does not scale with its slot.
             *
             * Rounds rather than truncates, matching `ComplicationSlot.computeBounds`.
             */
            fun ringWidthPx(declaredWidth: Int, ringWidth: Int?, zoomFactor: Double): Int {
                val slotWidthPx = declaredWidth * zoomFactor
                // Declared or defaulted, both are ints in the same 400x400 space as WIDTH/HEIGHT.
                val raw = (ringWidth ?: PROVISIONAL_RING_WIDTH) * zoomFactor
                // The ring is stroked centred on its arc, so anything wider than the slot would paint
                // outside the complication.
                val capped = if (slotWidthPx > 0) raw.coerceAtMost(slotWidthPx) else raw
                return (0.5 + capped).toInt().coerceAtLeast(ComplicationStyleValues.MIN_RING_WIDTH_PX)
            }
        }

        var width = 0
        var height = 0
        var left = 0
        var top = 0
        var viewJson: JSONObject? = null
        fun visibility(cwf: CustomWatchface): Int = viewJson?.let { cwf.setVisibility(it.optString(JsonKeys.VISIBILITY.key, JsonKeyValues.GONE.key), prefVisibility(cwf)) } ?: View.GONE
        var dynData: DynProvider? = null
        var rangeCustom: Drawable? = null
        var highCustom: Drawable? = null
        var lowCustom: Drawable? = null
        var textDrawable: Drawable? = null
        fun drawable(cwf: CustomWatchface): Drawable? = dynData?.getDrawable(cwf) ?: when (cwf.singleBg[0].sgvLevel) {
            1L   -> highCustom ?: rangeCustom
            0L   -> rangeCustom
            -1L  -> lowCustom ?: rangeCustom
            else -> rangeCustom
        }
        var twinView: ViewMap? = null
            get() = field ?: viewJson?.let { viewJson -> ViewMap.fromKey(viewJson.optString(JsonKeys.TWINVIEW.key)).also { twinView = it } }

        /**
         * The preference that gates this view: its own [pref], or, for a complication placeholder, the
         * one its slot carries - so slot id and "Show Complication N" stay together in [ComplicationMap].
         */
        val visibilityPref: PrefMap? get() = pref ?: complication?.showPref

        fun prefVisibility(cwf: CustomWatchface): Boolean = visibilityPref?.let { cwf.prefBoolean(it) } != false

        fun textDrawable(cwf: CustomWatchface): Drawable? = textDrawable
            ?: cwf.resDataMap[viewJson?.optString(JsonKeys.BACKGROUND.key)]?.toDrawable(cwf.resources, width, height)?.also { textDrawable = it }

        fun customizeViewCommon(view: View, cwf: CustomWatchface) {
            view.visibility = visibility(cwf)
            viewJson?.let { viewJson ->
                width = (viewJson.optInt(JsonKeys.WIDTH.key) * cwf.zoomFactor).toInt()
                height = (viewJson.optInt(JsonKeys.HEIGHT.key) * cwf.zoomFactor).toInt()
                left = (viewJson.optInt(JsonKeys.LEFTMARGIN.key) * cwf.zoomFactor).toInt()
                top = (viewJson.optInt(JsonKeys.TOPMARGIN.key) * cwf.zoomFactor).toInt()
                val params = FrameLayout.LayoutParams(width, height)
                dynData = DynProvider.getDyn(cwf, viewJson.optString(JsonKeys.DYNPREF.key), viewJson.optString(JsonKeys.DYNDATA.key), width, height, key)
                val topOffset = ((if (viewJson.optBoolean(JsonKeys.TOPOFFSET.key, false)) dynData?.getTopOffset(cwf) ?: 0 else 0) * cwf.zoomFactor).toInt()
                val topOffsetTwin = ((twinView?.let { if (it.visibility(cwf) != View.VISIBLE) viewJson.optInt(JsonKeys.TOPOFFSETTWINHIDDEN.key, 0) else 0 } ?: 0) * cwf.zoomFactor).toInt()
                val topOffsetStep = ((dynData?.getTopOffsetStep(cwf) ?: 0) * cwf.zoomFactor).toInt()
                params.topMargin = top + topOffset + topOffsetTwin + topOffsetStep
                val leftOffset = ((if (viewJson.optBoolean(JsonKeys.LEFTOFFSET.key, false)) dynData?.getLeftOffset(cwf) ?: 0 else 0) * cwf.zoomFactor).toInt()
                val leftOffsetTwin = ((twinView?.let { if (it.visibility(cwf) != View.VISIBLE) viewJson.optInt(JsonKeys.LEFTOFFSETTWINHIDDEN.key, 0) else 0 } ?: 0) * cwf.zoomFactor).toInt()
                val leftOffsetStep = ((dynData?.getLeftOffsetStep(cwf) ?: 0) * cwf.zoomFactor).toInt()
                params.leftMargin = left + leftOffset + leftOffsetTwin + leftOffsetStep
                cwf.restPlace(key, viewJson, params, leftOffset + leftOffsetTwin + leftOffsetStep, topOffset + topOffsetTwin + topOffsetStep) // PERSONAL PATCH: a view layer with `rest`
                view.layoutParams = params
                val rotationOffset = if (viewJson.optBoolean(JsonKeys.ROTATIONOFFSET.key, false)) dynData?.getRotationOffset(cwf)?.toFloat() ?: 0F else 0F
                val rotationOffsetStep = (dynData?.getRotationOffsetStep(cwf) ?: 0).toFloat()
                view.rotation = viewJson.optInt(JsonKeys.ROTATION.key).toFloat() + rotationOffset + rotationOffsetStep
                cwf.restLook(key, view) // PERSONAL PATCH: a view layer with `rest`
            }
        }

        /**
         * The complication-placeholder counterpart of [customizeTextView] and friends.
         *
         * Position/size/visibility/rotation are not applied to the complication itself here -
         * [customizeViewCommon] writes them onto the placeholder view and
         * `CustomWatchface.complicationRender` reads them back per frame. What is left is the styling
         * `ComplicationDrawable` accepts at any time.
         *
         * Every key of the per-slot json block is read here off [viewJson], like [customizeTextView]
         * reads its own. The one difference is where each chain ends: at the CWF-wide
         * `complicationStyle` section rather than at a literal.
         */
        fun customizeComplicationView(view: FrameLayout, cwf: CustomWatchface) {
            // Called first and unconditionally, and nothing below may short-circuit it: it gives a
            // complication every geometry behaviour an ordinary view has, and builds dynData, which
            // the reads below depend on.
            customizeViewCommon(view, cwf)
            val state = complication?.let { cwf.complications.stateFor(it.id) } ?: return
            val global = cwf.complicationStyle
            // Each chain: this slot's dynData step (only where DynProvider exposes one), then this
            // slot's own json key, then the CWF-wide complicationStyle value. dynData is the instance
            // customizeViewCommon just built from this block's DYNPREF/DYNDATA.
            val textColor = dynData?.getFontColorStep(cwf)
                ?: viewJson?.optString(JsonKeys.FONTCOLOR.key)?.takeIf { it.isNotEmpty() }?.let { cwf.getColor(it, global.fontColor) }
                ?: global.fontColor
            // No getTitleColorStep/getIconColorStep on DynProvider, so these two start at the json.
            val titleColor = viewJson?.optString(JsonKeys.FONTTITLECOLOR.key)?.takeIf { it.isNotEmpty() }
                ?.let { cwf.getColor(it, global.titleColor) } ?: global.titleColor
            // ICONCOLOR wins; without it the icon follows this slot's own text colour; only if neither
            // is declared does the global value apply.
            val iconColor = viewJson?.optString(JsonKeys.ICONCOLOR.key)?.takeIf { it.isNotEmpty() }?.let { cwf.getColor(it, global.iconColor) }
                ?: viewJson?.optString(JsonKeys.FONTCOLOR.key)?.takeIf { it.isNotEmpty() }?.let { cwf.getColor(it, global.iconColor) }
                ?: global.iconColor
            // `has` rather than the emptiness test used above: a COLOR key present but empty resolves
            // through getColor's own default instead of falling back. COLOR alone behaves this way.
            val backgroundColor = dynData?.getColorStep(cwf)
                ?: viewJson?.let { json -> if (json.has(JsonKeys.COLOR.key)) cwf.getColor(json.optString(JsonKeys.COLOR.key)) else null }
                ?: global.backgroundColor
            val textTypeface = typefaceOf(viewJson, JsonKeys.FONT.key, JsonKeys.FONTSTYLE.key, global.font)
            val titleTypeface = typefaceOf(viewJson, JsonKeys.FONTTITLE.key, JsonKeys.TITLESTYLE.key, global.titleFont)
            // Sizes are @Px upper bounds - TextRenderer shrinks to fit - so they take the same
            // zoomFactor scaling as every other CWF dimension. The global values arrive already scaled.
            val textSize = (dynData?.getTextSizeStep(cwf) ?: viewJson?.optInt(JsonKeys.TEXTSIZE.key)?.takeIf { it > 0 })
                ?.let { (it * cwf.zoomFactor).toInt() } ?: global.textSize
            val titleSize = viewJson?.optInt(JsonKeys.TITLESIZE.key)?.takeIf { it > 0 }
                ?.let { (it * cwf.zoomFactor).toInt() } ?: global.titleSize
            val borderRadius = viewJson?.optInt(JsonKeys.BORDERRADIUS.key)?.takeIf { it > 0 }
                ?.let { (it * cwf.zoomFactor).toInt() } ?: global.borderRadius
            val borderColor = viewJson?.optString(JsonKeys.BORDERCOLOR.key)?.takeIf { it.isNotEmpty() }
                ?.let { cwf.getColor(it, Color.TRANSPARENT) } ?: global.borderColor
            val borderWidth = viewJson?.optInt(JsonKeys.BORDERWIDTH.key)?.takeIf { it > 0 }
                ?.let { (it * cwf.zoomFactor).toInt() } ?: global.borderWidth
            val ringWidth = ringWidthPx(
                viewJson?.optInt(JsonKeys.WIDTH.key) ?: 0,
                viewJson?.optInt(JsonKeys.RINGWIDTH.key)?.takeIf { it > 0 } ?: global.ringWidth,
                cwf.zoomFactor
            )
            val ringPrimaryColor = viewJson?.optString(JsonKeys.RINGPRIMARYCOLOR.key)?.takeIf { it.isNotEmpty() }
                ?.let { cwf.getColor(it) } ?: global.ringPrimaryColor
            val ringSecondaryColor = viewJson?.optString(JsonKeys.RINGSECONDARYCOLOR.key)?.takeIf { it.isNotEmpty() }
                ?.let { cwf.getColor(it) } ?: global.ringSecondaryColor
            state.style = ComplicationStyleValues(
                textColor = textColor,
                titleColor = titleColor,
                iconColor = iconColor,
                backgroundColor = backgroundColor,
                textTypeface = textTypeface,
                titleTypeface = titleTypeface,
                borderRadius = borderRadius,
                ringWidth = ringWidth,
                textSize = textSize,
                titleSize = titleSize,
                ringPrimaryColor = ringPrimaryColor,
                ringSecondaryColor = ringSecondaryColor,
                borderColor = borderColor,
                borderWidth = borderWidth
            )
            state.applyStyle()
            // Not part of the style values: nothing in ComplicationDrawable holds it, our renderer
            // reads it per frame. Same cascade - this slot, the CWF-wide block, then the library.
            state.imageFit = ImageFitMap.fit(viewJson?.optString(JsonKeys.IMAGEFIT.key), global.imageFit)
            // Only an ICONCOLOR actually written by the CWF counts, here or CWF-wide - not the
            // FONTCOLOR that iconColor falls back to. This flag is what allows a provider's untintable
            // small image to be dropped for the tintable icon, and a text colour never asked for that.
            state.iconColorRequested = viewJson?.optString(JsonKeys.ICONCOLOR.key)?.isNotEmpty() == true || global.iconColorRequested
        }

        fun customizeTextView(view: TextView, cwf: CustomWatchface) {
            customizeViewCommon(view, cwf)
            viewJson?.let { viewJson ->
                view.setTextSize(TypedValue.COMPLEX_UNIT_PX, ((dynData?.getTextSizeStep(cwf) ?: viewJson.optInt(JsonKeys.TEXTSIZE.key, 22)) * cwf.zoomFactor).toFloat())
                view.gravity = GravityMap.gravity(viewJson.optString(JsonKeys.GRAVITY.key, GravityMap.CENTER.key))
                view.setTypeface(
                    FontMap.font(viewJson.optString(JsonKeys.FONT.key, FontMap.DEFAULT.key)),
                    StyleMap.style(viewJson.optString(JsonKeys.FONTSTYLE.key, StyleMap.NORMAL.key))
                )
                view.setTextColor(dynData?.getFontColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.FONTCOLOR.key)))
                view.isAllCaps = viewJson.optBoolean(JsonKeys.ALLCAPS.key)
                if (viewJson.has(JsonKeys.TEXTVALUE.key) || viewJson.has(JsonKeys.DYNVALUE.key) || (dynData?.stepTextValue ?: 0) > 0) {
                    if (viewJson.has(JsonKeys.DYNVALUE.key)) {
                        dynData?.getDynValue(viewJson.optBoolean(JsonKeys.DYNVALUE.key, false), cwf)?.let {
                            try {   // try - catch block if wrong format provided not consistent with double values, to avoid crash
                                view.text = DesignTimeText.of(dynData?.getTextValueStep(cwf) ?: viewJson.optString(JsonKeys.TEXTVALUE.key, "%.0f"), it, cwf.dateUtil::timeString) // PERSONAL PATCH: "@time"
                                    ?: String.format(cwf.context.resources.configuration.locales[0], dynData?.getTextValueStep(cwf) ?: viewJson.optString(JsonKeys.TEXTVALUE.key, "%.0f"), it)
                            } catch (_: Exception) {
                                view.text = String.format(cwf.context.resources.configuration.locales[0], "%.0f", it)
                            }
                        } ?: apply {
                            view.text = dynData?.getTextValueStep(cwf) ?: viewJson.optString(JsonKeys.TEXTVALUE.key)
                        }
                    } else {
                        view.text = dynData?.getTextValueStep(cwf) ?: viewJson.optString(JsonKeys.TEXTVALUE.key)
                    }
                }
                (cwf.viewImage(key, viewJson, width, height) ?: dynData?.getDrawable(cwf) ?: textDrawable(cwf))?.let { // PERSONAL PATCH: viewImage
                    if (viewJson.has(JsonKeys.COLOR.key) || (dynData?.stepColor ?: 0) > 0)           // Note only works on bitmap (png or jpg)  not for svg files
                        it.colorFilter = cwf.changeDrawableColor(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key)))
                    else
                        it.clearColorFilter()
                    view.background = it
                } ?: apply {                                                    // if no drawable loaded either background key or dynData, then apply color to text background
                    view.setBackgroundColor(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key, TRANSPARENT), Color.TRANSPARENT))
                }
            } ?: apply { view.text = "" }
        }

        fun customizeImageView(view: ImageView, cwf: CustomWatchface) {
            customizeViewCommon(view, cwf)
            view.clearColorFilter()
            viewJson?.let { viewJson ->
                drawable(cwf)?.let {
                    if (viewJson.has(JsonKeys.COLOR.key) || (dynData?.stepColor ?: 0) > 0)        // Note only works on bitmap (png or jpg) not for svg files
                        it.colorFilter = cwf.changeDrawableColor(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key)))
                    else
                        it.clearColorFilter()
                    view.setImageDrawable(it)
                } ?: apply {
                    view.setImageDrawable(defaultDrawable?.let { ResourcesCompat.getDrawable(cwf.resources, it, cwf.theme) })
                    if (viewJson.has(JsonKeys.COLOR.key) || (dynData?.stepColor ?: 0) > 0)       // works on XML included into res files
                        view.setColorFilter(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key)))
                    else
                        view.clearColorFilter()
                }
                if (view.drawable == null)                                              // if no drawable (either default, hardcoded or dynData, then apply color to background
                    view.setBackgroundColor(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key, TRANSPARENT), Color.TRANSPARENT))
            }
        }

        fun customizeGraphView(view: lecho.lib.hellocharts.view.LineChartView, cwf: CustomWatchface) {
            customizeViewCommon(view, cwf)
            viewJson?.let { viewJson ->
                (dynData?.getDrawable(cwf) ?: textDrawable(cwf))?.let {
                    if (viewJson.has(JsonKeys.COLOR.key) || (dynData?.stepColor ?: 0) > 0)        // Note only works on bitmap (png or jpg) not for svg files
                        it.colorFilter = cwf.changeDrawableColor(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key)))
                    else
                        it.clearColorFilter()
                    view.background = it
                } ?: apply {                                                // if no drawable loaded, then apply color to background
                    view.setBackgroundColor(dynData?.getColorStep(cwf) ?: cwf.getColor(viewJson.optString(JsonKeys.COLOR.key, TRANSPARENT), Color.TRANSPARENT))
                }
            }
        }
    }

    private enum class TrendArrowMap(val symbol: String, @DrawableRes val icon: Int, val customDrawable: ResFileMap?, val dynValue: Double) {
        NONE("??", R.drawable.ic_invalid, ResFileMap.ARROW_NONE, 0.0),
        TRIPLE_UP("X", R.drawable.ic_doubleup, ResFileMap.ARROW_DOUBLE_UP, 7.0),
        DOUBLE_UP("\u21c8", R.drawable.ic_doubleup, ResFileMap.ARROW_DOUBLE_UP, 7.0),
        SINGLE_UP("\u2191", R.drawable.ic_singleup, ResFileMap.ARROW_SINGLE_UP, 6.0),
        FORTY_FIVE_UP("\u2197", R.drawable.ic_fortyfiveup, ResFileMap.ARROW_FORTY_FIVE_UP, 5.0),
        FLAT("\u2192", R.drawable.ic_flat, ResFileMap.ARROW_FLAT, 4.0),
        FORTY_FIVE_DOWN("\u2198", R.drawable.ic_fortyfivedown, ResFileMap.ARROW_FORTY_FIVE_DOWN, 3.0),
        SINGLE_DOWN("\u2193", R.drawable.ic_singledown, ResFileMap.ARROW_SINGLE_DOWN, 2.0),
        DOUBLE_DOWN("\u21ca", R.drawable.ic_doubledown, ResFileMap.ARROW_DOUBLE_DOWN, 1.0),
        TRIPLE_DOWN("X", R.drawable.ic_doubledown, ResFileMap.ARROW_DOUBLE_DOWN, 1.0);

        companion object {

            fun init(cwf: CustomWatchface) = entries.forEach { trendArrow ->
                trendArrow.arrowCustom = trendArrow.customDrawable?.let { cwf.resDataMap[it.fileName]?.toDrawable(cwf.resources) } ?: ResourcesCompat.getDrawable(cwf.resources, trendArrow.icon, cwf.theme)
            }

            fun drawable(singleBg: EventData.SingleBg) = entries.firstOrNull { it.symbol == singleBg.slopeArrow }?.arrowCustom ?: NONE.arrowCustom
            fun value(singleBg: EventData.SingleBg) = entries.firstOrNull { it.symbol == singleBg.slopeArrow }?.dynValue ?: NONE.dynValue
        }

        var arrowCustom: Drawable? = null
    }

    private enum class GravityMap(val key: String, val gravity: Int) {

        CENTER(JsonKeyValues.CENTER.key, Gravity.CENTER),
        LEFT(JsonKeyValues.LEFT.key, Gravity.START),
        RIGHT(JsonKeyValues.RIGHT.key, Gravity.END);

        companion object {

            fun gravity(key: String?) = entries.firstOrNull { it.key == key }?.gravity ?: CENTER.gravity
            fun key(gravity: Int) = entries.firstOrNull { it.gravity == gravity }?.key ?: CENTER.key
        }
    }

    private enum class FontMap(val key: String, var font: Typeface, @FontRes val fontResources: Int? = null) {
        SANS_SERIF(JsonKeyValues.SANS_SERIF.key, Typeface.SANS_SERIF),
        DEFAULT(JsonKeyValues.DEFAULT.key, Typeface.DEFAULT),
        DEFAULT_BOLD(JsonKeyValues.DEFAULT_BOLD.key, Typeface.DEFAULT_BOLD),
        MONOSPACE(JsonKeyValues.MONOSPACE.key, Typeface.MONOSPACE),
        SERIF(JsonKeyValues.SERIF.key, Typeface.SERIF),
        ROBOTO_CONDENSED_BOLD(JsonKeyValues.ROBOTO_CONDENSED_BOLD.key, Typeface.DEFAULT, R.font.roboto_condensed_bold),
        ROBOTO_CONDENSED_LIGHT(JsonKeyValues.ROBOTO_CONDENSED_LIGHT.key, Typeface.DEFAULT, R.font.roboto_condensed_light),
        ROBOTO_CONDENSED_REGULAR(JsonKeyValues.ROBOTO_CONDENSED_REGULAR.key, Typeface.DEFAULT, R.font.roboto_condensed_regular),
        ROBOTO_SLAB_LIGHT(JsonKeyValues.ROBOTO_SLAB_LIGHT.key, Typeface.DEFAULT, R.font.roboto_slab_light);

        companion object {

            private val customFonts = mutableMapOf<String, Typeface>()
            fun init(cwf: CustomWatchface) {
                customFonts.clear()
                entries.forEach { fontMap ->
                    customFonts[fontMap.key.lowercase()] = fontMap.fontResources?.let { fontResource ->
                        ResourcesCompat.getFont(cwf.context, fontResource)
                    } ?: fontMap.font
                }
                cwf.resDataMap.filter { (_, resData) ->
                    resData.format == ResFormat.TTF || resData.format == ResFormat.OTF
                }.forEach { (key, resData) ->
                    customFonts[key.lowercase()] = resData.toTypeface() ?: Typeface.DEFAULT
                }
            }

            fun font(key: String) = customFonts[key.lowercase()] ?: DEFAULT.font
            fun key() = DEFAULT.key
        }
    }

    /**
     * The CWF json vocabulary for [ComplicationImageFit] - the `imageFit` key of a complication block
     * or of the CWF-wide `complicationStyle` block.
     */
    private enum class ImageFitMap(val key: String, val fit: ComplicationImageFit) {
        FIT_CENTER(JsonKeyValues.FIT_CENTER.key, ComplicationImageFit.FIT_CENTER),
        CENTER_CROP(JsonKeyValues.CENTER_CROP.key, ComplicationImageFit.CENTER_CROP),
        FIT_XY(JsonKeyValues.FIT_XY.key, ComplicationImageFit.FIT_XY);

        companion object {

            /** [default] for an absent, empty or unknown value, so a typo never changes the layout. */
            fun fit(key: String?, default: ComplicationImageFit) =
                key?.takeIf { it.isNotEmpty() }?.let { value -> entries.firstOrNull { it.key == value }?.fit } ?: default
        }
    }

    private enum class StyleMap(val key: String, val style: Int) {
        NORMAL(JsonKeyValues.NORMAL.key, Typeface.NORMAL),
        BOLD(JsonKeyValues.BOLD.key, Typeface.BOLD),
        BOLD_ITALIC(JsonKeyValues.BOLD_ITALIC.key, Typeface.BOLD_ITALIC),
        ITALIC(JsonKeyValues.ITALIC.key, Typeface.ITALIC);

        companion object {

            fun style(key: String?) = entries.firstOrNull { it.key == key }?.style ?: NORMAL.style
            fun key(style: Int) = entries.firstOrNull { it.style == style }?.key ?: NORMAL.key
        }
    }

    // This class contains mapping between keys used within JSON of Custom Watchface and preferences
    // Note defaultValue should be identical to default value in XML file,
    // defaultValue Type set to Any for future updates (Boolean or String) (key_digital_style_frame_style, key_digital_style_frame_color are strings...)
    private enum class PrefMap(
        val key: String,
        @StringRes val prefKey: Int,
        val defaultValue: Any,
        val typeBool: Boolean,
        /**
         * Row label for the few preferences [CwfMetadataKey] does not name - see [title], which is
         * where every other one gets its label from. Null also means "no row at all": [PREF_UNITS]
         * is pushed from the phone, never chosen on the watch.
         */
        @StringRes private val localTitle: Int? = null
    ) {

        SHOW_IOB(CwfMetadataKey.CWF_PREF_WATCH_SHOW_IOB.key, R.string.key_show_iob, true, true),
        SHOW_COMPLICATION_1(CwfMetadataKey.CWF_PREF_WATCH_SHOW_COMPLICATION1.key, R.string.key_show_complication_1, false, true),
        SHOW_COMPLICATION_2(CwfMetadataKey.CWF_PREF_WATCH_SHOW_COMPLICATION2.key, R.string.key_show_complication_2, false, true),
        SHOW_COMPLICATION_3(CwfMetadataKey.CWF_PREF_WATCH_SHOW_COMPLICATION3.key, R.string.key_show_complication_3, false, true),
        SHOW_COMPLICATION_4(CwfMetadataKey.CWF_PREF_WATCH_SHOW_COMPLICATION4.key, R.string.key_show_complication_4, false, true),
        SHOW_COMPLICATION_5(CwfMetadataKey.CWF_PREF_WATCH_SHOW_COMPLICATION5.key, R.string.key_show_complication_5, false, true),
        SHOW_DETAILED_IOB(CwfMetadataKey.CWF_PREF_WATCH_SHOW_DETAILED_IOB.key, R.string.key_show_detailed_iob, false, true),
        SHOW_COB(CwfMetadataKey.CWF_PREF_WATCH_SHOW_COB.key, R.string.key_show_cob, true, true),
        SHOW_DELTA(CwfMetadataKey.CWF_PREF_WATCH_SHOW_DELTA.key, R.string.key_show_delta, true, true),
        SHOW_AVG_DELTA(CwfMetadataKey.CWF_PREF_WATCH_SHOW_AVG_DELTA.key, R.string.key_show_avg_delta, true, true),
        SHOW_TEMP_TARGET(CwfMetadataKey.CWF_PREF_WATCH_SHOW_TEMP_TARGET.key, R.string.key_show_temp_target, true, true),
        SHOW_RESERVOIR_LEVEL(CwfMetadataKey.CWF_PREF_WATCH_SHOW_RESERVOIR_LEVEL.key, R.string.key_show_reservoir_level, true, true),
        SHOW_DETAILED_DELTA(CwfMetadataKey.CWF_PREF_WATCH_SHOW_DETAILED_DELTA.key, R.string.key_show_detailed_delta, false, true),
        SHOW_UPLOADER_BATTERY(CwfMetadataKey.CWF_PREF_WATCH_SHOW_UPLOADER_BATTERY.key, R.string.key_show_uploader_battery, true, true),
        SHOW_RIG_BATTERY(CwfMetadataKey.CWF_PREF_WATCH_SHOW_RIG_BATTERY.key, R.string.key_show_rig_battery, false, true),
        SHOW_TEMP_BASAL(CwfMetadataKey.CWF_PREF_WATCH_SHOW_TEMP_BASAL.key, R.string.key_show_temp_basal, true, true),
        SHOW_DIRECTION(CwfMetadataKey.CWF_PREF_WATCH_SHOW_DIRECTION.key, R.string.key_show_direction, true, true),
        SHOW_AGO(CwfMetadataKey.CWF_PREF_WATCH_SHOW_AGO.key, R.string.key_show_ago, true, true),
        SHOW_BG(CwfMetadataKey.CWF_PREF_WATCH_SHOW_BG.key, R.string.key_show_bg, true, true),
        SHOW_BGI(CwfMetadataKey.CWF_PREF_WATCH_SHOW_BGI.key, R.string.key_show_bgi, false, true),
        SHOW_LOOP_STATUS(CwfMetadataKey.CWF_PREF_WATCH_SHOW_LOOP_STATUS.key, R.string.key_show_external_status, true, true),
        SHOW_WEEK_NUMBER(CwfMetadataKey.CWF_PREF_WATCH_SHOW_WEEK_NUMBER.key, R.string.key_show_week_number, false, true),
        SHOW_DATE(CwfMetadataKey.CWF_PREF_WATCH_SHOW_DATE.key, R.string.key_show_date, false, true),
        SHOW_SECOND(CwfMetadataKey.CWF_PREF_WATCH_SHOW_SECONDS.key, R.string.key_show_seconds, true, true),
        PREF_UNITS(JsonKeyValues.PREF_UNITS.key, R.string.key_units_mgdl, true, true),
        PREF_DARK(JsonKeyValues.PREF_DARK.key, R.string.key_dark, true, true, R.string.pref_dark),
        PREF_MATCH_DIVIDER(JsonKeyValues.PREF_MATCH_DIVIDER.key, R.string.key_match_divider, false, true, R.string.pref_matching_divider);

        /**
         * The CWF metadata entry that names this preference, or null for the few watch preferences a
         * zip cannot carry in its metadata - those are named by [JsonKeyValues] instead.
         */
        val metadataKey: CwfMetadataKey? get() = CwfMetadataKey.fromKey(key)

        /**
         * The label of this preference's row on the settings screen, or null when it has no row. Taken
         * from [metadataKey] wherever there is one, so a preference is labelled by the same string the
         * phone shows for it. See `CustomWatchfaceConfigurationFragment`, which builds the screen.
         */
        @get:StringRes val title: Int? get() =
            (metadataKey?.label as? TextRef.Named)?.let { InterfacesStringIds.idOf(it.name) } ?: localTitle

        var value: String = ""

        companion object {

            fun fromKey(key: String) = entries.firstOrNull { it.key == key }
        }
    }

    private enum class ValueMap(val key: String, val min: Double, val max: Double) {
        NONE("", 0.0, 0.0),
        SGV(ViewKeys.SGV.key, 39.0, 400.0),
        SGV_LEVEL(JsonKeyValues.SGV_LEVEL.key, -1.0, 1.0),
        DIRECTION(ViewKeys.DIRECTION.key, 1.0, 7.0),
        DELTA(ViewKeys.DELTA.key, -25.0, 25.0),
        AVG_DELTA(ViewKeys.AVG_DELTA.key, -25.0, 25.0),
        TEMP_TARGET(ViewKeys.TEMP_TARGET.key, 0.0, 2.0),
        RESERVOIR(ViewKeys.RESERVOIR.key, 0.0, 500.0),
        RESERVOIR_LEVEL(JsonKeyValues.RESERVOIR_LEVEL.key, 0.0, 2.0),
        UPLOADER_BATTERY(ViewKeys.UPLOADER_BATTERY.key, 0.0, 100.0),
        RIG_BATTERY(ViewKeys.RIG_BATTERY.key, 0.0, 100.0),
        TIMESTAMP(ViewKeys.TIMESTAMP.key, 0.0, 60.0),
        LOOP(ViewKeys.LOOP.key, 0.0, 28.0),
        DAY(ViewKeys.DAY.key, 1.0, 31.0),
        DAY_NAME(ViewKeys.DAY_NAME.key, 1.0, 7.0),
        MONTH(ViewKeys.MONTH.key, 1.0, 12.0),
        WEEK_NUMBER(ViewKeys.WEEK_NUMBER.key, 1.0, 53.0),
        SGV_EXT1(ViewKeys.SGV_EXT1.key, 39.0, 400.0),
        SGV_LEVEL_EXT1(JsonKeyValues.SGV_LEVEL_EXT1.key, -1.0, 1.0),
        DIRECTION_EXT1(ViewKeys.DIRECTION_EXT1.key, 1.0, 7.0),
        DELTA_EXT1(ViewKeys.DELTA_EXT1.key, -25.0, 25.0),
        AVG_DELTA_EXT1(ViewKeys.AVG_DELTA_EXT1.key, -25.0, 25.0),
        TEMP_TARGET_EXT1(ViewKeys.TEMP_TARGET_EXT1.key, 0.0, 2.0),
        RESERVOIR_EXT1(ViewKeys.RESERVOIR_EXT1.key, 0.0, 500.0),
        RESERVOIR_LEVEL_EXT1(JsonKeyValues.RESERVOIR_LEVEL_EXT1.key, 0.0, 2.0),
        RIG_BATTERY_EXT1(ViewKeys.RIG_BATTERY_EXT1.key, 0.0, 100.0),
        TIMESTAMP_EXT1(ViewKeys.TIMESTAMP_EXT1.key, 0.0, 60.0),
        LOOP_EXT1(ViewKeys.LOOP_EXT1.key, 0.0, 28.0),
        SGV_EXT2(ViewKeys.SGV_EXT2.key, 39.0, 400.0),
        SGV_LEVEL_EXT2(JsonKeyValues.SGV_LEVEL_EXT2.key, -1.0, 1.0),
        DIRECTION_EXT2(ViewKeys.DIRECTION_EXT2.key, 1.0, 7.0),
        DELTA_EXT2(ViewKeys.DELTA_EXT2.key, -25.0, 25.0),
        AVG_DELTA_EXT2(ViewKeys.AVG_DELTA_EXT2.key, -25.0, 25.0),
        TEMP_TARGET_EXT2(ViewKeys.TEMP_TARGET_EXT2.key, 0.0, 2.0),
        RESERVOIR_EXT2(ViewKeys.RESERVOIR_EXT2.key, 0.0, 500.0),
        RESERVOIR_LEVEL_EXT2(JsonKeyValues.RESERVOIR_LEVEL_EXT2.key, 0.0, 2.0),
        RIG_BATTERY_EXT2(ViewKeys.RIG_BATTERY_EXT2.key, 0.0, 100.0),
        TIMESTAMP_EXT2(ViewKeys.TIMESTAMP_EXT2.key, 0.0, 60.0),
        LOOP_EXT2(ViewKeys.LOOP_EXT2.key, 0.0, 28.0),
        WATCH_BATTERY(WatchBatteryLevel.KEY, 0.0, 100.0), // PERSONAL PATCH
        MOON_PHASE(JsonKeyValues.MOON_PHASE.key, 0.0, 1.0),
        SUN_PROGRESS(JsonKeyValues.SUN_PROGRESS.key, 0.0, 1.0),
        NIGHT_PROGRESS(JsonKeyValues.NIGHT_PROGRESS.key, 0.0, 1.0),
        SUN_CYCLE(JsonKeyValues.SUN_CYCLE.key, 0.0, 1.0), // PERSONAL PATCH
        MOON_CYCLE(JsonKeyValues.MOON_CYCLE.key, 0.0, 1.0), // PERSONAL PATCH
        MOON_LIT(CwfPlaceNeeds.MOON_LIT, 0.0, 1.0), // PERSONAL PATCH: how much of the moon is lit
        MOON_LIMB(CwfPlaceNeeds.MOON_LIMB, -180.0, 180.0), // PERSONAL PATCH: where the lit side points, degrees with the clock from straight up
        MOON_NORTH(CwfPlaceNeeds.MOON_NORTH, -180.0, 180.0), // PERSONAL PATCH: where the moon's north points, degrees with the clock from straight up
        WEATHER_TEMPERATURE(StoredWeather.JSON_VALUE_KEY, -50.0, 50.0), // PERSONAL PATCH
        NEXT_SUN_EVENT(DayNightClock.NEXT_SUN_EVENT_KEY, 0.0, SkyTimes.LAST_SUN_EVENT_MS), // PERSONAL PATCH: a time (epoch ms), for "@time"; the range holds every time, so `dynValue` never cuts it
        SENSOR_LEFT(PartTimeLeft.SENSOR_KEY, 0.0, 72.0), // PERSONAL PATCH: hours
        PUMP_LEFT(PartTimeLeft.PUMP_KEY, 0.0, 72.0), // PERSONAL PATCH: hours
        IS_DAY(CwfPlaceNeeds.IS_DAY, 0.0, 1.0), // PERSONAL PATCH: 1 while the face shows the day (DayNightChoice)
        WEATHER_KIND(StoredWeather.KIND_VALUE_KEY, 0.0, 3.0), // PERSONAL PATCH: 0 clear, 1 partly, 2 cloudy, 3 rain
        IOB(StatusValues.key(StatusValues.IOB, 0), -5.0, 20.0), // PERSONAL PATCH: U
        IOB_BOLUS(StatusValues.key(StatusValues.IOB_BOLUS, 0), 0.0, 20.0), // PERSONAL PATCH: U
        IOB_BASAL(StatusValues.key(StatusValues.IOB_BASAL, 0), -5.0, 5.0), // PERSONAL PATCH: U
        COB(StatusValues.key(StatusValues.COB, 0), 0.0, 200.0), // PERSONAL PATCH: grams
        BASAL_RATE(StatusValues.key(StatusValues.BASAL_RATE, 0), 0.0, 5.0), // PERSONAL PATCH: U/h
        BGI(StatusValues.key(StatusValues.BGI, 0), -25.0, 25.0), // PERSONAL PATCH: mg/dl per 5 minutes
        IOB_EXT1(StatusValues.key(StatusValues.IOB, 1), -5.0, 20.0), // PERSONAL PATCH: U
        IOB_BOLUS_EXT1(StatusValues.key(StatusValues.IOB_BOLUS, 1), 0.0, 20.0), // PERSONAL PATCH: U
        IOB_BASAL_EXT1(StatusValues.key(StatusValues.IOB_BASAL, 1), -5.0, 5.0), // PERSONAL PATCH: U
        COB_EXT1(StatusValues.key(StatusValues.COB, 1), 0.0, 200.0), // PERSONAL PATCH: grams
        BASAL_RATE_EXT1(StatusValues.key(StatusValues.BASAL_RATE, 1), 0.0, 5.0), // PERSONAL PATCH: U/h
        BGI_EXT1(StatusValues.key(StatusValues.BGI, 1), -25.0, 25.0), // PERSONAL PATCH: mg/dl per 5 minutes
        IOB_EXT2(StatusValues.key(StatusValues.IOB, 2), -5.0, 20.0), // PERSONAL PATCH: U
        IOB_BOLUS_EXT2(StatusValues.key(StatusValues.IOB_BOLUS, 2), 0.0, 20.0), // PERSONAL PATCH: U
        IOB_BASAL_EXT2(StatusValues.key(StatusValues.IOB_BASAL, 2), -5.0, 5.0), // PERSONAL PATCH: U
        COB_EXT2(StatusValues.key(StatusValues.COB, 2), 0.0, 200.0), // PERSONAL PATCH: grams
        BASAL_RATE_EXT2(StatusValues.key(StatusValues.BASAL_RATE, 2), 0.0, 5.0), // PERSONAL PATCH: U/h
        BGI_EXT2(StatusValues.key(StatusValues.BGI, 2), -25.0, 25.0), // PERSONAL PATCH: mg/dl per 5 minutes
        IC(StatusValues.key(StatusValues.IC, 0), 1.0, 100.0), // PERSONAL PATCH: g/U
        ISF(StatusValues.key(StatusValues.ISF, 0), 5.0, 500.0), // PERSONAL PATCH: mg/dl per U
        MAX_IOB(StatusValues.key(StatusValues.MAX_IOB, 0), 0.0, 30.0), // PERSONAL PATCH: U
        MAX_CARBS(StatusValues.key(StatusValues.MAX_CARBS, 0), 0.0, 300.0), // PERSONAL PATCH: grams
        IC_EXT1(StatusValues.key(StatusValues.IC, 1), 1.0, 100.0), // PERSONAL PATCH: g/U
        ISF_EXT1(StatusValues.key(StatusValues.ISF, 1), 5.0, 500.0), // PERSONAL PATCH: mg/dl per U
        MAX_IOB_EXT1(StatusValues.key(StatusValues.MAX_IOB, 1), 0.0, 30.0), // PERSONAL PATCH: U
        MAX_CARBS_EXT1(StatusValues.key(StatusValues.MAX_CARBS, 1), 0.0, 300.0), // PERSONAL PATCH: grams
        IC_EXT2(StatusValues.key(StatusValues.IC, 2), 1.0, 100.0), // PERSONAL PATCH: g/U
        ISF_EXT2(StatusValues.key(StatusValues.ISF, 2), 5.0, 500.0), // PERSONAL PATCH: mg/dl per U
        MAX_IOB_EXT2(StatusValues.key(StatusValues.MAX_IOB, 2), 0.0, 30.0), // PERSONAL PATCH: U
        MAX_CARBS_EXT2(StatusValues.key(StatusValues.MAX_CARBS, 2), 0.0, 300.0); // PERSONAL PATCH: grams

        fun dynValue(dataValue: Double, dataRange: DataRange, valueRange: DataRange): Double = when {
            dataValue < dataRange.minData -> dataRange.minData
            dataValue > dataRange.maxData -> dataRange.maxData
            else                          -> dataValue
        }.let {
            if (dataRange.minData != dataRange.maxData)
                valueRange.minData + (it - dataRange.minData) * (valueRange.maxData - valueRange.minData) / (dataRange.maxData - dataRange.minData)
            else it
        }

        fun stepValue(dataValue: Double, range: DataRange, step: Int): Int = step(dataValue, range, step)
        private fun step(dataValue: Double, dataRange: DataRange, step: Int): Int = when {
            dataValue < dataRange.minData  -> dataRange.minData
            dataValue >= dataRange.maxData -> dataRange.maxData * 0.9999 // to avoid dataValue == maxData and be out of range
            else                           -> dataValue
        }.let { if (dataRange.minData != dataRange.maxData) (1 + ((it - dataRange.minData) * step) / (dataRange.maxData - dataRange.minData)).toInt() else 0 }

        companion object {

            fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: NONE
        }
    }

    private class DynProvider(val cwf: CustomWatchface, val dataJson: JSONObject, val valueMap: ValueMap, val width: Int, val height: Int) {

        private val dynDrawable = mutableMapOf<Int, Drawable?>()
        private val dynColor = mutableMapOf<Int, Int>()
        private val dynFontColor = mutableMapOf<Int, Int>()
        private val dynTextSize = mutableMapOf<Int, Int>()
        private val dynLeftOffset = mutableMapOf<Int, Int>()
        private val dynTopOffset = mutableMapOf<Int, Int>()
        private val dynRotationOffset = mutableMapOf<Int, Int>()
        private val dynTextValue = mutableMapOf<Int, String>()
        private var dataRange: DataRange? = null
        private var topRange: DataRange? = null
        private var leftRange: DataRange? = null
        private var dynRange: DataRange? = null
        private var rotationRange: DataRange? = null
        val stepDraw: Int
            get() = dynDrawable.size - 1
        val stepColor: Int
            get() = dynColor[0]?.let { dynColor.size - 1 } ?: dynColor.size
        val stepFontColor: Int
            get() = dynFontColor[0]?.let { dynFontColor.size - 1 } ?: dynFontColor.size
        val stepTextSize: Int
            get() = dynTextSize[0]?.let { dynTextSize.size - 1 } ?: dynTextSize.size
        val stepLeftOffset: Int
            get() = dynLeftOffset[0]?.let { dynLeftOffset.size - 1 } ?: dynLeftOffset.size
        val stepTopOffset: Int
            get() = dynTopOffset[0]?.let { dynTopOffset.size - 1 } ?: dynTopOffset.size
        val stepRotationOffset: Int
            get() = dynRotationOffset[0]?.let { dynRotationOffset.size - 1 } ?: dynRotationOffset.size
        val stepTextValue: Int
            get() = dynTextValue[0]?.let { dynTextValue.size - 1 } ?: dynTextValue.size

        fun dataValue(cwf: CustomWatchface): Double? = when (valueMap) {
            ValueMap.NONE             -> 0.0
            ValueMap.SGV              -> if (cwf.singleBg[0].sgvString != "---") cwf.singleBg[0].sgv else null
            ValueMap.SGV_LEVEL        -> if (cwf.singleBg[0].sgvString != "---") cwf.singleBg[0].sgvLevel.toDouble() else null
            ValueMap.DIRECTION        -> TrendArrowMap.value(cwf.singleBg[0])
            ValueMap.DELTA            -> cwf.singleBg[0].deltaMgdl
            ValueMap.AVG_DELTA        -> cwf.singleBg[0].avgDeltaMgdl
            ValueMap.TEMP_TARGET      -> cwf.status[0].tempTargetLevel.toDouble()
            ValueMap.RESERVOIR        -> cwf.status[0].reservoir
            ValueMap.RESERVOIR_LEVEL  -> cwf.status[0].reservoirLevel.toDouble()
            ValueMap.RIG_BATTERY      -> cwf.status[0].rigBattery.replace("%", "").toDoubleOrNull()
            ValueMap.UPLOADER_BATTERY -> cwf.status[0].battery.replace("%", "").toDoubleOrNull()
            ValueMap.LOOP             -> if (cwf.status[0].openApsStatus != -1L) ((cwf.renderNow() - cwf.status[0].openApsStatus) / 1000 / 60).toDouble() else null // PERSONAL PATCH: renderNow
            ValueMap.TIMESTAMP        -> if (cwf.singleBg[0].timeStamp != 0L) floor(cwf.timeSince() / (1000 * 60)) else null
            ValueMap.DAY              -> cwf.renderDate().dayOfMonth.toDouble() // PERSONAL PATCH: renderDate
            ValueMap.DAY_NAME         -> cwf.renderDate().dayOfWeek.value.toDouble() // PERSONAL PATCH: renderDate
            ValueMap.MONTH            -> cwf.renderDate().monthValue.toDouble() // PERSONAL PATCH: renderDate
            ValueMap.WEEK_NUMBER      -> cwf.renderDate().get(WeekFields.ISO.weekOfWeekBasedYear()).toDouble() // PERSONAL PATCH: renderDate
            ValueMap.SGV_EXT1         -> if (cwf.singleBg[1].sgvString != "---") cwf.singleBg[1].sgv else null
            ValueMap.SGV_LEVEL_EXT1   -> if (cwf.singleBg[1].sgvString != "---") cwf.singleBg[1].sgvLevel.toDouble() else null
            ValueMap.DIRECTION_EXT1   -> TrendArrowMap.value(cwf.singleBg[1])
            ValueMap.DELTA_EXT1       -> cwf.singleBg[1].deltaMgdl
            ValueMap.AVG_DELTA_EXT1   -> cwf.singleBg[1].avgDeltaMgdl
            ValueMap.TEMP_TARGET_EXT1 -> cwf.status[1].tempTargetLevel.toDouble()
            ValueMap.RESERVOIR_EXT1   -> cwf.status[1].reservoir
            ValueMap.RESERVOIR_LEVEL_EXT1 -> cwf.status[1].reservoirLevel.toDouble()
            ValueMap.RIG_BATTERY_EXT1 -> cwf.status[1].rigBattery.replace("%", "").toDoubleOrNull()
            ValueMap.LOOP_EXT1        -> if (cwf.status[1].openApsStatus != -1L) ((cwf.renderNow() - cwf.status[1].openApsStatus) / 1000 / 60).toDouble() else null // PERSONAL PATCH: renderNow
            ValueMap.TIMESTAMP_EXT1   -> if (cwf.singleBg[1].timeStamp != 0L) floor(cwf.timeSince(1) / (1000 * 60)) else null
            ValueMap.SGV_EXT2         -> if (cwf.singleBg[2].sgvString != "---") cwf.singleBg[2].sgv else null
            ValueMap.SGV_LEVEL_EXT2   -> if (cwf.singleBg[2].sgvString != "---") cwf.singleBg[2].sgvLevel.toDouble() else null
            ValueMap.DIRECTION_EXT2   -> TrendArrowMap.value(cwf.singleBg[2])
            ValueMap.DELTA_EXT2       -> cwf.singleBg[2].deltaMgdl
            ValueMap.AVG_DELTA_EXT2   -> cwf.singleBg[2].avgDeltaMgdl
            ValueMap.TEMP_TARGET_EXT2 -> cwf.status[2].tempTargetLevel.toDouble()
            ValueMap.RESERVOIR_EXT2   -> cwf.status[2].reservoir
            ValueMap.RESERVOIR_LEVEL_EXT2 -> cwf.status[2].reservoirLevel.toDouble()
            ValueMap.RIG_BATTERY_EXT2 -> cwf.status[2].rigBattery.replace("%", "").toDoubleOrNull()
            ValueMap.LOOP_EXT2        -> if (cwf.status[2].openApsStatus != -1L) ((cwf.renderNow() - cwf.status[2].openApsStatus) / 1000 / 60).toDouble() else null // PERSONAL PATCH: renderNow
            ValueMap.TIMESTAMP_EXT2   -> if (cwf.singleBg[2].timeStamp != 0L) floor(cwf.timeSince(2) / (1000 * 60)) else null
            ValueMap.WATCH_BATTERY    -> cwf.watchBattery.percent() // PERSONAL PATCH
            ValueMap.MOON_PHASE       -> MoonPhase.at(cwf.renderNow())
            ValueMap.SUN_PROGRESS     -> cwf.dayNight.sunProgress(cwf.renderNow())
            ValueMap.NIGHT_PROGRESS   -> cwf.dayNight.nightProgress(cwf.renderNow())
            ValueMap.SUN_CYCLE        -> cwf.dayNight.sunCycle(cwf.renderNow()) // PERSONAL PATCH
            ValueMap.MOON_CYCLE       -> cwf.dayNight.moonCycle(cwf.renderNow()) // PERSONAL PATCH
            ValueMap.MOON_LIT         -> cwf.moonLook().litFraction // PERSONAL PATCH
            ValueMap.MOON_LIMB        -> cwf.moonLook().limbTurn // PERSONAL PATCH
            ValueMap.MOON_NORTH       -> cwf.moonLook().northTurn // PERSONAL PATCH
            ValueMap.WEATHER_TEMPERATURE -> cwf.storedTemperature() // PERSONAL PATCH
            ValueMap.NEXT_SUN_EVENT   -> cwf.dayNight.nextSunEvent(cwf.renderNow())?.toDouble() // PERSONAL PATCH
            ValueMap.SENSOR_LEFT      -> PartTimeLeft.hours(cwf.status[0].sensorEndsAt, cwf.renderNow()) // PERSONAL PATCH
            ValueMap.PUMP_LEFT        -> PartTimeLeft.hours(cwf.status[0].pumpEndsAt, cwf.renderNow()) // PERSONAL PATCH
            ValueMap.IS_DAY           -> if (cwf.showsDay()) 1.0 else 0.0 // PERSONAL PATCH
            ValueMap.WEATHER_KIND     -> StoredWeather.kindNumber(cwf.storedWeather()) // PERSONAL PATCH
            ValueMap.IOB -> cwf.status[0].iobValue // PERSONAL PATCH
            ValueMap.IOB_BOLUS -> cwf.status[0].iobBolusValue // PERSONAL PATCH
            ValueMap.IOB_BASAL -> cwf.status[0].iobBasalValue // PERSONAL PATCH
            ValueMap.COB -> StatusValues.cob(cwf.status[0]) // PERSONAL PATCH
            ValueMap.BASAL_RATE -> cwf.status[0].basalRateValue // PERSONAL PATCH
            ValueMap.BGI -> cwf.status[0].bgiMgdl // PERSONAL PATCH
            ValueMap.IOB_EXT1 -> cwf.status[1].iobValue // PERSONAL PATCH
            ValueMap.IOB_BOLUS_EXT1 -> cwf.status[1].iobBolusValue // PERSONAL PATCH
            ValueMap.IOB_BASAL_EXT1 -> cwf.status[1].iobBasalValue // PERSONAL PATCH
            ValueMap.COB_EXT1 -> StatusValues.cob(cwf.status[1]) // PERSONAL PATCH
            ValueMap.BASAL_RATE_EXT1 -> cwf.status[1].basalRateValue // PERSONAL PATCH
            ValueMap.BGI_EXT1 -> cwf.status[1].bgiMgdl // PERSONAL PATCH
            ValueMap.IOB_EXT2 -> cwf.status[2].iobValue // PERSONAL PATCH
            ValueMap.IOB_BOLUS_EXT2 -> cwf.status[2].iobBolusValue // PERSONAL PATCH
            ValueMap.IOB_BASAL_EXT2 -> cwf.status[2].iobBasalValue // PERSONAL PATCH
            ValueMap.COB_EXT2 -> StatusValues.cob(cwf.status[2]) // PERSONAL PATCH
            ValueMap.BASAL_RATE_EXT2 -> cwf.status[2].basalRateValue // PERSONAL PATCH
            ValueMap.BGI_EXT2 -> cwf.status[2].bgiMgdl // PERSONAL PATCH
            ValueMap.IC -> StatusValues.ic(cwf.status[0]) // PERSONAL PATCH
            ValueMap.ISF -> StatusValues.isf(cwf.status[0]) // PERSONAL PATCH
            ValueMap.MAX_IOB -> StatusValues.maxIob(cwf.status[0]) // PERSONAL PATCH
            ValueMap.MAX_CARBS -> StatusValues.maxCarbs(cwf.status[0]) // PERSONAL PATCH
            ValueMap.IC_EXT1 -> StatusValues.ic(cwf.status[1]) // PERSONAL PATCH
            ValueMap.ISF_EXT1 -> StatusValues.isf(cwf.status[1]) // PERSONAL PATCH
            ValueMap.MAX_IOB_EXT1 -> StatusValues.maxIob(cwf.status[1]) // PERSONAL PATCH
            ValueMap.MAX_CARBS_EXT1 -> StatusValues.maxCarbs(cwf.status[1]) // PERSONAL PATCH
            ValueMap.IC_EXT2 -> StatusValues.ic(cwf.status[2]) // PERSONAL PATCH
            ValueMap.ISF_EXT2 -> StatusValues.isf(cwf.status[2]) // PERSONAL PATCH
            ValueMap.MAX_IOB_EXT2 -> StatusValues.maxIob(cwf.status[2]) // PERSONAL PATCH
            ValueMap.MAX_CARBS_EXT2 -> StatusValues.maxCarbs(cwf.status[2]) // PERSONAL PATCH
        }

        fun getTopOffset(cwf: CustomWatchface): Int = dataRange?.let { dataRange ->
            topRange?.let { topRange ->
                dataValue(cwf)?.let { (valueMap.dynValue(it, dataRange, topRange) * cwf.zoomFactor).toInt() }
                    ?: (topRange.invalidData * cwf.zoomFactor).toInt()
            }
        } ?: 0

        fun getLeftOffset(cwf: CustomWatchface): Int = dataRange?.let { dataRange ->
            leftRange?.let { leftRange ->
                dataValue(cwf)?.let { (valueMap.dynValue(it, dataRange, leftRange) * cwf.zoomFactor).toInt() }
                    ?: (leftRange.invalidData * cwf.zoomFactor).toInt()
            }
        } ?: 0

        fun getRotationOffset(cwf: CustomWatchface): Int = dataRange?.let { dataRange -> rotationRange?.let { rotRange -> dataValue(cwf)?.let { valueMap.dynValue(it, dataRange, rotRange).toInt() } ?: rotRange.invalidData } } ?: 0
        fun getDrawable(cwf: CustomWatchface) = dataRange?.let { dataRange -> dataValue(cwf)?.let { dynDrawable[valueMap.stepValue(it, dataRange, stepDraw)] } ?: dynDrawable[0] }
        fun getFontColorStep(cwf: CustomWatchface) = getIntValue(dynFontColor, stepFontColor, cwf)
        fun getTextSizeStep(cwf: CustomWatchface) = getIntValue(dynTextSize, stepTextSize, cwf)
        fun getColorStep(cwf: CustomWatchface) = getIntValue(dynColor, stepColor, cwf)
        fun getTopOffsetStep(cwf: CustomWatchface) = getIntValue(dynTopOffset, stepTopOffset, cwf)
        fun getLeftOffsetStep(cwf: CustomWatchface) = getIntValue(dynLeftOffset, stepLeftOffset, cwf)
        fun getRotationOffsetStep(cwf: CustomWatchface) = getIntValue(dynRotationOffset, stepRotationOffset, cwf)
        fun getTextValueStep(cwf: CustomWatchface) = dataRange?.let { dataRange -> dataValue(cwf)?.let { dynTextValue[valueMap.stepValue(it, dataRange, stepTextValue)] } ?: dynTextValue[0] }
        fun getDynValue(range: Boolean, cwf: CustomWatchface): Double? =
            if (range)
                dataRange?.let { dataRange ->
                    dynRange?.let { dynRange ->
                        dataValue(cwf)?.let { (valueMap.dynValue(it, dataRange, dynRange)) }
                            ?: (dynRange.invalidData.toDouble())
                    }
                } ?: dataValue(cwf)
            else
                dataValue(cwf)

        private fun getIntValue(dynMap: MutableMap<Int, Int>, step: Int, cwf: CustomWatchface) =
            if (step > 0) dataRange?.let { dataRange -> dataValue(cwf)?.let { dynMap[valueMap.stepValue(it, dataRange, step)] } ?: dynMap[0] ?: dynMap[1] } else null

        private fun load() {
            DataRange(dataJson.optDouble(JsonKeys.MINDATA.key, valueMap.min), dataJson.optDouble(JsonKeys.MAXDATA.key, valueMap.max)).let { defaultRange ->
                dataRange = defaultRange
                dynRange = parseDataRange(dataJson.optJSONObject(JsonKeys.DYNVALUE.key), defaultRange)
                topRange = parseDataRange(dataJson.optJSONObject(JsonKeys.TOPOFFSET.key), defaultRange)
                leftRange = parseDataRange(dataJson.optJSONObject(JsonKeys.LEFTOFFSET.key), defaultRange)
                rotationRange = parseDataRange(dataJson.optJSONObject(JsonKeys.ROTATIONOFFSET.key), defaultRange)
            }
            getDrawableSteps(dynDrawable, JsonKeys.IMAGE.key, JsonKeys.INVALIDIMAGE.key)
            getColorSteps(dynColor, JsonKeys.COLOR.key, JsonKeys.INVALIDCOLOR.key)
            getColorSteps(dynFontColor, JsonKeys.FONTCOLOR.key, JsonKeys.INVALIDFONTCOLOR.key)
            getIntSteps(dynTextSize, JsonKeys.TEXTSIZE.key, JsonKeys.INVALIDTEXTSIZE.key)
            getIntSteps(dynLeftOffset, JsonKeys.LEFTOFFSET.key, JsonKeys.INVALIDLEFTOFFSET.key)
            getIntSteps(dynTopOffset, JsonKeys.TOPOFFSET.key, JsonKeys.INVALIDTOPOFFSET.key)
            getIntSteps(dynRotationOffset, JsonKeys.ROTATIONOFFSET.key, JsonKeys.INVALIDROTATIONOFFSET.key)
            getStringSteps(dynTextValue, JsonKeys.TEXTVALUE.key, JsonKeys.INVALIDTEXTVALUE.key)
        }

        private fun getDrawableSteps(dynMap: MutableMap<Int, Drawable?>, key: String, invalidKey: String) {
            if (dataJson.has(invalidKey))
                dynMap[0] = dataJson.optString(invalidKey).let { cwf.resDataMap[it]?.toDrawable(cwf.resources, width, height) }
            var idx = 1
            while (dataJson.has("${key}$idx")) {
                cwf.resDataMap[dataJson.optString("${key}$idx")]?.toDrawable(cwf.resources, width, height).also { dynMap[idx] = it }
                idx++
            }
        }

        private fun getColorSteps(dynMap: MutableMap<Int, Int>, key: String, invalidKey: String) {
            if (dataJson.has(invalidKey))
                dynMap[0] = cwf.getColor(dataJson.optString(invalidKey))
            var idx = 1
            while (dataJson.has("${key}$idx")) {
                dynMap[idx] = cwf.getColor(dataJson.optString("${key}$idx"))
                idx++
            }
        }

        private fun getIntSteps(dynMap: MutableMap<Int, Int>, key: String, invalidKey: String) {
            if (dataJson.has(invalidKey))
                dynMap[0] = dataJson.optInt(invalidKey)
            var idx = 1
            while (dataJson.has("${key}$idx")) {
                dynMap[idx] = dataJson.optInt("${key}$idx", 22)
                idx++
            }
        }

        private fun getStringSteps(dynMap: MutableMap<Int, String>, key: String, invalidKey: String) {
            if (dataJson.has(invalidKey))
                dynMap[0] = dataJson.optString(invalidKey)
            var idx = 1
            while (dataJson.has("${key}$idx")) {
                dynMap[idx] = dataJson.optString("${key}$idx")
                idx++
            }
        }

        private fun parseDataRange(json: JSONObject?, defaultData: DataRange) =
            json?.let {
                DataRange(
                    minData = it.optDouble(JsonKeys.MINVALUE.key, defaultData.minData),
                    maxData = it.optDouble(JsonKeys.MAXVALUE.key, defaultData.maxData),
                    invalidData = it.optInt(JsonKeys.INVALIDVALUE.key, defaultData.invalidData)
                )
            } ?: defaultData

        companion object {

            val dynData = mutableMapOf<String, DynProvider>()
            var dynJson: JSONObject? = null
            fun init(cwf: CustomWatchface, json: JSONObject?) {
                cwf.dynPref(json?.optJSONObject((JsonKeys.DYNPREF.key)))
                this.dynJson = json?.optJSONObject((JsonKeys.DYNDATA.key))
                dynData.clear()
            }

            fun getDyn(cwf: CustomWatchface, keyPref: String, key: String, width: Int, height: Int, defaultViewKey: String): DynProvider? {
                if (dynData[defaultViewKey] != null)
                    return dynData[defaultViewKey]

                cwf.dynPref[keyPref]?.let { dynPref ->
                    ValueMap.fromKey(dynPref.optString(JsonKeys.VALUEKEY.key, defaultViewKey)).let { valueMap ->
                        DynProvider(cwf, dynPref, valueMap, width, height).also { it.load() }
                    }
                }?.also { dynData[defaultViewKey] = it }

                if (dynData[defaultViewKey] != null)
                    return dynData[defaultViewKey]

                dynJson?.optJSONObject(key)?.let { dynJson ->
                    ValueMap.fromKey(dynJson.optString(JsonKeys.VALUEKEY.key, defaultViewKey)).let { valueMap ->
                        DynProvider(cwf, dynJson, valueMap, width, height).also { it.load() }
                    }
                }?.also { dynData[defaultViewKey] = it }

                return dynData[defaultViewKey]
            }
        }
    }

    private class DataRange(val minData: Double, val maxData: Double, val invalidData: Int = 0)

    // block below build a map of prefKey => JSON Bloc recursively
    val dynPref = mutableMapOf<String, JSONObject>()
    private val valPref = mutableMapOf<String, String>()
    fun dynPref(dynJson: JSONObject?) {
        valPref.clear()
        dynPref.clear()
        dynJson?.keys()?.forEach { key ->
            val targetJson = JSONObject()
            dynJson.optJSONObject(key)?.let { buildDynPrefs(dynJson, targetJson, it, key, mutableSetOf()) }
        }
    }

    private fun buildDynPrefs(dynJson: JSONObject, targetJson: JSONObject, json: JSONObject, key: String, visitedKeys: MutableSet<String>) {
        val prefKey = json.optString(JsonKeys.PREFKEY.key)
        PrefMap.fromKey(prefKey)?.let { prefMap ->
            val value = valPref[prefMap.key]
                ?: (if (prefMap.typeBool) prefBoolean(prefMap).toString() else sp.getString(prefMap.prefKey, prefMap.defaultValue as String)).also {
                    valPref[prefMap.key] = it
                }
            json.optJSONObject(value)?.let { nextJson ->
                if (nextJson.has(JsonKeys.DYNPREF.key)) {
                    nextJson.keys().forEach { key ->
                        if (key != JsonKeys.DYNPREF.key)
                            targetJson.putOpt(key, nextJson.opt(key))
                    }
                    val nextKey = nextJson.optString(JsonKeys.DYNPREF.key)
                    if (nextKey.isNotEmpty() && nextKey !in visitedKeys) {
                        visitedKeys += nextKey
                        dynJson.optJSONObject(nextKey)?.let {
                            buildDynPrefs(dynJson, targetJson, it, key, visitedKeys)
                        }
                    }
                } else {
                    nextJson.keys().forEach { key ->
                        if (key != JsonKeys.DYNPREF.key)
                            targetJson.putOpt(key, nextJson.opt(key))
                    }
                    dynPref[key] = targetJson
                }
            }
        }
    }

    private fun checkPref() = valPref.any { (prefMap, s) ->
        s != PrefMap.fromKey(prefMap)?.let { if (it.typeBool) prefBoolean(it).toString() else sp.getString(it.prefKey, it.defaultValue as String) }
    }

    // PERSONAL PATCH: the phone preview has no system to draw the complication slots, so it draws them
    // itself (`PreviewSlots` in wear/cwfrender). Never set on the watch, where the system draws them.
    /** Draws the slots right after the background, where the system draws them on the watch. */
    internal var slotPainter: ((Canvas) -> Unit)? = null

    /** Where slot [slotId] is drawn this frame and the style the design gives it, or null when it is not shown. */
    internal fun slotLook(slotId: Int): Pair<ComplicationRender.At, ComplicationStyleValues>? {
        val view = complicationPlaceholder(slotId)?.takeIf { it.isVisible && it.width > 0 && it.height > 0 } ?: return null
        if (simpleUi.isEnabled(currentWatchMode)) return null
        val style = complications.stateFor(slotId)?.style ?: return null
        return Pair(ComplicationRender.At(Rect(view.left, view.top, view.right, view.bottom), view.rotation), style)
    }

    // PERSONAL PATCH: the layers of the wake-up animation that stay on the face while no wake plays
    // (`rest` in the design), drawn right after the background of a normal frame. Not on the always-on
    // screen and not in the simple face.
    /** Draws the resting wake layers of [slot] onto [canvas] of [width] pixels, for the frame time [nowMs]. */
    private fun drawRestLayers(canvas: Canvas, width: Int, nowMs: Long, slot: LayerSlot = LayerSlot.BACK) {
        if (!isAmbient && !simpleUi.isEnabled(currentWatchMode)) wake.drawRest(canvas, width, nowMs, slot)
    }

    // PERSONAL PATCH: the views of each layer and where the design puts each view, for the kept frames
    // (see FaceFrame). Once per design: the views stay the same objects.
    private fun faceViewsChanged() {
        faceFrame.setViews(
            binding.mainLayout,
            RenderLayer.entries.map { layer -> layerViews(layer).mapNotNull { view -> binding.mainLayout.findViewById<View>(view.id)?.let { view.key to it } } },
            ViewMap.entries.associate { view ->
                view.key to (view.viewJson?.let { FaceFrame.Place(it.optDouble(JsonKeys.LEFTMARGIN.key, 0.0), it.optDouble(JsonKeys.TOPMARGIN.key, 0.0), it.optDouble(JsonKeys.WIDTH.key, 0.0), it.optDouble(JsonKeys.HEIGHT.key, 0.0)) }
                    ?: FaceFrame.Place(0.0, 0.0, 0.0, 0.0))
            },
            zoomFactor
        )
        // A new design: the kept pictures are of the old one
        frameLayers.release()
    }

    // PERSONAL PATCH: the local date and time of [renderNow], for the values `day`, `month`, ...
    private fun renderDate(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(renderNow()), ZoneId.systemDefault())

    // PERSONAL PATCH: the width the views were laid out for, see layOutAgain
    private val layoutWidth: Int get() = (TEMPLE_RESOLUTION * zoomFactor).roundToInt()

    /**
     * Lays the views out again for a surface of [width] x [height] (PERSONAL PATCH). The views take
     * their sizes from [zoomFactor], which was only set when the layout was made: after a first frame
     * of 32 px, a frame of 400 px drew the face at 32 px in the top left corner (the phone preview).
     * So: the new surface, the new zoom, and the whole design read again for it.
     *
     * This costs a whole style pass, so the size must not change often. It does not: on the watch every
     * render of an instance uses the screen size (`CwfFaceComplication` passes the display metrics to
     * `CwfFramePipeline`, the only caller), and the phone preview has one renderer per size.
     */
    private fun layOutAgain(width: Int, height: Int) {
        renderToBitmap(width, height).recycle()
        zoomFactor = canvasWidth.toDouble() / TEMPLE_RESOLUTION.toDouble()
        jsonString = "" // the views keep pictures made for their old size
        setDataFields()
    }

    // PERSONAL PATCH: the view layers with `rest` (see WakeAnimator.restPlace): they place their view in
    // every frame, also on the always-on screen, through the layout like the design's own place
    private val restLooks = HashMap<String, ViewRest>()

    /**
     * Moves the margins of [params] of the view [key] (design json [view]) by its view layers with a
     * `rest`; [leftOffsets] and [topOffsets] are the moves of the view by its values, in pixels.
     */
    private fun restPlace(key: String, view: JSONObject, params: FrameLayout.LayoutParams, leftOffsets: Int, topOffsets: Int) {
        val left = view.optInt(JsonKeys.LEFTMARGIN.key)
        val top = view.optInt(JsonKeys.TOPMARGIN.key)
        val place = wake.restPlace(key, view.optInt(JsonKeys.ROTATION.key).toFloat(), left + view.optInt(JsonKeys.WIDTH.key) / 2.0, top + view.optInt(JsonKeys.HEIGHT.key) / 2.0, renderNow())
        if (place == null) {
            restLooks.remove(key)
            return
        }
        params.leftMargin = ((left + place.dx) * zoomFactor).toInt() + leftOffsets
        params.topMargin = ((top + place.dy) * zoomFactor).toInt() + topOffsets
        restLooks[key] = place
    }

    /**
     * Draws the resting wake layers of the views and front slots over the whole face drawn in one go.
     * Above the second hand too: this frame has no layers to put them between (the kept frames do).
     */
    private fun restAboveViews(canvas: Canvas) {
        drawRestLayers(canvas, canvasWidth, renderNow(), LayerSlot.VIEWS)
        drawRestLayers(canvas, canvasWidth, renderNow(), LayerSlot.FRONT)
    }

    /** Turns, scales and fades [view] as its view layers with a `rest` say, after the design has set its own turn. */
    private fun restLook(key: String, view: View) {
        val place = restLooks[key] ?: return
        view.rotation += place.rotation
        view.scaleX = place.scaleX
        view.scaleY = place.scaleY
        view.alpha = place.alpha
    }

    /** PERSONAL PATCH: true when the face shows the day now, as the wearer chose (see DayNightChoice): the value `is_day`. */
    private fun showsDay(): Boolean = DayNightChoice.showDay(
        active = sp.getString(R.string.key_day_night_look, DayNightChoice.AUTO),
        alwaysOn = sp.getString(R.string.key_day_night_always_on, DayNightChoice.AS_ACTIVE),
        ambient = isAmbient,
        isDayNow = { dayNight.isDay(renderNow(), skyRule) }
    )

    /** PERSONAL PATCH: the instant this render draws for, or null for now; for the clock of the phone preview (`RenderInstantDateUtil`). */
    internal fun renderInstantOrNull(): Long? = renderInstant
}
