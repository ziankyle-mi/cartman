package com.cartman.scanner.ocr

/**
 * Requires [requiredMatches] identical readings within [windowMs] before locking a price,
 * and clears the lock after [staleTimeoutMs] without a matching frame.
 */
class FrameStabilizer(
    private val requiredMatches: Int = 3,
    private val windowMs: Long = 1_000L,
    private val staleTimeoutMs: Long = 1_500L,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    private data class Reading(val cents: Long, val timestampMs: Long)

    private val recent = ArrayDeque<Reading>()
    private var lockedPriceCents: Long? = null
    private var lastLockedMatchMs: Long = 0L

    fun submit(candidateCents: Long?): Long? {
        val now = nowMs()
        while (recent.isNotEmpty() && now - recent.first().timestampMs > windowMs) {
            recent.removeFirst()
        }

        if (candidateCents != null) {
            recent.addLast(Reading(candidateCents, now))
            val matchCount = recent.count { it.cents == candidateCents }
            if (matchCount >= requiredMatches) {
                lockedPriceCents = candidateCents
                lastLockedMatchMs = now
            } else if (candidateCents == lockedPriceCents) {
                lastLockedMatchMs = now
            }
        }

        val currentLock = lockedPriceCents
        if (currentLock != null && now - lastLockedMatchMs > staleTimeoutMs) {
            lockedPriceCents = null
        }

        return lockedPriceCents
    }

    fun reset() {
        recent.clear()
        lockedPriceCents = null
        lastLockedMatchMs = 0L
    }
}
