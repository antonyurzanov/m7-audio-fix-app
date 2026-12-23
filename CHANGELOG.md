# Changelog

## 1.0.0 — 2026-12-23

First public release.

- Command-only post-boot audio fix for Geely Galaxy M7 / Flyme Auto.
- Reads the current custom equalizer values and EQ mode through CarService.
- Re-delivers EQ_CUSTOM and re-applies the current equalizer mode after boot.
- No root, no AccessibilityService, no UI automation.
- Bounded waits and process timeout; foreground service stops itself after work.
