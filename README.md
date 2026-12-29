# Shade

**Shade** is a clean, minimal Minecraft: Java Edition **26.3** client mod focused on quality-of-life, HUD, visual, and UI refinements.

## Features

- **Monochrome White Glass UI** across Shade menus, containers, and HUD overlays (`Default`, `Dark`, and `Glass UI` themes).
- **Centered Right-Shift Overlay** with quick access to `MOD MENU` and compact icon slots.
- **Built-in `Modules` & `Mod Menu` Tabs** with JAR enable/disable toggling, runtime protection for core mods (e.g. `fabric-api`), and built-in Mod Menu config screen support (delegates safely if standalone Mod Menu is also installed).
- **Nametag Logo & Hide Self Nametag** supporting vanilla player nametags as well as server-side `ArmorStand` / `Display.TextDisplay` nametags, with clean Essential badge spacing.
- **3-State Title Screen / Panorama** (`V2` modern layout, `V1` centered `Shade` 3rd button, and untouched `Vanilla` default with a corner switcher).
- **Custom Profiles**, **Waypoints**, **Day Counter HUD**, **Better Keybinds**, **Quick Play**, **Block Particles**, **Resourcepack Download**, and bundled visual/utility modules.

## Requirements

- **Minecraft Java Edition:** `26.3`
- **Fabric Loader:** `>=0.20.1`
- **Fabric API** (`*`)
- **Java:** `25`

## Privacy (Online Presence)

When **Nametag Logo** is enabled, Shade sends an optional, asynchronous **UUID-only** heartbeat to `https://shade-presence.onrender.com` every 60 seconds and checks nearby/online player UUIDs every 15 seconds so Shade badges appear next to other active Shade users.

- Only player UUIDs are transmitted — **no IP addresses, server addresses, usernames, or authentication tokens** are ever sent.
- All network requests run on a background thread and fail silently if the server is asleep or unreachable.

## License

Shade's original source code is licensed under the terms in `LICENSE`. Third-party components and nested libraries retain their own upstream licenses, documented in [THIRD-PARTY-LICENSES.md](THIRD-PARTY-LICENSES.md).

---

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*
