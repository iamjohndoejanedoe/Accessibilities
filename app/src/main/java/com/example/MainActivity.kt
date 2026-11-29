package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.WorkspaceView
import com.example.platform.configureAppCheck
import com.example.theme.TerminalColors
import com.example.theme.TerminalMeshTheme
import com.example.theme.TerminalVisualConfig
import com.example.ui.canvas.WebGLScreensaverOverlay
import com.example.ui.components.CoreNavigationFooter
import com.example.ui.components.CoreNavigationSidebar
import com.example.ui.components.MerkleHeaderNav
import com.example.ui.modals.*
import com.example.ui.screens.*
import com.example.viewmodel.WorkstationViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Firebase App Check wiring before Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(TerminalColors.ObsidianVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(TerminalColors.ObsidianVoid.toArgb())
        )

        setContent {
            val vm: WorkstationViewModel = viewModel()
            TerminalMeshApp(vm)
        }
    }
}

@Composable
private fun TerminalMeshApp(vm: WorkstationViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val state by vm.state.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val macros by vm.macros.collectAsStateWithLifecycle()
    val vfsNodes by vm.vfsNodes.collectAsStateWithLifecycle()
    val sparseNodes by vm.sparseNodes.collectAsStateWithLifecycle()
    val githubRepo by vm.githubRepo.collectAsStateWithLifecycle()
    val githubLoading by vm.githubLoading.collectAsStateWithLifecycle()
    val lastInversion by vm.lastInversion.collectAsStateWithLifecycle()
    val emDashChains by vm.emDashChains.collectAsStateWithLifecycle()
    val baseTrackers by vm.baseTrackers.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val arbOpps by vm.arbitrageOpps.collectAsStateWithLifecycle()
    val selectedArb by vm.selectedArbPair.collectAsStateWithLifecycle()
    val paperTrades by vm.paperTrades.collectAsStateWithLifecycle()
    val miningState by vm.miningState.collectAsStateWithLifecycle()
    val upstreamProbe by vm.upstreamProbeResult.collectAsStateWithLifecycle()
    val bridgeChallenge by vm.bridgeChallenge.collectAsStateWithLifecycle()
    val mcpSessions by vm.mcpSessions.collectAsStateWithLifecycle()
    val mcpLastOutput by vm.mcpLastOutput.collectAsStateWithLifecycle()
    val browserApprovals by vm.browserApprovals.collectAsStateWithLifecycle()
    val auditEvents by vm.auditEvents.collectAsStateWithLifecycle()
    val busTrace by vm.busTrace.collectAsStateWithLifecycle()
    val busHistory by vm.busHistory.collectAsStateWithLifecycle()
    val inverseResult by vm.inverseResult.collectAsStateWithLifecycle()
    val visionBitmap by vm.visionBitmap.collectAsStateWithLifecycle()
    val visionAnalysis by vm.visionAnalysis.collectAsStateWithLifecycle()
    val visionLoading by vm.visionLoading.collectAsStateWithLifecycle()

    val isListeningVoice by vm.voiceManager.isListening.collectAsStateWithLifecycle()
    val voiceTranscript by vm.voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val lastVoiceParsed by vm.lastVoiceParsed.collectAsStateWithLifecycle()
    val motionState by vm.motionController.state.collectAsStateWithLifecycle()

    val settingsOpen by vm.settingsOpen.collectAsStateWithLifecycle()
    val operandOpen by vm.operandOpen.collectAsStateWithLifecycle()
    val shortcutsOpen by vm.shortcutsOpen.collectAsStateWithLifecycle()
    val screenReaderOpen by vm.screenReaderOpen.collectAsStateWithLifecycle()
    val federationOpen by vm.federationOpen.collectAsStateWithLifecycle()
    val joinerBusOpen by vm.joinerBusOpen.collectAsStateWithLifecycle()
    val macroModalOpen by vm.macroModalOpen.collectAsStateWithLifecycle()
    val visionModalOpen by vm.visionModalOpen.collectAsStateWithLifecycle()
    val selectedSparseNode by vm.selectedSparseNode.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.voiceManager.startListening()
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (granted) vm.motionController.setCameraEnabled(true)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                vm.setVisionImage(bmp)
            }
        }
    }

    val fileMountLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var fileName = "mounted_file.dat"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) fileName = cursor.getString(idx)
            }
            val snippet = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()?.take(400) ?: "Binary mounted"
            }.getOrDefault("Mounted via Android SAF")
            vm.addVfsFile(fileName, snippet)
        }
    }

    val anyOverlayDisplayActive = screenReaderOpen || shortcutsOpen || motionState.isReferenceDisplayed

    BackHandler(enabled = state.screensaverActive || state.privacyShield || drawerState.isOpen || state.activeWorkspace != WorkspaceView.TRIPANE) {
        when {
            state.screensaverActive -> vm.toggleScreensaver()
            state.privacyShield -> vm.togglePrivacyShield()
            drawerState.isOpen -> scope.launch { drawerState.close() }
            state.activeWorkspace != WorkspaceView.TRIPANE -> vm.setWorkspace(WorkspaceView.TRIPANE)
        }
    }

    val visualConfig = TerminalVisualConfig(
        textBrightness = state.textBrightness,
        gradientTheme = state.gradientTheme,
        zeroMotion = state.zeroMotion,
        fontScale = state.fontScale,
        expandedSpacing = state.expandedSpacing
    )

    TerminalMeshTheme(visualConfig = visualConfig) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                CoreNavigationSidebar(
                    activeWorkspace = state.activeWorkspace,
                    cwd = vm.currentCwd(),
                    vfsNodes = vfsNodes,
                    canBack = vm.canVfsBack(),
                    canForward = vm.canVfsForward(),
                    onSelectWorkspace = vm::setWorkspace,
                    onOpenBus = { vm.setJoinerBusOpen(true) },
                    onOpenInverse = { vm.setOperandOpen(true) },
                    onOpenFederation = { vm.setFederationOpen(true) },
                    onOpenScreenReader = { vm.setScreenReaderOpen(true) },
                    onOpenMacroVfs = { vm.setMacroModalOpen(true) },
                    onOpenVision = { vm.setVisionModalOpen(true) },
                    onNavigateVfs = vm::navigateVfs,
                    onGoBack = vm::goVfsBack,
                    onGoForward = vm::goVfsForward,
                    onSelectVfsFile = { node ->
                        node.linkedCommand?.let { vm.executeCommand(com.example.model.TerminalPaneId.CODEX, it) }
                        scope.launch { drawerState.close() }
                    },
                    onCloseDrawer = { scope.launch { drawerState.close() } }
                )
            }
        ) {
            val bgModifier = if (state.gradientTheme) {
                Modifier.background(
                    Brush.verticalGradient(listOf(TerminalColors.ObsidianVoid, TerminalColors.IndigoDeep, TerminalColors.ObsidianVoid))
                )
            } else {
                Modifier.background(TerminalColors.ObsidianVoid)
            }

            Box(modifier = Modifier.fillMaxSize().then(bgModifier)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    MerkleHeaderNav(
                        state = state,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onSelectWorkspace = vm::setWorkspace,
                        onToggleTts = vm::toggleSpeechSynthesis,
                        onTogglePrivacy = vm::togglePrivacyShield,
                        onOpenBus = { vm.setJoinerBusOpen(true) },
                        onOpenInverse = { vm.setOperandOpen(true) },
                        onOpenFederation = { vm.setFederationOpen(true) },
                        onOpenScreenReader = { vm.setScreenReaderOpen(true) },
                        onOpenSettings = { vm.setSettingsOpen(true) }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (state.marginDocked) 20.dp else 10.dp, vertical = 10.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (state.activeWorkspace) {
                            WorkspaceView.TRIPANE -> TripaneScreen(
                                state = state,
                                logs = logs,
                                sparseNodes = sparseNodes,
                                isListeningVoice = isListeningVoice,
                                voiceTranscript = voiceTranscript,
                                lastVoiceParsed = lastVoiceParsed,
                                onSelectLayout = vm::setTripaneLayout,
                                onSelectCompactPane = vm::setCompactPane,
                                onExecuteCommand = vm::executeCommand,
                                onToggleVoiceMic = {
                                    if (isListeningVoice) vm.voiceManager.stopListening()
                                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        vm.voiceManager.startListening()
                                    } else {
                                        audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                onToggleVoiceAutoRun = vm::toggleVoiceAutoRun,
                                onOpenMacroVfs = { vm.setMacroModalOpen(true) },
                                onOpenVision = { vm.setVisionModalOpen(true) },
                                onToggleDwellVisible = vm::toggleDwellVisible,
                                onToggleDwellLocked = vm::toggleDwellLocked,
                                onDragRotateRubik = vm::updateRotation,
                                onRubikScaleChange = vm::setRubikScaleCoeff,
                                onToggleRubikPlay = vm::toggleRubikPlaying,
                                onRunInversePrime = { vm.executeCommand(com.example.model.TerminalPaneId.CODEX, "solve 0x388608") },
                                onSelectSparseNode = vm::selectSparseNode
                            )

                            WorkspaceView.MOTION_TRACE -> MotionTraceScreen(
                                uiState = motionState,
                                hasCameraPermission = hasCameraPermission,
                                externalDisplayActive = screenReaderOpen || shortcutsOpen,
                                onRequestCameraPermission = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                                onToggleCamera = { vm.motionController.setCameraEnabled(!motionState.cameraEnabled) },
                                onFlipCamera = vm.motionController::flipCameraLens,
                                onSelectFacialMode = vm.motionController::setFacialConfigMode,
                                onToggleFaceCursorLink = vm.motionController::toggleLinkFaceCursorToTrace,
                                onFacialFrame = { frame -> vm.motionController.onFacialFrame(frame, anyOverlayDisplayActive) },
                                onStartStroke = vm.motionController::startStroke,
                                onAppendStroke = vm.motionController::appendStrokePoint,
                                onEndStroke = { vm.motionController.endStroke(anyOverlayDisplayActive) },
                                onClearTrace = vm.motionController::clearTrace,
                                onToggleAutoTrace = vm.motionController::toggleAutoTrace,
                                onToggleReferenceDisplayed = vm.motionController::toggleReferenceDisplayed,
                                onTeachPattern = vm.motionController::teachLastStroke,
                                onSelectTopology = vm.motionController::setManifoldTopology,
                                onUpdateInverseParams = vm.motionController::updateInverseParams,
                                onRunInversePipeline = vm.motionController::runManualInverseDeconstruction
                            )

                            WorkspaceView.MERKLE -> MerkleLinkerScreen(
                                state = state,
                                logs = logs,
                                emDashChains = emDashChains,
                                baseTrackers = baseTrackers,
                                onSelectForestMode = vm::setForestMode,
                                onSelectAspect = vm::setForestAspect,
                                onToggleReticle = vm::toggleForestReticle,
                                onToggleZeroMotion = vm::toggleZeroMotion,
                                onToggleVoid = { vm.executeCommand(com.example.model.TerminalPaneId.MERKLE_T2, "void") },
                                onDragRotate = vm::updateRotation,
                                onMaximizeLinkability = vm::maximizeLinkability,
                                onForceInverseSplit = vm::forceInverseSplit,
                                onExecuteCommand = vm::executeCommand
                            )

                            WorkspaceView.ARBITRAGE -> ArbitrageScreen(
                                opportunities = arbOpps,
                                selectedPair = selectedArb,
                                paperTrades = paperTrades,
                                onScanSpreads = vm::scanArbitrageSpreads,
                                onSelectPair = vm::selectArbitragePair,
                                onExecutePaperTrade = vm::executePaperTrade
                            )

                            WorkspaceView.MINING -> MiningScreen(
                                miningState = miningState,
                                onSelectProfile = vm::selectMiningProfile,
                                onToggleLoop = vm::toggleMiningLoop,
                                onStopLoop = vm::stopMining,
                                onMineCandidateBlock = vm::mineCandidateBlock
                            )

                            WorkspaceView.MODULES -> ModulesScreen()
                        }

                        CoreNavigationFooter(
                            activeWorkspaceLabel = state.activeWorkspace.label,
                            onOpenBus = { vm.setJoinerBusOpen(true) },
                            onOpenInverse = { vm.setOperandOpen(true) },
                            onOpenScreenReader = { vm.setScreenReaderOpen(true) },
                            onOpenShortcuts = { vm.setShortcutsOpen(true) },
                            onOpenSettings = { vm.setSettingsOpen(true) }
                        )
                    }
                }

                // Privacy Shield Mask Overlay
                if (state.privacyShield) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(TerminalColors.ObsidianVoid.copy(alpha = 0.96f))
                            .systemBarsPadding(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("PRIVACY SHIELD ENGAGED", style = MaterialTheme.typography.titleMedium, color = TerminalColors.RoseNeon)
                            Text("Sensitive terminal telemetry masked", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
                            Button(onClick = vm::togglePrivacyShield, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Unlock Workstation")
                            }
                        }
                    }
                }

                // 6-Axis Sierpinski Fractal Screensaver Overlay
                if (state.screensaverActive) {
                    WebGLScreensaverOverlay(
                        zeroMotion = state.zeroMotion,
                        telemetryHue = state.telemetryHue,
                        rotationX = state.rotationX,
                        rotationY = state.rotationY,
                        onDragRotate = vm::updateRotation,
                        onDismiss = vm::toggleScreensaver
                    )
                }
            }
        }

        // Modals
        if (settingsOpen) {
            SettingsModal(
                state = state,
                onAutoOptimize = vm::autoOptimizeAccessibility,
                onToggleZeroMotion = vm::toggleZeroMotion,
                onToggleSpeech = vm::toggleSpeechSynthesis,
                onSpeechRateChange = vm::setSpeechRate,
                onBrightnessChange = vm::setTextBrightness,
                onToggleGradient = vm::toggleGradientTheme,
                onToggleMarginDocked = vm::toggleMarginDocked,
                onTogglePrivacy = vm::togglePrivacyShield,
                onLaunchScreensaver = vm::toggleScreensaver,
                onReset4DCamera = vm::reset4DCamera,
                onOpenShortcuts = { vm.setShortcutsOpen(true) },
                onDismiss = { vm.setSettingsOpen(false) }
            )
        }
        if (operandOpen) {
            OperandInverseModal(
                result = inverseResult,
                onCompute = vm::computeOperandInverse,
                onSpeakSummary = vm::speakText,
                onDismiss = { vm.setOperandOpen(false) }
            )
        }
        if (joinerBusOpen) {
            JoinerCommandBusModal(
                trace = busTrace,
                history = busHistory,
                onExecutePipeline = vm::executeJoinerPipeline,
                onDismiss = { vm.setJoinerBusOpen(false) }
            )
        }
        if (federationOpen) {
            FederationDrawerModal(
                upstreamProbeResult = upstreamProbe,
                bridgeChallenge = bridgeChallenge,
                mcpSessions = mcpSessions,
                mcpLastOutput = mcpLastOutput,
                browserApprovals = browserApprovals,
                auditEvents = auditEvents,
                onProbeUpstream = vm::probeCrypticUpstream,
                onIssueChallenge = vm::issueBridgeChallenge,
                onVerifyChallenge = vm::verifyBridgeChallenge,
                onMintMcpSession = vm::mintMcpSession,
                onRunMcpTool = vm::runMcpTool,
                onDecideApproval = vm::decideBrowserApproval,
                onDismiss = { vm.setFederationOpen(false) }
            )
        }
        if (screenReaderOpen) {
            ScreenReaderOverlayPanel(
                state = state,
                announcements = announcements,
                onSpeakText = vm::speakText,
                onFontScaleChange = vm::setFontScale,
                onToggleExpandedSpacing = vm::toggleExpandedSpacing,
                onDismiss = { vm.setScreenReaderOpen(false) }
            )
        }
        if (shortcutsOpen) {
            ShortcutsModal(onDismiss = { vm.setShortcutsOpen(false) })
        }
        selectedSparseNode?.let { node ->
            SparsebundleModal(
                node = node,
                githubRepo = githubRepo,
                githubLoading = githubLoading,
                lastInversion = lastInversion,
                onFetchGitHub = { vm.fetchGitHubRepo(it) },
                onRunSolve = { hex, _ -> vm.executeCommand(com.example.model.TerminalPaneId.CODEX, "solve $hex") },
                onDismiss = { vm.selectSparseNode(null) }
            )
        }
        if (macroModalOpen) {
            MacroAndPathModal(
                macros = macros,
                cwd = vm.currentCwd(),
                vfsNodes = vfsNodes,
                onRunMacro = { m -> vm.executeCommand(m.targetPane, m.name) },
                onSaveMacro = vm::saveMacro,
                onDeleteMacro = vm::deleteMacro,
                onNavigateVfs = vm::navigateVfs,
                onMountDeviceFile = { fileMountLauncher.launch(arrayOf("*/*")) },
                onDismiss = { vm.setMacroModalOpen(false) }
            )
        }
        if (visionModalOpen) {
            VisionCaptureModal(
                bitmap = visionBitmap,
                analysisText = visionAnalysis,
                isLoading = visionLoading,
                onPickPhoto = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onAnalyze = vm::analyzeVisionImage,
                onDismiss = { vm.setVisionModalOpen(false) }
            )
        }
    }
}
