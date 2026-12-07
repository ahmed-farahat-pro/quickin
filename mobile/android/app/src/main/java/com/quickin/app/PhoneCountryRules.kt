package com.quickin.app

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/**
 * Countries and their dialing codes, for the country-code picker in front of every phone field:
 * sign-up (Guest and Host), "Complete your account", the host application and profile settings.
 *
 * The Kotlin twin of the web's `src/lib/local/phone-country-core.ts` (and iOS
 * `PhoneCountryRules.swift`) — same table, same split/join, same search ranking. The picker never
 * changes what is stored: the field still hands its form one string, `+<dial> <national>`, and
 * [PhoneRules.normalize] / the backend's `normalizePhone` decide what that becomes (an Egyptian
 * mobile lands as `01012345678` exactly as if it had been typed in full).
 *
 * Pure JVM, so `./gradlew testDebugUnitTest` covers it without an emulator.
 */
object PhoneCountryRules {

    /** ISO 3166-1 alpha-2 + dialing code without `+` (NANP members carry their area code). */
    data class DialCountry(val iso: String, val dial: String)

    /** Pinned to the top of the list and selected on an empty field. */
    const val DEFAULT_ISO = "EG"

    private val TABLE = """
        AF 93,AX 358,AL 355,DZ 213,AS 1684,AD 376,AO 244,AI 1264,AG 1268,AR 54,AM 374,AW 297,
        AU 61,AT 43,AZ 994,BS 1242,BH 973,BD 880,BB 1246,BY 375,BE 32,BZ 501,BJ 229,BM 1441,
        BT 975,BO 591,BQ 599,BA 387,BW 267,BR 55,IO 246,VG 1284,BN 673,BG 359,BF 226,BI 257,
        KH 855,CM 237,CA 1,CV 238,KY 1345,CF 236,TD 235,CL 56,CN 86,CX 61,CC 61,CO 57,
        KM 269,CG 242,CD 243,CK 682,CR 506,CI 225,HR 385,CU 53,CW 599,CY 357,CZ 420,DK 45,
        DJ 253,DM 1767,DO 1809,EC 593,EG 20,SV 503,GQ 240,ER 291,EE 372,SZ 268,ET 251,FK 500,
        FO 298,FJ 679,FI 358,FR 33,GF 594,PF 689,GA 241,GM 220,GE 995,DE 49,GH 233,GI 350,
        GR 30,GL 299,GD 1473,GP 590,GU 1671,GT 502,GG 44,GN 224,GW 245,GY 592,HT 509,VA 39,
        HN 504,HK 852,HU 36,IS 354,IN 91,ID 62,IR 98,IQ 964,IE 353,IM 44,IL 972,IT 39,
        JM 1876,JP 81,JE 44,JO 962,KZ 7,KE 254,KI 686,XK 383,KW 965,KG 996,LA 856,LV 371,
        LB 961,LS 266,LR 231,LY 218,LI 423,LT 370,LU 352,MO 853,MG 261,MW 265,MY 60,MV 960,
        ML 223,MT 356,MH 692,MQ 596,MR 222,MU 230,YT 262,MX 52,FM 691,MD 373,MC 377,MN 976,
        ME 382,MS 1664,MA 212,MZ 258,MM 95,NA 264,NR 674,NP 977,NL 31,NC 687,NZ 64,NI 505,
        NE 227,NG 234,NU 683,NF 672,KP 850,MK 389,MP 1670,NO 47,OM 968,PK 92,PW 680,PS 970,
        PA 507,PG 675,PY 595,PE 51,PH 63,PL 48,PT 351,PR 1787,QA 974,RE 262,RO 40,RU 7,
        RW 250,BL 590,SH 290,KN 1869,LC 1758,MF 590,PM 508,VC 1784,WS 685,SM 378,ST 239,SA 966,
        SN 221,RS 381,SC 248,SL 232,SG 65,SX 1721,SK 421,SI 386,SB 677,SO 252,ZA 27,KR 82,
        SS 211,ES 34,LK 94,SD 249,SR 597,SJ 47,SE 46,CH 41,SY 963,TW 886,TJ 992,TZ 255,
        TH 66,TL 670,TG 228,TK 690,TO 676,TT 1868,TN 216,TR 90,TM 993,TC 1649,TV 688,VI 1340,
        UG 256,UA 380,AE 971,GB 44,US 1,UY 598,UZ 998,VU 678,VE 58,VN 84,WF 681,EH 212,
        YE 967,ZM 260,ZW 263
    """.trimIndent()

    val COUNTRIES: List<DialCountry> = TABLE.split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { entry -> entry.split(' ').let { DialCountry(it[0], it[1]) } }

    private val BY_ISO = COUNTRIES.associateBy { it.iso }

    /** Which country a shared code means when the number alone can't tell. */
    private val PRIMARY_FOR_DIAL = mapOf(
        "1" to "US", "7" to "RU", "39" to "IT", "44" to "GB", "47" to "NO", "61" to "AU",
        "212" to "MA", "262" to "RE", "358" to "FI", "590" to "GP", "599" to "CW"
    )

    /** National numbers that keep their leading 0 after the code; elsewhere it is the trunk prefix. */
    private val KEEPS_LEADING_ZERO = setOf("IT", "SM", "VA", "CI", "CG")

    fun country(iso: String?): DialCountry? = iso?.let { BY_ISO[it.uppercase()] }

    /** The flag emoji for an ISO code: two regional-indicator letters. */
    fun flag(iso: String): String = buildString {
        for (c in iso.uppercase()) {
            if (c in 'A'..'Z') appendCodePoint(0x1F1E6 + (c - 'A'))
        }
    }

    /** ASCII digits only, with Arabic-Indic and Persian digits folded in. */
    fun digits(s: String): String = PhoneRules.toAsciiDigits(s).filter { it in '0'..'9' }

    /** The country a full international digit string starts with, longest code first. */
    fun matchDialPrefix(digits: String, prefer: String? = null): Pair<DialCountry, String>? {
        for (len in minOf(4, digits.length) downTo 1) {
            val head = digits.substring(0, len)
            val owners = COUNTRIES.filter { it.dial == head }
            if (owners.isEmpty()) continue
            val chosen = owners.firstOrNull { it.iso == prefer }
                ?: owners.firstOrNull { it.iso == PRIMARY_FOR_DIAL[head] }
                ?: owners.first()
            return chosen to digits.substring(len)
        }
        return null
    }

    /**
     * Split a stored or typed phone value into the picker's two halves (iso, national).
     * `+…`/`00…` are matched against the codes; a bare `0…` is Egyptian (what the backend stores
     * for Egypt); anything else belongs to [fallback].
     */
    fun split(value: String?, fallback: String = DEFAULT_ISO): Pair<String, String> {
        val raw = value.orEmpty().trim()
        val fb = country(fallback)?.iso ?: DEFAULT_ISO
        if (raw.isEmpty()) return fb to ""
        val all = digits(raw)
        if (raw.startsWith("+") || raw.startsWith("00")) {
            val intl = if (raw.startsWith("00")) all.drop(2) else all
            matchDialPrefix(intl, fb)?.let { (c, rest) -> return c.iso to rest }
            return fb to all
        }
        if (all.startsWith("0")) return DEFAULT_ISO to all
        return fb to all
    }

    /** The single string the form submits: `+<dial> <national>`, or "" when nothing is typed. */
    fun join(iso: String, national: String): String {
        var d = digits(national)
        if (d.isEmpty()) return ""
        val c = country(iso) ?: return d
        if (c.iso !in KEEPS_LEADING_ZERO && d.startsWith("0")) d = d.drop(1)
        return "+${c.dial} $d"
    }

    private val SHOWN_PHONE_SHAPE = Regex("^[\\d\\s().+-]+$")

    /**
     * The country a phone number we SHOW belongs to — the flag and name beside the guest's number
     * on a host's booking, the host's number on a paid stay and the profile on the host
     * application. Twin of the web's `countryForPhone` (phone-country-core.ts); same answers:
     * - `+…` / `00…` → the longest dialing code; a shared code reads as its primary country
     *   (`+1` → US unless a Caribbean area code, `+44` → UK).
     * - `0…` → Egypt: the backend stores only Egyptian numbers in local form.
     * - anything else — bare digits, a masked `••••5678`, garbage → null, and the number is shown
     *   alone (a wrong flag is worse than none).
     */
    fun countryForPhone(value: String?): DialCountry? {
        val raw = PhoneRules.toAsciiDigits(value.orEmpty().trim())
        // Every character must be a digit or a separator: a masked number has lost its code.
        if (raw.isEmpty() || !SHOWN_PHONE_SHAPE.matches(raw)) return null
        val all = digits(raw)
        if (raw.startsWith("+") || raw.startsWith("00")) {
            val intl = if (raw.startsWith("00")) all.drop(2) else all
            if (intl.length < 4) return null // a code alone is not a number
            return matchDialPrefix(intl)?.first
        }
        if (all.length >= 2 && all[0] == '0' && all[1] != '0') return country(DEFAULT_ISO)
        return null
    }

    /** "🇪🇬 Egypt" — the flag and the country's name in [locale], or null when unknown. */
    fun countryLabel(value: String?, locale: Locale): String? {
        val c = countryForPhone(value) ?: return null
        val region = Locale("", c.iso)
        val name = region.getDisplayCountry(locale).ifBlank { region.getDisplayCountry(Locale.ENGLISH) }.ifBlank { c.iso }
        return "${flag(c.iso)} $name"
    }

    /** Lower-case, accent-free, Arabic letter variants folded. */
    fun fold(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("[\\u0300-\\u036f\\u064b-\\u065f\\u0670]"), "")
            .replace(Regex("[أإآ]"), "ا")
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .lowercase(Locale.ROOT)
            .trim()

    data class Named(val country: DialCountry, val name: String, val englishName: String)

    /** Every country named in [locale], sorted by that name, Egypt pinned first. */
    fun named(locale: Locale): List<Named> {
        val collator = Collator.getInstance(locale)
        val list = COUNTRIES.map { c ->
            val region = Locale("", c.iso)
            val en = region.getDisplayCountry(Locale.ENGLISH).ifBlank { c.iso }
            Named(c, region.getDisplayCountry(locale).ifBlank { en }, en)
        }
        val egypt = list.filter { it.country.iso == DEFAULT_ISO }
        return egypt + list.filter { it.country.iso != DEFAULT_ISO }.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    private val WORD_SPLIT = Regex("[\\s\\-'’(),.]+")

    /** Countries matching [query] by name (either language), ISO code or dialing code. */
    fun search(list: List<Named>, query: String): List<Named> {
        val q = fold(query)
        if (q.isEmpty()) return list
        val code = q.removePrefix("+").let { if (it == q) q.removePrefix("00") else it }
        val isCode = code.isNotEmpty() && code.all { it in '0'..'9' }
        return list.withIndex().mapNotNull { (i, item) ->
            val score = if (isCode) {
                when {
                    item.country.dial == code -> 0
                    item.country.dial.startsWith(code) -> 1
                    else -> -1
                }
            } else {
                val names = listOf(fold(item.name), fold(item.englishName))
                when {
                    item.country.iso.lowercase() == q -> 0
                    names.any { it.startsWith(q) } -> 1
                    names.any { n -> n.split(WORD_SPLIT).any { it.startsWith(q) } } -> 2
                    names.any { it.contains(q) } -> 3
                    else -> -1
                }
            }
            if (score >= 0) Triple(item, score, i) else null
        }.sortedWith(compareBy({ it.second }, { it.third })).map { it.first }
    }
}
