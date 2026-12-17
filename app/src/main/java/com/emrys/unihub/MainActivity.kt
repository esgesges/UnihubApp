package com.emrys.unihub

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcher
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val PREFS = "unihub"
private const val KEY_URL = "serverUrl"
private const val DEFAULT_URL = "http://192.168.1.39:8765/"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            com.emrys.unihub.ui.theme.UnihubTheme {
                UniHubApp()
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun UniHubApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var serverUrl by remember { mutableStateOf(prefs.getString(KEY_URL, DEFAULT_URL) ?: DEFAULT_URL) }
    var loadError by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    // Indietro: prima la cronologia del WebView, poi esce dall'app
    val dispatcher = LocalOnBackPressedDispatcher.current
    DisposableEffect(webView) {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val wv = webView
                when {
                    wv != null && wv.canGoBack() -> wv.goBack()
                    context is ComponentActivity -> context.finish()
                    else -> isEnabled = false
                }
            }
        }
        dispatcher.addCallback(callback)
        onDispose { callback.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("UniHub") },
                actions = {
                    IconButton(onClick = {
                        loadError = false
                        webView?.reload()
                    }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Aggiorna")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Impostazioni")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        setBackgroundColor(Color.parseColor("#0d1015"))
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val url = request.url
                                val host = url.host
                                val mainHost = Uri.parse(serverUrl).host
                                val isPdf = url.path?.endsWith(".pdf", ignoreCase = true) == true
                                // link esterni (es. Panopto) e PDF: apri nel browser/visor di sistema
                                if ((host != null && host != mainHost) || isPdf) {
                                    openExternal(context, url.toString())
                                    return true
                                }
                                return false
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest,
                                error: WebResourceError
                            ) {
                                if (request.isForMainFrame) loadError = true
                            }

                            override fun onPageFinished(view: WebView, url: String) {
                                if (Uri.parse(url).host == Uri.parse(serverUrl).host) loadError = false
                            }
                        }
                        loadUrl(serverUrl)
                    }.also { webView = it }
                }
            )

            if (loadError) {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("Server non raggiungibile", style = MaterialTheme.typography.titleMedium)
                        Text(
                            serverUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Il sito UniHub deve essere in esecuzione e il telefono deve essere sulla stessa rete.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = {
                            loadError = false
                            webView?.reload()
                        }) { Text("Riprova") }
                        OutlinedButton(onClick = { showSettings = true }) { Text("Cambia server") }
                    }
                }
            }

            if (showSettings) {
                var text by remember { mutableStateOf(serverUrl) }
                AlertDialog(
                    onDismissRequest = { showSettings = false },
                    title = { Text("Server UniHub") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = { Text("URL del server") },
                                singleLine = true
                            )
                            Text(
                                "Default: http://192.168.1.39:8765/ (server locale sulla tua rete).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val url = text.trim().ifEmpty { DEFAULT_URL }
                            prefs.edit().putString(KEY_URL, url).apply()
                            serverUrl = url
                            loadError = false
                            webView?.loadUrl(url)
                            showSettings = false
                        }) { Text("Salva") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSettings = false }) { Text("Annulla") }
                    }
                )
            }
        }
    }
}

private fun openExternal(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        // nessun browser disponibile: ignora
    }
}