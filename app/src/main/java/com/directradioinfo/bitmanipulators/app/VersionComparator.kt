package com.directradioinfo.bitmanipulators.app

object VersionComparator {

    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
        val latest = normalize(latestRaw)
        val current = normalize(currentRaw)
        if (latest.isEmpty() || latest == current) return false

        val latestBase = latest.substringBefore('-').substringBefore('+')
        val currentBase = current.substringBefore('-').substringBefore('+')

        val latestParts = latestBase.split('.').mapNotNull { it.toIntOrNull() }
        val currentParts = currentBase.split('.').mapNotNull { it.toIntOrNull() }
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }

        // Same numeric base: stable release (no '-') is newer than pre-release
        val latestIsPre = latest.contains('-')
        val currentIsPre = current.contains('-')
        return currentIsPre && !latestIsPre
    }
}
