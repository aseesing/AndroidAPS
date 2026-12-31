package app.aaps.plugins.sync.wear.compose

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aaps.core.interfaces.InterfacesStrings
import app.aaps.core.interfaces.configuration.Config // PERSONAL PATCH: the app id, for a face zip
import app.aaps.core.interfaces.logging.AAPSLogger
import app.aaps.core.interfaces.logging.LTag
import app.aaps.core.interfaces.maintenance.FileListProvider
import app.aaps.core.interfaces.resources.ResourceHelper
import app.aaps.core.interfaces.rx.bus.RxBus
import app.aaps.core.interfaces.rx.events.EventMobileToWear
import app.aaps.core.interfaces.rx.events.EventMobileToWearWatchface
import app.aaps.core.interfaces.rx.events.EventWearUpdateGui
import app.aaps.core.interfaces.rx.weardata.CUSTOM_VERSION
import app.aaps.core.interfaces.rx.weardata.CwfData
import app.aaps.core.interfaces.rx.weardata.CwfFile
import app.aaps.core.interfaces.rx.weardata.CwfMetadataKey
import app.aaps.core.interfaces.rx.weardata.CwfMetadataMap
import app.aaps.core.interfaces.rx.weardata.EventData
import app.aaps.core.interfaces.utils.DateUtil
import app.aaps.core.interfaces.versionChecker.VersionCheckerUtils
import app.aaps.core.keys.BooleanKey
import app.aaps.core.keys.PushedWatchfaceId
import app.aaps.core.keys.StringKey
import app.aaps.core.keys.StringNonKey
import app.aaps.core.keys.interfaces.Preferences
import app.aaps.plugins.sync.SyncStrings
import app.aaps.plugins.sync.wear.WearPlugin
import app.aaps.plugins.sync.wear.WffFaceCover // PERSONAL PATCH
import app.aaps.plugins.sync.wear.WffFaceToWatch // PERSONAL PATCH
import app.aaps.plugins.sync.wear.wearintegration.WearNightFace
import app.aaps.shared.impl.weardata.CwfPlaceNeeds // PERSONAL PATCH: a design that needs the place
import app.aaps.shared.impl.weardata.JsonKeyValues
import app.aaps.shared.impl.weardata.JsonKeys
import app.aaps.shared.impl.weardata.ResFileMap
import app.aaps.shared.impl.weardata.ViewKeys
import app.aaps.shared.impl.weardata.ZipWatchfaceFormat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Dispatchers // PERSONAL PATCH
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

@Immutable
data class WearUiState(
    val connectedDevice: String = "---",
    val isDeviceConnected: Boolean = false,
    val hasCustomWatchface: Boolean = false,
    val watchfaceName: String = "",
    val watchfaceImage: ImageBitmap? = null,
    /** The phone's choice of pushed face, as a `PushedWatchfaceId` value */
    val selectedWatchface: String = StringKey.WearPushedWatchface.defaultValue,
    val wffFaceName: String? = null, // PERSONAL PATCH: the name of the face from a face zip that the watch reported installed, or null
    val wffFaceOnWatch: String? = null, // PERSONAL PATCH: the face from a face zip while the watch shows it, see WffFaceOnWatch.kt
    /** Whether the connected watch reported Watch Face Push (Wear OS 6+); the face choice shows only then */
    val watchFacePushSupported: Boolean = false,
    /** The face the watch reported holding, as a `PushedWatchfaceId` value, or null when unknown or none */
    val installedWatchface: String? = null,
    /** The faces the wear app on the watch can install; another face needs a newer wear app first */
    val installableWatchfaces: List<String> = PushedWatchfaceId.ALL,
    /** Name of a custom watchface just sent while another face than the custom one is selected; the screen says so once, then clears it */
    val customWatchfaceNotShown: String? = null,
    val showInfos: Boolean = false,
    val cwfInfosState: CwfInfosState? = null,
    val showImportList: Boolean = false,
    val importItems: List<CwfImportItemState> = emptyList(),
    /** True while picked designs are copied into AAPS/export: the list shows progress and the import button is off */
    val importingDesigns: Boolean = false,
    /** Name of a custom watchface on its way to the watch: shown with a loading indicator instead of the old face, or null */
    val loadingWatchface: String? = null,
    /** The night face of the Custom watch face, see `CwfNight` */
    val nightFace: WearNightFaceState = WearNightFaceState(),
    /** The "Day and night" screen is open, see `WearDayNightViewModel` */
    val showDayNight: Boolean = false,
    val placeUse: WearPlaceUseState = WearPlaceUseState() // PERSONAL PATCH: what the designs need the place for, see WearPlaceUseUi.kt
) {

    /**
     * Whether the chosen pushed face is the one that shows the custom watchface. When it is not, a
     * loaded zip reaches the watch but stays invisible there until the choice changes.
     */
    val customWatchfaceSelected: Boolean get() = selectedWatchface == PushedWatchfaceId.CWF
}

@Immutable
data class CwfInfosState(
    val title: String = "",
    val fileName: String = "",
    val author: String = "",
    val createdAt: String = "",
    val version: String = "",
    val isVersionOk: Boolean = false,
    val comment: String = "",
    val prefTitle: String = "",
    val preferences: List<CwfPrefItem> = emptyList(),
    val viewElements: List<CwfViewItem> = emptyList(),
    val watchfaceImage: ImageBitmap? = null
)

@Immutable
data class CwfPrefItem(val label: String, val isEnabled: Boolean)

@Immutable
data class CwfViewItem(val key: String, val comment: String)

@Immutable
data class CwfImportItemState(
    val cwfFile: CwfFile,
    val name: String,
    val fileName: String,
    val author: String,
    val createdAt: String,
    val version: String,
    val isVersionOk: Boolean,
    val prefCount: Int,
    val hasPrefAuthorization: Boolean,
    val watchfaceImage: ImageBitmap?, // PERSONAL PATCH: a comma, for the next line
    val wffFace: Boolean = false // PERSONAL PATCH: a Watch Face Format face zip, see WffFaceDesigns.kt
)

@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@ViewModelKey
@Stable
@Inject
class WearViewModel(
    private val wearPlugin: WearPlugin,
    private val rxBus: RxBus,
    private val rh: ResourceHelper,
    private val dateUtil: DateUtil,
    private val preferences: Preferences,
    private val versionCheckerUtils: VersionCheckerUtils,
    private val fileListProvider: FileListProvider,
    private val aapsLogger: AAPSLogger,
    private val designImport: CwfDesignImport,
    private val wearNightFace: WearNightFace, // PERSONAL PATCH: a comma, for the next parameter
    private val config: Config // PERSONAL PATCH: the app id, for a face zip
) : ViewModel() {

    private val _uiState = MutableStateFlow(WearUiState())
    val uiState: StateFlow<WearUiState> = _uiState.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent: SharedFlow<String> = _toastEvent.asSharedFlow()

    private val faceLoading = WearFaceLoadingTracker(viewModelScope) { name -> _uiState.update { it.copy(loadingWatchface = name) } }
    private val nightFaceLoading = WearFaceLoadingTracker(viewModelScope) { name -> _uiState.update { it.copy(nightFace = it.nightFace.copy(loadingNightWatchface = name)) } } // PERSONAL PATCH: loading indicator of the night face
    private val wffFaceCover = WffFaceCover(preferences) // PERSONAL PATCH: above init, which reads it; see the line "On the watch: ..." at the end

    init {
        viewModelScope.launch {
            wearPlugin.connectedDevice.collect { device ->
                _uiState.update {
                    it.copy(
                        connectedDevice = device ?: rh.gs(SyncStrings.no_watch_connected),
                        isDeviceConnected = device != null
                    )
                }
                // A watch that is gone will not report the new face: stop waiting for it
                if (device == null) faceLoading.stop()
                if (device == null) nightFaceLoading.stop() // PERSONAL PATCH: loading indicator of the night face
            }
        }
        viewModelScope.launch {
            wearPlugin.savedCustomWatchface.collect { cwfData ->
                _uiState.update {
                    it.copy(
                        hasCustomWatchface = cwfData != null,
                        watchfaceName = cwfData?.metadata?.get(CwfMetadataKey.CWF_NAME) ?: "",
                        watchfaceImage = cwfData?.let { cwf -> decodeWatchfaceImage(cwf) }
                    ).withMainPlaceUse(CwfPlaceNeeds.of(cwfData?.json)) // PERSONAL PATCH: a design that needs the place, see WearPlaceUseUi.kt
                }
            }
        }
        viewModelScope.launch {
            preferences.observe(StringKey.WearPushedWatchface).collect { face ->
                _uiState.update { it.copy(selectedWatchface = face) }
            }
        }
        viewModelScope.launch {
            wearPlugin.watchFacePushStatus.collect { status ->
                _uiState.update {
                    it.copy(
                        watchFacePushSupported = status?.supported == true,
                        installedWatchface = status?.installedFace,
                        installableWatchfaces = PushedWatchfaceId.installable(status?.knownFaces.orEmpty()), // PERSONAL PATCH: a comma, for the next lines
                        wffFaceName = status?.designName, // PERSONAL PATCH
                        wffFaceOnWatch = wffFaceOnWatch(status, wffFaceCover.designSentAfter) // PERSONAL PATCH
                    )
                }
            }
        }
        viewModelScope.launch {
            rxBus.toFlow(EventWearUpdateGui::class).collect { event ->
                if (event.exportFile) {
                    _toastEvent.emit(rh.gs(SyncStrings.wear_new_custom_watchface_exported))
                } else {
                    event.customWatchfaceData?.let { cwfData ->
                        wearPlugin.updateSavedCustomWatchface(cwfData)
                    }
                }
            }
        }
        collectNightFace()
    }

    fun requestCustomWatchface() {
        if (wearPlugin.savedCustomWatchface.value == null) {
            // About the night face too, when the phone knows of one (see CwfNight)
            rxBus.send(EventMobileToWear(EventData.ActionrequestCustomWatchface(false, night = wearNightFace.isKnown())))
        }
    }

    /**
     * Sends everything to the watch again, and a ping, which the watch always answers with its Watch Face Push
     * status. Without the ping the face choice could stay hidden: after the wear app started, its first status can
     * be lost before its message service runs, and later it reports only a status that changed, so it stays silent.
     */
    fun resendData() {
        rxBus.send(EventData.ActionResendData("WearScreen"))
        rxBus.send(EventMobileToWear(EventData.ActionPing(dateUtil.now())))
    }

    fun openSettingsOnWear() {
        rxBus.send(EventMobileToWear(EventData.OpenSettings(dateUtil.now())))
    }

    fun exportCustomWatchface() {
        rxBus.send(EventMobileToWear(EventData.ActionrequestCustomWatchface(true)))
    }

    /** Stores the wearer's choice of pushed face; the plugin observes the key and resends the preferences to the watch */
    fun selectPushedWatchface(face: String) {
        preferences.put(StringKey.WearPushedWatchface, face)
        if (face == PushedWatchfaceId.DESIGN) wffFaceChosen() // PERSONAL PATCH: the line "On the watch: ...", see WffFaceCover.kt
    }

    fun showCwfInfos() {
        val cwfData = wearPlugin.savedCustomWatchface.value ?: return
        val metadata = cwfData.metadata
        val cwfAuthorization = preferences.get(BooleanKey.WearCustomWatchfaceAuthorization)

        val titleName = metadata[CwfMetadataKey.CWF_NAME] ?: ""
        val authorVersion = metadata[CwfMetadataKey.CWF_AUTHOR_VERSION]
        val title = if (authorVersion != null) rh.gs(InterfacesStrings.value_with_detail, titleName, authorVersion) else titleName

        val fileName = metadata[CwfMetadataKey.CWF_FILENAME]?.let { "$it.${ZipWatchfaceFormat.CWF_EXTENSION}" } ?: ""

        val prefItems = metadata
            .filter { it.key.isPref && (it.value.lowercase() == "true" || it.value.lowercase() == "false") }
            .map { (key, value) ->
                CwfPrefItem(
                    label = rh.gs(key.label),
                    isEnabled = value.lowercase().toBooleanStrictOrNull() ?: false
                )
            }

        val viewItems = listVisibleView(cwfData.json)

        val infosState = CwfInfosState(
            title = title,
            fileName = rh.gs(CwfMetadataKey.CWF_FILENAME.label, fileName),
            author = rh.gs(CwfMetadataKey.CWF_AUTHOR.label, metadata[CwfMetadataKey.CWF_AUTHOR] ?: ""),
            createdAt = rh.gs(CwfMetadataKey.CWF_CREATED_AT.label, metadata[CwfMetadataKey.CWF_CREATED_AT] ?: ""),
            version = rh.gs(CwfMetadataKey.CWF_VERSION.label, metadata[CwfMetadataKey.CWF_VERSION] ?: ""),
            isVersionOk = checkCustomVersion(metadata),
            comment = rh.gs(CwfMetadataKey.CWF_COMMENT.label, metadata[CwfMetadataKey.CWF_COMMENT] ?: ""),
            prefTitle = if (metadata.count { it.key.isPref } > 0)
                rh.gs(if (cwfAuthorization) SyncStrings.cwf_infos_pref_locked else SyncStrings.cwf_infos_pref_required)
            else "",
            preferences = prefItems,
            viewElements = viewItems,
            watchfaceImage = decodeWatchfaceImage(cwfData)
        )

        _uiState.update { it.copy(showInfos = true, cwfInfosState = infosState) }
    }

    fun hideCwfInfos() {
        _uiState.update { it.copy(showInfos = false) }
    }

    private fun decodeWatchfaceImage(cwfData: CwfData): ImageBitmap? {
        val resData = cwfData.resData[ResFileMap.CUSTOM_WATCHFACE.fileName] ?: return null
        return try {
            BitmapFactory.decodeByteArray(resData.value, 0, resData.value.size)?.asImageBitmap()
        } catch (e: Exception) {
            aapsLogger.debug(LTag.WEAR, "Failed to decode watchface image: ${e.message}")
            null
        }
    }

    private fun checkCustomVersion(metadata: CwfMetadataMap): Boolean {
        metadata[CwfMetadataKey.CWF_VERSION]?.let { version ->
            val currentAppVer = versionCheckerUtils.versionDigits(CUSTOM_VERSION)
            val metadataVer = versionCheckerUtils.versionDigits(version)
            return (currentAppVer.size >= 2) && (metadataVer.size >= 2) && (currentAppVer[0] >= metadataVer[0])
        }
        return false
    }

    private fun listVisibleView(jsonString: String): List<CwfViewItem> {
        return try {
            val json = JSONObject(jsonString)
            ViewKeys.entries.mapNotNull { viewKey ->
                try {
                    val jsonValue = json.optJSONObject(viewKey.key)
                    if (jsonValue != null) {
                        val visibility = jsonValue.optString(JsonKeys.VISIBILITY.key) == JsonKeyValues.VISIBLE.key
                        if (visibility)
                            CwfViewItem(key = "\"${viewKey.key}\":", comment = rh.gs(viewKey.comment))
                        else null
                    } else null
                } catch (_: Exception) {
                    aapsLogger.debug(LTag.WEAR, "Wrong key in json file: ${viewKey.key}")
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Opens the import list for the main face. */
    fun loadWatchfaceFiles() = openImportList(forNight = false)

    /**
     * Opens the import list. [forNight] is set every time, so a list that closed some other way never
     * sends the next zip to the wrong slot.
     */
    private fun openImportList(forNight: Boolean, reload: Boolean = false) {
        _uiState.update { it.copy(nightFace = it.nightFace.copy(importForNight = forNight)) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val cwfAuthorization = preferences.get(BooleanKey.WearCustomWatchfaceAuthorization)
            val faces = if (forNight) emptyList() else designImport.listFaces() // PERSONAL PATCH: face zips in the list, never as the night face
            val files = (fileListProvider.listCustomWatchfaceFiles() + faces) // PERSONAL PATCH: + faces
                .sortedBy { it.cwfData.metadata[CwfMetadataKey.CWF_NAME] }
            val items = files.map { cwfFile ->
                val metadata = cwfFile.cwfData.metadata
                val name = metadata[CwfMetadataKey.CWF_AUTHOR_VERSION]?.let { av ->
                    rh.gs(CwfMetadataKey.CWF_AUTHOR_VERSION.label, metadata[CwfMetadataKey.CWF_NAME] ?: "", av)
                } ?: rh.gs(CwfMetadataKey.CWF_NAME.label, metadata[CwfMetadataKey.CWF_NAME] ?: "")
                val fileName = metadata[CwfMetadataKey.CWF_FILENAME]?.let { "$it.${ZipWatchfaceFormat.CWF_EXTENSION}" } ?: ""
                CwfImportItemState(
                    cwfFile = cwfFile,
                    name = name,
                    fileName = rh.gs(CwfMetadataKey.CWF_FILENAME.label, fileName),
                    author = rh.gs(CwfMetadataKey.CWF_AUTHOR.label, metadata[CwfMetadataKey.CWF_AUTHOR] ?: ""),
                    createdAt = rh.gs(CwfMetadataKey.CWF_CREATED_AT.label, metadata[CwfMetadataKey.CWF_CREATED_AT] ?: ""),
                    version = rh.gs(CwfMetadataKey.CWF_VERSION.label, metadata[CwfMetadataKey.CWF_VERSION] ?: ""),
                    isVersionOk = checkCustomVersion(metadata),
                    prefCount = metadata.count { it.key.isPref },
                    hasPrefAuthorization = cwfAuthorization,
                    watchfaceImage = decodeWatchfaceImage(cwfFile.cwfData), // PERSONAL PATCH: a comma, for the next line
                    wffFace = faces.any { it === cwfFile } // PERSONAL PATCH
                )
            }
            // PERSONAL PATCH: a reload never opens a list the user closed meanwhile (by picking a design)
            _uiState.update { if (reload && !it.showImportList) it else it.copy(showImportList = true, importItems = items) }
        }
    }

    fun selectWatchface(cwfFile: CwfFile) {
        if (_uiState.value.nightFace.importForNight) return selectNightWatchface(cwfFile)
        val metadata = cwfFile.cwfData.metadata
        preferences.put(StringNonKey.WearCwfWatchfaceName, metadata[CwfMetadataKey.CWF_NAME] ?: "")
        preferences.put(StringNonKey.WearCwfAuthorVersion, metadata[CwfMetadataKey.CWF_AUTHOR_VERSION] ?: "")
        preferences.put(StringNonKey.WearCwfFileName, metadata[CwfMetadataKey.CWF_FILENAME] ?: "")
        rxBus.send(EventMobileToWearWatchface(cwfFile.zipByteArray))
        designSentAfterWffFace() // PERSONAL PATCH: the line "On the watch: ..." goes at once, see WffFaceCover.kt
        // Without a watch nothing will report the face back, so there is nothing to wait for
        if (_uiState.value.isDeviceConnected) faceLoading.start(metadata[CwfMetadataKey.CWF_NAME] ?: "", wearPlugin.savedCustomWatchface)
        _uiState.update { state ->
            // Sent and stored either way; but with the complications face on the wrist nothing
            // draws it, and the wearer should hear that now rather than wonder later
            val hidden = state.watchFacePushSupported && !state.customWatchfaceSelected
            state.copy(
                showImportList = false,
                importItems = emptyList(),
                customWatchfaceNotShown = if (hidden) metadata[CwfMetadataKey.CWF_NAME] ?: "" else null
            )
        }
    }

    fun dismissCustomWatchfaceNotShown() {
        _uiState.update { it.copy(customWatchfaceNotShown = null) }
    }

    fun hideImportList() {
        _uiState.update { it.copy(showImportList = false, importItems = emptyList(), nightFace = it.nightFace.copy(importForNight = false)) }
    }

    // The night face, see CwfNight and WearNightFace.kt

    private fun collectNightFace() {
        viewModelScope.launch {
            wearNightFace.saved.collect { cwfData ->
                _uiState.update {
                    it.copy(
                        nightFace = it.nightFace.copy(
                            hasNightWatchface = cwfData != null,
                            nightWatchfaceName = cwfData?.metadata?.get(CwfMetadataKey.CWF_NAME) ?: "",
                            nightWatchfaceImage = cwfData?.let { cwf -> decodeWatchfaceImage(cwf) }
                        ),
                        // The "Day and night" screen closes when the night face goes
                        showDayNight = it.showDayNight && (cwfData != null || it.placeUse.main.isNotEmpty()), // PERSONAL PATCH: stays for a design that needs the place
                        placeUse = it.placeUse.copy(night = CwfPlaceNeeds.of(cwfData?.json)) // PERSONAL PATCH
                    )
                }
            }
        }
    }

    /** Opens the same import list as [loadWatchfaceFiles], but the chosen zip goes to the watch as the night face. */
    fun loadNightWatchfaceFiles() = openImportList(forNight = true)

    /** Sends [cwfFile] as the night face. The watch then reports it, and only then does the screen show it. */
    private fun selectNightWatchface(cwfFile: CwfFile) {
        val metadata = cwfFile.cwfData.metadata
        wearNightFace.chosen(metadata)
        rxBus.send(EventMobileToWearWatchface(cwfFile.zipByteArray, night = true))
        // PERSONAL PATCH: as for the main face, the card shows the loading indicator until the watch reports a night face
        if (_uiState.value.isDeviceConnected) nightFaceLoading.start(metadata[CwfMetadataKey.CWF_NAME] ?: "", wearNightFace.saved)
        _uiState.update { state ->
            // The same note as for the main face: with the complications face on the wrist nothing draws it
            val hidden = state.watchFacePushSupported && !state.customWatchfaceSelected
            state.copy(
                showImportList = false,
                importItems = emptyList(),
                customWatchfaceNotShown = if (hidden) metadata[CwfMetadataKey.CWF_NAME] ?: "" else null,
                nightFace = state.nightFace.copy(importForNight = false)
            )
        }
    }

    /** The watch forgets its night face and shows the main face day and night. */
    fun clearNightWatchface() {
        wearNightFace.remove()
    }

    /** Opens the "Day and night" screen, only with a night face: without one there is nothing to set. */
    fun showDayNight() {
        _uiState.update { it.copy(showDayNight = it.dayNightReachable()) } // PERSONAL PATCH: also for a design that needs the place
    }

    fun hideDayNight() {
        _uiState.update { it.copy(showDayNight = false) }
    }

    // ---- PERSONAL PATCH: last import place, see CwfDesignImportPlace.kt ----

    private val importPlace = CwfDesignImportPlace(preferences)

    /** The link to the last picked design, so the file picker opens in its folder again. Null the first time. */
    fun lastImportPlace(): String? = importPlace.last()

    /**
     * Copies the picked zips into AAPS/export, says how it went, and shows the list again with the
     * new designs. Only one import runs at a time: two at once would race on the same file names.
     * Reading from Drive can be slow, so [WearUiState.importingDesigns] shows that it runs.
     */
    fun importDesigns(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.importingDesigns) return
        importPlace.remember(uris) // PERSONAL PATCH: last import place
        _uiState.update { it.copy(importingDesigns = true) }
        viewModelScope.launch {
            val message = try {
                designImport.importFrom(uris)
            } finally {
                _uiState.update { it.copy(importingDesigns = false) }
            }
            _toastEvent.emit(message)
            reloadImportList()
        }
    }

    /** Deletes the zip of [cwfFile] from AAPS/export, says how it went, and shows the list again without it. */
    fun deleteDesign(cwfFile: CwfFile) {
        viewModelScope.launch {
            _toastEvent.emit(designImport.deleteFrom(cwfFile))
            reloadImportList()
        }
    }

    /**
     * Shows the import list again for the same slot. A list opened for the night face stays one, so the
     * next zip the wearer picks does not replace the main face.
     */
    private fun reloadImportList() = openImportList(forNight = _uiState.value.nightFace.importForNight, reload = true)

    // ---- PERSONAL PATCH: the line "On the watch: ...", see WffFaceCover.kt and WffFaceOnWatch.kt ----

    /**
     * The phone sent a design to the watch: the face from a face zip is no longer named. Not with
     * Watch Face Push: there the watch says which face its slot holds, and a design does not change that.
     */
    private fun designSentAfterWffFace() {
        if (_uiState.value.watchFacePushSupported) return
        wffFaceCover.designSent()
        showWffFaceOnWatch()
    }

    /** The wearer sent the face zip again, or chose that face: it can be named again. */
    private fun wffFaceChosen() {
        wffFaceCover.faceChosen()
        showWffFaceOnWatch()
    }

    private fun showWffFaceOnWatch() {
        _uiState.update { it.copy(wffFaceOnWatch = wffFaceOnWatch(wearPlugin.watchFacePushStatus.value, wffFaceCover.designSentAfter)) }
    }

    // ---- PERSONAL PATCH: Watch Face Format face zips in the list, see WffFaceDesigns.kt ----

    /** The wearer picked [item] in the import list: a face zip goes to the watch as a face, a design goes the old way. */
    fun selectImportItem(item: CwfImportItemState) {
        if (item.wffFace) selectWffFace(item.cwfFile) else selectWatchface(item.cwfFile)
    }

    /** Sends face zips to the watch. Tests shorten its waits. */
    internal val wffFaceToWatch = WffFaceToWatch(wearPlugin, rxBus, rh, dateUtil, preferences, config)

    private suspend fun sendWffFace(bytes: ByteArray) {
        val outcome = wffFaceToWatch.send(bytes)
        if (outcome.sent) wffFaceChosen() // the line "On the watch: ...", see WffFaceCover.kt
        _toastEvent.emit(outcome.message)
    }

    /**
     * Sends the face zip of [cwfFile] to the watch, cut down to the face that watch can run. The list
     * closes at once; the message comes when the send is done. The night list never shows face zips.
     */
    private fun selectWffFace(cwfFile: CwfFile) {
        _uiState.update { it.copy(showImportList = false, importItems = emptyList(), nightFace = it.nightFace.copy(importForNight = false)) }
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = designImport.readFace(cwfFile)
            if (bytes == null) _toastEvent.emit(rh.gs(SyncStrings.wear_not_a_watchface_file))
            else sendWffFace(bytes)
        }
    }
}
