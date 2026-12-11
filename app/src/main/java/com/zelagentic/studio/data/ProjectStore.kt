package com.zelagentic.studio.data

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File

/**
 * File backed persistence for [Project] graphs.
 *
 * Every project is stored as `<id>.json` inside `filesDir/projects`.
 * All disk access is executed on [Dispatchers.IO].
 */
class ProjectStore(private val context: Context) {

    private val gson = Gson()
    private val rootDir = File(context.filesDir, "projects")

    fun loadProjects(): List<Project> = runBlocking(Dispatchers.IO) {
        loadProjectsInternal()
    }

    fun saveProject(project: Project) {
        runBlocking(Dispatchers.IO) {
            saveProjectInternal(project)
        }
    }

    fun deleteProject(id: String) {
        runBlocking(Dispatchers.IO) {
            deleteProjectInternal(id)
        }
    }

    private suspend fun loadProjectsInternal(): List<Project> = withContext(Dispatchers.IO) {
        try {
            ensureRoot()
            val files = rootDir.listFiles { file -> file.isFile && file.name.endsWith(".json") }
            if (files == null) {
                ZelLogger.warn("ProjectStore", "loadProjects", "Unable to list ${rootDir.absolutePath}")
                emptyList()
            } else {
                val loaded = ArrayList<Project>()
                files.forEach { file ->
                    try {
                        val json = file.readText()
                        val project = gson.fromJson(json, Project::class.java)
                        if (project != null) {
                            loaded.add(project)
                        }
                    } catch (e: Exception) {
                        ZelLogger.error(
                            "ProjectStore",
                            "loadProjects",
                            "Failed to parse ${file.name}: ${e.message}",
                            e
                        )
                    }
                }
                loaded.sortedBy { it.name.lowercase() }
            }
        } catch (e: Exception) {
            ZelLogger.error(
                "ProjectStore",
                "loadProjects",
                e.message ?: "Unknown error while loading projects",
                e
            )
            emptyList()
        }
    }

    private suspend fun saveProjectInternal(project: Project): Unit = withContext(Dispatchers.IO) {
        try {
            ensureRoot()
            val target = File(rootDir, "${project.id}.json")
            target.writeText(gson.toJson(project))
            ZelLogger.info("ProjectStore", "saveProject", "Saved project ${project.name}")
        } catch (e: Exception) {
            ZelLogger.error(
                "ProjectStore",
                "saveProject",
                e.message ?: "Unknown error while saving project",
                e
            )
        }
    }

    private suspend fun deleteProjectInternal(id: String): Unit = withContext(Dispatchers.IO) {
        try {
            val target = File(rootDir, "$id.json")
            if (target.exists()) {
                if (target.delete()) {
                    ZelLogger.info("ProjectStore", "deleteProject", "Deleted project $id")
                } else {
                    ZelLogger.warn("ProjectStore", "deleteProject", "Could not delete $id.json")
                }
            } else {
                ZelLogger.warn("ProjectStore", "deleteProject", "Project $id not found on disk")
            }
        } catch (e: Exception) {
            ZelLogger.error(
                "ProjectStore",
                "deleteProject",
                e.message ?: "Unknown error while deleting project",
                e
            )
        }
    }

    private fun ensureRoot() {
        if (!rootDir.exists() && !rootDir.mkdirs()) {
            ZelLogger.warn("ProjectStore", "ensureRoot", "Could not create ${rootDir.absolutePath}")
        }
    }
}
