package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.*
import com.example.model.*
import com.example.platform.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class WorkstationViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val ttsManager = TtsManager(appContext)
    private val geminiRepo = GeminiAiRepository()

    private val _state = MutableStateFlow(WorkstationState())
    val state: StateFlow<WorkstationState> = _state.asStateFlow()

    // Modal visibility states
    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()
    private val _operandOpen = MutableStateFlow(false)
    val operandOpen: StateFlow<Boolean> = _operandOpen.asStateFlow()
    private val _shortcutsOpen = MutableStateFlow(false)
    val shortcutsOpen: StateFlow<Boolean> = _shortcutsOpen.asStateFlow()
    private val _screenReaderOpen = MutableStateFlow(false)
    val screenReaderOpen: StateFlow<Boolean> = _screenReaderOpen.asStateFlow()
    private val _federationOpen = MutableStateFlow(false)
    val federationOpen: StateFlow<Boolean> = _federationOpen.asStateFlow()
    private val _joinerBusOpen = MutableStateFlow(false)
    val joinerBusOpen: StateFlow<Boolean> = _joinerBusOpen.asStateFlow()
    private val _macroModalOpen = MutableStateFlow(false)
    val macroModalOpen: StateFlow<Boolean> = _macroModalOpen.asStateFlow()
    private val _visionModalOpen = MutableStateFlow(false)
    val visionModalOpen: StateFlow<Boolean> = _visionModalOpen.asStateFlow()
    private val _selectedSparseNode = MutableStateFlow<SparsebundleBandNode?>(null)
    val selectedSparseNode: StateFlow<SparsebundleBandNode?> = _selectedSparseNode.asStateFlow()

    // Terminal logs per pane
    private val _logs = MutableStateFlow<Map<TerminalPaneId, List<TerminalLog>>>(initialLogs())
    val logs: StateFlow<Map<TerminalPaneId, List<TerminalLog>>> = _logs.asStateFlow()

    // Macros & VFS
    private val _macros = MutableStateFlow(MacroAndVfsStore.defaultMacros())
    val macros: StateFlow<List<TerminalMacro>> = _macros.asStateFlow()
    private val _vfsNodes = MutableStateFlow(MacroAndVfsStore.defaultVfsNodes())
    val vfsNodes: StateFlow<List<VfsNode>> = _vfsNodes.asStateFlow()
    private val _vfsHistory = MutableStateFlow(VfsNavigationHistory())
    val vfsHistory: StateFlow<VfsNavigationHistory> = _vfsHistory.asStateFlow()

    // Sparsebundle 26 nodes & GitHub dataset
    private val _sparseNodes = MutableStateFlow(HashInversionSolver.generate26SparsebundleNodes())
    val sparseNodes: StateFlow<List<SparsebundleBandNode>> = _sparseNodes.asStateFlow()
    private val _lastInversion = MutableStateFlow<InversionResult?>(HashInversionSolver.solve("0x742c"))
    val lastInversion: StateFlow<InversionResult?> = _lastInversion.asStateFlow()
    private val _githubRepo = MutableStateFlow<GitHubRepoSnapshot?>(null)
    val githubRepo: StateFlow<GitHubRepoSnapshot?> = _githubRepo.asStateFlow()
    private val _githubLoading = MutableStateFlow(false)
    val githubLoading: StateFlow<Boolean> = _githubLoading.asStateFlow()

    // Em-Dash chains, Drive files, Base trackers, Announcements
    private val _emDashChains = MutableStateFlow<List<EmDashChain>>(emptyList())
    val emDashChains: StateFlow<List<EmDashChain>> = _emDashChains.asStateFlow()
    private val _driveFiles = MutableStateFlow(initialDriveFiles())
    val driveFiles: StateFlow<List<DriveFile>> = _driveFiles.asStateFlow()
    private val _baseTrackers = MutableStateFlow(initialBaseTrackers())
    val baseTrackers: StateFlow<List<BaseValueRecord>> = _baseTrackers.asStateFlow()
    private val _announcements = MutableStateFlow(initialAnnouncements())
    val announcements: StateFlow<List<Announcement>> = _announcements.asStateFlow()

    // Arbitrage, Mining, Federation
    private val _arbitrageOpps = MutableStateFlow(ArbitrageEngine.scanSpreads())
    val arbitrageOpps: StateFlow<List<ArbitrageOpportunity>> = _arbitrageOpps.asStateFlow()
    private val _selectedArbPair = MutableStateFlow<ArbitrageOpportunity?>(_arbitrageOpps.value.firstOrNull())
    val selectedArbPair: StateFlow<ArbitrageOpportunity?> = _selectedArbPair.asStateFlow()
    private val _paperTrades = MutableStateFlow<List<PaperTradeResult>>(emptyList())
    val paperTrades: StateFlow<List<PaperTradeResult>> = _paperTrades.asStateFlow()

    private val _miningState = MutableStateFlow(MiningStateSnapshot())
    val miningState: StateFlow<MiningStateSnapshot> = _miningState.asStateFlow()
    private var miningJob: Job? = null

    private val _upstreamProbeResult = MutableStateFlow("Not probed yet. Tap Probe Upstream to query api.crypticnews.org.")
    val upstreamProbeResult: StateFlow<String> = _upstreamProbeResult.asStateFlow()
    private val _bridgeChallenge = MutableStateFlow(BridgeChallengeState())
    val bridgeChallenge: StateFlow<BridgeChallengeState> = _bridgeChallenge.asStateFlow()
    private val _mcpSessions = MutableStateFlow(listOf(CrypticFederationEngine.createOperatorMcpSession()))
    val mcpSessions: StateFlow<List<McpSessionEntry>> = _mcpSessions.asStateFlow()
    private val _mcpLastOutput = MutableStateFlow("MCP RPC ready (2025-03-26). Execute a tool below.")
    val mcpLastOutput: StateFlow<String> = _mcpLastOutput.asStateFlow()
    private val _browserApprovals = MutableStateFlow(CrypticFederationEngine.initialApprovals())
    val browserApprovals: StateFlow<List<BrowserApprovalItem>> = _browserApprovals.asStateFlow()
    private val _auditEvents = MutableStateFlow(
        listOf(CrypticFederationEngine.auditEvent("registry", "CRYPTIC v0.9.3 initialized; port 8768 removed"))
    )
    val auditEvents: StateFlow<List<CrypticAuditEvent>> = _auditEvents.asStateFlow()

    // Joiner Bus & Operand Inverse & Vision
    private val _busTrace = MutableStateFlow<List<BusStepResult>>(emptyList())
    val busTrace: StateFlow<List<BusStepResult>> = _busTrace.asStateFlow()
    private val _busHistory = MutableStateFlow<List<String>>(emptyList())
    val busHistory: StateFlow<List<String>> = _busHistory.asStateFlow()
    private val _inverseResult = MutableStateFlow(JoinerCommandBus.computeInverseWithHtmlEquivalent("2x + 3", 9.0))
    val inverseResult: StateFlow<InverseFunctionResult> = _inverseResult.asStateFlow()

    private val _visionBitmap = MutableStateFlow<Bitmap?>(null)
    val visionBitmap: StateFlow<Bitmap?> = _visionBitmap.asStateFlow()
    private val _visionAnalysis = MutableStateFlow<String?>(null)
    val visionAnalysis: StateFlow<String?> = _visionAnalysis.asStateFlow()
    private val _visionLoading = MutableStateFlow(false)
    val visionLoading: StateFlow<Boolean> = _visionLoading.asStateFlow()

    val voiceManager = VoiceCommandManager(appContext) { transcript ->
        val parsed = SpeechCommandTranslator.translate(transcript, _state.value.selectedCompactPane)
        _lastVoiceParsed.value = parsed
        addAnnouncement(AnnouncementType.SPEECH, "Voice parsed: ${parsed.command} -> ${parsed.targetPane.label}")
        if (_state.value.voiceAutoRun && parsed.command.isNotBlank()) {
            executeCommand(parsed.targetPane, parsed.command)
        }
    }
    private val _lastVoiceParsed = MutableStateFlow<VoiceParsedResult?>(null)
    val lastVoiceParsed: StateFlow<VoiceParsedResult?> = _lastVoiceParsed.asStateFlow()

    val motionController = MotionTraceController(
        appContext = appContext,
        scope = viewModelScope,
        onAutoMacroTriggered = { cmd, label ->
            appendLog(TerminalPaneId.CODEX, "AUTO-TRACE[$label] -> dispatching '$cmd'", LogSeverity.SUCCESS)
            executeCommand(TerminalPaneId.CODEX, cmd)
        },
        onAnnounce = { msg -> addAnnouncement(AnnouncementType.KERNEL, msg) }
    )

    init {
        viewModelScope.launch {
            _macros.value = MacroAndVfsStore.loadMacros(appContext)
            _vfsNodes.value = MacroAndVfsStore.loadVfsNodes(appContext)
        }
        startTelemetryLoops()
    }

    private fun startTelemetryLoops() {
        val surnames = listOf("Mendoza", "Gallagher", "Chen", "Vance", "Russo", "Kowalski", "Nakamura", "Lindqvist")
        val sources = listOf("[Yearbook]", "[HealthRec]", "[GoogleFinder]", "[Google+]", "[TaxFiling]", "[501c3]")
        viewModelScope.launch {
            while (isActive) {
                delay(3800L)
                if (!_state.value.voidActive && !_state.value.zeroMotion) {
                    val src = sources.random()
                    val tgt = (sources - src).random()
                    val chain = EmDashChain(
                        id = "emd_${System.currentTimeMillis()}",
                        timestamp = nowTs(),
                        sourceLabel = src,
                        targetLabel = tgt,
                        surname = surnames.random(),
                        correlationScore = 91.0 + Random.nextDouble() * 8.5,
                        lane = Random.nextInt(1, 5)
                    )
                    _emDashChains.update { (listOf(chain) + it).take(16) }
                    _state.update { cur ->
                        cur.copy(
                            telemetryHue = (cur.telemetryHue + 11f) % 360f,
                            computationRate = (cur.computationRate - 1).coerceAtLeast(1)
                        )
                    }
                }
            }
        }
    }

    // Navigation & Modal controls
    fun setWorkspace(view: WorkspaceView) {
        _state.update { it.copy(activeWorkspace = view) }
        addAnnouncement(AnnouncementType.KERNEL, "Switched workspace to ${view.label}")
    }

    fun setTripaneLayout(layout: TripaneLayoutMode) = _state.update { it.copy(tripaneLayout = layout) }
    fun setCompactPane(pane: TerminalPaneId) = _state.update { it.copy(selectedCompactPane = pane) }
    fun setSettingsOpen(open: Boolean) = _settingsOpen.update { open }
    fun setOperandOpen(open: Boolean) = _operandOpen.update { open }
    fun setShortcutsOpen(open: Boolean) = _shortcutsOpen.update { open }
    fun setScreenReaderOpen(open: Boolean) = _screenReaderOpen.update { open }
    fun setFederationOpen(open: Boolean) = _federationOpen.update { open }
    fun setJoinerBusOpen(open: Boolean) = _joinerBusOpen.update { open }
    fun setMacroModalOpen(open: Boolean) = _macroModalOpen.update { open }
    fun setVisionModalOpen(open: Boolean) = _visionModalOpen.update { open }
    fun selectSparseNode(node: SparsebundleBandNode?) = _selectedSparseNode.update { node }

    fun togglePrivacyShield() = _state.update { it.copy(privacyShield = !it.privacyShield) }
    fun toggleZeroMotion() = _state.update { it.copy(zeroMotion = !it.zeroMotion) }
    fun toggleGradientTheme() = _state.update { it.copy(gradientTheme = !it.gradientTheme) }
    fun toggleMarginDocked() = _state.update { it.copy(marginDocked = !it.marginDocked) }
    fun toggleScreensaver() = _state.update { it.copy(screensaverActive = !it.screensaverActive) }
    fun toggleVoiceAutoRun() = _state.update { it.copy(voiceAutoRun = !it.voiceAutoRun) }
    fun toggleDwellVisible() = _state.update { it.copy(dwellVisible = !it.dwellVisible) }
    fun toggleDwellLocked() = _state.update { it.copy(dwellLocked = !it.dwellLocked, dwellVisible = true) }
    fun toggleRubikPlaying() = _state.update { it.copy(rubikPlaying = !it.rubikPlaying) }
    fun setRubikScaleCoeff(v: Float) = _state.update { it.copy(rubikScaleCoeff = v.coerceIn(0.5f, 2.0f)) }
    fun setForestMode(mode: ForestMode) = _state.update { it.copy(forestMode = mode) }
    fun setForestAspect(ratio: CanvasAspectRatio) = _state.update { it.copy(forestAspectRatio = ratio) }
    fun setForestScale(scale: Float) = _state.update { it.copy(forestScale = scale.coerceIn(0.5f, 1.8f)) }
    fun toggleForestReticle() = _state.update { it.copy(showReticle = !it.showReticle) }
    fun toggleForestHideUi() = _state.update { it.copy(forestHideUi = !it.forestHideUi) }
    fun setTextBrightness(v: Float) = _state.update { it.copy(textBrightness = v.coerceIn(0.4f, 1.0f)) }
    fun setFontScale(v: Float) = _state.update { it.copy(fontScale = v.coerceIn(1.0f, 1.5f)) }
    fun toggleExpandedSpacing() = _state.update { it.copy(expandedSpacing = !it.expandedSpacing) }

    fun toggleSpeechSynthesis() {
        val next = !_state.value.speechSynthesisEnabled
        _state.update { it.copy(speechSynthesisEnabled = next) }
        ttsManager.updateConfig(next, _state.value.speechRate)
    }

    fun setSpeechRate(rate: Float) {
        val r = rate.coerceIn(0.7f, 2.0f)
        _state.update { it.copy(speechRate = r) }
        ttsManager.updateConfig(_state.value.speechSynthesisEnabled, r)
    }

    fun updateRotation(dx: Float, dy: Float) {
        _state.update { it.copy(rotationX = it.rotationX + dy * 0.008f, rotationY = it.rotationY + dx * 0.008f) }
    }

    fun reset4DCamera() {
        _state.update { it.copy(camera4D = Camera4D(), rotationX = 0.42f, rotationY = 0.55f) }
    }

    fun autoOptimizeAccessibility() {
        _state.update {
            it.copy(
                zeroMotion = true,
                textBrightness = 1.0f,
                speechSynthesisEnabled = true,
                speechRate = 1.1f,
                fontScale = 1.15f,
                expandedSpacing = true
            )
        }
        ttsManager.updateConfig(true, 1.1f)
        speakText("Accessibility matrix auto-optimized for WCAG AAA high contrast and reduced motion.")
    }

    fun speakText(text: String) {
        ttsManager.speak(text, flush = true)
    }

    fun addAnnouncement(type: AnnouncementType, text: String) {
        val ann = Announcement("ann_${System.nanoTime()}", nowTs(), type, text)
        _announcements.update { (listOf(ann) + it).take(30) }
        if (_state.value.speechSynthesisEnabled && type == AnnouncementType.SPEECH) {
            ttsManager.speak(text)
        }
    }

    fun executeCommand(pane: TerminalPaneId, rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return
        appendLog(pane, "${pane.promptPrefix} $cmd", LogSeverity.INFO)

        // Macro expansion
        if (cmd.startsWith("@")) {
            val macro = _macros.value.firstOrNull { it.name.equals(cmd, ignoreCase = true) }
            if (macro != null) {
                appendLog(pane, "Expanding macro ${macro.name} -> ${macro.command}", LogSeverity.SYSTEM)
                executeCommand(macro.targetPane, macro.command)
            } else {
                appendLog(pane, "Macro not found: $cmd", LogSeverity.ERROR)
            }
            return
        }

        val lower = cmd.lowercase()
        when {
            lower == "clear" -> _logs.update { it + (pane to emptyList()) }
            lower == "help" -> appendLog(
                pane,
                "Commands: solve <hex>, github <owner/repo>, ask <prompt>, cd/ls/pwd/back/forward, inverse <eq>, rubik, status, /settings",
                LogSeverity.SYSTEM
            )
            lower == "/settings" || lower == "settings" -> {
                _settingsOpen.value = true
                appendLog(pane, "Opened Accessibility & Workstation Settings Matrix.", LogSeverity.SUCCESS)
            }
            lower == "vision" -> {
                _visionModalOpen.value = true
                appendLog(pane, "Opened Vision Capture Scanner.", LogSeverity.SUCCESS)
            }
            lower == "rubik" || lower == "sparsebundle" -> {
                _selectedSparseNode.value = _sparseNodes.value.firstOrNull()
                appendLog(pane, "Opened 8MB Sparsebundle Band Inspector (${_sparseNodes.value.size} orbiting bands).", LogSeverity.SUCCESS)
            }
            lower.startsWith("solve") -> {
                val seed = cmd.substringAfter("solve", "").trim().ifEmpty { "0x742c" }
                val res = HashInversionSolver.solve(seed)
                _lastInversion.value = res
                _state.update { it.copy(telemetryHue = res.peakHue, computationRate = 14) }
                appendLog(
                    pane,
                    "INVERSE SOLVED [${res.direction}] ${res.inputHex} -> Prime ${res.solvedPrime} (1-tick=${res.oneTickFlippedHex}, ${res.latencyMs}ms)",
                    LogSeverity.SUCCESS
                )
            }
            lower.startsWith("github ") -> {
                val repo = cmd.substringAfter("github ").trim()
                fetchGitHubRepo(repo, pane)
            }
            lower.startsWith("ask ") || pane == TerminalPaneId.GEMINI -> {
                val query = if (lower.startsWith("ask ")) cmd.substringAfter("ask ").trim() else cmd
                runGeminiQuery(query, pane)
            }
            lower == "pwd" -> appendLog(pane, currentCwd(), LogSeverity.SYSTEM)
            lower == "back" -> goVfsBack()
            lower == "forward" -> goVfsForward()
            lower == "ls" || lower.startsWith("ls ") -> {
                val arg = cmd.substringAfter("ls", "").trim()
                val target = if (arg.isEmpty()) currentCwd() else MacroAndVfsStore.resolveVfsPath(currentCwd(), arg)
                val children = MacroAndVfsStore.getChildrenOfPath(_vfsNodes.value, target)
                val listing = if (children.isEmpty()) "(empty)" else children.joinToString("  ") {
                    if (it.type == VfsNodeType.DIR) "${it.name}/" else it.name
                }
                appendLog(pane, "$target: $listing", LogSeverity.INFO)
            }
            lower.startsWith("cd ") -> {
                val target = MacroAndVfsStore.resolveVfsPath(currentCwd(), cmd.substringAfter("cd ").trim())
                navigateVfs(target)
                appendLog(pane, "CWD -> ${currentCwd()}", LogSeverity.SUCCESS)
            }
            lower.startsWith("inverse") -> {
                val eq = cmd.substringAfter("inverse", "").trim().ifEmpty { "2x + 3" }
                computeOperandInverse(eq, 9.0)
                _operandOpen.value = true
                appendLog(pane, "Computed Operand Inverse for '$eq' -> ${_inverseResult.value.inverseFormula}", LogSeverity.SUCCESS)
            }
            lower.startsWith("query ") -> {
                val surname = cmd.substringAfter("query ").trim()
                val matches = _emDashChains.value.filter { it.surname.contains(surname, ignoreCase = true) }
                appendLog(pane, "Drive Query '$surname': ${matches.size} linked Em-Dash vectors across 6 datasets.", LogSeverity.SUCCESS)
            }
            lower == "link" -> maximizeLinkability()
            lower == "split" -> forceInverseSplit()
            lower == "void" -> _state.update { it.copy(voidActive = !it.voidActive) }
            lower == "mine" -> {
                val rcpt = MiningOrchestrator.mineCandidateBlock(_miningState.value.activeProfileId)
                _miningState.update { it.copy(blocksMined = it.blocksMined + 1, receipts = (listOf(rcpt) + it.receipts).take(20)) }
                appendLog(pane, "Mined Block ${rcpt.blockHashHex.take(18)}... (nonce=${rcpt.nonceHex})", LogSeverity.SUCCESS)
            }
            lower == "status" -> appendLog(
                pane,
                "PORTS: 8080/8081/8082 ACTIVE | REGISTRY: 3000/7331/8767 | OVERLAP: ${_state.value.overlapRate}% | LANE NODES: ${_state.value.activeNodesInLane}",
                LogSeverity.SYSTEM
            )
            else -> appendLog(pane, "Executed [$pane]: $cmd (OK)", LogSeverity.INFO)
        }
    }

    private fun runGeminiQuery(prompt: String, pane: TerminalPaneId) {
        val logId = "gem_${System.currentTimeMillis()}"
        appendLog(pane, "Gemini w/ Jules (gemini-3.8-flash): Streaming...", LogSeverity.AI, customId = logId)
        viewModelScope.launch {
            geminiRepo.streamJulesQuery(prompt).collect { ev ->
                when (ev) {
                    is GeminiStreamState.Loading -> Unit
                    is GeminiStreamState.Streaming -> updateLogText(pane, logId, "Jules> ${ev.partialText}")
                    is GeminiStreamState.Success -> {
                        updateLogText(pane, logId, "Jules> ${ev.fullText}")
                        addAnnouncement(AnnouncementType.SPEECH, "Gemini w/ Jules completed response.")
                    }
                    is GeminiStreamState.Error -> updateLogText(pane, logId, "Gemini Error: ${ev.message}", LogSeverity.ERROR)
                }
            }
        }
    }

    fun fetchGitHubRepo(ownerRepo: String, pane: TerminalPaneId = TerminalPaneId.CODEX) {
        _githubLoading.value = true
        viewModelScope.launch {
            val res = HashInversionSolver.fetchRepoDataset(ownerRepo)
            _githubLoading.value = false
            res.onSuccess { snap ->
                _githubRepo.value = snap
                appendLog(pane, "GitHub LIVE [${snap.fullName}]: ${snap.entries.size} entries loaded (${snap.stars}★)", LogSeverity.SUCCESS)
            }.onFailure { err ->
                appendLog(pane, "GitHub fetch failed: ${err.message}", LogSeverity.ERROR)
            }
        }
    }

    fun setVisionImage(bitmap: Bitmap) {
        _visionBitmap.value = bitmap
        _visionAnalysis.value = null
    }

    fun analyzeVisionImage(prompt: String) {
        val bmp = _visionBitmap.value ?: return
        _visionLoading.value = true
        viewModelScope.launch {
            val res = geminiRepo.analyzeVision(bmp, prompt)
            _visionLoading.value = false
            res.onSuccess { text ->
                _visionAnalysis.value = text
                addAnnouncement(AnnouncementType.SPEECH, "Vision Capture analysis complete.")
            }.onFailure { err ->
                _visionAnalysis.value = "Vision Error: ${err.localizedMessage ?: "Failed to analyze image."}"
            }
        }
    }

    // VFS & Macros
    fun currentCwd(): String = _vfsHistory.value.stack.getOrNull(_vfsHistory.value.index) ?: "/workspace/vault"
    fun canVfsBack(): Boolean = _vfsHistory.value.index > 0
    fun canVfsForward(): Boolean = _vfsHistory.value.index < _vfsHistory.value.stack.lastIndex

    fun navigateVfs(path: String) {
        val norm = MacroAndVfsStore.normalizePath(path)
        _vfsHistory.value = MacroAndVfsStore.pushHistory(_vfsHistory.value, norm)
    }

    fun goVfsBack() { _vfsHistory.value = MacroAndVfsStore.stepBack(_vfsHistory.value) }
    fun goVfsForward() { _vfsHistory.value = MacroAndVfsStore.stepForward(_vfsHistory.value) }

    fun addVfsFile(name: String, content: String = "Mounted local file", linkedCmd: String? = null) {
        val clean = name.trim().ifEmpty { return }
        val fullPath = MacroAndVfsStore.resolveVfsPath(currentCwd(), clean)
        val node = VfsNode("vfs_${System.currentTimeMillis()}", clean, fullPath, VfsNodeType.FILE, content, linkedCmd, content.length.toLong())
        val next = _vfsNodes.value.filterNot { it.path == fullPath } + node
        _vfsNodes.value = next
        viewModelScope.launch { MacroAndVfsStore.saveVfsNodes(appContext, next) }
    }

    fun saveMacro(name: String, command: String, description: String) {
        val prefixed = if (name.startsWith("@")) name else "@$name"
        val m = TerminalMacro("mac_${System.currentTimeMillis()}", prefixed, command, description, TerminalPaneId.CODEX, nowTs())
        val next = _macros.value.filterNot { it.name.equals(prefixed, ignoreCase = true) } + m
        _macros.value = next
        viewModelScope.launch { MacroAndVfsStore.saveMacros(appContext, next) }
    }

    fun deleteMacro(id: String) {
        val next = _macros.value.filterNot { it.id == id }
        _macros.value = next
        viewModelScope.launch { MacroAndVfsStore.saveMacros(appContext, next) }
    }

    // Merkle & Dataset actions
    fun maximizeLinkability() {
        _state.update { it.copy(activeNodesInLane = 14, isHalvedSplitState = false, overlapRate = 99.42, computationRate = 14) }
        addAnnouncement(AnnouncementType.KERNEL, "Linkability maximized across 6 datasets (99.42%).")
    }

    fun forceInverseSplit() {
        _state.update { it.copy(activeNodesInLane = 0, isHalvedSplitState = true, overlapRate = 50.0, computationRate = 0) }
        addAnnouncement(AnnouncementType.KERNEL, "32bit:64bit Inverse Halving Split engaged.")
    }

    // Joiner Bus & Operand Inverse
    fun executeJoinerPipeline(rawPipeline: String) {
        val steps = JoinerCommandBus.parsePipeline(rawPipeline)
        val results = steps.map { step ->
            val t0 = System.nanoTime()
            when (step.target) {
                "codex" -> executeCommand(TerminalPaneId.CODEX, step.command)
                "gemini" -> executeCommand(TerminalPaneId.GEMINI, step.command)
                "amazonq" -> executeCommand(TerminalPaneId.AMAZONQ, step.command)
                "merkle" -> executeCommand(TerminalPaneId.MERKLE_T2, step.command)
                "drive" -> executeCommand(TerminalPaneId.DRIVE_T1, step.command)
                "operand" -> {
                    val eq = step.command.removePrefix("inverse").substringBefore("y=").trim().ifEmpty { "2x + 3" }
                    val yVal = step.command.substringAfter("y=", "9.0").trim().toDoubleOrNull() ?: 9.0
                    computeOperandInverse(eq, yVal)
                }
                "mesh" -> updateRotation(18f, 12f)
                "cryptic" -> probeCrypticUpstream()
                else -> executeCommand(TerminalPaneId.CODEX, step.command)
            }
            val ms = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            BusStepResult(step.index, step.target, step.command, true, "Dispatched to ${step.target}", ms)
        }
        _busTrace.value = results
        _busHistory.update { (listOf(rawPipeline) + it).take(12) }
        addAnnouncement(AnnouncementType.BUS, "Joiner Bus executed ${results.size} pipeline steps.")
    }

    fun computeOperandInverse(equation: String, evalY: Double) {
        _inverseResult.value = JoinerCommandBus.computeInverseWithHtmlEquivalent(equation, evalY)
    }

    // Arbitrage actions
    fun scanArbitrageSpreads() {
        val scanned = ArbitrageEngine.scanSpreads()
        _arbitrageOpps.value = scanned
        val currentId = _selectedArbPair.value?.pair
        _selectedArbPair.value = scanned.firstOrNull { it.pair == currentId } ?: scanned.firstOrNull()
    }

    fun selectArbitragePair(opp: ArbitrageOpportunity) {
        _selectedArbPair.value = opp
    }

    fun executePaperTrade(opp: ArbitrageOpportunity) {
        val trade = ArbitrageEngine.executePaperTrade(opp)
        _paperTrades.update { (listOf(trade) + it).take(15) }
    }

    // Mining actions
    fun selectMiningProfile(profileId: String) {
        _miningState.update { it.copy(activeProfileId = profileId) }
    }

    fun toggleMiningLoop() {
        if (_miningState.value.status == "MINING") {
            miningJob?.cancel()
            _miningState.update { it.copy(status = "PAUSED", hashrateMhs = 0.0, workerUtilizationPct = 0) }
        } else {
            _miningState.update { it.copy(status = "MINING") }
            miningJob?.cancel()
            miningJob = viewModelScope.launch {
                while (isActive) {
                    val profile = MiningOrchestrator.PROFILES.firstOrNull { it.id == _miningState.value.activeProfileId }
                        ?: MiningOrchestrator.PROFILES.first()
                    val jitter = Random.nextDouble(-12.0, 14.0)
                    _miningState.update {
                        it.copy(
                            hashrateMhs = ((profile.baseHashrateMhs + jitter) * 10.0).toInt() / 10.0,
                            workerUtilizationPct = Random.nextInt(78, 97)
                        )
                    }
                    delay(1400L)
                }
            }
        }
    }

    fun stopMining() {
        miningJob?.cancel()
        _miningState.update { it.copy(status = "IDLE", hashrateMhs = 0.0, workerUtilizationPct = 0) }
    }

    fun mineCandidateBlock() {
        val rcpt = MiningOrchestrator.mineCandidateBlock(_miningState.value.activeProfileId)
        _miningState.update { it.copy(blocksMined = it.blocksMined + 1, receipts = (listOf(rcpt) + it.receipts).take(20)) }
    }

    // Cryptic Federation actions
    fun probeCrypticUpstream() {
        _upstreamProbeResult.value = "Probing https://api.crypticnews.org/status ..."
        viewModelScope.launch {
            val (ok, msg) = CrypticFederationEngine.probeUpstreamStatus()
            _upstreamProbeResult.value = msg
            _auditEvents.update { (listOf(CrypticFederationEngine.auditEvent("upstream", msg, if (ok) "OK" else "DEGRADED")) + it).take(25) }
        }
    }

    fun issueBridgeChallenge() {
        val ch = CrypticFederationEngine.issueBridgeChallenge(_bridgeChallenge.value.deviceId)
        _bridgeChallenge.value = ch
        _auditEvents.update { (listOf(CrypticFederationEngine.auditEvent("bridge", "Issued challenge ${ch.challengeId}")) + it).take(25) }
    }

    fun verifyBridgeChallenge() {
        val res = CrypticFederationEngine.verifyBridgeChallenge(_bridgeChallenge.value)
        res.onSuccess { verified ->
            _bridgeChallenge.value = verified
            _auditEvents.update { (listOf(CrypticFederationEngine.auditEvent("bridge", "Verified HMAC receipt ${verified.receiptToken}")) + it).take(25) }
        }.onFailure { err ->
            _auditEvents.update { (listOf(CrypticFederationEngine.auditEvent("bridge", err.message ?: "Verify failed", "DENIED")) + it).take(25) }
        }
    }

    fun mintMcpSession() {
        val sess = CrypticFederationEngine.createOperatorMcpSession()
        _mcpSessions.update { (listOf(sess) + it).take(8) }
    }

    fun runMcpTool(toolName: String) {
        _mcpLastOutput.value = CrypticFederationEngine.executeMcpTool(toolName)
    }

    fun decideBrowserApproval(id: String, approve: Boolean) {
        _browserApprovals.update { list ->
            list.map { if (it.id == id) it.copy(status = if (approve) "APPROVED" else "REJECTED") else it }
        }
    }

    private fun appendLog(pane: TerminalPaneId, text: String, severity: LogSeverity, customId: String? = null) {
        val entry = TerminalLog(customId ?: "log_${System.nanoTime()}", nowTs(), pane, text, severity)
        _logs.update { cur ->
            val updated = (cur[pane].orEmpty() + entry).takeLast(60)
            cur + (pane to updated)
        }
    }

    private fun updateLogText(pane: TerminalPaneId, logId: String, text: String, severity: LogSeverity? = null) {
        _logs.update { cur ->
            val list = cur[pane].orEmpty().map {
                if (it.id == logId) it.copy(text = text, severity = severity ?: it.severity) else it
            }
            cur + (pane to list)
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
        voiceManager.stopListening()
        miningJob?.cancel()
    }

    private fun nowTs(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    companion object {
        private fun initialLogs(): Map<TerminalPaneId, List<TerminalLog>> = mapOf(
            TerminalPaneId.CODEX to listOf(
                TerminalLog("c1", "04:10:00", TerminalPaneId.CODEX, "Codex Instance bound on Port 8080. Type 'solve 0x742c', 'github owner/repo', or 'ls'.", LogSeverity.SYSTEM)
            ),
            TerminalPaneId.GEMINI to listOf(
                TerminalLog("g1", "04:10:01", TerminalPaneId.GEMINI, "Gemini w/ Jules (gemini-3.8-flash via Firebase AI Logic) active on Port 8081.", LogSeverity.AI)
            ),
            TerminalPaneId.AMAZONQ to listOf(
                TerminalLog("a1", "04:10:02", TerminalPaneId.AMAZONQ, "Amazon Q Microservice Dispatcher ready on Port 8082. Type 'status' or 'help'.", LogSeverity.SYSTEM)
            ),
            TerminalPaneId.DRIVE_T1 to listOf(
                TerminalLog("d1", "04:10:03", TerminalPaneId.DRIVE_T1, "Drive Solver [T1] mounted 6 datasets. Try 'query Mendoza' or 'link'.", LogSeverity.SYSTEM)
            ),
            TerminalPaneId.MERKLE_T2 to listOf(
                TerminalLog("m1", "04:10:04", TerminalPaneId.MERKLE_T2, "Merkle Mining [T2] ready. Try 'mine', 'split', or 'void'.", LogSeverity.SYSTEM)
            )
        )

        private fun initialDriveFiles() = listOf(
            DriveFile("df1", "yearbook_vector_index.bin", 8_388_608L, "04:08:10", "School Yearbooks"),
            DriveFile("df2", "health_taxonomy_graph.json", 2_450_120L, "04:08:42", "Health Records"),
            DriveFile("df3", "person_finder_merkle.db", 4_120_000L, "04:09:11", "Google Person Finder"),
            DriveFile("df4", "tax_501c3_registry.csv", 6_144_000L, "04:09:50", "501(c)(3) Orgs")
        )

        private fun initialBaseTrackers() = listOf(
            BaseValueRecord("bt1", "Alpha Stack", 1.000, 0.012, true),
            BaseValueRecord("bt2", "Beta Stack", 1.000, -0.008, true),
            BaseValueRecord("bt3", "Delta Stack", 1.000, 0.004, true)
        )

        private fun initialAnnouncements() = listOf(
            Announcement("ann1", "04:10:00", AnnouncementType.SPEECH, "MULTIPLEXED ACCESSIBILITY WORKSTATION ONLINE. WCAG AAA MATRIX ACTIVE."),
            Announcement("ann2", "04:10:02", AnnouncementType.RECOMMENDATION, "6-Pillar Global Ancestry & Facial Mocap Sign-Language Auto-Tracer active."),
            Announcement("ann3", "04:10:05", AnnouncementType.KERNEL, "AE.SL6.DUALTRACE.4P + Harlequines Inverse Koopman Estimator armed.")
        )
    }
}
