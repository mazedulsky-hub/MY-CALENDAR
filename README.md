# My Calendar (Android)

Personal calendar app: Gregorian month grid + Bangla and Hijri dates + season, colour-coded event lists,
importance-based reminders, 1-hour-before alarm, month widget and daily plan (to-do) widget.

## Features
- Home: running-month calendar on top, events below grouped by list (each list has its own colour). Tap a day to filter.
- Top-right: Bangla date, Hijri (Arabic) date, current season (ঋতু).
- Event page: title, notes, related list (add new lists), date, time, importance (Low / Moderate / High); edit & delete.
- Reminders: every event gets an alarm 1 hour before. Moderate adds 1 day before, High adds 1 day + 1 week before.
- Widgets: **Month widget** (month's events + date details) and **Daily plan widget** (today's events + to-dos, tap to open).

## App icon
Launcher icon is in `app/src/main/res/mipmap-*` (adaptive icon); a 512px copy for Play Store is in `docs/icon-512.png`.

## Build
1. Open the folder in Android Studio (Hijri/Gradle sync runs automatically), press Run.
2. Or push to GitHub: the workflow in `.github/workflows/build.yml` builds a debug APK (Actions > Artifacts).

## Push to GitHub
```
git init && git add . && git commit -m "Initial commit"
git branch -M main
git remote add origin https://github.com/<you>/MyCalendar.git
git push -u origin main
```

## Notes
- Hijri date uses Umm al-Qura with `CalUtil.HIJRI_OFFSET = -1` (Bangladesh is usually 1 day behind). Change it if your local date differs.
- Bangla calendar follows the Bangladesh revised calendar (new year 14 April).
- Allow notifications (Android 13+) and exact alarms for reliable reminders.

## Clock & Namaz page
Open from the home screen ("Clock & Namaz"). Shows a live digital clock (hh:mm:ss), sunrise (left) and sunset (right) for today,
the five prayer times with the currently active prayer highlighted, and a countdown to the next prayer.
Times are computed offline from your device location (default: Dhaka). Method settings are in `PrayerCalc.kt`.
Every page shows the current day and date at the upper-left corner.
