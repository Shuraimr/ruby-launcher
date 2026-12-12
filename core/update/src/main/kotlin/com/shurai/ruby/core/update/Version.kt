// Pure Kotlin semantic version parser and comparator for GitHub release tags (e.g. v0.1.0-beta.3).
// GitHub sürüm etiketleri (örn. v0.1.0-beta.3) için saf Kotlin sürüm ayrıştırıcı ve karşılaştırıcı.
package com.shurai.ruby.core.update

import java.util.Locale

data class Version(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: PreRelease? = null,
) : Comparable<Version> {

    data class PreRelease(
        val name: String,
        val number: Int? = null,
    ) : Comparable<PreRelease> {

        override fun compareTo(other: PreRelease): Int {
            val nameDiff = name.compareTo(other.name)
            if (nameDiff != 0) return nameDiff
            return when {
                number == other.number -> 0
                number == null -> -1
                other.number == null -> 1
                else -> number.compareTo(other.number)
            }
        }

        override fun toString(): String = if (number != null) "$name.$number" else name
    }

    val isPrerelease: Boolean get() = preRelease != null

    override fun compareTo(other: Version): Int {
        val majorDiff = major.compareTo(other.major)
        if (majorDiff != 0) return majorDiff
        val minorDiff = minor.compareTo(other.minor)
        if (minorDiff != 0) return minorDiff
        val patchDiff = patch.compareTo(other.patch)
        if (patchDiff != 0) return patchDiff

        // Stable release always outranks a prerelease of the same core version.
        // Aynı çekirdek sürümde kararlı sürüm her zaman ön sürümden büyüktür.
        return when {
            preRelease == null && other.preRelease == null -> 0
            preRelease == null -> 1
            other.preRelease == null -> -1
            else -> preRelease.compareTo(other.preRelease)
        }
    }

    override fun toString(): String = buildString {
        append(major).append('.').append(minor).append('.').append(patch)
        if (preRelease != null) {
            append('-').append(preRelease)
        }
    }

    companion object {
        // Accepts optional v/V prefix, 2- or 3-part core version, optional -name or -name.N prerelease, optional +build.
        // İsteğe bağlı v/V öneki, 2 veya 3 parçalı çekirdek sürüm, isteğe bağlı -ad veya -ad.N ön sürüm ve +build kabul eder.
        private val TAG_PATTERN = Regex(
            """^[vV]?(\d+)\.(\d+)(?:\.(\d+))?(?:-([a-zA-Z]+)(?:\.(\d+))?)?(?:\+[0-9A-Za-z.-]+)?$""",
        )

        /**
         * Parses a version tag, or returns null when the tag does not match (callers skip unparseable tags).
         * Sürüm etiketini ayrıştırır; eşleşmezse null döner (çağıranlar ayrıştırılamayan etiketleri atlar).
         */
        fun parse(raw: String): Version? {
            val match = TAG_PATTERN.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patchText = match.groupValues[3]
            val patch = if (patchText.isEmpty()) 0 else patchText.toIntOrNull() ?: return null

            val preName = match.groupValues[4]
            val preRelease = if (preName.isEmpty()) {
                null
            } else {
                val preNumText = match.groupValues[5]
                val preNum = if (preNumText.isEmpty()) null else preNumText.toIntOrNull() ?: return null
                PreRelease(name = preName.lowercase(Locale.ROOT), number = preNum)
            }

            return Version(
                major = major,
                minor = minor,
                patch = patch,
                preRelease = preRelease,
            )
        }
    }
}
