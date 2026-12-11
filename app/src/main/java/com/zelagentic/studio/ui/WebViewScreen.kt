package com.zelagentic.studio.ui

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zelagentic.studio.data.ZelLogger

/**
 * In-app preview surface. It renders the generated project page (or any remote
 * URL) inside a WebView.
 */
@Composable
fun WebViewScreen(
    url: String,
    html: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    ZelBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            ZelTopBar(
                title = "Preview",
                subtitle = if (html != null) "Generated project page" else url,
                onBack = onBack,
                actions = {
                    if (url.isNotBlank()) {
                        Text(
                            text = "Open externally",
                            color = ZelNeonGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        )
                                    } catch (e: Exception) {
                                        ZelLogger.error(
                                            "WebViewScreen",
                                            "openExternally",
                                            e.message ?: "Unable to open the link",
                                            e
                                        )
                                    }
                                }
                        )
                    }
                }
            )

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        if (!html.isNullOrBlank()) {
                            loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        } else if (url.isNotBlank()) {
                            loadUrl(url)
                        } else {
                            loadDataWithBaseURL(
                                null,
                                "<html><body style=\"background:#0A0E1A;color:#F2F5FF;font-family:sans-serif;padding:24px\">" +
                                    "<h3>No preview generated yet</h3>" +
                                    "<p>Open a project and press “Generate preview” in the Command Center.</p>" +
                                    "</body></html>",
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
