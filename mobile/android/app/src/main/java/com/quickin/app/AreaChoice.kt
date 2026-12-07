package com.quickin.app

/**
 * The listing's AREA — one of the curated region chips, or "Other" with a name the host typed
 * ("Siwa", "Fayoum"). Typed areas are stored in the SAME `listings.region` column, so the create
 * POST and the edit PATCH just send the text as `region`; the server cleans it, folds spellings
 * onto an existing area and answers 400 `{error}` for a name it refuses.
 *
 * This is the Kotlin translation of `checkAreaName` / `normalizeAreaName` in the backend's
 * `src/lib/local/area-core.ts`. Keep [MAX_NAME_LENGTH], [MIN_NAME_LETTERS], the reserved words and
 * the ORDER of the checks in [check] in step with it — `AreaChoiceTest` is what notices drift.
 *
 * What is deliberately not here: `areaKey` folding, alias/merge resolution and curated matching
 * ("north coast" → North Coast). Those are database questions the server answers on the way in.
 */
object AreaChoice {

    /** Longest area name stored. Real places are short; this stops paste accidents. */
    const val MAX_NAME_LENGTH = 60

    /** Enough letters to be a place name. `A5` is a building, not an area. */
    const val MIN_NAME_LETTERS = 2

    /** The chip value meaning "Other — I'll type it". Never sent: it is itself a reserved name,
     *  so even a leak would be refused by the server rather than stored. */
    const val OTHER = "Other"

    /** Names a host may never type: they would collide with the catch-all "Other" rail entry.
     *  Compared by [matchKey], so "OTHER.", " others " and "اخرى" are all caught, as on the server. */
    private val RESERVED: Set<String> by lazy { setOf("other", "others", "أخرى").map { matchKey(it) }.toSet() }

    /** Same invisible set as [ResortChoice] / area-core.ts. */
    private val INVISIBLE = setOf(
        '­', '᠎', '​', '‌', '‍', '‎', '‏',
        '‪', '‫', '‬', '‭', '‮',
        '⁠', '⁡', '⁢', '⁣', '⁤', '﻿'
    )

    enum class Problem { REQUIRED, LETTERS, TOO_SHORT, RESERVED }

    /** Drop invisibles, collapse whitespace, trim, cap at [MAX_NAME_LENGTH]. Null when blank. */
    fun normalizeName(input: String?): String? {
        if (input == null) return null
        val cleaned = input
            .filterNot { it in INVISIBLE }
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .take(MAX_NAME_LENGTH)
            .trim()
        return cleaned.ifEmpty { null }
    }

    /** The first problem with a typed area, or null when it may be submitted. */
    fun check(input: String?): Problem? {
        val value = normalizeName(input) ?: return Problem.REQUIRED
        val letters = value.count { it.isLetter() }
        if (letters == 0) return Problem.LETTERS
        if (letters < MIN_NAME_LETTERS) return Problem.TOO_SHORT
        if (matchKey(value) in RESERVED) return Problem.RESERVED
        return null
    }

    /**
     * The `areaKey` of area-core.ts: accents and Arabic tashkeel/tatweel dropped, Arabic spelling
     * variants folded (أ إ آ ٱ → ا, ة → ه, ى → ي), lowercased, every run of non-letters/digits a
     * single '-', trimmed of '-'. Used here only for the reserved-name check.
     */
    internal fun matchKey(name: String?): String {
        val decomposed = java.text.Normalizer.normalize(
            (name ?: "").filterNot { it in INVISIBLE }, java.text.Normalizer.Form.NFKD
        )
        val folded = StringBuilder()
        for (ch in decomposed) {
            when {
                ch in '\u0300'..'\u036F' -> {}
                ch in '\u064B'..'\u0670' || ch == '\u065F' || ch == '\u0640' -> {}
                ch == '\u0622' || ch == '\u0623' || ch == '\u0625' || ch == '\u0671' -> folded.append('\u0627')
                ch == '\u0629' -> folded.append('\u0647')
                ch == '\u0649' -> folded.append('\u064A')
                else -> folded.append(ch)
            }
        }
        return folded.toString().lowercase()
            .replace(Regex("[^\\p{L}\\p{N}]+"), "-")
            .trim('-')
    }

    fun isValidName(input: String?): Boolean = check(input) == null

    /** True when [region] is one of the curated chips (any casing). */
    fun isCurated(region: String?, curated: List<String>): Boolean =
        region != null && curated.any { it.equals(region.trim(), ignoreCase = true) }

    /**
     * The `region` value to SEND for a chip choice: the curated chip as-is, or the host's typed
     * text (normalized) when the chip is [OTHER]. Null when nothing usable is chosen yet.
     */
    fun resolve(chip: String?, typed: String?): String? = when (chip) {
        null -> null
        OTHER -> if (check(typed) == null) normalizeName(typed) else null
        else -> chip
    }

    /** The problem blocking the step, or null. Only "Other" with a bad name is ever refused here;
     *  "no chip yet" is the caller's own needs-region message. */
    fun blocker(chip: String?, typed: String?): Problem? =
        if (chip == OTHER) check(typed) else null

    /**
     * Seed the picker from a stored region: a curated value (canonical spelling) → that chip; any
     * other non-blank text → [OTHER] with the text prefilled; blank → nothing picked.
     */
    fun seed(stored: String?, curated: List<String>): Pair<String?, String> {
        val value = stored?.trim().orEmpty()
        if (value.isEmpty()) return null to ""
        curated.firstOrNull { it.equals(value, ignoreCase = true) }?.let { return it to "" }
        return OTHER to value
    }
}
