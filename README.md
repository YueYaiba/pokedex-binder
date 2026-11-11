# Pokédex Binder

A single-file web app for planning and tracking a Pokémon TCG binder collection. Open `index.html` in a browser, or host it on GitHub Pages, and you're running. There's nothing to install or build.

## Features

- **Up to 20 binders**, each with its own name, generations, total slots, page layout (columns × rows), forms included and cover color.
- **Binder pages with a page-turn animation.** Swipe on a phone, or use the buttons and arrow keys.
- **Slots in Pokédex order.** An optional mode keeps evolution lines together, with each line placed at its earliest-numbered member.
- **Card details per slot:** rarity (reverse holo, holo, Ultra Rare, Illustration / Special rare) and language (13 TCG languages), with an expanding picker.
- **Stats:** completion overall, by generation, by form category, by card type and by language.
- **5 save slots per binder**, copy between slots, and search that jumps to a Pokémon's page and slot.
- **Backups:** export and import a single binder or everything as JSON.

## Running it

- **Locally:** open `index.html` in any modern browser.
- **GitHub Pages:** in the repository go to *Settings → Pages*, choose *Deploy from a branch*, pick `main` and `/ (root)`, and save. The app is then served at `https://<your-username>.github.io/<repo-name>/`.
- **Android:** the page works inside a WebView. When an `AndroidBridge` object with a `saveText(filename, text)` method is present, exports are saved through it.

## Data and privacy

Everything is stored in your browser's local storage, so nothing is sent to a server. Clearing site data erases your progress, so use the backup export now and then. Local storage is per browser and per device, and nothing syncs between them.

## Credits

- Pokémon names and numbers come from [PokéAPI](https://pokeapi.co/), and sprites from the [PokeAPI sprites repository](https://github.com/PokeAPI/sprites). Sprites need an internet connection.
- This is an unofficial fan project, not affiliated with or endorsed by Nintendo, Creatures Inc., GAME FREAK inc., or The Pokémon Company. Pokémon and Pokémon character names are trademarks of their respective owners.
