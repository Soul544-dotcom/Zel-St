package com.zelagentic.studio.data

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Result of fetching a single tool endpoint. */
private data class ToolOutcome(val data: String, val success: Boolean)

/** Result of a chat completion call. */
private data class AgentOutcome(val content: String, val success: Boolean)

/**
 * Runtime engine for the Zel graph.
 *
 * - [executePipeline] runs the normal flow: every tool wired into the senior
 *   agent is fetched first, the collected payload is injected into the agent
 *   prompt and the agent produces the final answer.
 * - [autoBuildGraph] is Architect Mode: the senior agent is asked to describe
 *   a brand new tool node (or to ask the user a question) as strict JSON.
 */
object GraphEngine {

    private val client = OkHttpClient()
    private val gson = Gson()

    // ---------------------------------------------------------------------
    // 1. Normal execution engine (runs the graph)
    // ---------------------------------------------------------------------
    suspend fun executePipeline(
        project: Project,
        userPrompt: String,
        onNodeUpdate: (String, String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        try {
            val seniorNode = project.nodes.find { it.isSenior }
            if (seniorNode == null) {
                ZelLogger.error(
                    "GraphEngine",
                    "pipeline",
                    "No Senior Agent found in project '${project.name}'"
                )
                "Error: No Senior Agent found."
            } else {
                val connectedToolIds = project.connections
                    .filter { it.toNodeId == seniorNode.id }
                    .map { it.fromNodeId }
                val tools = project.nodes.filter { it.id in connectedToolIds && it.nodeType == "TOOL" }
                ZelLogger.info(
                    "GraphEngine",
                    "pipeline",
                    "Executing '${project.name}' with ${tools.size} tool(s) linked to '${seniorNode.title}'"
                )

                val contextBuilder = StringBuilder()
                for (tool in tools) {
                    onNodeUpdate(tool.id, "FETCHING")
                    val outcome = fetchTool(tool)
                    if (outcome.success) {
                        contextBuilder.append("\n[Data from ${tool.title}]: ${outcome.data}")
                        onNodeUpdate(tool.id, "DONE")
                    } else {
                        contextBuilder.append("\n[Error from ${tool.title}]: ${outcome.data}")
                        onNodeUpdate(tool.id, "ERROR")
                    }
                }

                onNodeUpdate(seniorNode.id, "THINKING")
                val finalPrompt = if (contextBuilder.isNotEmpty()) {
                    "User Prompt: $userPrompt\n\nLive Tool Data:\n$contextBuilder"
                } else {
                    userPrompt
                }

                val outcome = requestCompletion(
                    seniorNode = seniorNode,
                    systemContent = seniorNode.systemPrompt,
                    userContent = finalPrompt,
                    jsonMode = false
                )
                if (outcome.success) {
                    onNodeUpdate(seniorNode.id, "DONE")
                    outcome.content
                } else {
                    onNodeUpdate(seniorNode.id, "ERROR")
                    outcome.content
                }
            }
        } catch (e: Exception) {
            ZelLogger.error("GraphEngine", "pipeline", e.message ?: "Unknown pipeline error", e)
            "Pipeline Error: ${e.message}"
        }
    }

    // ---------------------------------------------------------------------
    // 2. Architect Mode (auto-builds nodes based on the user prompt)
    // ---------------------------------------------------------------------
    suspend fun autoBuildGraph(seniorNode: AgentNode, setupPrompt: String): AutoBuildResponse? =
        withContext(Dispatchers.IO) {
            try {
                val architectPrompt = """
                    You are the Architect Agent of Zel Studio.
                    User Prompt: $setupPrompt

                    If you have enough info to create a Tool node, return ONLY this JSON:
                    {"action": "CREATE_TOOL", "title": "Node Name", "toolUrl": "Full URL with API key", "toolMethod": "GET", "toolHeaders": "{}"}

                    If you need more info (like a Base URL or missing key), return ONLY this JSON:
                    {"action": "ASK_USER", "question": "Your question here"}
                """.trimIndent()

                val outcome = requestCompletion(
                    seniorNode = seniorNode,
                    systemContent = architectPrompt,
                    userContent = setupPrompt,
                    jsonMode = true
                )

                if (!outcome.success) {
                    ZelLogger.error("GraphEngine", "autoBuild", "Architect call failed: ${outcome.content}")
                    null
                } else {
                    val cleanContent = outcome.content
                        .trim()
                        .removePrefix("```json")
                        .removeSuffix("```")
                        .trim()
                    try {
                        val parsed: AutoBuildResponse? =
                            gson.fromJson(cleanContent, AutoBuildResponse::class.java)
                        if (parsed == null) {
                            ZelLogger.error("GraphEngine", "autoBuild", "Architect returned an empty payload")
                        } else {
                            ZelLogger.info("GraphEngine", "autoBuild", "Architect action '${parsed.action}'")
                        }
                        parsed
                    } catch (e: Exception) {
                        ZelLogger.error(
                            "GraphEngine",
                            "autoBuild",
                            "Architect returned invalid JSON: ${e.message}",
                            e
                        )
                        null
                    }
                }
            } catch (e: Exception) {
                ZelLogger.error("GraphEngine", "autoBuild", e.message ?: "Unknown auto-build error", e)
                null
            }
        }

    // ---------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------
    private suspend fun fetchTool(tool: AgentNode): ToolOutcome = withContext(Dispatchers.IO) {
        try {
            val requestBuilder = Request.Builder().url(tool.toolUrl)
            if (tool.toolHeadersJson.isNotBlank()) {
                val headers = gson.fromJson(tool.toolHeadersJson, JsonObject::class.java)
                headers.entrySet().forEach { (key, value) ->
                    requestBuilder.addHeader(key, value.asString)
                }
            }
            if (tool.toolMethod.equals("POST", ignoreCase = true)) {
                requestBuilder.post("{}".toRequestBody("application/json".toMediaType()))
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    ZelLogger.error(
                        "GraphEngine",
                        "fetchTool",
                        "Tool '${tool.title}' returned HTTP ${response.code}"
                    )
                    ToolOutcome("HTTP ${response.code}: $body", false)
                } else {
                    ToolOutcome(body, true)
                }
            }
        } catch (e: Exception) {
            ZelLogger.error(
                "GraphEngine",
                "fetchTool",
                e.message ?: "Unknown error while fetching tool '${tool.title}'",
                e
            )
            ToolOutcome(e.message ?: "Unknown error", false)
        }
    }

    private suspend fun requestCompletion(
        seniorNode: AgentNode,
        systemContent: String,
        userContent: String,
        jsonMode: Boolean
    ): AgentOutcome = withContext(Dispatchers.IO) {
        try {
            val payload = JsonObject().apply {
                addProperty("model", seniorNode.model)
                if (jsonMode) {
                    add("response_format", JsonObject().apply { addProperty("type", "json_object") })
                }
                add("messages", JsonArray().apply {
                    add(
                        JsonObject().apply {
                            addProperty("role", "system")
                            addProperty("content", systemContent)
                        }
                    )
                    if (userContent.isNotBlank()) {
                        add(
                            JsonObject().apply {
                                addProperty("role", "user")
                                addProperty("content", userContent)
                            }
                        )
                    }
                })
            }

            val request = Request.Builder()
                .url("${seniorNode.baseUrl.trimEnd('/')}/chat/completions")
                .header("Authorization", "Bearer ${seniorNode.apiKey}")
                .header("Content-Type", "application/json")
                .post(gson.toJson(payload).toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    ZelLogger.error(
                        "GraphEngine",
                        "requestCompletion",
                        "Agent '${seniorNode.title}' returned HTTP ${response.code}"
                    )
                    AgentOutcome("Agent request failed (HTTP ${response.code}): $body", false)
                } else {
                    val content = try {
                        val json = gson.fromJson(body, JsonObject::class.java)
                        json.getAsJsonArray("choices")
                            ?.firstOrNull()
                            ?.asJsonObject
                            ?.getAsJsonObject("message")
                            ?.get("content")
                            ?.asString
                            ?: ""
                    } catch (e: Exception) {
                        ZelLogger.error(
                            "GraphEngine",
                            "requestCompletion",
                            "Could not parse agent response: ${e.message}",
                            e
                        )
                        ""
                    }
                    if (content.isBlank()) {
                        AgentOutcome("Error parsing AI response.", false)
                    } else {
                        AgentOutcome(content, true)
                    }
                }
            }
        } catch (e: Exception) {
            ZelLogger.error(
                "GraphEngine",
                "requestCompletion",
                e.message ?: "Unknown error while calling the agent",
                e
            )
            AgentOutcome("Agent request error: ${e.message}", false)
        }
    }
}
