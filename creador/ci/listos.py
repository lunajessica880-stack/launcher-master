"""Hace un .zip por cada modelo incluido que se puede repartir, y el catálogo. Uso: listos.py <builtin> <salida>"""
import hashlib, json, pathlib, sys, zipfile
src, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]); out.mkdir(parents=True, exist_ok=True)
catalogo = []
for d in [src / "default", *sorted((src / "misc").glob("*/")), *sorted((src / "wine_fox").glob("*/"))]:
    if d.name == "4_default_controllers" or not (d / "ysm.json").exists(): continue
    info = json.loads((d / "ysm.json").read_text("utf8"))["metadata"]; licencia = info["license"]["type"]
    if not licencia.startswith("CC"): print("sin permiso:", d.name); continue
    f = out / f"{d.name}.zip"
    with zipfile.ZipFile(f, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for x in sorted(p for p in d.rglob("*") if p.is_file()): z.write(x, x.relative_to(d).as_posix())
    data = f.read_bytes()
    catalogo.append({"id": d.name, "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest(), "licencia": licencia, "autores": [a["name"] for a in info["authors"]]})
(out / "catalogo.json").write_text(json.dumps(catalogo, ensure_ascii=False, indent=1), "utf8"); print(len(catalogo), "modelos")
