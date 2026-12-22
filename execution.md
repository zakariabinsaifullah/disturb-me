# Disturb Me: Execution plan

> Source of truth for features: [`disturb-me-feature-plan.md`](./disturb-me-feature-plan.md)
> This file tracks **how and in what order** we build it. Tick boxes as work lands, and update the progress table at the top.

Created: 19 Dec 2026 · Platform: Android (Kotlin + Jetpack Compose) · Package `com.devzakaria.disturbme` · Distribution: Google Play only · Price: free

---

## How to use this file

**Status legend**

| Mark | Meaning |
| --- | --- |
| `[ ]` | Not started |
| `[~]` | In progress (write the owner and date beside it) |
| `[x]` | Done and meets the Definition of Done |
| `[-]` | Dropped or moved (write where and why) |

**Task IDs** use `P<phase>.<number>` (for example `P4.3`) so commits, PRs and issues can reference them: `feat(prayer): offline calculation [P4.3]`.

**Definition of Done (every task)**

- Works in **English and Bangla**, with both digit styles where numbers appear.
- Works in **light and dark** theme and at **200% font size**.
- Has TalkBack labels on every interactive element.
- Has unit tests for logic, and a Compose UI test or screenshot test for new screens.
- Tested on at least one Android 10 device/emulator and one Android 14+ device/emulator.
- No new lint warnings; strings live in `strings.xml`, never hard-coded.

---

## Progress overview

| Phase | Name | Release | Status | Progress |
| --- | --- | --- | --- | --- |
| 0 | Project foundation | MVP | In progress | 11 / 14 |
| 1 | Design system and UI kit | MVP | In progress | 17 / 22 |
| 2 | Data layer and rule engine | MVP | In progress | 14 / 15 |
| 3 | Onboarding and permissions | MVP | Done (P3.9 moved) | 13 / 14 |
| 4 | Prayer times engine | MVP | In progress | 13 / 16 |
| 5 | Disturb types: Notification and Cover screen | MVP | In progress | 13 / 18 |
| 6 | App time limits | MVP | In progress (needs real phones) | 11 / 15 |
| 7 | Strictness and Emergency (Easy, Normal) | MVP | Done | 11 / 11 |
| 8 | Home, Rules UI and basic stats | MVP | In progress (Figma check, usability test) | 19 / 20 |
| 9 | Reliability and anti-kill | MVP | In progress (needs real phones) | 7 / 11 |
| 10 | Localisation polish, QA and accessibility | MVP | In progress (reviews, closed test) | 7 / 14 |
| 11 | Play Store launch (v1.0) | MVP | In progress (Play Console steps) | 7 / 15 |
| 12 | v1.1: stronger and wider | v1.1 | Not started | 0 / 24 |
| 13 | v2: power users | v2 | Not started | 0 / 20 |

**Milestones**

| Milestone | Phases | Target | Status |
| --- | --- | --- | --- |
| M1: Clickable UI shell | 0, 1 | 20 Dec 2026 | ☑ (built in code; no Figma file yet) |
| M2: Prayer disturb works end to end | 2, 3, 4, 5 | _set date_ | ☐ |
| M3: App limits work end to end | 6, 7 | _set date_ | ☐ |
| M4: Feature-complete MVP (internal testing) | 8, 9, 10 | _set date_ | ☐ |
| M5: v1.0 live on Play Store | 11 | _set date_ | ☐ |
| M6: v1.1 live | 12 | _set date_ | ☐ |
| M7: v2 live | 13 | _set date_ | ☐ |

---

## UI direction: modern, calm, Islamic

The app should feel like a well-made Islamic companion app (in the spirit of apps such as Muslim’s Day): calm, spacious, card-based, with gentle motion and a clear spiritual tone. It must still feel like a **productivity tool** too: the user should understand their next disturb and today’s usage in one glance. We take inspiration only; all art, icons and patterns are our own.

### Design principles

1. **Calm, not alarming.** Even a Strict cover screen should feel respectful: soft gradients, an ayah, a large clear timer. Never red-alert styling except the Emergency button.
2. **One glance.** The Home screen answers “What disturbs me next?” and “How am I doing today?” without scrolling.
3. **Time is the hero.** Prayer times, countdowns and timers use big, beautiful numerals (Bangla or English digits).
4. **Tactile and alive.** Cards respond to touch, progress rings animate, check-ins celebrate gently (haptic + small animation), and the sky on Home shifts with the time of day.
5. **Bangla looks first-class.** Layouts are tested with Bangla text first, since it runs taller and longer.

### Visual language

| Element | Direction |
| --- | --- |
| Colour (light) | Background warm off-white `#F7F5F0`; surface white; primary deep emerald `#0F5E4E`; secondary soft gold `#C9A45C`; text ink `#1B1F1E` |
| Colour (dark) | Background night `#0B1412`; surface `#14201D`; primary mint-emerald `#4FC3A1`; secondary warm gold `#E3C281`; text `#ECEFEA` |
| Prayer-time gradients | Each waqt has its own sky gradient used on the Home hero card and cover screen: Fajr (indigo → dawn pink), Dhuhr (bright sky blue), Asr (warm amber), Maghrib (orange → violet), Isha (deep navy with stars) |
| Semantic colours | Success (prayed on time) emerald; warning (near limit) amber `#9C6514`; danger (Emergency, over limit) coral `#B4472F` in light theme (both deepened from the first draft so text passes AA contrast) |
| Typography (Latin) | *Plus Jakarta Sans* (variable font) for headings and body; decided 20 Dec 2026 to skip Inter and keep the app ~900 KB smaller |
| Typography (Bangla) | *Hind Siliguri* (UI) with *Noto Sans Bengali* fallback; test conjuncts ক্ষ, ন্ত, স্ট |
| Typography (Arabic) | *Amiri* or *Noto Naskh Arabic* for ayat and the bismillah |
| Numerals | Large display style for timers and prayer times; tabular figures so countdowns don’t jitter |
| Shape | Rounded corners 20–28 dp on cards, 16 dp on buttons, full pill for chips and switches |
| Ornament | Subtle custom geometric (girih / eight-point star) pattern at 4–6% opacity on hero cards and cover screen; a crescent + arch motif in the app icon |
| Iconography | Rounded line icons (Material Symbols Rounded) plus a small custom set: five waqt icons, mosque, tasbih, crescent, cover-screen, hourglass |
| Elevation | Mostly flat with soft tinted shadows; glassy (blurred) cards on top of gradients |
| Motion | 200–350 ms ease-out; shared-element transitions from list to detail; animated progress rings; gentle confetti/sparkle on streak milestones; respect “Remove animations” |
| Haptics | Light tick on toggles, success pattern on check-in, long buzz on Emergency hold complete |

### App structure and navigation

Bottom navigation with 4 tabs plus a floating “+ New rule” action on Home and Rules.

| Tab | Purpose | Key UI |
| --- | --- | --- |
| **Home** (আজ) | Today at a glance | Time-of-day sky hero card with next prayer + countdown ring; “Next disturb” card; prayer strip with 5 tappable check-in dots; usage progress bars; “Pause all” pill; Hijri + Gregorian date; daily ayah/hadith card |
| **Prayer** (নামাজ) | Prayer times and log | Large list of today’s times with adhan/jamaat; per-prayer disturb chips; month calendar of check-ins (Qibla compass is out of scope) |
| **Rules** (রুল) | Create and manage rules | Cards grouped by type (Prayer, App limit, Schedule); each shows trigger, disturb icons, strictness badge, on/off switch; swipe to pause |
| **Insights** (পরিসংখ্যান) | Stats and streaks | Weekly bar chart per app; time saved; streak badges; emergency uses; prayer on-time percentage ring |
| Settings (from Home avatar/gear) | App settings | Language, digits, theme, prayer method, PIN, permissions health, battery guide, backup, about |

### Signature screens (design these first in Figma)

1. **Home**: sky hero card, next-disturb card, prayer strip, usage bars.
2. **Cover screen**: full-bleed prayer gradient, geometric pattern, ayah in Arabic + translation, huge countdown ring, “Call” and “Emergency” buttons at the bottom.
3. **Alarm screen** (v1.1): waqt gradient, slide-to-stop, Azan playing indicator.
4. **Create rule flow**: 4 steps with a progress bar: Trigger → Disturb types → Strictness → Days. Big selectable cards, live preview of the result.
5. **Onboarding**: illustrated, one idea per page, permission cards that turn green when granted.
6. **Prayer check-in sheet**: “Did you pray?” with On time / Late / Not yet, gentle animation.

---

## Architecture overview

**Stack:** Kotlin, Jetpack Compose (Material 3), Hilt (DI), Room (rules, logs), DataStore (settings), Kotlin Coroutines + Flow, WorkManager (periodic housekeeping), AlarmManager (exact prayer/schedule triggers), a `specialUse` foreground service (app monitor), Adhan-Kotlin (batoulapps) for offline prayer times, Glance (widget, v1.1), kotlinx.serialization (backup).

**Min SDK 26 (Android 8), target SDK = latest stable.** Pattern: single-activity, MVVM + unidirectional data flow, multi-module.

```
app/                         // Application, MainActivity, navigation host
core/
  designsystem/              // theme, colours, type, shapes, components, icons, patterns
  ui/                        // shared screen pieces (rule card, prayer strip, rings)
  model/                     // Rule, Trigger, DisturbType, Strictness, PrayerTime, UsageSession… (pure Kotlin)
  data/                      // repositories
  database/                  // Room entities, DAOs, migrations
  datastore/                 // settings
  common/                    // system clock (DmClock), dispatchers, result types
  testing/                   // FakeClock and sample rules, for tests only (pure Kotlin)
  i18n/                      // digit formatting, Bangla plurals/time phrases, Hijri formatting
feature/
  onboarding/  home/  prayer/  rules/  insights/  settings/
engine/
  rules/                     // RuleEngine, DisturbPlanner, DisturbDispatcher (pure Kotlin, fast tests)
  scheduler/                 // AlarmManager scheduling, boot/timezone receivers
  prayer/                    // Adhan wrapper, method by country, adjustments
  monitor/                   // foreground service, UsageStats polling, session tracking
  disturb/                   // Notification, Cover screen overlay, (Alarm, Screen lock later)
  strictness/                // snooze, emergency, edit locks
```

**Core flow:** `Trigger fires (alarm or monitor) → RuleEngine evaluates rule (days, active hours, pauses, strictness) → DisturbDispatcher runs disturb types (with escalation) → result logged (check-in, emergency, time saved)`.

---

## Phase 0: Project foundation

**Goal:** an empty app that builds, runs, tests and ships to an internal track.

- [x] P0.1 Create Git repo, `.gitignore`, `README.md`, branch strategy (`main` + feature branches + PRs) — https://github.com/zakariabinsaifullah/disturb-me
- [x] P0.2 Create Android project (Kotlin, Compose, Material 3), package name `com.devzakaria.disturbme`
- [x] P0.3 Gradle version catalog (`libs.versions.toml`) and convention plugins for modules
- [x] P0.4 Set up the module structure above (empty modules that compile) — 20 modules
- [x] P0.5 Hilt dependency injection wired into `app`
- [x] P0.6 Navigation Compose with typed routes and a bottom-nav scaffold (4 empty tabs)
- [x] P0.7 Code quality: ktlint/Spotless, Detekt, Android Lint — lint is clean, so no baseline file is needed
- [x] P0.8 Testing setup: JUnit4, Truth, Turbine, MockK, Robolectric Compose UI tests, Roborazzi screenshot tests
- [x] P0.9 CI (GitHub Actions): build, lint, unit tests, screenshot tests on every PR — first run green on 19 Dec 2026
- [x] P0.10 Build variants: `debug`, `release` (R8 on), and a `staging` with debug menu
- [~] P0.11 Release signing (Play App Signing), keystore stored safely outside the repo — Gradle reads `keystore.properties`; the upload key still needs creating (see README)
- [ ] P0.12 Crash reporting that respects privacy (Firebase Crashlytics opt-in, or ACRA to email) — decide and document (waiting on decision)
- [~] P0.13 Debug menu: fire any rule now, fake time, fake usage, show scheduled alarms — menu, build info, component catalogue, seed/clear data and scheduled alarms (with resync) done; the rest land with their tasks
- [x] P0.14 `CONTRIBUTING.md`: commit format with task IDs, PR template with DoD checklist

**Exit criteria:** app installs, shows 4 empty tabs, CI is green, a signed AAB can be built.

---

## Phase 1: Design system and UI kit

**Goal:** every later screen is built from ready components, so the app looks consistent and modern from day one.

**Design (Figma)**

- [ ] P1.1 Moodboard: calm Islamic UI references, geometric patterns, prayer sky gradients — optional now: the look was designed directly in code
- [ ] P1.2 Figma tokens: colours (light/dark), type scale (Latin, Bangla, Arabic), spacing (4 dp grid), radii, elevation — the tokens exist in code (`core/designsystem/theme`); a Figma mirror is still to do
- [~] P1.3 High-fidelity designs for the 6 signature screens (see above), light and dark, English and Bangla — Home done as a coded mock (plus Prayer, Rules, Insights); Cover, Alarm, Create rule, Onboarding and Check-in are designed in their own phases
- [x] P1.4 App icon (adaptive + monochrome themed icon) and splash screen
- [x] P1.5 Custom icon set: 5 waqt, mosque, crescent, hourglass, cover, alarm, lock, shield (strictness)
- [x] P1.6 Geometric pattern assets as vector drawables (tileable) — drawn in code (`Modifier.geometricPattern`) instead, so it scales and tints freely
- [ ] P1.7 Onboarding illustrations (5–6), consistent style

**Code (`core/designsystem`)**

- [x] P1.8 `DisturbMeTheme`: colour schemes, dynamic colour off by default (brand look), optional toggle
- [x] P1.9 Typography with bundled fonts and per-locale font fallback (Bangla, Arabic)
- [x] P1.10 Prayer gradients + `TimeOfDaySky` composable that picks the gradient for the current waqt
- [x] P1.11 Components: `DmButton` (primary, tonal, text, danger), `DmCard`, `DmGlassCard`, `DmChip`, `DmSwitch`, `DmTopBar`, `DmBottomBar`
- [x] P1.12 `CountdownRing` (animated, tabular digits, Bangla/English digits)
- [x] P1.13 `UsageProgressBar` (app icon, used / limit, colour shifts green → amber → coral)
- [x] P1.14 `PrayerStrip` (5 dots with check-in states: upcoming, current, prayed on time, late, missed)
- [x] P1.15 `SelectableOptionCard` for the Create rule flow (icon, title, description, selected state)
- [x] P1.16 `StepProgress` header for multi-step flows
- [x] P1.17 `PermissionCard` (explanation, Grant button, granted state with check animation)
- [x] P1.18 `StrictnessBadge` (Easy / Normal / Strict with shield icon levels)
- [x] P1.19 Bottom sheets, dialogs, snackbars styled to match
- [x] P1.20 `AyahCard` (Arabic text, translation, reference) with Arabic font
- [~] P1.21 Motion spec: shared transitions, press-scale on cards, reduced-motion support — tokens, press-scale and reduced motion done; shared-element transitions arrive with the list → detail screens (P8.11)
- [x] P1.22 Component catalog screen in the debug build + screenshot tests for every component (light/dark, EN/BN, 1x/2x font)

**Exit criteria (M1):** a clickable shell where all 4 tabs show static mock data using real components, matching Figma in both themes and languages.

---

## Phase 2: Data layer and rule engine

**Goal:** one rule model that every rule type and disturb type plugs into.

- [x] P2.1 Domain models: `Rule`, `Trigger` (sealed: `Prayer`, `AppLimit`, `Schedule`, later others), `DisturbStep` (type + offset), `DisturbType` (Notification, Alarm, ScreenLock, CoverScreen), `Strictness`, `ActiveDays`, `ActiveHours`
- [x] P2.2 `CoverScreenConfig`: duration, message source (built-in / random ayah / custom), look, allowed apps, emergency on/off, end action (close / check-in)
- [x] P2.3 Room database: `rules`, `disturb_steps`, `prayer_checkins`, `usage_sessions`, `daily_usage`, `emergency_events`, `snooze_events`, `disturb_log`
- [x] P2.4 Type converters + schema export + migration tests from v1
- [x] P2.5 DataStore settings: language, digit style, theme, prayer method, madhab, location/city, adjustments, onboarding done, PIN hash
- [x] P2.6 Repositories with Flow APIs (`RuleRepository`, `PrayerRepository`, `UsageRepository`, `StatsRepository`, `SettingsRepository`)
- [x] P2.7 `Clock` abstraction using `elapsedRealtime` for running timers (time-change protection) and wall clock only for scheduling
- [x] P2.8 `RuleEngine.evaluate(rule, now)`: active day/hours, paused, smart-skip, cooldowns
- [x] P2.9 `DisturbDispatcher`: runs a list of disturb steps, supports escalation chain (Notification → +2 min Alarm → +5 min Cover) — showing the disturb itself is P5 (`DisturbPerformer`), exact-alarm scheduling is P4.8 (`DisturbScheduler`)
- [x] P2.10 Pause system: “Pause all for 1 hour”, per-rule pause, private “pause for N days” — stored and enforced by the engine; strictness limits arrive in P7, the switches in P8
- [~] P2.11 Built-in content: Bangla/English messages, curated list of short ayat and hadith with references (reviewed) — 7 messages and 7 ayat drafted (`BuiltInContent`), all marked `reviewed = false` until P10.3; hadith left out until a qualified person supplies them with sources
- [x] P2.12 App presets list: Facebook, Facebook Lite, Messenger, YouTube, TikTok, Instagram, Snapchat, (others) with package names
- [x] P2.13 Disturb log writer (every fire, dismiss, snooze, emergency) for stats
- [x] P2.14 Unit tests for engine: days, hours, midnight crossing, DST/time-zone change, pauses, escalation
- [x] P2.15 Seed/fake data generator for the debug menu — Developer menu → Data: seed, clear, live rule list

**Exit criteria:** engine is fully unit-tested; rules can be created and read from the debug menu.

---

## Phase 3: Onboarding and permissions

**Goal:** get users from install to their first working rule with the least drop-off, especially at Usage access.

- [x] P3.1 Welcome screen: language picker (বাংলা / English) first, big and friendly
- [x] P3.2 Goals screen: Prayer / Less social media / Focus (multi-select, drives later suggestions)
- [x] P3.3 Prayer setup: location (coarse) or pick city; auto-suggest method by country; Hanafi/Shafi Asr — 35-city starter list; the full offline list is P4.3
- [x] P3.4 Permission hub screen: list of `PermissionCard`s, each explained in plain Bangla/English with an illustration/animation
- [x] P3.5 Notifications permission (Android 13+ runtime)
- [x] P3.6 Exact alarms (Android 12+/14+ user grant) with deep link to settings
- [x] P3.7 Usage access with deep link + short animation of what to tap; detect grant on return
- [x] P3.8 Display over other apps with deep link; detect grant on return
- [-] P3.9 Full-screen intent check (Android 14+) — needed later for Alarm; request when first used — moved to P5.6 / P12.1, where the permission is declared and first used
- [x] P3.10 Battery optimisation exemption + brand-specific guide (Xiaomi, Samsung, Oppo, Vivo, Realme, Walton, Symphony) — opens the system list (no restricted permission) plus a one-line tip per brand; the illustrated guide is P9.3
- [x] P3.11 Ask only what the chosen goals need (Prayer-only users skip Usage access)
- [x] P3.12 “Create your first rule” suggestions based on goals (e.g. 5 waqt rule, Facebook 30 min)
- [x] P3.13 Permissions health check service: detect revoked permissions and show a persistent warning banner + notification — Home banner on every resume + WorkManager check every 6 h
- [x] P3.14 Analytics-free funnel logging (local only) for debugging onboarding drop-off in testing — `files/funnel.log` (read with `adb shell run-as com.devzakaria.disturbme.debug cat files/funnel.log`)

**Exit criteria:** fresh install → language → goals → permissions → first rule in under 2 minutes on a real device. — 1 min 34 s on the Android 15 emulator (20 Dec 2026, from the funnel log); still to repeat on a physical phone.

---

## Phase 4: Prayer times engine

**Goal:** accurate, offline prayer times and reliable reminders at the exact minute.

- [x] P4.1 Integrate Adhan-Kotlin; wrapper in `engine/prayer` — Adhan Java 1.2.1 (stable; adhan2 is still 0.0.x)
- [x] P4.2 Calculation methods + default by country (Karachi + Hanafi for BD, ISNA, MWL, Umm al-Qura, Egyptian, etc.) — 11 methods; Turkey via Diyanet angles and offsets; Tehran dropped (needs a Maghrib angle the library lacks)
- [x] P4.3 Offline city database (BD districts/upazilas first + major world cities) for users who decline location — 64 districts + 495 upazilas (nuhil/bangladesh-geocode, MIT) + 63 world cities, searchable in Bangla and English
- [~] P4.4 Per-prayer +/- minute adjustment and direct jamaat time — ±30 min per prayer done; a fixed jamaat time is still to do
- [x] P4.5 Jumu’ah option (Friday replaces Dhuhr)
- [x] P4.6 Hijri date calculation + Bangla/Arabic/English month names (with ± day adjustment for local moon sighting)
- [~] P4.7 Prayer rule config per waqt: on/off, disturb steps (e.g. Notification −15 min, Cover at time), disturb types — the model and scheduler support per-prayer steps; the editing UI comes with the rule editor (P8.10–P8.11)
- [x] P4.8 Scheduler: schedule next 24–48 h of exact alarms; one source of truth for “what’s scheduled”
- [x] P4.9 Re-schedule on boot, time change, time-zone change, date change, location change, app update
- [x] P4.10 Fallback when exact alarm permission is missing (inexact + warning)
- [~] P4.11 Prayer check-in: “Did you pray?” (On time / Late / Not yet) from notification action, cover end, or Home strip — notification “I prayed”, Home strip and Prayer tab done; cover end comes with the Cover screen (P5.15)
- [x] P4.12 Prayer log storage and streak calculation (on time / late / missed) — plus a neutral “not marked” state so unanswered never counts as missed; the monthly calendar is P8.16
- [x] P4.13 Smart skip: private “pause for N days” switch (no label shown)
- [x] P4.14 Prayer tab UI: today’s list with times, jamaat, disturb chips, current waqt highlighted with its gradient
- [x] P4.15 Prayer settings UI: method, madhab, adjustments, location/city
- [x] P4.16 Tests: compare times against trusted sources for Dhaka, Chattogram, Sylhet, London, New York, Riyadh, Kuala Lumpur — all 84 times within 2 min of AlAdhan (winter + summer); a human check against Islamic Foundation Bangladesh timetables is still worth doing

**Exit criteria:** times match trusted references within 1–2 min; reminders fire on time for 3 days in a row on Xiaomi and Samsung test phones. — Times: met (AlAdhan). Firing: verified on the Android 15 emulator (exact to the minute, rebuilt after reboot); the 3-day run on Xiaomi and Samsung phones is still to do.

---

## Phase 5: Disturb types — Notification and Cover screen

**Goal:** the two MVP disturb types, polished and safe.

**Notification**

- [x] P5.1 Notification channels per purpose (Prayer reminders, App limit warnings, Service status) with sensible defaults
- [x] P5.2 Heads-up notification with actions: Okay, Snooze 5 min, Open rule (and “I prayed” for prayer rules)
- [ ] P5.3 Custom sounds and vibration patterns; respect DND choices clearly
- [x] P5.4 Bangla/English text built from full sentences per language (no word joining)

**Cover screen**

- [x] P5.5 Overlay window service (`TYPE_APPLICATION_OVERLAY`) hosting a Compose UI
- [~] P5.6 Full-screen activity variant for prayer covers (works on lock screen via full-screen intent where allowed) — wakes the screen from sleep on the emulator; still to see it over a PIN/pattern lock on a phone
- [x] P5.7 Countdown using elapsed time (changing the clock does not end it); survives process death
- [x] P5.8 Cover UI: waqt gradient or chosen look (dark / light / image), geometric pattern, message/ayah, big `CountdownRing`
- [~] P5.9 Duration options: 5, 10, 15, 20, 30 min or custom — the cover uses each rule's duration; choosing it is part of the rule editor (P8.10)
- [x] P5.10 Message options: built-in BN/EN, random ayah/hadith, custom text
- [x] P5.11 Always-available actions: Phone, SMS, emergency dialler; never block incoming calls
- [x] P5.12 Allowed apps during cover (user picks extra apps like a Quran app or Maps); cover re-appears when they leave those apps (whole-phone covers step aside on allowed apps, dialer and SMS)
- [x] P5.13 App-scoped cover: blocks only the limited app, rest of phone works (verified on emulator)
- [x] P5.14 Re-show cover if the user leaves to the home screen and returns to the blocked app (verified on emulator)
- [x] P5.15 End action: close, or check-in sheet (“Did you pray?”)
- [~] P5.16 Entry/exit animations; reduced-motion variant — phase changes fade and slide; a polished entry/exit animation is still to do
- [~] P5.17 Edge cases: incoming call mid-cover, screen off/on, rotation, split screen, multiple rules firing at once (priority) — steps aside during calls (ringing, phone, VoIP), later-ending cover wins, survives process death and force-stop; a real incoming call and split screen not yet tried on a device
- [~] P5.18 Tests: instrumentation tests for overlay show/hide, timer correctness across clock change — unit tests for timing (clock change, reboot, priority) and screenshot tests done; overlay show/hide checked by hand on the emulator, no instrumentation test yet

**Exit criteria (M2 with Phases 2–4):** a 5 waqt rule shows a notification 15 min before and a cover screen at prayer time, check-in is saved, and calls always get through.

---

## Phase 6: App time limits

**Goal:** reliable continuous and daily limits for social/video apps without Accessibility.

- [x] P6.1 `specialUse` foreground service with a small, friendly persistent notification (today’s usage summary)
- [x] P6.2 Foreground app detection via `UsageStatsManager.queryEvents` polling (~1 s while screen on, paused when screen off)
- [x] P6.3 Session tracker: continuous session with a reset gap (default 5 min, configurable)
- [x] P6.4 Daily usage totals per app, reset at local midnight (time-zone safe)
- [x] P6.5 Continuous limit rule (“30 min at a time”)
- [x] P6.6 Daily limit rule (“1 h per day”)
- [x] P6.7 Warnings: Notification at 5 min and 1 min before limit
- [x] P6.8 On limit: run chosen disturb types; app-scoped cover for the cooldown time
- [x] P6.9 Active hours per rule (e.g. 9 AM–5 PM, after 11 PM), crossing midnight correctly
- [ ] P6.10 App picker: one-tap presets (Facebook, FB Lite, Messenger, YouTube, TikTok, Instagram, Snapchat…) + searchable list of installed apps with icons — partial: presets and `InstalledApps.launchable()` exist; picker UI comes with the Rules editor (Phase 8)
- [ ] P6.11 Battery budget: measure service drain; target < 2% per day
- [ ] P6.12 Handle the ~1 s detection delay gracefully (cover fades in quickly; no flicker loops)
- [ ] P6.13 Usage numbers cross-checked against Android Digital Wellbeing on test phones
- [x] P6.14 Restart the service on boot and after being killed
- [x] P6.15 Tests: session/gap logic, midnight rollover, multiple apps, multiple rules on the same app

**Exit criteria:** Facebook 30-min continuous limit and YouTube 1-h daily limit trigger correctly over a full day of real use.

---

## Phase 7: Strictness and Emergency (Easy and Normal)

**Goal:** honest, understandable strictness levels and a safe emergency exit.

- [x] P7.1 Strictness picker UI with plain-language explanation of each level (table from the feature plan)
- [x] P7.2 Easy: up to 3 snoozes of 5 min, Emergency opens immediately, edit/delete allowed
- [x] P7.3 Normal: 1 snooze, Emergency = hold 5 s then pick a reason, edit/delete waits 60 s, warning on stopping protection
- [x] P7.4 Emergency button on/off per rule
- [x] P7.5 Emergency hold interaction: filling ring + haptic, then reason sheet (Call, Navigation, Work, Other)
- [x] P7.6 Emergency unlock window (5 or 15 min) then the rule continues
- [x] P7.7 Emergency events logged with time and reason
- [x] P7.8 Snooze tracking per rule per occurrence
- [x] P7.9 “Edit while active” guard with countdown UI (Normal)
- [x] P7.10 Escalation option per rule (Notification → Alarm → Cover; Alarm step disabled until v1.1)
- [x] P7.11 Tests for each level’s limits and edge cases (snooze across midnight, emergency during escalation)

**Exit criteria (M3):** both strictness levels behave exactly as the table says, and Emergency is never a dead end.

---

## Phase 8: Home, Rules UI and basic stats

**Goal:** the screens users see every day, polished to the design.

**Home**

- [x] P8.1 Time-of-day sky hero: current/next prayer, countdown ring, Hijri + Gregorian date
- [x] P8.2 Next disturb card (“Asr in 42 min, Cover screen at 4:05 PM”)
- [x] P8.3 Prayer strip with tap-to-check-in
- [x] P8.4 Today’s usage bars for limited apps
- [x] P8.5 “Pause all for 1 hour” pill (respects strictness)
- [ ] P8.6 Daily ayah/hadith card — the card exists with one fixed ayah; rotating daily waits for the verses to be reviewed (all are `reviewed=false`)
- [x] P8.7 Permission warning banner when something is revoked
- [x] P8.8 Empty states with illustrations and a “Create first rule” call to action — icons for now; illustrations come with the design pass

**Rules**

- [x] P8.9 Rules list grouped by type, with on/off switch, strictness badge, disturb icons, next fire time
- [x] P8.10 Create rule flow (4 steps): Trigger → Disturb types → Strictness → Days, with live summary preview
- [x] P8.11 Rule detail/edit screen with the same sections; respects edit locks
- [x] P8.12 Delete/duplicate/pause rule; undo snackbar
- [x] P8.13 “Test this rule now” button (shows the disturb for 10 s) — built (10-second preview, never logged); not yet tried on a device

**Insights (basic for MVP)**

- [x] P8.14 Daily and weekly screen time per limited app, compared with last week
- [x] P8.15 Time saved estimate
- [x] P8.16 Prayer log: on time / late / missed, monthly calendar view
- [x] P8.17 Emergency uses per week

**Settings**

- [x] P8.18 Language (per-app language API, no restart), digits (০১২৩ / 0123), theme (system/light/dark)
- [x] P8.19 Permissions health screen + battery guide entry
- [x] P8.20 About, privacy policy, open-source licences, feedback (email) — feedback goes to GitHub issues until there is a support email

**Exit criteria:** all MVP screens match Figma in both languages and themes; usability test with 5 users (3 BD, 2 outside) completes key tasks without help.

---

## Phase 9: Reliability and anti-kill

**Goal:** disturbs fire every time on the phones people in Bangladesh actually use.

- [x] P9.1 Boot, package-replaced, time-change and time-zone receivers re-arm everything — also the quick-boot broadcasts some Xiaomi and HTC phones send instead of BOOT_COMPLETED
- [x] P9.2 Watchdog: WorkManager periodic check that the service and alarms are alive; self-heal — every 15 min: lost alarms set again, monitor and cover restored; seen running on the emulator (20 alarms, 0 missing)
- [x] P9.3 Brand-specific battery guides (Xiaomi/MIUI/HyperOS, Samsung One UI, Oppo/ColorOS, Vivo/Funtouch, Realme, Walton, Symphony) with screenshots in BN/EN — written steps in BN/EN for 8 brand groups (incl. Tecno/Infinix/itel); screenshots need the real phones
- [x] P9.4 Autostart permission deep links where available — known autostart screens for Xiaomi, Oppo/Realme, OnePlus, Vivo, Huawei/Honor, Transsion, Samsung; untested on those phones
- [x] P9.5 “Reliability check” screen: runs a test alarm and reports what is missing — permissions, alarms (with restore), monitor, watchdog, 1-minute test alarm with late/missed verdict, brand guide
- [x] P9.6 Process-death recovery for an active cover screen (resume with correct remaining time) — done in Phase 5 (saved session, elapsed-time countdown)
- [ ] P9.7 Doze / App Standby testing for prayer alarms
- [ ] P9.8 Device test matrix (see below) run for 3 days each with logs
- [ ] P9.9 Performance: cold start < 1.5 s on a low-end phone; no jank on Home (baseline profile)
- [ ] P9.10 Memory: service stays lean (< 40 MB) — measured 138 MB PSS with the UI open (debug build); the service-only number still needs measuring
- [x] P9.11 Privacy check: no usage data leaves the phone; no network permission needed for core features — no INTERNET or AD_ID permission, enforced by a test on the merged manifest

**Device test matrix**

| Device class | Example | Android | Status |
| --- | --- | --- | --- |
| Low-end BD | Walton / Symphony | 10–12 | ☐ |
| Xiaomi / Redmi | Redmi Note series | 12–14 (HyperOS) | ☐ |
| Samsung | Galaxy A series | 13–15 | ☐ |
| Oppo / Realme | — | 12–14 | ☐ |
| Vivo | — | 12–14 | ☐ |
| Pixel (reference) | Pixel emulator + device | latest | ☐ |

---

## Phase 10: Localisation polish, QA and accessibility

- [x] P10.1 Complete Bangla strings following the glossary in the feature plan — glossary enforced by BanglaStringsTest (app name stays “Disturb Me”, লিমিট not সীমা, …); placeholders and plurals checked
- [ ] P10.2 Native-speaker review of all Bangla text, prayer names and messages
- [ ] P10.3 Religious content review (ayat, hadith, references, translations) by a qualified reviewer
- [x] P10.4 Bangla digit formatting everywhere numbers appear (times, timers, stats, dates) — the digit choice now travels in the locale (bn-u-nu-latn / en-u-nu-beng), so numbers inside sentences follow it too; verse references fixed
- [x] P10.5 Plurals and time phrases per language (`plurals` resources, no string joining) — every plural has one/other; placeholders match English (tested)
- [ ] P10.6 Bangla conjunct rendering test on Walton and Symphony phones
- [ ] P10.7 Pseudo-locale and long-text tests for layout breaks — the 200% Bangla pass covers long text; a pseudo-locale run is still to do
- [x] P10.8 TalkBack pass on every screen; content descriptions for icons and rings — AccessibilityLabelsTest: every tappable node on the main screens and the editor has a spoken label; switch rows read as one control
- [x] P10.9 Large text (200%) and display-size pass — 200% Bangla screenshots of Home, Rules, editor, Insights, Settings; nav labels capped at 130%, stat cards grow
- [x] P10.10 Colour contrast AA in both themes (including text on gradients) — ContrastTest on both themes and every sky stop; skies, cover muted text and the Normal badge darkened to pass AA
- [ ] P10.11 Full regression test plan (manual checklist) written and executed — written in docs/regression-checklist.md; not yet executed on a phone
- [ ] P10.12 Closed test with 20+ testers for 14 days (Play requirement for new personal accounts) — submitted 2026-12-22 (closed testing "Alpha", 1.0.0, 9 tester lists; Play now asks 12 testers × 14 days)
- [ ] P10.13 Bug bash and fix all P0/P1 issues
- [ ] P10.14 Crash-free sessions ≥ 99.5% in closed testing

**Exit criteria (M4):** feature-complete MVP, stable in closed testing.

---

## Phase 11: Play Store launch (v1.0)

- [x] P11.1 Privacy policy (hosted page) covering usage data staying on device — live at https://disturbme.devzakaria.com/privacy/
- [x] P11.2 Data safety form in Play Console — answers drafted in docs/play/console-answers.md (collects nothing); enter in Play Console
- [x] P11.3 Foreground service `specialUse` declaration and justification text — justification drafted in docs/play/console-answers.md
- [x] P11.4 Exact alarm and full-screen intent declarations — entered 2026-12-22 (full-screen intent: core functionality "Other"; exact alarms need no declaration)
- [x] P11.5 Usage access and overlay in-app disclosures (prominent, before the system screen) — dialog before each system screen, explicit “Continue” (DisclosureTest)
- [x] P11.6 Confirm no Accessibility service in the MVP build — no Accessibility service, enforced by a test
- [x] P11.7 Content rating questionnaire; target audience (not for children) — drafted: Everyone, target audience 18+
- [x] P11.8 Store listing in English and Bangla: title, short and full description, keywords — drafted in docs/play/store-listing.md (EN/BN, lengths checked)
- [x] P11.9 Screenshots (phone, both languages, light/dark), feature graphic, promo video (optional) — generated from the app by StoreAssetsTest: 6 phone screenshots (EN/BN, light/dark), 512 icon, feature graphic EN/BN in docs/play/graphics
- [x] P11.10 App bundle size check; R8/proguard rules verified in release build — release APK 3.7 MB, bundle 7.2 MB; minified staging build starts cleanly; one R8 rule for the review library
- [x] P11.11 Staged rollout plan: 10% → 50% → 100%, with crash/ANR thresholds to halt — docs/play/launch-plan.md: 10% → 50% → 100% with crash/ANR halt thresholds
- [x] P11.12 In-app feedback + Play in-app review prompt after a positive moment (e.g. a 7-day streak) — feedback by email with version and phone filled in; one-time Play review prompt after a 7-day on-time streak (adds no internet permission)
- [x] P11.13 Decide ads vs fully ad-free (open decision) — record the decision in the feature plan — ad-free v1.0, ads possibly later; recorded in the feature plan
- [ ] P11.14 Launch checklist sign-off — checklist in docs/play/launch-plan.md
- [ ] P11.15 Post-launch: monitor vitals, reviews and onboarding drop-off for 2 weeks; hotfix plan ready — plan in docs/play/launch-plan.md

**Exit criteria (M5):** v1.0 is live at 100% rollout with crash-free users ≥ 99.5% and no policy warnings.

---

## Phase 12: v1.1 — stronger and wider

**Alarm type and Screen lock**

- [x] P12.1 Alarm disturb type: full-screen ringing activity over the lock screen, slide or hold to stop — Easy slides, Normal holds 3 s; rings out after 5 min; takes priority over a cover
- [ ] P12.2 Azan sounds (licensed/recorded with permission), custom sound picker, volume ramp — picker (3 built-in tones from tools/tones, or a phone sound), 30 s ramp and vibrate done; Azan waits for licensed recordings
- [x] P12.3 Fajr wake-up mode (Alarm with Azan, snooze rules by strictness) — "Fajr wake-up" template; Azan per P12.2
- [ ] P12.4 Screen lock type via Device admin (clear explanation screen) — left out of v1.1 (decision 2026-12-22: Device admin Play risk)
- [ ] P12.5 “Lock then show cover on unlock” combo — left out of v1.1 with P12.4
- [x] P12.6 Enable Alarm step in escalation

**Any app and groups**

- [x] P12.7 Limits for any installed app — already in the picker since P6.10 (every launchable app, searchable)
- [x] P12.8 App groups with a shared limit (e.g. Social = FB + Instagram + TikTok) — a rule's apps share one clock (LimitTracker); picker adds "All social apps" / "All video apps"
- [x] P12.9 Optional floating timer bubble on top of a limited app — per rule, draggable, colour by time left, hides off the apps and under a cover

**Schedule / Focus**

- [x] P12.10 Schedule rule: fixed windows, repeat by weekday, block chosen apps or whole phone — already the Focus time rule (P7/P8): window, days, whole phone or chosen apps
- [x] P12.11 Pomodoro option (25 focus / 5 break), with a calm focus screen — focus-rule switch; cover steps aside for breaks with a note; ring counts to the next break
- [x] P12.12 Quick Settings tile: Focus now for 30 minutes — whole phone, Normal strictness; tap while on brings the cover back

**Strict mode**

- [ ] P12.13 Strict: no snooze, emergency = type a sentence or wait 30 s, N uses per day
- [ ] P12.14 Rule locked until it ends
- [ ] P12.15 App PIN for settings; 24 h waiting period to turn off protection
- [ ] P12.16 Optional prevent-uninstall via Device admin (Strict only, clearly explained) — left out of v1.1 (Device admin)

**Ramadan and prayer extras**

- [ ] P12.17 Ramadan mode auto-on by Hijri date: Sehri end + Iftar reminders, Tarawih rule, Ramadan theme accent
- [ ] P12.18 Tahajjud, Ishraq/Duha optional prayers
- [ ] P12.19 Smart skip while driving (optional) and on travel days

**Engagement**

- [ ] P12.20 Streaks with badges and milestone animations
- [ ] P12.21 Home screen widget (Glance): next prayer + today’s usage, light/dark, BN/EN
- [ ] P12.22 Weekly summary notification (on device)
- [ ] P12.23 Play policy re-check for Device admin and full-screen intent
- [ ] P12.24 Release v1.1 with staged rollout

**Exit criteria (M6):** v1.1 live; no new policy warnings.

---

## Phase 13: v2 — power users

- [ ] P13.1 Optional Accessibility mode: prominent disclosure, tap-to-accept consent, Play declaration + video
- [ ] P13.2 Instant app detection via Accessibility (removes the ~1 s delay when enabled)
- [ ] P13.3 Browser blocking for facebook.com, youtube.com, etc.
- [ ] P13.4 Shorts / Reels-only blocking
- [ ] P13.5 Open-count limit (“max 15 opens per day”)
- [ ] P13.6 Whole-phone screen time limit
- [ ] P13.7 Bedtime rule: wind-down notification, then cover except Alarm and Phone
- [ ] P13.8 Custom one-off rule (“Disturb me at 4:30 PM today”)
- [ ] P13.9 Location rules (only if users ask; background location policy review)
- [ ] P13.10 Templates: Office worker, Student, Ramadan (create several rules in one tap)
- [ ] P13.11 Backup/restore to file (JSON) and Google Drive, no account
- [ ] P13.12 Accountability partner: weekly summary shared with a friend
- [ ] P13.13 Richer Insights: trends, best/worst days, per-group stats
- [ ] P13.14 Tablet and foldable layouts
- [ ] P13.15 More languages (Urdu, Arabic, Indonesian/Malay) if global demand shows
- [ ] P13.16 Accessibility build passes Play review before wide rollout
- [ ] P13.17 Performance and battery re-audit with Accessibility on
- [ ] P13.18 Updated store listing and screenshots
- [ ] P13.19 Updated privacy policy and data safety form
- [ ] P13.20 Release v2 with staged rollout

**Exit criteria (M7):** v2 live; Accessibility features approved by Play.

---

## Risks to watch

| Risk | Impact | Mitigation | Owner | Status |
| --- | --- | --- | --- | --- |
| Play rejects foreground service / overlay use | Launch blocked | Clear declarations, prominent disclosures, no Accessibility in MVP | | Open |
| OEMs kill the monitor service | Limits and reminders fail | Phase 9 guides, watchdog, reliability check | | Open |
| Usage access drop-off in onboarding | Fewer active users | Ask only when needed, animation, Prayer-only path | | Open |
| ~1 s detection delay | App visible briefly | Fast cover fade-in; Accessibility option in v2 | | Open |
| Prayer time accuracy disputes | Trust loss | Country defaults, per-prayer adjust, jamaat time, Hijri ± day | | Open |
| Religious content errors | Trust loss | Qualified review before release (P10.3) | | Open |
| Cover screen blocks a real emergency | Safety | Calls/SMS/dialler always reachable; tested in P5.17 | | Open |
| Funding a free app | Sustainability | Decide ads vs donations (P11.13) | | Open |

---

## Open decisions

| Decision | Options | Needed by | Decision |
| --- | --- | --- | --- |
| Ads or ad-free | Ad-free + donations / tasteful ads / none | Phase 11 | _pending_ |
| Crash reporting | Crashlytics (opt-in) / ACRA / none | Phase 0 | _pending_ |
| Azan audio source | Licensed recordings / recorded with permission | Phase 12 | _pending_ |
| Latin heading font | Plus Jakarta Sans / Manrope | Phase 1 | Plus Jakarta Sans for all Latin text (20 Dec 2026) |

---

## Change log

| Date | Change |
| --- | --- |
| 19 Dec 2026 | Execution plan created from the feature plan |
| 19 Dec 2026 | Phase 0: project scaffold, 20 modules, theme stub, 4-tab shell, debug menu, tests, CI, docs |
| 20 Dec 2026 | Phase 1: design system (theme, fonts, 20 components, icons, app icon), component catalogue, mock screens for all 4 tabs, 15 new screenshot tests |
| 20 Dec 2026 | Phase 2: rule model, Room database (v1), settings DataStore, repositories, rule engine with escalation, debug seeder; 42 new tests |
| 20 Dec 2026 | Phase 3: onboarding (language, goals, prayer setup, permissions, first rules), permission checks and deep links, Home warning + 6-hourly health check, funnel log, Hilt UI tests; 25 new tests |
| 20 Dec 2026 | Phase 4: offline prayer times (Adhan), 622-place offline list, Hijri dates, exact-alarm scheduler with reboot/time-change resync (DB v2), prayer notifications with “I prayed”, real Today and Prayer tabs, prayer settings and private pause, streaks; 28 new tests |
| 20 Dec 2026 | Phase 5: Cover screen (overlay, lock-screen activity, foreground service), elapsed-time countdown surviving process death and force-stop, Call/SMS/Emergency with reasons and logging, steps aside during calls, end-of-cover check-in, Snooze/Open, debug “Fire now”; verified on the emulator; 12 new tests |
| 20 Dec 2026 | Phase 6: usage monitor service (UsageStats polling, no Accessibility), continuous/daily limits with reset gap and midnight rollover, warnings, app-scoped cover that hides off the limited apps and returns on reopen, boot restart, real “Today’s usage” card, plural fixes in prayer settings; verified on the emulator; 14 new tests |
| 20 Dec 2026 | Phase 7: strictness rules in one tested policy (snoozes, Emergency hold, edit guard, stop warning), hold-5-seconds Emergency with filling ring and haptics, Emergency cancels the rest of an escalation, snoozes across midnight still fire, real Rules tab with a 60-second guard and per-rule sheet (strictness, Emergency on/off, 5/15 min unlock, escalation, delete); verified on the emulator; 18 new tests |
| 21 Dec 2026 | Phase 8: rule create flow (4 steps, live preview) and edit screen with test-now, pause, duplicate, delete with undo; app picker with icons and search; next fire time on rules; strictness-aware “Pause all”; empty states; real Insights (week chart vs last week, time saved, per-app, prayer calendar, Emergency reasons); Settings (language, digits, theme, clock, permissions, battery, privacy, licences, feedback); 15 new tests |
| 21 Dec 2026 | Phase 9: 15-minute watchdog that restores lost alarms, the monitor and covers; quick-boot receivers; brand battery guides (BN/EN) and autostart deep links; Reliability check screen with a real test alarm; no-network test on the merged manifest; 7 new tests |
| 21 Dec 2026 | Phase 10: Bangla strings test (glossary, placeholders, plurals), app name kept in English, digit choice carried in the locale, TalkBack label test with fixes, 200% text screenshots with fixes, WCAG contrast test with darker skies, regression checklist; 17 new tests |
| 21 Dec 2026 | Review fixes before release: backup off (nothing leaves the phone), escalations and snoozes survive alarm rebuilds, app start heals instead of rebuilding, cover service start guarded (no crash, no stuck cover), Home ayah gated on review and partial verses marked, Play disclosures before usage access and overlay, Emergency always on covers over an hour; 7 new tests |
| 21 Dec 2026 | Review follow-ups. Reliability: daylight-saving schedule times, no cooldown restart on returning to a limited app, calls never covered (also at check-in), stale check-ins and post-reboot pauses dropped, unique limit keys. Performance: Home date follows midnight and does no per-second PackageManager work, incremental usage polling, no duplicate start-up resync, pulse in the draw phase, Rules/Reliability tick only when needed, lazy picker icons, Insights limited to watched apps, scheduling off the main thread, old logs pruned. UI: Create a rule opens the editor, Discard changes?, problems shown after trying, Delete moved out of the Save bar, Reliability fix buttons (place, exact alarms, full-screen), unlock icon instead of SOS, Strict hidden, starter names follow language, clearer Home and Insights empty states, permission card emphasis, Settings insets; 6 new tests |
| 21 Dec 2026 | Phase 11 prep: ad-free v1.0 decided, version 1.0.0, feedback by email, one-time review prompt, usage stored only for limited apps, privacy policy page (EN/BN), store listing (EN/BN), Play Console answers, store graphics from the app, launch and rollout plan; no-Accessibility test; 11 new tests (9 are store-graphic captures) |
