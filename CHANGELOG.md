# Changelog

What changed in each release of `io.github.youndie:plakat-core`, and what a caller has to do to move
to it. The shape is [Keep a Changelog](https://keepachangelog.com/en/1.1.0/); versions follow
[Semantic Versioning](https://semver.org/) as it applies before 1.0: a minor release may break, and
when it does, its entry has an **Upgrading** part with the call before and after.

**For contributors.** A pull request that changes what a caller sees — a public declaration, a
default, a behaviour, the coordinates or the requirements — adds its line under
[Unreleased](#unreleased) in the same pull request. A change that renames or reorders anything
public says so under **Upgrading**, in source *and* in bytecode. The ABI dumps in
`plakat-core/api/` show what changed; this file says it in words. The release pull request (the one
that moves the version head in `gradle.properties` to the release) renames `Unreleased` to the
version and its date and opens a new, empty `Unreleased` above it.

## [Unreleased]

## [0.2.0] — 2026-12-17

0.2.0 and not 0.1.1: `PlakatTextField`'s signature changed, so code compiled against 0.1.0 does not
link against it. Nothing else in the public API changed.

Requirements: Compose Multiplatform **1.13.0** (was 1.12.2) and Kotlin stdlib 2.5.0 (was 2.4.20),
both pulled in by the POM; the kit is compiled with Kotlin 2.5.0. An Android consumer compiles
against **API 37.1**, which Compose 1.13's androidx artefacts ask for in their AAR metadata. Java 21
and the targets (desktop, Android, iosArm64, iosSimulatorArm64, wasmJs) are unchanged.

### Upgrading

- **`PlakatTextField(visualTransformation: VisualTransformation = VisualTransformation.None)` is
  now `PlakatTextField(outputTransformation: OutputTransformation? = null)`**
  ([#43](https://github.com/youndie/plakat-ui/pull/43)). Compose 1.13 deprecates the value-based
  `BasicTextField`, `VisualTransformation` and `OffsetMapping`, and the field moved to a
  `TextFieldState` inside. A call that did not pass `visualTransformation` compiles unchanged, but
  is binary-incompatible: the method's JVM descriptor and the klib signature changed, so code
  compiled against 0.1.0 has to be recompiled. A call that passed one moves to
  `androidx.compose.foundation.text.input.OutputTransformation`:

  ```kotlin
  // 0.1.0
  PlakatTextField(value, onValueChange, visualTransformation = PasswordVisualTransformation())
  // 0.2.0 — a password field is a mask in an OutputTransformation
  object Mask : OutputTransformation {
      override fun TextFieldBuffer.transformOutput() {
          replace(0, length, "•".repeat(length))
      }
  }
  PlakatTextField(value, onValueChange, outputTransformation = Mask)
  ```

  The `value: String` / `onValueChange: (String) -> Unit` API stays: every edit reaches
  `onValueChange` inside the edit, and a caller's value that differs is written back, the caret kept
  where the edit left it. `keyboardActions` keeps its type; the field runs the action for
  `keyboardOptions`' IME action, Done for a single line when none is given.

### Removed

- The `ComposableSingletons$PlakatTopAppBarKt` class leaves the desktop and Android ABI dumps: the
  Compose compiler in Kotlin 2.5 no longer generates `ComposableSingletons` classes. It was
  compiler-generated and never API; nothing a caller wrote names it.

## [0.1.0] — 2026-12-03

The first release on Maven Central ([B-86](docs/backlog/B-86-release-0-1-0-on-central.md)). This file
starts after it.
