# Calculator

A calculator app for Android 16 and up, built with Jetpack Compose and Material 3 Expressive,
laid out like the calculator apps people already know: a display with the sum being typed and its
answer underneath, and a keypad that switches between a basic, a scientific and a programmer one
from the bottom bar. A search bar at the top doubles as the history, with the settings button inside
it. On a tablet, or a phone on its side, the display and the keypad sit side by side instead. It
takes its colours from the wallpaper, as Gallery, Siphon, Contacts and Dialtone do.

Every sum is worked out in the order arithmetic expects rather than left to right as it was typed:
brackets first, then powers, then multiplication and division, then addition and subtraction.

Everything stays on the phone. Calculator has no account, no cloud and no internet permission
(the build strips it even if a library asks for it), and uses no Google services.

## Screenshots

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Basic, with the answer worked out as you type"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Scientific"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Programmer, with the number in every base">

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="History"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Dark theme"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="200" alt="Side by side on its side">

Taken on an emulator by the Screenshots workflow (`.github/workflows/screenshots.yml`).

## Layouts

| Layout | What's on it |
| --- | --- |
| **Basic** | digits, `.`, `+` `−` `×` `÷`, `%`, `AC`, `⌫` and `=`. |
| **Scientific** | everything in Basic, with `sin` `cos` `tan` `ln` `log` `√` `^` `π` `(` `)` in the rows above it. |
| **Programmer** | whole numbers in `HEX` `DEC` `OCT` `BIN`, with `A`–`F`, `AND` `OR` `XOR` `NOT` `<<` `>>` and the four bases along the top row. |

Basic and Scientific keep the digits, the operators and `0` `.` `=` at the bottom, so switching
pads doesn't move the keys a thumb already knows. Swiping sideways across the display and the keys
slides to the pad on that side, as tapping a tab does: left for the next one along, right for the
one before, and the ends stop where they are rather than wrapping round.

## History

The search bar at the top is the history. Touch it and the sums you've worked out take the screen;
type and it shows only the ones that match; tap one and it goes back on the pad that worked it out.
A hundred sums are kept on the phone, so they're still there when the app is opened again. The
settings button in the bar opens the settings page, which turns keeping them off (which forgets the ones
already kept) or clears them. Going back closes the history and returns to the pad that was on
screen before it.

## Features

- **Order of operations:** `2+3×4` is 14, `2^3^2` is 512 (right to left), `10−2−3` is 5 (left to
  right), and `−3^2` is −9 while `(−3)^2` is 9.
- **Decimal arithmetic:** sums are worked out in decimal to 34 digits, as phone calculators do, so
  `0.1+0.2−0.3` is 0 and `sin(180)` is 0, not a tiny leftover like 1.2E−16.
- **Live answer:** the answer is worked out again after every key, so the display shows what the
  sum is worth as it's typed, not only after `=`.
- **Functions:** `sin`, `cos`, `tan`, `ln`, `log`, `√` and powers, plus the constant `π`.
- **Angles:** the scientific keypad shows a DEG/RAD chip; trigonometry keys change answer with it,
  and `tan` at a right angle — 90°, or π/2 in radians — says it has no answer instead of returning
  a huge number.
- **Number beside a bracket multiplies:** `2(3+4)` is 14, `2π` is 6.283…, `3sin(30)` is 1.5.
- **Percent:** as on most phone calculators, a percent added or taken away is a share of what
  comes before it, so `200+10%` is 220 and `200−10%` is 180; `200×10%` is 20 and `50%` alone is
  0.5. A switch in Settings makes every percent a plain hundredth instead, so `200+10%` is 200.1.
- **Swiping between pads:** the pads sit side by side, so a sideways swipe across the display and
  the keys slides to the pad on that side, with the bar following the finger, and the bottom bar
  isn't the only way to change it.
- **Continuing after `=`:** an operator carries the answer on, a digit starts a new sum. The
  answer carries on unrounded behind the digits shown, so `1÷3=` then `×3=` is exactly 1. A negative answer carried on with
  `^` is bracketed, so −5 squared is 25, and `NOT` applies to the answer.
- **No dead ends:** a key that could only leave a sum nothing typed afterwards would fix (a `)`
  with no bracket open, `×` at the start, a 65th bit) does nothing.
- **Programmer sums:** whole numbers with `AND`, `OR`, `XOR`, `NOT`, `<<` and `>>`, in the base
you're typing. The order is the one C uses, so `1+2&3` is 3, and switching base rewrites the sum
into it rather than emptying the display.
- **Every base at once:** the programmer display shows the answer in hex, decimal, octal and binary
at the same time, grouped for reading. Hex, octal and binary show a negative number's 64 bits
(−1 is `FFFF FFFF FFFF FFFF`), as other programmer calculators do; decimal keeps the minus sign.
- **Delete:** takes back a whole function name at a time, so `sin(` goes in one press.
- **Mistakes explained:** dividing by zero, the root of a negative number, logarithms of zero and
  unclosed brackets each say why, instead of leaving the display blank.
- **Kept through rotation:** the sum and the chosen keypad survive turning the phone and Android
  reclaiming the app in the background.
- **Readable keys:** `AC` and `⌫` are read out as "Clear all" and "Delete", and every colour comes
  from the wallpaper's palette in light and dark.
- **No permissions:** Calculator asks for nothing.

## Building

To build locally (JDK 21 and the Android SDK required):

```sh
./gradlew :app:assembleDev        # test build, app id app.roll.calculator.dev
./gradlew :app:assembleRelease    # release build
./gradlew :app:testDebugUnitTest  # unit tests
```

The unit tests (`app/src/test`) cover the order of operations, the sums that are refused, how
answers and typed sums are written on the display, and each of the three pads key by key: every
key is found by the label it shows, pressed in order, and the display read back. They run on the
computer, not a phone. The version code on line 1 of `version.txt` goes up with every release; the version name on line 2 is
the one the release is tagged with.

### Continuous integration

GitHub Actions builds it (`.github/workflows/build.yml`):

| | When | App | Artifacts |
| --- | --- | --- | --- |
| **Test build** | every push to `main`, PRs, manual runs | "Calculator Dev" (`app.roll.calculator.dev`) | `calculator-dev-apk` on the run page |
| **Release** | a push to the `release` branch, or a version tag | "Calculator" (`app.roll.calculator`) | attached to a GitHub Release |

A release is tagged with the version name on line 2 of `version.txt`, and its notes come from that
version's section of `CHANGELOG.md`. Every build runs `scripts/check-docs.py` and the unit tests
first and stops if either fails; release builds are opened on an emulator before anything is
published.

Signing keys are repository secrets (Settings → Secrets and variables → Actions):

| Secret | Value |
| --- | --- |
| `DEV_KEYSTORE_BASE64` | base64 of the dev keystore (alias `calculator-dev`) |
| `DEV_KEYSTORE_PASSWORD` | its password (store and key) |
| `RELEASE_KEYSTORE_BASE64` | base64 of the release keystore (alias `calculator`) |
| `RELEASE_KEYSTORE_PASSWORD` | its password (store and key) |

Without the dev key, test builds are signed with a throwaway key and the run says so; a release
refuses to build without its key.

## Permissions

Calculator asks for no permissions and has no internet access.

## Zapstore

Calculator is set up for [Zapstore](https://zapstore.dev), the Nostr app store. `zapstore.yaml` is
the listing: where releases come from (each GitHub release's signed `calculator-release.apk` and its notes)
and the text the store shows.

Releases reach Zapstore through **Actions › Zapstore publish**, run from a phone after each
release. It needs a signer app that holds your Nostr key, such as Amber or nsec.app:

1. In the signer, make a bunker connection and copy its `bunker://` link.
2. Here, under **Settings › Secrets and variables › Actions**, add it as a secret named
   `SIGN_WITH`. The same link works for every app and every run.
3. Open **Actions › Zapstore publish › Run workflow**, give your `npub` and run it. Keep the
   signer open: it asks you to approve the connection, within three minutes, then each
   signature.

The first run also claims the app for your key, signing Zapstore's claim with the release key
from this repository's secrets; the key never leaves the run. A claim lasts about two years.
The run builds Zapstore's own publishing tool, zsp, with one added file
(`.github/zapstore/ci_proof_signer.go`) that does that signing. A small patch beside it
(`zsp-signer.patch`) keeps a relay that is down from blocking the request to your signer. The listing shows on zapstore.dev a few minutes
after a run. **Dry run** checks everything (listing, APK, claim) without a signer and sends
nothing.

**Zapstore claim** does the claim alone, for the **Claim this app** button on zapstore.dev:
paste the message it asks you to sign into **Actions › Zapstore claim › Run workflow**, then
copy the `signature:` and `cert:` lines from the run's summary back into the claim dialog.

## License

Apache License 2.0 (see `LICENSE`). Third-party parts are listed in `NOTICE`.

The app carries these texts too, in `app/src/main/assets/licenses/`. When `LICENSE` or `NOTICE`
changes, copy it there as `LICENSE.txt` or `NOTICE.txt`.
