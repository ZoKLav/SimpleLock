# Changelog

Release history for SimpleLock, including the original Slidewake build.

## 1.3.1 — Settings scroll position

- Preserved the scroll position on the current Settings page when toggling an option or saving an edit refreshes the page.
- Restored the saved position after Android recreates the Settings activity. Navigation to a different Settings page still opens at the top.

## 1.3 — Themed Settings, analog clock, and watcher fixes

- Applied the active theme’s background, surface, and accent colors to Settings, including controls and dialogs. Text colors adjust for readability.
- Added a digital or analog clock selector. The analog clock supports position and size adjustments, dial and rim colors, configurable tick marks and numerals, and independent colors, lengths, and widths for the hands. Analog appearance is included in theme import and export.
- Expanded the built-in weather icons to cover day and night, partly cloudy conditions, overcast, fog, drizzle, rain, freezing precipitation, snow, and thunderstorms. Built-in glyphs use the weather icon’s configured fill and outline.
- Made the watcher’s status notification silent and removed the automatic notification permission prompt when enabling lock on wake. Android notification settings are available from the **Watcher notification** entry.
- Fixed a watcher restart path that could activate the lock while the phone was already awake and unlocked. Added a timeout that releases a lock attempt after roughly 12 seconds if the app cannot show its lock interface.

## 1.2 — Themes and ICE contacts

- Added red and black, lavender and dark grey, and neutral grey presets. Presets recolor the lock face and PIN pad while preserving layout and artwork.
- Added theme ZIP import and export for appearance settings, wallpaper, artwork, and fonts. Import asks before replacing the current appearance. Theme ZIPs exclude the PIN, owner message text, ICE contacts, weather location, and access settings.
- Added **ICE contacts** for up to eight approved numbers. The lock screen shows saved names and confirms the selection before requesting a call. The regular call controls are available after unlocking.

## 1.1 — Rename, root-assisted system controls, and owner message

- Renamed Slidewake to SimpleLock, changed the application ID to `com.zoeykl.simplelock`, and added ZoeyKL attribution in Settings. Android treats 1.1 as a separate install from Slidewake, with its own settings and permission grants.
- Added **Restrict system bars** under **Root assist**. On compatible SystemUI builds, it restricts navigation, the notification shade, and Quick Settings while the lock is visible. The root helper releases its restrictions when the lock closes or its watchdog expires.
- Added optional **Device administrator** access for **Lock and turn off screen** on devices without a secure Android keyguard.
- Added an optional **Wake detection accessibility service** to supplement display-state checks. Physical power-button event delivery remains under Android’s control.
- Added a dedicated **Lock wallpaper** entry and an optional, scrollable owner message of up to 1,000 characters with its own appearance controls.
- Encrypted the salted PIN verifier using AES-256-GCM with a key held by Android Keystore.

## 1.0 — Initial Slidewake build

- Introduced a native Java slide-to-unlock screen for the main display on Android 10 and later. The handle follows the finger, returns on early release, and triggers at a configurable threshold. Added direction and haptic options.
- Added lock-on-wake, manual locking, a lock-face preview, and an optional PIN keypad with retry cooldown.
- Added a foreground watcher that can restart after reboot when app storage becomes available. The lock uses an Android overlay, with an opt-in root-assisted activity launch when the overlay is unavailable.
- Added per-element controls for the background, digital clock, date, indicators, slider, and PIN pad. Settings include position, dimensions, visibility where applicable, colors, outlines, rounded corners, image assets, and imported fonts. Wallpaper supports Crop, Fit, and Stretch.
- Added current weather from Open-Meteo, manual city or coordinate selection, Celsius and Fahrenheit, condition icons, and cached readings.
- Added unread SMS and outstanding notification counts. SMS access can use the standard permission or an optional root-assisted inbox query. Notification access counts dismissible entries and excludes group summaries and the app’s own notifications.
