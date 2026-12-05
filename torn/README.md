# Torn Macros (Fabric 1.21.11)

Modules: Anchor Macro, Safe Anchor, Shield Bonk, Crystal Macro, Key Pearl, Aim Assist, Trigger Bot, Auto Inv Totem.
Menu: double-tap Right Shift to open; Right Shift or Esc to close. Every module has settings, a keybind (click the key box, press a key;
Esc/Backspace/Delete or the red x removes it), and everything autosaves to config/tornmacros.json.

## Build
1. Push this folder to GitHub; the Actions workflow builds the .jar (Artifacts > torn-macros).
2. Before the first build, check gradle.properties against https://fabricmc.net/develop
   (or copy the version lines from your halo-client project). These version numbers were not verified.

## Humanize settings (every module)
Humanize, Timing Jitter %, Skip Chance % randomize timings. They make behavior less robotic;
they do NOT guarantee a server won't flag you. Only use on servers where it is allowed.

## Smooth font
Not included yet (needs a .ttf file). Rounded shapes and animations are already in.
