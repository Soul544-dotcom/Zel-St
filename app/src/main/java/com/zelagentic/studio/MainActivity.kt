package com.zelagentic.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zelagentic.studio.ui.CanvasScreen
import com.zelagentic.studio.ui.CommandCenterScreen
import com.zelagentic.studio.ui.ProjectListScreen
import com.zelagentic.studio.ui.WebViewScreen
import com.zelagentic.studio.ui.ZelAlphaTheme
import com.zelagentic.studio.ui.ZelRoute
import com.zelagentic.studio.viewmodel.MainViewModel

/**
 * Single entry point of Zel Studio.
 *
 * The activity owns the navigation state, the [MainViewModel] owns the graph
 * state and every screen is a pure Compose destination.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZelAlphaTheme {
                val vm: MainViewModel = viewModel()
                val activeProject by vm.activeProject.collectAsState()
                var route by remember { mutableStateOf<ZelRoute>(ZelRoute.Projects) }

                LaunchedEffect(activeProject?.id) {
                    if (activeProject != null) {
                        route = ZelRoute.Canvas
                    }
                }

                when (val current = route) {
                    ZelRoute.Projects -> ProjectListScreen(
                        viewModel = vm,
                        onOpenCommandCenter = { route = ZelRoute.CommandCenter },
                        onOpenPreview = { project ->
                            val html = project.indexHtml.ifBlank { vm.publishProject() }
                            route = ZelRoute.WebView(url = "", html = html)
                        }
                    )

                    ZelRoute.Canvas -> CanvasScreen(
                        viewModel = vm,
                        onBack = {
                            vm.persistActiveProject()
                            vm.activeProject.value = null
                            route = ZelRoute.Projects
                        },
                        onOpenCommandCenter = { route = ZelRoute.CommandCenter }
                    )

                    ZelRoute.CommandCenter -> CommandCenterScreen(
                        viewModel = vm,
                        onBack = {
                            route = if (vm.activeProject.value == null) {
                                ZelRoute.Projects
                            } else {
                                ZelRoute.Canvas
                            }
                        }
                    )

                    is ZelRoute.WebView -> WebViewScreen(
                        url = current.url,
                        html = current.html,
                        onBack = { route = ZelRoute.Projects }
                    )
                }
            }
        }
    }
}
