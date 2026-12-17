import SwiftUI

/// Figura con cuerpo animada y la fase actual debajo. Porta `ExerciseAnimationPlayer.kt`.
struct ExerciseDemoView: View {
    let exerciseId: String
    let name: String
    @State private var animation: ExerciseAnimation?
    @State private var start = Date.now

    var body: some View {
        Group {
            if let animation {
                TimelineView(.animation) { timeline in
                    let progress = timeline.date.timeIntervalSince(start) * 1000 / animation.durationMs
                    VStack(spacing: 4) {
                        FigureCanvas(animation: animation, pose: animation.pose(at: progress))
                        Text(L("anim_\(animation.phase(at: progress))"))
                            .font(.subheadline.bold())
                            .foregroundStyle(.tint)
                    }
                }
            } else {
                Color.clear
            }
        }
        .task(id: exerciseId) { animation = .load(exerciseId) }
        .accessibilityElement()
        .accessibilityLabel(name)
    }
}

private struct FigureCanvas: View {
    let animation: ExerciseAnimation
    let pose: ExerciseAnimation.Pose
    @Environment(\.colorScheme) private var scheme
    @Environment(AppModel.self) private var model

    private struct Part { let a: CGPoint; let b: CGPoint?; let ra: CGFloat; let rb: CGFloat; let color: Color }

    var body: some View {
        let light = scheme == .light
        let background = Color(.secondarySystemBackground)
        let ink = light ? Color(hex: 0x8A928C) : Color(hex: 0xEAF2EA)
        let far = light ? Color(hex: 0xBFC5C0) : Color(hex: 0x6B736C)
        let accent = modeColor(model.mode, scheme)
        let floor = Color(.separator)
        let hot = ink.mix(with: accent, by: 0.55 + 0.45 * pose.effort)

        Canvas { context, size in
            context.fill(Path(CGRect(origin: .zero, size: size)), with: .color(background))
            let box = animation.viewBox
            let scale = min(size.width / box[2], size.height / box[3])
            context.translateBy(x: (size.width - box[2] * scale) / 2 - box[0] * scale,
                                y: (size.height - box[3] * scale) / 2 - box[1] * scale)
            context.scaleBy(x: scale, y: scale)

            func line(_ a: CGPoint, _ b: CGPoint, _ width: CGFloat, _ color: Color) {
                var path = Path()
                path.move(to: a)
                path.addLine(to: b)
                context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round))
            }
            func disc(_ p: CGPoint, _ r: CGFloat, _ color: Color) {
                context.fill(Path(ellipseIn: CGRect(x: p.x - r, y: p.y - r, width: 2 * r, height: 2 * r)), with: .color(color))
            }
            func capsule(_ a: CGPoint, _ b: CGPoint, _ ra: CGFloat, _ rb: CGFloat, _ color: Color) {
                disc(a, ra, color)
                disc(b, rb, color)
                let d = hypot(b.x - a.x, b.y - a.y)
                if d <= abs(ra - rb) { return }
                let angle = atan2(b.y - a.y, b.x - a.x)
                let phi = acos((ra - rb) / d)
                func edge(_ p: CGPoint, _ r: CGFloat, _ t: CGFloat) -> CGPoint { CGPoint(x: p.x + r * cos(t), y: p.y + r * sin(t)) }
                var path = Path()
                path.addLines([edge(a, ra, angle + phi), edge(b, rb, angle + phi), edge(b, rb, angle - phi), edge(a, ra, angle - phi)])
                path.closeSubpath()
                context.fill(path, with: .color(color))
            }
            func group(_ parts: [Part]) {
                for pad in [1.3, 0.0] {
                    for s in parts {
                        let color = pad > 0 ? background : s.color
                        if let b = s.b { capsule(s.a, b, s.ra + pad, s.rb + pad, color) } else { disc(s.a, s.ra + pad, color) }
                    }
                }
            }
            func limb(_ a: String, _ b: String, _ ra: CGFloat, _ rb: CGFloat, _ color: Color) -> Part {
                Part(a: pose[a], b: pose[b], ra: ra, rb: rb, color: color)
            }
            func ball(_ a: String, _ r: CGFloat, _ color: Color) -> Part { Part(a: pose[a], b: nil, ra: r, rb: r, color: color) }
            func works(_ muscle: String, _ side: String) -> Bool { animation.muscles.contains(muscle) && animation.sides.contains(side) }
            func leg(_ s: String, far isFar: Bool) -> [Part] {
                let color = isFar ? far : ink
                return [
                    limb("\(s)_hip", "\(s)_knee", 7.2, 4.8, works("thigh", s) ? hot : color),
                    limb("\(s)_knee", "\(s)_ankle", 4.9, 3, works("calf", s) ? hot : color),
                    limb("\(s)_ankle", "\(s)_toe", 3, 2.1, color),
                ]
            }
            func arm(_ s: String, far isFar: Bool) -> [Part] {
                let color = isFar ? far : ink
                var parts = [
                    limb("\(s)_shoulder", "\(s)_elbow", 4.8, 3.5, works("upperarm", s) ? hot : color),
                    limb("\(s)_elbow", "\(s)_wrist", 3.6, 2.3, color),
                    ball("\(s)_wrist", 2.9, color),
                ]
                if works("shoulder", s) { parts.append(ball("\(s)_shoulder", 6, hot)) }
                return parts
            }
            let head = [limb("neck", "head", 3.8, 3.8, ink), ball("head", 9, ink)]

            line(CGPoint(x: box[0] + 4, y: animation.floorY + 1), CGPoint(x: box[0] + box[2] - 4, y: animation.floorY + 1), 1.6, floor)
            for s in animation.shapes { line(CGPoint(x: s[0], y: s[1]), CGPoint(x: s[2], y: s[3]), s[4], floor) }

            if animation.view == "side" {
                group(leg("l", far: true))
                group(arm("l", far: true))
                group(head)
                let neck = pose["neck"], pelvis = pose["pelvis"]
                group([limb("neck", "pelvis", 9.6, 8, ink)])
                func along(_ t: CGFloat) -> CGPoint { CGPoint(x: neck.x + (pelvis.x - neck.x) * t, y: neck.y + (pelvis.y - neck.y) * t) }
                if animation.muscles.contains("back") { capsule(along(0.12), along(0.55), 7, 6.4, hot) }
                if animation.muscles.contains("core") { capsule(along(0.45), along(0.9), 6.6, 6, hot) }
                group(leg("r", far: false))
                if animation.muscles.contains("glutes") { disc(pelvis, 8, hot) }
                group(arm("r", far: false))
            } else {
                group(leg("l", far: false))
                group(leg("r", far: false))
                group(head)
                let torso = ["l_shoulder", "r_shoulder", "r_hip", "l_hip"].map { pose[$0] }
                var path = Path()
                path.addLines(torso)
                path.closeSubpath()
                context.fill(path, with: .color(ink))
                for (i, p) in torso.enumerated() { capsule(p, torso[(i + 1) % torso.count], 5.5, 5.5, ink) }
                if animation.muscles.contains("hips") { for s in animation.sides { disc(pose["\(s)_hip"], 6.5, hot) } }
                group(arm("l", far: false))
                group(arm("r", far: false))
            }
            if animation.props.contains("dumbbells") {
                for s in ["l", "r"] {
                    let p = pose["\(s)_wrist"]
                    line(CGPoint(x: p.x - 7, y: p.y), CGPoint(x: p.x + 7, y: p.y), 2.4, accent)
                    for dx in [-7.0, 7.0] { line(CGPoint(x: p.x + dx, y: p.y - 4), CGPoint(x: p.x + dx, y: p.y + 4), 4, accent) }
                }
            }
            if animation.props.contains("barbell") {
                let p = pose["r_wrist"]
                disc(p, 10, accent)
                disc(p, 7, background)
                disc(p, 2.5, accent)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}
