package com.launchermaster.creador

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Un modelo de Yes Steve Model que su autor deja repartir. El .zip viene dentro de la app, sin cambios. */
data class Ready(val id: String, val name: String, val license: String, val heavy: Boolean, val authors: String) {
    val file get() = "listos/$id.zip"

    companion object {
        fun parse(text: String) = text.lines().map { it.split('\t') }.filter { it.size == 5 }.map { Ready(it[0], it[1], it[2], it[3] == "1", it[4]) }
    }
}

@Composable
internal fun ReadyGallery(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    val all = remember { Ready.parse(context.assets.open("listos/lista.txt").bufferedReader().use { it.readText() }) }
    var open by remember { mutableStateOf<Ready?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        val r = open; open = null
        if (uri != null && r != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { copy(context, r, uri) }.isSuccess }
            message = if (ok) "${r.name} quedó guardado." else "No se pudo guardar ahí. Prueba con otra carpeta."
        }
    }
    LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                TextButton(onBack, contentPadding = PaddingValues(0.dp)) { Text("‹ Mis modelos") }
                Text("Modelos listos", fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text("Son de Yes Steve Model. El mod Modelos Launcher Master ya los trae, así que ahí no hace falta bajarlos.", color = Soft)
            }
        }
        items(all, key = { it.id }) { r ->
            val pic by produceState<ImageBitmap?>(null, r) { value = withContext(Dispatchers.IO) { context.assets.open("listos/${r.id}.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap() } }
            Column(Modifier.clip(Cut).background(Panel).border(1.dp, Neon.copy(alpha = .5f), Cut).clickable { open = r }.padding(10.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(.8f), Alignment.Center) { pic?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
                Text(r.name, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
        }
    }
    open?.let { r ->
        AlertDialog({ open = null }, { TextButton({ save.launch(r.id + ".zip") }) { Text("Guardar archivo") } }, dismissButton = { TextButton({ open = null }) { Text("Cerrar") } }, title = { Text(r.name) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hecho por: ${r.authors}", maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text(if (r.license.startsWith("CC BY")) "Licencia ${r.license}: puedes usarlo y compartirlo gratis diciendo quién lo hizo. No se puede vender." else "Licencia ${r.license}: uso libre.")
                if (r.heavy) Text("Tiene muchas piezas. En un celular puede ir más lento.")
            }
        })
    }
    message?.let { AlertDialog({ message = null }, { TextButton({ message = null }) { Text("Entendido") } }, text = { Text(it) }) }
}

private fun copy(context: Context, r: Ready, to: Uri) =
    context.assets.open(r.file).use { from -> context.contentResolver.openOutputStream(to, "wt")!!.use { from.copyTo(it) } }
