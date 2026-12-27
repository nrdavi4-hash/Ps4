package com.example.ui.state

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PkgBridgeApplication
import com.example.core.bridge.BridgeLaunchReport
import com.example.core.bridge.BridgeLogEntry
import com.example.core.bridge.BridgeLogLevel
import com.example.core.bridge.BridgeModuleStatus
import com.example.core.input.ConsoleButton
import com.example.core.input.ControllerProfile
import com.example.core.input.InputMappingConfig
import com.example.core.input.TouchOverlayStyle
import com.example.core.input.keyCodeToReadableName
import com.example.core.pkg.PkgFormat
import android.view.Surface
import com.example.core.pkg.PkgMetadata
import com.example.core.pkg.ScanEvent
import com.example.core.pkg.ScanProgress
import com.example.core.pkg.SfoEntry
import com.example.core.savedata.SaveDataRootInfo
import com.example.core.savedata.SaveDataSlot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryFilter(val label: String) {
    ALL("Todos"),
    PS4_VALID("PS4 Válidos"),
    WITH_COVER("Com Capa")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as PkgBridgeApplication).container
    private val pkgRepo = container.pkgRepository
    private val inputRepo = container.inputMappingRepository
    private val saveManager = container.saveDataManager
    private val bridge = container.executionBridge

    private var scanJob: Job? = null

    val allPackages: StateFlow<List<PkgMetadata>> = pkgRepo.packagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inputConfig: StateFlow<InputMappingConfig> = inputRepo.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), InputMappingConfig())

    val lastPkgFolderUri: StateFlow<String?> = inputRepo.lastPkgFolderUriFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val externalSaveDataUri: StateFlow<String?> = inputRepo.externalSaveDataUriFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bridgeLogs: StateFlow<List<BridgeLogEntry>> = bridge.logs
    val lastLaunchReport: StateFlow<BridgeLaunchReport?> = bridge.lastReport

    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(LibraryFilter.ALL)
    val activeFilter: StateFlow<LibraryFilter> = _activeFilter.asStateFlow()

    private val _selectedPackageUri = MutableStateFlow<String?>(null)
    val selectedPackage: StateFlow<PkgMetadata?> = combine(
        allPackages,
        _selectedPackageUri
    ) { pkgs, uri ->
        if (uri == null) null else pkgs.firstOrNull { it.uriString == uri }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val filteredPackages: StateFlow<List<PkgMetadata>> = combine(
        allPackages,
        _searchQuery,
        _activeFilter
    ) { pkgs, query, filter ->
        pkgs.filter { pkg ->
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.PS4_VALID -> pkg.format == PkgFormat.PS4_CNT && pkg.isValidHeader
                LibraryFilter.WITH_COVER -> !pkg.coverArtPath.isNullOrBlank()
            }
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                pkg.displayTitle.contains(q, ignoreCase = true) ||
                pkg.titleId.contains(q, ignoreCase = true) ||
                pkg.contentId.contains(q, ignoreCase = true) ||
                pkg.fileName.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _saveDataInfo = MutableStateFlow(
        SaveDataRootInfo(
            internalRootPath = saveManager.internalRootDir.absolutePath,
            externalSafUri = null,
            externalSafLabel = "Não vinculado (usando armazenamento interno)",
            totalBytes = 0L,
            slots = emptyList()
        )
    )
    val saveDataInfo: StateFlow<SaveDataRootInfo> = _saveDataInfo.asStateFlow()

    private val _capturingButton = MutableStateFlow<ConsoleButton?>(null)
    val capturingButton: StateFlow<ConsoleButton?> = _capturingButton.asStateFlow()

    private val _lastCapturedKeyEvent = MutableStateFlow<String?>(null)
    val lastCapturedKeyEvent: StateFlow<String?> = _lastCapturedKeyEvent.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isLaunching = MutableStateFlow(false)
    val isLaunching: StateFlow<Boolean> = _isLaunching.asStateFlow()

    private val _standaloneSfoEntries = MutableStateFlow<List<SfoEntry>>(emptyList())
    val standaloneSfoEntries: StateFlow<List<SfoEntry>> = _standaloneSfoEntries.asStateFlow()

    private val _isGameSessionActive = MutableStateFlow(false)
    val isGameSessionActive: StateFlow<Boolean> = _isGameSessionActive.asStateFlow()

    private val _pressedGameButtons = MutableStateFlow<Set<ConsoleButton>>(emptySet())
    val pressedGameButtons: StateFlow<Set<ConsoleButton>> = _pressedGameButtons.asStateFlow()

    private val _lastGameInputLabel = MutableStateFlow("Nenhuma entrada recebida ainda")
    val lastGameInputLabel: StateFlow<String> = _lastGameInputLabel.asStateFlow()

    private val _videoSurfaceStatus = MutableStateFlow("Aguardando anexação da Surface…")
    val videoSurfaceStatus: StateFlow<String> = _videoSurfaceStatus.asStateFlow()

    val bridgeModules: StateFlow<List<BridgeModuleStatus>> = combine(
        inputConfig,
        _saveDataInfo
    ) { cfg, saveInfo ->
        bridge.getModuleStatuses(cfg, saveInfo.internalRootPath)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshSaveData()
        viewModelScope.launch {
            externalSaveDataUri.collect { uri ->
                _saveDataInfo.value = saveManager.loadRootInfo(uri)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: LibraryFilter) {
        _activeFilter.value = filter
    }

    fun selectPackage(uriString: String?) {
        _selectedPackageUri.value = uriString
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // ---- Scanner de pastas SAF & Importação .pkg ----

    fun onFolderSelected(treeUri: Uri) {
        persistReadWriteUri(treeUri)
        viewModelScope.launch {
            inputRepo.saveLastPkgFolderUri(treeUri.toString())
        }
        startFolderScan(treeUri)
    }

    fun rescanLastFolder() {
        val last = lastPkgFolderUri.value ?: return
        startFolderScan(Uri.parse(last))
    }

    private fun startFolderScan(treeUri: Uri) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            bridge.appendLog("SCAN", "Iniciando varredura SAF em $treeUri", BridgeLogLevel.INFO)
            pkgRepo.scanFolderAndCache(treeUri).collect { event ->
                when (event) {
                    is ScanEvent.Progress -> _scanProgress.value = event.progress
                    is ScanEvent.Found -> {
                        bridge.appendLog(
                            "PKG",
                            "Detectado: ${event.metadata.fileName} [${event.metadata.format.label} / ${event.metadata.titleId}]",
                            if (event.metadata.isValidHeader) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
                        )
                    }
                    is ScanEvent.Completed -> {
                        _scanProgress.value = event.progress
                        val count = event.packages.size
                        _statusMessage.value = if (count > 0) {
                            "$count pacote(s) .pkg encontrado(s) em ${event.progress.scannedDirectories} pasta(s)."
                        } else {
                            "Nenhum arquivo .pkg encontrado em ${event.progress.scannedDirectories} pasta(s) escaneadas."
                        }
                        bridge.appendLog(
                            "SCAN",
                            "Concluído: $count .pkg em ${event.progress.scannedFiles} arquivo(s).",
                            BridgeLogLevel.SUCCESS
                        )
                    }
                    is ScanEvent.Failed -> {
                        _scanProgress.value = ScanProgress(isScanning = false, errorMessage = event.message)
                        _statusMessage.value = event.message
                        bridge.appendLog("SCAN", event.message, BridgeLogLevel.ERROR)
                    }
                }
            }
        }
    }

    fun onSinglePkgSelected(uri: Uri) {
        persistReadOnlyUri(uri)
        viewModelScope.launch {
            val meta = pkgRepo.importSinglePkg(uri)
            _selectedPackageUri.value = meta.uriString
            _statusMessage.value = "Pacote '${meta.displayTitle}' analisado (${meta.format.label})."
            bridge.appendLog(
                "PKG",
                "Importação individual: ${meta.fileName} (${meta.magicBytesHex} → ${meta.titleId}).",
                if (meta.isValidHeader) BridgeLogLevel.SUCCESS else BridgeLogLevel.WARNING
            )
        }
    }

    fun onStandaloneSfoSelected(uri: Uri) {
        viewModelScope.launch {
            val entries = pkgRepo.readStandaloneSfo(uri)
            _standaloneSfoEntries.value = entries
            _statusMessage.value = if (entries.isNotEmpty()) {
                "${entries.size} entrada(s) lidas de PARAM.SFO."
            } else {
                "Arquivo selecionado não contém uma tabela PARAM.SFO válida."
            }
            bridge.appendLog("SFO", "PARAM.SFO lido: ${entries.size} chave(s).", BridgeLogLevel.INFO)
        }
    }

    fun clearStandaloneSfo() {
        _standaloneSfoEntries.value = emptyList()
    }

    fun removePackage(uriString: String) {
        viewModelScope.launch {
            pkgRepo.removePackage(uriString)
            if (_selectedPackageUri.value == uriString) {
                _selectedPackageUri.value = null
            }
            _statusMessage.value = "Pacote removido da biblioteca local."
        }
    }

    fun clearLibrary() {
        viewModelScope.launch {
            pkgRepo.clearLibrary()
            _selectedPackageUri.value = null
            _statusMessage.value = "Cache local da biblioteca limpo."
        }
    }

    fun updateCoverArt(uriString: String, imageUri: Uri) {
        viewModelScope.launch {
            val ok = pkgRepo.updateCoverFromUri(uriString, imageUri)
            _statusMessage.value = if (ok) {
                "Capa do jogo atualizada."
            } else {
                "Imagem inválida ou muito pequena (mínimo 64x64 px)."
            }
            if (ok) {
                bridge.appendLog("COVER", "Capa manual aplicada via Photo Picker.", BridgeLogLevel.SUCCESS)
            }
        }
    }

    // ---- Sessão de Jogo / Ponte de Vídeo & Input ----

    fun startGameSession(pkg: PkgMetadata) {
        _selectedPackageUri.value = pkg.uriString
        _isGameSessionActive.value = true
        _pressedGameButtons.value = emptySet()
        _lastGameInputLabel.value = "Aguardando comando…"
        viewModelScope.launch {
            bridge.prepareExecution(pkg, inputConfig.value)
            refreshSaveData()
        }
    }

    fun endGameSession() {
        _isGameSessionActive.value = false
        _pressedGameButtons.value = emptySet()
        bridge.detachVideoSurface()
    }

    fun onVideoSurfaceCreated(surface: Surface) {
        val status = bridge.attachVideoSurface(surface)
        _videoSurfaceStatus.value = status
    }

    fun onVideoSurfaceDestroyed() {
        bridge.detachVideoSurface()
        _videoSurfaceStatus.value = "Surface desanexada"
    }

    fun onVirtualButtonChanged(button: ConsoleButton, pressed: Boolean) {
        _pressedGameButtons.value = if (pressed) {
            _pressedGameButtons.value + button
        } else {
            _pressedGameButtons.value - button
        }
        _lastGameInputLabel.value = "${button.shortSymbol} ${button.label} (${if (pressed) "ON" else "OFF"})"
        bridge.dispatchButtonInput(button.id, pressed)
    }

    fun onVirtualAnalogChanged(stickId: String, x: Float, y: Float) {
        if (x != 0f || y != 0f) {
            _lastGameInputLabel.value = String.format("Analógico %s: X=%.2f Y=%.2f", stickId, x, y)
        }
        bridge.dispatchAnalogInput(stickId, x, y)
    }

    // ---- Mapeamento de Controles ----

    fun startKeyCapture(button: ConsoleButton) {
        _capturingButton.value = button
        _lastCapturedKeyEvent.value = null
    }

    fun cancelKeyCapture() {
        _capturingButton.value = null
    }

    fun handleHardwareKeyEvent(keyEvent: KeyEvent): Boolean {
        val target = _capturingButton.value
        if (target != null) {
            if (keyEvent.action != KeyEvent.ACTION_DOWN) return false
            val keyCode = keyEvent.keyCode
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_UNKNOWN) {
                return false
            }
            val readable = keyCodeToReadableName(keyCode)
            _lastCapturedKeyEvent.value = readable
            _capturingButton.value = null
            viewModelScope.launch {
                inputRepo.updateBinding(target, keyCode)
                bridge.appendLog("INPUT", "Botão ${target.label} mapeado para '$readable' ($keyCode).", BridgeLogLevel.SUCCESS)
                _statusMessage.value = "${target.label} → $readable"
            }
            return true
        }

        // Durante a sessão de jogo, encaminha eventos de controles Bluetooth/USB mapeados
        if (_isGameSessionActive.value) {
            val mappedButton = inputConfig.value.bindings.entries
                .firstOrNull { it.value == keyEvent.keyCode }?.key ?: return false
            val pressed = when (keyEvent.action) {
                KeyEvent.ACTION_DOWN -> true
                KeyEvent.ACTION_UP -> false
                else -> return false
            }
            onVirtualButtonChanged(mappedButton, pressed)
            return true
        }

        return false
    }

    fun assignKeyManually(button: ConsoleButton, keyCode: Int) {
        _capturingButton.value = null
        val readable = keyCodeToReadableName(keyCode)
        viewModelScope.launch {
            inputRepo.updateBinding(button, keyCode)
            bridge.appendLog("INPUT", "${button.label} atribuído manualmente para '$readable'.", BridgeLogLevel.INFO)
        }
    }

    fun selectProfile(profile: ControllerProfile) {
        viewModelScope.launch {
            inputRepo.applyProfile(profile)
            bridge.appendLog("INPUT", "Perfil de controle alterado para '${profile.displayName}'.", BridgeLogLevel.INFO)
        }
    }

    fun updateDeadzones(left: Float, right: Float, trigger: Float) {
        viewModelScope.launch {
            inputRepo.updateDeadzones(left, right, trigger)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            inputRepo.setVibrationEnabled(enabled)
        }
    }

    fun setTouchOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            inputRepo.setTouchOverlayEnabled(enabled)
        }
    }

    fun setTouchStyle(style: TouchOverlayStyle) {
        viewModelScope.launch {
            inputRepo.setTouchStyle(style)
            bridge.appendLog("TOUCH", "Layout touch alterado para '${style.displayName}'.", BridgeLogLevel.INFO)
        }
    }

    fun updateTouchAppearance(opacity: Float, scale: Float) {
        viewModelScope.launch {
            inputRepo.updateTouchAppearance(opacity, scale)
        }
    }

    fun resetControllerDefaults() {
        viewModelScope.launch {
            inputRepo.resetDefaults()
            _statusMessage.value = "Mapeamento restaurado para o perfil padrão."
            bridge.appendLog("INPUT", "Mapeamento restaurado para os valores padrão.", BridgeLogLevel.INFO)
        }
    }

    // ---- Gerenciador de Save Data ----

    fun refreshSaveData() {
        viewModelScope.launch {
            _saveDataInfo.value = saveManager.loadRootInfo(externalSaveDataUri.value)
        }
    }

    fun onExternalSaveFolderSelected(treeUri: Uri) {
        persistReadWriteUri(treeUri)
        viewModelScope.launch {
            inputRepo.saveExternalSaveDataUri(treeUri.toString())
            _saveDataInfo.value = saveManager.loadRootInfo(treeUri.toString())
            _statusMessage.value = "Diretório externo de Save Data vinculado via SAF."
            bridge.appendLog("SAVEDATA", "Pasta SAF externa vinculada: $treeUri", BridgeLogLevel.SUCCESS)
        }
    }

    fun unlinkExternalSaveFolder() {
        viewModelScope.launch {
            inputRepo.saveExternalSaveDataUri(null)
            _saveDataInfo.value = saveManager.loadRootInfo(null)
            _statusMessage.value = "Pasta externa desvinculada. Usando diretório interno."
        }
    }

    fun createSaveSlot(titleId: String) {
        viewModelScope.launch {
            val slot: SaveDataSlot = saveManager.ensureSlotForTitle(titleId)
            refreshSaveData()
            _statusMessage.value = "Diretório de Save Data criado para ${slot.titleId}."
            bridge.appendLog("SAVEDATA", "Slot pronto: ${slot.absolutePath}", BridgeLogLevel.SUCCESS)
        }
    }

    fun deleteSaveSlot(titleId: String) {
        viewModelScope.launch {
            val ok = saveManager.deleteSlot(titleId)
            refreshSaveData()
            _statusMessage.value = if (ok) "Slot $titleId excluído." else "Não foi possível excluir $titleId."
            bridge.appendLog(
                "SAVEDATA",
                if (ok) "Slot $titleId removido." else "Falha ao remover slot $titleId.",
                if (ok) BridgeLogLevel.WARNING else BridgeLogLevel.ERROR
            )
        }
    }

    fun exportSlotToDestination(titleId: String, destinationTreeUri: Uri) {
        persistReadWriteUri(destinationTreeUri)
        viewModelScope.launch {
            val result = saveManager.exportSlotToSaf(titleId, destinationTreeUri)
            result.onSuccess { count ->
                _statusMessage.value = "Backup de $titleId exportado ($count arquivo(s))."
                bridge.appendLog("SAVEDATA", "Backup exportado: $titleId ($count arquivo(s)).", BridgeLogLevel.SUCCESS)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Erro ao exportar backup."
                _statusMessage.value = msg
                bridge.appendLog("SAVEDATA", msg, BridgeLogLevel.ERROR)
            }
        }
    }

    // ---- Ponte de Execução do Binário ----

    fun prepareAndLaunchBridge(pkg: PkgMetadata) {
        viewModelScope.launch {
            _isLaunching.value = true
            val report = bridge.prepareExecution(pkg, inputConfig.value)
            refreshSaveData()
            _isLaunching.value = false
            _statusMessage.value = report.summary
        }
    }

    fun clearBridgeLogs() {
        bridge.clearLogs()
    }

    private fun persistReadWriteUri(uri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            getApplication<Application>().contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            persistReadOnlyUri(uri)
        }
    }

    private fun persistReadOnlyUri(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }
}
