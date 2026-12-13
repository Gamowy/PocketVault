# TcgScanner Agent Guide

## Testing

All automated tests run locally without an emulator or physical device. Instrumented (`androidTest`) suites are currently skipped.

- Run all local tests: `./gradlew :app:testDebugUnitTest`
- Generate local JaCoCo coverage report: `./gradlew :app:createDebugUnitTestCoverageReport`
- Full testing architecture, fakes, conventions, and suite inventory: [docs/testing.md](docs/testing.md)
