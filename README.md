# Nimbus Client

An original Minecraft Java Edition client combining a Feather/Lunar-style
launcher and in-game mod suite into one project - Fabric-based, built for
Minecraft 1.21.11.

- **`launcher/`** - JavaFX desktop launcher: Microsoft sign-in, profile and
  mod/modpack management, and the actual Minecraft-downloading/launching
  logic.
- **`mod/`** - the in-game Fabric client mod: 34 HUD/PvP/Visual/QoL modules
  with a custom ClickGUI.
- **`common/`** - small shared JSON data models used by both.

See **[BUILD.md](BUILD.md)** for build instructions, Microsoft sign-in
setup, the full feature checklist, and an honest account of what could and
couldn't be verified in the environment this was built in.
