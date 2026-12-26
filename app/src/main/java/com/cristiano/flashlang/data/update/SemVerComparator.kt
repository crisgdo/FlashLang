package com.cristiano.flashlang.data.update

data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: List<String> = emptyList(),
) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        val majorDiff = major.compareTo(other.major)
        if (majorDiff != 0) return majorDiff

        val minorDiff = minor.compareTo(other.minor)
        if (minorDiff != 0) return minorDiff

        val patchDiff = patch.compareTo(other.patch)
        if (patchDiff != 0) return patchDiff

        if (preRelease.isEmpty() && other.preRelease.isEmpty()) return 0
        if (preRelease.isEmpty()) return 1
        if (other.preRelease.isEmpty()) return -1

        val maxLen = maxOf(preRelease.size, other.preRelease.size)
        for (index in 0 until maxLen) {
            val a = preRelease.getOrNull(index) ?: return -1
            val b = other.preRelease.getOrNull(index) ?: return 1
            if (a == b) continue

            val aNum = a.toLongOrNull()
            val bNum = b.toLongOrNull()
            return when {
                aNum != null && bNum != null -> aNum.compareTo(bNum)
                aNum != null -> -1
                bNum != null -> 1
                else -> a.compareTo(b)
            }
        }
        return 0
    }
}

object SemVerComparator {
    fun normalize(raw: String): String? {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").trim()
        return cleaned.takeIf { it.isNotEmpty() }
    }

    fun parse(raw: String): SemVer? {
        val normalized = normalize(raw) ?: return null
        val withoutBuild = normalized.substringBefore('+')
        if (withoutBuild.isEmpty()) return null

        val dashIndex = withoutBuild.indexOf('-')
        val corePart = if (dashIndex >= 0) withoutBuild.substring(0, dashIndex) else withoutBuild
        val prePart = if (dashIndex >= 0) withoutBuild.substring(dashIndex + 1) else ""

        val segments = corePart.split('.')
        if (segments.size !in 2..3) return null

        val major = segments[0].toIntOrNull() ?: return null
        val minor = segments[1].toIntOrNull() ?: return null
        val patch = if (segments.size == 3) {
            segments[2].toIntOrNull() ?: return null
        } else {
            0
        }
        if (major < 0 || minor < 0 || patch < 0) return null

        val preRelease = if (prePart.isNotBlank()) {
            prePart.split('.').filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        return SemVer(major = major, minor = minor, patch = patch, preRelease = preRelease)
    }

    fun compare(versionA: String, versionB: String): Int {
        val a = parse(versionA)
        val b = parse(versionB)
        if (a != null && b != null) return a.compareTo(b)
        val normA = normalize(versionA).orEmpty()
        val normB = normalize(versionB).orEmpty()
        return normA.compareTo(normB, ignoreCase = true)
    }

    fun isNewer(candidate: String, current: String): Boolean {
        val candidateVer = parse(candidate) ?: return false
        val currentVer = parse(current) ?: return false
        return candidateVer > currentVer
    }
}
