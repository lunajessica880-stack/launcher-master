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

import android.content.Context
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.coroutine.TaskFlowType
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricAPIVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricVersions
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformClasses
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformSearchFilter
import com.movtery.zalithlauncher.game.download.addon.platform.mirroredModrinthSource
import com.movtery.zalithlauncher.game.download.addon.platform.mirroredPlatformSearcher
import com.movtery.zalithlauncher.game.download.addon.platform.modrinth.models.ModrinthModLoaderCategory
import com.movtery.zalithlauncher.game.download.addon.quick.downloadQuickForVersions
import com.movtery.zalithlauncher.game.download.addon.quick.toQuickDownloadRequest
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.download.game.GameInstaller
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.toastIfConflictingFlow
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import java.io.File
import java.util.zip.ZipFile
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "AutoMods"

/** Una línea del resultado: texto y dato que lo completa */
data class AutoModsLine(val textRes: Int, val value: String)

sealed interface AutoModsState {
    data object Idle : AutoModsState
    data class Working(val textRes: Int, val value: String = "") : AutoModsState
    data class Done(val lines: List<AutoModsLine>) : AutoModsState
    data class Failed(val textRes: Int, val value: String = "") : AutoModsState
}

/** Escoge, entre los títulos encontrados, el que de verdad es el mod pedido; null si ninguno lo es */
fun pickModTitle(query: String, titles: List<String>): Int? {
    fun String.plain() = lowercase().filter { it.isLetterOrDigit() }
    val wanted = query.plain()
    if (wanted.isEmpty()) return null
    val plain = titles.map { it.plain() }
    return listOf<(String) -> Boolean>(
        { it == wanted },
        { it.startsWith(wanted) },
        { wanted in it }
    ).firstNotNullOfOrNull { test -> plain.indexOfFirst(test).takeIf { it >= 0 } }
}

/** Separa los nombres que escribió la persona, por comas o renglones */
fun splitModNames(text: String): List<String> =
    text.split(',', '\n', ';').map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(15)

/**
 * Pone los mods sin que la persona tenga que ir paso por paso:
 * consigue una versión con Fabric, lleva ahí los mods y mundos que ya tenía y baja los que pida.
 * Nunca borra ni mueve nada: solo copia.
 */
object AutoMods {
    private class Stop(val textRes: Int, val value: String = "") : Exception()

    private val _state = MutableStateFlow<AutoModsState>(AutoModsState.Idle)
    val state = _state.asStateFlow()

    fun reset() {
        if (_state.value !is AutoModsState.Working) _state.value = AutoModsState.Idle
    }

    fun start(context: Context, names: List<String>, submitError: (ErrorViewModel.ThrowableMessage) -> Unit) =
        launchWork(context) { run(it, names, submitError) }

    /** Deja una versión con Fabric y el mod de modelos ya puesto, aunque la persona no tenga ese Minecraft */
    fun startModels(context: Context, file: ModelModFile, submitError: (ErrorViewModel.ThrowableMessage) -> Unit) = launchWork(context) { app ->
        val origin = VersionsManager.currentVersion.value?.takeIf { it.isValid() && it.getVersionInfo()?.minecraftVersion == file.minecraft }
        val lines = mutableListOf<AutoModsLine>()
        fun Version.hasFabric() = getVersionInfo()?.primaryLoader?.loader == ModLoader.FABRIC
        val target = origin?.takeIf { it.hasFabric() }
            ?: VersionsManager.versions.value.firstOrNull { it.isValid() && it.getVersionInfo()?.minecraftVersion == file.minecraft && it.hasFabric() }
            ?: installFabric(app, file.minecraft)
        lines += AutoModsLine(R.string.auto_mods_done_version, target.getVersionName())
        if (origin != null && origin.getVersionName() != target.getVersionName()) {
            _state.value = AutoModsState.Working(R.string.auto_mods_copying)
            val worlds = withContext(Dispatchers.IO) { copyWorlds(origin, target) }
            if (worlds.isNotEmpty()) lines += AutoModsLine(R.string.auto_mods_done_worlds, worlds.joinToString(", "))
        }
        _state.value = AutoModsState.Working(R.string.models_downloading)
        MasterModels.install(file, target.folder(VersionFolders.MOD)) { percent ->
            _state.value = AutoModsState.Working(R.string.models_downloading_percent, percent.toString())
        }
        lines += AutoModsLine(R.string.models_done_mod, file.name)
        withContext(Dispatchers.IO) { ModelLibrary.placePack(app, target) }
        lines += AutoModsLine(R.string.pack_done, ModelLibrary.characters(app).size.toString())
        //Una versión con Fabric hecha a mano puede no tener Fabric API, y el mod la necesita
        if (!withContext(Dispatchers.IO) { MasterModels.hasMod(target, "fabric-api") }) {
            val title = downloadByName("Fabric API", file.minecraft, ModrinthModLoaderCategory.FABRIC, target, submitError)
            lines += if (title == null) AutoModsLine(R.string.auto_mods_done_missing, "Fabric API") else AutoModsLine(R.string.auto_mods_done_downloading, title)
        }
        VersionsManager.saveVersion(target)
        lines
    }

    private fun launchWork(context: Context, work: suspend (Context) -> List<AutoModsLine>) {
        if (_state.value is AutoModsState.Working) return
        if (TaskSystem.toastIfConflictingFlow(context, TaskFlowType.GAME_INSTALL)) return
        _state.value = AutoModsState.Working(R.string.auto_mods_preparing)
        val app = context.applicationContext
        TaskSystem.applicationScope.launch(Dispatchers.Main) {
            _state.value = try {
                AutoModsState.Done(work(app))
            } catch (e: Stop) {
                AutoModsState.Failed(e.textRes, e.value)
            } catch (e: CancellationException) {
                _state.value = AutoModsState.Failed(R.string.auto_mods_cancelled)
                throw e
            } catch (e: Exception) {
                Logger.error(TAG, "Automatic mod setup failed", e)
                AutoModsState.Failed(R.string.auto_mods_failed, e.localizedMessage.orEmpty())
            }
        }
    }

    private suspend fun run(
        context: Context,
        names: List<String>,
        submitError: (ErrorViewModel.ThrowableMessage) -> Unit
    ): List<AutoModsLine> {
        val origin = VersionsManager.currentVersion.value?.takeIf { it.isValid() } ?: throw Stop(R.string.auto_mods_no_version)
        val minecraft = origin.getVersionInfo()?.minecraftVersion ?: throw Stop(R.string.auto_mods_no_version)
        val lines = mutableListOf<AutoModsLine>()

        val target = if (origin.isModded()) origin else {
            VersionsManager.versions.value.firstOrNull {
                it.isModded() && it.getVersionInfo()?.minecraftVersion == minecraft &&
                        it.getVersionInfo()?.primaryLoader?.loader == ModLoader.FABRIC
            } ?: installFabric(context, minecraft)
        }
        val loader = target.getVersionInfo()?.primaryLoader?.loader
        lines += AutoModsLine(R.string.auto_mods_done_version, target.getVersionName())

        if (target.getVersionName() != origin.getVersionName()) {
            _state.value = AutoModsState.Working(R.string.auto_mods_copying)
            val (mods, worlds) = withContext(Dispatchers.IO) { copyMods(origin, target) to copyWorlds(origin, target) }
            if (mods > 0) lines += AutoModsLine(R.string.auto_mods_done_copied, mods.toString())
            if (worlds.isNotEmpty()) lines += AutoModsLine(R.string.auto_mods_done_worlds, worlds.joinToString(", "))
            VersionsManager.saveVersion(target)
        }

        val filter = when (loader) {
            ModLoader.FABRIC -> ModrinthModLoaderCategory.FABRIC
            ModLoader.QUILT -> ModrinthModLoaderCategory.QUILT
            ModLoader.FORGE -> ModrinthModLoaderCategory.FORGE
            ModLoader.NEOFORGE -> ModrinthModLoaderCategory.NEOFORGE
            else -> null
        }
        val missing = mutableListOf<String>()
        names.forEach { name ->
            val title = downloadByName(name, minecraft, filter, target, submitError)
            if (title == null) missing += name else lines += AutoModsLine(R.string.auto_mods_done_downloading, title)
        }
        if (missing.isNotEmpty()) lines += AutoModsLine(R.string.auto_mods_done_missing, missing.joinToString(", "))
        return lines
    }

    /** Busca un mod por su nombre en Modrinth y empieza a bajarlo. Devuelve el título encontrado, o null. */
    private suspend fun downloadByName(
        name: String,
        minecraft: String,
        filter: ModrinthModLoaderCategory?,
        target: Version,
        submitError: (ErrorViewModel.ThrowableMessage) -> Unit
    ): String? {
        _state.value = AutoModsState.Working(R.string.auto_mods_searching, name)
        val hits = withContext(Dispatchers.IO) {
            mirroredPlatformSearcher(searchers = mirroredModrinthSource(), printLog = false) { searcher ->
                searcher.searchAddons(
                    query = name,
                    searchFilter = PlatformSearchFilter(searchName = name, gameVersion = minecraft, modloader = filter),
                    platformClasses = PlatformClasses.MOD
                )
            }.getAddonPage(PlatformClasses.MOD).data.map { it.first }
        }
        val request = pickModTitle(name, hits.map { it.platformTitle() })
            ?.let { hits[it].toQuickDownloadRequest(PlatformClasses.MOD) } ?: return null
        //La descarga también trae los mods que este necesita; se ve en el menú de tareas
        downloadQuickForVersions(request, listOf(target), submitError)
        return request.title
    }

    private suspend fun installFabric(context: Context, minecraft: String): Version {
        _state.value = AutoModsState.Working(R.string.auto_mods_installing, minecraft)
        val fabric = withContext(Dispatchers.IO) { FabricVersions.fetchFabricLoaderList(minecraft) }
            ?.let { list -> list.firstOrNull { it.stable } ?: list.firstOrNull() }
            ?: throw Stop(R.string.auto_mods_no_fabric, minecraft)
        val api = withContext(Dispatchers.IO) {
            runCatching { FabricAPIVersions.fetchVersionList(minecraft)?.firstOrNull() }.getOrNull()
        }

        val used = VersionsManager.versions.value.map { it.getVersionName().lowercase() }.toSet()
        val base = "$minecraft Fabric"
        val name = generateSequence(1) { it + 1 }
            .map { if (it == 1) base else "$base $it" }
            .first { it.lowercase() !in used }

        suspendCancellableCoroutine { continuation ->
            GameInstaller(
                context = context,
                info = GameDownloadInfo(gameVersion = minecraft, customVersionName = name, fabric = fabric, fabricAPI = api),
                scope = TaskSystem.applicationScope
            ).installGame(
                onInstalled = {
                    VersionsManager.refresh("[AutoMods] onInstalled", it)
                    if (continuation.isActive) continuation.resume(Unit)
                },
                onError = { if (continuation.isActive) continuation.resumeWithException(it) },
                onGameAlreadyInstalled = { if (continuation.isActive) continuation.resume(Unit) },
                onCancel = { if (continuation.isActive) continuation.resumeWithException(Stop(R.string.auto_mods_cancelled)) }
            )
        }
        return withTimeoutOrNull(60.seconds) {
            VersionsManager.versions.first { list -> list.any { it.getVersionName() == name } }
                .first { it.getVersionName() == name }
        } ?: throw Stop(R.string.auto_mods_failed)
    }

    /** Copia los mods de Fabric que estaban en una versión que no los podía cargar */
    private fun copyMods(origin: Version, target: Version): Int {
        val from = origin.folder(VersionFolders.MOD)
        val to = target.folder(VersionFolders.MOD)
        if (from.canonicalPath == to.canonicalPath) return 0
        return from.listFiles { file -> file.isFile && file.extension.equals("jar", ignoreCase = true) }
            .orEmpty()
            .filter { jar ->
                !File(to, jar.name).exists() &&
                        runCatching { ZipFile(jar).use { it.getEntry("fabric.mod.json") != null } }.getOrDefault(false)
            }
            .onEach { it.copyTo(File(to, it.name)) }
            .size
    }

    /** Copia los mundos sin tocar los originales, si caben dejando 1 GB libre */
    private fun copyWorlds(origin: Version, target: Version): List<String> {
        val from = origin.folder(VersionFolders.SAVES)
        val to = target.folder(VersionFolders.SAVES)
        if (from.canonicalPath == to.canonicalPath) return emptyList()
        to.mkdirs()
        return from.listFiles { file -> File(file, "level.dat").isFile }.orEmpty()
            .filter { !File(to, it.name).exists() }
            .filter { world ->
                val size = world.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                to.usableSpace - size > 1024L * 1024 * 1024 && world.copyRecursively(File(to, world.name))
            }
            .map { it.name }
    }
}
