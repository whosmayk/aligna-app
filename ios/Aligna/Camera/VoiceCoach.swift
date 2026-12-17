import AVFoundation

/// Avisos por voz con el sintetizador del sistema (sin red), como `VoiceCoach.kt`.
/// Limita cada mensaje por clave y deja 1,5 s entre avisos.
@MainActor
final class VoiceCoach {
    private let speaker: (String, Bool) -> Void
    private var canceler: () -> Void = {}
    private let now: () -> Date
    private var lastSpoken: [String: Date] = [:]
    private var lastAny = Date.distantPast
    private let synthesizer: AVSpeechSynthesizer?
    var enabled = true
    /// `false` si el teléfono no tiene voz para el idioma de la app.
    let engineOK: Bool

    /// Voz del sistema en el idioma de la app.
    convenience init() {
        self.init(voice: Self.voice(for: appLanguage))
    }

    private init(voice: AVSpeechSynthesisVoice?) {
        let synthesizer = AVSpeechSynthesizer()
        self.synthesizer = synthesizer
        engineOK = voice != nil
        now = Date.init
        canceler = { synthesizer.stopSpeaking(at: .immediate) }
        speaker = { text, flush in
            guard let voice else { return }
            if flush { synthesizer.stopSpeaking(at: .immediate) }
            let utterance = AVSpeechUtterance(string: text)
            utterance.voice = voice
            synthesizer.speak(utterance)
        }
    }

    /// Para pruebas: sin audio y con reloj propio.
    init(now: @escaping () -> Date, speaker: @escaping (String, Bool) -> Void,
         canceler: @escaping () -> Void = {}) {
        synthesizer = nil
        self.canceler = canceler
        engineOK = true
        self.now = now
        self.speaker = speaker
    }

    static func voice(for language: String) -> AVSpeechSynthesisVoice? {
        let preferred: [String]
        switch language {
        case "es": preferred = ["es-ES", "es-MX", "es-US"]
        case "pt": preferred = ["pt-BR", "pt-PT"]
        default: preferred = ["en-US", "en-GB"]
        }
        return preferred.lazy.compactMap { AVSpeechSynthesisVoice(language: $0) }.first
    }

    func start() {
        // Baja la música de otras apps mientras habla en lugar de cortarla.
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio, options: [.duckOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
    }

    /// Calla lo que esté hablando y descarta lo pendiente (p. ej. al empezar el descanso).
    func cancel() {
        canceler()
        lastAny = .distantPast
    }

    func stop() {
        synthesizer?.stopSpeaking(at: .immediate)
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    func say(_ text: String, key: String? = nil, minInterval: TimeInterval = 4, flush: Bool = false) {
        guard enabled, engineOK else { return }
        let key = key ?? text
        let time = now()
        if let last = lastSpoken[key], time.timeIntervalSince(last) < minInterval { return }
        if time.timeIntervalSince(lastAny) < 1.5 { return }
        lastSpoken[key] = time
        lastAny = time
        speaker(text, flush)
    }
}
