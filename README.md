# Daily Verse

Puts YouVersion's verse of the day on your lock screen every morning, over a calm nature photo.

I made it for my own Galaxy S22 Ultra, but it should run on any phone with Android 8 or newer.

## What it does

- Grabs today's verse from the official YouVersion Platform API
- Pulls a peaceful portrait photo from Unsplash. Misty mountains, still lakes, soft skies, sunrise over the ocean, that kind of thing. Different theme each day.
- Draws the verse in a serif font in the lower middle of the screen, so the clock stays clear up top and the fingerprint area stays clear at the bottom
- Sets it as your lock screen (home screen too if you flip the switch)
- Checks in about once an hour and makes a new one once per day after the hour you pick (4 AM by default)

No Unsplash key? It still works. You get a painted misty mountain scene instead of a photo.

## Keys you need

1. **YouVersion app key** (required). Sign up at https://platform.youversion.com and register an app. Free for non-commercial use.
2. **Unsplash access key** (for photos). Go to https://unsplash.com/developers, make a new app and copy the Access Key. The free demo tier gives 50 requests an hour which is way more than this needs.

## Building it

### Option A: Android Studio
Open the folder in Android Studio, let Gradle sync, plug in your phone with USB debugging on, hit Run.

### Option B: GitHub, no Android Studio needed
1. Fork this repo
2. GitHub Actions builds it automatically (see the Actions tab)
3. When it finishes, download `DailyVerse-apk` from the run, unzip it, copy `app-release.apk` to your phone and install it. You'll need to allow installs from unknown sources.

The newest APK also gets saved to the `apk` branch every time `main` builds, so you can grab it from there too.

## First run on the S22 Ultra

1. Paste your keys in
2. Tap "Bible version" and pick one (defaults to NIV, id 111). Only versions your key is licensed for show up.
3. Tap "Set today's verse now"
4. Tap "Allow background updates" and allow it. Samsung's battery saver will put the app to sleep otherwise and the verse won't change.
5. If your lock screen doesn't change, go to Settings > Lock screen and make sure Dynamic Lock Screen / Wallpaper services is off. Those override wallpapers set by apps.

## How it's built

It's plain Kotlin with no outside networking library. API calls go through `HttpURLConnection` and the wallpaper gets drawn on an Android `Canvas` with the bundled fonts.

WorkManager runs the hourly check, so it keeps going after a restart without the app being open.

Your keys never leave the phone. They're saved in the app's own storage, and nothing secret is in this repo.

When it uses an Unsplash photo it puts the photographer's credit on the wallpaper and pings Unsplash's download endpoint, which is what their API rules ask for.

The release build is signed with the debug key so it installs straight away. That's fine for putting on your own phone, but it isn't set up for the Play Store.

## Files

- `VerseRepo.kt` talks to YouVersion (`/v1/verse_of_the_days/{day}` then `/v1/bibles/{id}/passages/{usfm}`)
- `PhotoRepo.kt` talks to Unsplash
- `WallpaperRenderer.kt` does the layout
- `FallbackScene.kt` paints the mountain scene when there's no photo
- `VerseWorker.kt` is the background job
- Fonts are Cormorant Garamond and Montserrat, both under the SIL Open Font License (`assets/fonts/OFL.txt`)
