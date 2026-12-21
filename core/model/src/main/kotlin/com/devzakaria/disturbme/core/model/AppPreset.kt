package com.devzakaria.disturbme.core.model

enum class AppCategory { SOCIAL, VIDEO, MESSAGING }

/** A one-tap app for limits. [packageName] is the Play Store ID; the app is shown only if installed. */
data class AppPreset(val name: String, val packageName: String, val category: AppCategory)

/** The MVP presets (feature plan decision: Facebook, Facebook Lite, Messenger, YouTube, TikTok, Instagram…). */
object AppPresets {
    val all: List<AppPreset> = listOf(
        AppPreset("Facebook", "com.facebook.katana", AppCategory.SOCIAL),
        AppPreset("Facebook Lite", "com.facebook.lite", AppCategory.SOCIAL),
        AppPreset("Instagram", "com.instagram.android", AppCategory.SOCIAL),
        AppPreset("Threads", "com.instagram.barcelona", AppCategory.SOCIAL),
        AppPreset("X", "com.twitter.android", AppCategory.SOCIAL),
        AppPreset("Snapchat", "com.snapchat.android", AppCategory.SOCIAL),
        AppPreset("YouTube", "com.google.android.youtube", AppCategory.VIDEO),
        AppPreset("TikTok", "com.zhiliaoapp.musically", AppCategory.VIDEO),
        AppPreset("Likee", "video.like", AppCategory.VIDEO),
        AppPreset("Messenger", "com.facebook.orca", AppCategory.MESSAGING),
    )

    fun byPackage(packageName: String): AppPreset? = all.firstOrNull { it.packageName == packageName }

    fun inCategory(category: AppCategory): List<AppPreset> = all.filter { it.category == category }
}
