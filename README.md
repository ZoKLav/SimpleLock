# SimpleLock

SimpleLock is a customizable slide-to-unlock screen for Android 10 and later. I built it after my Razr+ lost its outer display and Motorola’s lock screen started crashing SystemUI on a swipe or PIN entry. I already owned the damn phone. I wanted a lock screen I could use and change without waiting for the company that broke it.

**Android 10+ · Java · `com.zoeykl.simplelock` · by ZoeyKL**

**Version 1.8.2 · 435 KB APK** · [Changelog](CHANGELOG.md)

## Screenshots

<table>
  <tr>
    <td width="25%"><img src="screenshots/Screenshot_20261205-191838_SimpleLock.png" alt="SimpleLock screenshot 1" width="220"></td>
    <td width="25%"><img src="screenshots/Screenshot_20261205-191850_SimpleLock.png" alt="SimpleLock screenshot 2" width="220"></td>
    <td width="25%"><img src="screenshots/Screenshot_20261205-191859_SimpleLock.png" alt="SimpleLock screenshot 3" width="220"></td>
    <td width="25%"><img src="screenshots/Screenshot_20261205-191914_SimpleLock.png" alt="SimpleLock screenshot 4" width="220"></td>
  </tr>
  <tr>
    <td><img src="screenshots/Screenshot_20261205-191924_SimpleLock.png" alt="SimpleLock screenshot 5" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-191932_SimpleLock.png" alt="SimpleLock screenshot 6" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-191941_SimpleLock.png" alt="SimpleLock screenshot 7" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-191949_SimpleLock.png" alt="SimpleLock screenshot 8" width="220"></td>
  </tr>
  <tr>
    <td><img src="screenshots/Screenshot_20261205-191957_SimpleLock.png" alt="SimpleLock screenshot 9" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192006_SimpleLock.png" alt="SimpleLock screenshot 10" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192056_SimpleLock.png" alt="SimpleLock screenshot 11" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192104_SimpleLock.png" alt="SimpleLock screenshot 12" width="220"></td>
  </tr>
  <tr>
    <td><img src="screenshots/Screenshot_20261205-192114_SimpleLock.png" alt="SimpleLock screenshot 13" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192122_SimpleLock.png" alt="SimpleLock screenshot 14" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192129_SimpleLock.png" alt="SimpleLock screenshot 15" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192140_SimpleLock.png" alt="SimpleLock screenshot 16" width="220"></td>
  </tr>
  <tr>
    <td><img src="screenshots/Screenshot_20261205-192148_SimpleLock.png" alt="SimpleLock screenshot 17" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192159_SimpleLock.png" alt="SimpleLock screenshot 18" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192216_SimpleLock.png" alt="SimpleLock screenshot 19" width="220"></td>
    <td><img src="screenshots/Screenshot_20261205-192225_SimpleLock.png" alt="SimpleLock screenshot 20" width="220"></td>
  </tr>
</table>

## Get it running

1. Install the SimpleLock APK and open the app. **Preview lock face** lets you try the gesture with sample weather and counts in Classic or a sample charging display in Glass. If you have a PIN configured, the preview goes through the keypad too. Preview PIN submissions close the preview.
2. Tap **Enable lock on wake**. The normal setup uses **Display over other apps**, which Android may prompt you to allow. **Root assist** can open SimpleLock’s full-screen activity when it can’t attach the overlay.
3. Turn the screen off and wake it again, or use **Lock now** to test immediately. Grab the handle and drag it past the threshold. The default is about two thirds of the track. Let go early and the handle slides back.
4. Use **Pause lock on wake** to stop the watcher. You can still open Settings and preview your design with the watcher paused.

The watcher listens for screen and display state changes and can resume after a reboot once Android makes app storage available. While the phone is awake, restarting the watcher or updating the app preserves the current lock state. If the watcher can’t show the lock interface, it releases that attempt after roughly 12 seconds.

**Watcher notification** opens Android’s settings for the silent foreground-service notification. You can block that notification and keep the watcher running. Android 13 and later can still show the watcher under active apps. [Android notification behavior](https://developer.android.com/develop/ui/compose/notifications/notification-permission#exemptions)

SimpleLock covers the main display, and its PIN gates SimpleLock’s own interface. Android handles boot authentication, storage encryption, and trusted system surfaces. The Razr 2026 cover display is untested. [Android window types](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_APPLICATION_OVERLAY) · [Android storage encryption](https://source.android.com/docs/security/features/encryption/file-based)

## Customize the lock screen

Open **Customize appearance → Lock screen style** to choose **Classic** or **Glass**. **Lock wallpaper** on the main page opens the wallpaper editor for either style. Settings keeps your place when a toggle or edit refreshes the page.

### Classic

| Editor | What you can change |
| --- | --- |
| **Background** | Top and bottom gradient colors and the tint behind the PIN pad, plus the shared wallpaper controls. |
| **Digital clock and date** | Visibility, position, size, alignment, fonts, fill and outline, and background art. An empty time format uses Android’s 12/24-hour choice. |
| **Analog clock** | Choose **Clock type → Analog**. Move or resize the dial, set the dial fill and rim, and adjust tick marks, numerals, the center pin, and each hand’s color, width, and length. Tick marks, numerals, and the second hand can be toggled. |
| **Weather and counters** | Move the icon, weather text, unread SMS count, and notification count independently. The built-in weather icons use your fill and outline. You can import a custom icon. Counter captions use `{count}` where you want the number to appear. |
| **Slider** | Style the track, handle, handle icon, label, and arrows separately. Adjust track dimensions, handle start inset, fill, outlines, rounded corners, and background images. Under **Slider track → Gesture**, set the threshold, switch to right-to-left dragging, or turn haptics off. |
| **PIN pad** | Style the panel, prompt, dots, key surfaces, and key labels. Apply a design to the whole keypad or pick one key to override. Use **Preview PIN pad** to check the result. |
| **Owner message** | Enter up to 1,000 characters from the main settings page. The lock-screen message supports line breaks and scrolling. Its appearance editor controls visibility, placement, font, alignment, and color. |

Position controls run from 0 to 100 percent of the space available to the element. The screen provides the reference for the clock. The track provides the reference for its handle, caption, and arrows. Keys are positioned within their keypad cells. Text shrinks to fit its box, so give the element more width or height if a larger font size looks unchanged. Classic text editors accept TTF and OTF fonts. Use **Restore this element** to reset an individual editor.

### Glass

Glass uses frosted wallpaper behind full-width panels, with a recessed slider and a segmented battery meter. Its editors have their own previews and a **Restore this section** action.

| Editor | What you can change |
| --- | --- |
| **Header and clock** | Set the header height, tint, edge color, and transparency. Adjust the clock and date sizes, vertical positions, and text colors. Choose a clock font and custom time and date formats. **Clock style → Flip** adds split cards that animate as digits change, with their own tint and edge colors. The default 170 dp header gives the clock and date room below the status bar. |
| **Header and clock → Status bar** | Toggle the display-only strip and set its height, tint, and foreground color. The strip places battery and notification indicators around display cutouts. |
| **Footer** | Set its height, tint, edge color, and transparency. At 50% channel position, the slider centers in the visible footer. |
| **Slider** | Set the channel width, height, position, and colors. Choose round or rectangular shapes for the channel and handle independently. Give the channel its own image with Crop, Fit, or Stretch and adjustable opacity. Change the handle size and arrow color, and set the caption’s text, size, and color. **Text shimmer** sweeps a highlight across the centered caption. |
| **Battery** | Show it always, when plugged in, or hide it. Change the large meter’s size, position, casing, bar and text colors, and how much the wallpaper dims when plugged in. |
| **PIN pad and ICE** | Set the PIN panel width and height. Pick the wallpaper tint behind it, panel and key colors, pressed-key tint, text color, and ICE button tint. The ICE button sits above the footer on the slide screen. |

The header and footer can reach 100% transparency with their text and controls still visible. The status bar shows battery percentage and charging state, plus a notification count when access is granted and there are notifications to count. While plugged in, the large meter fills in 1% steps with a seam at each 10% boundary. Smaller layouts use a compact readout.

Colors in both styles take six-digit RGB or eight-digit ARGB hex. In ARGB, the first two digits control opacity. Time and date formats use Java patterns such as `HH:mm`, `h:mm a`, and `EEE, MMM d`.

## Themes and wallpaper

**Customize appearance → Color presets** applies a palette to both Classic and Glass and selects its matching wallpaper. Classic’s colors also carry through to its Settings pages and dialogs. Glass uses a blue-grey palette in Settings.

| Preset | Bundled wallpaper |
| --- | --- |
| **Red & black** | Red honeycomb with diagonal metallic trim |
| **Lavender & dark grey** | Lavender swirls |
| **Neutral greys** | Dark industrial metal, vents, and pipes |

**Lock wallpaper → Preset wallpaper** picks the image independently of the palette. **Custom wallpaper** takes priority when set. Both support **Crop**, **Fit**, and **Stretch**. The Glass slider channel has its own image setting.

**Export theme** writes a ZIP with the selected lock style, visual settings, preset wallpaper selection, and imported artwork and fonts. That includes the analog clock design, Glass status bar, Flip clock settings, caption shimmer, and slider channel image. **Import theme** asks before replacing the current appearance. Personal content and access settings stay on the phone, including the PIN, owner message, ICE contacts, and weather location.

## PIN and ICE contacts

- **Set PIN** adds a 4–12 digit PIN after the slide. **Change PIN** and **Remove PIN** ask for the current one. Failed attempts trigger a cooldown. The app encrypts the salted PIN verifier with AES-256-GCM using a key held in Android Keystore.
- **ICE contacts** lets you add up to eight named numbers, then turn on **Show ICE on the lock screen** and grant **Allow phone calls**. The ICE button lists the approved names and asks for confirmation before calling. The regular phone call controls are available after unlocking.

## Root and wired USB

**Root assist** uses your existing `su` manager. It can start SimpleLock’s full-screen activity on the main display if the overlay can’t open. Granting root also exposes the system-bar and wired USB switches.

- **Restrict system bars** requests temporary restrictions on Home, Back, Recents, the notification shade, and Quick Settings while the lock face is visible. The helper releases them when the lock closes or its watchdog expires. This worked on my Razr+. What the device honors depends on its SystemUI build.
- **Restrict wired USB while locked** is opt-in. On compatible devices it switches the wired port to charging mode and pauses wired ADB. On unlock it restores the prior USB mode or your configured unlocked default, such as MTP, and turns wired debugging back on if it was enabled before locking. The helper saves the previous settings and uses a watchdog to attempt recovery if the lock process stops.

## Permissions and optional access

| Setting | What SimpleLock uses it for |
| --- | --- |
| **Display over other apps** | Puts SimpleLock’s lock interface over the current app on the main display. This is the normal way to show the lock without root. |
| **Device administrator** | Requests Android’s force-lock policy for **Lock and turn off screen**. The action appears when lock on wake is enabled and Android has no secure device credential configured. Use the same entry to remove administrator access. |
| **Wake detection accessibility service** | Checks display state after window transitions or power, sleep, and wake events Android delivers. It uses event signals and display state only, and leaves the keys to Android. |
| **SMS inbox access** | Counts unread SMS inbox records for Classic. The query reads inbox IDs and the lock face displays only the count. With root granted, **Root SMS count** can run the same narrow inbox query if normal SMS access is unavailable. |
| **Notification access** | Counts active, dismissible notifications for the current Android user, excluding SimpleLock’s own notifications and group summaries. Grant access from the main Settings page with Classic selected. The same grant feeds the count in Glass. |
| **Watcher notification** | Opens Android’s settings for SimpleLock’s silent foreground-service notification. |
| **Phone calls** | Lets the ICE button call a number you approved in Settings. |
| **Internet** | Fetches weather and searches for cities through Open-Meteo using the location you enter. |
| **Start after boot** | Allows the watcher to come back after a regular reboot when lock on wake was enabled. |

In Classic, a dash on an SMS or notification counter means the data is unavailable. A zero means the count succeeded and found nothing. If a counter is useless to you, hide it in its appearance editor.

## Weather and location

With Classic selected, open **Weather location** and search for a city, then choose the correct result. You can also enter latitude and longitude directly, separated by a comma. The city search sends the name you type to Open-Meteo’s geocoding service. Forecast requests use your chosen coordinates. The location is set by you and requires no Android location permission.

Choose **Temperature unit** for Celsius or Fahrenheit. The lock face shows the current temperature and conditions, including day and night, cloud cover, fog, drizzle, rain, freezing precipitation, snow, and storms. The app caches successful readings and marks older readings when it can’t refresh them. [Weather data by Open-Meteo](https://open-meteo.com/)

## Support

This is my personal project. I don’t take feature requests, port requests, device-specific requests, or troubleshooting DMs. The code and documentation are here because I chose to share them. I’ll change the damn thing when I have a reason to.

## License

SimpleLock is by **ZoeyKL** and is released under the [No Faults Software License](https://github.com/ZoKLav/no_fault_license).
