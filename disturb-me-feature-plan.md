# Disturb Me: Feature plan

Updated Dec 19, 2026

## Vision and users

Disturb Me interrupts the user at the moments they chose in advance, so a good intention (pray on time, stop scrolling) wins over a habit. Every interruption is one **Rule** made of three parts: *when* it fires (a Trigger), *how* it disturbs (a Disturb type), and *how hard* it is to dismiss (Strictness).

**Who it serves**

- Muslims who want reminders for the 5 waqt salah that are hard to ignore, not just another notification.
- Students and workers who lose hours to Facebook, YouTube, TikTok or Reels and want a hard stop.
- Muslims outside Bangladesh who want the same reminders in English (Bangladesh first, global from launch).
- Anyone who wants a bedtime, study or focus block.

**Product principles**

1. One rule model for everything, so new rule types are cheap to add and easy to learn.
2. Safe by default: an emergency exit and calls always work; the app never traps a user in a real emergency.
3. Honest strictness: the user picks how strict, and the app tells them plainly what each level does.
4. Bangla first-class: every screen, notification and lock screen works fully in Bangla and English.
5. Private: all usage data stays on the phone; no account needed for the core app.

## Disturb types

Keep your three types and add a fourth, Alarm, because a prayer reminder that rings with Azan is what many users will expect. They are ordered from gentlest to strongest, and every rule can use more than one.

| Disturb type | What the user sees | Can dismiss? | Best for |
| --- | --- | --- | --- |
| Notification | A heads-up notification with sound or vibration, plus action buttons (Okay, Snooze 5 min, Open rule) | Yes, swipe away | Early prayer reminder, “10 min left” warning |
| Alarm | Full-screen ringing screen like an alarm clock, optional Azan or custom sound, slide to stop | Yes, after a slide or a short hold | Prayer time itself, wake-up for Fajr |
| Screen lock | Phone screen turns off and locks immediately | Yes, by unlocking with PIN or fingerprint | A short “break the flow” jolt during scrolling |
| Cover screen | A full-screen page covers everything with a countdown timer, a message or ayah, and an Emergency button | Only when the timer ends, or via Emergency | Prayer time, hard stop on Facebook or YouTube |

**Cover screen options**

- Duration: 5, 10, 15, 20, 30 minutes or custom.
- Message: built-in Bangla and English messages (for example "নামাজের সময় হয়েছে" / “It’s time for Salah”), a random Quran verse or hadith, or the user’s own text.
- Look: dark, light, or a calm background image; large timer in Bangla or English digits.
- Allowed apps during cover: Phone and SMS are always allowed; the user can add more (for example a Quran app, Maps).
- Emergency button: on or off per rule. When on, the user picks what it takes (see the anti-bypass section).
- End action: close the cover, or show a short check-in (“Did you pray?” Yes / Later) that feeds the stats.

**Screen lock note:** on its own, Screen lock is weak because the user can unlock right away. Offer it as “lock and then show the cover screen on unlock” for users who want both, and as a plain jolt for users who want something gentle.

## Disturb rules

Every rule has the same shape, so the “Create rule” screen is one flow: pick a Trigger, pick Disturb types, pick Strictness, pick active days. Ship three rule types first (Prayer, App limit, Schedule) and add the rest later.

### 1. Prayer Times (Namaz)

- **Times:** auto-calculate from location (offline, no internet needed) or enter each time manually. Default method for Bangladesh: University of Islamic Sciences, Karachi, with Hanafi Asr; users can switch method and madhab. Outside Bangladesh, pick the default by country (for example ISNA in North America, Muslim World League in Europe, Umm al-Qura in Saudi Arabia).
- **Adjust:** +/- minutes per prayer, because local mosque jamaat times differ from calculated adhan times. Option to set jamaat time directly.
- **Five prayers plus extras:** Fajr, Dhuhr, Asr, Maghrib, Isha; optional Jumu’ah (Friday replaces Dhuhr), Tahajjud, Ishraq/Duha, Tarawih in Ramadan.
- **Disturb before:** 5, 10, 15 minutes or custom, set per prayer. Allow more than one step, for example a Notification 15 min before and a Cover screen at prayer time.
- **Disturb type per prayer:** Fajr can be an Alarm with Azan while Dhuhr at the office is a Notification.
- **Smart skip:** pause rule while driving (optional), on travel days, or for women during menstruation (a private “pause for N days” switch, no label shown).
- **Ramadan mode:** Sehri end and Iftar reminders, Tarawih rule, auto-on by Hijri date.
- **Check-in:** after the cover ends, “Did you pray?” builds a private prayer log and streak.

### 2. App time limit (Facebook, YouTube, any app)

Generalise your FB and YouTube idea to any app, with Facebook, Facebook Lite, Messenger, YouTube, TikTok, Instagram, Snapchat and similar apps as one-tap presets in the MVP.

- **Continuous limit:** “30 minutes at a time”. The timer resets only after the user stays away for a gap (default 5 min, configurable), so quickly leaving and coming back does not cheat it.
- **Daily limit:** “1 hour total per day” across the day.
- **Open count limit:** “maximum 15 opens per day” for compulsive checking.
- **App groups:** one limit shared by several apps, for example “Social” = Facebook + Instagram + TikTok, so switching apps does not reset the clock.
- **Warnings:** a Notification at 5 minutes and 1 minute before the limit, plus an optional small floating timer bubble on top of the app.
- **When the limit hits:** the chosen Disturb types run; the Cover screen blocks only that app (the rest of the phone works) for the cooldown time.
- **Active hours:** the rule can apply only during, say, 9 AM to 5 PM or after 11 PM.

### 3. Schedule / Focus blocks

- Fixed time windows (study 8 PM to 10 PM, sleep 11:30 PM to 6 AM) where chosen apps are blocked or the whole phone shows the Cover screen.
- Repeat by day of week; Pomodoro style option (25 min focus, 5 min break).

### 4. Later rule types

- **Screen time total:** whole-phone daily limit, for example 4 hours.
- **Bedtime:** wind-down Notification, then a Cover screen except Alarm and Phone.
- **Custom one-off:** “Disturb me at 4:30 PM today” for a single task.
- **Location:** disturb when at a place (mosque reminder when near home at Maghrib, no social apps at the office). Needs background location, so only add if users ask.
- **Website limits:** Facebook in Chrome is a way around the app limit; block facebook.com and youtube.com in browsers (needs Accessibility, see the risks section).

## Strictness, emergency and anti-bypass

A blocker people can switch off in two taps gets switched off. Each rule picks one of three Strictness levels, and calls and the emergency dialler stay available at every level so nobody is ever trapped.

| Strictness | Snooze | Emergency button | Edit or delete the rule while active | Uninstall or stop protection |
| --- | --- | --- | --- | --- |
| Easy (Sohoj) | Up to 3 snoozes of 5 min | Opens right away | Allowed | Allowed |
| Normal | 1 snooze | Hold 5 seconds, then pick a reason | Wait 60 seconds first | Allowed, with a warning |
| Strict (Kothin) | None | Type a sentence or wait 30 seconds, and only N uses per day | Locked until the rule ends | Needs a PIN, or a waiting period of 24 hours to turn off |

**Emergency design**

- The Emergency button is the user’s choice: they turn it on or off for each rule. When it is off, the cover ends only when the timer ends. Calls, SMS and the emergency dialler stay reachable from the Cover screen either way.
- Emergency unlocks for a short time (5 or 15 min) and then the rule continues, so it is not a free exit.
- Every Emergency use is logged with time and reason (Call, Navigation, Work, Other) and shown in stats, which nudges honesty without shaming.

**Escalation (optional per rule)**

If the user ignores the first disturb, step up: Notification, then 2 minutes later Alarm, then 5 minutes later Cover screen. This fits prayer reminders well.

**Anti-bypass protections**

- Restart the blocking service on reboot and if the OS kills it; guide users to turn off battery optimisation for Xiaomi, Samsung, Oppo, Vivo, Realme, Walton and Symphony phones (the brands common in Bangladesh).
- Detect if Usage access, Overlay or Accessibility permission is removed and show a persistent warning.
- Optional PIN for the app’s own settings (for a parent or an accountability partner).
- Optional “Prevent uninstall” through Device admin, only in Strict mode, with a clear explanation.
- Time-change protection: use the phone’s elapsed time, not the clock, so changing the time does not end a cover.

## Home screen, stats and supporting features

**Home screen**

- Next disturb card: “Asr in 42 min, Cover screen at 4:05 PM”.
- Today’s prayer times strip with a tick for each check-in.
- Today’s usage: Facebook 48 min of 1 h, YouTube 20 min of 30 min, as progress bars.
- One big “Pause all for 1 hour” switch (respecting Strictness).

**Stats**

- Daily and weekly screen time per app, compared with last week.
- Time saved: minutes the user did not spend after a block ended the session.
- Prayer log: on time, late, missed (from check-ins), with a monthly calendar view.
- Streaks: “7 days, all 5 prayers on time”, “5 days under the Facebook limit”.
- Emergency uses per week.

**Supporting features**

- Onboarding wizard: language, goals (Prayer / Less social media / Focus), then the permissions explained one by one with a short Bangla video or animation.
- Templates: “Office worker”, “Student”, “Ramadan” create several rules in one tap.
- Home screen widget: next prayer and today’s usage.
- Quick Settings tile: Focus now for 30 minutes.
- Backup and restore rules to a file or Google Drive; no account needed.
- Dark mode, large text, and full TalkBack support.
- Accountability partner (later): weekly summary sent to a friend or parent.
- Hijri date on the home screen, with Bangla and Arabic month names.

## Bangla and English

The app opens in the phone’s language and can be switched in Settings at any time without a restart (Android per-app language). Bangla text uses everyday words people already say, and keeps an English word in Bangla letters when that is what people actually use.

**Rules for the Bangla text**

- Keep familiar English tech words in Bangla script: ডিস্টার্ব, নোটিফিকেশন, অ্যাপ, লিমিট.
- Use Bangla for religious and everyday words: নামাজ, ওয়াক্ত, আজ, মিনিট.
- Option for Bangla digits (০১২৩) or English digits (0123) in times and timers.
- Plurals and time phrases written per language ("৫ মিনিট বাকি", “5 min left”), never built by joining words.
- Use a font with good Bangla rendering (Noto Sans Bengali or Hind Siliguri) and test conjuncts like ক্ষ, ন্ত, স্ট on Walton and Symphony phones.
- Prayer names, Azan sounds and messages are reviewed by a native speaker before release.

**Glossary (starting set)**

| English | Bangla in app | Kept as English word? |
| --- | --- | --- |
| Disturb Me | Disturb Me (app name stays English) | Yes |
| Disturb | ডিস্টার্ব | Yes |
| Notification | নোটিফিকেশন | Yes |
| Screen lock | স্ক্রিন লক | Yes |
| Cover screen | কভার স্ক্রিন | Yes |
| Emergency | ইমার্জেন্সি | Yes |
| Snooze | স্নুজ | Yes |
| Timer | টাইমার | Yes |
| Limit | লিমিট | Yes |
| Rule | রুল | Yes |
| Settings | সেটিংস | Yes |
| Prayer / Salah | নামাজ | No |
| Prayer time | নামাজের ওয়াক্ত | No |
| Fajr, Dhuhr, Asr, Maghrib, Isha | ফজর, যোহর, আসর, মাগরিব, এশা | No |
| Jumu’ah | জুমা | No |
| Permission | অনুমতি (পারমিশন) | Both |
| Easy / Normal / Strict | সহজ / নরমাল / কঠোর | Mixed |
| Time left | সময় বাকি | No |
| Today | আজ | No |

## Android permissions, tech and Play Store risks

The biggest risk is Google Play review, not the code. Build the app-limit feature on Usage access plus an overlay, which Play accepts for wellbeing apps, and keep Accessibility as an optional extra that the user turns on with a clear disclosure.

**Suggested stack:** Kotlin, Jetpack Compose, Room (rules and logs), DataStore (settings), AlarmManager for exact prayer times, a foreground service for app monitoring, and the open-source Adhan library (batoulapps) for offline prayer time calculation.

| Permission | Used for | How the user grants it | Play Store risk |
| --- | --- | --- | --- |
| Usage access (PACKAGE\_USAGE\_STATS) | Knowing which app is open and for how long | Manually in a Settings page; biggest onboarding drop-off | Low; standard for screen-time apps |
| Display over other apps (SYSTEM\_ALERT\_WINDOW) | Cover screen and floating timer on top of Facebook or YouTube | Settings toggle | Low to medium; explain the use |
| Foreground service, type specialUse | Keeps the app monitor running; shows a small permanent notification | Automatic; needs a written reason in the manifest and Play Console | Medium; reason must be clear |
| Exact alarms (SCHEDULE\_EXACT\_ALARM) | Prayer reminders at the exact minute | User grant on Android 14 and later | Low; USE\_EXACT\_ALARM is reserved for alarm-clock apps, so ask for the user grant instead |
| Full-screen intent (USE\_FULL\_SCREEN\_INTENT) | Alarm type ringing over the lock screen | Granted for alarm apps; user can turn off on Android 14+ | Medium; declare as alarm use |
| Notifications (POST\_NOTIFICATIONS) | Notification type and warnings | Runtime prompt on Android 13+ | None |
| Device admin (force lock) | Screen lock type and optional prevent-uninstall | Activation screen | Medium; must be clearly explained |
| Accessibility service (optional) | Instant app detection, blocking Facebook and YouTube in the browser, blocking Shorts and Reels only | Settings toggle after an in-app disclosure | High; app is not an accessibility tool, so Play requires an in-app prominent disclosure, tap-to-accept consent and a declaration with a video in Play Console |
| Location (optional, coarse) | Prayer time calculation | Runtime prompt, or pick a city instead | Low |

Sources: [Play Accessibility API policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en), [blocking apps without Accessibility](https://dev.to/rexa/how-to-block-apps-on-android-without-an-accessibilityservice-5gog), [Android 16 behavior changes](https://developer.android.com/about/versions/16/behavior-changes-all), [foreground service changes](https://developer.android.com/develop/background-work/services/fgs/changes).

**Technical risks to test early**

- Usage access polling has up to about 1 second of delay, so Facebook can show briefly before the cover appears.
- Xiaomi, Oppo, Vivo and similar phones kill background services; the app needs a per-brand battery guide (dontkillmyapp.com style).
- The cover screen must not block incoming calls, the emergency dialler or the lock screen.
- Prayer times change daily; schedule the next 24 to 48 hours of alarms and re-schedule on boot, time-zone change and date change.

## Roadmap

Ship a small MVP that does your two core jobs very well (prayer disturb and limits for Facebook, Messenger, TikTok, YouTube and similar apps), get it through Play review, then add strength and breadth.

| MVP (v1.0): core promise, Play-safe | v1.1: stronger and wider | v2: power users |
| --- | --- | --- |
| Prayer rule, 5 waqt | Alarm type with Azan | Optional Accessibility mode |
| Notification + Cover screen | Screen lock type | Browser + Shorts/Reels block |
| Social and video app limits | Any app + app groups | Accountability partner |
| Continuous + daily limit | Schedule / Focus blocks | Whole-phone and bedtime |
| Easy and Normal strictness | Strict mode + PIN | Location rules |
| Emergency button | Ramadan mode, streaks | Templates, Drive backup |
| Bangla + English, basic stats | Widget, Quick Settings tile | Open count limit |

The MVP avoids the Accessibility permission entirely, so the first Play review only covers Usage access, overlay and exact alarms; the riskier Accessibility features wait for v2.

## Decisions

Decided on 19 Dec 2026:

- **Price:** free. No paid tier, so every feature in the roadmap is available to all users.
- **Distribution:** Google Play Store only. This keeps the MVP off the Accessibility permission, as planned.
- **Emergency button:** the user chooses, per rule, whether it is on or off. Calls and the emergency dialler always work.
- **Market:** Bangladesh first, available globally from launch (English plus country-based prayer methods).
- **MVP app presets:** Facebook, Facebook Lite, Messenger, YouTube, TikTok, Instagram and similar apps.
- **Parent mode:** not planned for now.

Decided (21 Dec 2026, P11.13): v1.0 is fully ad-free, with no internet access, so nothing leaves the phone. Ads may be considered in a later version; that would need internet access and a new privacy policy and Data safety form before release.
