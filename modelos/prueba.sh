#!/bin/bash
# Abre un servidor y un juego de verdad con el mod, como si fuera un celular, y guarda capturas.
# Uso: prueba.sh <carpeta> <salida> [proyecto] [opciones de gradle]
P="${3:-fabric-26.4}"; X="${4:-}"
AQUI="$(cd "$(dirname "$0")" && pwd)"; cd "$1"; OUT="$2"; mkdir -p "$OUT"
export MOD_ANDROID_RUNTIME=/tmp/android TLM=false; mkdir -p $MOD_ANDROID_RUNTIME
B=common/src/main/resources/assets/yes_steve_model/builtin/misc
C=$PWD/$P/run/config/yes_steve_model/custom; mkdir -p "$C/carpeta_prueba"
# Un modelo en carpeta y otro en zip, como los pondría una persona
cp -r $B/2_steve/. "$C/carpeta_prueba/"; (cd $B/1_alex && zip -qr "$C/zip_prueba.zip" .)
# Modelos hechos con el Creador
cp "$AQUI"/muestras/*.zip "$C/"
# El paquete de personajes que pone Launcher Master
cp -r "$AQUI/personajes" "$C/launcher_master"
echo eula=true > $P/run/eula.txt
printf 'online-mode=false\nwhite-list=false\nenforce-whitelist=false\nlevel-type=minecraft\\:flat\nspawn-protection=0\ndifficulty=peaceful\ngamemode=creative\nview-distance=4\n' > $P/run/server.properties
rm -f /tmp/ordenes; mkfifo /tmp/ordenes; exec 7<>/tmp/ordenes; di() { echo "$1" >&7; }
(bash ./gradlew :$P:runServer $X --args=nogui --console=plain < /tmp/ordenes > "$OUT/servidor.txt" 2>&1) &
for i in $(seq 1 120); do grep -q 'Done (' "$OUT/servidor.txt" && break; sleep 5; done
grep -E 'Loaded [0-9]+ models|Failed|ERROR' "$OUT/servidor.txt" | head
# OpenGL por EGL: así la ventana sí sale en la pantalla de prueba
export VK_DRIVER_FILES=/dev/null VK_ICD_FILENAMES=/dev/null SDL_VIDEODRIVER=x11 SDL_VIDEO_DRIVER=x11 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1; Xvfb :99 -screen 0 1280x720x24 +extension GLX >/dev/null 2>&1 & sleep 3; openbox >/dev/null 2>&1 & sleep 2
printf 'lang:es_mx\ntutorialStep:none\nonboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:4\nmaxFps:30\n' > $P/run/options.txt
grep -q 'Done (' "$OUT/servidor.txt" || { echo 'el servidor no abrió'; tail -5 "$OUT/servidor.txt"; exit 1; }
# Sin la variable CI, Loom usa esta pantalla y no una oculta
(env -u CI bash ./gradlew :$P:runClient $X --args="--username Prueba --width 1280 --height 720 --quickPlayMultiplayer localhost:25565" --console=plain > "$OUT/juego.txt" 2>&1) &
for i in $(seq 1 100); do grep -q 'joined the game' "$OUT/servidor.txt" && break; sleep 5; done
sleep 45; xwininfo -root -tree | head -20; glxinfo -B 2>&1 | head -5; W=$(xdotool search --name Minecraft | tail -1); echo "ventana: $W"; xdotool windowactivate --sync "$W"; xdotool windowfocus "$W"; xdotool getwindowname "$(xdotool getwindowfocus)"; F=$P/run/screenshots
# Captura la pantalla y también la foto del propio juego
foto() { import -window root "$OUT/$1.png"; rm -rf $F; xdotool key --delay 200 F2; sleep 5; cp $F/*.png "$OUT/$1_juego.png" 2>/dev/null; }
foto 1_mundo; xdotool key F5; sleep 1; xdotool key F5; sleep 2
for m in gato_neon zorro_de_nueve_colas dragon_guardian carpeta_prueba zip_prueba; do di "ysm model set Prueba $m -"; di "ysm model set Prueba $m.zip -"; sleep 12; foto "modelo_$m"; done
for m in ninja_de_sombra angel_del_cielo; do di "ysm model set Prueba \"launcher_master/$m\" -"; di "ysm model set Prueba \"launcher_master/$m.zip\" -"; sleep 12; foto "paquete_$m"; done
xdotool keydown Control_L keydown w; sleep 1.5; foto correr; xdotool keyup w keyup Control_L; sleep 2
# Los gestos salen con Z y el menú de personajes con Y, como en los botones del teléfono
for g in extra0 extra1 extra4; do di "ysm play Prueba $g"; sleep 0.8; import -window root "$OUT/gesto_$g.png"; sleep 2; done; di "ysm play Prueba stop"; sleep 1
xdotool key --delay 200 z; sleep 3; foto gestos; xdotool key Escape; sleep 2; xdotool key --delay 200 y; sleep 6; foto personajes; xdotool mousemove 448 496 click 1; sleep 1; xdotool mousemove 636 560 click 1; sleep 3; xdotool key --delay 200 y; sleep 6; foto personajes2; xdotool key Escape; sleep 2
xdotool key F5; xdotool key Escape; sleep 5; foto 2_pausa
xdotool mousemove 640 676 click 1; sleep 10; foto 3_modelos
di stop; sleep 8; pkill -f knot; 
if ls $P/run/crash-reports/*.txt >/dev/null 2>&1; then cp $P/run/crash-reports/*.txt "$OUT/"; echo "se cerró"; exit 1; fi
# Los cinco modelos tienen que haberse puesto de verdad (en 26.1 el nombre lleva .zip)
n=$(grep -cE "Set '[a-z_/]+(\.zip)?' models for player 'Prueba'" "$OUT/servidor.txt"); echo "modelos puestos: $n de 7"
grep -q 'joined the game' "$OUT/servidor.txt" && [ "$n" = 7 ]
