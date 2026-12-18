# CrewPin

A friend-group hangout app for live check-ins, shared memories, inside jokes, music jams, movie nights, polls, chat, and bill splitting — synced live with Firebase and Google Sign-In.

## Features (5 Tabs)

- **Map**: Opt-in **"I'm Out"** live status with auto-stop timer, **"Come Through"** meetup pin, **"Home Safe"** check-in, interactive hangout map, and **Our Spots** (cafés, food, hangouts, and "Never Again" warnings).
- **Vault**: **Memories** with photo picker & location pins, **Quotes** board with playable **"Guess Who Said It?"** quiz, **Inside Jokes** dictionary with `+1` counter, and sealed **Time Capsules**.
- **Hangout**: **Jams** song queue with upvotes & Now Playing card (plus Spotify/YouTube links), **Movies** watchlist with **"Spin to Pick"** tie-breaker & star ratings, **Quick Polls**, and event **Countdowns**.
- **Chat**: Group feed with emoji reactions, auto-posted hangout cards (check-ins, memories, jams, movies, expenses), and one-tap **Share Recap**.
- **Crew**: Create or join a private cloud crew via invite code, manage your friends roster, view auto-computed **Crew Awards**, and auto-split bills with **Who Paid**.

## Privacy & Data

- Sign in with Google to sync your private crews in real time through Cloud Firestore.
- Location sharing is strictly opt-in (foreground only when you drop a pin or start **I'm Out**).
- Photo selection uses Android's built-in Photo Picker without broad storage permissions.

## Download APK

Updated debug builds are published via GitHub Actions to:
`https://github.com/poncecholou-lgtm/RelayKey/releases/latest`
