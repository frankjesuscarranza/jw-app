<img src="icono-jw-tablet.png" width="88" align="right" alt="JW App icon">

# JW App

[Español](README.md) · **English**

[![Latest release](https://img.shields.io/github/v/release/frankjesuscarranza/jw-app?label=release&color=4a6da7)](https://github.com/frankjesuscarranza/jw-app/releases)
[![License](https://img.shields.io/badge/license-MIT-green)](LICENSE)

A platform of unofficial apps for the daily text from “Examining the Scriptures
Daily” and the Bible (New World Translation) with study notes, built for fast,
comfortable reading. Today there is the **tablet** app (Android, Kotlin + Jetpack
Compose); the plan is to grow towards **mobile** and **PC**.

> **Unofficial project.** It has no affiliation with the organization of Jehovah's
> Witnesses or with Watch Tower Bible and Tract Society. The **code** in this
> repository is free software (MIT license); the **content** the apps display
> (texts, images, publications) comes from jw.org and wol.jw.org and belongs to
> its owners.

## Project status

Today this is an app **for Android tablets**. The other platforms are not built yet:

| Platform | Progress | Status |
|---|---|---|
| **Tablet** (Android) | `████████░░` | Under active development: it is what you get in *Releases* |
| **Mobile** (Android) | `█░░░░░░░░░` | **Not built.** Same APK and the interface adapts to narrow screens, but nobody has tested or polished it on a phone |
| **Desktop** (PC — Linux) | `████████░░` | Working on Linux (X11/Wayland) with Compose Desktop and `.AppImage` in *Releases* |
| **Desktop** (PC — Windows) | `███████░░░` | Ported in `windows-port/` (AppData + `.exe`/`.msi` via GitHub Actions); pending testing on a real Windows machine |
| **Desktop** (PC — macOS) | `░░░░░░░░░░` | **Not built.** Not even started |

What the tablet app already does (boxes get ticked as things land):

- [x] Works out of the box: content comes straight from jw.org (own server optional)
- [x] Daily text with its scriptures, downloadable per year
- [x] Bible (NWT) with study notes, cross references and favorites
- [x] Full Bible download per language, for offline reading
- [x] Library: the whole Watchtower Online Library catalog (books, magazines, brochures, *Insight*…), read inside the app, with search and jump-to-letter, plus PDFs to download
- [x] Settings: languages, optional server, storage
- [x] Text size for everything you read, and light or dark theme
- [x] In three languages: Spanish, English and Catalan (interface and content)
- [ ] Study — open section: “Build your own version”
- [x] Meetings: the week with its Life and Ministry program and the Watchtower Study, with their illustrations and your own preparation comments on each question
- [x] The day of each meeting, chosen in Settings: the tab says “Tuesday, December 29” instead of the week
- [x] Meeting videos, with a preview and a built-in player
- [x] Citation bubble: press and hold a scripture or publication (on desktop, hover over it) to see what it says, then copy or share it
- [x] Updates: the app notices new versions and installs them from the releases

## What is in the repository

| Folder | What it is |
|---|---|
| `android/` | The tablet app. Built with Gradle; produces an installable APK. |
| `linux-port/` | The Linux Desktop port (X11/Wayland) with Compose Multiplatform and `.AppImage` packaging. |
| `windows-port/` | The Windows Desktop port (x64) with Compose Multiplatform and `.exe`/`.msi` packaging. |
| `servidor/` | Optional: how to run your own data server (Docker) with [jw-api](https://github.com/mtdvlpr-org/jw-api) plus our own routes for the daily text. |

## Install the tablet app

1. Download the latest APK (*Releases* tab) and install it on the tablet.
2. That's it: the app reads its content straight from jw.org. If you run your
   own jw-api server, go to **Settings → Server**, choose “Custom server” and
   type its address.
3. On **Home**, save the yearly book to read the daily text offline.

## Run the server (optional, once per home)

You need a machine with Docker (a mini-PC or a home server is fine).

```bash
git clone https://github.com/mtdvlpr-org/jw-api src
cp -r servidor/Dockerfile servidor/compose.yaml servidor/extra .
docker compose up -d --build
```

Details (the daily-text routes, how to update) are in
[servidor/README.md](servidor/README.md). Mid-term, the goal is for the apps to do
this work themselves so the server is no longer needed.

## Why it is organized this way (and the multi-platform plan)

The repository is split **by technology**, not by device. On Android, tablet and
phone are *the same app*: the UI (Jetpack Compose) adapts to the screen size by
itself, so separate `tablet/` and `mobile/` folders would just duplicate all the code.

- `android/` covers tablet and phone with the same APK.
- When PC comes, it will get its own folder (`desktop/` or `web/`). Since the app is
  already Kotlin + Compose, the natural path is **Compose Multiplatform**, which
  shares almost all the UI and logic; that will be the moment to reorganize into a
  common module plus one per platform, and not before.

## Contributing

The project's two priorities are **compatibility** (working well on modest
devices and any screen) and **performance** (always feeling smooth). Every
change is measured against those two bars first.

There is one repository and one branch that matters: `main`, which carries
everything. Improvements (fixes, performance, features, UX) are made on a short
branch and land through *pull requests*. The **Study** and **Meetings** tabs are
left open on purpose: if you want your very own version of something, fork the
repository on GitHub, as with any project, and build it there.

If you work with an AI (Claude Code or another), the instructions it must follow
are in [AGENTS.md](AGENTS.md). Point it there when you start if it does not read
them by itself.

## Credits and license

- The server is based on [jw-api](https://github.com/mtdvlpr-org/jw-api) by
  **mtdvlpr-org**, published under the MIT license.
- This project is MIT: see [LICENSE](LICENSE).
