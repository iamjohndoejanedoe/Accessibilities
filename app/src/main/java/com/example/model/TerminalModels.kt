package com.example.model

enum class WorkspaceView(val route: String, val label: String, val shortLabel: String) {
    TRIPANE("tripane", "Tripane Matrix", "Tripane"),
    MOTION_TRACE("motion_trace", "Motion & Sign Trace", "Motion"),
    MERKLE("merkle", "Merkle Linker", "Merkle"),
    ARBITRAGE("arbitrage", "Arbitrage Core", "Arbitrage"),
    MINING("mining", "Cryptic Mining", "Mining"),
    MODULES("modules", "Module Registry", "Modules")
}

enum class TripaneLayoutMode(val label: String) {
    SPLIT("Tripane + DB"),
    CENTER_FOCUS("Center DB"),
    DUAL_TERMINALS("Dual CLI")
}

enum class ForestMode(val label: String) {
    ROLLING("Rolling Forest"),
    GEODESIC("4D Geodesic"),
    SIERPINSKI("6-Axis Mesh"),
    SEPHIROTH("Sephiroth")
}

enum class CanvasAspectRatio(val label: String, val ratio: Float?) {
    FIT("FIT", null),
    WIDESCREEN("16:9", 16f / 9f),
    SQUARE("1:1", 1f),
    CLASSIC("4:3", 4f / 3f)
}

enum class TerminalPaneId(val label: String, val port: Int, val promptPrefix: String) {
    CODEX("Codex Instance", 8080, "codex:$"),
    GEMINI("Gemini w/ Jules", 8081, "gemini:#"),
    AMAZONQ("Amazon Q", 8082, "amazonq:>"),
    DRIVE_T1("Drive Solver [T1]", 3000, "t1:drv>"),
    MERKLE_T2("Merkle Mining [T2]", 3000, "t2:mrk#")
}

enum class LogSeverity { INFO, SUCCESS, WARN, ERROR, SYSTEM, AI }

data class TerminalLog(
    val id: String,
    val timestamp: String,
    val pane: TerminalPaneId,
    val text: String,
    val severity: LogSeverity = LogSeverity.INFO
)

data class DriveFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val updatedAt: String,
    val datasetTag: String
)

data class EmDashChain(
    val id: String,
    val timestamp: String,
    val sourceLabel: String,
    val targetLabel: String,
    val surname: String,
    val correlationScore: Double,
    val lane: Int
)

data class BaseValueRecord(
    val id: String,
    val stackName: String,
    val baseValue: Double,
    val deviation: Double,
    val active: Boolean
)

enum class AnnouncementType { SPEECH, RECOMMENDATION, KERNEL, BUS }

data class Announcement(
    val id: String,
    val timestamp: String,
    val type: AnnouncementType,
    val text: String
)

data class Camera4D(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val w: Float = 1f
)

data class WorkstationState(
    val activeWorkspace: WorkspaceView = WorkspaceView.TRIPANE,
    val tripaneLayout: TripaneLayoutMode = TripaneLayoutMode.SPLIT,
    val selectedCompactPane: TerminalPaneId = TerminalPaneId.CODEX,
    val privacyShield: Boolean = false,
    val marginDocked: Boolean = false,
    val gradientTheme: Boolean = false,
    val textBrightness: Float = 1.0f,
    val speechSynthesisEnabled: Boolean = true,
    val speechRate: Float = 1.2f,
    val fontScale: Float = 1.0f,
    val expandedSpacing: Boolean = false,
    val screensaverActive: Boolean = false,
    val rotationX: Float = 0.42f,
    val rotationY: Float = 0.55f,
    val runtimeToken: String = "mesh_tok_univ_9f4c2a",
    val sessionId: String = "sess_android_01",
    val zeroMotion: Boolean = false,
    val telemetryHue: Float = 345f,
    val computationRate: Int = 14,
    val voidActive: Boolean = false,
    val isHalvedSplitState: Boolean = false,
    val activeNodesInLane: Int = 14,
    val overlapRate: Double = 98.12,
    val camera4D: Camera4D = Camera4D(),
    val forestMode: ForestMode = ForestMode.ROLLING,
    val forestAspectRatio: CanvasAspectRatio = CanvasAspectRatio.FIT,
    val forestScale: Float = 1.0f,
    val showReticle: Boolean = true,
    val forestHideUi: Boolean = false,
    val rubikPlaying: Boolean = true,
    val rubikScaleCoeff: Float = 1.0f,
    val voiceAutoRun: Boolean = true,
    val dwellVisible: Boolean = false,
    val dwellLocked: Boolean = false
)
