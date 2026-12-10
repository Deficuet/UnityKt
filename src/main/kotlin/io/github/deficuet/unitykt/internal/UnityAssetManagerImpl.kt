package io.github.deficuet.unitykt.internal

import io.github.deficuet.unitykt.ImportContext
import io.github.deficuet.unitykt.ReaderConfig
import io.github.deficuet.unitykt.UnityAssetManager
import io.github.deficuet.unitykt.internal.file.ResourceFile
import io.github.deficuet.unitykt.internal.file.SerializedFile
import io.github.deficuet.unitykt.internal.file.UnityVersion
import io.github.deficuet.unitykt.internal.file.UnityVersionInfo
import java.io.Closeable
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.stream.Collectors
import kotlin.io.path.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile

internal class UnityAssetManagerImpl(
    override val assetRootFolder: Path?,
    override val defaultReaderConfig: ReaderConfig,
    internal val debugOutput: (String) -> Unit,
    initialDefaultUnityVersion: String? = null
): UnityAssetManager {
    override val defaultUnityVersion: String? =
        initialDefaultUnityVersion?.trim()?.takeIf { it.isNotEmpty() }
    private val defaultUnityVersionInfo: UnityVersionInfo? =
        this.defaultUnityVersion?.let { UnityVersion.validateAndParse(it) }

    private fun resolveUnityVersion(local: String?): UnityVersionInfo? {
        val raw = local?.trim()?.takeIf { it.isNotEmpty() } ?: return defaultUnityVersionInfo
        return UnityVersion.validateAndParse(raw)
    }

    init { UnityAssetManager.managers.add(this) }

    private fun loadFileWithVersion(
        file: File,
        config: ReaderConfig,
        fallbackUnityVersion: UnityVersionInfo?
    ): ImportContext {
        if (!file.isFile) throw IllegalArgumentException("parameter \"file\" must be a file")
        return ImportContextImpl(file, this, config, fallbackUnityVersion).also {
            contexts[it.name] = it
        }
    }

    val assetFiles = mutableMapOf<String, SerializedFile>()
    val resourceFiles = mutableMapOf<String, ResourceFile>()
    override val contexts = mutableMapOf<String, ImportContext>()
    override val objectList get() = contexts.values.flatMap { context ->
        sequence {
            for (obj in context.objectMap) {
                if (obj.key != 1L) {
                    yield(obj.value)
                }
            }
        }
    }
    override val objectMap get() = objectList.groupBy { it.mPathID }

    override fun loadFromByteArray(
        data: ByteArray,
        name: String,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): ImportContext {
        return ImportContextImpl(
            data, name, this, config, resolveUnityVersion(defaultUnityVersion)
        ).also {
            contexts[it.name] = it
        }
    }
    override fun loadFile(file: String, config: ReaderConfig, defaultUnityVersion: String?) =
        loadFile(File(file), config, defaultUnityVersion)
    override fun loadFile(file: Path, config: ReaderConfig, defaultUnityVersion: String?) =
        loadFile(file.toFile(), config, defaultUnityVersion)
    override fun loadFile(
        file: File,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): ImportContext {
        return loadFileWithVersion(file, config, resolveUnityVersion(defaultUnityVersion))
    }
    override fun loadFiles(
        vararg files: String,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        return loadFiles(
            *Array(files.size) { File(files[it]) },
            config = config,
            defaultUnityVersion = defaultUnityVersion
        )
    }
    override fun loadFiles(
        vararg files: Path,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        return loadFiles(
            *Array(files.size) { files[it].toFile() },
            config = config,
            defaultUnityVersion = defaultUnityVersion
        )
    }
    override fun loadFiles(
        vararg files: File,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        val fallback = resolveUnityVersion(defaultUnityVersion)
        if (files.any { !it.isFile }) throw IllegalArgumentException("all elements in \"files\" must be file")
        return Array(files.size) {
            loadFileWithVersion(files[it], config, fallback)
        }
    }
    override fun loadFolder(folder: String, config: ReaderConfig, defaultUnityVersion: String?) =
        loadFolder(Path(folder), config, defaultUnityVersion)
    override fun loadFolder(folder: File, config: ReaderConfig, defaultUnityVersion: String?) =
        loadFolder(folder.toPath(), config, defaultUnityVersion)
    override fun loadFolder(
        folder: Path,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        val fallback = resolveUnityVersion(defaultUnityVersion)
        if (!folder.isDirectory()) throw IllegalArgumentException("parameter \"folder\" must be a directory")
        val files = Files.newDirectoryStream(folder).use { stream ->
            stream.filter { it.isRegularFile() }.toTypedArray()
        }
        return Array(files.size) { loadFileWithVersion(files[it].toFile(), config, fallback) }
    }
    override fun loadFolderRecursively(
        folder: String,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        return loadFolderRecursively(Path(folder), config, defaultUnityVersion)
    }
    override fun loadFolderRecursively(
        folder: File,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        return loadFolderRecursively(folder.toPath(), config, defaultUnityVersion)
    }
    override fun loadFolderRecursively(
        folder: Path,
        config: ReaderConfig,
        defaultUnityVersion: String?
    ): Array<ImportContext> {
        val fallback = resolveUnityVersion(defaultUnityVersion)
        if (!folder.isDirectory()) throw IllegalArgumentException("parameter \"path\" must be a directory")
        val files = Files.walk(folder).use {
            it.filter(Files::isRegularFile).collect(Collectors.toList()).toTypedArray()
        }
        return Array(files.size) { loadFileWithVersion(files[it].toFile(), config, fallback) }
    }

    internal val otherReaderList = mutableListOf<Closeable>()

    override fun close() {
        assetFiles.values.forEach { it.reader.close() }
        resourceFiles.values.forEach { it.reader.close() }
        otherReaderList.forEach { it.close() }
        assetFiles.clear()
        resourceFiles.clear()
        otherReaderList.clear()
        contexts.clear()
    }
}