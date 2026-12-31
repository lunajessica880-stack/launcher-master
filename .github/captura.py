"""Abre Launcher Master en el emulador, recorre las pantallas y guarda capturas."""
import re, subprocess, sys, time, glob, os
PKG = "com.launchermaster.app.debug"
os.makedirs("capturas", exist_ok=True)
def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, timeout=120, **k)
def shot(name):
    open(f"capturas/{name}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout)
def tree():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml").stdout.decode("utf8", "replace")
def tap(*words):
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
adb("logcat", "-c")
adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
time.sleep(15); shot("0_bienvenida")
home = False
for i in range(30):
    xml = tree()
    if "Jugar ahora" in xml or "Instalar una versi" in xml: home = True; break
    tap("Aceptar", "Allow", "Permitir", "Cerrar", "Entendido", "Iniciar", "Comenzar", "Empezar", "Start", "Instalar", "Siguiente")
    time.sleep(6)
time.sleep(4); shot("1_inicio")
open("capturas/arbol.xml", "w").write(tree())
if home:
    if tap("Estudio de temas"):
        time.sleep(3); shot("2_estudio")
        tap("Lava"); time.sleep(3); shot("3_estudio_lava")
        tap("Cerrar"); time.sleep(2); shot("4_inicio_lava")
    for i, w in enumerate(["Versiones", "Descargas", "Cuentas", "Ajustes"]):
        ok = tap(w); time.sleep(5); shot(f"{5+i}_{w.lower()}"); print(w, ok)
        tap("Inicio"); time.sleep(3)
    tap("Cuentas"); time.sleep(4); tap("Añadir cuenta"); time.sleep(3); shot("a_cuentas_menu")
    tap("Sin conexión: solo tu nombre"); time.sleep(3); shot("b_sin_conexion")
    adb("shell", "input", "keyevent", "4"); time.sleep(2); tap("Cancelar"); time.sleep(2); tap("Inicio"); time.sleep(3)
    print("mods", tap("Mods")); time.sleep(20); shot("9_mods")
    x = tree(); open("capturas/mods.xml", "w").write(x)
    print("mods con error:", "Error al" in x, "| Sodium visible:", "Sodium" in x)
log = adb("logcat", "-d", "-v", "brief").stdout.decode("utf8", "replace")
crash = [l for l in log.splitlines() if "AndroidRuntime" in l or "FATAL" in l]
open("capturas/errores.txt", "w").write("\n".join(crash) or "sin cierres inesperados\n")
print("inicio:", home, "| cierres:", len(crash))
