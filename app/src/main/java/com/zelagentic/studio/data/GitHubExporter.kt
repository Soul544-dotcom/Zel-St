package com.zelagentic.studio.data

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Publishes a [Project] to a private GitHub repository.
 *
 * The exporter creates the repository (when it does not exist yet) and pushes
 * the graph as JSON plus a static HTML preview that can be served with
 * GitHub Pages.
 */
object GitHubExporter {

    private val client = OkHttpClient()
    private val gson = Gson()

    private const val API_ROOT = "https://api.github.com"

    suspend fun exportProject(pat: String, repoName: String, project: Project): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (pat.isBlank() || repoName.isBlank()) {
                    ZelLogger.error(
                        "GitHubExporter",
                        "exportProject",
                        "A personal access token and a repository name are required"
                    )
                    false
                } else {
                    val owner = resolveOwner(pat)
                    if (owner == null) {
                        ZelLogger.error("GitHubExporter", "exportProject", "Could not resolve the GitHub account")
                        false
                    } else {
                        if (!createRepository(pat, repoName)) {
                            ZelLogger.error(
                                "GitHubExporter",
                                "exportProject",
                                "Could not create repository '$repoName'"
                            )
                        } else {
                            val branch = resolveDefaultBranch(pat, owner, repoName) ?: "main"
                            val files = buildFileMap(project)
                            var success = true
                            files.forEach { (path, content) ->
                                if (!uploadFile(pat, owner, repoName, branch, path, content)) {
                                    success = false
                                    ZelLogger.error(
                                        "GitHubExporter",
                                        "exportProject",
                                        "Failed to upload '$path' to '$repoName'"
                                    )
                                }
                            }
                            if (success) {
                                ZelLogger.info(
                                    "GitHubExporter",
                                    "exportProject",
                                    "Exported '${project.name}' to $owner/$repoName"
                                )
                            }
                            success
                        }
                    }
                }
            } catch (e: Exception) {
                ZelLogger.error(
                    "GitHubExporter",
                    "exportProject",
                    e.message ?: "Unknown export error",
                    e
                )
                false
            }
        }

    private fun resolveOwner(pat: String): String? {
        return try {
            val request = Request.Builder()
                .url("$API_ROOT/user")
                .header("Authorization", "Bearer $pat")
                .header("Accept", "application/vnd.github+json")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    gson.fromJson(body, JsonObject::class.java)?.get("login")?.asString
                } else {
                    ZelLogger.error(
                        "GitHubExporter",
                        "resolveOwner",
                        "GitHub responded with HTTP ${response.code}"
                    )
                    null
                }
            }
        } catch (e: Exception) {
            ZelLogger.error("GitHubExporter", "resolveOwner", e.message ?: "Unknown error", e)
            null
        }
    }

    private fun createRepository(pat: String, repoName: String): Boolean {
        return try {
            val payload = JsonObject().apply {
                addProperty("name", repoName)
                addProperty("private", true)
                addProperty("auto_init", true)
                addProperty("description", "Zel Agentic Studio project export")
            }
            val request = Request.Builder()
                .url("$API_ROOT/user/repos")
                .header("Authorization", "Bearer $pat")
                .header("Accept", "application/vnd.github+json")
                .header("Content-Type", "application/json")
                .post(gson.toJson(payload).toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                // 201 = created, 422 = already exists (both are acceptable).
                if (response.isSuccessful || response.code == 422) {
                    ZelLogger.info(
                        "GitHubExporter",
                        "createRepository",
                        "Repository '$repoName' is ready (HTTP ${response.code})"
                    )
                    true
                } else {
                    ZelLogger.error(
                        "GitHubExporter",
                        "createRepository",
                        "HTTP ${response.code}: $body"
                    )
                    false
                }
            }
        } catch (e: Exception) {
            ZelLogger.error("GitHubExporter", "createRepository", e.message ?: "Unknown error", e)
            false
        }
    }

    private fun resolveDefaultBranch(pat: String, owner: String, repoName: String): String? {
        return try {
            val request = Request.Builder()
                .url("$API_ROOT/repos/$owner/$repoName")
                .header("Authorization", "Bearer $pat")
                .header("Accept", "application/vnd.github+json")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    gson.fromJson(body, JsonObject::class.java)
                        ?.get("default_branch")
                        ?.asString
                } else {
                    ZelLogger.warn(
                        "GitHubExporter",
                        "resolveDefaultBranch",
                        "HTTP ${response.code} while reading the repository metadata"
                    )
                    null
                }
            }
        } catch (e: Exception) {
            ZelLogger.error("GitHubExporter", "resolveDefaultBranch", e.message ?: "Unknown error", e)
            null
        }
    }

    private fun uploadFile(
        pat: String,
        owner: String,
        repoName: String,
        branch: String,
        path: String,
        content: String
    ): Boolean {
        return try {
            val payload = JsonObject().apply {
                addProperty("message", "zel: publish $path")
                addProperty("content", Base64.encodeToString(content.toByteArray(), Base64.NO_WRAP))
                addProperty("branch", branch)
            }
            val request = Request.Builder()
                .url("$API_ROOT/repos/$owner/$repoName/contents/$path")
                .header("Authorization", "Bearer $pat")
                .header("Accept", "application/vnd.github+json")
                .header("Content-Type", "application/json")
                .put(gson.toJson(payload).toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    true
                } else {
                    ZelLogger.error(
                        "GitHubExporter",
                        "uploadFile",
                        "HTTP ${response.code} while uploading '$path': $body"
                    )
                    false
                }
            }
        } catch (e: Exception) {
            ZelLogger.error("GitHubExporter", "uploadFile", e.message ?: "Unknown error", e)
            false
        }
    }

    private fun buildFileMap(project: Project): Map<String, String> {
        val preview = if (project.indexHtml.isNotBlank()) {
            project.indexHtml
        } else {
            "<!DOCTYPE html><html><head><title>${project.name}</title></head>" +
                "<body><h1>${project.name}</h1><p>Publish the project from Zel Studio to render the graph.</p></body></html>"
        }
        val readme = buildString {
            append("# ").append(project.name).append("\n\n")
            append("Exported from **Zel Agentic Studio**.\n\n")
            append("- Nodes: ").append(project.nodes.size).append("\n")
            append("- Connections: ").append(project.connections.size).append("\n\n")
            append("## Nodes\n\n")
            project.nodes.forEach { node ->
                append("- **").append(node.title).append("** (").append(node.nodeType).append(")\n")
            }
        }
        return linkedMapOf(
            "README.md" to readme,
            "project.json" to gson.toJson(project),
            "index.html" to preview
        )
    }
}
