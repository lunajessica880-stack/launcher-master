#!/bin/bash
# Abre un servidor y un juego de verdad con el mod, como si fuera un celular, y guarda capturas.
cd "$1"; OUT="$2"; mkdir -p "$OUT"
export MOD_ANDROID_RUNTIME=/tmp/android TLM=false; mkdir -p $MOD_ANDROID_RUNTIME
B=common/src/main/resources/assets/yes_steve_model/builtin/misc
C=$PWD/fabric-26.4/run/config/yes_steve_model/custom; mkdir -p "$C/carpeta_prueba"
# Un modelo en carpeta y otro en zip, como los pondría una persona
cp -r $B/2_steve/. "$C/carpeta_prueba/"; (cd $B/1_alex && zip -qr "$C/zip_prueba.zip" .)
echo eula=true > fabric-26.4/run/eula.txt
printf 'online-mode=false\nwhite-list=false\nenforce-whitelist=false\nlevel-type=minecraft\\:flat\nspawn-protection=0\ndifficulty=peaceful\ngamemode=creative\nview-distance=4\n' > fabric-26.4/run/server.properties
(sleep 1500 | ./gradlew :fabric-26.4:runServer --args=nogui --console=plain > "$OUT/servidor.txt" 2>&1) &
for i in $(seq 1 120); do grep -q 'Done (' "$OUT/servidor.txt" && break; sleep 5; done
grep -E 'Loaded [0-9]+ models|Failed|ERROR' "$OUT/servidor.txt" | head
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1; Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 & sleep 3
printf 'lang:es_mx\npreferredGraphicsBackend:"opengl"\ntutorialStep:none\nonboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:4\nmaxFps:30\n' > fabric-26.4/run/options.txt
(./gradlew :fabric-26.4:runClient --args="--username Prueba --width 1280 --height 720 --quickPlayMultiplayer localhost:25565" --console=plain > "$OUT/juego.txt" 2>&1) &
for i in $(seq 1 100); do grep -q 'joined the game' "$OUT/servidor.txt" && break; sleep 5; done
sleep 45; import -window root "$OUT/1_mundo.png"
xdotool mousemove 640 200; xdotool key Escape; sleep 6; import -window root "$OUT/2_pausa.png"
xdotool mousemove 640 676 click 1; sleep 10; import -window root "$OUT/3_modelos.png"
xdotool mousemove 640 420 click 1; sleep 6; import -window root "$OUT/4_modelos.png"
if ls fabric-26.4/run/crash-reports/*.txt >/dev/null 2>&1; then cp fabric-26.4/run/crash-reports/*.txt "$OUT/"; echo "se cerró"; exit 1; fi
grep -q 'joined the game' "$OUT/servidor.txt" && grep -qE 'Loaded [0-9]+ models' "$OUT/servidor.txt"
