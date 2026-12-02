package com.quickin.app

/**
 * Profile completion (2026-12-02) — the Kotlin twin of the backend's `profile-completion-core.ts`.
 *
 * EVERY account, whenever it was created, must have a full name, a phone, an ID on file (pending
 * counts) and — approved hosts only — a payout destination. Until then the app holds the user on
 * the blocking "Complete your profile" screen (only the missing fields, plus a way out to their
 * existing bookings), and the API refuses booking, listing create/republish, comments and host
 * applications with `403 { code: "profile_incomplete", missing }`.
 *
 * Pure value logic — no Android framework, no org.json — so it runs on the desktop JVM
 * (ProfileCompletionRulesTest).
 */
enum class ProfileField(val wire: String) {
    FULL_NAME("full_name"),
    PHONE("phone"),
    ID_DOCUMENT("id_document"),
    PAYOUT("payout");

    companion object {
        fun fromWire(v: String?): ProfileField? = entries.firstOrNull { it.wire == v?.trim() }
    }
}

data class ProfileCompletion(
    val complete: Boolean = true,
    /** In form order ([ProfileField.entries]). */
    val missing: List<ProfileField> = emptyList()
) {
    /** The blocking "Complete your profile" screen is owed. */
    val needsCompletion: Boolean get() = !complete

    fun wants(field: ProfileField): Boolean = field in missing

    /** Comma-joined wire names — how the SharedPreferences cache stores [missing]. */
    fun missingCsv(): String = missing.joinToString(",") { it.wire }

    companion object {
        /**
         * Builds the state from raw JSON values. An absent `profile_complete` (an older backend)
         * reads as complete, so a missing field never locks anyone out; unknown names are dropped.
         */
        fun from(complete: Boolean?, missing: List<String>?): ProfileCompletion {
            val known = missing.orEmpty().mapNotNull(ProfileField::fromWire).toSet()
            return ProfileCompletion(
                complete = complete ?: true,
                missing = ProfileField.entries.filter { it in known }
            )
        }

        fun fromCsv(complete: Boolean, csv: String?): ProfileCompletion =
            from(complete, csv.orEmpty().split(',').filter { it.isNotBlank() })
    }
}

/** The API's refusal of a gated action. Switches on `code`, never the message. */
object ProfileIncompleteBlock {
    const val CODE = "profile_incomplete"

    fun matches(status: Int, code: String?): Boolean = status == 403 && code == CODE
}

/** Which completion screen the app holds the user on. The Google flow wins. */
enum class CompletionScreen {
    ACCOUNT, PROFILE;

    companion object {
        fun owed(identityNeedsCompletion: Boolean, profile: ProfileCompletion): CompletionScreen? = when {
            identityNeedsCompletion -> ACCOUNT
            profile.needsCompletion -> PROFILE
            else -> null
        }
    }
}
