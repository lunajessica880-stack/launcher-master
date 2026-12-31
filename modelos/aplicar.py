"""Pone los cambios de Launcher Master sobre el código de ModernYSM. Uso: aplicar.py <carpeta>"""
import json, pathlib, re, shutil, sys

root = pathlib.Path(sys.argv[1]); here = pathlib.Path(__file__).parent
base = root / "common/src/main/java/com/elfmcys/yesstevemodel"
assets = root / "common/src/main/resources"

def sub(path, old, new):
    text = path.read_bytes().decode(); crlf = "\r\n" in text; text = text.replace("\r\n", "\n")
    assert text.count(old) == 1, (str(path), old, text.count(old))
    text = text.replace(old, new); path.write_bytes((text.replace("\n", "\r\n") if crlf else text).encode())

# Los launchers de Android ponen MOD_ANDROID_RUNTIME. Antes solo se leía al cargar la parte nativa, que ya no existe
sub(base / "NativeLibLoader.java", "        return isAndroid;", '        return isAndroid || !StringUtil.isNullOrEmpty(System.getenv("MOD_ANDROID_RUNTIME"));')
sub(base / "client/gui/OpenModelFolderScreen.java",
    '        addRenderableWidget(Button.builder(Component.translatable("gui.yes_steve_model.open_model_folder.open"), button -> {',
    '        if (!PauseScreenButtonBuilder.isAndroid()) addRenderableWidget(Button.builder(Component.translatable("gui.yes_steve_model.open_model_folder.open"), button -> {')
sub(base / "model/ServerModelManager.java", 'if (file.getFileName().toString().endsWith(".ysm"))', 'if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ysm"))')

lang = assets / "assets/yes_steve_model/lang"
load = lambda name: json.loads((lang / name).read_text("utf8"))
english, spanish = load("en_us.json"), load("es_es.json") | json.loads((here / "es_extra.json").read_text("utf8"))
missing = [k for k in english if k not in spanish]
assert not missing, missing
holes = lambda t: sorted(re.findall(r"%(?:\d\$)?[sd]|\{\d\}", t))
wrong = [k for k in english if holes(english[k]) != holes(spanish[k])]
assert not wrong, [(k, english[k], spanish[k]) for k in wrong]
for name in ("es_es.json", "es_mx.json"):
    (lang / name).write_text(json.dumps(spanish, ensure_ascii=False, indent=2) + "\n", "utf8")

sub(root / "gradle.properties", "mod_version=2.6.6.6\n", "mod_version=2.6.6.6+launchermaster.1\n")
meta = root / "fabric-26.4/src/main/resources/fabric.mod.json"
info = json.loads(meta.read_text("utf8"))
info["name"] = "Modelos Launcher Master"
info["description"] = "Versión modificada y no oficial de ModernYSM (OpenYSM / Yes Steve Model) para Launcher Master."
info["authors"] = ["OpenYSM", "ModernYSM", "Yes Steve Model"]
info["contributors"] = ["Launcher Master"]
info["contact"] = {"sources": "https://github.com/lunajessica880-stack/launcher-master/tree/main/modelos"}
meta.write_text(json.dumps(info, ensure_ascii=False, indent=2) + "\n", "utf8")
target = assets / "META-INF/modelos-launcher-master"; target.mkdir(parents=True, exist_ok=True)
shutil.copy(root / "LICENSE", target / "LICENSE"); shutil.copy(here / "README.md", target / "README.md")
print("cambios puestos;", len(spanish), "textos en español")
