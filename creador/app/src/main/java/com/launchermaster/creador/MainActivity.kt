package com.launchermaster.creador

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.launchermaster.creador.core.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Night = Color(0xFF060520)
internal val Panel = Color(0xFF120E36)
internal val Neon = Color(0xFF8B5CFF)
private val Ice = Color(0xFF4CC9FF)
internal val Soft = Color(0xFFC3BEE6)
internal val Cut = CutCornerShape(10.dp)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        val shelf = Shelf(File(filesDir, "modelos"))
        setContent {
            MaterialTheme(darkColorScheme(primary = Neon, onPrimary = Color.White, background = Night, surface = Panel, onSurface = Color.White, onSurfaceVariant = Soft, onBackground = Color.White)) {
                Surface(Modifier.fillMaxSize(), color = Night) { App(shelf) }
            }
        }
    }
}

@Composable
private fun App(shelf: Shelf) {
    var list by remember { mutableStateOf<List<Saved>?>(null) }
    var open by remember { mutableStateOf<Saved?>(null) }
    LaunchedEffect(open == null) { if (open == null) list = withContext(Dispatchers.IO) { shelf.all() } }
    var ready by remember { mutableStateOf(false) }
    val now = open
    if (ready) ReadyGallery { ready = false }
    else if (now == null) Gallery(list, onOpen = { open = it }, onNew = { open = shelf.fresh(starter) }, onReady = { ready = true }, onExample = { open = shelf.fresh(it) }, onDelete = { s -> shelf.delete(s.id); list = list?.filter { it.id != s.id } })
    else Editor(now, shelf) { open = null }
}

private val starter = Design(
    "Mi modelo", choice = mapOf(Part.Body to 2, Part.Hair to 1, Part.Ears to 1, Part.Tail to 1, Part.Top to 1),
    colors = mapOf(Part.Hair to (0x2B2F8F to 0x4CC9FF), Part.Ears to (0x2B2F8F to 0xFF7FB2), Part.Tail to (0x2B2F8F to 0x4CC9FF), Part.Top to (0x6A35D9 to 0xFFFFFF))
)

private fun still(s: Saved, w: Int, h: Int): ImageBitmap {
    val r = Renderer(w, h); r.draw(Builder.build(s.design, s.skin), 25f, 8f, 1f, 0.5f)
    return Bitmap.createBitmap(r.out, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun Gallery(list: List<Saved>?, onOpen: (Saved) -> Unit, onNew: () -> Unit, onReady: () -> Unit, onExample: (Design) -> Unit, onDelete: (Saved) -> Unit) {
    var ask by remember { mutableStateOf<Saved?>(null) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Creador de Modelos", fontSize = 26.sp, fontWeight = FontWeight.Black)
        Text("Arma tu personaje y úsalo en Minecraft", color = Soft)
        Spacer(Modifier.height(14.dp))
        Big("Crear un modelo", Modifier.fillMaxWidth(), onNew)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), Alignment.Center) { Pill("Modelos listos de Yes Steve Model", false, onReady) }
        Spacer(Modifier.height(16.dp))
        if (list?.isEmpty() == true) Text("Aquí van a salir los modelos que hagas.", color = Soft)
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list.orEmpty(), key = { it.id }) { s ->
                val pic by produceState<ImageBitmap?>(null, s) { value = withContext(Dispatchers.Default) { still(s, 210, 270) } }
                Column(Modifier.clip(Cut).background(Panel).border(1.dp, Neon.copy(alpha = .5f), Cut).clickable { onOpen(s) }.padding(10.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(.78f), Alignment.Center) { pic?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
                    Text(s.design.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    TextButton({ ask = s }, contentPadding = PaddingValues(0.dp)) { Text("Borrar", color = Soft) }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Text("Empieza con un ejemplo", color = Soft, modifier = Modifier.padding(top = 8.dp)) }
            items(Design.examples, key = { "ejemplo " + it.name }) { d ->
                val pic by produceState<ImageBitmap?>(null, d) { value = withContext(Dispatchers.Default) { still(Saved("", d), 210, 270) } }
                Column(Modifier.clip(Cut).background(Panel).border(1.dp, Ice.copy(alpha = .4f), Cut).clickable { onExample(d) }.padding(10.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(.78f), Alignment.Center) { pic?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } }
                    Text(d.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    ask?.let { s ->
        AlertDialog({ ask = null }, { TextButton({ onDelete(s); ask = null }) { Text("Sí, borrar") } }, dismissButton = { TextButton({ ask = null }) { Text("No") } },
            title = { Text("¿Borrar “${s.design.name}”?") }, text = { Text("No se puede recuperar. Los archivos que ya pusiste en el juego no se borran.") })
    }
}

@Composable
private fun Big(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.clip(Cut).background(Brush.horizontalGradient(listOf(Neon, Color(0xFF3D6BFF)))).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 14.dp), Alignment.Center) {
        Text(text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun Pill(text: String, on: Boolean, onClick: () -> Unit) {
    Text(text, Modifier.clip(Cut).background(if (on) Neon.copy(alpha = .45f) else Panel).border(1.dp, if (on) Ice else Color(0xFF38306E), Cut).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        color = if (on) Color.White else Soft, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
}

@Composable
private fun Editor(start: Saved, shelf: Shelf, onBack: () -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var saved by remember { mutableStateOf(start) }
    var part by remember { mutableStateOf(Part.Hair) }
    var walk by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val design = saved.design
    fun set(d: Design) { saved = saved.copy(design = d) }

    // Se guarda solo, un momento después de cada cambio
    LaunchedEffect(saved) { delay(300); withContext(Dispatchers.IO) { shelf.save(saved) } }
    fun leave() { shelf.save(saved); onBack() }
    BackHandler { leave() }

    val pickSkin = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val skin = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openInputStream(uri)?.use { Shelf.readSkin(it.readBytes()) } }.getOrNull() }
            if (skin == null) message = "Esa imagen no es una skin. Tiene que ser un PNG de 64 por 64."
            else {
                shelf.dropSkin(saved.id)
                saved = saved.copy(skin = skin, design = design.with(Part.Eyes, 6).with(Part.Mouth, 5).with(Part.Cheeks, 0).with(Part.Hair, 0).with(Part.Top, 0).with(Part.Legs, 0))
                message = "Listo, tu skin quedó puesta. Ahora agrégale piezas."
            }
        }
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { Export.zip(saved.design, "", saved.skin, it) } }.isSuccess }
            message = if (ok) "Modelo guardado." else "No se pudo guardar ahí. Prueba con otra carpeta."
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val wide = maxWidth > maxHeight
        val stage: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(::leave) { Text("‹ Mis modelos") }
                    Text(design.name, Modifier.weight(1f).clickable { naming = true }.padding(8.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton({ naming = true }) { Text("Nombre") }
                }
                Stage(design, saved.skin, walk, Modifier.weight(1f).fillMaxWidth())
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) {
                    Pill(if (walk) "Parar" else "Caminar", walk) { walk = !walk }
                    Pill("Sorpréndeme", false) { shelf.dropSkin(saved.id); saved = saved.copy(design = Design.random(design.name), skin = null) }
                    Big("Usar", Modifier.weight(1f)) { sending = true }
                }
            }
        }
        val tools: @Composable (Modifier) -> Unit = { m ->
            Column(m.background(Color(0xFF0B0930)).padding(vertical = 10.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp)) { Part.entries.forEach { p -> Pill(p.title, p == part) { part = p } } }
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Color(0xFF2A2358))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp)) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        part.options.forEachIndexed { i, o -> Pill(o, design.pick(part) == i) { set(design.with(part, i)) } }
                    }
                    if (part == Part.Body) {
                        Text("Estatura", color = Soft)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Bajito", "Normal", "Alto").forEachIndexed { i, t -> Pill(t, design.height == i) { set(design.copy(height = i)) } } }
                        Text("Tu skin", color = Soft)
                        if (saved.skin == null) Pill("Poner mi skin", false) { pickSkin.launch(arrayOf("image/png")) }
                        else Pill("Quitar mi skin", true) { shelf.dropSkin(saved.id); saved = saved.copy(skin = null, design = design.with(Part.Eyes, 0).with(Part.Mouth, 0)) }
                    }
                    if (part.colors > 0) Colors(if (part == Part.Body) "Tono de piel" else "Color", if (part == Part.Body) skins + palette else palette, design.color(part)) { set(design.withColor(part, 0, it)) }
                    if (part.colors > 1) Colors("Segundo color", palette, design.second(part)) { set(design.withColor(part, 1, it)) }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        if (wide) Row(Modifier.fillMaxSize()) { stage(Modifier.weight(1f).fillMaxHeight()); tools(Modifier.weight(1f).fillMaxHeight()) }
        else Column(Modifier.fillMaxSize()) { stage(Modifier.weight(1.25f).fillMaxWidth()); tools(Modifier.weight(1f).fillMaxWidth()) }
    }

    if (naming) {
        var text by remember { mutableStateOf(design.name) }
        AlertDialog({ naming = false }, { TextButton({ set(design.copy(name = text.trim().ifEmpty { "Mi modelo" })); naming = false }) { Text("Listo") } },
            title = { Text("Nombre del modelo") }, text = { OutlinedTextField(text, { text = it.take(30).replace("\n", " ") }, singleLine = true) })
    }
    if (sending) Send(onDismiss = { sending = false }, onSave = { sending = false; saveFile.launch(Export.fileName(design.name)) }, onShare = {
        sending = false
        scope.launch { if (!withContext(Dispatchers.IO) { share(context, saved) }) message = "No se pudo compartir." }
    })
    message?.let { AlertDialog({ message = null }, { TextButton({ message = null }) { Text("Entendido") } }, text = { Text(it) }) }
}

@Composable
private fun Send(onDismiss: () -> Unit, onSave: () -> Unit, onShare: () -> Unit) {
    AlertDialog(onDismiss, { TextButton(onSave) { Text("Guardar archivo") } }, dismissButton = { TextButton(onShare) { Text("Compartir") } }, title = { Text("Usar en Minecraft") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            Text("1. Toca Guardar archivo y guárdalo en Descargas.")
            Text("2. En Launcher Master abre Asistente y luego Modelos de personaje. Si no tienes el mod, ahí mismo se pone.")
            Text("3. Toca Agregar un modelo mío y escoge este archivo.")
            Text("4. En el juego, pausa, toca Cambiar modelo y elige el tuyo. La primera vez te pide aceptar las condiciones del mod.")
        }
    })
}

private fun share(context: Context, s: Saved): Boolean = runCatching {
    val dir = File(context.cacheDir, "compartir").apply { deleteRecursively(); mkdirs() }
    val file = File(dir, Export.fileName(s.design.name)); file.outputStream().use { Export.zip(s.design, "", s.skin, it) }
    val uri = FileProvider.getUriForFile(context, context.packageName + ".archivos", file)
    val send = Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(send, "Compartir modelo"))
}.isSuccess

@Composable
private fun Colors(title: String, options: List<Int>, now: Int, onPick: (Int) -> Unit) {
    var mine by remember { mutableStateOf(false) }
    Text(title, color = Soft)
    @OptIn(ExperimentalLayoutApi::class)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { c ->
            val on = c == (now and 0xFFFFFF)
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color(rgb(c))).border(if (on) 3.dp else 1.dp, if (on) Ice else Color(0xFF4A4285), CircleShape).clickable { onPick(c) }.semantics { contentDescription = "Color %06X".format(c) })
        }
        Pill("Otro color", mine) { mine = !mine }
    }
    if (mine) {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(now, it) }
        // El tono se recuerda aparte: el blanco y el negro no lo guardan
        var hue by remember { mutableFloatStateOf(hsv[0]) }
        fun send(h: Float, s: Float, v: Float) = onPick(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)) and 0xFFFFFF)
        Text("Tono", color = Soft); Slider(hue, { hue = it; send(it, hsv[1].coerceAtLeast(.05f), hsv[2]) }, valueRange = 0f..359f)
        Text("Fuerza", color = Soft); Slider(hsv[1], { send(hue, it, hsv[2]) })
        Text("Luz", color = Soft); Slider(hsv[2], { send(hue, hsv[1], it.coerceAtLeast(.04f)) })
    }
}

/** El modelo en movimiento. Se gira con un dedo y se acerca con dos. */
@Composable
private fun Stage(design: Design, skin: IntArray?, walk: Boolean, modifier: Modifier) {
    var yaw by remember { mutableFloatStateOf(25f) }
    var pitch by remember { mutableFloatStateOf(8f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    val model by produceState<Model?>(null, design, skin) { value = withContext(Dispatchers.Default) { Builder.build(design, skin) } }
    val live = rememberUpdatedState(model); val walking = rememberUpdatedState(walk)
    BoxWithConstraints(modifier.background(Brush.radialGradient(listOf(Color(0xFF2C1F78), Night))).pointerInput(Unit) {
        detectTransformGestures { _, pan, z, _ -> yaw = (yaw + pan.x * 0.35f) % 360f; pitch = (pitch + pan.y * 0.2f).coerceIn(-35f, 60f); zoom = (zoom * z).coerceIn(0.7f, 2.6f) }
    }) {
        val ratio = constraints.maxWidth.toFloat() / constraints.maxHeight.coerceAtLeast(1)
        val h = constraints.maxHeight.coerceIn(1, 560); val w = (h * ratio).toInt().coerceIn(1, 900)
        var frame by remember { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(w, h) {
            val r = Renderer(w, h); val pages = List(3) { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }; var n = 0; var first = 0L
            while (true) {
                val t = withFrameNanos { it }; if (first == 0L) first = t
                val m = live.value ?: continue
                val page = pages[n++ % pages.size]
                withContext(Dispatchers.Default) { r.draw(m, yaw, pitch, zoom, (t - first) / 1e9f % 400f, walking.value); page.setPixels(r.out, 0, w, 0, 0, w, h) }
                frame = page.asImageBitmap()
            }
        }
        frame?.let { Image(it, "Tu modelo", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Medium) }
    }
}
