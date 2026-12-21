# Play Console answers (P11.2 – P11.7)

Answers for the App content section, matched to the code in this repository (version 1.0.0). If the app
changes, re-check them: the facts behind each answer are listed so they can be verified.

## Privacy policy (P11.1)

URL: https://zakariabinsaifullah.github.io/disturb-me/privacy-policy.html (source: `docs/privacy-policy.html`).

## Ads (P11.13)

**Does your app contain ads?** No. (Decision recorded in `disturb-me-feature-plan.md`: v1.0 is ad-free.)

## Data safety (P11.2)

Google counts data as *collected* only when it is sent off the device. Disturb Me has no INTERNET permission
(enforced by `NoNetworkTest`), so it collects and shares nothing.

| Question | Answer |
| --- | --- |
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | Not applicable (nothing is transmitted) |
| Do you provide a way for users to request that their data is deleted? | Not applicable; data is only on the device and uninstalling deletes it |

Facts behind it: no INTERNET permission; backup and device transfer disabled (`allowBackup=false`, data
extraction rules exclude everything); no analytics or crash-reporting SDK; the onboarding log is debug-only.

## Permission declarations (P11.3, P11.4)

**Foreground service (special use)**, required for `FOREGROUND_SERVICE_SPECIAL_USE`:

- *CoverService* (subtype `user_scheduled_cover_screen`): "Shows the full-screen Cover screen the user
  scheduled for prayer time or an app limit, and keeps it running for the length the user chose. The user
  sees an ongoing notification while it runs; it stops when the cover ends."
- *MonitorService* (subtype `user_app_time_limits`): "Runs only while the user has an app-time-limit rule on.
  It checks which app is in front (Usage access) to count time in the apps the user limited, and shows the
  limit when reached. The user sees an ongoing notification with today's usage and can stop it by turning
  the rule off."
- Video for the declaration: record Settings → a rule with an app limit → open the limited app → the
  monitor notification and, at the limit, the cover.

**Full-screen intent** (`USE_FULL_SCREEN_INTENT`, Android 14+): choose *Alarm*. "The Cover screen is a
user-scheduled prayer alarm shown at the exact prayer time, including over the lock screen." If Play does
not grant it, covers fall back to a heads-up notification and Settings → Reliability check offers the switch.

**Exact alarms**: the app uses `SCHEDULE_EXACT_ALARM` (granted by the user in Android's settings), not
`USE_EXACT_ALARM`, so no declaration is needed.

**Usage access** (`PACKAGE_USAGE_STATS`) and **display over other apps** (`SYSTEM_ALERT_WINDOW`): no form,
but policy needs a prominent disclosure before the system screen; the app shows one (`DisclosureTest`).

**Accessibility**: not used (enforced by `NoNetworkTest.noAccessibilityService`).

**Location**: `ACCESS_COARSE_LOCATION`, foreground only, optional (a place can be picked from a list).

## App access

All features are available without an account. Note for reviewers: "No login needed. To see the Cover
screen quickly, create a rule (Rules → New rule → Remind me to pray) and use Rules → the rule → Test now."

## Content rating (P11.7)

Questionnaire category: *All other app types*. Answer **No** to every question (violence, sexuality,
language, controlled substances, gambling, user interaction, sharing location with other users, purchases).
Expected rating: Everyone / PEGI 3 / IARC 3+.

## Target audience (P11.7)

Target age group: **18 and over**. The app is not designed for children (avoids the Families policy;
the privacy policy says so). Appeals to children: No.

## News, health, government, financial

Not a news app; not a health, government or financial-features app. **Religious content**: the app shows
Quran verses; only verses approved by a qualified reviewer appear in release builds (P10.3).
