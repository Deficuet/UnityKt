package io.github.deficuet.unitykt

import io.github.deficuet.unitykt.classes.AssetBundle
import io.github.deficuet.unitykt.classes.UnityObject
import io.github.deficuet.unitykt.internal.UnityAssetManagerImpl
import io.github.deficuet.unitykt.pptr.PPtr
import java.io.Closeable
import java.io.File
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.isDirectory

interface UnityAssetManager: Closeable {
    val assetRootFolder: Path?
    val defaultReaderConfig: ReaderConfig

    /**
     * Fallback Unity version used when a loaded serialized file has a stripped
     * version (a blank version string or first three components all zero).
     * Non-blank per-load `defaultUnityVersion` arguments override this value.
     */
    val defaultUnityVersion: String?

    /**
     * All file contexts loaded.
     */
    val contexts: Map<String, ImportContext>

    /**
     * All Objects loaded except [AssetBundle]
     */
    val objectList: List<UnityObject>

    /**
     * Multi-dictionary of objects associated with their mPathID
     */
    val objectMap: Map<Long, List<UnityObject>>

    /**
     * @param data Bytes of an AssetBundle file.
     * @param name A string used as the "file name" of these bytes.
     * @param config To set [offsetMode][ReaderConfig.offsetMode]
     *  and [manualOffset][ReaderConfig.manualOffset] **before** reading.
     * @param defaultUnityVersion Fallback version used when the file version is
     *  stripped. Overrides the manager's default when not null or blank.
     * @return An [ImportContext] for the bytes.
     */
    fun loadFromByteArray(
        data: ByteArray,
        name: String,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): ImportContext

    /**
     * @param file The **file** path.
     * @param config To set [offsetMode][ReaderConfig.offsetMode]
     *  and [manualOffset][ReaderConfig.manualOffset] **before** reading.
     * @param defaultUnityVersion Fallback version used when the file version is
     *  stripped. Overrides the manager's default when not null or blank.
     * @return An [ImportContext] for this file.
     * @throws IllegalArgumentException If [file] does not point to a file.
     */
    fun loadFile(
        file: String,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): ImportContext
    /**
     * @see loadFile
     */
    fun loadFile(
        file: Path,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): ImportContext
    /**
     * @see loadFile
     */
    fun loadFile(
        file: File,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): ImportContext

    /**
     * @param files Arbitrary number of **file** paths.
     * @param config To set [offsetMode][ReaderConfig.offsetMode]
     *  and [manualOffset][ReaderConfig.manualOffset] **before** reading for all files.
     * @param defaultUnityVersion Fallback version used when a file version is
     *  stripped. Overrides the manager's default when not null or blank.
     * @return An [Array] of [ImportContext] for each file.
     * @throws IllegalArgumentException If any of [files] does not point to a file.
     */
    fun loadFiles(
        vararg files: String,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>
    /**
     * @see loadFiles
     */
    fun loadFiles(
        vararg files: Path,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>
    /**
     * @see loadFiles
     */
    fun loadFiles(
        vararg files: File,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>

    /**
     * @param folder The **folder** path.
     * @param config To set [offsetMode][ReaderConfig.offsetMode]
     *  and [manualOffset][ReaderConfig.manualOffset] **before** reading for all files.
     * @param defaultUnityVersion Fallback version used when a file version is
     *  stripped. Overrides the manager's default when not null or blank.
     * @return An [Array] of [ImportContext] for each file under this folder.
     * Files in subfolders are excluded.
     * @throws IllegalArgumentException If [folder] does not point to a folder.
     */
    fun loadFolder(
        folder: String,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>
    /**
     * @see loadFolder
     */
    fun loadFolder(
        folder: File,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>
    /**
     * @see loadFolder
     */
    fun loadFolder(
        folder: Path,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>

    /**
     * @param folder The **folder** path.
     * @param config To set [offsetMode][ReaderConfig.offsetMode]
     *  and [manualOffset][ReaderConfig.manualOffset] **before** reading for all files.
     * @param defaultUnityVersion Fallback version used when a file version is
     *  stripped. Overrides the manager's default when not null or blank.
     * @return An [Array] of [ImportContext] for **all** reachable files under this folder.
     * @throws IllegalArgumentException If [folder] does not point to a folder.
     */
    fun loadFolderRecursively(
        folder: String,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>
    /**
     * @see loadFolderRecursively
     */
    fun loadFolderRecursively(
        folder: File,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>
    /**
     * @see loadFolderRecursively
     */
    fun loadFolderRecursively(
        folder: Path,
        config: ReaderConfig = defaultReaderConfig,
        defaultUnityVersion: String? = null
    ): Array<ImportContext>

    companion object {
        /**
         * @param assetRootFolder The root folder of a Unity asset bundle system.
         *  This will be used by [PPtr] to find dependency objects.
         * @param readerConfig The default loading configuration.
         * @param debugOutput Receives debug messages. Does nothing by default.
         * @param defaultUnityVersion Fallback Unity version used when a loaded
         *  serialized file has a stripped version. Non-blank per-load values override it.
         */
        fun new(
            assetRootFolder: String,
            readerConfig: ReaderConfig = ReaderConfig.default,
            debugOutput: (String) -> Unit = {  },
            defaultUnityVersion: String? = null
        ): UnityAssetManager {
            return new(Path(assetRootFolder), readerConfig, debugOutput, defaultUnityVersion)
        }
        /**
         * @see new
         */
        fun new(
            assetRootFolder: File,
            readerConfig: ReaderConfig = ReaderConfig.default,
            debugOutput: (String) -> Unit = {  },
            defaultUnityVersion: String? = null
        ): UnityAssetManager {
            return new(assetRootFolder.toPath(), readerConfig, debugOutput, defaultUnityVersion)
        }
        /**
         * @see new
         */
        fun new(
            assetRootFolder: Path? = null,
            readerConfig: ReaderConfig = ReaderConfig.default,
            debugOutput: (String) -> Unit = {  },
            defaultUnityVersion: String? = null
        ): UnityAssetManager {
            if (assetRootFolder?.isDirectory() == false) {
                throw IllegalArgumentException("$assetRootFolder is not a valid folder")
            }
            return UnityAssetManagerImpl(
                assetRootFolder, readerConfig, debugOutput, defaultUnityVersion
            )
        }

        internal val managers = mutableListOf<UnityAssetManager>()

        fun closeAll() {
            managers.forEach { it.close() }
            managers.clear()
        }
    }
}

data class ReaderConfig(
    /**
     * @see [OffsetMode]
     */
    val offsetMode: OffsetMode = OffsetMode.MANUAL,

    /**
     * Skip specific number of bytes before reading.
     *
     * Works under [OffsetMode.MANUAL] mode.
     */
    val manualOffset: Long = 0
) {
    companion object {
        val default = ReaderConfig()
    }
}

enum class OffsetMode {
    MANUAL,

    /**
     * Stream will seek automatically to the first non-zero byte.
     */
    AUTO
}