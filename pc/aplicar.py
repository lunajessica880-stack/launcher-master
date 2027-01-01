"""Convierte HMCL (el commit de ORIGEN) en Launcher Master para PC. Uso: aplicar.py <carpeta de HMCL>"""
import glob, os, re, shutil, sys
H, AQUI = sys.argv[1], os.path.dirname(os.path.abspath(__file__))
J = H + "/HMCL/src/main/java/org/jackhuang/hmcl/"; R = H + "/HMCL/src/main/resources/assets/"
def lee(f): return open(f, encoding="utf8", newline="").read().replace("\r\n", "\n")
def escribe(f, s): open(f, "w", encoding="utf8", newline="\n").write(s)
def cambia(f, *pares):
    s = lee(f)
    for a, b in pares:
        assert s.count(a) == 1, (f, s.count(a), a)
        s = s.replace(a, b)
    escribe(f, s)

# Nombre propio, y carpetas aparte para no mezclarse con un HMCL instalado
cambia(J + "Metadata.java",
    ('NAME = "HMCL"', 'NAME = "Launcher Master"'), ('FULL_NAME = "Hello Minecraft! Launcher"', 'FULL_NAME = "Launcher Master"'),
    ('REPOSITORY_URL = "https://github.com/HMCL-dev/HMCL"', 'REPOSITORY_URL = "https://github.com/lunajessica880-stack/launcher-master"'),
    ('MANUAL_UPDATE_URL = "https://github.com/HMCL-dev/HMCL/releases"', 'MANUAL_UPDATE_URL = REPOSITORY_URL + "/releases"'),
    ('Path.of(xdgData, "hmcl")', 'Path.of(xdgData, "launcher-master")'), ('"share", "hmcl")', '"share", "launcher-master")'),
    ('getWorkingDirectory("hmcl")', 'getWorkingDirectory("launcher-master")'), ('resolve(".hmcl")', 'resolve(".launcher-master")'))
# Nunca busca las actualizaciones de HMCL: lo cambiarían por el otro programa
cambia(J + "upgrade/UpdateChecker.java", ("requestCheckUpdate(UpdateChannel channel, boolean preview) {\n", 'requestCheckUpdate(UpdateChannel channel, boolean preview) {\n        if (Metadata.NAME.startsWith("Launcher Master"))\n            return;\n\n'))
cambia(J + "ui/Controllers.java", ('i18n("launcher.title.unofficial", Metadata.VERSION)', 'Metadata.FULL_NAME + " " + Metadata.VERSION'))
# El aviso de autoría de HMCL se queda: lo pide su licencia
cambia(J + "ui/main/AboutPage.java", ('setTitle("Hello Minecraft! Launcher")', 'setTitle(Metadata.NAME)'), ("launcher.setSubtitle(Metadata.VERSION);", 'launcher.setSubtitle(Metadata.VERSION + " · " + i18n("master.based"));'))
cambia(J + "theme/BuiltinBackground.java", ('"2021-08-26", "#3F6AA2"', '"2021-08-26", "#7C3AED"'), ('"2016-02-25", "#354264"', '"2016-02-25", "#2FA8A0"'), ('"2015-06-22", "#FBC578"', '"2015-06-22", "#FF8A66"'))

# Rendimiento
cambia(J + "game/HMCLGameInstance.java", ("        QuickPlayOption quickPlayOption = vs.getQuickPlayOption();", """        if (!noJVMOptions && !vs.getInheritable(GameSettings::noOptimizingJVMOptionsProperty)) {
            List<String> own = StringUtils.tokenize(vs.getInheritable(GameSettings::jvmOptionsProperty));
            List<String> all = new java.util.ArrayList<>(own);
            all.addAll(org.jackhuang.hmcl.master.Rendimiento.opcionesJava(org.jackhuang.hmcl.master.MiEquipo.ajuste(), own));
            builder.setOverrideJavaArguments(all);
        }

        QuickPlayOption quickPlayOption = vs.getQuickPlayOption();"""))
cambia(J + "game/HMCLGameLauncher.java",
    ('        if (lang.isEmpty())\n            return;\n', ''),
    ('Files.writeString(optionsFile, String.format("lang:%s\\n", lang));', '''StringBuilder text = new StringBuilder();
            if (!lang.isEmpty())
                text.append("lang:").append(lang).append('\\n');
            org.jackhuang.hmcl.master.Rendimiento.opcionesJuego(org.jackhuang.hmcl.master.MiEquipo.ajuste().nivel())
                    .forEach((name, value) -> text.append(name).append(':').append(value).append('\\n'));
            Files.writeString(optionsFile, text.toString());'''),
    ('case "es" -> "es_ES";', 'case "es" -> "MX".equals(region) && gameVersion.compareTo("1.6") >= 0 ? "es_MX" : "es_ES";'))
cambia(J + "ui/main/LauncherSettingsPage.java",
    ("    public LauncherSettingsPage() {\n", "    private final TabItem<org.jackhuang.hmcl.master.PaginaRendimiento> performanceTab;\n\n    public LauncherSettingsPage() {\n        performanceTab = new TabItem<>(org.jackhuang.hmcl.master.PaginaRendimiento::new);\n"),
    ("                gameTab,\n", "                gameTab,\n                performanceTab,\n"),
    ("                .addNavigationDrawerTab(tabController, javaManagementTab", '                .addNavigationDrawerTab(tabController, performanceTab, i18n("master.title"), SVG.ROCKET_LAUNCH)\n                .addNavigationDrawerTab(tabController, javaManagementTab'))
os.makedirs(J + "master", exist_ok=True)
for f in glob.glob(AQUI + "/java/*.java"): shutil.copy(f, J + "master")
T = H + "/HMCL/src/test/java/org/jackhuang/hmcl/master"; os.makedirs(T, exist_ok=True); shutil.copy(AQUI + "/prueba/RendimientoTest.java", T)

for f in glob.glob(AQUI + "/img/icon*"): shutil.copy(f, R + "img/")
for f in glob.glob(AQUI + "/img/20*.jpg"):
    d = R + "img/wallpapers/" + os.path.basename(f); assert os.path.exists(d), d; shutil.copy(f, d)

X = {
 "based": ("based on Hello Minecraft! Launcher (HMCL)", "basado en Hello Minecraft! Launcher (HMCL)"),
 "title": ("Performance", "Rendimiento"), "mine": ("My computer", "Mi computadora"),
 "pc": ("%d cores and %d threads", "%d núcleos y %d hilos"),
 "gpu.own": ("%s GB of memory · dedicated graphics card", "%s GB de memoria · gráfica dedicada"),
 "gpu.shared": ("%s GB of memory · graphics built into the processor", "%s GB de memoria · gráfica integrada en el procesador"),
 "profile": ("Profile", "Perfil"), "profile.subtitle": ("Choose the one that looks like your computer", "Escoge el que se parece a tu computadora"),
 "profile.auto": ("Automatic (recommended)", "Automático (recomendado)"), "profile.cores": ("%d cores · %d threads", "%d núcleos · %d hilos"), "profile.more": ("6 cores or more", "6 núcleos o más"),
 "result": ("How the game will be", "Así queda el juego"), "result.text": ("%3$s: view distance of %1$s chunks, up to %2$s FPS", "%3$s: se ven %1$s chunks de distancia, hasta %2$s FPS"),
 "level.MUY_LIGERO": ("Very light", "Muy ligero"), "level.LIGERO": ("Light", "Ligero"), "level.NORMAL": ("Normal", "Normal"), "level.ALTO": ("High", "Alto"),
 "apply": ("Apply to the versions I already have", "Poner en las versiones que ya tengo"),
 "apply.subtitle": ("Changes only the video settings and keeps a copy of the old ones. Close the game first.", "Solo cambia los ajustes de video y guarda una copia de los anteriores. Cierra el juego antes."),
 "apply.done": ("Done in %d versions.", "Listo en %d versiones."), "apply.none": ("There are no versions with saved settings yet. New ones get it by themselves.", "Todavía no hay versiones con ajustes guardados. Las nuevas lo reciben solas."),
}
PROPIAS = dict(l.split("=", 1) for l in lee(AQUI + "/es.txt").split("\n") if "=" in l)
# En inglés solo cambian los dos avisos que mandaban a descargar HMCL
AVISOS = {"account.methods.microsoft.snapshot": "Microsoft sign-in is not enabled yet in this version of Launcher Master.", "account.methods.microsoft.snapshot.tooltip": "Microsoft sign-in is not enabled yet in this version of Launcher Master.", "unofficial.hint": "Launcher Master is an independent launcher, not made by Mojang or Microsoft."}
for f, i in (("I18N.properties", 0), ("I18N_es.properties", 1)):
    p = R + "lang/" + f
    # El nombre cambia en los textos, pero no en la autoría, en los acuerdos ni en los enlaces
    lineas = [l if l.startswith(("about.", "contact", "help", "logwindow.help", "#")) or "http" in l else re.sub(r"(?<![\w./-])HMCL(?![\w/-]|\.\w)|Hello Minecraft! Launcher", "Launcher Master", l) for l in lee(p).split("\n")]
    mias = PROPIAS if i else AVISOS
    limpias, quitando = [], False
    for l in lineas:
        nueva = l.split("=", 1)[0].strip() in mias if not quitando else True
        quitando = nueva and l.endswith("\\")
        if not nueva: limpias.append(l)
    lineas = limpias + [f"{k}={v}" for k, v in mias.items()]
    escribe(p, "\n".join(lineas).rstrip("\n") + "\n" + "".join(f"master.{k}={v[i]}\n" for k, v in X.items()))
print("Launcher Master para PC: listo")
