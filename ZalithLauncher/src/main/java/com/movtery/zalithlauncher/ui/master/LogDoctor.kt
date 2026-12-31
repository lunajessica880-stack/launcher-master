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

/** Problemas que el asistente reconoce en el registro del juego, del más importante al menos */
enum class LogProblem(private vararg val patterns: Regex) {
    /** No hay forma de usar la gráfica */
    NO_GRAPHICS(
        Regex("No supported graphics backend"),
        Regex("Couldn't find matching EGL config")
    ),
    /** El renderizador no entiende los shaders de esta versión */
    RENDERER(
        Regex("Invalid #version"),
        Regex("Couldn't compile (?:vertex|fragment) shader"),
        Regex("Failed to find or load pipeline")
    ),
    MEMORY(
        Regex("java\\.lang\\.OutOfMemoryError"),
        Regex("Could not reserve enough space"),
        Regex("There is insufficient memory for the Java Runtime")
    ),
    JAVA_VERSION(Regex("UnsupportedClassVersionError")),
    MISSING_MOD(
        Regex("requires [^\\n]*? of (?:mod )?'?([\\w .:+-]+?)'?(?: \\([^)\\n]*\\))?, which is missing"),
        Regex("Mod ID: '([^'\\n]+)', Requested by"),
        Regex("Missing or unsupported mandatory dependencies")
    ),
    INCOMPATIBLE_MODS(
        Regex("Incompatible mods? (?:found|set)"),
        Regex("ModResolutionException"),
        Regex("[Ff]ound (?:a )?duplicate mods?")
    ),
    MOD_FAILED(
        Regex("Mixin apply (?:for mod ([\\w-]+) )?failed"),
        Regex("from mod ([\\w-]+)\\] FAILED"),
        Regex("MixinApplyError"),
        Regex("Could not execute entrypoint stage '[^']*' due to errors, provided by '([^'\\n]+)'")
    ),
    BROKEN_FILE(
        Regex("java\\.util\\.zip\\.ZipException"),
        Regex("zip END header not found"),
        Regex("Invalid or corrupt jarfile")
    ),
    NATIVE_CRASH(
        Regex("SIGSEGV"),
        Regex("SIGABRT"),
        Regex("Fatal signal \\d+")
    );

    fun find(log: String): MatchResult? = patterns.firstNotNullOfOrNull { it.find(log) }
}

/**
 * @param detail nombre del mod implicado, si el registro lo dice
 * @param line línea del registro donde se encontró, recortada
 */
data class LogFinding(val problem: LogProblem, val detail: String?, val line: String)

/** Revisa el registro con reglas fijas, sin internet. No contiene nada de Android para poder probarlo */
object LogDoctor {
    private const val MAX_FINDINGS = 3
    private const val MAX_LINE = 240

    fun examine(log: String): List<LogFinding> {
        val found = LogProblem.entries.mapNotNull { problem ->
            problem.find(log)?.let { match ->
                val start = log.lastIndexOf('\n', match.range.first).let { if (it < 0) 0 else it + 1 }
                val end = log.indexOf('\n', match.range.last).let { if (it < 0) log.length else it }
                LogFinding(
                    problem = problem,
                    detail = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.trim(),
                    line = log.substring(start, end).trim().take(MAX_LINE)
                )
            }
        }
        //Sin gráfica también fallan los shaders: se deja solo la causa de fondo
        val noGraphics = found.any { it.problem == LogProblem.NO_GRAPHICS }
        val missing = found.any { it.problem == LogProblem.MISSING_MOD }
        return found.filterNot {
            (noGraphics && it.problem == LogProblem.RENDERER) ||
                    (missing && it.problem == LogProblem.INCOMPATIBLE_MODS)
        }.take(MAX_FINDINGS)
    }
}
