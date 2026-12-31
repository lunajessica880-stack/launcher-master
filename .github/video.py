"""Graba en el emulador cómo poner mods en Launcher Master. Guarda los toques para marcarlos en el video."""
import glob, json, os, re, signal, subprocess, sys, time
sys.stdout.reconfigure(line_buffering=True)
class Fin(Exception): pass
def fin(*_): raise Fin("se acabó el tiempo")
signal.signal(signal.SIGALRM, fin); signal.alarm(27 * 60)
PKG = "com.launchermaster.app.debug"
os.makedirs("capturas", exist_ok=True)
def adb(*a, t=45):
    try: return subprocess.run(["adb", *a], capture_output=True, timeout=t).stdout
    except subprocess.TimeoutExpired: return b""
def sh(c, t=45): return adb("shell", c, t=t).decode("utf8", "replace")
seg = {"name": None, "t0": 0, "proc": None}; taps = []; n = [0]
def nodes():
    for _ in range(3):
        sh("uiautomator dump /sdcard/ui.xml"); x = sh("cat /sdcard/ui.xml")
        if "<node" in x: break
        time.sleep(1)
    out = []
    for m in re.finditer(r"<node [^>]*>", x):
        s = m.group(0); g = lambda k: (re.search(r'\b%s="([^"]*)"' % k, s) or [0, ""])[1]
        b = re.findall(r"\d+", g("bounds"))
        if len(b) == 4 and (g("text") or g("content-desc")): out.append((g("text") or g("content-desc"), *map(int, b)))
    return out
def look(name):
    n[0] += 1; f = f"capturas/{n[0]:02d}_{name}"
    open(f + ".png", "wb").write(adb("exec-out", "screencap", "-p"))
    ns = nodes(); open(f + ".txt", "w").write("\n".join(map(str, ns))); return ns
def touch(x, y):
    if seg["name"]: taps.append([seg["name"], round(time.time() - seg["t0"], 2), x, y])
    sh(f"input tap {x} {y}")
def find(pat, ns=None, last=False):
    r = [q for q in (ns or nodes()) if re.fullmatch(pat, q[0], re.I) and q[4] > q[2]]
    return (r[-1] if last else r[0]) if r else None
def tap(pat, wait=3, last=False, tries=3):
    for _ in range(tries):
        q = find(pat, last=last)
        if q:
            touch((q[1] + q[3]) // 2, (q[2] + q[4]) // 2); print("toque", q); time.sleep(wait); return True
        time.sleep(2)
    print("NO ENCONTRADO", pat); look("falta"); return False
def scroll(pat, x=1300, tries=14, up=False):
    for _ in range(tries):
        q = find(pat)
        if q and 90 < (q[2] + q[4]) // 2 < 1020: return True
        a, b = (400, 800) if up else (800, 400)
        sh(f"input swipe {x} {a} {x} {b} 500"); time.sleep(1.5)
    return False
def rec(name):
    seg.update(name=name, proc=subprocess.Popen(["adb", "shell", "screenrecord", "--bit-rate", "8000000", "--time-limit", "175", f"/sdcard/{name}.mp4"]), t0=time.time()); time.sleep(2)
def stop():
    time.sleep(2); sh("pkill -INT screenrecord"); time.sleep(4); name = seg["name"]; seg["name"] = None
    adb("pull", f"/sdcard/{name}.mp4", f"capturas/{name}.mp4")
    print("segmento", name, os.path.getsize(f"capturas/{name}.mp4") if os.path.exists(f"capturas/{name}.mp4") else "sin archivo")
try:
    print("idioma", sh("getprop persist.sys.locale; getprop ro.product.locale"))
    print(adb("install", "-r", "-g", glob.glob("/tmp/apk/*.apk")[0], t=400).decode())
    sh("settings put secure immersive_mode_confirmations confirmed; settings put global hide_error_dialogs 1"); time.sleep(40)
    sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(15)
    for i in range(45):
        ns = nodes()
        if find("Instalar una versión", ns): break
        q = next((q for w in ("Entendido", "Permitir", "Iniciar", "Empezar", "Comenzar", "Start", "Instalar", "Aceptar", "Confirmar", "Cerrar", "Esperar") if (q := find(w, ns))), None)
        if q: touch((q[1] + q[3]) // 2, (q[2] + q[4]) // 2)
        time.sleep(8)
    look("inicio")
    rec("a"); time.sleep(2)
    tap("Descargas", 6); look("descargas")
    print("version", scroll(r"1\.21\.11")); tap(r"1\.21\.11", 9); look("cargadores")
    print("fabric", scroll("Fabric")); tap("Fabric", 4); look("fabric")
    scroll(r"0\.\d+\.\d+"); tap(r"0\.\d+\.\d+", 4); look("fabric_elegido")
    scroll("Instalar", up=True); tap("Instalar", 5); look("instalando"); stop()
    for i in range(110):
        ns = nodes()
        if find("Instalación exitosa", ns): break
        q = next((q for w in ("Usar de cualquier forma", "Permitir") if (q := find(w, ns))), None)
        if q: touch((q[1] + q[3]) // 2, (q[2] + q[4]) // 2)
        if i % 12 == 0: look("espera")
        time.sleep(6)
    rec("b"); look("instalado"); tap("Confirmar|Listo|Cerrar|Entendido", 4)
    tap("Inicio|Menú principal", 5); look("inicio_con_version")
    scroll("Mods"); tap("Mods", 12); look("mods")
    tap("Sodium", 14); look("sodium")
    scroll(r"(Minecraft )?1\.21\.11.*"); tap(r"(Minecraft )?1\.21\.11.*", 5); look("sodium_version")
    tap(r"(Sodium|mc1\.21\.11).*", 5, last=True); look("sodium_archivo")
    tap("Instalar|Descargar", 12, last=True); look("sodium_bajando"); time.sleep(15); look("sodium_listo"); stop()
    rec("c"); tap("Inicio|Menú principal", 5); look("inicio_final")
    tap("Ajustes de la versión", 6); look("ajustes_version"); tap("Mods", 7); look("mods_version"); stop()
except BaseException as e:
    print("PARO", repr(e)); signal.alarm(0); look("paro")
    if seg["name"]: stop()
finally:
    json.dump(taps, open("capturas/toques.json", "w"))
