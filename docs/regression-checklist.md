# Regression checklist (P10.11)

Run before every release candidate on at least one real phone, in **Bangla and English**, **light and dark**.
Tick each line; note the phone, Android version and build. Anything that fails is a P0/P1 bug.

Setup: fresh install of the release build. Keep the phone on mains power unless a step says otherwise.

## 1. First run and permissions

- [ ] Onboarding: pick বাংলা → every following screen is in Bangla, digits are ০১২৩.
- [ ] Goals → prayer setup: "Use my location" picks the nearest place; search finds an upazila by Bangla name.
- [ ] Permission hub: each "Allow" opens the right system page and the row turns green on return.
- [ ] Starter rules are created; Rules tab shows them with strictness badges.
- [ ] Deny notifications → Home shows the red "Some reminders won't work" card; "Fix now" opens the hub.

## 2. Prayer times and reminders

- [ ] Today and Prayer tabs show the same five times; they match a trusted local source within 1–2 minutes.
- [ ] Hijri date is shown; ±1 day adjustment in Prayer settings changes it.
- [ ] Set a prayer 3 minutes ahead (adjust in Prayer settings) → reminder notification at "minutes before", cover at the time.
- [ ] Notification "I prayed" checks the prayer in (tick on the strip).
- [ ] Snooze: Normal allows 1, Easy 3; the button disappears when used up.
- [ ] Reboot the phone → reminders still arrive (Settings → Reliability check shows reminders set).
- [ ] Change the time zone → times update.

## 3. Cover screen

- [ ] Cover appears over another app and on the lock screen; countdown runs; ayah and translation shown.
- [ ] Call and Message work during a cover and the cover comes back after 2 minutes.
- [ ] Normal rule: Emergency needs a 5-second hold (ring fills, phone buzzes); releasing early does nothing.
- [ ] Easy rule: Emergency opens the reasons on tap.
- [ ] Choosing a reason hides the cover for the unlock time (5 or 15 min); Insights counts it.
- [ ] Incoming call while covered: the call screen is never blocked.
- [ ] Force-stop the app during a cover, open it again → the cover returns with the right time left.
- [ ] End of a prayer cover asks "Did you pray?" and records the answer.

## 4. App limits

- [ ] Create a 2-minute limit on one app (Rules → New rule → Limit an app).
- [ ] Use the app: warning before the limit, then "Time's up" and a cover over only that app.
- [ ] Press Home → cover hides; open the app again → cover returns until the cooldown ends.
- [ ] Today's usage shows the minutes; Insights "By app" matches roughly (±2 min) Digital Wellbeing.
- [ ] Daily limit: after reaching it, reopening the app is covered again the same day; resets after midnight.

## 5. Rules

- [ ] Create one rule of each kind; the preview card updates on every change; "Next" is disabled until valid.
- [ ] App picker: popular apps first, search finds an app by name, icons shown.
- [ ] Edit a rule, change the name and strictness, Save → list updates.
- [ ] Normal rule that is on now: turning it off or opening it waits 60 seconds; "Keep it on" closes the dialog.
- [ ] Duplicate creates an off copy; Delete shows Undo, which brings the rule back.
- [ ] Test now shows a 10-second cover and does not appear in Insights.
- [ ] Pause 1 hour on a rule → it doesn't fire; Resume brings it back.

## 6. Home, Insights, Settings

- [ ] "Pause all for 1 hour": instant with only Easy rules on; 60-second wait if a Normal rule is on; Resume works.
- [ ] Insights: week chart, prayer calendar (month arrows), streak, Emergency reasons all show real data.
- [ ] Settings: switching language changes the app at once, no restart; digits 0123 in Bangla change every number, including "২৫ মিনিট" in sentences.
- [ ] Theme Light/Dark/System applies everywhere, including the cover's Light and Dark looks.
- [ ] Reliability check: "Send a test in 1 minute", lock the phone → the test reminder arrives; screen says "Arrived on time".
- [ ] Brand guide matches the phone; "Open autostart settings" opens the maker's page (Xiaomi, Oppo, Vivo, Tecno…).

## 7. Accessibility and display

- [ ] TalkBack: every button, switch, chip, ring and calendar day is read with a meaningful label.
- [ ] Emergency hold works with TalkBack (double-tap and hold).
- [ ] Font size largest + display size largest: no text cut off on Home, Rules, the editor, Insights, Settings, the cover.
- [ ] Bangla conjuncts (ক্ষ, ন্ত, স্ট, ঙ্গ) render correctly on a Walton or Symphony phone.

## 8. Battery and background (24 h)

- [ ] Leave the phone idle overnight with an app-limit rule on: battery use by Disturb Me < 2% (Settings → Battery).
- [ ] Next morning: Fajr reminder arrived on time; Reliability check shows the background check ran recently.
