<p align="center"><img src="art/ipeekr-round.svg" alt="" width="96"></p>

<h1 align="center">IPeekr</h1>

<h3 align="center">Your connection at a glance.</h3>

<p align="center">WiFi details, IP addresses and location on your home screen, with no polling.</p>

<p align="center"><img src="docs/phones.png" alt="IPeekr's settings screen with the widget preview and its template, the widget on the home screen (dark mode) and the text style options (dark mode)" width="900"></p>

A small Android home-screen widget that shows your connection at a glance:
- Connection type and WiFi details (SSID, security, link speed, channel, signal)
- Mobile carrier and network type (4G/5G)
- Local IPv4/IPv6 addresses and VPN status
- External IP with city/country and reverse hostname

It was inspired by *IP Widget* (Dieter Thiess) but is written from scratch and is simpler. It is event-driven: No polling, and no foreground service unless you turn on instant updates.

If you like this or find it useful, support the project by buying me a coffee.

<a href="https://www.buymeacoffee.com/antoniocosta"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me A Coffee" height="40"></a>

IPeekr has two sibling apps with the same look: [Lurkr](https://github.com/antoniocosta/Lurkr), a logged-out, private viewer and link router for social media, and [Reedr](https://github.com/antoniocosta/Reedr), a readability app that shows any article as a clean page, right away.

- **Stack:** Kotlin, Jetpack Glance, Compose, WorkManager, DataStore.
- **SDK levels:** minSdk 26, target 36.
- **Theme:** Black, white and blue (#0000EE, or #8AB4F8 on #202124 in dark mode). Follows the system's light or dark mode, or pick Light or Dark at the bottom of the main screen.

## Features

The widget text is a template you type in the app, made of `<tags>` such as `<name>`, `<speed>`, `<dbm>`, `<ip-internal>`, `<ip-external>`. There is one tag for every field IP Widget can show (type, name, standard, speed, channel, dBm, ASU, percent, frequency, channel width, encryption, BSSID, AP vendor/capabilities, IPv4/IPv6, netmask, CIDR, broadcast, gateway, DHCP + lease, DNS, interface, MAC/vendor, VPN, external IP, city/country/flag, hostname, battery, WiFi on/off), grouped in the app.
- Fields that never apply at the same time share one tag: `<name>` is the SSID on WiFi and the operator on mobile, `<standard>` is "WiFi 6" or "5G", and `<speed>`, `<dbm>`, `<asu>`, `<percent>` follow the active connection.
- Lines whose tags are all empty are hidden. Long lines wrap.

Style: Font (built-in families), size, bold, line spacing (a multiple of the size), and either system (Material You) colours or your own text and background colour with opacity. One widget, resizable to any size. The app is also the widget's settings screen (launcher long-press).

AP/device vendor names come from `app/src/main/assets/oui.tsv.gz`, built by `scripts/gen-oui.py` from Wireshark's `manuf` list.

## How it works

Updates are event-driven, with a slow schedule as a backup ([`Triggers.kt`](app/src/main/java/net/uncorp/ipeekr/refresh/Triggers.kt)):

| Trigger | When | Refresh |
|---|---|---|
| Connection type changes | A system job (`JobScheduler` with a required `NetworkRequest`) waits for a different kind of connection than the current one, e.g. WiFi → mobile. It runs even after the app process has been killed, and VPNs are handled. A network `PendingIntent` can't be used: Android drops it 5 s after each delivery. | normal |
| Instant updates (opt-in switch) | A foreground service (`specialUse`) listens to every network change, including a switch between two WiFi networks, and refreshes on unlock. Android requires a notification while it runs. Its channel is silent and can be hidden. | normal |
| Tap the widget / open the app | right away | forced |
| Periodic job | every 15 minutes (WorkManager's minimum) | normal |
| Reboot / app update | re-registers the triggers, then refreshes once | normal |

Each refresh ([`Refresher.kt`](app/src/main/java/net/uncorp/ipeekr/refresh/Refresher.kt)) runs in two steps:
1. **Local data** (type, SSID, speed, signal, local IPs, DNS, …) is read from the system and the widget updates right away.
2. **External data** (public IP, city/country, hostname) comes from `ifconfig.co`, with `ipify` + `db-ip` + reverse DNS as the fallback. It is cached per network and fetched again only when the network changes, when the cache is over 30 minutes old, or on a forced refresh.

## Limits

- **Signal and speed** (dBm, %, Mbps) are not live. They are as of the last trigger, so at most about 15 minutes old.
- **A lost network** shows up on the next periodic run or tap: The network trigger fires when a network comes up, not when one is lost.
- **Release builds don't log** (R8 strips `Log.v/d/i/w`).

## Develop

The scripts use the SDK, JDK 21 and emulator from an `android-dev-toolkit` folder next to this repo (override with `TOOLKIT=`). With your own Android SDK and JDK 21, plain `./gradlew assembleDebug` works too.

```sh
scripts/dev.sh run        # build, install on emulator-5554, launch
scripts/dev.sh test       # unit tests
scripts/dev.sh phone      # release build (R8, ~3 MB) installed on the USB phone, user 0
scripts/dev.sh widget     # emulator home screen, to add the widget
```

## Signing

Builds and releases are signed with IPeekr's own key (CN=Antonio Costa), certificate SHA-256 `3B:5A:BA:BC:8B:92:42:90:C3:54:91:F9:00:B8:FF:A3:21:E6:72:29:15:1D:18:1E:7E:CC:11:5D:08:1B:7A:42`. The key stays outside the repo, in `~/.config/signing/ipeekr/`. Without it, Gradle's debug key signs, so a clean clone still builds.

## Icon

The icon source is `art/ipeekr.svg` (512px pixel art). `scripts/gen-icon.py` regenerates the launcher drawables and the README's round logo (`art/ipeekr-round.svg`) from it. `scripts/phones.py docs/phones.png a.png b.png c.png` makes the README's phone picture from three full-screen screenshots.
