package com.launchermaster.creador.core

import kotlin.random.Random

/** Cada parte del modelo que se puede elegir. [colors] dice cuántos colores usa. */
enum class Part(val title: String, val options: List<String>, val colors: Int) {
    Body("Cuerpo", listOf("Normal", "Brazos delgados", "Detallado", "Detallado con curvas", "Detallado musculoso"), 1),
    Eyes("Ojos", listOf("Grandes", "Felinos", "Serios", "Estrella", "Dos colores", "Robot", "Ninguno"), 2),
    Mouth("Boca", listOf("Sonrisa", "Colmillo", "Seria", "Abierta", "Gatito", "Ninguna"), 0),
    Cheeks("Mejillas", listOf("Nada", "Rubor", "Pecas", "Cicatriz", "Marcas"), 1),
    Hair("Pelo", listOf("Sin pelo", "Corto", "Melena", "Largo", "Coleta", "Dos coletas", "Puntas", "Rizado", "Cresta", "Chongos", "Trenza"), 2),
    Ears("Orejas", listOf("Ninguna", "Gato", "Zorro", "Conejo", "Oso", "Caídas", "Elfo"), 2),
    Head("Cabeza", listOf("Nada", "Cuernos de dragón", "Cuernos cortos", "Unicornio", "Corona", "Aureola", "Sombrero de mago", "Gorra", "Audífonos", "Moño"), 2),
    Top("Ropa", listOf("Playera", "Sudadera", "Chaqueta", "Armadura", "Kimono", "Uniforme", "Sin mangas", "Túnica"), 2),
    Legs("Piernas", listOf("Pantalón", "Short", "Falda", "Pantalón roto", "Falda larga", "Armadura"), 2),
    Shoes("Zapatos", listOf("Tenis", "Botas", "Sandalias", "Descalzo"), 2),
    Tail("Cola", listOf("Ninguna", "Gato", "Zorro", "Lobo", "Conejo", "Dragón", "Nueve colas"), 2),
    Wings("Alas", listOf("Ninguna", "Ángel", "Murciélago", "Hada", "Dragón"), 2),
    Extra("Extra", listOf("Nada", "Capa", "Bufanda", "Mochila", "Espada", "Lazo"), 2)
}

val palette = listOf(
    0xFFFFFF, 0xC9CED9, 0x7B8394, 0x3A3F4C, 0x15171F, 0x5A3825, 0x8C5A32, 0xC98B4E,
    0xF2D08A, 0xFFE14D, 0xFFA62B, 0xF2622E, 0xE0263C, 0x8E1330, 0xFF7FB2, 0xF23D9B,
    0xB55CFF, 0x6A35D9, 0x2B2F8F, 0x1F7BFF, 0x4CC9FF, 0x19D3C5, 0x36E06A, 0x1D8A48, 0x5E7A2A
)
val skins = listOf(0xFFE3CF, 0xF8CFAE, 0xEBB48A, 0xD0935F, 0xA86B40, 0x7A4A2B, 0x4F2F1D, 0xA9D8FF, 0xB6E8A8, 0xC9B4F2)

data class Design(
    val name: String = "Mi modelo",
    val choice: Map<Part, Int> = emptyMap(),
    val colors: Map<Part, Pair<Int, Int>> = emptyMap(),
    /** 0 bajito, 1 normal, 2 alto */
    val height: Int = 1
) {
    fun pick(p: Part) = (choice[p] ?: 0).coerceIn(0, p.options.lastIndex)
    fun color(p: Part) = rgb((colors[p] ?: defaults.getValue(p)).first and 0xFFFFFF)
    fun second(p: Part) = rgb((colors[p] ?: defaults.getValue(p)).second and 0xFFFFFF)
    fun with(p: Part, option: Int) = copy(choice = choice + (p to option))
    fun withColor(p: Part, which: Int, value: Int): Design {
        val now = colors[p] ?: defaults.getValue(p)
        return copy(colors = colors + (p to if (which == 0) now.copy(first = value) else now.copy(second = value)))
    }

    fun save() = buildString {
        append("creador 1\nnombre ").append(name.replace('\n', ' ')).append("\naltura ").append(height)
        for (p in Part.entries) append("\n${p.name} ${pick(p)} ${color(p) and 0xFFFFFF} ${second(p) and 0xFFFFFF}")
    }

    companion object {
        val defaults = Part.entries.associateWith {
            when (it) {
                Part.Body -> skins[1] to 0
                Part.Eyes -> 0x1F7BFF to 0xB55CFF
                Part.Cheeks -> 0xFF7F8E to 0
                Part.Hair, Part.Ears, Part.Tail -> 0x5A3825 to 0xC98B4E
                Part.Head -> 0xFFE14D to 0xE0263C
                Part.Top -> 0x2B2F8F to 0xFFFFFF
                Part.Legs -> 0x3A3F4C to 0x7B8394
                Part.Shoes -> 0xFFFFFF to 0xE0263C
                Part.Wings -> 0xFFFFFF to 0x4CC9FF
                else -> 0xE0263C to 0xFFE14D
            }
        }

        /** Personajes ya armados para empezar de ahí */
        val examples = listOf(
            Design("Zorra morada", choice = mapOf(Part.Body to 3, Part.Hair to 3, Part.Ears to 2, Part.Tail to 2, Part.Top to 1, Part.Cheeks to 1),
                colors = mapOf(Part.Hair to (0xF2622E to 0xFFFFFF), Part.Ears to (0xF2622E to 0xFFFFFF), Part.Tail to (0xF2622E to 0xFFFFFF), Part.Top to (0x6A35D9 to 0xFFFFFF), Part.Legs to (0x15171F to 0x7B8394), Part.Eyes to (0x19D3C5 to 0))),
            Design("Gato neón", choice = mapOf(Part.Body to 2, Part.Hair to 1, Part.Ears to 1, Part.Tail to 1, Part.Top to 2),
                colors = mapOf(Part.Hair to (0x2B2F8F to 0x4CC9FF), Part.Ears to (0x2B2F8F to 0xFF7FB2), Part.Tail to (0x2B2F8F to 0x4CC9FF), Part.Top to (0x1F7BFF to 0xFFFFFF), Part.Eyes to (0x4CC9FF to 0))),
            Design("Dragón rojo", choice = mapOf(Part.Body to 4, Part.Hair to 6, Part.Head to 1, Part.Wings to 4, Part.Tail to 5, Part.Shoes to 1, Part.Eyes to 2),
                colors = mapOf(Part.Hair to (0x15171F to 0x8E1330), Part.Head to (0x3A3F4C to 0xE0263C), Part.Wings to (0x3A3F4C to 0xE0263C), Part.Tail to (0x8E1330 to 0xFFA62B), Part.Top to (0x8E1330 to 0xFFA62B), Part.Eyes to (0xFFA62B to 0), Part.Shoes to (0x15171F to 0xFFA62B))),
            Design("Guerrera de plata", choice = mapOf(Part.Body to 3, Part.Hair to 4, Part.Top to 3, Part.Legs to 5, Part.Shoes to 1, Part.Extra to 4, Part.Mouth to 2),
                colors = mapOf(Part.Hair to (0xC9CED9 to 0xFFFFFF), Part.Top to (0xC9CED9 to 0xFFE14D), Part.Legs to (0x7B8394 to 0xFFE14D), Part.Shoes to (0x3A3F4C to 0xFFE14D), Part.Eyes to (0x4CC9FF to 0), Part.Extra to (0x1F7BFF to 0xFFE14D))),
            Design("Mago de estrellas", choice = mapOf(Part.Body to 2, Part.Hair to 2, Part.Eyes to 3, Part.Head to 6, Part.Top to 7, Part.Shoes to 1),
                colors = mapOf(Part.Hair to (0xC9B4F2 to 0xB55CFF), Part.Head to (0x2B2F8F to 0xFFE14D), Part.Top to (0x2B2F8F to 0xFFE14D), Part.Eyes to (0xB55CFF to 0), Part.Shoes to (0x5A3825 to 0xFFE14D))),
            Design("Chica robot", choice = mapOf(Part.Body to 3, Part.Hair to 5, Part.Eyes to 5, Part.Mouth to 5, Part.Head to 8, Part.Top to 3, Part.Legs to 5, Part.Shoes to 1),
                colors = mapOf(Part.Hair to (0x19D3C5 to 0x4CC9FF), Part.Head to (0x3A3F4C to 0x19D3C5), Part.Top to (0xFFFFFF to 0x19D3C5), Part.Legs to (0xC9CED9 to 0x19D3C5), Part.Shoes to (0x3A3F4C to 0x19D3C5), Part.Eyes to (0x19D3C5 to 0))),
            Design("Ángel del cielo", choice = mapOf(Part.Body to 3, Part.Hair to 3, Part.Cheeks to 1, Part.Head to 5, Part.Wings to 1, Part.Top to 7, Part.Shoes to 2),
                colors = mapOf(Part.Hair to (0xF2D08A to 0xFFFFFF), Part.Head to (0xFFE14D to 0xFFFFFF), Part.Wings to (0xFFFFFF to 0xBFE6FF), Part.Top to (0xFFFFFF to 0xFFE14D), Part.Shoes to (0xFFE14D to 0xFFFFFF), Part.Eyes to (0x1F7BFF to 0))),
            Design("Murciélago nocturno", choice = mapOf(Part.Body to 2, Part.Hair to 1, Part.Eyes to 1, Part.Mouth to 1, Part.Ears to 6, Part.Wings to 2, Part.Top to 5, Part.Shoes to 1),
                colors = mapOf(Part.Body to (0xFFE3CF to 0), Part.Hair to (0x15171F to 0x6A35D9), Part.Wings to (0x3A3F4C to 0x6A35D9), Part.Top to (0x8E1330 to 0xFFFFFF), Part.Legs to (0x15171F to 0x8E1330), Part.Shoes to (0x15171F to 0x8E1330), Part.Eyes to (0xE0263C to 0))),
            Design("Conejita rosa", choice = mapOf(Part.Body to 2, Part.Hair to 2, Part.Mouth to 4, Part.Cheeks to 1, Part.Ears to 3, Part.Tail to 4, Part.Top to 1, Part.Extra to 2),
                colors = mapOf(Part.Hair to (0xFF7FB2 to 0xFFFFFF), Part.Ears to (0xFFFFFF to 0xFF7FB2), Part.Tail to (0xFFFFFF to 0xFF7FB2), Part.Top to (0xFF7FB2 to 0xFFFFFF), Part.Legs to (0xFFFFFF to 0xFF7FB2), Part.Shoes to (0xF23D9B to 0xFFFFFF), Part.Eyes to (0xF23D9B to 0), Part.Extra to (0xFFFFFF to 0xF23D9B))),
            Design("Ninja de sombra", choice = mapOf(Part.Body to 4, Part.Hair to 6, Part.Eyes to 2, Part.Mouth to 2, Part.Cheeks to 3, Part.Top to 4, Part.Shoes to 1, Part.Extra to 2),
                colors = mapOf(Part.Hair to (0x3A3F4C to 0x7B8394), Part.Top to (0x15171F to 0xE0263C), Part.Legs to (0x15171F to 0xE0263C), Part.Shoes to (0x3A3F4C to 0xE0263C), Part.Eyes to (0xE0263C to 0), Part.Extra to (0xE0263C to 0x8E1330))),
            Design("Zorro de nueve colas", choice = mapOf(Part.Body to 3, Part.Hair to 3, Part.Eyes to 1, Part.Mouth to 1, Part.Cheeks to 4, Part.Ears to 2, Part.Tail to 6, Part.Top to 4, Part.Legs to 4, Part.Shoes to 2),
                colors = mapOf(Part.Hair to (0xFFFFFF to 0xF2622E), Part.Ears to (0xFFFFFF to 0xF2622E), Part.Tail to (0xFFFFFF to 0xF2622E), Part.Cheeks to (0xE0263C to 0), Part.Top to (0xFFFFFF to 0xE0263C), Part.Legs to (0xE0263C to 0xFFE14D), Part.Shoes to (0x8C5A32 to 0xE0263C), Part.Eyes to (0xFFA62B to 0))),
            Design("Elfa del bosque", choice = mapOf(Part.Body to 3, Part.Hair to 10, Part.Cheeks to 2, Part.Ears to 6, Part.Head to 9, Part.Top to 7, Part.Shoes to 1, Part.Extra to 1),
                colors = mapOf(Part.Hair to (0x36E06A to 0xF2D08A), Part.Head to (0xFFE14D to 0xFF7FB2), Part.Top to (0x5E7A2A to 0xF2D08A), Part.Shoes to (0x5A3825 to 0xF2D08A), Part.Eyes to (0x36E06A to 0), Part.Extra to (0x1D8A48 to 0xF2D08A)))
        )

        fun load(text: String): Design? {
            val lines = text.lines()
            if (lines.firstOrNull() != "creador 1") return null
            var d = Design()
            for (line in lines.drop(1)) {
                val p = line.split(' ')
                when (p[0]) {
                    "nombre" -> d = d.copy(name = line.removePrefix("nombre "))
                    "altura" -> d = d.copy(height = (p.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(0, 2))
                    else -> {
                        val part = Part.entries.find { it.name == p[0] } ?: continue
                        val n = p.drop(1).mapNotNull { it.toIntOrNull() }
                        if (n.size == 3) d = d.copy(choice = d.choice + (part to n[0].coerceIn(0, part.options.lastIndex)), colors = d.colors + (part to (n[1] to n[2])))
                    }
                }
            }
            return d
        }

        fun random(name: String, r: Random = Random): Design {
            val hair = palette.random(r); val tip = if (r.nextInt(3) == 0) palette.random(r) else hair
            val main = palette.random(r); val accent = palette.random(r); val eye = palette.filter { light(it) > 60 }.random(r)
            var d = Design(name, height = 1)
            for (p in Part.entries) {
                val shy = p in setOf(Part.Wings, Part.Extra, Part.Head, Part.Cheeks)
                val option = if (shy && r.nextInt(5) < 3) 0 else r.nextInt(p.options.size)
                d = d.with(p, option)
            }
            if (d.pick(Part.Eyes) == 6) d = d.with(Part.Eyes, 0)
            if (d.pick(Part.Mouth) == 5) d = d.with(Part.Mouth, 0)
            if (d.pick(Part.Hair) == 0) d = d.with(Part.Hair, 1 + r.nextInt(Part.Hair.options.size - 1))
            if (d.pick(Part.Wings) != 0) d = d.with(Part.Extra, 0)
            return d.copy(
                colors = mapOf(
                    Part.Body to (skins.take(7).random(r) to 0), Part.Eyes to (eye to palette.random(r)), Part.Cheeks to (0xFF7F8E to 0),
                    Part.Hair to (hair to tip), Part.Ears to (hair to tip), Part.Tail to (hair to tip), Part.Head to (accent to main),
                    Part.Top to (main to accent), Part.Legs to (palette.random(r) to accent), Part.Shoes to (palette.random(r) to accent),
                    Part.Wings to (palette.random(r) to accent), Part.Extra to (accent to main)
                )
            )
        }
    }
}
