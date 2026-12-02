package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.PrivacyNoticeBanner
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import org.json.JSONArray

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveReaderScreen(
    targetUrl: String,
    onImportPublicMultipliers: (List<Double>, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var lastScanSummary by remember { mutableStateOf<String?>(null) }
    var pageTitle by remember { mutableStateOf("Connecting to target URL...") }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrivacyNoticeBanner()

            // Connection Toolbar
            Surface(
                color = ObsidianCard,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = "Target website",
                                tint = if (pageError == null) NeonBlue else NeonCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = pageTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = targetUrl,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = NeonBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    pageError = null
                                    webViewRef?.reload()
                                },
                                modifier = Modifier.testTag("web_reload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reload page",
                                    tint = NeonGreen
                                )
                            }
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                    }
                                },
                                modifier = Modifier.testTag("web_external_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = "Open in external browser",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                // Strictly read-only inspection of publicly rendered visible text tokens (e.g. 1.45x).
                                // Never reads cookies, localStorage, inputs, credentials, or private APIs.
                                val readOnlyPublicScanJs = """
                                    (function() {
                                      try {
                                        var txt = (document.body && document.body.innerText) ? document.body.innerText : "";
                                        var matches = txt.match(/\b([1-9]\d{0,4}\.\d{1,2})\s*[xX]\b/g) || [];
                                        var nums = [];
                                        for (var i = 0; i < Math.min(matches.length, 40); i++) {
                                          var v = parseFloat(matches[i].replace(/[^0-9.]/g, ''));
                                          if (!isNaN(v) && v >= 1.0 && v <= 1000000.0) {
                                            nums.push(v);
                                          }
                                        }
                                        return JSON.stringify(nums);
                                      } catch (e) {
                                        return "[]";
                                      }
                                    })();
                                """.trimIndent()
                                webViewRef?.evaluateJavascript(readOnlyPublicScanJs) { raw ->
                                    val cleaned = raw?.trim()?.removePrefix("\"")?.removeSuffix("\"")
                                        ?.replace("\\\"", "\"") ?: "[]"
                                    val parsed = runCatching {
                                        val arr = JSONArray(cleaned)
                                        (0 until arr.length()).mapNotNull { idx ->
                                            arr.optDouble(idx).takeIf { !it.isNaN() && it >= 1.0 }
                                        }
                                    }.getOrDefault(emptyList())

                                    if (parsed.isEmpty()) {
                                        lastScanSummary = "No visible multiplier badges detected on current public view."
                                    } else {
                                        onImportPublicMultipliers(parsed, false)
                                        lastScanSummary = "Captured ${parsed.size} visible multiplier(s) into analytics."
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGreen,
                                contentColor = ObsidianBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_public_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DocumentScanner,
                                contentDescription = "Scan visible multipliers",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Read Visible Multipliers",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                pageError = null
                                webViewRef?.loadUrl(targetUrl)
                            },
                            border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reset URL", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    lastScanSummary?.let { summary ->
                        Text(
                            text = summary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = NeonBlue
                        )
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = NeonGreen,
                    trackColor = ObsidianElevated
                )
            }

            // WebView Container
            Surface(
                color = ObsidianCard,
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (pageError != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "TARGET PAGE CONNECTION ISSUE",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCrimson
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = pageError ?: "Unable to reach target website.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                pageError = null
                                isLoading = true
                                webViewRef?.loadUrl(targetUrl)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = ObsidianBlack)
                        ) {
                            Text("Retry Connection", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                @Suppress("DEPRECATION")
                                settings.saveFormData = false
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        pageError = null
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: "Authorized Public View"
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            pageError = error?.description?.toString()
                                                ?: "Network error loading $targetUrl"
                                        }
                                    }
                                }
                                loadUrl(targetUrl)
                                webViewRef = this
                            }
                        }
                    )
                }
            }
        }
    }
}
