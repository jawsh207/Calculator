# Changelog

What changed in each release, newest first. Each section becomes that release's notes.

## 0.2.0

### Answers you can trust
- Sums are worked out in decimal, as other phone calculators do, so `0.1+0.2−0.3` is 0 and `sin(180)` is 0, not a tiny leftover like 1.2E−16.
- Continuing after `=` keeps every digit of the answer behind the ones shown: `1÷3=` then `×3=` is exactly 1.
- A negative answer raised to a power is bracketed, so −5 squared is 25, not −25.
- `ln` and `log` stay accurate for numbers very close to 1 and for numbers far too big or small to show.
- Huge angles are worked out correctly and instantly, and an over-deep sum says so instead of closing the app.

### Percent
- A percent added or taken away is now a share of what comes before it, as on most phone calculators: `200+10%` is 220 and `200−10%` is 180. `200×10%` is still 20.
- A new switch in Settings goes back to every percent being a plain hundredth.

### Typing
- Keys that could only leave a sum you can't finish now do nothing: an operator at the start, a `)` with no bracket open, a second operator after the first (it replaces it instead).
- A point on its own, as in `2+.`, waits for its digits rather than calling it a mistake.
- The answer is grouped in thousands and uses a proper minus sign, like the sum above it.
- A sum recalled from the history comes back in the DEG/RAD it was worked out in.

### Programmer
- Negative numbers show their 64 bits in hex, octal and binary, as on other programmer calculators: −1 is `FFFF FFFF FFFF FFFF`. Decimal keeps the minus sign.
- Answers are grouped for reading, and a long binary wraps onto a few lines instead of being cut off.
- Digits the chosen base doesn't have are greyed out, and digits stop at 64 bits.
- `NOT` straight after `=` applies to the answer, and `2(3)` multiplies as on the other pads.
- Shifting by 64 or more moves every bit out, so `1<<64` is 0.
- A sum recalled from the history comes back in the base it was typed in.

### Look
- The search bar, history and settings now match Contacts and Dialtone: a white search bar in light mode, grouped history cards, and a full settings page.

## 0.1.0

### First release
- A calculator for Android 16 and up, taking its colours from your wallpaper and its letters from the same typeface as Gallery and Siphon.
- A display showing the sum you're typing with its answer underneath, worked out again after every key.
- Sums are worked out in the order arithmetic expects: brackets, then powers, then multiplication and division, then addition and subtraction. `2+3×4` is 14, and `2^3^2` is 512.
- Three keypads, Basic, Scientific and Programmer, chosen from the bottom bar. All three keep the digits, operators and `0` `.` `=` in the same place.
- Scientific adds sin, cos, tan, ln, log, √, powers, π and brackets, with a DEG/RAD switch for the trigonometry keys.
- Programmer works in whole numbers with `AND`, `OR`, `XOR`, `NOT`, `<<` and `>>`, the hex digits `A`–`F`, and `HEX` `DEC` `OCT` `BIN` keys along the top row. The display shows the answer in all four bases at once, and the base being typed in is picked out.
- On a tablet or a phone on its side, the display and the keypad sit side by side.
- A number written beside a bracket multiplies it: `2(3+4)` is 14, `2π` is 6.283…, `3sin(30)` is 1.5.
- Percent takes a hundredth, so `200×10%` is 20.
- Dividing by zero, the root of a negative number, `tan` at a right angle and unclosed brackets say why, instead of leaving the display blank.
- An operator after `=` carries the answer on; a digit starts a new sum.
- The sum and the chosen keypad survive turning the phone.
- No permissions and no internet access.

### History, settings and swiping between the pads
- A search bar at the top, as in Gallery and Siphon, with the settings button inside it. The bar is the history: touch it and the sums you've worked out take the screen, type and it shows only the ones that match, and tap one to put it back on the pad that made it. Going back closes the history and returns to the pad that was there before.
- The three pads sit side by side and can be swiped between, as the tabs are in Notes and Contacts: the display and the keys slide with the finger, the bottom bar follows it, and the first and last pad stop where they are rather than wrapping round.
- History is kept on the phone, a hundred sums deep, and survives closing the app. Settings can turn keeping it off, which forgets what's already there, or clear it outright.
- Switching base rewrites the sum into it instead of emptying the display, and the order of operations is the one C uses, so `1+2&3` is 3.
- `AC` and `⌫` are read out as "Clear all" and "Delete", and the base keys as what they switch to.
- Which angle counts as a right angle follows the angle unit: in radians it is π/2 rather than 90°, so `tan(90)` in radians is worked out and `tan(π/2)` is refused.
