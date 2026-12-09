# Changelog

**SimpleLock by ZoeyKL**

## 1.16 — In-call keypad and appearance menus

- Added an in-call keypad for sending DTMF tones during active calls when SimpleLock is selected as Android’s default Phone app.
- Reused the active Classic or Glass keypad appearance, including the shared customization controls, and added a preview.
- Added submenus for Classic clock, information, slider and keypad settings, and split the Glass header and slider editors into focused pages.

## 1.15 — Lock-screen calling

- Removed the optional outgoing dial pad. The lock-screen controls for supported incoming and active calls remain available.

## 1.14 — Outgoing dial pad

- Added an optional outgoing dial pad to the lock screen.

## 1.13 — Call controls and boot lock state

- Added Hang up while a supported cellular call is active on the SimpleLock screen.
- Saved the armed lock state as soon as Android delivers boot completion and kept boot locks from clearing when the lock window takes too long to open.
- Added a boot-count check so an armed install can recognize a restart on its next launch if it previously recorded the boot count.

## 1.12 — Incoming calls on the lock screen

- Added an Incoming calls permission entry for Classic and Glass.
- Added Answer and Decline to the lock screen for supported incoming phone calls. Answer requests audio only. The SimpleLock lock state and configured guards stay in effect during the call.
- Shows an available caller label from the default dialer's incoming-call notification when notification access is enabled.

## 1.11 — Longer passcodes and Glass weather

- Increased the passcode limit to 32 characters. Numeric PINs retain the number pad, and passcodes with letters or symbols use a built-in keyboard.
- Added an optional centered weather display for Glass with glossy condition icons. Weather occupies the center when unplugged and sits above the large battery meter when plugged in.

## 1.10 — Classic layout and clock typography

- Added Flip to Classic’s clock styles, with animated digits, custom fonts, and independent card colors.
- Preserved the selected typeface in both Flip renderers. Added TTF and OTF clock import to Glass, with support for including the font in theme archives.
- Centered Classic’s default clock and information layout. Added individually adjustable recessed panels for the date, weather, counts, and owner message, with controls for fill, rim color, rim width, and corner radius.
- Added concise explanations to appearance, access, and contact settings.
- Included Classic Flip and panel settings in theme export and import.

## 1.9 — Seven wallpaper presets

- Added Blue Lightning, Green Forest, Yellow Summer, Black & Gold Luxury, Pink Pupper, Brown Truck, and Cyberpunk Cyangenta to the color presets for Classic and Glass.
- Bundled matching WebP wallpaper artwork for all seven presets. The wallpaper picker also offers each image independently of its palette, and theme archives retain the bundled wallpaper selection.

## 1.8.2 — Glass header spacing

- Increased the default Glass header height from 138 dp to 170 dp to give the flip clock and date more vertical separation.

## 1.8.1 — Red & black wallpaper

- Replaced the bundled Red & black wallpaper in Classic and Glass with the updated red honeycomb artwork, including the diagonal metallic trim.
- Optimized the new wallpaper to a 56 KB WebP at 765 × 1,360 pixels.

## 1.8 — Glass alignment, flip clock, and preset wallpapers

- Centered the Glass slider within the visible footer. The layout uses the visible navigation inset so a hidden navigation bar leaves no extra space below the slider.
- Set the default clock position to the midpoint of the pane below the status bar. Moved the optional ICE button above the footer on the Glass lock face.
- Added a toggleable left-to-right shimmer for the slider caption.
- Added a Flip clock style with animated split cards and controls for the card tint and edge color.
- Extended the Red & black, Lavender & dark grey, and Neutral greys presets to Glass. Each preset includes a matching wallpaper, also selectable in the wallpaper editor. A custom wallpaper takes priority.
- Included preset wallpaper selection, flip clock settings, and the slider shimmer toggle in theme import and export.

## 1.7.1 — Glass alignment, status bar, and battery fill

- Centered the slider caption horizontally and vertically in the full channel. It stays in place while the handle moves.
- Aligned the clock and date by their visible text bounds. Their vertical positions use the clock area below the status bar.
- Added a display-only, cutout-aware status bar, enabled by default. It shows battery percentage and charging state, plus a count of active, dismissible notifications when notification access is enabled.
- Added status bar visibility, height, tint, and foreground color controls under **Header and clock**. Theme archives include these settings.
- Divided the large charging meter into ten sections. The fill advances in 1% steps, with seams only at the 10% boundaries.

## 1.7 — Glass customization and theme sharing

- Added independent height, tint, edge color, and transparency controls for the Glass header and footer. Full transparency hides the glass surfaces while keeping the clock, date, and slider visible.
- Gave the slider channel its own background image picker and opacity control, with Crop, Fit, and Stretch scaling. The lock-screen wallpaper uses a separate image setting.
- Added independent round and rectangle shapes for the channel and handle. The slider editor also controls channel size and position, handle size, colors, and caption text and size.
- Added clock font selection, time and date formats, and size, position, and color controls for the clock and date.
- Added battery visibility, width, height, position, casing and fill colors, and a wallpaper dimming control for charging. Added PIN panel dimensions and color controls for the panel, keys, and ICE button.
- Added previews and section resets to the Glass editors. Theme import and export now include Glass settings and the slider channel image.

## 1.6.2 — Glass header, footer, and segmented battery

- Added full-width housings for the clock and date at the top and the recessed slider at the bottom.
- Made the charging battery case taller, with body proportions of about 1.8 to 1 excluding the terminal. The meter used 100 individual bars, one per percentage point.
- Dimmed the wallpaper between the header and footer while plugged in to improve battery contrast.

## 1.6.1 — In-place updates and wired USB restore

- Separated the app-update and boot paths. Updating in place now respects the current lock state, including when the phone is awake and unlocked.
- Restored previously enabled USB debugging before reapplying the saved USB mode. The restore waits for Android to pick up the debugging change, checks the applied USB mode, and retries once if needed.
- Sent an explicit stop signal to the root helpers at unlock. An interrupted USB restore gets one recovery attempt using the saved state.

## 1.6 — Frosted Glass and a new charging display

- Reworked Glass with a frosted clock panel, a recessed metal slider, a polished round handle, and layered glass PIN keys.
- Frosted surfaces sample a blurred copy of the selected wallpaper in place. Added a blue-green aurora default for Glass when a wallpaper image is unset.
- Rebuilt the charging battery with a chrome case, highlights, a reflection, and a continuous fill tied to the battery percentage. Added a compact display for layouts with limited space.

## 1.5 — Dedicated Glass layout and wired USB restrictions

- Rebuilt Glass as a dedicated layout with a centered clock and date, matching slider and PIN pad, a compact battery percentage when unplugged, and a larger meter when plugged in. The layout shared the wallpaper picker and scaling controls with Classic.
- Added the opt-in **Restrict wired USB while locked** setting under **Root**. On compatible devices, it switches the wired port to charging mode, pauses wired ADB, and temporarily suspends the configured unlocked USB mode.
- On unlock, the USB helper restores the previous USB mode or the saved unlocked default. It restores wired debugging when it was enabled before locking.
- Added a restore record and watchdog for USB settings so the helper can restore them if the lock process exits or its heartbeat stops.

## 1.4 — First Glass style and battery meter

- Added the **Glass** lock-screen style with a beveled slider, glossy PIN controls, and a cool glass palette. Added the Classic and Glass selector under **Customize appearance**.
- Added a live segmented battery meter with separate charging, plugged-in, full, and unplugged states. The preview shows a sample charge.
- Added battery visibility, position, size, charge color, and rim controls. Theme archives can carry the active style and battery appearance.

## 1.3.1 — Settings scroll position

- Preserved the current Settings page's scroll position after a toggle or edit refreshes it, including when Android recreates the activity.
- Opened newly selected settings pages at the top.

## 1.3 — Themed Settings, analog clock, and wake fixes

- Applied the active theme's background, surface, and accent colors to Settings pages, controls, and dialogs. Text colors adapt to the background.
- Added an analog clock beside the digital option. The analog editor supports dial size and position, fill and rim colors, tick marks, numerals, a center pin, and independent hand colors, widths, and lengths. Tick marks, numerals, and the second hand can be toggled. Theme archives include the analog appearance.
- Expanded the built-in weather icons for clear day and night, partly cloudy conditions, overcast, fog, drizzle, rain, freezing precipitation, snow, and thunderstorms. The icons use the configured fill and outline.
- Made the watcher notification silent, removed the automatic notification prompt when enabling lock on wake, and added a **Watcher notification** shortcut to Android's notification settings.
- Fixed a watcher restart that could lock an already-awake, unlocked phone. Added a roughly 12-second timeout for a lock attempt when the watcher cannot show its interface.

## 1.2 — Theme presets, theme archives, and ICE

- Added red and black, lavender and dark grey, and neutral grey presets to recolor the lock face and PIN pad.
- Added theme ZIP import and export for appearance settings, wallpaper, custom artwork, and imported fonts. Import asks for confirmation before replacing the current appearance. Theme archives contain appearance data only.
- Added **ICE contacts** with up to eight approved numbers. The lock screen lists the saved names and asks for confirmation before placing a call. Regular call controls are available after unlocking.

## 1.1 — SimpleLock rename, root controls, and owner message

- Renamed Slidewake to SimpleLock, changed the app ID to `com.zoeykl.simplelock`, and added ZoeyKL attribution in Settings. Android installs it separately from Slidewake with its own settings and permission grants.
- Added root-assisted restrictions for navigation, notification shade expansion, and Quick Settings while the lock is visible on compatible SystemUI builds. The helper releases the restrictions when the lock closes or its watchdog expires.
- Added optional Device Administrator access for **Lock and turn off screen** on devices without a secure Android keyguard. Added an optional accessibility service to supplement wake detection through events Android delivers.
- Added a **Lock wallpaper** shortcut and a multiline owner message of up to 1,000 characters. Long messages scroll and have their own appearance controls.
- Encrypted the salted PIN verifier with AES-256-GCM using a key held by Android Keystore.

## 1.0 — Initial Slidewake build

- Introduced Slidewake (`dev.slidewake`), a native Java slide-to-unlock app for the main display on Android 10 and later. The handle follows the finger, snaps back on early release, and unlocks at a configurable threshold. Added reverse direction and haptics.
- Added lock on wake, manual locking, an optional PIN keypad with retry cooldown, and a lock-screen preview with sample weather and counts.
- Added a foreground watcher that can restart after boot once app storage becomes available. The lock face uses an Android overlay, with an opt-in root-assisted activity launch when the overlay is unavailable.
- Added per-element appearance controls for the background, clock, date, weather, counters, slider, and PIN pad. Editors cover position, size, alignment, visibility where applicable, colors, outlines, corner radius, custom images, imported fonts, and per-key PIN styling. Wallpaper supports Crop, Fit, and Stretch.
- Added current weather and city search through Open-Meteo. Weather settings include manual coordinates, Celsius and Fahrenheit, day and night icons, and cached readings.
- Added unread SMS and outstanding notification counts. SMS counting supports standard permission or an optional root-assisted inbox count. Notification access counts dismissible entries for the current Android user and skips group summaries and the app's own notifications.
