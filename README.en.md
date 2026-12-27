<img src="icono-jw-tablet.png" width="88" align="right" alt="JW App icon">

# JW App

[Español](README.md) · **English**

A platform of unofficial apps for the daily text from “Examining the Scriptures
Daily” and the Bible (New World Translation) with study notes, built for fast,
comfortable reading. Today there is the **tablet** app (Android, Kotlin + Jetpack
Compose); the plan is to grow towards **mobile** and **PC**.

> **Unofficial project.** It has no affiliation with the organization of Jehovah's
> Witnesses or with Watch Tower Bible and Tract Society. The **code** in this
> repository is free software (MIT license); the **content** the apps display
> (texts, images, publications) comes from jw.org and wol.jw.org and belongs to
> its owners.

## What is in the repository

| Folder | What it is |
|---|---|
| `android/` | The tablet app. Built with Gradle; produces an installable APK. |
| `servidor/` | How to run the data server (Docker) with [jw-api](https://github.com/mtdvlpr-org/jw-api) plus our own routes for the daily text. |

## Install the tablet app

1. Download the latest APK (*Releases* tab) and install it on the tablet.
2. The app ships with a default server. If you run your own, go to
   **Settings → Server**, choose “Custom server” and type its address.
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

## Contributing: the core and forks

The project's two priorities are **compatibility** (working well on modest
devices and any screen) and **performance** (always feeling smooth). Every
change is measured against those two bars first.

The **core** is the platform's basic functionality: the daily text, Bible reading
with its study notes, downloads and settings, performance, and bug fixes. Core
improvements are made **on a branch of this repository** and land through *pull
requests*; never straight to `main`.

If you want to build something substantial that is **not** basic functionality (a
big new feature, a different look, experiments), do it in your own **fork**. Keep
the fork up to date with this repository and, whenever you fix or improve something
that belongs to the core along the way, send it here as a pull request so every
fork benefits.

If you work with an AI (Claude Code or another), the instructions it must follow
are in [AGENTS.md](AGENTS.md). Point it there when you start if it does not read
them by itself.

## Credits and license

- The server is based on [jw-api](https://github.com/mtdvlpr-org/jw-api) by
  **mtdvlpr-org**, published under the MIT license.
- This project is MIT: see [LICENSE](LICENSE).
