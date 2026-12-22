<p align="center">
  <img src="docs/images/banner.jpg" alt="CrewPin Banner" width="100%" />
</p>

<h1 align="center">CrewPin</h1>

<p align="center">
  <strong>Your private hangout hub for close friend groups.</strong><br />
  Group chat, live check-ins, shared music, memories, memes, hangout games, and bill splitting — synced in real time with Firebase or previewed locally as a guest.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Platform Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Language Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20M3-7C5CFF?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/Backend-Firebase%20Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black" alt="Firebase Firestore" />
  <img src="https://img.shields.io/badge/Themes-Sunny%20%26%20Midnight-FFE9A8?style=flat-square" alt="Sunny and Midnight Themes" />
</p>

<p align="center">
  <a href="#-app-preview">Preview</a> •
  <a href="#-what-you-can-do">Features</a> •
  <a href="#-how-it-works">How It Works</a> •
  <a href="#-getting-started">Getting Started</a> •
  <a href="#-privacy--permissions">Privacy</a> •
  <a href="#-download--github-builds">Downloads</a>
</p>

---

## ✨ App Preview

<p align="center">
  <img src="docs/images/all-screens.png" alt="CrewPin Sunny Theme Overview" width="100%" />
</p>

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/images/chat-sunny.png" alt="CrewPin Chat Screen" width="180" /><br />
      <strong>Chat</strong><br />
      <sub>Notes, replies, pins & typing</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/images/map-sunny.png" alt="CrewPin Map Screen" width="180" /><br />
      <strong>Map</strong><br />
      <sub>Live pings & saved spots</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/images/music-sunny.png" alt="CrewPin Music Screen" width="180" /><br />
      <strong>Music</strong><br />
      <sub>Chill stations & listening room</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/images/vault-sunny.png" alt="CrewPin Vault Screen" width="180" /><br />
      <strong>Vault</strong><br />
      <sub>Memes, quotes & capsules</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/images/crew-sunny.png" alt="CrewPin Crew Screen" width="180" /><br />
      <strong>Crew</strong><br />
      <sub>Streaks, invites & tools</sub>
    </td>
  </tr>
</table>

> **Two built-in looks:** Switch anytime between **Sunny** (warm cream, soft lavender, pastel tiles) and **Midnight** (deep charcoal and emerald accents), plus independent accent color choices.

---

## 🎯 What You Can Do

CrewPin opens right into **Chat** (you can change your start screen anytime) and organizes everything into **five tabs** you can reorder or hide:

### 💬 1. Chat
- **Message Replies:** Swipe or long-press any message to reply with a quoted preview — tap the quote to jump back and highlight the original message.
- **Pinned Messages Banner:** Pin important plans (addresses, times, links) straight to a compact bar under the notes strip. Cycle through multiple pins, tap to jump, or unpin in one tap.
- **Live Typing Indicator:** Animated dots show who in your crew is currently typing in real time.
- **Active Notes Strip:** Post short Instagram Notes-style status bubbles (mood, song, or quick update) at the top of chat — collapse them whenever you want a cleaner screen.
- **Rich Sharing:** Send text, emoji reactions, camera snaps, photos (via the zero-permission Android Photo Picker), files, and voice messages.

### 📍 2. Map
- **I'm Out (Opt-In):** Turn on temporary live sharing with an auto-stop timer when you head out.
- **Come Through Pin:** Drop a meetup pin so friends know where to pull up.
- **Home Safe Check-In:** One-tap reassurance that notifies your crew you made it back.
- **Our Spots:** Save favorite cafés, restaurants, hangout spots, and *"Never Again"* warnings.

### 🎧 3. Music (Hangout)
- **Chill Music Stations:** Play curated **City Pop**, **OPM Chill**, and **Lo-fi** mixes.
- **Jams & Listening Room:** Queue tracks, upvote songs, and tune into what your crew is playing with a persistent mini-player across tabs.
- **Movie Nights:** Shared watchlist with star ratings and a **"Spin to Pick"** tie-breaker.
- **Quick Polls & Countdowns:** Vote on hangout plans and count down to trips or events.

### 🗂️ 4. Vault
- **Notes & Status:** Browse crew life updates, rants, and wins with wrapping reaction chips.
- **Memes:** Save stickers, photos, and animated GIFs with fullscreen preview and laugh counts.
- **Memories:** Keep favorite group moments tied to photos and locations.
- **Quotes:** Collect iconic crew quotes and play **"Guess Who Said It?"**.
- **Time Capsules:** Seal notes that stay locked until a chosen future date.

### 👥 5. Crew
- **Crew Switcher:** Create multiple crews or switch between them with quick pills at the top.
- **Easy Invites:** Copy, share, or tap the invite code icon to open a **large, readable invite code card** for friends sitting next to you.
- **Daily Check-In Streak:** Answer today's crew prompt to extend your streak and automatically sync it to the leaderboard.
- **Leaderboard & Badges:** See who is leading daily check-ins, pins, and chat activity, and unlock badges (`First check-in`, `3-day spark`, `Week warrior`, `Active voice`, `Safe crew`, `Pin curator`).
- **Hangout Tools:**
  - **Hangout Bingo** — interactive 3×3 checklist for your group.
  - **Pick for Us** — spinning wheel to settle *"Where should we eat?"*.
  - **Split a Bill** — track shared expenses and see exactly who owes whom.
  - **Crew Recap** — instant stats summary ready to share.
- **Moderation & Safety:** Creator and co-admin controls to manage members, rotate invite codes, mute, or block users.

---

## ⚡ How It Works

| Mode | Best For | Sync & Account |
| :--- | :--- | :--- |
| **Google Sign-In** | Real friend groups | Real-time sync across devices via Cloud Firestore |
| **Explore as Guest** | Quick try-out | Local sample crew on your device (no account needed) |

- **Smart Local Notifications:** When someone else in your crew sends a new chat message or drops a **Home Safe / Come Through / I'm Out** check-in while the app is in the background, CrewPin sends a local Android notification directly from live Firestore updates — no extra cloud messaging server setup required. Tap a notification to jump straight to **Chat** or **Map**.
- **Quick Jump Search:** Tap the search icon in the top bar from any tab to jump directly to a crew, tab, music station, or Settings.
- **Custom Navigation:** Reorder tabs, toggle icon labels, hide secondary tabs, and choose your launch screen inside the Profile Hub.

---

## 🚀 Getting Started

### Option A — Install the APK (Fastest)
1. Open the repository's **Releases → Latest** page.
2. Download **`CrewPin-debug.apk`** and install it on your Android phone.
3. Sign in with Google to create or join a crew with an invite code — or tap **Explore as Guest** to look around immediately.

### Option B — Build Locally from Source
1. Clone this repository and open it in **Android Studio**.
2. Copy `.env.example` to `.env` if you want optional Spotify or Cloudinary features:
   - `SPOTIFY_CLIENT_ID` — optional, for Spotify PKCE login (`crewpin://spotify-callback`) and Now Playing sync.
   - `CLOUDINARY_CLOUD_NAME` & `CLOUDINARY_UPLOAD_PRESET` — optional, for signed-in photo/GIF uploads.
3. Make sure your `app/google-services.json` is in place if you want Google Sign-In and Firestore sync. *(Without it, Guest Preview still works.)*
4. Run the app on an Android device or emulator.

---

## 🔒 Privacy & Permissions

CrewPin is built with least-privilege permissions so it only asks for what a feature actually needs:

| Permission | Why It's Used | Required? |
| :--- | :--- | :--- |
| **Notifications** (`POST_NOTIFICATIONS`) | Alerts for new crew messages and check-ins (Android 13+) | Optional — can be declined anytime |
| **Location** (`ACCESS_FINE_LOCATION` / `COARSE`) | Only when you tap **I'm Out** or drop a meetup pin | Optional & opt-in only |
| **Camera** (`CAMERA`) | Taking photos directly inside chat or vault | Optional |
| **Microphone** (`RECORD_AUDIO`) | Recording voice messages in chat | Optional |
| **Photo Picker** (`PickVisualMedia`) | Selecting photos/GIFs without broad storage access | Zero storage permission required |

- **No broad storage access:** CrewPin never requests `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, or `READ_MEDIA_VIDEO`.
- **Muted & blocked users respected:** Notifications and typing indicators automatically skip muted and blocked members.
- **Crew-only Firestore rules:** Every message, pin, typing indicator, and profile is locked to verified crew members via tested `firestore.rules`.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **UI** | Kotlin, Jetpack Compose, Material Design 3, adaptive Window Size Classes |
| **Architecture** | MVVM (`ViewModel` + `StateFlow`), DataStore Preferences |
| **Backend & Auth** | Firebase Cloud Firestore, Google Sign-In via Jetpack Credential Manager |
| **Media & Images** | Coil, Android `ImageDecoder` (GIFs), Android Photo Picker |
| **Notifications** | Android NotificationManager channels (`crew_messages`, `crew_checkins`) |
| **Testing** | JUnit, Robolectric JVM tests, Firebase Firestore Rules unit tests |

### Running Tests Locally

```bash
# Android JVM & Robolectric tests
./gradlew :app:testDebugUnitTest

# Firestore security rules tests (with Firestore emulator running on 127.0.0.1:8085)
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## 📦 Download & GitHub Builds

Pushing to `main` or `master` (or running the **Build Android APK** GitHub Actions workflow manually) automatically builds and publishes APKs to **Releases → Latest**:

- **`CrewPin-debug.apk`** — built automatically using `debug.keystore.base64` (matching the Firebase SHA-1 registered for Google Sign-In), ready to install directly.
- **`CrewPin-release.apk`** *(optional)* — attached automatically once you add these repository secrets for your upload keystore:
  - `RELEASE_KEYSTORE_BASE64`
  - `STORE_PASSWORD`
  - `KEY_PASSWORD`

Other optional GitHub Actions secrets supported by the workflow:

- `DEBUG_KEYSTORE_BASE64`
- `GOOGLE_SERVICES_JSON_BASE64`
- `SPOTIFY_CLIENT_ID`
- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_UPLOAD_PRESET`

---

<p align="center">
  <sub>Made for close crews who actually show up.</sub>
</p>
