import SwiftUI

/// Esqueleto sobre la vista previa, con el mismo recorte que `resizeAspectFill`.
struct PoseOverlay: View {
    private static let connections = [
        (11, 12), (11, 13), (13, 15), (12, 14), (14, 16), (11, 23), (12, 24),
        (23, 24), (23, 25), (25, 27), (24, 26), (26, 28)
    ]

    let pose: Pose?
    let color: Color
    let mirrored: Bool
    let imageAspect: CGFloat

    /// Coordenada normalizada de la imagen a punto de la vista.
    static func project(x: Double, y: Double, in size: CGSize, imageAspect: CGFloat, mirrored: Bool) -> CGPoint {
        let height = max(size.height, size.width / imageAspect)
        let width = height * imageAspect
        return CGPoint(x: (size.width - width) / 2 + (mirrored ? 1 - x : x) * width,
                       y: (size.height - height) / 2 + y * height)
    }

    var body: some View {
        Canvas { context, size in
            guard let pose, pose.count >= 33 else { return }
            func point(_ i: Int) -> CGPoint {
                Self.project(x: pose[i].x, y: pose[i].y, in: size, imageAspect: imageAspect, mirrored: mirrored)
            }
            for (a, b) in Self.connections where pose[a].visibility >= 0.3 && pose[b].visibility >= 0.3 {
                var line = Path()
                line.move(to: point(a))
                line.addLine(to: point(b))
                context.stroke(line, with: .color(color), lineWidth: 4)
            }
            for i in 11..<pose.count where pose[i].visibility >= 0.3 {
                let p = point(i)
                let dot = Path(ellipseIn: CGRect(x: p.x - 5, y: p.y - 5, width: 10, height: 10))
                context.fill(dot, with: .color(.white))
                context.stroke(dot, with: .color(color), lineWidth: 2)
            }
        }
        .allowsHitTesting(false)
    }
}
