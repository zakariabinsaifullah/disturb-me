# Launch plan (P11.10 – P11.15)

## 1. Before the first upload

- [ ] **Signing**: create an upload key and keep it outside the repo:
      `keytool -genkeypair -v -keystore ~/keys/disturb-me-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`.
      Add a `release` signing config that reads it from `~/.gradle/gradle.properties` (never commit the key or passwords).
      Enrol in Play App Signing when creating the app.
- [ ] **Version**: `versionName 1.0.0`, `versionCode 1` (raise `versionCode` on every upload).
- [ ] **Build**: `./gradlew :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
- [ ] **Checks**: `./gradlew spotlessCheck detekt lintDebug testDebugUnitTest verifyRoborazziDebug` all green.
- [ ] **Size (P11.10)**: release APK about 3.7 MB, bundle about 7 MB (measured for this version); fonts are a third of it.
- [ ] **R8 (P11.10)**: release is minified and shrunk; the minified staging build starts cleanly (0.55 s on the emulator,
      no missing classes). Run the regression checklist on the staging build before uploading.
- [ ] **Privacy policy online**: GitHub → Settings → Pages → Deploy from branch `main`, folder `/docs`.
      Then check https://zakariabinsaifullah.github.io/disturb-me/privacy-policy.html opens.
- [ ] **Religious content review (P10.3)**: until verses are marked `reviewed = true`, release builds show none.

## 2. Closed test (required for new personal developer accounts)

- [ ] Create a closed testing track with **at least 12–20 testers** who stay opted in for **14 days**
      (check the current requirement in Play Console; it was 12 testers for 14 days for accounts created after
      Nov 2023, this plan uses 20 for safety).
- [ ] Testers: a mix of Xiaomi/Redmi, Samsung, Oppo/Realme, Vivo, Tecno/Infinix, Walton/Symphony phones.
- [ ] Ask each tester to run Settings → Reliability check → "Send a test in 1 minute" with the phone locked.
- [ ] Collect feedback by email; fix P0/P1 issues; ship updates to the same track.

## 3. Production with a staged rollout (P11.11)

| Stage | Share | Hold at least | Halt if |
| --- | --- | --- | --- |
| 1 | 10% | 3 days | crash rate > 1% or ANR rate > 0.47% of daily users, or any P0 report |
| 2 | 50% | 3 days | same thresholds, or user-perceived crash rate rising day over day |
| 3 | 100% | — | — |

Halting: Play Console → Release → Production → Halt rollout; fix; upload a new `versionCode`; restart at 10%.
Android vitals' bad-behaviour thresholds (user-perceived crash 1.09%, ANR 0.47%) must never be crossed.

## 4. Launch day sign-off (P11.14)

- [ ] Store listing in English and Bangla, graphics uploaded (`docs/play/graphics/`), lengths checked
      (`python3 docs/play/check_listing.py`).
- [ ] App content complete (`docs/play/console-answers.md`): privacy policy, ads, data safety, permissions,
      app access, content rating, target audience.
- [ ] Closed test finished with no open P0/P1.
- [ ] Regression checklist (`docs/regression-checklist.md`) passed on at least two real phones.
- [ ] Support email monitored: zbinsaifullah@gmail.com.

## 5. First two weeks (P11.15)

- Daily: Android vitals (crashes, ANRs, excessive wakeups, stuck wake locks), new reviews (reply within 48 h,
  in the reviewer's language), support email.
- Watch onboarding: reviews or emails about permissions or "reminders didn't come" point to OEM battery
  savers; answer with the Reliability check and the brand guide.
- Hotfix path: branch from the release tag, fix, raise `versionCode`, upload to the production track at 20%,
  then 100% after a day without new crashes.
