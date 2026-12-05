# SimpleLock

SimpleLock is a customizable slide-to-unlock screen for Android 10 and later. I built it after my Razr+ lost its outer display and Motorola’s lock screen started crashing SystemUI on a swipe or PIN entry. I already owned the damn phone. I wanted a lock screen I could use and change without waiting for the company that broke it.

**Android 10+ · Java · `com.zoeykl.simplelock` · by ZoeyKL**

## Screenshots

<table>
  <tr>
    <td width="33%"><img src="screenshots/1.png" alt="SimpleLock screenshot 1" width="320"></td>
    <td width="33%"><img src="screenshots/2.png" alt="SimpleLock screenshot 2" width="320"></td>
    <td width="33%"><img src="screenshots/3.png" alt="SimpleLock screenshot 3" width="320"></td>
  </tr>
  <tr>
    <td width="33%"><img src="screenshots/4.png" alt="SimpleLock screenshot 4" width="320"></td>
    <td width="33%"><img src="screenshots/5.png" alt="SimpleLock screenshot 5" width="320"></td>
    <td width="33%"><img src="screenshots/6.png" alt="SimpleLock screenshot 6" width="320"></td>
  </tr>
</table>

## Get it running

1. Install the SimpleLock APK and open the app. **Preview lock face** lets you try the gesture and see the layout with sample weather and counts. If you have a PIN configured, the preview goes through the keypad too. Preview submissions skip verification, so save your real PIN for the actual lock.
2. Open **Enable lock on wake**. The normal setup uses **Display over other apps**, which Android may prompt you to allow. If your phone has root, **Root assist** can open SimpleLock’s own full-screen activity when it can’t attach the overlay.
3. Turn the screen off and wake it again, or use **Lock now** to test immediately. Grab the handle and drag it past the threshold. The default is about two thirds of the track. Let go early and the handle slides back.
4. Use **Pause lock on wake** to stop the watcher. You can still open Settings and preview your design with the watcher paused.

The watcher listens for screen and display state changes. It can resume after a reboot once Android makes app storage available. Its silent status notification has its own **Watcher notification** settings entry. In 1.3 and later, the watcher can run with that notification blocked, and a service restart preserves the current lock state. If it can’t show a lock interface, it releases that attempt after roughly 12 seconds. Android may still list the foreground service in its [active-apps controls](https://developer.android.com/develop/ui/compose/notifications/notification-permission#exemptions).

**Where the lock applies.** SimpleLock covers the main display. Android still handles boot authentication, disk encryption, and trusted system surfaces. The SimpleLock PIN gates SimpleLock’s own screen. Root-assisted navigation and shade restrictions worked on my Razr+. The Razr 2026 cover display is untested.

## Customize the lock screen

Open **Customize appearance** for the individual element editors. **Lock wallpaper** on the main page opens the background editor directly.

| Editor | What you can change |
| --- | --- |
| **Background** | Top and bottom gradient colors, a wallpaper image, Crop/Fit/Stretch scaling, and the tint behind the PIN pad. |
| **Digital clock and date** | Visibility, position, size, alignment, fonts, fill and outline, and background art. An empty time format uses Android’s 12/24-hour choice. Custom formats use Java patterns such as `HH:mm`, `h:mm a`, and `EEE, MMM d`. |
| **Analog clock** | Choose **Clock type → Analog**. Move or resize the dial, set the dial fill and rim, and adjust tick marks, numerals, the center pin, and each hand’s color, width, and length. Tick marks, numerals, and the second hand can be toggled. |
| **Weather and counters** | Move the icon, weather text, unread SMS count, and notification count independently. The built-in weather icons use your fill and outline. You can import a custom icon. Counter captions use `{count}` where you want the number to appear. |
| **Slider** | Style the track, handle, handle icon, label, and arrows separately. Adjust track dimensions, handle start inset, fill, outlines, rounded corners, and background images. Under **Slider track → Gesture**, set the threshold, switch to right-to-left dragging, or turn haptics off. |
| **PIN pad** | Style the panel, prompt, dots, key surfaces, and key labels. Apply a design to the whole keypad or pick one key to override. Use **Preview PIN pad** to check the result. |
| **Owner message** | Enter up to 1,000 characters from the main settings page. The lock-screen message supports line breaks and scrolling. Its appearance editor controls visibility, placement, font, alignment, and color. |

Position controls run from 0 to 100 percent of the space available to the element. The screen provides the reference for the clock. The track provides the reference for its handle, caption, and arrows. Keys are positioned within their keypad cells. Text shrinks to fit its box, so give the element more width or height if a larger font size looks unchanged.

Colors take six-digit RGB or eight-digit ARGB hex. In ARGB, the first two digits control opacity. Text editors accept imported TTF and OTF fonts. Use **Restore this element** to reset a single editor without losing the rest of the design.

### Themes

**Color presets** offers red and black, lavender and dark grey, and neutral greys. Presets recolor the lock screen and Settings while keeping your layout and artwork.

**Export theme** writes a ZIP with appearance settings, wallpaper, custom graphics, and imported fonts. **Import theme** asks before replacing the current appearance. The ZIP leaves out your PIN, owner message text, ICE contacts, weather location, and permission settings.

## PIN and ICE contacts

- **Set PIN** adds a 4–12 digit PIN after the slide. **Change PIN** and **Remove PIN** ask for the current one. Failed attempts trigger a cooldown. The app stores a salted PIN verifier encrypted with a key held in Android Keystore.
- **ICE contacts** lets you add up to eight named numbers, then turn on **Show ICE on the lock screen** and grant **Allow phone calls**. The ICE button lists the approved names and asks for confirmation before calling. The regular phone call controls are available after unlocking.

## Permissions and optional access

| Setting | What SimpleLock uses it for |
| --- | --- |
| **Display over other apps** | Puts SimpleLock’s lock interface over the current app on the main display. This is the normal way to show the lock without root. |
| **Root assist** | Uses your existing `su` manager. It can launch SimpleLock’s own activity on display 0 if the overlay can’t open. With **Restrict system bars** enabled, it also requests temporary restrictions on Home, Back, Recents, the notification shade, and Quick Settings while the lock is visible. The root helper releases those restrictions when the lock closes or its watchdog expires. Your device’s SystemUI decides which flags it honors. |
| **Device administrator** | Requests Android’s force-lock policy for the optional **Lock and turn off screen** action. The action appears when the watcher is armed and Android has no secure device credential configured. Use the same setting to remove administrator access. Android’s device-owner policies are separate. |
| **Wake detection accessibility service** | Adds another way to check display state after window transitions or a power, sleep, or wake key event that Android delivers. It leaves the keys to Android and does not inspect window contents. Some devices reserve power-button events for the system. |
| **SMS inbox access** | Counts unread SMS inbox records. The app filters for unread messages, queries their IDs, and displays only the count. Android can restrict the SMS permission depending on installation. With root granted, **Root SMS count** can run the same narrow inbox query if normal SMS access is unavailable. |
| **Notification access** | Counts active, dismissible notifications for the current Android user. SimpleLock’s own notifications and group summaries are skipped. This count measures outstanding notifications because Android’s notification list does not say whether you’ve read the corresponding messages inside each app. This permission is separate from the watcher’s own notification. |
| **Phone calls** | Lets the ICE button call a number you approved in Settings. The lock screen has no field for dialing arbitrary numbers. |
| **Internet** | Fetches weather and searches for cities through Open-Meteo. Weather location is set manually and does not ask for Android location permission. |
| **Start after boot** | Allows the watcher to come back after a regular reboot when lock on wake was enabled. |

A dash on an SMS or notification counter means the data is unavailable. A zero means the count succeeded and found nothing. If a counter is useless to you, hide it in its appearance editor.

## Weather and location

Open **Weather location** and search for a city, then choose the correct result. You can also enter latitude and longitude directly, separated by a comma. The city search sends the name you type to Open-Meteo’s geocoding service. Forecast requests use the coordinates you choose. SimpleLock doesn’t poll GPS or follow you when you travel.

Choose **Temperature unit** for Celsius or Fahrenheit. The lock face shows the current temperature and conditions, including day and night, cloud cover, fog, drizzle, rain, freezing precipitation, snow, and storms. The app caches successful readings and marks older readings when it can’t refresh them. [Weather data by Open-Meteo](https://open-meteo.com/).

## Support

This is my personal project. I don’t take feature requests, port requests, device-specific requests, or troubleshooting DMs. The code and documentation are here because I chose to share them. I’ll change the damn thing when I have a reason to.

## License

SimpleLock is by **ZoeyKL** and is released under the [No Faults Software License](https://github.com/ZoKLav/no_fault_license).
