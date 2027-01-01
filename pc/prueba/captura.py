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
subprocess.Popen([exe], cwd=os.path.dirname(exe))
for _ in range(60):
    time.sleep(2)
    if ventana(): break
time.sleep(12); foto("inicio")
v = ventana()
if not v: sys.exit("No abrió la ventana")
print("ventana", v.title, v.left, v.top, v.width, v.height)
def toca(x, y, nombre, espera=4):
    """x, y: parte de la ventana, de 0 a 1"""
    g.click(v.left + int(v.width * x), v.top + int(v.height * y)); time.sleep(espera); foto(nombre)
for linea in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "pasos.txt"), encoding="utf8"):
    if linea.strip() and linea[0] != "#":
        x, y, nombre = linea.split(); toca(float(x), float(y), nombre)
if not ventana(): sys.exit("El programa se cerró solo")
