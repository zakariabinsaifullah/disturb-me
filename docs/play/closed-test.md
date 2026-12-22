# Closed test (P10.12)

New personal developer accounts must run a closed test before publishing to everyone. Check the current rule in
Play Console (Dashboard → "Publish your app"); when this was written it was **12 testers opted in for 14 days in
a row**. Invite a few more than the minimum, since some people forget to opt in.

## Set it up

1. Play Console → your app → Testing → **Closed testing** → Create track (or use "Alpha").
2. **Testers**: create an email list and add the testers' Google account emails (the ones signed in to Play Store
   on their phones).
3. **Countries**: Bangladesh (plus any country a tester lives in).
4. **Create release** → upload `app-release.aab` (built from the `release/1.0` branch) → release name `1.0.0`
   → release notes below → Review → Start rollout to closed testing.
5. Copy the **opt-in link** ("Join on the web") and send it with the invitation below.
6. Day 15 or later: Dashboard → **Apply for production**. Google asks a few questions about the test (what you
   tested, what testers said); answer from `docs/regression-checklist.md` and the feedback you got.

## Release notes (500 characters max per language)

```
<en-US>
First test version of Disturb Me: Salah reminders with a calm full-screen cover, app limits for social apps,
focus times, a private prayer check-in, Bangla and English. Please use it for a few days and tell us what
breaks or confuses you.
</en-US>
<bn-BD>
Disturb Me-র প্রথম পরীক্ষামূলক ভার্সন: শান্ত কভারসহ নামাজের রিমাইন্ডার, সোশ্যাল অ্যাপের লিমিট, ফোকাস টাইম,
একান্ত নামাজের চেক-ইন, বাংলা ও ইংরেজি। কয়েক দিন ব্যবহার করে কোথায় সমস্যা হলো বা কী বুঝতে কষ্ট হলো, জানান।
</bn-BD>
```

## Invitation (send with the opt-in link)

**English**

> Assalamu alaikum! I've built an Android app called **Disturb Me**: it reminds you of Salah with a calm
> full-screen pause and limits time on Facebook, YouTube and TikTok. Before it goes on Google Play, Google needs
> people to test it for 14 days. Could you help?
>
> 1. Open this link on your Android phone and tap **Become a tester**: [opt-in link]
> 2. Install Disturb Me from the Play Store link on that page.
> 3. Keep it installed for at least 14 days and use it as you normally would.
>
> If anything goes wrong, use Settings → Send feedback in the app. Jazakallahu khairan!

**বাংলা**

> আসসালামু আলাইকুম! আমি **Disturb Me** নামে একটি অ্যান্ড্রয়েড অ্যাপ বানিয়েছি: শান্ত একটি পুরো-স্ক্রিন বিরতি দিয়ে
> নামাজের কথা মনে করায়, আর ফেসবুক, ইউটিউব, টিকটকে সময় বেঁধে দেয়। গুগল প্লেতে আনার আগে গুগল চায় কিছু মানুষ
> ১৪ দিন এটা পরীক্ষা করুক। আপনি কি সাহায্য করবেন?
>
> ১. অ্যান্ড্রয়েড ফোনে এই লিংক খুলে **Become a tester** চাপুন: [opt-in link]
> ২. ওই পাতার প্লে স্টোর লিংক থেকে Disturb Me ইনস্টল করুন।
> ৩. অন্তত ১৪ দিন ইনস্টল রাখুন আর স্বাভাবিকভাবে ব্যবহার করুন।
>
> কোনো সমস্যা হলে অ্যাপে সেটিংস → মতামত পাঠান ব্যবহার করুন। জাযাকাল্লাহু খাইরান!

## During the 14 days

- Don't remove testers or pause the track: the 14 days must be continuous.
- Fix crashes and P0/P1 bugs on `release/1.0`, raise `versionCode`, upload again (doesn't reset the clock).
- Watch Play Console → Quality → Android vitals for crashes (P10.14: crash-free sessions ≥ 99.5%).
