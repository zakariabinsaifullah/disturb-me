package com.devzakaria.disturbme.core.model

/** A short built-in message for the Cover screen. */
data class BuiltInMessage(
    val id: String,
    val english: String,
    val bangla: String,
    /** Which kind of rule it suits. */
    val kind: TriggerKind,
)

/**
 * An ayah shown on the Cover screen and the Home card.
 *
 * [reviewed] stays false until a qualified person checks the Arabic, both translations and the reference
 * (execution.md task P10.3). Release builds must only show reviewed verses.
 */
data class Verse(
    val id: String,
    val arabic: String,
    val english: String,
    val bangla: String,
    /** Surah number and ayah range, e.g. 4 and "103". */
    val surah: Int,
    val ayah: String,
    val surahNameEnglish: String,
    val surahNameBangla: String,
    val reviewed: Boolean = false,
    /** Only part of the ayah is quoted; the reference says so ("13:28 (part)"). */
    val partial: Boolean = false,
)

object BuiltInContent {
    val messages: List<BuiltInMessage> = listOf(
        BuiltInMessage(
            id = "salah_time",
            english = "It's time for Salah",
            bangla = "নামাজের সময় হয়েছে",
            kind = TriggerKind.PRAYER,
        ),
        BuiltInMessage(
            id = "salah_stand",
            english = "Put the phone down and stand for prayer",
            bangla = "ফোন রেখে নামাজে দাঁড়ান",
            kind = TriggerKind.PRAYER,
        ),
        BuiltInMessage(
            id = "salah_soon",
            english = "Prayer time is near. Get ready for wudu.",
            bangla = "নামাজের সময় কাছে। অজুর প্রস্তুতি নিন।",
            kind = TriggerKind.PRAYER,
        ),
        BuiltInMessage(
            id = "limit_reached",
            english = "Your time for this app is up",
            bangla = "এই অ্যাপের জন্য আপনার সময় শেষ",
            kind = TriggerKind.APP_LIMIT,
        ),
        BuiltInMessage(
            id = "limit_break",
            english = "Take a break. Your time is precious.",
            bangla = "একটু বিরতি নিন। আপনার সময় মূল্যবান।",
            kind = TriggerKind.APP_LIMIT,
        ),
        BuiltInMessage(
            id = "focus_time",
            english = "Focus time. You can do this.",
            bangla = "ফোকাসের সময়। আপনি পারবেন।",
            kind = TriggerKind.SCHEDULE,
        ),
        BuiltInMessage(
            id = "sleep_time",
            english = "Time to rest. Sleep well.",
            bangla = "বিশ্রামের সময়। ভালো ঘুম হোক।",
            kind = TriggerKind.SCHEDULE,
        ),
    )

    /** Unreviewed draft list: see [Verse.reviewed]. */
    val verses: List<Verse> = listOf(
        Verse(
            id = "4_103",
            arabic = "إِنَّ ٱلصَّلَوٰةَ كَانَتْ عَلَى ٱلْمُؤْمِنِينَ كِتَٰبًا مَّوْقُوتًا",
            english = "Indeed, prayer has been decreed upon the believers at specified times.",
            bangla = "নিশ্চয়ই নির্ধারিত সময়ে নামাজ আদায় করা মুমিনদের জন্য ফরজ।",
            surah = 4,
            ayah = "103",
            surahNameEnglish = "An-Nisa",
            surahNameBangla = "আন-নিসা",
            partial = true,
        ),
        Verse(
            id = "20_14",
            arabic = "وَأَقِمِ ٱلصَّلَوٰةَ لِذِكْرِىٓ",
            english = "And establish prayer for My remembrance.",
            bangla = "আর আমার স্মরণের জন্য নামাজ কায়েম করো।",
            surah = 20,
            ayah = "14",
            surahNameEnglish = "Ta-Ha",
            surahNameBangla = "ত্বা-হা",
            partial = true,
        ),
        Verse(
            id = "29_45",
            arabic = "إِنَّ ٱلصَّلَوٰةَ تَنْهَىٰ عَنِ ٱلْفَحْشَآءِ وَٱلْمُنكَرِ",
            english = "Indeed, prayer prohibits immorality and wrongdoing.",
            bangla = "নিশ্চয়ই নামাজ অশ্লীল ও মন্দ কাজ থেকে বিরত রাখে।",
            surah = 29,
            ayah = "45",
            surahNameEnglish = "Al-Ankabut",
            surahNameBangla = "আল-আনকাবুত",
            partial = true,
        ),
        Verse(
            id = "2_153",
            arabic = "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُوا۟ ٱسْتَعِينُوا۟ بِٱلصَّبْرِ " +
                "وَٱلصَّلَوٰةِ ۚ إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ",
            english = "O you who have believed, seek help through " +
                "patience and prayer. Indeed, Allah is with the patient.",
            bangla = "হে মুমিনগণ, তোমরা ধৈর্য ও নামাজের মাধ্যমে সাহায্য চাও। নিশ্চয়ই আল্লাহ ধৈর্যশীলদের সাথে আছেন।",
            surah = 2,
            ayah = "153",
            surahNameEnglish = "Al-Baqarah",
            surahNameBangla = "আল-বাকারা",
        ),
        Verse(
            id = "13_28",
            arabic = "أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ",
            english = "Unquestionably, by the remembrance of Allah hearts are assured.",
            bangla = "জেনে রাখো, আল্লাহর স্মরণেই অন্তর প্রশান্ত হয়।",
            surah = 13,
            ayah = "28",
            partial = true,
            surahNameEnglish = "Ar-Ra'd",
            surahNameBangla = "আর-রাদ",
        ),
        Verse(
            id = "23_1_2",
            arabic = "قَدْ أَفْلَحَ ٱلْمُؤْمِنُونَ ٱلَّذِينَ هُمْ فِى صَلَاتِهِمْ خَٰشِعُونَ",
            english = "Certainly the believers have succeeded: those who are humble in their prayers.",
            bangla = "অবশ্যই মুমিনরা সফল হয়েছে, যারা নিজেদের নামাজে বিনয়ী।",
            surah = 23,
            ayah = "1–2",
            surahNameEnglish = "Al-Mu'minun",
            surahNameBangla = "আল-মুমিনুন",
        ),
        Verse(
            id = "103_1_2",
            arabic = "وَٱلْعَصْرِ إِنَّ ٱلْإِنسَٰنَ لَفِى خُسْرٍ",
            english = "By time, indeed, mankind is in loss.",
            bangla = "সময়ের শপথ, নিশ্চয়ই মানুষ ক্ষতির মধ্যে আছে।",
            surah = 103,
            ayah = "1–2",
            surahNameEnglish = "Al-Asr",
            surahNameBangla = "আল-আসর",
        ),
    )

    fun message(id: String): BuiltInMessage? = messages.firstOrNull { it.id == id }

    fun verse(id: String): Verse? = verses.firstOrNull { it.id == id }
}
