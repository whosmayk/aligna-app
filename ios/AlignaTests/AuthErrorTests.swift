import FirebaseAuth
import XCTest
@testable import Aligna

final class AuthErrorTests: XCTestCase {
    private func map(_ code: AuthErrorCode) -> AuthError {
        FirebaseAuthService.authError(NSError(domain: AuthErrorDomain, code: code.rawValue))
    }

    func testFirebaseCodes() {
        XCTAssertEqual(map(.emailAlreadyInUse), .exists)
        XCTAssertEqual(map(.invalidCredential), .invalid)
        XCTAssertEqual(map(.networkError), .network)
        XCTAssertEqual(map(.tooManyRequests), .attempts)
        XCTAssertEqual(FirebaseAuthService.authError(NSError(domain: "otro", code: 1)), .unknown)
    }
}
