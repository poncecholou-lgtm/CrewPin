# CrewPin

A friend-group hangout app for group chat, collapsible thought-bubble notes, live check-ins, shared memories, memes, chill music, movie nights, polls, hangout rituals, and bill splitting — synced in real time with Firebase and Google Sign-In, with a local **Explore as Guest** preview mode.

## Features

CrewPin launches directly into **Chat** (customizable) and organizes hangouts across five reorderable tabs:

- **Chat** *(default start screen)*: Discord-style left server rail for switching crews, dense message rows with collapsible emoji reactions, media/file/voice attachments, auto-posted hangout cards, one-tap **Share Recap**, and a collapsible **NOTES** thought-bubble strip (tap **Hide / Show** to tuck it away).
- **Map**: Opt-in **"I'm Out"** live status with auto-stop timer, **"Come Through"** meetup pin, **"Home Safe"** check-in, interactive hangout map, and **Our Spots** (cafés, food, hangouts, and "Never Again" warnings).
- **Vault**:
  - **Notes & Status**: Compact note/rant cards with Discord-style wrapping reaction chips, live emoji counts, full reaction picker, full-screen **Instagram Notes-style composer** (music, location/category, and status pills), and friend note replies.
  - **Memes**: Stickers (4-column picker grid), photos (zero-permission Photo Picker or camera), animated GIFs, and fullscreen preview.
  - **Memories**: Shared moments with photos and location pins.
  - **Quotes**: Board with a playable **"Guess Who Said It?"** quiz.
  - **Time Capsules**: Sealed notes unlocked on a future date.
- **Music (Hangout)**: Curated **Chill Music** stations led by **City Pop** (default) and **OPM Chill**, **Jams** song queue with upvotes & Now Playing card, **Movies** watchlist with **"Spin to Pick"** tie-breaker & star ratings, **Quick Polls**, and event **Countdowns**.
- **Crew**: **Crew Rituals** card (daily check-in streak, interactive **3×3 Hangout Bingo**, and shareable **Weekly Recap**), cloud crew creation & invite codes, friends roster, **Crew Awards**, **Who Paid** bill splitting, plus inline **Profile** and **Settings** cards.

## Customization & Navigation

- **Quick Jump Palette**: Tap the top-bar search icon from any tab to jump directly to tabs, crews, Chill Music stations, or Settings.
- **Customizable Navigation Bar**: Reorder tabs, hide/show secondary tabs (keeps at least 3 visible plus your start screen), toggle labels vs. icon-only mode, choose your launch screen, and reset to defaults anytime.
- **Themes & Independent Accent Colors**: Combine any background style (`Auto`, `Spotify Dark`, `Pure Black`, `Ocean Slate`, `Cozy Dusk`, `Warm Paper`, `Clean White`, `Matcha Light`, `Soft Rose`) with an independent accent color (`Theme Default`, `Emerald`, `Cobalt`, `Coral`, `Amber`, `Plum`).
- **Profile Hub**: Persistent top-right profile & settings shortcut housing crew pet companions, appearance settings, and navigation customization.

## Tech Stack

- **UI**: Kotlin, Jetpack Compose, Material Design 3
- **State & Persistence**: MVVM (`ViewModel` + `StateFlow`), DataStore Preferences
- **Backend & Auth**: Cloud Firestore + Google Sign-In via Jetpack Credential Manager (plus local guest mode)
- **Media**: Coil + Android API 28+ `ImageDecoder` for animated GIFs and zero-permission Photo Picker (`PickVisualMedia`)
- **Testing**: JUnit & Robolectric JVM tests (`./gradlew :app:testDebugUnitTest`)

## Privacy & Data

- Sign in with Google to sync private crews in real time through Cloud Firestore, or tap **Explore as Guest** to try a local sample crew on the device.
- Location sharing is strictly opt-in (foreground only when you drop a pin or start **I'm Out**).
- Media selection uses Android's built-in Photo Picker with no broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` are never requested).

## GitHub Builds & Releases

Pushing to `main` or `master` (or running the **Build Android APK** workflow manually) automatically publishes APKs to the repository's **Releases → Latest** page:

- **`CrewPin-debug.apk`**: Built automatically using `debug.keystore.base64` (matching the Firebase SHA-1 registered for Google Sign-In), ready to install directly on Android.
- **`CrewPin-release.apk`** *(optional)*: Built and attached automatically once you add these GitHub repository secrets for your upload keystore (alias `upload`):
  - `RELEASE_KEYSTORE_BASE64`
  - `STORE_PASSWORD`
  - `KEY_PASSWORD`
