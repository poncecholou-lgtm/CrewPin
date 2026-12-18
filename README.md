# RelayKey

**RelayKey** is an Android app that lets you chat using multiple AI API keys — including **free OpenRouter and Google Gemini keys** (no credit card required) as well as **Anthropic Claude** keys. When one key runs out of credits or hits a limit, RelayKey automatically switches to your backup key and keeps your conversation going without losing any messages.

> **Important:** RelayKey works inside its own built-in **Chat** tab using API keys. It does not switch accounts inside the separate official Claude, Gemini, or ChatGPT apps or websites.

---

## Download (Android APK)

1. Open the **[Latest Release](https://github.com/poncecholou-lgtm/RelayKey/releases/latest)** page.
2. Tap **`RelayKey-debug.apk`** to download.
3. Open the downloaded file to install it on your Android phone.

*Note on antivirus warnings:* Because this APK is a sideloaded development (debug-signed) build from GitHub Actions rather than the Google Play Store, some antivirus apps may show a false-positive warning. All source code in this repository is public and built automatically via GitHub Actions.

---

## What It Does

- **Free-Tier Friendly:** Mix and match **OpenRouter (Free)**, **Gemini (Free)**, and **Claude** API keys in the same backup list.
- **Automatic Key Switching:** When your active key runs out of credits or hits a rate limit, RelayKey moves to the next ready backup key and replays your chat history so the AI remembers everything.
- **Private Local Storage:** Your API keys stay on your phone and are encrypted with Android Keystore.
- **Notification Bar Quick Dashboard:** A persistent notification card shows which key is active, how much allowance is left, and quick buttons for **Next Key**, **Open Chat**, and **Pause**.
- **Custom Switch Alerts:** Choose silent, standard, or urgent alerts, vibration style, and your own custom alert title and message.
- **Built-in Guide & Practice Demo:** Test how automatic switching works with fake practice accounts before adding real keys.

---

## How to Use (3 Simple Steps)

### 1. Get a free API key (no card needed)
Pick one or more services — you can even use two free keys together:
- **OpenRouter (Free):** Sign in at **[openrouter.ai/keys](https://openrouter.ai/keys)** and create a key (starts with `sk-or-v1-...`). Pick **Auto Free** to automatically use available free models.
- **Google Gemini (Free):** Sign in at **[aistudio.google.com/apikey](https://aistudio.google.com/apikey)** and create a key (starts with `AIza...`).
- **Anthropic Claude (Paid API):** Create a key at **[console.anthropic.com](https://console.anthropic.com)** (starts with `sk-ant-...`; requires prepaid API credits).

### 2. Add them in the `Keys` tab
- Tap **`+`** in the bottom-right corner.
- Choose your service (**OpenRouter (Free)**, **Gemini (Free)**, or **Claude**), give it a name (for example, *Free Main* and *Gemini Backup*), paste the key, and save.
- Keys are used from **top to bottom** (`#1` first, then `#2`, `#3`, etc.).
- Use the arrows to reorder keys, the shield icon to verify a key, or pause/delete keys anytime.

### 3. Start chatting in the `Chat` tab
- Pick a model at the top and send messages like any normal chat app.
- Start new conversations with **`+`** or switch between past chats with the history icon.
- If your current key runs out mid-chat, RelayKey switches to your backup key automatically—even across providers—and shows a small **Switched** line right inside the conversation.

---

## App Tabs

| Tab | What it does |
| --- | --- |
| **Monitor** | Home screen showing the active key, remaining meter, **Ready / Low / Empty** counts, quick **Switch Backup** button, recent switches, and the **How It Works & Demo** button. |
| **Chat** | Built-in chat screen with automatic cross-provider backup switching. |
| **Keys** | Add, test, reorder, pause, or delete your OpenRouter, Gemini, and Claude keys. |
| **Alerts** | Turn the notification bar dashboard and auto-switch on/off, set low-balance warning levels and wait times, and customize or test switch alerts. |

---

## Try It Without Real Keys

Not ready to add API keys yet? Open the **Monitor** tab and tap **Try Demo** (or **Open** next to *How It Works & Demo*). It runs a safe practice chat using fake accounts so you can watch an automatic switch and preview a sample alert without touching your real keys.

---

## Automatic Builds

Every push to `main` (or manual run in the **Actions** tab) runs `.github/workflows/build-apk.yml`, which builds `RelayKey-debug.apk` and updates the public **`latest`** GitHub Release automatically.
