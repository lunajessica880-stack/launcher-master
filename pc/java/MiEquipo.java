// SPDX-License-Identifier: GPL-3.0-or-later
// Parte de Launcher Master para PC
package org.jackhuang.hmcl.master;

import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.util.platform.SystemInfo;
import org.jackhuang.hmcl.util.platform.hardware.CentralProcessor;
import org.jackhuang.hmcl.util.platform.hardware.GraphicsCard;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.jackhuang.hmcl.util.logging.Logger.LOG;

/// Lee la computadora y recuerda el perfil escogido.
public final class MiEquipo {
    private MiEquipo() {
    }

    private static final Path ARCHIVO = Metadata.HMCL_USER_HOME.resolve("rendimiento.txt");

    public static Rendimiento.Equipo leer() {
        int hilos = Runtime.getRuntime().availableProcessors();
        int nucleos = hilos;
        int fisicos = 0;
        int logicos = 0;
        for (CentralProcessor procesador : SystemInfo.getCentralProcessors()) {
            CentralProcessor.Cores cores = procesador.getCores();
            if (cores != null) {
                fisicos += cores.physical();
                logicos += cores.logical();
            }
        }
        if (fisicos > 0) {
            nucleos = fisicos;
            hilos = logicos;
        }
        boolean propia = SystemInfo.getGraphicsCards().stream().anyMatch(it -> it.getType() == GraphicsCard.Type.DISCRETE);
        return new Rendimiento.Equipo(nucleos, hilos, propia, SystemInfo.getTotalMemorySize() / 1024 / 1024);
    }

    public static Rendimiento.Perfil perfil() {
        try {
            if (Files.isRegularFile(ARCHIVO))
                return Rendimiento.Perfil.valueOf(Files.readString(ARCHIVO).trim());
        } catch (IOException | IllegalArgumentException e) {
            LOG.warning("Could not read the performance profile", e);
        }
        return Rendimiento.Perfil.AUTOMATICO;
    }

    public static void guardar(Rendimiento.Perfil perfil) {
        try {
            Files.createDirectories(ARCHIVO.getParent());
            Files.writeString(ARCHIVO, perfil.name());
        } catch (IOException e) {
            LOG.warning("Could not save the performance profile", e);
        }
    }

    public static Rendimiento.Ajuste ajuste() {
        return Rendimiento.ajuste(perfil(), leer());
    }
}
