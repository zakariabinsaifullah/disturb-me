package com.devzakaria.disturbme.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.PowerManager
import android.os.Process
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devzakaria.disturbme.HiltTestActivity
import com.devzakaria.disturbme.R
import com.devzakaria.disturbme.core.data.repository.PrayerLogRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduledAlarm
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.data.repository.UsageRepository
import com.devzakaria.disturbme.core.designsystem.component.geometricPattern
import com.devzakaria.disturbme.core.designsystem.theme.DisturbMeTheme
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.PrayerStatus
import com.devzakaria.disturbme.core.model.StarterRules
import com.devzakaria.disturbme.core.model.UsageSession
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.rules.PlannedDisturb
import com.github.takahirom.roborazzi.captureRoboImage
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowSettings

/**
 * P11.9: Play Store graphics, made from the real app. Phone screenshots are 1080 × 1920 (Play's 9:16), the icon
 * 512 × 512 and the feature graphic 1024 × 500. Record: ./gradlew :app:recordRoborazziDebug; files land in
 * docs/play/graphics/.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class StoreAssetsTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var rules: RuleRepository

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var prayerLog: PrayerLogRepository

    @Inject lateinit var usage: UsageRepository

    @Inject lateinit var clock: DmClock

    @Inject lateinit var schedule: ScheduleRepository

    private val out = "../docs/play/graphics"

    @Before
    fun setUp() {
        hilt.inject()
    }

    /** A believable day: Dhaka, Fajr and Dhuhr checked in, two limited apps with some use. */
    private fun seed(bangla: Boolean) = runBlocking {
        listOf("com.facebook.katana" to "Facebook", "com.google.android.youtube" to "YouTube").forEach { (pkg, label) ->
            val app = ApplicationInfo().apply {
                packageName = pkg
                nonLocalizedLabel = label
            }
            shadowOf(compose.activity.packageManager).installPackage(
                PackageInfo().apply {
                    packageName = pkg
                    applicationInfo = app
                },
            )
        }
        grantEverything()
        settings.update {
            it.copy(
                prayer = it.prayer.copy(
                    location = PrayerLocation(23.8103, 90.4125, if (bangla) "ঢাকা" else "Dhaka", "BD"),
                ),
            )
        }
        val apps = listOf("com.facebook.katana", "com.google.android.youtube")
        val prayerId = rules.save(StarterRules.prayer(if (bangla) "৫ ওয়াক্ত নামাজ" else "5 waqt Salah"))
        // The scheduler doesn't run in tests: one upcoming reminder, 10 minutes before Maghrib (17:16 in Dhaka).
        val reminder = PlannedDisturb(
            prayerId,
            DisturbType.NOTIFICATION,
            Instant.parse("2026-12-20T11:06:00Z"),
            "2026-12-20/MAGHRIB",
        )
        schedule.save(listOf(ScheduledAlarm(1, reminder, exact = true)))
        rules.save(StarterRules.lessSocial(if (bangla) "সোশ্যাল মিডিয়া কম" else "Less social media", apps))
        rules.save(StarterRules.focus(if (bangla) "পড়ার সময়" else "Study time", apps))
        val today = clock.zonedNow().toLocalDate()
        prayerLog.checkIn(today, Waqt.FAJR, PrayerStatus.ON_TIME)
        prayerLog.checkIn(today, Waqt.DHUHR, PrayerStatus.ON_TIME)
        val now = clock.now()
        usage.recordSession(
            UsageSession("com.facebook.katana", now.minus(Duration.ofMinutes(140)), now.minus(Duration.ofMinutes(92))),
        )
        usage.recordSession(
            UsageSession(
                "com.google.android.youtube",
                now.minus(Duration.ofMinutes(60)),
                now.minus(Duration.ofMinutes(40)),
            ),
        )
    }

    /** A set-up phone: every permission the rules need is on, so Home shows no warning. */
    private fun grantEverything() {
        val app = compose.activity.application
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ShadowSettings.setCanDrawOverlays(true)
        shadowOf(app.getSystemService(AppOpsManager::class.java))
            .setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, AppOpsManager.MODE_ALLOWED)
        shadowOf(app.getSystemService(PowerManager::class.java)).setIgnoringBatteryOptimizations(app.packageName, true)
    }

    private fun screen(name: String, bangla: Boolean, dark: Boolean, open: () -> Unit = {}, marker: String) {
        seed(bangla)
        compose.setContent { DisturbMeTheme(darkTheme = dark) { DisturbMeApp(showDebugMenu = false) } }
        compose.waitForIdle()
        open()
        compose.waitForText(marker, timeoutMillis = 8_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$out/$name.png")
    }

    @Test
    fun phone1TodayEnglish() = screen("phone_1_today_en", bangla = false, dark = false, marker = "Next prayer")

    @Test
    fun phone2RulesEnglish() = screen(
        "phone_2_rules_en",
        bangla = false,
        dark = false,
        open = { compose.onNodeWithTag("tab_rules").performClick() },
        marker = "5 waqt Salah",
    )

    @Test
    fun phone3InsightsEnglish() = screen(
        "phone_3_insights_en",
        bangla = false,
        dark = false,
        open = { compose.onNodeWithTag("tab_insights").performClick() },
        marker = "This week",
    )

    @Test
    @Config(qualifiers = "bn-w360dp-h640dp-xxhdpi")
    fun phone4TodayBangla() = screen("phone_4_today_bn", bangla = true, dark = true, marker = "পরের নামাজ")

    @Test
    @Config(qualifiers = "bn-w360dp-h640dp-xxhdpi")
    fun phone5PrayerBangla() = screen(
        "phone_5_prayer_bn",
        bangla = true,
        dark = true,
        open = { compose.onNodeWithTag("tab_prayer").performClick() },
        marker = "আজকের সময়সূচি",
    )

    @Test
    fun phone6SettingsEnglish() = screen(
        "phone_6_settings_en",
        bangla = false,
        dark = true,
        open = { compose.onNodeWithContentDescription("Settings").performClick() },
        marker = "Language",
    )

    /** The 512 × 512 store icon: the adaptive icon's layers, full bleed (Play adds its own mask). */
    @Test
    @Config(qualifiers = "w512dp-h512dp-mdpi")
    fun storeIcon() {
        compose.setContent {
            Box(Modifier.size(512.dp)) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.size(512.dp))
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(512.dp))
            }
        }
        compose.onRoot().captureRoboImage("$out/icon_512.png")
    }

    @Test
    @Config(qualifiers = "w1024dp-h500dp-mdpi")
    fun featureGraphicEnglish() =
        featureGraphic("feature_graphic_en", "Reminders you can’t ignore,\nfor the things that matter.")

    @Test
    @Config(qualifiers = "w1024dp-h500dp-mdpi")
    fun featureGraphicBangla() =
        featureGraphic("feature_graphic_bn", "যে রিমাইন্ডার এড়ানো কঠিন,\nগুরুত্বপূর্ণ কাজের জন্য।")

    private fun featureGraphic(name: String, tagline: String) {
        compose.setContent { DisturbMeTheme(darkTheme = true) { FeatureGraphic(tagline) } }
        compose.onRoot().captureRoboImage("$out/$name.png")
    }
}

/** 1024 × 500: the mark on the left, name and promise on the right, on the icon's emerald sky. */
@Composable
private fun FeatureGraphic(tagline: String) {
    Box(
        Modifier
            .size(1024.dp, 500.dp)
            .background(
                Brush.radialGradient(listOf(Color(0xFF1B8A6F), Color(0xFF0F5E4E), Color(0xFF073A30)), radius = 900f),
            )
            .geometricPattern(Color.White, alpha = 0.05f),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 80.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(56.dp),
        ) {
            Box(Modifier.size(260.dp).clip(RoundedCornerShape(64.dp)), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.requiredSize(400.dp))
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(400.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "Disturb Me",
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 64.sp),
                    color = Color.White,
                )
                Text(
                    tagline,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, lineHeight = 42.sp),
                    color = Color(0xFFF0D49A),
                )
            }
        }
    }
}
