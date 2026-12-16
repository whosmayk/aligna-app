#!/usr/bin/env python3
"""Genera shared/animations/<ejercicio>.json a partir de poses clave.

Aquí se diseña cada ejercicio (ángulos y puntos de apoyo); los reproductores
solo interpolan linealmente entre los fotogramas. Uso:

    python3 tools/animations/generate.py
"""
import json
import math
from pathlib import Path

OUT = Path(__file__).resolve().parents[2] / "shared" / "animations"
FRAMES = 40

JOINTS = ["head", "neck", "pelvis"] + [
    f"{side}_{name}"
    for side in ("l", "r")
    for name in ("shoulder", "elbow", "wrist", "hip", "knee", "ankle", "toe")
]


def smooth(x):
    return x * x * (3 - 2 * x)


def lerp(a, b, p):
    return a + (b - a) * p


def polar(origin, length, degrees):
    """0° = derecha, 90° = arriba (y de pantalla hacia abajo)."""
    r = math.radians(degrees)
    return (origin[0] + length * math.cos(r), origin[1] - length * math.sin(r))


def knee_ik(hip, ankle, thigh, shin):
    """Rodilla (hacia arriba) dados cadera y tobillo apoyado."""
    dx, dy = ankle[0] - hip[0], ankle[1] - hip[1]
    d = min(math.hypot(dx, dy), thigh + shin - 1e-6)
    a = (thigh ** 2 - shin ** 2 + d ** 2) / (2 * d)
    h = math.sqrt(max(thigh ** 2 - a ** 2, 0))
    ux, uy = dx / d, dy / d
    return (hip[0] + a * ux + h * uy, hip[1] + a * uy - h * ux)


def shift(p, dx, dy):
    return (p[0] + dx, p[1] + dy)


def side_pose(head, neck, hip, arm, leg, far=(4.0, -2.0)):
    """Vista lateral: el lado r es el cercano; el l se desplaza para dar profundidad."""
    pose = {"head": head, "neck": neck, "pelvis": hip}
    for name, p in zip(("shoulder", "elbow", "wrist"), arm):
        pose[f"r_{name}"] = p
        pose[f"l_{name}"] = shift(p, *far)
    for name, p in zip(("hip", "knee", "ankle", "toe"), leg):
        pose[f"r_{name}"] = p
        # Pies casi juntos: el lado lejano no debe flotar sobre el suelo.
        pose[f"l_{name}"] = shift(p, far[0], far[1] if name in ("hip", "knee") else -0.8)
    return pose


def glute_bridge(p):
    shoulder = (62.0, 122.0)
    hip = polar(shoulder, 42, lerp(-1.4, 24, p))
    ankle, toe = (136.0, 127.0), (148.0, 128.8)
    knee = knee_ik(hip, ankle, 34, 36.3)
    head = (45.0, 120.5)
    arm = (shoulder, (84.0, 127.5), (105.0, 128.0))
    return side_pose(head, shoulder, hip, arm, (hip, knee, ankle, toe), far=(3.0, -2.5))


def squat(p):
    ankle, toe = (100.0, 144.0), (113.0, 147.0)
    knee = polar(ankle, 36, lerp(88.5, 62, p))
    hip = polar(knee, 36, lerp(93, 176, p))
    neck = polar(hip, 40, lerp(89, 52, p))
    head = polar(neck, 16, lerp(82, 66, p))
    upper = lerp(-84, -6, p)
    elbow = polar(neck, 22, upper)
    wrist = polar(elbow, 20, upper + lerp(10, 6, p))
    return side_pose(head, neck, hip, (neck, elbow, wrist), (hip, knee, ankle, toe))


def shoulder_press(p):
    pose = {"head": (100.0, 37.0), "neck": (100.0, 52.0), "pelvis": (100.0, 96.0)}
    for side, sign in (("l", -1), ("r", 1)):
        shoulder = (100 + sign * 17.0, 56.0)
        upper = lerp(-28, 76, p)
        fore = lerp(90, 103, p)
        # Espejo: el ángulo se define para el brazo derecho de la pantalla.
        elbow = polar(shoulder, 24, upper if sign > 0 else 180 - upper)
        wrist = polar(elbow, 23, fore if sign > 0 else 180 - fore)
        pose.update({
            f"{side}_shoulder": shoulder,
            f"{side}_elbow": elbow,
            f"{side}_wrist": wrist,
            f"{side}_hip": (100 + sign * 9.0, 96.0),
            f"{side}_knee": (100 + sign * 10.5, 127.0),
            f"{side}_ankle": (100 + sign * 11.5, 156.0),
            f"{side}_toe": (100 + sign * 17.0, 159.5),
        })
    return pose


def timeline(up, hold, down, rest):
    """Devuelve (p, fase) para t en [0, 1)."""
    total = up + hold + down + rest

    def at(t):
        s = t * total
        if s < up:
            return smooth(s / up), "up"
        if s < up + hold:
            return 1.0, "hold"
        if s < up + hold + down:
            return 1.0 - smooth((s - up - hold) / down), "down"
        return 0.0, "rest"

    return at, total


EXERCISES = {
    # id: (pose(p), vista, encuadre, suelo, músculos, objetos, (subir, pausa, bajar, descanso) s)
    "glute-bridge": (glute_bridge, "side", [28, 68, 132, 72], 131.5,
                     ["glutes", "thigh"], [], (1.3, 1.6, 1.5, 0.5)),
    # En la sentadilla p=1 es abajo: la primera fase es la bajada.
    "squat": (squat, "side", [52, 2, 100, 154], 149.5,
              ["glutes", "thigh"], [], (1.5, 0.5, 1.3, 0.6)),
    "shoulder-press": (shoulder_press, "front", [42, 2, 116, 164], 162.0,
                       ["shoulder", "upperarm"], ["dumbbells"], (1.2, 0.6, 1.6, 0.4)),
}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for exercise, (pose_at, view, box, floor, muscles, props, beats) in EXERCISES.items():
        at, total = timeline(*beats)
        frames, effort, phases = [], [], []
        for i in range(FRAMES):
            p, phase = at(i / FRAMES)
            if exercise == "squat":
                phase = {"up": "down", "down": "up"}.get(phase, phase)
            pose = pose_at(p)
            frames.append([round(v, 1) for j in JOINTS for v in pose[j]])
            effort.append(round(p, 2))
            if not phases or phases[-1]["name"] != phase:
                phases.append({"from": round(i / FRAMES, 3), "name": phase})
        data = {
            "version": 1,
            "id": exercise,
            "view": view,
            "viewBox": box,
            "floorY": floor,
            "durationMs": round(total * 1000),
            "muscles": muscles,
            "props": props,
            "phases": phases,
            "joints": JOINTS,
            "effort": effort,
            "frames": frames,
        }
        (OUT / f"{exercise}.json").write_text(json.dumps(data, separators=(",", ":")) + "\n")
        print(exercise, (OUT / f"{exercise}.json").stat().st_size, "bytes")


if __name__ == "__main__":
    main()
