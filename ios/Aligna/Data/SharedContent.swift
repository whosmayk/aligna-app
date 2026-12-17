import Foundation

/// Lee la carpeta `shared/` del repo, copiada tal cual dentro de la app.
enum SharedContent {
    static func data(_ path: String, bundle: Bundle = .main) throws -> Data {
        guard let root = bundle.resourceURL else { throw CocoaError(.fileNoSuchFile) }
        return try Data(contentsOf: root.appendingPathComponent("shared/\(path)"))
    }

    static func decode<T: Decodable>(_ type: T.Type, _ path: String, bundle: Bundle = .main) throws -> T {
        try JSONDecoder().decode(type, from: data(path, bundle: bundle))
    }
}
