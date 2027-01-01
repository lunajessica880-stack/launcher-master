"""Abre el programa ya armado en Windows de verdad y guarda capturas."""
import os, subprocess, sys, time
import pyautogui as g
exe, fotos = sys.argv[1], sys.argv[2]
os.makedirs(fotos, exist_ok=True); g.FAILSAFE = False
n = 0
def foto(nombre):
    global n; n += 1; g.screenshot(f"{fotos}/{n}_{nombre}.png")
def ventana():
    v = [w for w in g.getAllWindows() if "Launcher Master" in w.title and w.width > 300 and "xplorer" not in w.title]
    return v[0] if v else None
AQUI = os.path.dirname(os.path.abspath(__file__))
def vuelta(pasos):
    """Abre el programa, hace los toques de la lista y lo cierra"""
    p = subprocess.Popen([exe], cwd=os.path.dirname(exe))
    for _ in range(60):
        time.sleep(2)
        if ventana(): break
    time.sleep(12); foto("inicio")
    v = ventana()
    if not v: sys.exit("No abrió la ventana")
    print("ventana", v.title, v.left, v.top, v.width, v.height)
    for linea in open(os.path.join(AQUI, pasos), encoding="utf8"):
        if linea.strip() and linea[0] != "#":
            x, y, nombre = linea.split()
            g.click(v.left + int(v.width * float(x)), v.top + int(v.height * float(y))); time.sleep(4); foto(nombre)
    if not ventana(): sys.exit("El programa se cerró solo")
    ventana().close(); time.sleep(6)
vuelta("pasos.txt"); vuelta("pasos2.txt")
guardado = os.path.join(os.environ["APPDATA"], ".launcher-master", "rendimiento.txt")
print("perfil guardado:", open(guardado).read() if os.path.exists(guardado) else None)
if not os.path.exists(guardado) or open(guardado).read() != "N4_H4": sys.exit("No se guardó el perfil de 4 núcleos")
