import Foundation
import simd

/// Landmark con los índices BlazePose-33, igual que `Pose.kt`.
struct PosePoint {
    var x: Double
    var y: Double
    var z: Double = 0
    var visibility: Double = 1
    var world: SIMD3<Double>? = nil
}

typealias Pose = [PosePoint]

enum Joint {
    static let lShoulder = 11, rShoulder = 12, lElbow = 13, rElbow = 14, lWrist = 15, rWrist = 16
    static let lHip = 23, rHip = 24, lKnee = 25, rKnee = 26, lAnkle = 27, rAnkle = 28
    static let lHeel = 29, rHeel = 30, lFoot = 31, rFoot = 32
}

enum BodySide { case left, right }

extension Array where Element == PosePoint {
    func isVisible(_ indices: Int..., min: Double = 0.5) -> Bool {
        indices.allSatisfy { $0 < count && self[$0].visibility >= min }
    }

    private func vector(_ i: Int) -> SIMD3<Double> {
        self[i].world ?? SIMD3(self[i].x, self[i].y, self[i].z)
    }

    private func angle(_ a: Int, _ b: Int, _ c: Int) -> Double? {
        guard isVisible(a, b, c) else { return nil }
        let useWorld = self[a].world != nil && self[b].world != nil && self[c].world != nil
        func point(_ i: Int) -> SIMD3<Double> { useWorld ? self[i].world! : SIMD3(self[i].x, self[i].y, self[i].z) }
        let ab = point(a) - point(b), cb = point(c) - point(b)
        let magnitude = simd_length(ab) * simd_length(cb)
        if magnitude == 0 { return 0 }
        return acos(Swift.min(1, Swift.max(-1, simd_dot(ab, cb) / magnitude))) * 180 / .pi
    }

    private func average(_ values: [Double?]) -> Double? {
        let found = values.compactMap { $0 }
        return found.isEmpty ? nil : found.reduce(0, +) / Double(found.count)
    }

    func kneeAngle(_ side: BodySide) -> Double? {
        side == .left ? angle(Joint.lHip, Joint.lKnee, Joint.lAnkle) : angle(Joint.rHip, Joint.rKnee, Joint.rAnkle)
    }

    var kneeAngle: Double? { average([kneeAngle(.left), kneeAngle(.right)]) }
    var kneeAngleMin: Double? { [kneeAngle(.left), kneeAngle(.right)].compactMap { $0 }.min() }

    var hipAngle: Double? {
        average([angle(Joint.lShoulder, Joint.lHip, Joint.lKnee), angle(Joint.rShoulder, Joint.rHip, Joint.rKnee)])
    }

    private var elbowAngles: [Double?] {
        [angle(Joint.lShoulder, Joint.lElbow, Joint.lWrist), angle(Joint.rShoulder, Joint.rElbow, Joint.rWrist)]
    }

    var elbowAngle: Double? { average(elbowAngles) }
    var elbowAngleMin: Double? { elbowAngles.compactMap { $0 }.min() }

    var ankleAngleMax: Double? {
        [angle(Joint.lKnee, Joint.lAnkle, Joint.lFoot), angle(Joint.rKnee, Joint.rAnkle, Joint.rFoot)]
            .compactMap { $0 }.max()
    }

    var shoulderElevation: Double? {
        [angle(Joint.lHip, Joint.lShoulder, Joint.lWrist), angle(Joint.rHip, Joint.rShoulder, Joint.rWrist)]
            .compactMap { $0 }.max()
    }

    /// Inclinación del torso respecto a la vertical, en grados.
    var torsoLean: Double? {
        let ids = [Joint.lShoulder, Joint.rShoulder, Joint.lHip, Joint.rHip]
        guard ids.allSatisfy({ $0 < count && self[$0].visibility >= 0.5 }) else { return nil }
        let useWorld = ids.allSatisfy { self[$0].world != nil }
        func point(_ i: Int) -> SIMD3<Double> { useWorld ? self[i].world! : SIMD3(self[i].x, self[i].y, self[i].z) }
        let delta = (point(ids[0]) + point(ids[1])) / 2 - (point(ids[2]) + point(ids[3])) / 2
        let vertical = abs(delta.y)
        if vertical < 1e-6 { return 90 }
        return atan2((delta.x * delta.x + delta.z * delta.z).squareRoot(), vertical) * 180 / .pi
    }

    /// Desplazamiento lateral de la rodilla frente a la línea cadera-tobillo.
    func kneeValgus(_ side: BodySide) -> Double? {
        let (hip, knee, ankle) = side == .left
            ? (Joint.lHip, Joint.lKnee, Joint.lAnkle) : (Joint.rHip, Joint.rKnee, Joint.rAnkle)
        guard isVisible(hip, knee, ankle) else { return nil }
        let h = self[hip], k = self[knee], a = self[ankle]
        let denominator = a.y - h.y
        if denominator == 0 { return nil }
        let expected = h.x + (a.x - h.x) * ((k.y - h.y) / denominator)
        let hipWidth = Swift.max(abs(self[Joint.rHip].x - self[Joint.lHip].x), 0.05)
        return abs(k.x - expected) / hipWidth
    }

    var kneeValgusMax: Double? { [kneeValgus(.left), kneeValgus(.right)].compactMap { $0 }.max() }

    private var lateralAxis: SIMD3<Double>? {
        guard count > Joint.rShoulder else { return nil }
        let axis = vector(Joint.rShoulder) - vector(Joint.lShoulder)
        return simd_length(axis) > 1e-6 ? simd_normalize(axis) : nil
    }

    private func outwardRatio(_ start: Int, _ end: Int, _ side: BodySide) -> Double? {
        guard let axis = lateralAxis else { return nil }
        let movement = vector(end) - vector(start)
        let length = simd_length(movement)
        guard length > 1e-6 else { return nil }
        return simd_dot(movement, axis) * (side == .left ? -1 : 1) / length
    }

    func hipOutwardRatio(_ side: BodySide) -> Double? {
        let (hip, knee) = side == .left ? (Joint.lHip, Joint.lKnee) : (Joint.rHip, Joint.rKnee)
        guard isVisible(hip, knee, Joint.lShoulder, Joint.rShoulder) else { return nil }
        return outwardRatio(hip, knee, side)
    }

    func forearmOutwardRatio(_ side: BodySide, flexRange: ClosedRange<Double>, maxElbowOffset: Double) -> Double? {
        let (shoulder, elbow, wrist, hip) = side == .left
            ? (Joint.lShoulder, Joint.lElbow, Joint.lWrist, Joint.lHip)
            : (Joint.rShoulder, Joint.rElbow, Joint.rWrist, Joint.rHip)
        guard isVisible(shoulder, elbow, wrist, hip, Joint.lShoulder, Joint.rShoulder),
              let flex = angle(shoulder, elbow, wrist), flexRange.contains(flex),
              let axis = lateralAxis else { return nil }
        let hipWidth = simd_length(vector(Joint.rHip) - vector(Joint.lHip))
        guard hipWidth > 1e-6,
              abs(simd_dot(vector(elbow) - vector(hip), axis)) <= hipWidth * maxElbowOffset else { return nil }
        return outwardRatio(elbow, wrist, side)
    }
}
