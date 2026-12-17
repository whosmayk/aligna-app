import Foundation

/// Modelo de `shared/rules/rules.json`.
struct RuleSet: Decodable {
    struct Code: Decodable { let code: String; let status: Status; let text: String }
    struct Check: Decodable {
        let code: String
        let status: Status
        let text: String
        let metric: String
        let below: Double?
        let above: Double?
        let arg: Bool?
    }
    struct Exercise: Decodable { let requires: [String]; let checks: [Check] }
    struct Gate: Decodable { let metric: String; let min: Double?; let max: Double?; let outside: String? }
    struct Progress: Decodable {
        let perSide: Bool?
        let metric: String
        let from: Double
        let to: Double
        let gate: Gate?
        let elbowFlexRange: [Double]?
        let maxElbowOffsetHipWidths: Double?
    }
    struct RepCounting: Decodable { let highBand: Double; let lowBand: Double; let exercises: [String: Progress] }

    let minLandmarks: Int
    let codes: [String: Code]
    let exercises: [String: Exercise]
    let repCounting: RepCounting
}

enum Status: String, Decodable { case ok = "OK", warn = "WARN", bad = "BAD"
    var rank: Int { self == .ok ? 0 : self == .warn ? 1 : 2 }
}

struct RuleIssue: Hashable {
    let code: String
    let status: Status
    let textKey: String
    var argument: Int? = nil
}

extension RuleIssue {
    var localized: String { argument.map { L(textKey, $0) } ?? L(textKey) }
}

struct Evaluation {
    let status: Status
    let issues: [RuleIssue]
}

extension Array where Element == PosePoint {
    func metric(_ name: String) -> Double? {
        switch name {
        case "kneeAngle": kneeAngle
        case "kneeAngleMin": kneeAngleMin
        case "torsoLean": torsoLean
        case "kneeValgusMax": kneeValgusMax
        case "hipAngle": hipAngle
        case "elbowAngle": elbowAngle
        case "elbowAngleMin": elbowAngleMin
        case "shoulderElevation": shoulderElevation
        case "ankleAngleMax": ankleAngleMax
        case "footVisible":
            isVisible(Joint.lAnkle, Joint.lHeel, Joint.lFoot) || isVisible(Joint.rAnkle, Joint.rHeel, Joint.rFoot) ? 1 : nil
        default: nil
        }
    }
}

struct RuleEngine {
    let rules: RuleSet

    var unsupported: Evaluation { single("unsupported") }

    private func single(_ key: String) -> Evaluation {
        let c = rules.codes[key]!
        return Evaluation(status: c.status, issues: [RuleIssue(code: c.code, status: c.status, textKey: c.text)])
    }

    func evaluate(_ exerciseId: String, _ pose: Pose?) -> Evaluation {
        guard let pose, pose.count >= rules.minLandmarks else { return single("noPerson") }
        guard let spec = rules.exercises[exerciseId] else { return single("unsupported") }
        if spec.requires.contains(where: { pose.metric($0) == nil }) { return single("poseUnclear") }
        let issues = spec.checks.compactMap { check -> RuleIssue? in
            guard let value = pose.metric(check.metric) else { return nil }
            let fails = (check.below.map { value < $0 } ?? false) || (check.above.map { value > $0 } ?? false)
            guard fails else { return nil }
            return RuleIssue(code: check.code, status: check.status, textKey: check.text,
                             argument: check.arg == true ? Int(value) : nil)
        }
        let worst = issues.map(\.status).max { $0.rank < $1.rank } ?? .ok
        return Evaluation(status: worst, issues: issues)
    }

    /// Progreso 0..1 de una repetición. `side` solo se usa en ejercicios por lado.
    func repProgress(_ exerciseId: String, _ pose: Pose, side: BodySide? = nil) -> Double? {
        guard let spec = rules.repCounting.exercises[exerciseId], (spec.perSide == true) == (side != nil) else { return nil }
        if let gate = spec.gate {
            guard let value = pose.metric(gate.metric) else { return nil }
            if value < (gate.min ?? -.infinity) || value > (gate.max ?? .infinity) {
                return gate.outside == "zero" ? 0 : nil
            }
        }
        let value: Double?
        if let side {
            switch spec.metric {
            case "kneeAngleSide": value = pose.kneeAngle(side)
            case "hipOutwardRatio": value = pose.hipOutwardRatio(side)
            case "forearmOutwardRatio":
                let range = spec.elbowFlexRange!
                value = pose.forearmOutwardRatio(side, flexRange: range[0]...range[1],
                                                 maxElbowOffset: spec.maxElbowOffsetHipWidths!)
            default: value = nil
            }
        } else {
            value = pose.metric(spec.metric)
        }
        return value.map { min(1, max(0, ($0 - spec.from) / (spec.to - spec.from))) }
    }
}
