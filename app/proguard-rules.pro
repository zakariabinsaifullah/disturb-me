# Project-specific R8 rules. Libraries (Hilt, Compose, Navigation, kotlinx.serialization) ship their own.
# Keep this file small; add a rule only with a comment explaining which crash it prevents.

# Release builds carry no debug or verbose Logcat output (nothing about the user's apps, place or answers
# reaches the system log). Warnings and errors stay for crash diagnosis.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Play in-app review (review-ktx) refers to a compile-time-only annotation from Play services that isn't shipped.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite
