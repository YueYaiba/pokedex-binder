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
- **Sync between devices (optional):** run the small sync server on your own computer and your binders and card pictures stay the same on your phone, PC and other devices. See [Sync between your devices](#sync-between-your-devices).

## Running it

- **Locally:** open `index.html` in any modern browser. The live camera needs the page to be served over https (or localhost). Otherwise the scanner uses photos.
- **Online:** [pokebinder.org](https://pokebinder.org), served by GitHub Pages from this repository's `main` branch.
- **Android:** install the APK from [Releases](https://github.com/YueYaiba/pokedex-binder/releases/latest). The app reads cards on the phone with Google ML Kit, so scanning works offline.

## Sync between your devices

Sync is optional. It uses a small server that you run yourself on a computer in your home, so your binders never go to anyone else's server. Everything you change on one device shows up on the others: binders, save slots, collected cards and card pictures. If two devices change different things, both changes are kept.

The server is in the [`sync-server/`](sync-server) folder. It needs [Node.js](https://nodejs.org) 18 or newer and nothing else.

### Set up the server

1. Install Node.js (the LTS version) on the computer that will run the server. It should be one that stays on.
2. Download this repository and copy the `sync-server` folder to that computer, for example to `C:\PokedexSync`.
3. Start it:
   - **Windows, starting automatically with Windows:** open PowerShell as administrator and run:
     ```
     cd C:\PokedexSync
     powershell -ExecutionPolicy Bypass -File .\install-autostart.ps1
     ```
     This opens the port for your local network in Windows Firewall, starts the server in the background every time Windows starts, and prints the server address and the sync key.
   - **Windows, just to try it:** double-click `start-sync-server.bat`.
   - **Any system (Windows, macOS, Linux):** run `node server.js` in the `sync-server` folder.
4. The first start creates `config.json` with a random **sync key** and prints it. Keep it private: anyone with the key can read and change your synced binders. The port is 8787; you can change it in `config.json` and restart.

To check that it's running, open `http://localhost:8787/api/ping` on that computer. It should show `{"app":"dexbinder-sync"}`.

### Connect your devices

On each device, go to **Settings → Sync** and enter:

- **Server address:** the server computer's local address and port, for example `http://192.168.1.50:8787`. On Windows, `ipconfig` shows the address (IPv4 Address).
- **Sync key:** the key from `config.json`.

Then tick **Sync automatically**. The app syncs a moment after every change, when you open it, and every 30 seconds while it's open.

- **Android app:** works with the address above.
- **On a PC or other device in a browser:** open `http://<server address>:8787/`. The server also serves the binder page, and the address fills itself in. The website at pokebinder.org can't connect to a plain `http://` server on your network, because browsers block that from an `https` page. Opening the binder from the server address avoids this. On a page that isn't `https`, the live camera isn't available and the scanner uses photos instead.
- **First sync:** set up the device that already has your binders first, so it uploads them. If a device that has its own binders joins later, it asks whether to keep the server's binders or its own.

### Your synced data

- `data/state.json` holds your binders. `data/pics/` holds the card pictures.
- `data/history/` keeps the last 100 versions of your binders. To go back to one, stop the server, copy it over `state.json`, and start the server again.
- To lock out every device, change `token` in `config.json` and restart the server, then enter the new key on your devices.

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

Your binders are stored in your browser or the app (local storage and IndexedDB). Card photos and scans are processed and kept on your device and aren't uploaded anywhere. Clearing site or app data erases your progress, so export a backup now and then. Nothing leaves your device unless you set up [sync](#sync-between-your-devices) with your own server, and then it goes only to that server.

## Credits

- Pokémon names, numbers and Pokédex entries come from [PokéAPI](https://pokeapi.co/), and sprites from the [PokeAPI sprites repository](https://github.com/PokeAPI/sprites).
- This is an unofficial fan project, not affiliated with or endorsed by Nintendo, Creatures Inc., GAME FREAK inc., or The Pokémon Company. Pokémon and Pokémon character names are trademarks of their respective owners.
