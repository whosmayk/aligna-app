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


def two_bone(a, b, l1, l2, bend):
    """Articulación intermedia entre a y b. bend=±1 elige hacia qué lado se dobla."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    d = max(min(math.hypot(dx, dy), l1 + l2 - 1e-6), abs(l1 - l2) + 1e-6)
    ux, uy = dx / math.hypot(dx, dy), dy / math.hypot(dx, dy)
    x = (l1 ** 2 - l2 ** 2 + d ** 2) / (2 * d)
    h = math.sqrt(max(l1 ** 2 - x ** 2, 0))
    return (a[0] + x * ux + bend * h * uy, a[1] + x * uy - bend * h * ux)


def split_pose(head, neck, hip, arms, legs):
    """Vista lateral con brazos o piernas distintos a cada lado (r cercano, l lejano)."""
    pose = {"head": head, "neck": neck, "pelvis": hip}
    for side, arm, leg in zip(("r", "l"), arms, legs):
        for name, p in zip(("shoulder", "elbow", "wrist"), arm):
            pose[f"{side}_{name}"] = p
        for name, p in zip(("hip", "knee", "ankle", "toe"), leg):
            pose[f"{side}_{name}"] = p
    return pose


def standing_side(x=100.0, lift=0.0, lean=89.0):
    """De pie de perfil mirando a la derecha; lift eleva los talones."""
    toe = (x + 13, 147.0)
    ankle = (x + 2.0 * (lift / 9), 144.0 - lift)
    knee = polar(ankle, 36, 89)
    hip = polar(knee, 36, 91)
    neck = polar(hip, 40, lean)
    head = polar(neck, 16, lean - 6)
    return head, neck, hip, (hip, knee, ankle, toe)


def hanging_arm(neck, angle, bend=6):
    elbow = polar(neck, 22, angle)
    return (neck, elbow, polar(elbow, 20, angle + bend))


def front_pose(arm, leg_angle=None):
    """De frente. arm(sign, shoulder) -> (codo, muñeca); leg_angle abre la pierna derecha."""
    pose = {"head": (100.0, 37.0), "neck": (100.0, 52.0), "pelvis": (100.0, 96.0)}
    for side, sign in (("l", -1), ("r", 1)):
        shoulder = (100 + sign * 17.0, 56.0)
        elbow, wrist = arm(sign, shoulder)
        hip = (100 + sign * 9.0, 96.0)
        knee = (100 + sign * 10.5, 127.0)
        ankle = (100 + sign * 11.5, 156.0)
        toe = (100 + sign * 17.0, 159.5)
        if side == "r" and leg_angle is not None:
            angle = -87.2 + leg_angle
            knee = polar(hip, 31.04, angle)
            ankle = polar(knee, 29.02, angle)
            toe = polar(ankle, 6.5, angle + 55)
        pose.update({
            f"{side}_shoulder": shoulder, f"{side}_elbow": elbow, f"{side}_wrist": wrist,
            f"{side}_hip": hip, f"{side}_knee": knee, f"{side}_ankle": ankle, f"{side}_toe": toe,
        })
    return pose


def shoulder_flexion(p):
    head, neck, hip, leg = standing_side()
    return side_pose(head, neck, hip, hanging_arm(neck, lerp(-86, 2, p), 4), leg)


def shoulder_rotation(p):
    turn = math.radians(lerp(-32, 72, p))

    def arm(sign, shoulder):
        elbow = (shoulder[0] + sign * 3.0, shoulder[1] + 23.5)
        # El antebrazo gira en horizontal: de frente se ve acortado.
        wrist = (elbow[0] + sign * 23 * math.sin(turn), elbow[1] + 5 * math.cos(turn))
        return elbow, wrist

    return front_pose(arm)


def assisted_squat(p):
    ankle, toe = (112.0, 144.0), (125.0, 147.0)
    knee = polar(ankle, 36, lerp(89, 82, p))
    hip = polar(knee, 36, lerp(91, 180, p))
    # Al pasar por el centro el tronco se inclina para no caer hacia atrás.
    lean = lerp(89, 82, p) - 26 * math.sin(math.pi * p)
    neck = polar(hip, 40, lean)
    head = polar(neck, 16, lean - 6)
    arm = hanging_arm(neck, lerp(-84, -30, math.sin(math.pi * p / 2)), 14)
    return side_pose(head, neck, hip, arm, (hip, knee, ankle, toe))


def heel_raises(p):
    head, neck, hip, leg = standing_side(lift=9 * p)
    hand = (122.0, 60.0)
    elbow = two_bone(neck, hand, 22, 20, 1)
    return side_pose(head, neck, hip, (neck, elbow, hand), leg)


def seated_knee_extension(p):
    hip = (78.0, 108.0)
    knee = (114.0, 108.0)
    neck = polar(hip, 40, 93)
    head = polar(neck, 16, 86)
    arm = (neck, polar(neck, 22, -97), (86.0, 105.0))
    working = polar(knee, 36, lerp(-90, -6, p))
    working_toe = polar(working, 13, lerp(-12, 66, p))
    legs = [
        (hip, knee, working, working_toe),
        (shift(hip, 4, -2), (118.0, 106.0), (118.0, 142.0), (131.0, 145.0)),
    ]
    arms = [arm, tuple(shift(q, 4, -2) for q in arm)]
    return split_pose(head, neck, hip, arms, legs)


def hip_abduction(p):
    def arm(sign, shoulder):
        if sign < 0:  # mano apoyada en el respaldo de la silla
            hand = (62.0, 90.0)
            return two_bone(shoulder, hand, 24, 23, 1), hand
        elbow = polar(shoulder, 24, -82)
        return elbow, polar(elbow, 23, -94)

    return front_pose(arm, leg_angle=36 * p)


def romanian_deadlift(p):
    ankle, toe = (100.0, 144.0), (113.0, 147.0)
    knee = polar(ankle, 36, lerp(88, 85, p))
    hip = polar(knee, 36, lerp(93, 116, p))
    lean = lerp(89, 14, p)
    neck = polar(hip, 40, lean)
    head = polar(neck, 16, lean + lerp(-6, 8, p))
    arm = hanging_arm(neck, lerp(-86, -90, p), 3)
    return side_pose(head, neck, hip, arm, (hip, knee, ankle, toe))


def plank_line(shoulder_y):
    """Cuerpo recto de puntillas, cabeza a la derecha. Devuelve cabeza, cuello y pierna."""
    ankle, toe = (45.0, 139.0), (43.0, 147.0)
    angle = math.degrees(math.asin((ankle[1] - shoulder_y) / 112))
    knee = polar(ankle, 36, angle)
    hip = polar(knee, 36, angle)
    neck = polar(hip, 40, angle)
    head = polar(neck, 16, angle + 2)
    return head, neck, hip, (hip, knee, ankle, toe)


def pushup(p):
    head, neck, hip, leg = plank_line(lerp(105.0, 130.0, p))
    hand = (152.0, 146.0)
    elbow = two_bone(neck, hand, 22, 20, -1)
    return side_pose(head, neck, hip, (neck, elbow, hand), leg, far=(3.0, -2.0))


def plank(p):
    # p es solo la respiración: el cuerpo apenas se mueve.
    head, neck, hip, leg = plank_line(122.5 - 0.6 * p)
    elbow = (neck[0], 144.5)
    arm = (neck, elbow, (elbow[0] + 20, 145.0))
    return side_pose(head, neck, shift(hip, 0, -0.5 * p), arm, leg, far=(3.0, -2.0))


def lunge(p):
    hip = (96.0, lerp(80.0, 108.0, p))
    neck = polar(hip, 40, 90)
    head = polar(neck, 16, 86)
    front_ankle, back_ankle = (128.0, 144.0), (66.0, 139.0)
    legs = [
        (hip, two_bone(hip, front_ankle, 36, 36, 1), front_ankle, (141.0, 147.0)),
        (shift(hip, -2, -1), two_bone(hip, back_ankle, 36, 36, 1), back_ankle, (73.0, 147.0)),
    ]
    elbow = polar(neck, 22, -112)
    arm = (neck, elbow, polar(elbow, 20, -62))
    return split_pose(head, neck, hip, [arm, tuple(shift(q, 4, -2) for q in arm)], legs)


def bent_over_row(p):
    ankle, toe = (100.0, 144.0), (113.0, 147.0)
    knee = polar(ankle, 36, 76)
    hip = polar(knee, 36, 116)
    neck = polar(hip, 40, 36)
    head = polar(neck, 16, 40)
    hand = (lerp(neck[0] + 1, neck[0] - 16, p), lerp(neck[1] + 41.5, neck[1] + 24, p))
    elbow = two_bone(neck, hand, 22, 20, -1)
    return side_pose(head, neck, hip, (neck, elbow, hand), (hip, knee, ankle, toe))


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


def chair(seat_from, seat_to, seat_y, floor, back_x, back_top):
    """Silla como líneas [x1, y1, x2, y2, grosor] detrás de la figura."""
    return [
        [seat_from, seat_y, seat_to, seat_y, 3.5],
        [seat_from + 2, seat_y, seat_from + 2, floor, 2.5],
        [seat_to - 2, seat_y, seat_to - 2, floor, 2.5],
        [back_x, seat_y, back_x, back_top, 3],
    ]


UP_HOLD_DOWN = ("up", "hold", "down", "rest")
DOWN_HOLD_UP = ("down", "hold", "up", "rest")
OPEN_HOLD_CLOSE = ("open", "hold", "close", "rest")


def ex(pose, view, box, muscles, beats, floor=149.5, names=UP_HOLD_DOWN,
       props=(), shapes=(), sides=None):
    return dict(pose=pose, view=view, box=box, muscles=muscles, beats=beats, floor=floor,
                names=names, props=list(props), shapes=list(shapes),
                sides=list(sides or (["r"] if view == "side" else ["l", "r"])))


# beats = segundos de (ida, pausa, vuelta, descanso); p va de 0 a 1 en la ida.
EXERCISES = {
    "shoulder-flexion": ex(shoulder_flexion, "side", [46, 2, 114, 154], ["shoulder", "upperarm"],
                           (1.5, 0.6, 1.8, 0.4)),
    "shoulder-rotation": ex(shoulder_rotation, "front", [42, 18, 116, 148], ["shoulder"],
                            (1.5, 0.6, 1.5, 0.4), floor=162.0, names=OPEN_HOLD_CLOSE),
    "glute-bridge": ex(glute_bridge, "side", [28, 68, 132, 72], ["glutes", "thigh"],
                       (1.3, 1.6, 1.5, 0.5), floor=131.5),
    "assisted-squat": ex(assisted_squat, "side", [48, 2, 104, 154], ["glutes", "thigh"],
                         (1.8, 0.6, 1.6, 0.6), names=DOWN_HOLD_UP,
                         shapes=chair(58, 90, 118, 149.5, 60, 80)),
    "heel-raises": ex(heel_raises, "side", [62, -8, 96, 164], ["calf"], (1.0, 0.8, 2.4, 0.3),
                      shapes=[[123, 61, 139, 61, 3], [126, 61, 126, 149.5, 2.5], [136, 61, 136, 149.5, 2.5]]),
    "seated-knee-extension": ex(seated_knee_extension, "side", [48, 40, 130, 116], ["thigh"],
                                (1.2, 1.8, 1.6, 0.4), shapes=chair(62, 96, 118, 149.5, 64, 72)),
    "hip-abduction": ex(hip_abduction, "front", [36, 18, 124, 148], ["hips", "thigh"],
                        (1.3, 0.8, 1.6, 0.4), floor=162.0, sides=["r"],
                        shapes=[[50, 90, 66, 90, 3], [52, 90, 52, 162, 2.5], [64, 90, 64, 162, 2.5],
                                [50, 126, 66, 126, 3.5]]),
    # En sentadilla, flexiones y zancada p=1 es abajo: la primera fase es la bajada.
    "squat": ex(squat, "side", [52, 2, 100, 154], ["glutes", "thigh"], (1.5, 0.5, 1.3, 0.6),
                names=DOWN_HOLD_UP),
    "romanian-deadlift": ex(romanian_deadlift, "side", [50, 2, 110, 154], ["glutes", "thigh"],
                            (1.8, 0.6, 1.5, 0.5), names=DOWN_HOLD_UP, props=["barbell"]),
    "shoulder-press": ex(shoulder_press, "front", [42, 2, 116, 164], ["shoulder", "upperarm"],
                         (1.2, 0.6, 1.6, 0.4), floor=162.0, props=["dumbbells"]),
    "pushup": ex(pushup, "side", [32, 70, 154, 86], ["upperarm", "shoulder"], (1.4, 0.4, 1.1, 0.4),
                 names=DOWN_HOLD_UP),
    "plank": ex(plank, "side", [32, 84, 154, 72], ["core"], (1.8, 0.2, 1.8, 0.2),
                names=("hold", "hold", "hold", "hold")),
    "lunge": ex(lunge, "side", [48, 14, 108, 142], ["glutes", "thigh"], (1.6, 0.6, 1.4, 0.6),
                names=DOWN_HOLD_UP),
    "bent-over-row": ex(bent_over_row, "side", [62, 28, 104, 128], ["back", "upperarm"],
                        (1.1, 0.8, 1.6, 0.3), props=["barbell"]),
}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for exercise, spec in EXERCISES.items():
        at, total = timeline(*spec["beats"])
        names = dict(zip(("up", "hold", "down", "rest"), spec["names"]))
        frames, effort, phases = [], [], []
        for i in range(FRAMES):
            p, phase = at(i / FRAMES)
            pose = spec["pose"](p)
            frames.append([round(v, 1) for j in JOINTS for v in pose[j]])
            # En la plancha el músculo trabaja todo el tiempo.
            effort.append(round(0.6 + 0.4 * p, 2) if exercise == "plank" else round(p, 2))
            if not phases or phases[-1]["name"] != names[phase]:
                phases.append({"from": round(i / FRAMES, 3), "name": names[phase]})
        data = {
            "version": 1,
            "id": exercise,
            "view": spec["view"],
            "viewBox": spec["box"],
            "floorY": spec["floor"],
            "durationMs": round(total * 1000),
            "muscles": spec["muscles"],
            "sides": spec["sides"],
            "props": spec["props"],
            "shapes": spec["shapes"],
            "phases": phases,
            "joints": JOINTS,
            "effort": effort,
            "frames": frames,
        }
        (OUT / f"{exercise}.json").write_text(json.dumps(data, separators=(",", ":")) + "\n")
        print(exercise, (OUT / f"{exercise}.json").stat().st_size, "bytes")


if __name__ == "__main__":
    main()
