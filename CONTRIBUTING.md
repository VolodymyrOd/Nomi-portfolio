# Contributing

Issues and pull requests are welcome.

## Getting started

Follow [docs/building.md](docs/building.md). The demo build needs no accounts or keys, and it is
what CI builds.

## Before you open a pull request

```bash
./gradlew detekt testAndroidHostTest iosSimulatorArm64Test
```

- **Where code goes.** Read [docs/architecture.md](docs/architecture.md). A feature never depends on
  another feature or on `core:data`; `ArchitectureTest` will tell you if it does.
- **Screens** are a stateless `XxxScreen(state, onAction)` driven by a ViewModel, with light and
  dark `@Preview`s.
- **Logic** that decides something - scheduling, statistics, what to show next - belongs in
  `core:domain`, as plain Kotlin with a test.
- **Strings** go in `core/resources` in all three locales (English, Spanish, Ukrainian).
- **Style** is enforced by detekt and its ktlint rules. Fix findings rather than adding them to a
  baseline.
- **Commits** follow [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`,
  `refactor:`, `test:`, `build:`, `docs:`.

By contributing you agree that your contribution is licensed under the
[Apache License 2.0](LICENSE).
