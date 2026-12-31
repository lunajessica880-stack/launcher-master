"""Abre Control en el emulador, prueba el ejemplo y guarda capturas."""
import glob, os, re, subprocess, sys, time
P = "com.launchermaster.control"; os.makedirs("capturas", exist_ok=True)
def adb(*a): return subprocess.run(["adb", *a], capture_output=True, timeout=120)
def shot(n): open(f"capturas/{n}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout)
def tree(): adb("shell", "uiautomator", "dump", "/sdcard/u.xml"); return adb("shell", "cat", "/sdcard/u.xml").stdout.decode("utf8", "replace")
def tap(w):
    m = re.search(r'text="%s"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(w), tree())
    if not m: print("no encontré", w, flush=True); return False
    a, b, c, d = map(int, m.groups()); adb("shell", "input", "tap", str((a+c)//2), str((b+d)//2)); time.sleep(3); return True
print(adb("install", "-r", glob.glob("/tmp/apk/*.apk")[0]).stdout.decode())
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1"); time.sleep(40)
adb("logcat", "-c"); adb("shell", "monkey", "-p", P, "-c", "android.intent.category.LAUNCHER", "1"); time.sleep(12)
if "responding" in tree(): tap("Wait")
shot("1_inicio")
ok = tap("Ver un ejemplo"); shot("2_ejemplo")
ok = ok and tap("Aprobar"); shot("3_confirmar"); ok = ok and tap("Sí, aprobar"); shot("4_aprobado"); ok = ok and "Por decidir (1)" in tree()
adb("shell", "input", "swipe", "500", "1800", "500", "300", "400"); time.sleep(2); shot("5_abajo"); 
for _ in range(3): adb("shell", "input", "swipe", "500", "1800", "500", "300", "300")
time.sleep(2); ok = ok and tap("Salir") and tap("Crear mi cuenta"); shot("6_crear"); tap("Regresar"); tap("Entrar"); shot("7_entrar")
log = adb("logcat", "-d", "-v", "brief").stdout.decode("utf8", "replace"); crash = [l for l in log.splitlines() if "E/AndroidRuntime" in l]
open("capturas/errores.txt", "w").write("\n".join(crash) or "sin cierres\n"); print("ejemplo:", ok, "| cierres:", len(crash))
if crash or not ok: sys.exit("La prueba falló")
