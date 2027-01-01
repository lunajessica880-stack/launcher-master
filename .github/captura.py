"""Abre Launcher Master en el emulador, recorre las pantallas y guarda capturas."""
import re, subprocess, sys, time, glob, os, functools
print = functools.partial(print, flush=True)
PKG = "com.launchermaster.app.debug"
os.makedirs("capturas", exist_ok=True)
def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, timeout=120, **k)
def shot(name):
    open(f"capturas/{name}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout)
def tree():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml").stdout.decode("utf8", "replace")
EN = {"Estudio de temas": "Theme studio", "Cerrar": "Close", "Versiones": "Versions", "Descargas": "Downloads", "Cuentas": "Accounts",
      "Ajustes": "Settings", "Inicio": "Home", "Añadir cuenta": "Add Account", "Sin conexión: solo tu nombre": "Offline: just your player name",
      "Cancelar": "Cancel", "Aceptar": "OK", "Instalar": "Install", "Entendido": "Got it", "Asistente": "Assistant", "Arranque del juego": "Game launch", "Mi teléfono": "My phone", "Guíame para poner mods": "Guide me to add mods", "Llévame": "Take me there", "Poner mods automático": "Add mods automatically", "Hazlo tú": "Do it for me", "Modelos de personaje": "Character models", "Ponlo por mí": "Set it up for me", "Ponlo en mi juego": "Add to my game", "Buscar más modelos en internet": "Find more models online", "Personajes": "Characters", "Crear tema": "Create theme", "Analizar mi control": "Check my controller", "Revisar las palancas en reposo": "Check the sticks at rest", "Animación de entrada": "Loading screen", "Ver cómo queda": "See how it looks", "Mis modelos": "My models", "Poner el mod": "Get the mod", "Pase": "Pass", "Terror": "Horror", "Mi cuenta": "My account", "Crear cuenta": "Create account", "Cerrar la guía": "Close guide"}
def tap(*words):
    words = [x for w in words for x in (w, EN.get(w)) if x]
    xml = tree()
    for w in words:
        m = re.search(r'(?:text|content-desc)="%s"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(w), xml, re.I)
        if m:
            a, b, c, d = map(int, m.groups())
            adb("shell", "input", "tap", str((a + c) // 2), str((b + d) // 2)); return True
    return False
apk = glob.glob("/tmp/apk/*.apk")[0]
print(adb("install", "-r", "-g", apk).stdout.decode())
adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "es-MX")
adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
time.sleep(40)
adb("logcat", "-c")
adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
time.sleep(15); shot("0_bienvenida")
home = False; vacios = 0
for i in range(45):
    xml = tree()
    if any(x in xml for x in ("Opciones", "Options")): home = True; break
    # A veces el emulador deja de dar los textos de la pantalla aunque la app siga bien: se vuelve a abrir
    vacios = 0 if re.search(r'(text|content-desc)="[^"]', xml) else vacios + 1
    if vacios == 4:
        vacios = 0; print("sin textos, se abre otra vez"); adb("shell", "am", "force-stop", PKG); time.sleep(3)
        adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1"); time.sleep(15); continue
    # Si al terminar de instalar se tocó un botón de la pantalla nueva, se regresa al inicio
    if 'content-desc="Home"' in xml or 'content-desc="Inicio"' in xml: tap("Inicio"); time.sleep(6); continue
    tap("Aceptar", "Allow", "Permitir", "Cerrar", "Entendido", "Iniciar", "Comenzar", "Empezar", "Start", "Instalar", "Siguiente", "Retry", "Reintentar", "Wait")
    time.sleep(8); shot(f"paso_{i:02d}") if i % 5 == 0 else None
time.sleep(4); shot("1_inicio")
for n in "bc": adb("shell", "input", "swipe", "1300", "800", "1300", "300", "600"); time.sleep(2); shot("1_inicio_" + n)
for _ in range(3): adb("shell", "input", "swipe", "1300", "300", "1300", "850", "400"); time.sleep(1)
open("capturas/arbol.xml", "w").write(tree())
def baja(n=1):
    for _ in range(n): adb("shell", "input", "swipe", "1300", "800", "1300", "350", "500"); time.sleep(1)
def busca(w):
    for _ in range(5):
        if tap(w): return True
        baja()
    return False
def galeria():
    if not busca("Terror"): print("galeria", False); return
    time.sleep(3); baja(); time.sleep(2); shot("t_galeria")
    print("tema", tap("Luna de Sangre")); time.sleep(4); shot("t_tema_puesto")
    for _ in range(4): adb("shell", "input", "swipe", "1300", "300", "1300", "850", "400"); time.sleep(1)
    shot("t_inicio_tema")
    print("cuenta", tap("Mi cuenta")); time.sleep(4); shot("u_cuenta")
    print("crear", tap("Crear cuenta")); time.sleep(3); shot("u_cuenta_crear"); tap("Usuario", "Username"); time.sleep(4); shot("u_cuenta_teclado"); adb("shell", "input", "keyevent", "4"); time.sleep(2); tap("Cerrar"); time.sleep(2)
entrada_vista = False
def entrada():
    global entrada_vista
    tap("Asistente"); time.sleep(3); print("entrada", tap("Animación de entrada")); time.sleep(4); shot("3_entrada_menu")
    for n in "bc": adb("shell", "input", "swipe", "1200", "800", "1200", "300", "500"); time.sleep(2); shot("3_entrada_menu_" + n)
    entrada_vista = tap("Ver cómo queda"); print("ver entrada", entrada_vista); time.sleep(5); shot("3_entrada_prueba"); time.sleep(3); shot("3_entrada_prueba_b")
    adb("shell", "input", "keyevent", "4"); time.sleep(3); tap("Cerrar"); time.sleep(3); tap("Cerrar"); time.sleep(2)
control_visto = False
def mando():
    """Conecta un control simulado: cruceta y gatillos solo como botones, igual que muchos genéricos"""
    global control_visto
    import json
    teclas = [304, 305, 307, 308, 310, 311, 312, 313, 314, 315, 317, 318, 544, 545, 546, 547]
    ejes = [{"code": c, "info": {"value": 0, "minimum": -32768, "maximum": 32767, "fuzz": 0, "flat": 128, "resolution": 0}} for c in (0, 1, 2, 5)]
    pad = subprocess.Popen(["adb", "shell", "uinput", "-"], stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    def manda(**k): pad.stdin.write((json.dumps({"id": 1, **k}) + "\n").encode()); pad.stdin.flush()
    try:
        manda(command="register", name="Control de prueba", vid=0x1234, pid=0x5678, bus="usb",
              configuration=[{"type": 100, "data": [1, 3]}, {"type": 101, "data": teclas}, {"type": 103, "data": [0, 1, 2, 5]}], abs_info=ejes)
        time.sleep(6)
        print("cruceta en Android:", subprocess.run(["adb", "shell", "grep -E '54[4-7]' /system/usr/keylayout/Generic.kl"], capture_output=True, text=True).stdout.split("\n"))
        tap("Asistente"); time.sleep(3); print("analizar", tap("Analizar mi control")); time.sleep(4); shot("4_control")
        for t in teclas: manda(command="inject", events=[1, t, 1, 0, 0, 0]); time.sleep(.3); manda(command="inject", events=[1, t, 0, 0, 0, 0]); time.sleep(.3)
        manda(command="inject", events=[3, 0, 30000, 3, 1, -16000, 3, 5, 32000, 1, 304, 1, 0, 0, 0]); time.sleep(2); shot("4_control_b")
        xml = tree(); control_visto = "Control de prueba" in xml and xml.count("✓") == 16 and re.search(r'text="9[0-3] , -(4[7-9]|5[01])"', xml) is not None and re.search(r'text="0 , 9[6-9]"', xml) is not None
        print("control", control_visto, "botones", xml.count("✓"), [t for t in re.findall(r'text="([^"]*✓)"', xml)], re.findall(r'text="(-?\d+ , -?\d+)"', xml))
        manda(command="inject", events=[3, 0, 0, 3, 1, 0, 3, 5, 0, 1, 304, 0, 0, 0, 0]); time.sleep(1)
        tap("Revisar las palancas en reposo"); time.sleep(5); shot("4_control_c")
    except Exception as e: print("control simulado:", e)
    finally:
        pad.kill(); salida = pad.stdout.read().decode(errors="replace")[:800]
        if salida.strip(): print("uinput:", salida)
    time.sleep(3); shot("4_control_d"); tap("Cerrar"); time.sleep(3); tap("Cerrar"); time.sleep(2)
if home:
    entrada(); mando(); galeria()
    if tap("Crear tema") or busca("Estudio de temas"):
        time.sleep(3); shot("2_estudio")
        tap("Lava"); time.sleep(3); shot("3_estudio_lava")
        for _ in range(3): adb("shell", "input", "swipe", "700", "750", "700", "350", "400"); time.sleep(1)
        shot("3_estudio_animaciones"); tap("Ataque especial", "Special attack"); time.sleep(1); shot("3_estudio_escena"); 
        tap("Espada", "Sword"); time.sleep(1); shot("3_estudio_espada")
        tap("Cerrar"); time.sleep(2); shot("4_inicio_lava")
    for i, w in enumerate(["Versiones", "Descargas", "Cuentas", "Ajustes"]):
        ok = tap(w); time.sleep(5); shot(f"{5+i}_{w.lower()}"); print(w, ok)
        tap("Inicio"); time.sleep(3)
    tap("Cuentas"); time.sleep(4); tap("Añadir cuenta"); time.sleep(3); shot("a_cuentas_menu")
    tap("Sin conexión: solo tu nombre"); time.sleep(3); shot("b_sin_conexion")
    adb("shell", "input", "keyevent", "4"); time.sleep(2); tap("Cancelar"); time.sleep(2); tap("Inicio"); time.sleep(3)
    print("asistente", tap("Asistente")); time.sleep(3)
    for n, w in [("c", "Arranque del juego"), ("d", "Mi teléfono")]:
        tap(w); time.sleep(4); shot(f"{n}_asistente")
    tap("Cerrar"); time.sleep(2); print("pase", tap("Pase")); time.sleep(8); shot("r_pase")
    adb("shell", "input", "swipe", "1900", "600", "700", "600", "500"); time.sleep(5); shot("s_pase_premios")
    tap("Cerrar"); time.sleep(2); tap("Asistente"); time.sleep(3)
    print("automatico", tap("Poner mods automático")); time.sleep(3); shot("g_auto")
    tap("Hazlo tú"); time.sleep(5); shot("h_auto_sin_version"); tap("Cerrar"); time.sleep(2); tap("Asistente"); time.sleep(3)
    print("guia", tap("Guíame para poner mods")); time.sleep(4); shot("e_guia")
    tap("Llévame"); time.sleep(8); shot("f_guia_llevame"); tap("Cerrar la guía"); time.sleep(2); tap("Inicio"); time.sleep(3)
    print("mods", busca("Mods")); time.sleep(20); shot("9_mods")
    x = tree(); open("capturas/mods.xml", "w").write(x)
    print("mods con error:", "Error al" in x or "Failed to" in x, "| Sodium visible:", "Sodium" in x)
# Recorrido completo del modo automático: Minecraft sin mods -> Fabric + Sodium
def has(*w):
    x = tree(); return any('"%s"' % y in x or y in x for y in w)
def automatico():
    tap("Cerrar"); tap("Inicio"); time.sleep(3); tap("Descargas"); time.sleep(8)
    for _ in range(12):
        if 'text="1.21.11"' in tree(): break
        adb("shell", "input", "swipe", "1300", "800", "1300", "450", "600"); time.sleep(2)
    print("1.21.11", tap("1.21.11")); time.sleep(10); shot("j_version")
    print("instalar", tap("Instalar"))
    listo = False
    fin_t = time.time() + 14 * 60
    for i in range(70):
        if time.time() > fin_t: break
        if has("Installation Successful", "Instalación exitosa", "successfully installed", "se ha instalado"): listo = True; break
        tap("Usar de cualquier forma", "Anyway", "Use Anyway", "Proceed Anyway", "Ignore", "Ignorar"); time.sleep(7)
        if i % 15 == 0: shot(f"k_instalando_{i:02d}")
    print("vanilla lista", listo); shot("l_vanilla"); tap("Confirm", "Confirmar", "Entendido"); time.sleep(3)
    tap("Inicio"); time.sleep(4); tap("Asistente"); time.sleep(3); tap("Poner mods automático"); time.sleep(3)
    tap("Which mods do you want? (optional)", "¿Qué mods quieres? (opcional)"); time.sleep(3)
    adb("shell", "input", "text", "Sodium"); time.sleep(5); shot("m_auto_escrito")
    print("empezar", tap("Hazlo tú")); time.sleep(12); shot("n_auto_trabajando")
    fin = False
    fin_t = time.time() + 12 * 60
    for i in range(70):
        if time.time() > fin_t: break
        if has("Version ready", "Versión lista", "I could not finish", "No pude terminar"): fin = True; break
        time.sleep(7)
    shot("o_auto_resultado"); print("automático terminó", fin); time.sleep(40); tap("Cerrar"); time.sleep(4); shot("p_inicio_final")
    print(adb("shell", "find /sdcard/Android/data/%s -path '*mods*' -name '*.jar'" % PKG).stdout.decode())
    tap("Asistente"); time.sleep(3); tap("Mods"); time.sleep(6); shot("q_revision_mods")
# El mod de modelos en un Minecraft que no está instalado: 26.1.1
mod_puesto = False; paquete = 0
def modelos():
    tap("Cerrar"); tap("Inicio"); time.sleep(3); tap("Asistente"); time.sleep(3); print("modelos", tap("Modelos de personaje")); time.sleep(10); shot("t_modelos")
    print("26.1.1", tap("26.1.1")); time.sleep(2); print("ponlo", tap("Ponlo por mí")); time.sleep(10); shot("u_modelos_trabajando")
    fin = False; fin_t = time.time() + 14 * 60
    while time.time() < fin_t and not fin: time.sleep(7); fin = has("Version ready", "Versión lista", "I could not finish", "No pude terminar")
    shot("v_modelos_resultado"); print("modelos terminó", fin)
    global mod_puesto
    jars = adb("shell", "find /sdcard/Android/data/%s -path '*26.1.1*mods*' -name '*.jar'" % PKG).stdout.decode(); print(jars)
    mod_puesto = "ModelosLauncherMaster" in jars and "fabric-api" in jars
    tap("Cerrar"); time.sleep(3); tap("Asistente"); time.sleep(3); tap("Modelos de personaje"); time.sleep(8)
    tap("Personajes"); time.sleep(4); shot("v2_personajes"); tap("Mis modelos"); time.sleep(4); shot("v3_mis_modelos")
    global paquete; paquete = adb("shell", "find /sdcard/Android/data/%s -path '*custom/launcher_master/*.zip'" % PKG).stdout.decode().count(".zip"); print("personajes puestos", paquete)
    print("página", tap("Buscar más modelos en internet")); time.sleep(25); shot("w_pagina_modelos")
    for _ in range(4):
        if tap("Uncategorized", "Uncategorized, (Directory)"): break
        adb("shell", "input", "swipe", "1200", "800", "1200", "450", "500"); time.sleep(2)
    time.sleep(15); m = None
    for _ in range(4):
        m = re.search(r'(?:text|content-desc)="([^"]+\.(?:ysm|zip)[^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tree())
        if m and int(m[5]) < 950: break
        adb("shell", "input", "swipe", "1200", "800", "1200", "450", "500"); time.sleep(2)
    if m: adb("shell", "input", "tap", str((int(m[2]) + int(m[4])) // 2), str((int(m[3]) + int(m[5])) // 2)); time.sleep(15)
    shot("x_modelo_escogido"); print("ponlo en mi juego", tap("Ponlo en mi juego")); time.sleep(25); shot("y_modelo_bajado")
    print("modelo bajado:", adb("shell", "find /sdcard/Android/data/%s -path '*yes_steve_model/custom/*' -type f" % PKG).stdout.decode("utf8", "replace")); tap("Cerrar"); time.sleep(3); tap("Cerrar")
try:
    if home: modelos()
    if home: automatico()
except Exception as e: print("PARO", repr(e))
log = adb("logcat", "-d", "-v", "brief").stdout.decode("utf8", "replace")
crash = [l for l in log.splitlines() if l.startswith("E/AndroidRuntime") or "ANR in " + PKG in l]
# El lector de pantalla de la prueba (uiautomator) a veces se cierra solo: esos no son cierres de la app
pid = lambda l: (re.search(r"\(\s*(\d+)\)", l) or [None, None])[1]
ajenos = {pid(l) for l in crash if "com.android.commands.uiautomator" in l}
crash = [l for l in crash if "ANR in " in l or pid(l) not in ajenos]
errs = [l for l in log.splitlines() if l.startswith("E/AppLog")][:200]
open("capturas/errores.txt", "w").write(("\n".join(crash) or "sin cierres inesperados") + "\n--- errores de la app\n" + "\n".join(errs) + "\n")
print("inicio:", home, "| cierres:", len(crash))
if not home or crash: sys.exit("La app no llegó al inicio o se cerró sola")
if not mod_puesto: sys.exit("El asistente no puso el mod de modelos")
if paquete != 12: sys.exit("Faltan personajes del paquete: %d de 12" % paquete)
if not entrada_vista: sys.exit("No se abrió el menú de la animación de entrada")
if not control_visto: sys.exit("La pantalla del control no respondió bien")
