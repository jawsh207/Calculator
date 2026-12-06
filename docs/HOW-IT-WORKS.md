# How Calculator works

A plain-language guide to the app: what each part does and where it lives in the code. No
programming knowledge needed. File paths are inside `app/src/main/java/app/roll/calculator/`.

## The big picture

Calculator works everything out on the phone and nowhere else. It asks for no permissions, has no
internet access (the build strips it even if a library asks), and keeps no history: close the app
and the sum is gone.

There is one screen. A display at the top shows the sum being typed and, underneath it, what that
sum is worth. A keypad fills the rest, and the bottom bar switches between two keypads: **Basic**
and **Scientific**. On a tablet, or a phone on its side, the display moves to the left and the
keypad to the right, so the display has room for a long sum.

## The display

Two lines and a bottom line:

- **The sum**, in smaller type: the keys pressed so far, drawn the way people write sums (`×` and
  `÷`, a proper minus sign, `√` for a square root) with thousands separated in each number.
- **The answer**, in the largest type that fits: worked out again after every key, so it's always
  what the sum is worth at that moment, not only after `=`.
- **A sentence**, when the sum can't be worked out: dividing by zero, the root of a negative
  number, logarithms of zero, `tan` at 90°, a bracket left open. While a sum is merely half-typed
  (`2+`), no sentence appears, because that isn't a mistake.

After `=`, pressing an operator carries the answer on into a new sum; pressing a digit starts a
fresh one.

## How a sum is worked out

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
- A percent sign takes a hundredth of what it follows: `50%` is 0.5, and `200×10%` is 20.

`sin`, `cos` and `tan` read their angle in degrees unless the DEG/RAD chip on the scientific
keypad says otherwise; the answer changes with it, so the sum is worked out again when it's
switched.

The arithmetic itself (`calc/Evaluator.kt`) knows no Android and no words: it hands back the
answer or the reason there isn't one, and the display turns that reason into a sentence.

## Keys

| Keypad | Keys |
| --- | --- |
| Basic | `AC` `⌫` `%` `÷`, then the digits with `×` `−` `+`, then `0` `.` `=` |
| Scientific | `sin` `cos` `tan` `ln` `log` `√` `^` `%` `(` `)` `π` above the same digits, operators and `0` `.` `=` |

Keys that type more than one character type all of it at once: `sin` types `sin(` and `√` types
`sqrt(`, which is why `⌫` takes the whole thing back in one press.

## Screens

| Screen | What it's for | File |
| --- | --- | --- |
| Calculator | The display, the keypad, the DEG/RAD chip and the bottom bar | `ui/CalculatorApp.kt`, `ui/Display.kt`, `ui/Keypad.kt` |

## Jobs

| Job | File |
| --- | --- |
| Reading a typed sum and working it out in the right order | `calc/Evaluator.kt` |
| Writing an answer out, and drawing a typed sum for the display | `calc/Numbers.kt` |
| What the keys are, and the two keypads' layouts | `ui/KeypadLayouts.kt` |
| What has been typed, the live answer, Delete and Clear, and keeping the sum across rotation | `ui/CalculatorState.kt` |
| Drawing the display and choosing the sentence for a refused sum | `ui/Display.kt` |
| Drawing the keys and their colours | `ui/Keypad.kt` |
| The two-pane wide layout and the bottom bar | `ui/CalculatorApp.kt` |
| Wallpaper colours, the typeface and the Material 3 Expressive theme | `ui/theme/Theme.kt` |
| Every word the app shows | `res/values/strings.xml` |
| The app's name and its version code and name | `res/values/strings.xml`, `version.txt` |

## Tests

The rules that don't need a phone — the order of operations, the sums that are refused, how
answers are written and how a typed sum is drawn — have tests in `app/src/test/`. They run before
every build, and `scripts/check-docs.py` checks that everything in the code is described in plain
words.
