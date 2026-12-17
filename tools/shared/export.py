#!/usr/bin/env python3
"""Genera shared/ a partir de las fuentes de Android y valida que siga al día.

  python3 tools/shared/export.py          # reescribe catalog/, i18n/ y golden/
  python3 tools/shared/export.py --check  # falla si algo quedó desactualizado

Android es la fuente del catálogo y de los textos. Los umbrales viven en
shared/rules/rules.json (escrito a mano); las pruebas de oro generadas aquí
las ejecuta Android (SharedRulesTest) para que no diverjan de ExerciseRules.kt.
"""
import json
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "app/src/main"
SEED = SRC / "java/com/aligna/health/data/seed"
SHARED = ROOT / "shared"
LANGS = {"es": "values", "en": "values-en", "pt": "values-pt"}
STR = r'"((?:[^"\\]|\\.)*)"'


def unquote(literal):
    return json.loads('"' + literal + '"')


def android_text(raw):
    text = raw or ""
    if len(text) > 1 and text[0] == text[-1] == '"':
        text = text[1:-1]
    return re.sub(r"\\(.)", lambda m: {"n": "\n", "t": "\t"}.get(m[1], m[1]), text)


def strings():
    out = {}
    for lang, folder in LANGS.items():
        tree = ET.parse(SRC / "res" / folder / "strings.xml")
        out[lang] = {e.get("name"): android_text("".join(e.itertext())) for e in tree.getroot().findall("string")}
    keys = set(out["es"])
    for lang, table in out.items():
        assert set(table) == keys, f"claves distintas en {lang}: {sorted(set(table) ^ keys)}"
    return out


def block(source, start):
    """Texto desde `start` hasta el paréntesis que cierra el primero que abre."""
    begin = source.index(start)
    depth = 0
    for i in range(source.index("(", begin), len(source)):
        if source[i] == "(":
            depth += 1
        elif source[i] == ")":
            depth -= 1
            if depth == 0:
                return source[begin:i + 1]
    raise ValueError(start)


def catalog():
    seed = (SEED / "ExerciseSeed.kt").read_text()
    content = (SEED / "ExerciseContent.kt").read_text()
    entry = re.compile(
        r'e\(' + STR + r',\s*' + STR + r',\s*' + STR + r',\s*' + STR + r',\s*(\d+),\s*'
        + STR + r',\s*' + STR + r',\s*' + STR + r'\)')
    exercises = []
    for m in entry.finditer(seed):
        exercises.append({
            "id": unquote(m[1]), "mode": m[3], "zone": unquote(m[4]), "level": int(m[5]),
            "i18n": {"es": {"name": unquote(m[2]), "description": unquote(m[6]),
                            "keyPoints": unquote(m[7]).split("|"), "errors": unquote(m[8]).split("|")}},
        })
    for lang, name in (("en", "CONTENT_EN"), ("pt", "CONTENT_PT")):
        table = block(content, f"val {name}")
        rows = re.findall(r'"([a-z-]+)" to c\(((?:\s*' + STR.replace("(", "(?:", 1) + r'\s*,?)+)\)', table)
        parsed = {i: [unquote(s) for s in re.findall(STR, body)] for i, body in rows}
        for ex in exercises:
            v = parsed[ex["id"]]
            assert len(v) == 8, (lang, ex["id"], len(v))
            ex["i18n"][lang] = {"name": v[0], "description": v[1], "keyPoints": v[2:5], "errors": v[5:8]}
    zones = {}
    for lang, name in (("en", "ZONE_EN"), ("pt", "ZONE_PT")):
        for es, other in re.findall(STR + r" to " + STR, block(content, f"val {name}")):
            zones.setdefault(es, {"es": es})[lang] = other
    assert len(exercises) == 14, len(exercises)
    return {"version": 1, "zones": zones, "exercises": exercises}


# ---------- pruebas de oro ----------
# Coordenadas: x lateral, y hacia abajo, z profundidad. Las flexiones van en el
# plano y-z para que los ángulos no interfieran con el valgo (x).

def pose(lean=5, hip=160, knee=170, elbow=160, valgus=0.0, elevation=None,
         ankle=110, abduction=0, rotation=None, hidden=()):
    pts = [[0.0, 0.0, 0.0, 0.0] for _ in range(33)]  # x, y, z, visibility

    def put(i, x, y, z):
        pts[i] = [x, y, z, 1.0]

    def direction(deg):  # ángulo en el plano y-z, 0 = hacia arriba
        r = math.radians(deg)
        return (-math.cos(r), math.sin(r))

    up = direction(lean)
    thigh = direction(lean + hip)
    shin = direction(lean + hip + 180 + knee)
    for side, (sh, hp, sign) in enumerate(((11, 23, -1), (12, 24, 1))):
        hx = sign * 0.06
        put(hp, hx, 0.5, 0.0)
        sy, sz = 0.5 + 0.25 * up[0], 0.25 * up[1]
        sx = hx  # hombro sobre la cadera: el ángulo de cadera queda exacto
        put(sh, sx, sy, sz)
        a = math.radians(abduction)
        kx = hx + sign * 0.2 * math.sin(a)
        if abduction:
            ky, kz = 0.5 + 0.2 * math.cos(a), 0.0
        else:
            ky, kz = 0.5 + 0.2 * thigh[0], 0.2 * thigh[1]
        ankx, anky, ankz = kx, ky + 0.2 * shin[0], kz + 0.2 * shin[1]
        put(25 + side, kx - sign * valgus * 0.12, ky, kz)
        put(27 + side, ankx, anky, ankz)
        # pie: forma `ankle` grados con la espinilla
        to_knee = math.degrees(math.atan2(kz - ankz, -(ky - anky)))
        foot = direction(to_knee + ankle)
        put(29 + side, ankx, anky + 0.02, ankz)
        put(31 + side, ankx, anky + 0.08 * foot[0], ankz + 0.08 * foot[1])
        if elevation is not None:  # brazo recto a `elevation` grados del tronco
            d = direction(lean + 180 + elevation)
            put(13 + side, sx, sy + 0.15 * d[0], sz + 0.15 * d[1])
            put(15 + side, sx, sy + 0.30 * d[0], sz + 0.30 * d[1])
        else:
            ex, ey, ez = sx, sy + 0.15, sz
            put(13 + side, ex, ey, ez)
            e = math.radians(elbow)
            if rotation is None:
                put(15 + side, ex, ey - 0.15 * math.cos(e), ez + 0.15 * math.sin(e))
            else:
                put(15 + side, ex + sign * 0.15 * rotation, ey, ez - 0.15 * math.sqrt(1 - rotation ** 2))
    for i in hidden:
        pts[i][3] = 0.0
    return [[round(v, 5) for v in p] for p in pts]


BASE = {"lean": 5, "hip": 160, "knee": 170, "elbow": 90, "valgus": 0.0}
PARAM = {"kneeAngle": "knee", "kneeAngleMin": "knee", "torsoLean": "lean",
         "hipAngle": "hip", "elbowAngle": "elbow", "kneeValgusMax": "valgus"}


def evaluate(rules, ex, values):
    issues = []
    for c in rules["exercises"][ex]["checks"]:
        v = values[PARAM[c["metric"]]]
        if ("below" in c and v < c["below"]) or ("above" in c and v > c["above"]):
            issues.append(c)
    order = ["OK", "WARN", "BAD"]
    status = max((c["status"] for c in issues), key=order.index, default="OK")
    return {"status": status, "codes": [c["code"] for c in issues]}


def rule_cases(rules):
    cases = []
    for ex, spec in rules["exercises"].items():
        base = dict(BASE)
        if ex == "glute-bridge":
            base["hip"] = 160
        variants = [("base", base)]
        for c in spec["checks"]:
            key = PARAM[c["metric"]]
            step = 0.1 if key == "valgus" else 3
            for bound in ("below", "above"):
                if bound not in c:
                    continue
                for side, delta in (("bajo", -step), ("sobre", step)):
                    value = c[bound] + delta
                    variants.append((f"{c['code']} {side} {c[bound]}", {**base, key: value}))
        for name, values in variants:
            cases.append({"name": f"{ex}: {name}", "exercise": ex,
                          "pose": pose(**values), "expected": evaluate(rules, ex, values)})
    unclear = {"status": "WARN", "codes": ["POSE_UNCLEAR"]}
    cases.append({"name": "squat: piernas ocultas", "exercise": "squat",
                  "pose": pose(hidden=(25, 26)), "expected": unclear})
    cases.append({"name": "heel-raises: pies ocultos", "exercise": "heel-raises",
                  "pose": pose(hidden=(31, 32)), "expected": unclear})
    cases.append({"name": "sin persona", "exercise": "squat", "pose": None,
                  "expected": {"status": "WARN", "codes": ["NO_PERSON"]}})
    cases.append({"name": "ejercicio desconocido", "exercise": "nope", "pose": pose(),
                  "expected": {"status": "WARN", "codes": ["EXERCISE_UNSUPPORTED"]}})
    return cases


def rep_cases(rules):
    reps = rules["repCounting"]["exercises"]

    def progress(ex, value):
        s = reps[ex]
        return round(min(1.0, max(0.0, (value - s["from"]) / (s["to"] - s["from"]))), 4)

    cases = []

    def add(ex, value, expected_value=True, side=None, **kw):
        expected = None if value is None else (progress(ex, value) if expected_value else value)
        name = f"{ex} {kw}"
        cases.append({"name": name, "exercise": ex, "side": side, "pose": pose(**kw), "expected": expected})

    for v in (100, 130, 165):
        add("squat", v, knee=v)
        add("assisted-squat", v, knee=v)
        add("lunge", v, knee=v)
        add("seated-knee-extension", v, side="left", knee=v)
    for v in (80, 120, 160):
        add("pushup", v, lean=60, elbow=v)
        add("bent-over-row", v, hip=120, elbow=v)
        add("shoulder-press", v, elevation=v)
        add("glute-bridge", v, hip=v)
    add("pushup", None, lean=10, elbow=90)
    add("bent-over-row", None, hip=175, elbow=90)
    for v in (30, 60, 100):
        add("shoulder-flexion", v, elevation=v)
    for v in (100, 140):
        add("romanian-deadlift", v, hip=v)
    add("romanian-deadlift", 0.0, expected_value=False, hip=172)
    for v in (105, 130):
        add("heel-raises", v, ankle=v)
    for deg in (15, 30):
        add("hip-abduction", math.sin(math.radians(deg)), side="left", abduction=deg)
    for r in (0.0, 0.25):
        add("shoulder-rotation", r, side="left", elbow=90, rotation=r)
        add("shoulder-rotation", r, side="right", elbow=90, rotation=r)
    add("shoulder-rotation", None, side="left", elbow=160)
    return cases


def xcstrings(texts):
    """Localizable.xcstrings para iOS: mismos textos, con marcadores de Apple."""
    spec = re.compile(r"%(\d+\$)?[sd]")

    def apple(value):
        if spec.search(value):
            return re.sub(r"%(\d+\$)?s", lambda m: "%" + (m[1] or "") + "@", value)
        return value.replace("%%", "%")

    table = {key: {"extractionState": "manual", "localizations": {
        lang: {"stringUnit": {"state": "translated", "value": apple(texts[lang][key])}} for lang in LANGS}}
        for key in sorted(texts["es"])}
    return {"sourceLanguage": "en", "strings": table, "version": "1.0"}


def outputs():
    rules = json.loads((SHARED / "rules/rules.json").read_text())
    texts = strings()
    cat = catalog()
    ids = {e["id"] for e in cat["exercises"]}
    assert ids == set(rules["exercises"]), ids ^ set(rules["exercises"])
    assert set(rules["repCounting"]["exercises"]) == ids - {"plank"}
    for ex in ids:
        assert (SHARED / f"animations/{ex}.json").is_file(), f"falta animación de {ex}"
    keys = [c["text"] for s in rules["exercises"].values() for c in s["checks"]]
    keys += [c["text"] for c in rules["codes"].values()]
    missing = set(keys) - set(texts["es"])
    assert not missing, f"textos inexistentes: {missing}"

    def pretty(data):
        return json.dumps(data, ensure_ascii=False, indent=1) + "\n"

    def compact(cases):  # un caso por línea
        return "[\n" + ",\n".join(json.dumps(c, ensure_ascii=False, separators=(",", ":")) for c in cases) + "\n]\n"

    files = {SHARED / "catalog/exercises.json": pretty(cat),
             SHARED / "golden/rules.json": compact(rule_cases(rules)),
             SHARED / "golden/reps.json": compact(rep_cases(rules))}
    files[ROOT / "ios/Aligna/Resources/Localizable.xcstrings"] = pretty(xcstrings(texts))
    for lang, table in texts.items():
        files[SHARED / f"i18n/{lang}.json"] = pretty(table)
    return files


def main():
    files = outputs()
    if "--check" in sys.argv:
        stale = [str(p.relative_to(ROOT)) for p, text in files.items() if not p.is_file() or p.read_text() != text]
        if stale:
            sys.exit("Desactualizado (corre tools/shared/export.py): " + ", ".join(stale))
        print(f"shared/ al día ({len(files)} archivos)")
        return
    for path, text in files.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)
        print(path.relative_to(ROOT))


if __name__ == "__main__":
    main()
