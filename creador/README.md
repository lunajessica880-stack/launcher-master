# Creador de Modelos

App para Android que arma personajes con piezas y los guarda en un .zip para el mod Modelos Launcher Master.

- `core/` no usa nada de Android: arma los huesos, pinta la textura, dibuja la vista y escribe el archivo.
- El esqueleto y las animaciones de `resources/base` vienen de los modelos incluidos en Yes Steve Model con licencia CC0 (autores: 哥斯拉, 端木一动不动 y 甜粽子).
- Las piezas, los dibujos y los colores son propios.
- `Modelos listos` son los modelos de Yes Steve Model con licencia CC0 o CC BY-NC-SA 4.0, sin cambios y con sus autores. `ci/listos.py` los saca al compilar y deja fuera los que dicen "All Rights Reserved".
