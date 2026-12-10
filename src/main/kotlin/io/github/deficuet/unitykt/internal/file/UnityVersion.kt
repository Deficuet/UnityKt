package io.github.deficuet.unitykt.internal.file

internal data class UnityVersionInfo(
    val raw: String,
    val version: IntArray,
    val buildType: BuildType
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as UnityVersionInfo

        if (raw != other.raw) return false
        if (!version.contentEquals(other.version)) return false
        if (buildType != other.buildType) return false

        return true
    }

    override fun hashCode(): Int {
        var result = raw.hashCode()
        result = 31 * result + version.contentHashCode()
        result = 31 * result + buildType.hashCode()
        return result
    }
}

internal object UnityVersion {
    private val buildTypeRegex = Regex("""([^\d.])""")
    private val versionSplitRegex = Regex("""\D""")

    /**
     * Parses a version string without validating its shape.
     * The caller must ensure [raw] is not blank.
     */
    fun parse(raw: String): UnityVersionInfo {
        val version = versionSplitRegex.split(raw)
            .filter { it.isNotEmpty() }
            .let { digits -> IntArray(digits.size) { digits[it].toInt() } }
        val buildType = buildTypeRegex.findAll(raw).iterator().let {
            BuildType(if (it.hasNext()) it.next().value else "")
        }
        return UnityVersionInfo(raw, version, buildType)
    }

    /**
     * Validates and parses a user-provided default version string.
     */
    fun validateAndParse(raw: String): UnityVersionInfo {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) {
            "defaultUnityVersion must not be blank"
        }
        val info = parse(trimmed)
        require(info.version.isNotEmpty()) {
            "defaultUnityVersion \"$raw\" does not contain a numeric version"
        }
        require(info.version[0] > 0) {
            "defaultUnityVersion \"$raw\" must have a positive major version"
        }
        return info
    }

    /**
     * A version is treated as stripped when its first three components are all zero.
     * Missing components are treated as zero.
     */
    fun isStripped(version: IntArray): Boolean = version.take(3).all { it == 0 }
}
