# How Calculator works

A plain-language guide to the app: what each part does and where it lives in the code. No
programming knowledge needed. File paths are inside `app/src/main/java/app/roll/calculator/`.

## The big picture

Calculator works everything out on the phone and nowhere else. It asks for no permissions and has
no internet access (the build strips it even if a library asks).

There is one screen. A search bar, with the settings button inside it, sits along the top, a display below it
shows the sum being typed and what it's worth, and a keypad fills the rest. The bottom bar switches
between three keypads: **Basic**, **Scientific** and **Programmer**. The pads sit side by side and
can be swiped between, as the tabs are in Notes and Contacts: the display and the keys slide with
the finger, the bottom bar follows it, and the first and last pad stop where they are rather than
wrapping round. A press on a key that wanders a little still counts as a press, not a swipe. On a
tablet, or a phone on its side, the display moves to the left and the keypad to the right, so the
display has room for a long sum.

## The search bar, and the history

The bar along the top is the history. Touching it puts the sums already worked out on the screen in
place of the pad; typing narrows that list to the ones the letters or digits turn up in, in the sum
or in its answer. Tapping one puts it back on the pad that worked it out, in the tab it came from,
and in the setting it was worked out in: a programmer sum comes back in its base (so `10+10` typed
in binary is still 4), and a sum with `sin`, `cos` or `tan` in it comes back in DEG or RAD as it
was, so it gives the answer the history shows.
The cross at the end of the bar empties it and puts the pad back, and so does choosing a tab.
Going back does the same: while the history is on screen, back closes it and returns to the pad
that was there before, rather than leaving the app.

A hundred sums are kept, newest first, in the app's own preferences, so they're still there after
the app is closed. When there are none, or none match, the screen says so under a large icon,
as Contacts does. The settings button in the bar opens the settings page, laid out like Contacts'
(grouped rows under coloured headings). Under **Sums** is the percent switch described below. Under
**History** is one switch — whether sums are kept at all, which forgets the ones already kept when
it's turned off — and a row to clear them. Last is a line saying what the app is. Back returns to
the pad, with the sum still on it. Nothing leaves the phone, and nothing is kept unless the switch
says so.

## The display

Two lines and a bottom line:

- **The sum**, in smaller type: the keys pressed so far, drawn the way people write sums (`×` and
  `÷`, a proper minus sign, `√` for a square root) with thousands separated in each number.
- **The answer**, in the largest type that fits, with thousands separated and a proper minus sign:
  worked out again after every key, so it's always what the sum is worth at that moment, not only
  after `=`. It shows twelve digits at most; a very big or very small answer is written with an
  exponent, like `1.5E12`.
- **A sentence**, when the sum can't be worked out: dividing by zero, the root of a negative
  number, logarithms of zero, `tan` at a right angle, a bracket left open, or brackets and signs
  nested hundreds deep (the calculator stops there rather than run out of room and close). While a
  sum is merely half-typed (`2+`), no sentence appears, because that isn't a mistake.

After `=`, pressing an operator carries the answer on into a new sum; pressing a digit starts a
fresh one. The sum line shows the answer as it was on screen, but behind it the answer is carried
on with every digit it was worked out to, so `1÷3=` then `×3=` is exactly 1 and `2÷3=` then
`−2÷3=` is exactly 0. Deleting into the carried answer leaves just the digits on screen. A negative answer carried on
with `^` goes in brackets, so −5 squared is 25 rather than −25, and `NOT` on the programmer pad goes
in front of the answer, so it flips the answer's bits.

Pressing an operator straight after another one replaces it, and replaces a minus typed after it
too: `2^−` then `×` is `2×`. A minus is the exception that joins on, since `2×−3` is a sum worth
typing.

A key that could only leave a sum nothing typed afterwards would fix does nothing: an operator or
`%` with nothing before it to work on (at the start, or just after a bracket), a `)` with no
bracket open or nothing inside it, a second point in one number, or anything but a digit after a
point standing on its own. A point on its own at the end (`2+.`) is waited for rather than called a
mistake.

## How a sum is worked out

In decimal, to 34 significant digits, the way phone calculators do it, so a sum comes out as
written: `0.1+0.2−0.3` is 0, not a tiny leftover. (Computers usually count in binary fractions,
which can't hold 0.1 exactly.) Only `sin`, `cos`, `tan`, `ln`, `log` and fractional powers are
worked out more roughly, to 15 digits, which is still three more than the display shows.

In the order arithmetic expects, never straight across as it was typed:

1. **Brackets** first, innermost first.
2. **Powers** next, worked out right to left: `2^3^2` is 2 to the 8, which is 512.
3. **Multiplication and division**, left to right. A number or bracket written straight after
   something multiplies it, which is how `2(3+4)`, `2π` and `3sin(30)` are read. So `6/2(1+2)` is
   9, because the division and the multiplication are done in the order they appear.
4. **Addition and subtraction**, left to right: `10-2-3` is 5.

Two more rules worth knowing:

- A minus before a power belongs to the answer, not the number: `-3^2` is −9, while `(-3)^2` is
  9. A power may carry its own minus: `2^-2` is 0.25.
- A percent sign takes a hundredth of what it follows: `50%` is 0.5, and `200×10%` is 20. A
  percent added or taken away is a share of everything before it, as on most phone calculators:
  `200+10%` is 220 (adding tax), `200−10%` is 180 (a discount), and `2×3+10%` is 6.6. That only
  happens when the percent stands alone after the `+` or `−`; in brackets, `200+(10%)`, or worked
  into something else, `200+10%×2`, it is just a hundredth. The **Percent of the number before**
  switch in Settings turns this off, so every percent is a hundredth and `200+10%` is 200.1. A
  percent after a function belongs to its answer: `sin(30)%` is a hundredth of sin 30°.

`sin`, `cos` and `tan` read their angle in degrees unless the DEG/RAD chip on the scientific
keypad says otherwise; the answer changes with it, so the sum is worked out again when it's
switched. At a whole number of quarter turns the answer is exact: `sin(180)` is 0 and `cos(90)` is
0, where working through π, which no calculator holds exactly, would leave a tiny 1.2E−16. The
right angle `tan` can't answer at follows the unit too: 90° in degrees, π/2 in radians, and every
half turn after either. A huge angle in degrees is brought within one turn exactly before anything
else, so even `sin(1E20)` is right.

The arithmetic itself (`calc/Evaluator.kt`) knows no Android and no words: it hands back the
answer or the reason there isn't one, and the display turns that reason into a sentence.

## Keys

| Keypad | Keys |
| --- | --- |
| Basic | `AC` `⌫` `%` `÷`, then the digits with `×` `−` `+`, then `0` `.` `=` |
| Scientific | `sin` `cos` `tan` `ln` `log` `√` `^` `%` `(` `)` `π` above the same digits, operators and `0` `.` `=` |
| Programmer | `HEX` `DEC` `OCT` `BIN` `AC` along the top, then `A`–`F`, `AND` `OR` `XOR` `NOT`, `<<` `>>`, brackets, and the digits with `=` |

Keys that type more than one character type all of it at once: `sin` types `sin(` and `√` types
`sqrt(`, which is why `⌫` takes the whole thing back in one press. On the programmer pad the same
is true of `XOR` and the shifts.

## The programmer pad

The third pad works in whole numbers, 64 bits of them, and wraps round rather than refusing when a
sum goes past what fits — `FFFFFFFFFFFFFFFF` is −1, and adding one to it is 0. As on other
programmer calculators, decimal shows a negative number with a minus sign, while hex, octal and
binary show all 64 of its bits: −1 is `FFFF FFFF FFFF FFFF` in hex. Answers are grouped for
reading — hex and binary in fours, octal in threes, decimal in thousands — and a long binary wraps
onto a few lines rather than being cut off.

- **Bases.** `HEX` `DEC` `OCT` `BIN` along the top row choose what the digits mean, and the one in
  use is the solid key. Switching rewrites what's typed into the new base, so `FF+1` becomes
  `255+1` when you move from hex to decimal. A key whose digit the chosen base doesn't have — `A` in
  decimal, `8` in binary — is greyed out and can't be pressed, and a digit that would take a number
  past 64 bits does nothing, so every number typed can be rewritten in every base.
- **Brackets.** A bracket written straight after a value multiplies it, as on the other pads:
  `2(3)` is 6. `NOT` goes in front of a value, so after a number it does nothing, and a new
  operator replaces a shift or `XOR` before it as well as the one-character ones.
- **The four bases at once.** The display shows the answer in hex, decimal, octal and binary
  together, with the base being typed in picked out.
- **Bitwise keys.** `AND`, `OR`, `XOR` and `NOT` work on the bits of the number, and `<<` and `>>`
  move them left and right. They bind the way C binds them: `<<` and `>>` first, then `AND`, then
  `XOR`, then `OR`, all looser than `+` and `−`. So `1+2&3` is 3, because the `AND` happens first.
  Shifting by 64 or more moves every bit out, so `1<<64` is 0 (and a negative number shifted right
  that far is −1, since `>>` keeps the sign); shifting by a negative amount goes the other way.

## Screens

| Screen | What it's for | File |
| --- | --- | --- |
| Calculator | The display, the keypad, the DEG/RAD chip, the pages the three pads sit on and the bottom bar | `ui/CalculatorApp.kt`, `ui/Display.kt`, `ui/Keypad.kt` |
| Programmer | The display with its four-base card, and the same keypad in its programmer form | `ui/ProgrammerDisplay.kt`, `ui/Keypad.kt` |
| History | The list the search bar shows, and the sums it holds | `ui/HistoryList.kt`, `ui/History.kt` |
| Settings | The page behind the settings button | `ui/Settings.kt` |

## Jobs

| Job | File |
| --- | --- |
| Reading a typed sum and working it out in the right order | `calc/Evaluator.kt` |
| The programmer's whole-number arithmetic, its bases and its bitwise operators | `calc/Programmer.kt` |
| Writing an answer out, and drawing a typed sum for the display | `calc/Numbers.kt` |
| What the keys are, and the three keypads' layouts | `ui/KeypadLayouts.kt` |
| What has been typed, the live answer, Delete and Clear, and keeping the sum across rotation | `ui/CalculatorState.kt` |
| The same, for the programmer pad, plus the base being typed in | `ui/ProgrammerState.kt` |
| Drawing the display and choosing the sentence for a refused sum | `ui/Display.kt`, `ui/ProgrammerDisplay.kt` |
| Drawing the keys and their colours | `ui/Keypad.kt` |
| The search bar, the settings button, the two-pane wide layout and the bottom bar | `ui/CalculatorApp.kt`, `ui/SearchPill.kt` |
| Keeping sums so the search bar can find them, and drawing that list | `ui/History.kt`, `ui/HistoryList.kt` |
| The settings page: the percent switch, keeping history on or off, and clearing it | `ui/Settings.kt` |
| Remembering the percent choice between visits | `ui/Preferences.kt` |
| The grouped rows, section headings and empty state shared with Contacts' look | `ui/Lists.kt` |
| Wallpaper colours, the search bar colour, the typeface and the Material 3 Expressive theme | `ui/theme/Theme.kt` |
| Every word the app shows | `res/values/strings.xml` |
| The app's name and its version code and name | `res/values/strings.xml`, `version.txt` |
| Publishing on Zapstore, by hand from the Actions tab: the store listing, the publish and claim workflows, and the added file and patch they build into Zapstore's publishing tool | `zapstore.yaml`, `.github/workflows/zapstore-publish.yml`, `.github/workflows/zapstore-claim.yml`, `.github/zapstore/ci_proof_signer.go`, `.github/zapstore/zsp-signer.patch` |
| Store screenshots, taken by hand from the Actions tab: builds the app, walks through its screens on an emulator with typed sums and pushes the pictures to the `screenshots` branch; the chosen ones are kept for the README and the Zapstore listing | `.github/workflows/screenshots.yml`, `scripts/screenshots.sh`, `fastlane/metadata/android/en-US/images/phoneScreenshots/` |

## Tests

The rules that don't need a phone — the order of operations, the sums that are refused, how
answers are written and how a typed sum is drawn — have tests in `app/src/test/`, along with the
pads themselves: each pad's grid, the keys it holds, and the sums a thumb can type on it, key by
key. They run before every build, and `scripts/check-docs.py` checks that everything in the code
is described in plain words.
