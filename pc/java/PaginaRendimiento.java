// SPDX-License-Identifier: GPL-3.0-or-later
// Parte de Launcher Master para PC
package org.jackhuang.hmcl.master;

import javafx.geometry.Insets;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.game.HMCLGameInstance;
import org.jackhuang.hmcl.setting.GameDirectoryManager;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.construct.ComponentList;
import org.jackhuang.hmcl.ui.construct.LineButton;
import org.jackhuang.hmcl.ui.construct.LinePane;
import org.jackhuang.hmcl.ui.construct.LineSelectButton;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;
import static org.jackhuang.hmcl.util.logging.Logger.LOG;

/// Para escoger el perfil según los núcleos e hilos.
public final class PaginaRendimiento extends ScrollPane {
    private final Rendimiento.Equipo equipo = MiEquipo.leer();
    private final LinePane resumen = new LinePane();

    public PaginaRendimiento() {
        setFitToWidth(true);
        VBox raiz = new VBox(10);
        raiz.setPadding(new Insets(10));
        setContent(raiz);

        var pc = new LinePane();
        pc.setTitle(i18n("master.pc", equipo.nucleos(), equipo.hilos()));
        pc.setSubtitle(i18n(equipo.graficaPropia() ? "master.gpu.own" : "master.gpu.shared", "%.1f".formatted(equipo.memoriaMiB() / 1024.0)));
        ComponentList lista = new ComponentList();
        lista.getContent().add(pc);

        var escoger = new LineSelectButton<Rendimiento.Perfil>();
        escoger.setTitle(i18n("master.profile"));
        escoger.setSubtitle(i18n("master.profile.subtitle"));
        escoger.setNullSafeConverter(it -> it == Rendimiento.Perfil.AUTOMATICO ? i18n("master.profile.auto")
                : it == Rendimiento.Perfil.N6_MAS ? i18n("master.profile.more") : i18n("master.profile.cores", it.nucleos, it.hilos));
        escoger.setItems(List.of(Rendimiento.Perfil.values()));
        escoger.setValue(MiEquipo.perfil());
        escoger.valueProperty().addListener((a, b, nuevo) -> {
            MiEquipo.guardar(nuevo);
            contar(nuevo);
        });
        resumen.setTitle(i18n("master.result"));
        contar(escoger.getValue());

        var poner = new LineButton();
        poner.setTitle(i18n("master.apply"));
        poner.setSubtitle(i18n("master.apply.subtitle"));
        poner.setTrailingIcon(SVG.ROCKET_LAUNCH);
        poner.setOnAction(e -> ponerEnTodas());

        ComponentList ajustes = new ComponentList();
        ajustes.getContent().addAll(escoger, resumen, poner);
        raiz.getChildren().addAll(ComponentList.createComponentListTitle(i18n("master.mine")), lista,
                ComponentList.createComponentListTitle(i18n("master.title")), ajustes);
    }

    private void contar(Rendimiento.Perfil perfil) {
        Rendimiento.Ajuste ajuste = Rendimiento.ajuste(perfil, equipo);
        Map<String, String> juego = Rendimiento.opcionesJuego(ajuste.nivel());
        resumen.setSubtitle(i18n("master.result.text", juego.get("renderDistance"), juego.get("maxFps"), i18n("master.level." + ajuste.nivel().name())));
    }

    private void ponerEnTodas() {
        Map<String, String> juego = Rendimiento.opcionesJuego(MiEquipo.ajuste().nivel());
        int puestas = 0;
        for (HMCLGameInstance version : GameDirectoryManager.getSelectedRepository().getDisplayInstances().toList()) {
            try {
                if (Rendimiento.ponerEn(version.getRunDirectory().resolve("options.txt"), juego))
                    puestas++;
            } catch (IOException e) {
                LOG.warning("Could not change the options of " + version.getId(), e);
            }
        }
        Controllers.dialog(puestas == 0 ? i18n("master.apply.none") : i18n("master.apply.done", puestas), i18n("master.title"));
    }
}
