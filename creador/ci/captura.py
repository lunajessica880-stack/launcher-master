"""Abre el Creador en el emulador, arma un modelo y guarda capturas."""
import glob, os, re, subprocess, sys, time
P = "com.launchermaster.creador"; os.makedirs("capturas", exist_ok=True)
def adb(*a): return subprocess.run(["adb", *a], capture_output=True, timeout=120)
def shot(n): open(f"capturas/{n}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout)
def tree():
    # El modelo se mueve siempre, y a veces hay que pedir el árbol más de una vez
    for _ in range(4):
        adb("shell", "rm", "-f", "/sdcard/u.xml"); adb("shell", "uiautomator", "dump", "/sdcard/u.xml"); t = adb("shell", "cat", "/sdcard/u.xml").stdout.decode("utf8", "replace")
        if "<node" in t: return t
    return ""
def tap(w):
    m = re.search(r'text="%s"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(w), tree())
    if not m: print("no encontré", w, flush=True); return False
    a, b, c, d = map(int, m.groups()); adb("shell", "input", "tap", str((a+c)//2), str((b+d)//2)); time.sleep(2); return True
print(adb("install", "-r", glob.glob("/tmp/apk/*.apk")[0]).stdout.decode())
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1"); time.sleep(40)
adb("logcat", "-c"); adb("shell", "monkey", "-p", P, "-c", "android.intent.category.LAUNCHER", "1"); time.sleep(12)
if "responding" in tree(): tap("Wait")
shot("1_inicio")
ok = tap("Crear un modelo"); time.sleep(4); shot("2_editor")
ok = ok and tap("Largo"); adb("shell", "input", "swipe", "300", "500", "900", "500", "400"); time.sleep(2); shot("3_girado")
ok = ok and tap("Cuerpo"); time.sleep(1); shot("4_cuerpo"); ok = ok and tap("Caminar"); shot("5_caminar")
ok = ok and tap("Sorpréndeme"); time.sleep(2); shot("6_sorpresa"); ok = ok and tap("Usar"); shot("7_usar")
ok = ok and tap("Guardar archivo"); time.sleep(4); shot("8_guardar"); ok = ok and (tap("SAVE") or tap("Save")); time.sleep(3)
ok = ok and "Modelo guardado." in tree(); shot("9_guardado"); ok = ok and tap("Entendido")
ok = ok and tap("‹ Mis modelos"); time.sleep(3); shot("10_mis_modelos"); ok = ok and "Mi modelo" in tree()
ok = ok and tap("Modelos listos de Yes Steve Model"); time.sleep(4); shot("11_listos"); ok = ok and tap("Chico de chaleco"); shot("12_ficha"); ok = ok and tap("Guardar archivo"); time.sleep(4); ok = ok and (tap("SAVE") or tap("Save")); time.sleep(3); ok = ok and "quedó guardado" in tree(); shot("13_listo_guardado")
log = adb("logcat", "-d", "-v", "brief").stdout.decode("utf8", "replace"); crash = [l for l in log.splitlines() if "E/AndroidRuntime" in l]
open("capturas/errores.txt", "w").write("\n".join(crash) or "sin cierres\n"); print("recorrido:", ok, "| cierres:", len(crash))
if crash or not ok: sys.exit("La prueba falló")
