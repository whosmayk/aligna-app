/// Reglas de mezcla de `AccountSyncRepository.kt`, sin Firebase para poder probarlas.
enum SyncMerge {
    enum Direction: Equatable { case pull, push, none }

    /// Gana el más reciente. Si solo hay uno de los dos, se copia al otro lado.
    static func direction(localUpdatedAt: Int64?, remoteUpdatedAt: Int64?) -> Direction {
        switch (localUpdatedAt, remoteUpdatedAt) {
        case (nil, nil): .none
        case (nil, _): .pull
        case (_, nil): .push
        case let (local?, remote?): remote > local ? .pull : .push
        }
    }

    static func parseIds(_ csv: String) -> [String] {
        csv.split(separator: ",").map(String.init).filter { !$0.isEmpty }
    }

    static func parseDays(_ csv: String) -> Set<Int> {
        Set(csv.split(separator: ",").compactMap { Int($0) })
    }

    static func csv(_ days: Set<Int>) -> String { days.sorted().map(String.init).joined(separator: ",") }
}
