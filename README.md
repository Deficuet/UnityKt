# UnityKt
[![](https://jitpack.io/v/Deficuet/UnityKt.svg)](https://jitpack.io/#Deficuet/UnityKt)

A read-only Unity asset extractor for Kotlin, based on [AssetStudio](https://github.com/Perfare/AssetStudio) and inspired by [UnityPy](https://github.com/K0lb3/UnityPy).

All C++ code used to decode compressed textures comes from [AssetStudio/Texture2DDecoderNative](https://github.com/Perfare/AssetStudio/tree/master/Texture2DDecoderNative).

The [7-Zip LZMA SDK](https://www.7-zip.org/sdk.html) is included to decompress bundle files.

**If you encounter an error and want to open an issue, please attach the asset files as well.**

**Many features are not fully tested yet.**

## Features
- Loading
  - File(s).
  - A folder:
    - Files directly under the folder only, or
    - All reachable files under the folder, recursively.
  - A `ByteArray` containing the bytes of an asset bundle.
    - A `String` is required as the identifier ("file name") of the `ByteArray`.
- `UnityAssetManager`
  - The entry point for loading objects. It contains all objects read from all files loaded through it, except `AssetBundle` objects.
  - Use `UnityAssetManager.new(...)` with the parameters `assetRootFolder`, `readerConfig`, `debugOutput` and `defaultUnityVersion`.
    - `assetRootFolder` is optional (nullable) and can be a `java.io.File`, a `java.nio.file.Path` or a `String`. When present, it is used by `PPtr` to look up objects according to the `mDependencies` of the file's `AssetBundle` object.
    - `readerConfig` is the default loading configuration and is also optional.
    - `debugOutput` is a lambda that receives a `String`. It can be used to redirect debug messages. By default, it does nothing.
    - `defaultUnityVersion` is an optional fallback Unity version (see "Default Unity Version" below).
- Loading configurations
  - When loading file(s), a folder or a `ByteArray`, an optional `ReaderConfig` can be passed to override the configuration given to the manager. If no config is passed, the manager's configuration is used.
  - The configuration is applied **before** loading.
  - `offsetMode` - `MANUAL` or `AUTO`; default: `MANUAL`.
    - With `AUTO`, all `\x00` bytes at the beginning of the file are ignored and reading starts at the first non-zero byte. `manualOffset` is ignored in this mode.
    - With `MANUAL`, the number of bytes to ignore is controlled by `manualOffset`.
  - `manualOffset`: `Long`; default: `0`.
    - The number of bytes to ignore at the beginning of the file, regardless of whether they are `\x00`.
    - This property only applies in `OffsetMode.MANUAL` mode and is ignored in `AUTO` mode.
    - For example, if an asset bundle has 1024 bytes of useless non-zero data at the beginning, set `offsetMode` to `MANUAL` and `manualOffset` to 1024 to skip them.
- Default Unity Version
  - Some asset bundles have a stripped Unity version in their serialized file header (for example, `0.0.0`). Without a real version, version-gated field parsing may produce incorrect results.
  - Pass `defaultUnityVersion` to `UnityAssetManager.new(...)` to set a manager-wide fallback, and/or to any `load*` method to override it for that call.
  - A file's own version always wins when it is valid. The fallback is used only when the file version is stripped: the version string is blank or its first three components are all zero.
  - A per-call value overrides the manager default. `null` or a blank string means "use the manager default".
  - Non-blank values are validated immediately. A value that cannot be parsed as a Unity version, or whose major version is not positive, throws `IllegalArgumentException`.
  - If a file is stripped and no fallback is configured, a warning is sent to `debugOutput`.
  ```kotlin
  UnityAssetManager.new(defaultUnityVersion = "2021.3.4f1").use { manager ->
      // Uses the manager default fallback when needed.
      manager.loadFolder("C:/path/to/bundles")

      // Overrides the fallback for this call only.
      manager.loadFile("C:/path/to/other.bundle", defaultUnityVersion = "2019.4.40f1")
  }
  ```
- `ImportContext`
  - For each loaded file, an `ImportContext` with the file name and directory is returned. It contains all objects read from that file.
  - When loading files or folders, an array of `ImportContext` is returned.
  - Call `close()` to close and release the resources used by the manager, or call the static `UnityAssetManager.closeAll()` to release resources used by **all** manager instances. `UnityAssetManager` implements `Closeable`, so Kotlin's `use` extension can be used.
- Object reading
  - A `UnityObject`'s data is not read until one of its properties is accessed.
    - Accessing metadata properties does not initialize the object.
      - Examples include `mPathID`, `unityVersion`, `type`, `platform` and `serializedType`. These fields are stored in the metadata region. See the [UnityObject class](https://github.com/Deficuet/UnityKt/blob/main/src/main/kotlin/io/github/deficuet/unitykt/classes/UnityObject.kt).
- Shortcuts
  - See [utils.kt](https://github.com/Deficuet/UnityKt/blob/main/src/main/kotlin/io/github/deficuet/unitykt/utils.kt) and [PPtr.kt](https://github.com/Deficuet/UnityKt/blob/main/src/main/kotlin/io/github/deficuet/unitykt/pptr/PPtr.kt).
  - Always use `PPtr<T>.safeGetObj()` or `PPtr<T>.getObj()` to resolve an object, or `PPtr<*>.safeGetAs<T>()` / `PPtr<*>.getAs<T>()` to resolve and cast it.

## Export
Objects that can export data currently include:

- `Mesh`
  - `exportString()` - A string with the same content as exporting the mesh to an `.obj` file with [AssetStudio](https://github.com/Perfare/AssetStudio).
  - `exportVertices()` - The data of lines starting with `v`, grouped by `Vector3`.
  - `exportUV()` - The data of lines starting with `vt`, grouped by `Vector2`. Only `mUV0` is exported.
  - `exportNormals()` - The data of lines starting with `vn`, grouped by `Vector3`.
  - `exportFaces()` - The data of lines starting with `f`, grouped by `Vector3`.
- `Texture2D`
  - `getRawData()` - Returns the compressed texture data as a `ByteArray`.
  - `getDecompressedData()` - The decoded image data as a `ByteArray`. It can be used to create an image directly. The color channels are `BGRA` and the array size is `mWidth * mHeight * 4`.
  - `getImage()` - A `BufferedImage` created from the decompressed data. **The image is usually stored upside down.**
  - If the texture format is unsupported, `getDecompressedData()` and `getImage()` return `null`.
- `Sprite`
  - `getImage()` - A `BufferedImage` cropped from a `Texture2D` image. Returns `null` if the `Texture2D` object is not found or its format is unsupported.
    - The `SpritePackingMode.Tight` packing mode is not supported yet.
- `TextAsset`
  - `getText(charset)` - Exports the object's content as a `String`. A `Charset` can be passed as a parameter; the default is `Charsets.UTF_8`.
- `Shader`
  - `exportToString()` - Exports the shader as a `String`. **Includes SPIR-V shader data (experimental).**
- `AudioClip` and `VideoClip`
  - `getRawData()` - Returns the raw data as a `ByteArray`. Export functions for these types are not implemented yet.
- All objects
  - `toTypeTreeJson()` - A [JSONObject](https://stleary.github.io/JSON-java/org/json/JSONObject.html) containing all properties, including properties that are not implemented yet. The result can be `null`.
    - It may throw an exception for some object types, such as `Font`, because of unresolved issues.

## Build/Installation
The project uses Kotlin 1.8.21 and the Gradle 8.3 wrapper. JitPack builds it with JDK 11 (`jitpack.yml`).

<ins>**Note:**</ins> Decoding compressed `Texture2D` formats that call the native library is supported on <ins>Windows 64-bit JVM</ins> **only**.

- ### Gradle
```gradle
allprojects {
    repositories {
        ...
        maven { url 'https://jitpack.io' }
    }
}

dependencies {
    implementation 'com.github.Deficuet:UnityKt:{version}'
}
```
- ### Maven
```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.github.Deficuet</groupId>
    <artifactId>UnityKt</artifactId>
    <version>{version}</version>
</dependency>
```
- ### SBT
```sbt
resolvers += "jitpack" at "https://jitpack.io"

libraryDependencies += "com.github.Deficuet" % "UnityKt" % "{version}"
```
- ### Leiningen
```
:repositories [["jitpack" "https://jitpack.io"]]

:dependencies [[com.github.Deficuet/UnityKt "{version}"]]
```

## Example
Reading a `Texture2D` object and saving it as an image:

```kotlin
import io.github.deficuet.unitykt.*
import io.github.deficuet.unitykt.classes.*
import io.github.deficuet.unitykt.pptr.*
import java.io.File
import javax.imageio.ImageIO

fun main() {
    UnityAssetManager.new().use { manager ->
        val context: ImportContext = manager.loadFile("C:/path/to/AssetBundle.aab")

        // If there is no Texture2D object, an IndexOutOfBoundsException is thrown.
        // Use firstOfOrNull<>() if the object's existence is not guaranteed.
        // The data of this Texture2D has not been read yet.
        val texture: Texture2D = context.objectList.firstObjectOf<Texture2D>()

        // The object data is initialized when its properties are accessed.
        texture.getImage()?.let {
            ImageIO.write(it, "png", File("C:/path/to/texture.png"))
        }

        // The manager is closed automatically at the end of the 'use' block.
    }

    // Instantiate another manager.
    UnityAssetManager.new(
        assetRootFolder = "C:/path/to/asset/system/root/folder",
        readerConfig = ReaderConfig(OffsetMode.AUTO),
        defaultUnityVersion = "2021.3.4f1"
    ).use { manager ->
        // The new config with mode MANUAL and offset 217 is used instead of the
        // manager's default config. Files and objects loaded by this manager are
        // not visible to previously created managers.
        val context = manager.loadFolder(
            "C:/foo/bar",
            ReaderConfig(OffsetMode.MANUAL, 217)
        )

        // The manager holds all objects loaded through it, except AssetBundle
        // objects, whose PathID is usually (always?) 1.
        println(manager.objectList.firstObjectOf<Shader>().exportToString())

        context.objectMap.getAs<Material>(4054671897103428721)      // Map<Long, UnityObject>.getAs<T : UnityObject>(pathId: Long): T
                                                                    // or .safeGetAs<T : UnityObject>(pathId: Long): T?
            .mSavedProperties.mTexEnvs.values.first()[0].mTexture   // PPtr<Texture>
            .safeGetObj()       // If PPtr cannot find the object in the same assetFile (SerializedFile)
                                // or in other loaded assetFiles, it returns null.
                                // Don't forget to load all dependencies first.
            ?.safeCast<Texture2D>()?.getImage()?.let { image ->
                ImageIO.write(image, "png", File("C:/path/to/other-texture.png"))
            }
    }
}
```

## Changelog
- ### 2026.12
  - Added `defaultUnityVersion` to `UnityAssetManager.new(...)` and all `load*` methods. It is used as a fallback when a serialized file's own Unity version is stripped.
  - Made the `ReaderConfig` constructor public.
  - Updated the README to match the current API.
- ### 2024.01.02
  - Refactor.
  - Renamed `Object` to `UnityObject`.
  - Fixed some errors and incorrect behavior in `Matrix4x4` and `PPtr`.
  - Removed the `Font` implementation because of unresolved errors.
  - Extended some fields for `GameObject` and `VideoClip`.
  - ...and many other changes.
- ### 2022.12.25
  - Added the `Canvas` object, tested on version 2018.4.34f1. Stability on other versions is not guaranteed.
- ### 2022.12.23
  - Caught up with the latest AssetStudio version. Tried to optimize memory use and redesigned some structures.
- ### 2022.02.20
  - Published on JitPack.
- ### 2022.02.19
  - Added export functions for `MonoBehaviour`, `TextAsset` and `Shader`.
  - Changed `AssetManager` from an object singleton to an instance class.
