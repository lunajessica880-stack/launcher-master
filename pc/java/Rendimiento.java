// SPDX-License-Identifier: GPL-3.0-or-later
// Parte de Launcher Master para PC
package org.jackhuang.hmcl.master;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/// Ajusta Minecraft a los núcleos e hilos de la computadora.
public final class Rendimiento {
    private Rendimiento() {
    }

    /// Qué tan cargados van los gráficos del juego.
    public enum Nivel { MUY_LIGERO, LIGERO, NORMAL, ALTO }

    /// Perfiles que se pueden escoger. AUTOMATICO mira la computadora.
    public enum Perfil {
        AUTOMATICO(0, 0, null),
        N2_H2(2, 2, Nivel.MUY_LIGERO),
        N2_H4(2, 4, Nivel.MUY_LIGERO),
        N4_H4(4, 4, Nivel.LIGERO),
        N4_H8(4, 8, Nivel.NORMAL),
        N6_MAS(6, 12, Nivel.ALTO);

        public final int nucleos;
        public final int hilos;
        final Nivel nivel;

        Perfil(int nucleos, int hilos, Nivel nivel) {
            this.nucleos = nucleos;
            this.hilos = hilos;
            this.nivel = nivel;
        }
    }

    /// Lo que se sabe de la computadora.
    public record Equipo(int nucleos, int hilos, boolean graficaPropia, long memoriaMiB) {
    }

    /// Cómo queda el juego: hilos que se usan para los cálculos y nivel de gráficos.
    public record Ajuste(int hilos, Nivel nivel) {
    }

    public static Ajuste ajuste(Perfil perfil, Equipo equipo) {
        if (perfil != Perfil.AUTOMATICO)
            return new Ajuste(perfil.hilos, perfil.nivel);

        int nivel = equipo.hilos() <= 2 || equipo.nucleos() <= 2 ? 0 : equipo.hilos() <= 4 ? 1 : equipo.hilos() <= 8 ? 2 : 3;
        // La gráfica integrada y la poca memoria frenan más que el procesador
        if (!equipo.graficaPropia()) nivel--;
        if (equipo.memoriaMiB() > 0 && equipo.memoriaMiB() < 6 * 1024) nivel--;
        return new Ajuste(equipo.hilos(), Nivel.values()[Math.max(0, nivel)]);
    }

    /// Opciones de Java. Si la persona ya escogió su recolector de memoria, no se toca nada.
    public static List<String> opcionesJava(Ajuste ajuste, List<String> propias) {
        for (String opcion : propias)
            if (opcion.startsWith("-XX:+Use") && opcion.endsWith("GC") || opcion.startsWith("-XX:ParallelGCThreads") || opcion.startsWith("-XX:ConcGCThreads"))
                return List.of();

        if (ajuste.hilos() <= 2)
            return List.of("-XX:+UseSerialGC");
        if (ajuste.hilos() <= 4)
            return List.of("-XX:+UseG1GC", "-XX:ParallelGCThreads=2", "-XX:ConcGCThreads=1", "-XX:MaxGCPauseMillis=100");
        return List.of();
    }

    /// Ajustes de video de Minecraft. Las versiones viejas ignoran los que no conocen.
    public static Map<String, String> opcionesJuego(Nivel nivel) {
        Map<String, String> res = new LinkedHashMap<>();
        boolean ligero = nivel == Nivel.MUY_LIGERO || nivel == Nivel.LIGERO;
        int i = nivel.ordinal();
        res.put("renderDistance", new String[]{"5", "7", "10", "14"}[i]);
        res.put("simulationDistance", new String[]{"5", "5", "8", "10"}[i]);
        res.put("maxFps", new String[]{"60", "60", "120", "120"}[i]);
        res.put("graphicsMode", ligero ? "0" : "1");
        res.put("fancyGraphics", String.valueOf(!ligero));
        res.put("renderClouds", new String[]{"\"false\"", "\"fast\"", "\"fast\"", "\"true\""}[i]);
        res.put("particles", new String[]{"2", "1", "0", "0"}[i]);
        res.put("entityShadows", String.valueOf(!ligero));
        res.put("entityDistanceScaling", new String[]{"0.5", "0.75", "1.0", "1.0"}[i]);
        res.put("biomeBlendRadius", new String[]{"0", "1", "2", "2"}[i]);
        res.put("mipmapLevels", new String[]{"0", "2", "4", "4"}[i]);
        return res;
    }

    /// Cambia solo esas opciones y deja todo lo demás igual: idioma, teclas, sonido...
    public static List<String> mezclar(List<String> lineas, Map<String, String> nuevas) {
        Map<String, String> faltan = new LinkedHashMap<>(nuevas);
        List<String> res = new ArrayList<>();
        for (String linea : lineas) {
            int dos = linea.indexOf(':');
            String nombre = dos < 0 ? linea : linea.substring(0, dos);
            String valor = faltan.remove(nombre);
            res.add(valor == null ? linea : nombre + ":" + valor);
        }
        faltan.forEach((nombre, valor) -> res.add(nombre + ":" + valor));
        return res;
    }

    /// Pone los ajustes en un options.txt que ya existe y guarda el anterior al lado.
    ///
    /// @return false si esa versión todavía no tiene options.txt
    public static boolean ponerEn(Path opciones, Map<String, String> nuevas) throws IOException {
        if (!Files.isRegularFile(opciones))
            return false;
        List<String> antes = Files.readAllLines(opciones, StandardCharsets.UTF_8);
        Files.copy(opciones, opciones.resolveSibling("options.antes-de-launcher-master.txt"), StandardCopyOption.REPLACE_EXISTING);
        Path parte = opciones.resolveSibling("options.txt.parte");
        Files.write(parte, mezclar(antes, nuevas), StandardCharsets.UTF_8);
        Files.move(parte, opciones, StandardCopyOption.REPLACE_EXISTING);
        return true;
    }
}
