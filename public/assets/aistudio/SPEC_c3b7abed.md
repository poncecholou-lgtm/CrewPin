# Sunny theme: exact spec

The reference is `design-source.html` (open it in a browser) and the PNGs in `screens/`. They are the source of truth. If this text and the pictures disagree, the pictures win.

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
See `tokens.json` and `theme.css`. Never hard-code a color inside a screen.
