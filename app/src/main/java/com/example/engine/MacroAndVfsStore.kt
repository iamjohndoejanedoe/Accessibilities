package com.example.engine

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.TerminalMacro
import com.example.model.TerminalPaneId
import com.example.model.VfsNavigationHistory
import com.example.model.VfsNode
import com.example.model.VfsNodeType
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.workstationDataStore: DataStore<Preferences> by preferencesDataStore(name = "terminal_mesh_store")

object MacroAndVfsStore {

    private val KEY_MACROS = stringPreferencesKey("macros_json")
    private val KEY_VFS = stringPreferencesKey("vfs_json")

    fun defaultMacros(): List<TerminalMacro> = listOf(
        TerminalMacro(
            id = "macro_syncsolve",
            name = "@syncsolve",
            command = "solve 0x388608",
            description = "Run 388,608B prime hash inversion across active band",
            targetPane = TerminalPaneId.CODEX,
            createdAt = "default"
        ),
        TerminalMacro(
            id = "macro_repoverify",
            name = "@repoverify",
            command = "github torvalds/linux",
            description = "Fetch live repository directory structure into 8MB band",
            targetPane = TerminalPaneId.CODEX,
            createdAt = "default"
        ),
        TerminalMacro(
            id = "macro_scanpath",
            name = "@scanpath",
            command = "ls /workspace/sparsebundle",
            description = "Enumerate Sparsebundle VFS path and trigger descriptors",
            targetPane = TerminalPaneId.CODEX,
            createdAt = "default"
        ),
        TerminalMacro(
            id = "macro_askjules",
            name = "@julesaudit",
            command = "ask Audit 6-axis sparsebundle parity & accessibility landmarks",
            description = "Run Gemini w/ Jules architectural inspection",
            targetPane = TerminalPaneId.GEMINI,
            createdAt = "default"
        )
    )

    fun defaultVfsNodes(): List<VfsNode> = listOf(
        VfsNode("dir_root", "/", "/", VfsNodeType.DIR),
        VfsNode("dir_ws", "workspace", "/workspace", VfsNodeType.DIR),
        VfsNode("dir_vault", "vault", "/workspace/vault", VfsNodeType.DIR),
        VfsNode("dir_sparse", "sparsebundle", "/workspace/sparsebundle", VfsNodeType.DIR),
        VfsNode("dir_repos", "repos", "/workspace/repos", VfsNodeType.DIR),
        VfsNode("dir_cache", "cache", "/workspace/cache", VfsNodeType.DIR),
        VfsNode("dir_macros", "macros", "/workspace/macros", VfsNodeType.DIR),
        VfsNode(
            "file_spec",
            "system_specification.md",
            "/workspace/vault/system_specification.md",
            VfsNodeType.FILE,
            content = "AE.SL6.DUALTRACE.4P | 6-Pillar Ancestry & 6-Axis Sierpinski Mesh Specification",
            linkedCommand = "status",
            sizeBytes = 4096L
        ),
        VfsNode(
            "file_band0",
            "band_10.sparse",
            "/workspace/sparsebundle/band_10.sparse",
            VfsNodeType.FILE,
            content = "8,388,608B = 388,608B trigger header + 8,000,000B payload",
            linkedCommand = "solve 0x388608",
            sizeBytes = 8_388_608L
        ),
        VfsNode(
            "file_lattice",
            "sephiroth_paths.json",
            "/workspace/vault/sephiroth_paths.json",
            VfsNodeType.FILE,
            content = "10 Canonical Sephirot + Da'at + 22 sacred channels",
            linkedCommand = "rubik",
            sizeBytes = 2048L
        ),
        VfsNode(
            "file_macro_cfg",
            "boot_sequence.rc",
            "/workspace/macros/boot_sequence.rc",
            VfsNodeType.FILE,
            content = "@syncsolve; @scanpath; status",
            linkedCommand = "@syncsolve",
            sizeBytes = 512L
        )
    )

    fun normalizePath(raw: String): String {
        val parts = raw.split('/').filter { it.isNotEmpty() && it != "." }
        val resolved = mutableListOf<String>()
        for (p in parts) {
            if (p == "..") {
                if (resolved.isNotEmpty()) resolved.removeAt(resolved.lastIndex)
            } else {
                resolved.add(p)
            }
        }
        return "/" + resolved.joinToString("/")
    }

    fun resolveVfsPath(cwd: String, input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed == "~") return "/workspace/vault"
        return if (trimmed.startsWith("/")) {
            normalizePath(trimmed)
        } else {
            normalizePath("$cwd/$trimmed")
        }
    }

    fun getParentPath(path: String): String {
        val norm = normalizePath(path)
        if (norm == "/") return "/"
        val idx = norm.lastIndexOf('/')
        return if (idx <= 0) "/" else norm.substring(0, idx)
    }

    fun getChildrenOfPath(nodes: List<VfsNode>, dirPath: String): List<VfsNode> {
        val normDir = normalizePath(dirPath)
        return nodes.filter { node ->
            val p = normalizePath(node.path)
            p != normDir && getParentPath(p) == normDir
        }.sortedWith(compareBy<VfsNode> { it.type != VfsNodeType.DIR }.thenBy { it.name })
    }

    fun buildBreadcrumbs(cwd: String): List<Pair<String, String>> {
        val norm = normalizePath(cwd)
        if (norm == "/") return listOf("root" to "/")
        val result = mutableListOf("root" to "/")
        var acc = ""
        norm.split('/').filter { it.isNotEmpty() }.forEach { seg ->
            acc += "/$seg"
            result.add(seg to acc)
        }
        return result
    }

    fun pushHistory(history: VfsNavigationHistory, newPath: String): VfsNavigationHistory {
        val norm = normalizePath(newPath)
        val current = history.stack.getOrNull(history.index)
        if (current == norm) return history
        val truncated = history.stack.take(history.index + 1) + norm
        return VfsNavigationHistory(stack = truncated, index = truncated.lastIndex)
    }

    fun stepBack(history: VfsNavigationHistory): VfsNavigationHistory {
        if (history.index <= 0) return history
        return history.copy(index = history.index - 1)
    }

    fun stepForward(history: VfsNavigationHistory): VfsNavigationHistory {
        if (history.index >= history.stack.lastIndex) return history
        return history.copy(index = history.index + 1)
    }

    suspend fun loadMacros(context: Context): List<TerminalMacro> {
        return runCatching {
            val prefs = context.workstationDataStore.data.first()
            val raw = prefs[KEY_MACROS] ?: return defaultMacros()
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                TerminalMacro(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    command = obj.getString("command"),
                    description = obj.optString("description", ""),
                    targetPane = runCatching { TerminalPaneId.valueOf(obj.optString("targetPane", "CODEX")) }
                        .getOrDefault(TerminalPaneId.CODEX),
                    createdAt = obj.optString("createdAt", "saved")
                )
            }.ifEmpty { defaultMacros() }
        }.getOrElse { defaultMacros() }
    }

    suspend fun saveMacros(context: Context, macros: List<TerminalMacro>) {
        val arr = JSONArray()
        macros.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("command", m.command)
                    put("description", m.description)
                    put("targetPane", m.targetPane.name)
                    put("createdAt", m.createdAt)
                }
            )
        }
        context.workstationDataStore.edit { it[KEY_MACROS] = arr.toString() }
    }

    suspend fun loadVfsNodes(context: Context): List<VfsNode> {
        return runCatching {
            val prefs = context.workstationDataStore.data.first()
            val raw = prefs[KEY_VFS] ?: return defaultVfsNodes()
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                VfsNode(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    path = obj.getString("path"),
                    type = VfsNodeType.valueOf(obj.getString("type")),
                    content = if (obj.isNull("content")) null else obj.optString("content"),
                    linkedCommand = if (obj.isNull("linkedCommand")) null else obj.optString("linkedCommand"),
                    sizeBytes = obj.optLong("sizeBytes", 0L)
                )
            }.ifEmpty { defaultVfsNodes() }
        }.getOrElse { defaultVfsNodes() }
    }

    suspend fun saveVfsNodes(context: Context, nodes: List<VfsNode>) {
        val arr = JSONArray()
        nodes.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("name", n.name)
                    put("path", n.path)
                    put("type", n.type.name)
                    put("content", n.content)
                    put("linkedCommand", n.linkedCommand)
                    put("sizeBytes", n.sizeBytes)
                }
            )
        }
        context.workstationDataStore.edit { it[KEY_VFS] = arr.toString() }
    }
}
