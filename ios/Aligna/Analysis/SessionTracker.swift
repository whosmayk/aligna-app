/// Evaluación y conteo de una sesión con cámara; misma lógica que `CameraSessionScreen.kt`.
struct SessionTracker {
    let exerciseId: String
    let engine: RuleEngine
    private(set) var reps = 0
    private var both = RepCounter()
    private var left = RepCounter()
    private var right = RepCounter()

    init(exerciseId: String, engine: RuleEngine) {
        self.exerciseId = exerciseId
        self.engine = engine
        let counting = engine.rules.repCounting
        both.highBand = counting.highBand; both.lowBand = counting.lowBand
        left = both
        right = both
    }

    mutating func update(_ pose: Pose?) -> Evaluation {
        let progressSpec = engine.rules.repCounting.exercises[exerciseId]
        var evaluation = engine.evaluate(exerciseId, pose)
        if evaluation.issues.isEmpty && progressSpec == nil && exerciseId != "plank" {
            evaluation = engine.unsupported
        }
        let valid = evaluation.status == .bad ? nil : pose
        if progressSpec?.perSide == true {
            both.update(nil)
            reps = left.update(valid.flatMap { engine.repProgress(exerciseId, $0, side: .left) })
                + right.update(valid.flatMap { engine.repProgress(exerciseId, $0, side: .right) })
        } else {
            left.update(nil)
            right.update(nil)
            reps = both.update(valid.flatMap { engine.repProgress(exerciseId, $0) })
        }
        return evaluation
    }
}

/// Suavizado exponencial de los puntos, igual que `PoseLandmarkerHelper.smoothPose`.
struct PoseSmoother {
    var alpha = 0.65
    private var previous: Pose?

    mutating func smooth(_ pose: Pose?) -> Pose? {
        guard let pose, let previous, previous.count == pose.count else {
            self.previous = pose
            return pose
        }
        func mix(_ new: Double, _ old: Double) -> Double { alpha * new + (1 - alpha) * old }
        let result = zip(pose, previous).map { new, old -> PosePoint in
            guard new.visibility >= 0.4, old.visibility >= 0.4 else { return new }
            var world = new.world
            if let a = new.world, let b = old.world { world = a * alpha + b * (1 - alpha) }
            return PosePoint(x: mix(new.x, old.x), y: mix(new.y, old.y), z: mix(new.z, old.z),
                             visibility: new.visibility, world: world)
        }
        self.previous = result
        return result
    }
}
