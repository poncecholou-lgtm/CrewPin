# Design brief: make my app look exactly like the attached pictures

Send this in 3 parts if your tool has a message limit. Attach the pictures with PART 1.

Pictures to attach: all-screens.png (everything on one page), then chat-sunny.png, music-sunny.png, map-sunny.png, vault-sunny.png, crew-sunny.png (one screen each, sharper).

---

## PART 1: Instructions (paste this first, with the pictures)

Make my app look EXACTLY like the attached pictures. This is not a redesign and not "inspired by". Match it as closely as possible.

What I'm giving you:
- The pictures: the target look
- PART 2 below: exact sizes, radii, spacing and fonts
- PART 3 below: exact colors for Sunny (the new default) and Midnight (my current dark look)

Rules:
1. Colors, radii, spacing and font sizes must be exactly the values in PART 2 and PART 3. Do not round, "improve" or pick similar values.
2. Put every color in one theme file using the names in PART 3. Screens never contain a color code.
3. Sunny is the default theme. Midnight is my current dark look and must stay exactly as it is today. Add a switch in Settings > Appearance.
4. Do not change any features or behavior, only the look.
5. Use outline icons with stroke 1.75. No emoji as UI icons.
6. Do one screen at a time in this order: Chat, Music, Map, Vault, Crew, then Profile, New Note and Settings. After each screen:
   a. Take a screenshot of the running app.
   b. Put it next to the matching picture and list every difference you can see (color, size, spacing, radius, font, icon).
   c. Fix the differences, then show me both and wait for my OK.
7. If something can't be done in my app's framework, tell me exactly what and suggest the closest option. Don't silently skip it.

Start by listing the files you will change and where the colors live today.

---

## PART 2: Exact sizes (paste second)

# Sunny theme: exact spec

The attached pictures are the source of truth. If this text and the pictures disagree, the pictures win.

All sizes below are in dp (Android) or px (web), used 1:1. The reference frame is 300 wide, so on a 360-wide phone keep the same sizes and let the content area stretch. Do not scale fonts or icons.

## Font
System font (Roboto on Android, system-ui on web). No custom font.
- Screen title: 17, bold (700)
- Body text and messages: 13, regular
- Buttons: 14, semibold (600). Small buttons and chips: 12 to 13
- Small and secondary text: 12, muted color
- Captions and times: 11
- Badges (ADMIN, GIF, 4x): 10, bold (700)
- Nav labels: 11 (active tab 600)

## Shape
- Cards and bubbles: radius 16. Chat bubble: the corner nearest the sender is 4 (others: top-left 4, mine: top-right 4)
- Images and GIFs: radius 12
- Buttons, chips, input, badges: pill (radius 16 to 22, input 20)
- Icon tiles: 40 x 40, radius 12
- Floating "+" button: 52 x 52, radius 16, purple, shadow 0 6 14 rgba(124,92,255,.35), 16 from the right, 78 above the bottom
- Avatars: circles. Sizes: header 34, notes 46, crew members 32, crew header 44, profile 96
- Online dot: 28 percent of avatar size (min 10), mint, 2 border in the screen background color, bottom-right
- Card shadow: 0 1 3 rgba(60,40,100,.08)

## Spacing
- Screen side padding: 16
- Header: padding 16 16 8, title left, search icon and avatar on the right with 10 between
- Card inner padding: 12. Message bubble padding: 9 vertical, 12 horizontal
- Gaps between elements: 8, 10 or 12 (use these three only)
- Bottom nav: padding 8 top, 10 bottom, white, 1 top border in the border color

## Bottom nav
Five tabs: Chat, Map, Music, Vault, Crew. Icons 20 (stroke 1.75). Labels 11. Inactive: #8B85A3. Active: purple text #5B3FD6, label bold, icon inside a soft purple pill 56 x 30 (radius 15, color #EDE7FF).

## Screens
**Chat:** header "calibaddiepics Chat" with search and avatar. Row: crew chip (soft purple, purple text, bold) + "3 online" (muted) + "New Note" purple pill button. Notes row: 3 notes, each a pastel bubble above a 46 avatar with a name below (yellow, pink, mint, assigned by user id). Messages: name bold 12 + ADMIN badge (yellow) + time; others' bubble white; mine purple with white text, right aligned. Image messages: white card, 6 padding, image radius 12. Input row: clip and camera icons, white pill "Message #general", 36 purple mic circle.

**Music:** header "Music". Tabs Soundtrip, Movies, Polls (active: purple bold with 3 underline). Buttons Search (purple) and Upload (white with border) side by side. "Chill music" row with "Play mix" in purple. Three vibe cards (soft purple, pink, mint). Track rows inside one white card: 40 pastel tile, title 13 bold, artist 12 muted, 30 purple round play button, plus icon. Listening room card with coral "Live" pill button. Mini player: soft purple bar with pause.

**Map:** the map fills the top 300 and is a soft cream map (land #F6EFE4, parks #CFEFD9, river #BFE3F5, roads white). Pins are circles with a white border (yours is purple with a pulse). Top overlay: "Map" title and "Synced" chip. Filter chips Live (active), Memories, Spots. White card at the bottom of the map: "Sharing live, 54 min left" with coral "Stop". Bottom sheet (radius 20 top) with I'm out (purple) and Home safe (mint) buttons, "Drop a meetup pin" row, and the latest check-in.

**Vault:** header "Vault", scrollable tabs (Notes, Memories, Quotes, Memes with count, Capsules), filter chips. Meme card: white, title 14 bold with GIF badge (soft purple) and 4x badge (yellow), image 170 high radius 12 with dark GIF badge bottom-left, then "+1 Laugh" soft purple pill, "by name", share and delete icons. Note card below. Floating "+" button.

**Crew:** header "Crew". Crew name 15 bold with 46 soft purple icon circle, chips to switch crews, invite code box (white, border, copy/share/QR icons), member avatars with online dots, yellow daily prompt card with purple "Check in", then three rows (Hangout bingo purple tile, Split a bill mint tile, Crew recap pink tile) with a divider line between.

## Icons
Use the supplied icon set: outline, stroke 1.75, round ends, 20 in the nav and 18 to 20 elsewhere. Do not use filled icons or emoji for UI icons.

## Colors
See PART 3. Never hard-code a color inside a screen.


---

## PART 3: Exact colors (paste third)

```css
/* Sunny (default) and Midnight (current dark look). Screens must use these names only. */
:root, [data-theme="sunny"] {
  --background:#FFF8F0; --card:#FFFFFF; --text:#2B2540; --muted:#7A7490;
  --primary:#7C5CFF; --on-primary:#FFFFFF; --soft:#EDE7FF; --purple-text:#5B3FD6;
  --yellow:#FFE9A8; --yellow-text:#7A5200; --badge-yellow-text:#8A5A00;
  --pink:#FFDCEA; --pink-text:#A3245A; --mint:#D6F5E6; --mint-text:#0F6B45;
  --live:#FF5C7A; --online:#3DDC97; --border:#EADFD2; --nav-bg:#FFFFFF; --nav-icon:#8B85A3;
  --input-bg:#FFFFFF; --bubble-other:#FFFFFF; --bubble-other-border:transparent;
  --shadow-card:0 1px 3px rgba(60,40,100,.08); --shadow-fab:0 6px 14px rgba(124,92,255,.35);
}
[data-theme="midnight"] {
  --background:#0B0D0C; --card:#171B19; --text:#EAF0EC; --muted:#93A097;
  --primary:#A78BFA; --on-primary:#1A1033; --soft:#2A2442; --purple-text:#C4B5FD;
  --yellow:#1D2A22; --yellow-text:#8EE6B4; --badge-yellow-text:#F5C451;
  --pink:#1D2420; --pink-text:#C9D3CD; --mint:#1D2420; --mint-text:#C9D3CD;
  --live:#FF5C7A; --online:#22C55E; --border:#2A332E; --nav-bg:#121614; --nav-icon:#93A097;
  --input-bg:#121614; --bubble-other:#171B19; --bubble-other-border:#222A25;
  --shadow-card:none; --shadow-fab:none;
}
```

The same colors as JSON (use whichever format fits your app):

```json
{
  "note": "Sunny = the new default theme. Midnight = the current dark theme: replace the Midnight values below with the exact colors the app uses today.",
  "sunny": {
    "background": "#FFF8F0", "card": "#FFFFFF", "text": "#2B2540", "muted": "#7A7490",
    "primary": "#7C5CFF", "onPrimary": "#FFFFFF", "softPurple": "#EDE7FF", "purpleText": "#5B3FD6",
    "yellow": "#FFE9A8", "yellowText": "#7A5200", "badgeYellowText": "#8A5A00",
    "pink": "#FFDCEA", "pinkText": "#A3245A", "mint": "#D6F5E6", "mintText": "#0F6B45",
    "live": "#FF5C7A", "online": "#3DDC97", "border": "#EADFD2", "navBackground": "#FFFFFF",
    "navIconInactive": "#8B85A3", "inputBackground": "#FFFFFF", "bubbleOther": "#FFFFFF",
    "cardShadow": "0 1px 3px rgba(60,40,100,0.08)", "fabShadow": "0 6px 14px rgba(124,92,255,0.35)"
  },
  "midnight": {
    "background": "#0B0D0C", "card": "#171B19", "text": "#EAF0EC", "muted": "#93A097",
    "primary": "#A78BFA", "onPrimary": "#1A1033", "softPurple": "#2A2442", "purpleText": "#C4B5FD",
    "yellow": "#1D2A22", "yellowText": "#8EE6B4", "pink": "#1D2420", "pinkText": "#C9D3CD",
    "mint": "#1D2420", "mintText": "#C9D3CD", "live": "#FF5C7A", "online": "#22C55E",
    "border": "#2A332E", "navBackground": "#121614", "navIconInactive": "#93A097",
    "inputBackground": "#121614", "bubbleOther": "#171B19", "bubbleOtherBorder": "#222A25",
    "cardShadow": "none"
  }
}
```
