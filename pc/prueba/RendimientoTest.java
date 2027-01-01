package org.jackhuang.hmcl.master;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.jackhuang.hmcl.master.Rendimiento.*;
import static org.junit.jupiter.api.Assertions.*;

public class RendimientoTest {
    @Test
    public void miraLaComputadora() {
        assertEquals(new Ajuste(4, Nivel.MUY_LIGERO), ajuste(Perfil.AUTOMATICO, new Equipo(4, 4, false, 8192)));
        assertEquals(new Ajuste(2, Nivel.MUY_LIGERO), ajuste(Perfil.AUTOMATICO, new Equipo(2, 2, false, 4096)));
        assertEquals(new Ajuste(8, Nivel.NORMAL), ajuste(Perfil.AUTOMATICO, new Equipo(4, 8, true, 16384)));
        assertEquals(new Ajuste(16, Nivel.ALTO), ajuste(Perfil.AUTOMATICO, new Equipo(8, 16, true, 32768)));
        assertEquals(new Ajuste(4, Nivel.LIGERO), ajuste(Perfil.N4_H4, new Equipo(8, 16, true, 32768)));
    }

    @Test
    public void respetaLoQueLaPersonaPuso() {
        assertEquals(List.of("-XX:+UseSerialGC"), opcionesJava(new Ajuste(2, Nivel.LIGERO), List.of("-Xmx2G")));
        assertEquals(List.of(), opcionesJava(new Ajuste(2, Nivel.LIGERO), List.of("-XX:+UseZGC")));
        assertEquals(List.of(), opcionesJava(new Ajuste(12, Nivel.ALTO), List.of()));
    }

    @Test
    public void cambiaSoloLoSuyoYGuardaElAnterior(@TempDir Path carpeta) throws Exception {
        Path opciones = carpeta.resolve("options.txt");
        assertFalse(ponerEn(opciones, opcionesJuego(Nivel.LIGERO)));
        Files.writeString(opciones, "lang:es_mx\nrenderDistance:16\nkey_key.jump:key.keyboard.space\n");
        assertTrue(ponerEn(opciones, opcionesJuego(Nivel.LIGERO)));
        List<String> ahora = Files.readAllLines(opciones);
        assertTrue(ahora.containsAll(List.of("lang:es_mx", "renderDistance:7", "key_key.jump:key.keyboard.space", "particles:1")));
        assertEquals(1, ahora.stream().filter(it -> it.startsWith("renderDistance:")).count());
        assertTrue(Files.readString(carpeta.resolve("options.antes-de-launcher-master.txt")).contains("renderDistance:16"));
    }
}
