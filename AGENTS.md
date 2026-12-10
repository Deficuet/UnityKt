# AGENTS.md

UnityKt is a read-only Unity asset-bundle / serialized-file reader library in Kotlin/JVM. Public API lives under `src/main/kotlin/io/github/deficuet/unitykt/`; user-facing usage docs are in `README.md`.

## Build and verification
- Build: `./gradlew build` (Windows: `gradlew.bat build`). Gradle 8.3 wrapper, Kotlin 1.8.21; use JDK 11 (what JitPack uses) or 17.
- There are no tests: `src/test/kotlin` and `src/test/resources` are empty. `./gradlew test` proves nothing — add JUnit 5 tests there when verifying behavior.
- No `application`/`run` plugin, so `./gradlew run` fails. The untracked `src/main/kotlin/io/github/deficuet/unitykt/main.kt` is a local scratch file (ignored by `main.*` in `.gitignore`), not a repo entrypoint.
- `example/` (~55 MB) holds real `.aab`/bundle fixtures for manual experiments only. None of them have a stripped Unity version, and no test references them.
- Release version is set in `build.gradle` (`0.1.0_alpha.15`). Publishing is via JitPack (`jitpack.yml` pins JDK 11); there is no CI workflow.
- No lint/format/typecheck tooling (no ktlint, detekt, spotless, or CI config).

## Object model: where changes go
Support for each Unity class is split across four places. Match the existing pattern:
1. `src/main/kotlin/.../classes/<Name>.kt` — public interface; properties are named `mXxx` to mirror Unity fields. Related enums/data interfaces also live in `classes/`.
2. `src/main/java/.../internal/impl/<Name>Fields.java` — package-private `fmXxx` storage. Hand-written, not generated. It extends the **parent type's Kotlin `*Impl` class**, forming an alternating chain (e.g. `GameObjectImpl : GameObjectFields : EditorExtensionImpl`).
3. `src/main/kotlin/.../internal/impl/<Name>Impl.kt` — `internal class NameImpl(...) : Name, NameFields(...)`; parses bytes in `read()` (call `super.read()` first).
4. `src/main/kotlin/.../internal/file/SerializedFile.kt` — add `ClassIDType.<Name> -> NameImpl(this, info)` to the `when (info.type)` factory. Unhandled IDs fall back to `UnityObjectImpl` (metadata/type-tree only).

- Parsing is lazy: `read()` runs on the first access to a non-metadata property. Every such getter starts with `checkInitialize()`; metadata getters (`mPathID`, `unityVersion`, `assetFile`, `type`, ...) intentionally do not. Preserve this in new properties.
- `read()` must follow Unity serialization order and version gates exactly. Use `ObjectReader` helpers (`readInt32`, `skip`, `alignStream`, `readArrayOf`, ...) instead of manual buffers.
- Version checks compare `IntArray`s via the custom operator in `util/utils.kt`: `version >= intArrayOf(2020, 3, 31)` or `version[0] >= 2020`. Import `io.github.deficuet.unitykt.util.compareTo` unless the file already wildcard-imports `util.*`.
- Resolve references with `PPtr.safeGetObj()` / `getObj()` (see `pptr/PPtr.kt`) so cross-file dependencies are found; the manager's optional `assetRootFolder` enables dependency lookup.
- Unity version fallback: `internal/file/UnityVersion.kt` parses and validates version strings; a version is stripped when the string is blank or its first three components are all zero.
- `SerializedFile.applyFallbackUnityVersion()` reads `ImportContextImpl.fallbackUnityVersion` right after the header version and replaces `unityVersion` / `version` / `buildType` only when stripped. Precedence: per-load non-blank `defaultUnityVersion` > manager default; a valid file version always wins. Keep this out of `ReaderConfig`; it is not a reader-offset concern.
- Public API changes should also update `README.md`; it is the user-facing API reference.

## Native texture decoder
- `src/main/resources/TextureDecoder.dll` is a prebuilt Windows x64 JNI library loaded by `extension/TextureDecoder.java`. Compressed formats (DXT/ETC/ASTC/PVRTC/...) throw `UnsatisfiedLinkError` on non-Windows; uncompressed formats decode in Kotlin.
- C++ sources and build live in `TextureDecoderNative/` (CMake + MSVC) and are not part of Gradle. `CMakeLists.txt` hardcodes a Windows JDK 17 include path — update it before building. `header.bat` regenerates the JNI header after changing native method declarations.

## Repo gotchas
- `.gitignore` excludes `.github/`, `build/`, and `main.*`. Adding a workflow requires `git add -f`; the existing issue template is already tracked.
- The checkout has CRLF/LF line-ending mismatch (the git index is LF, many working-tree files are CRLF), so `git diff` may report whole-file changes. Inspect real edits with `git diff --ignore-space-at-eol`; do not commit whitespace-only churn.
- Root `build/` also contains a CMake native build tree (`CMakeCache.txt`, `*.vcxproj`) alongside Gradle output; `./gradlew clean` deletes it. Prefer configuring native builds in `TextureDecoderNative/build/` (also gitignored).
