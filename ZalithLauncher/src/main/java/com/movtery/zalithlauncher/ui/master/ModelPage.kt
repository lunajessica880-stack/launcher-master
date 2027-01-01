/*
 * Launcher Master - versión modificada no oficial de Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Modificaciones de Launcher Master, 2026
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */


package com.movtery.zalithlauncher.ui.master

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import java.net.URLDecoder
import kotlinx.coroutines.launch

/** Colección hecha por fans. Los modelos se bajan de ahí mismo, uno por uno: son de sus autores y aquí no se reparten. */
private const val PAGE = "https://github.com/Elaina69/Yes-Steve-Model-Repo"

/** Un modelo de la colección: de dónde se baja y cómo se llama */
data class ModelLink(val url: String, val fileName: String) {
    companion object {
        fun from(address: String): ModelLink? {
            val clean = address.substringBefore('#').substringBefore('?')
            val path = listOf("$PAGE/blob/", "$PAGE/raw/").firstNotNullOfOrNull { start -> clean.takeIf { it.startsWith(start) }?.removePrefix(start) } ?: return null
            //Un + en una dirección es un +, pero URLDecoder lo cambiaría por un espacio
            val name = URLDecoder.decode(path.substringAfterLast('/').replace("+", "%2B"), "UTF-8")
            val extension = name.substringAfterLast('.', "").lowercase()
            return if (extension == "ysm" || extension == "zip") ModelLink("$PAGE/raw/$path", name) else null
        }
    }
}

/** La página de modelos dentro del launcher. Al abrir un modelo, un botón lo baja y lo deja en el juego. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ModelPageDialog(version: Version, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var web by remember { mutableStateOf<WebView?>(null) }
    var link by remember { mutableStateOf<ModelLink?>(null) }
    var loading by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun put(model: ModelLink) {
        if (working) return
        working = true
        message = context.getString(R.string.models_page_working, model.fileName)
        scope.launch {
            try {
                val name = MasterModels.download(model, version)
                message = context.getString(if (name != null) R.string.models_page_done else R.string.models_page_failed, model.fileName)
            } finally {
                working = false
            }
        }
    }
    fun back() { web?.takeIf { it.canGoBack() }?.goBack() ?: onDismiss() }

    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BackHandler(onBack = ::back)
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = ::back) { Text(stringResource(R.string.models_page_back)) }
                    Text(stringResource(R.string.models_title), Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.generic_close)) }
                }
                if (loading || working) LinearProgressIndicator(Modifier.fillMaxWidth())
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    factory = { viewContext ->
                        WebView(viewContext).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                //Aquí solo se abre GitHub; lo demás no carga
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val address = request.url
                                    return !(address.scheme == "https" && (address.host == "github.com" || address.host?.endsWith(".githubusercontent.com") == true))
                                }
                                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { loading = true }
                                override fun onPageFinished(view: WebView, url: String) { loading = false }
                                //GitHub cambia de archivo sin recargar la página, y esto sí se entera
                                override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                                    val now = ModelLink.from(url)
                                    if (now != link) { link = now; if (!working) message = null }
                                }
                            }
                            //El botón de descargar de la propia página hace lo mismo que el nuestro
                            setDownloadListener { url, _, _, _, _ -> (ModelLink.from(url) ?: ModelLink.from(this.url.orEmpty()))?.let(::put) }
                            loadUrl(PAGE)
                            web = this
                        }
                    },
                    onRelease = { it.destroy(); web = null }
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(message ?: link?.fileName ?: stringResource(R.string.models_page_hint), Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    link?.let { model ->
                        if (!working) MasterButton(onClick = { put(model) }) { Text(stringResource(R.string.models_page_add), color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
