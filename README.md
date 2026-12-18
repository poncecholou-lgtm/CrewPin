# RelayKey

**RelayKey** is an Android app that lets you chat with **Claude** using multiple Anthropic API keys. When one key runs out of credits or hits a limit, RelayKey automatically switches to your backup key and keeps your conversation going without losing any messages.

> **Important:** RelayKey works inside its own built-in **Claude** chat tab using API keys from `console.anthropic.com`. It does not switch accounts inside the separate official Claude app or website (and free `claude.ai` chat limits are separate from API credits).

---

## Download (Android APK)

1. Open the **[Latest Release](https://github.com/poncecholou-lgtm/RelayKey/releases/latest)** page.
2. Tap **`RelayKey-debug.apk`** to download.
3. Open the downloaded file to install it on your Android phone.

*Note on antivirus warnings:* Because this APK is a sideloaded development (debug-signed) build from GitHub Actions rather than the Google Play Store, some antivirus apps may show a false-positive warning. All source code in this repository is public and built automatically via GitHub Actions.

---

## What It Does

- **Automatic Key Switching:** When your active Claude API key runs out of credits or hits a rate limit, RelayKey moves to the next ready backup key and replays your chat history so Claude remembers everything.
- **Private Local Storage:** Your API keys stay on your phone and are encrypted with Android Keystore.
- **Notification Bar Quick Dashboard:** A persistent notification card shows which key is active, how much allowance is left, and quick buttons for **Next Key**, **Open Chat**, and **Pause**.
- **Custom Switch Alerts:** Choose silent, standard, or urgent alerts, vibration style, and your own custom alert title and message.
- **Built-in Guide & Practice Demo:** Test how automatic switching works with fake practice accounts before adding real keys.

---

## How to Use (3 Simple Steps)

### 1. Get your Claude API keys
- Sign in to **[console.anthropic.com](https://console.anthropic.com)**.
- Create an API key (it starts with `sk-ant-...`).
- Repeat on a backup account if you want automatic switching.

### 2. Add them in the `Keys` tab
- Tap **`+`** in the bottom-right corner.
- Give each key a name (for example, *Main* and *Backup*), paste the key, and save.
- Keys are used from **top to bottom** (`#1` first, then `#2`, `#3`, etc.).
- Use the arrows to reorder keys, the shield icon to verify a key, or pause/delete keys anytime.

### 3. Start chatting in the `Claude` tab
- Pick a Claude model at the top and send messages like any normal chat app.
- Start new conversations with **`+`** or switch between past chats with the history icon.
- If your current key runs out mid-chat, RelayKey switches to your backup key automatically and shows a small **Switched** line right inside the conversation.

---

## App Tabs

| Tab | What it does |
| --- | --- |
| **Monitor** | Home screen showing the active key, remaining meter, **Ready / Low / Empty** counts, quick **Switch Backup** button, recent switches, and the **How It Works & Demo** button. |
| **Claude** | Built-in chat screen with automatic backup switching. |
| **Keys** | Add, test, reorder, pause, or delete your API keys. |
| **Alerts** | Turn the notification bar dashboard and auto-switch on/off, set low-balance warning levels and wait times, and customize or test switch alerts. |

---

## Try It Without Real Keys

Not ready to add API keys yet? Open the **Monitor** tab and tap **Try Demo** (or **Open** next to *How It Works & Demo*). It runs a safe practice chat using fake accounts so you can watch an automatic switch and preview a sample alert without touching your real keys.

---

## Automatic Builds

Every push to `main` (or manual run in the **Actions** tab) runs `.github/workflows/build-apk.yml`, which builds `RelayKey-debug.apk` and updates the public **`latest`** GitHub Release automatically.
