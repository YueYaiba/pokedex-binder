# Pokédex Binder

A single-file web app, and an Android app, for planning and tracking a Pokémon TCG binder collection.

**Use it online:** [pokebinder.org](https://pokebinder.org). There's nothing to install, and your binders stay in your browser.

**Android app:** download the APK from [Releases](https://github.com/YueYaiba/pokedex-binder/releases/latest).

## Screenshots

<table>
  <tr>
    <td align="center"><img src="screenshots/title-screen.png" alt="Title screen with the binder list" width="300"><br><sub>Title screen</sub></td>
    <td align="center"><img src="screenshots/binder-page.png" alt="A binder page with collected cards" width="300"><br><sub>Binder page</sub></td>
    <td align="center"><img src="screenshots/pokedex-entry.png" alt="Pokédex entry for Glaceon" width="300"><br><sub>Pokédex entry (long-press a pocket)</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/card-scanner.png" alt="Card scanner with the camera frame" width="300"><br><sub>Card scanner</sub></td>
    <td align="center" colspan="2"><img src="screenshots/settings.png" alt="Settings page" width="460"><br><sub>Settings, with offline sprites and backups</sub></td>
  </tr>
</table>

## Features

- **Up to 20 binders**, each with its own name, generations, total slots, page layout (columns × rows), forms included and cover color.
- **Binder pages with a page-turn animation.** Swipe on a phone, or use the buttons and arrow keys.
- **Slots in Pokédex order.** An optional mode keeps evolution lines together.
- **Card scanner.** Point the camera at a card, or pick a photo. The scanner reads the name, works out the Pokémon, form and card language (English, French, German, Spanish, Italian, Portuguese, Dutch, Simplified and Traditional Chinese, Japanese, Korean), and lets you check or edit it and set the rarity before adding it.
- **Card pictures.** Save the scanned picture of a card and show it in its pocket instead of the sprite, with a button to switch between the two.
- **Pokédex screen.** Long-press a pocket (or right-click it) to see the Pokémon's sprite or card picture, types, category, height, weight and Pokédex entry.
- **Card details per slot:** rarity (reverse holo, holo, Ultra Rare, Illustration / Special rare) and language (13 TCG languages).
- **Stats:** completion overall, by generation, by form category, by card type and by language.
- **5 save slots per binder**, copy between slots, and search that jumps to a Pokémon's page and slot.
- **Works offline.** Sprites and Pokédex entries are saved on the device as you use them, and *Settings → Download all sprites* fetches every sprite at once.
- **Backups:** export and import a single binder or everything, as `.json` or, with card pictures, as `.zip`.

## Running it

- **Locally:** open `index.html` in any modern browser. The live camera needs the page to be served over https (or localhost). Otherwise the scanner uses photos.
- **Online:** [pokebinder.org](https://pokebinder.org), served by GitHub Pages from this repository's `main` branch.
- **Android:** install the APK from [Releases](https://github.com/YueYaiba/pokedex-binder/releases/latest). The app reads cards on the phone with Google ML Kit, so scanning works offline.

## Building the Android app

The Android project is in the [`android/`](android) folder. It's a small WebView app that shows the same page as the website (`android/app/src/main/assets/index.html`, a copy of the root `index.html`), plus a few native helpers: camera access, saving backups to Downloads, and Google ML Kit text recognition for the scanner.

1. Open the `android` folder in Android Studio and let Gradle sync.
2. Build a test version with *Build → Build App Bundle(s) / APK(s) → Build APK(s)*, or run `gradlew assembleDebug`.
3. For a release, use *Build → Generate Signed App Bundle / APK* with your own key. Keep the key file and passwords out of the repository.

When you change `index.html`, copy it to `android/app/src/main/assets/index.html` before building the app.

## Text recognition

- **Android app:** Google ML Kit text recognition (Latin, Chinese, Japanese, Korean), on the device.
- **Website:** [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) through [ppu-paddle-ocr](https://github.com/PT-Perkasa-Pilar-Utama/ppu-paddle-ocr), with [Tesseract.js](https://github.com/naptha/tesseract.js) as a fallback. The reader is downloaded the first time you scan.

## Data and privacy

Your binders are stored in your browser or the app (local storage and IndexedDB). Card photos and scans are processed and kept on your device and aren't uploaded anywhere. Clearing site or app data erases your progress, so export a backup now and then. Nothing syncs between devices.

## Credits

- Pokémon names, numbers and Pokédex entries come from [PokéAPI](https://pokeapi.co/), and sprites from the [PokeAPI sprites repository](https://github.com/PokeAPI/sprites).
- This is an unofficial fan project, not affiliated with or endorsed by Nintendo, Creatures Inc., GAME FREAK inc., or The Pokémon Company. Pokémon and Pokémon character names are trademarks of their respective owners.
