package com.zelagentic.studio.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.data.Connection
import com.zelagentic.studio.data.GraphEngine
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ProjectStore
import com.zelagentic.studio.data.ZelLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Single source of truth for the Zel canvas.
 *
 * Only the state containers listed in the contract are exposed; every
 * mutation is persisted through [ProjectStore] so graphs survive restarts.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val store = ProjectStore(app)

    val projects = MutableStateFlow<List<Project>>(emptyList())
    val activeProject = MutableStateFlow<Project?>(null)
    val selectedNode = MutableStateFlow<AgentNode?>(null)

    val isExecuting = MutableStateFlow(false)
    val executionResult = MutableStateFlow<String?>(null)
    val nodeStatuses = MutableStateFlow<Map<String, String>>(emptyMap())

    // Auto-Build state
    val setupPrompt = MutableStateFlow("")
    val setupResultMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            loadProjects()
        }
    }

    fun loadProjects() {
        val loaded = store.loadProjects()
        projects.value = loaded
    }

    fun createProject(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            ZelLogger.warn("MainViewModel", "createProject", "Rejected an empty project name")
            return
        }
        val newProj = Project(UUID.randomUUID().toString(), trimmed, emptyList(), emptyList())
        store.saveProject(newProj)
        loadProjects()
        activeProject.value = newProj
        ZelLogger.info("MainViewModel", "createProject", "Created project '$trimmed'")
    }

    fun openProject(project: Project) {
        activeProject.value = project
        selectedNode.value = null
        ZelLogger.info("MainViewModel", "openProject", "Opened project '${project.name}'")
    }

    fun deleteProject(id: String) {
        store.deleteProject(id)
        if (activeProject.value?.id == id) {
            activeProject.value = null
            selectedNode.value = null
        }
        loadProjects()
    }

    fun addNode(node: AgentNode) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(nodes = proj.nodes + node)
        store.saveProject(updated)
        activeProject.value = updated
        ZelLogger.info("MainViewModel", "addNode", "Added ${node.nodeType} '${node.title}'")
    }

    fun updateNodePosition(nodeId: String, dx: Float, dy: Float) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.map {
            if (it.id == nodeId) it.copy(x = it.x + dx, y = it.y + dy) else it
        }
        activeProject.value = proj.copy(nodes = updatedNodes)
    }

    fun saveNodeConfig(node: AgentNode) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.map { if (it.id == node.id) node else it }
        val updated = proj.copy(nodes = updatedNodes)
        store.saveProject(updated)
        activeProject.value = updated
        selectedNode.value = null
        ZelLogger.info("MainViewModel", "saveNodeConfig", "Saved configuration for '${node.title}'")
    }

    fun deleteNode(nodeId: String) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.filter { it.id != nodeId }
        val updatedConnections = proj.connections.filter {
            it.fromNodeId != nodeId && it.toNodeId != nodeId
        }
        val updated = proj.copy(nodes = updatedNodes, connections = updatedConnections)
        store.saveProject(updated)
        activeProject.value = updated
        if (selectedNode.value?.id == nodeId) {
            selectedNode.value = null
        }
        ZelLogger.info("MainViewModel", "deleteNode", "Removed node $nodeId")
    }

    fun connectNodes(fromNodeId: String, toNodeId: String) {
        val proj = activeProject.value ?: return
        if (fromNodeId == toNodeId) {
            ZelLogger.warn("MainViewModel", "connectNodes", "A node cannot feed itself")
            return
        }
        if (proj.connections.any { it.fromNodeId == fromNodeId && it.toNodeId == toNodeId }) {
            ZelLogger.warn("MainViewModel", "connectNodes", "The connection already exists")
            return
        }
        val updated = proj.copy(connections = proj.connections + Connection(fromNodeId, toNodeId))
        store.saveProject(updated)
        activeProject.value = updated
        ZelLogger.info("MainViewModel", "connectNodes", "Linked $fromNodeId -> $toNodeId")
    }

    fun disconnectNodes(fromNodeId: String, toNodeId: String) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(
            connections = proj.connections.filter {
                !(it.fromNodeId == fromNodeId && it.toNodeId == toNodeId)
            }
        )
        store.saveProject(updated)
        activeProject.value = updated
        ZelLogger.info("MainViewModel", "disconnectNodes", "Unlinked $fromNodeId -> $toNodeId")
    }

    /** Flushes the in-memory graph (node positions included) to disk. */
    fun persistActiveProject() {
        val proj = activeProject.value ?: return
        store.saveProject(proj)
    }

    /** Renders the current graph into a standalone HTML page and stores it. */
    fun publishProject(): String {
        val proj = activeProject.value ?: return ""
        val html = buildProjectHtml(proj)
        val updated = proj.copy(indexHtml = html)
        store.saveProject(updated)
        activeProject.value = updated
        ZelLogger.info("MainViewModel", "publishProject", "Generated preview for '${proj.name}'")
        return html
    }

    fun executeGraph(prompt: String) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            isExecuting.value = true
            executionResult.value = null
            try {
                val result = GraphEngine.executePipeline(proj, prompt) { nodeId, status ->
                    nodeStatuses.value = nodeStatuses.value + (nodeId to status)
                }
                executionResult.value = result
            } catch (e: Exception) {
                ZelLogger.error("MainViewModel", "executeGraph", e.message ?: "Unknown error", e)
                executionResult.value = "Error: ${e.message}"
            } finally {
                isExecuting.value = false
                nodeStatuses.value = emptyMap()
            }
        }
    }

    fun autoBuildWithAI() {
        val proj = activeProject.value ?: return
        val senior = proj.nodes.find { it.isSenior }
        if (senior == null) {
            setupResultMessage.value = "❌ Add a Senior Agent before using Auto-Build."
            ZelLogger.warn("MainViewModel", "autoBuildWithAI", "No Senior Agent in the current project")
            return
        }
        val prompt = setupPrompt.value
        if (prompt.isBlank()) {
            setupResultMessage.value = "❌ Describe what the Senior Agent should build."
            return
        }

        viewModelScope.launch {
            isExecuting.value = true
            setupResultMessage.value = "AI is thinking..."

            try {
                val response = GraphEngine.autoBuildGraph(senior, prompt)

                if (response != null) {
                    if (response.action == "CREATE_TOOL" && response.toolUrl != null) {
                        val newNode = AgentNode(
                            id = UUID.randomUUID().toString(),
                            title = response.title ?: "AI Tool",
                            nodeType = "TOOL",
                            x = senior.x + 250f,
                            y = senior.y + 50f,
                            toolUrl = response.toolUrl,
                            toolMethod = response.toolMethod ?: "GET",
                            toolHeadersJson = response.toolHeaders ?: "{}"
                        )
                        val updatedNodes = proj.nodes + newNode
                        val newConnection = Connection(newNode.id, senior.id)
                        val updatedProj = proj.copy(
                            nodes = updatedNodes,
                            connections = proj.connections + newConnection
                        )

                        store.saveProject(updatedProj)
                        activeProject.value = updatedProj
                        setupResultMessage.value = "✅ Node '${newNode.title}' created and connected!"
                        setupPrompt.value = ""
                    } else if (response.action == "ASK_USER") {
                        setupResultMessage.value = "🤖 AI asks: ${response.question}"
                    } else {
                        setupResultMessage.value = "❌ The Architect returned an unknown action."
                    }
                } else {
                    setupResultMessage.value = "❌ Error communicating with AI."
                }
            } catch (e: Exception) {
                ZelLogger.error("MainViewModel", "autoBuildWithAI", e.message ?: "Unknown error", e)
                setupResultMessage.value = "❌ Error communicating with AI."
            } finally {
                isExecuting.value = false
            }
        }
    }

    fun clearExecutionResult() {
        executionResult.value = null
    }

    fun clearSetupMessage() {
        setupResultMessage.value = null
    }
}

/**
 * Builds a standalone, dependency free HTML preview of a project. The page is
 * uploaded to GitHub by [com.zelagentic.studio.data.GitHubExporter] and can be
 * rendered inside the in-app preview screen.
 */
private fun buildProjectHtml(project: Project): String {
    val builder = StringBuilder()
    builder.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">")
    builder.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    builder.append("<title>").append(escapeHtml(project.name)).append(" &middot; Zel Agentic Studio</title>")
    builder.append("<style>")
    builder.append("body{margin:0;background:#0A0E1A;color:#F2F5FF;font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;}")
    builder.append("header{padding:28px 32px;border-bottom:1px solid #1B2436;}")
    builder.append("h1{margin:0;font-size:26px;letter-spacing:.4px;}")
    builder.append("p.sub{margin:6px 0 0;color:#8A94AD;font-size:13px;}")
    builder.append("main{padding:24px 32px;display:grid;gap:24px;grid-template-columns:minmax(0,2fr) minmax(0,1fr);}")
    builder.append("section{background:#121826;border:1px solid #1B2436;border-radius:16px;padding:18px;}")
    builder.append("h2{margin:0 0 12px;font-size:12px;letter-spacing:1.4px;color:#8A94AD;text-transform:uppercase;}")
    builder.append("table{width:100%;border-collapse:collapse;font-size:13px;}")
    builder.append("th,td{text-align:left;padding:8px 6px;border-bottom:1px solid #1B2436;}")
    builder.append("th{color:#8A94AD;font-weight:600;font-size:11px;text-transform:uppercase;}")
    builder.append("span.tag{font-size:11px;font-weight:700;}")
    builder.append("footer{padding:18px 32px;color:#8A94AD;font-size:12px;}")
    builder.append("</style></head><body>")
    builder.append("<header><h1>").append(escapeHtml(project.name)).append("</h1>")
    builder.append("<p class=\"sub\">Published from Zel Agentic Studio &middot; ")
    builder.append(project.nodes.size).append(" nodes &middot; ")
    builder.append(project.connections.size).append(" connections</p></header>")

    builder.append("<main><section><h2>Graph</h2><svg viewBox=\"0 0 1200 700\" width=\"100%\" xmlns=\"http://www.w3.org/2000/svg\">")
    project.connections.forEach { connection ->
        val from = project.nodes.find { it.id == connection.fromNodeId } ?: return@forEach
        val to = project.nodes.find { it.id == connection.toNodeId } ?: return@forEach
        val x1 = from.x + 140f
        val y1 = from.y + 40f
        val x2 = to.x
        val y2 = to.y + 40f
        val control = (x1 - x2) / 2f
        builder.append("<path d=\"M").append(x1).append(",").append(y1)
        builder.append(" C").append(x1 - control).append(",").append(y1)
        builder.append(" ").append(x2 + control).append(",").append(y2)
        builder.append(" ").append(x2).append(",").append(y2)
        builder.append("\" fill=\"none\" stroke=\"#00E5A0\" stroke-width=\"3\"/>")
    }
    project.nodes.forEach { node ->
        val color = when {
            node.isSenior -> "#FFD700"
            node.nodeType == "TOOL" -> "#7C4DFF"
            node.nodeType == "MCP" -> "#00BFFF"
            else -> "#00E5A0"
        }
        builder.append("<g><rect x=\"").append(node.x).append("\" y=\"").append(node.y)
        builder.append("\" width=\"140\" height=\"80\" rx=\"12\" fill=\"#121826\" stroke=\"")
        builder.append(color).append("\" stroke-width=\"2\"/>")
        builder.append("<text x=\"").append(node.x + 12f).append("\" y=\"").append(node.y + 30f)
        builder.append("\" fill=\"#FFFFFF\" font-size=\"14\" font-family=\"sans-serif\">")
        builder.append(escapeHtml(node.title.take(18))).append("</text>")
        builder.append("<text x=\"").append(node.x + 12f).append("\" y=\"").append(node.y + 52f)
        builder.append("\" fill=\"").append(color).append("\" font-size=\"11\" font-family=\"sans-serif\">")
        builder.append(escapeHtml(node.nodeType)).append("</text></g>")
    }
    builder.append("</svg></section>")

    builder.append("<section><h2>Nodes</h2><table><tr><th>Title</th><th>Type</th><th>Model</th></tr>")
    project.nodes.forEach { node ->
        builder.append("<tr><td>").append(escapeHtml(node.title)).append("</td>")
        builder.append("<td><span class=\"tag\">").append(escapeHtml(node.nodeType)).append("</span></td>")
        builder.append("<td>").append(escapeHtml(node.model)).append("</td></tr>")
    }
    builder.append("</table><h2 style=\"margin-top:22px\">Connections</h2><table><tr><th>From</th><th>To</th></tr>")
    project.connections.forEach { connection ->
        val from = project.nodes.find { it.id == connection.fromNodeId }
        val to = project.nodes.find { it.id == connection.toNodeId }
        builder.append("<tr><td>").append(escapeHtml(from?.title ?: "?")).append("</td>")
        builder.append("<td>").append(escapeHtml(to?.title ?: "?")).append("</td></tr>")
    }
    builder.append("</table></section></main>")
    builder.append("<footer>Zel Agentic Studio &middot; 3D visual node-based AI agent builder</footer>")
    builder.append("</body></html>")
    return builder.toString()
}

private fun escapeHtml(value: String): String =
    value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
