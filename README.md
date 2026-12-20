<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" alt="白い熊 速記 icon" />

# 白い熊 速記

**A handwriting-first notebook for pen and stylus, tuned for shorthand.**

A fork of [xnotes](https://github.com/shardulvs/xnotes-android) with **major additions**: a Czech
shorthand pen that keeps your hand and only steadies it, 速記 shorthand paper as a page ruling,
a Japanese ink brush, a measurable pen-pressure response, a fully settable house theme, a toolbar you
reorder by dragging, and an eight-category backup with identity-checked sister-app automation.

Installs **side-by-side** with upstream (app id `shiroikuma.sokki`).

**📥 Latest release: [`0.9.14+000`](https://github.com/ShiroiKuma0/shiroikuma-sokki/releases/latest)** — [all releases & APK downloads »](https://github.com/ShiroiKuma0/shiroikuma-sokki/releases)

<a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-orange?style=flat-square" alt="License" /></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />

</div>

---

## ✒️ A shorthand pen that keeps your hand

The **速記 pen** writes Czech (Herout–Mikulík) shorthand the way the textbook draws it: every line a
hairline, and a pressed downstroke switching to one shaded width — shading means *a*, so it is a
switch, not a gradient. Each shaded run eases in and out like a spindle, and knots come out as clean
ovals. **New Stenography Note** opens a page of 速記 paper with the pen armed.

At every pen-up the stroke is **steadied, and nothing more**: the tremor and the wiggle of long
lines are smoothed out along the stroke, corners and knots stay sharp, and the slant, the heights
and the shapes stay exactly yours. The writing itself is never overwritten — the steadying is a
layer over it, a slider sets its strength, and any page can be shown as written.

Earlier builds also tried to recognize each element and redraw it in its textbook form. Measured on
real writing it misread too much to help, so it is gone: the hand is trained to the book, not the
book forced onto the hand.

---

## ↔️ A toolbar you arrange by hand

Long-press any toolbar item to read what it does; long-press and drag it to move it. An accent bar
shows where it will land, and the new order is kept — on the note toolbar and the canvas toolbar
alike.

---

## 🖌 筆 — a Japanese ink brush

A stroke tool for kanji written large. Width comes from the press and the hand's speed over time,
so a stroke lands on its tip, swells into round stops, flicks out of はね and sweeps out in 払い.
The ink is drawn as translucent hair strips that break into specks at the edge, and the pen's tilt
widens the ink and shifts it toward the lean. Every stroke is a pure function of its samples, so a
note reopens exactly as written.

---

## 📐 速記 paper, ruled the way shorthand is written

Stock offers lines, dots and a grid — all of them evenly spaced, because none of them is trying to
be anything in particular. Shorthand paper is not evenly spaced: it is a **band**, opened by a heavy
rule and divided by two hairlines, and the unequal spacing is the point.

**速記** ships as a fourth built-in ruling beside Lines, Dots and Grid, reproducing that band from
measurements of the Samsung Notes 速記 template rather than an approximation of it — a heavy rule
every 64 px with hairlines 25 px and 49 px below it. Since upstream 0.8.21 it is written in
upstream's own page-template format, so it sits in the template picker with the rest and a note
carries it like any other template. The offsets are held as fractions of the period, so the spacing
slider **scales the whole band** instead of just moving lines apart, and the paper keeps its
proportions at any size. Since 64 px is already the default spacing, the default is the template at
1:1.

Steno paper is blue paper, so the ruling brings its own blue instead of inheriting the grey the
other rulings use — grey hairlines would not read as the thing it copies. It arrives as the
template's own colour parameter, so the blue is both the default and yours to change per note. Set
it once on the "All pages" tab with *Use for new notes* ticked and every note you create opens
already ruled.

Give a page margins — upstream's extra paper on any edge — and the band carries straight on into
them, counted from the same origin as the rest of the page, so a margined 速記 page gains paper
without the ruling restarting or falling out of step at the seam.

It works on the infinite canvas too, drawn procedurally in the GLES shader so it stays exact at any
zoom — with the zoom subdivision suppressed for this one pattern, because 速記 paper already
subdivides itself, at a ratio that is not a half.

---

## 🖋 Pen pressure you can actually measure

A stylus reports only a slice of Android's 0–1 pressure range while writing, and the stroke engine's
response curve is centred on the middle of that range — so an uncalibrated pen spends its life on the
curve's flat lower rail, where the response *compresses* the very swings it exists to open up. That
is why pressing harder gives a line that never quite gets fat.

This fork adds an **input band**: the slice your hand really uses, stretched back across the full
range *before* the curve sees it. And it adds a **pad that measures it** — write on it as you
normally would, and it reports the 5th and 95th percentile of what your pen actually reported, then
sets the band from that in one tap. The pad draws with the app's own stroke engine and renderer using
the very settings you are editing, so the ink in the pad is the ink on the page; move a slider and
the strokes already drawn rebuild under it.

At the stock pen's defaults a hard press reached only 46% of the width you set, for a thick:thin
ratio of 3.8:1. Banded to the measured span it reaches the full width, at 7.8:1 — hairline to fat and
back over a comfortable change of press, which is what shorthand needs.

**Light**, **Hard** and **Curve** are sliders on both the settings page (writing all four pressure
pens at once, since the band belongs to the pencil and the hand) and each tool's own popup (as a
per-tool override). A symptom-to-slider reference sits under the controls, so a stroke that came out
wrong can be diagnosed without leaving the page.

---

## 🎨 The 白い熊 速記 UI page

A settings page for the whole house look, reached from the sidebar or by long-pressing the
Preferences cog. On top sits a pill to the app's own settings and an **index of chips** — one per
section, each with its icon. Tap a chip to jump; long-press and drag it, and the chips reorder under
your finger while the sections below follow. The nineteen sections fold, and start folded, so the
page opens as a table of contents rather than a scroll.

Every colour is settable **in the section of the thing it paints**: eleven foundation colours and
87 item colours — the frame of a button, the dot of a switch that is off, the ground of the tab
strip, the icon of a menu row that deletes — each a swatch row with a one-tap reset. An untouched item follows the colour it
derives from; a touched one keeps yours. Font, text size and weight, border thickness, corner
roundness, icon size and row spacing are there too, and **every section previews itself**.

Colours are picked with four RGBA sliders over a live swatch, alpha included, with one-click boxes
prefilled from the recent-colour store the ink palette already kept. Fonts reuse the existing font
catalogue, each option drawn in its own glyphs.

It layers over upstream's computed palette rather than replacing it, and a master switch returns the
stock chrome — colours, buttons, switches and menus alike — without losing a single edit.

---

## 💊 Nothing filled: pills, outlined switches, menus you can read by colour

On a black ground a filled yellow button is a slab. So **no control in the app is filled**:

- **Buttons are outlined pills.** The one thing a dialog or a block is for has a 3 dp frame and a
  bold label; every other action has a thin one. A button that deletes lends its red to frame and
  label. The create button, the Go buttons and the audio player's play disc are rings.
- **Switches are an outline with a dot** — right and bright when on, left and dim when off.
- **Menu rows are full-width pills** with the icon inside, and the icon is coloured by what the row
  does: green brings in or restores, blue writes, orange copies and shares, rose locks and hides,
  red deletes. A menu is read by colour before it is read by word.
- **The sidebar and every caption of Preferences** carry icons in the same colours.

All of it reaches upstream's screens through single-line hooks in the few funnels upstream already
routes its menus, dialogs and settings through — so not one of its 96 menu rows was edited.

---

## 🌐 App language

The first section of the UI page: 日本語 and English as two pills that are always in reach, with
“System default” under them. The whole app is translated into Japanese — upstream's captions and
the fork's own, 1,350 strings — and the choice survives an update.

Because the house palette makes every surface black, Material's usual way of lifting a dialog off the
page — a lighter surface and a shadow — collapses to nothing, and a confirmation prompt arrives as
black text on black with no edge anywhere. **Every floating surface is outlined instead.** Upstream
reached the same conclusion in 0.8.20 and now routes every menu and dialog through two wrappers of
its own, so the fork no longer carries wrappers or touches a single call site: it simply hands those
two wrappers **this page's Border colour and Border width** in place of their fixed hairline. One
setting still outlines every dialog, dropdown and popup in the app — and the snackbar, which
upstream does not route, is outlined here too. Those two controls shape the whole app, not just its
dividers.

---

## 💾 Backup, restore, and 保存復元 automation

Eight logically split categories — theme, preferences, tools and toolbars, view defaults, text
defaults, explorer, imported fonts, imported code theme — exported as one ZIP,
written `.part` and renamed only once complete, so a killed export can never leave something a
restore would trust.

The same engine is driven from outside the app by the 保存復元 sister-app contract, in two halves.
A broadcast receiver triggers the ordinary export and hands off to a foreground service rather than
answering inside the broadcast window, because this app can carry imported fonts and a code theme
and is not bounded by a few seconds. A `ContentProvider` carries the other half, through which
白い熊 応用管理 can back the app up and restore it on a wiped phone: the payload moves over a
descriptor the caller opened, never a path, and the caller is identified by exact package name, by
the uid the kernel reports, and by a pinned signing certificate.

**Automation is on by default and the token is optional.** A shared secret cannot survive a wipe,
which is the case the contract exists to serve, so identity replaced it — but 「Use authorization
token?」 is still there to switch on, and a token sent to the app while it is not asking for one is
ignored rather than refused. The token is 24 `SecureRandom` bytes, compared constant-time, kept in
its own preferences file that no export category touches.

The archive holds everything **settable** — it does not hold the notes themselves, which live in the
directory you pick in the explorer. The backup says so in the header it reports to a caller, rather
than letting a restore look more complete than it is.

The app stays **SAF-only** — `MANAGE_EXTERNAL_STORAGE` is deliberately not declared, since it
advertises needing no broad storage permission.

---

## ⬛ Black-yellow identity, written rather than constructed

The launcher icon is an X that was **actually written**: two brush strokes, the first dominant, both
bowed the way a hand bows them, crossing a little above centre and carrying on past the end. Filled
outlines rather than a stroked path, because the width has to vary along each leg.

It sits on the same 速記 paper the app now rules its pages with, so the icon says what the app is
for. Paper and mark are separate layers, which is also what makes the parallax on supporting
launchers read right — the mark slides over the paper, which is what it is. The monochrome layer for
themed icons drops the ruling on purpose: Material You flattens that layer to a single tint, which
would fuse paper and ink into a striped tile with the X lost inside it.

The 24-frame launch animation is cut from the same geometry and **writes** the mark rather than
tracing it — stroke one, then stroke two crossing it, held, then dimmed. Its rules fade out towards
both ends of the frame, so nothing gives away that the frames are a square on a fullscreen stage,
and the paper does not fade with the ink, which is what makes the loop wrap seamlessly.

None of it is drawn by hand: `tools/icon/` holds the stroke model and the two emitters, and
re-running them reproduces every shipped byte of the icon and the splash.

---

## 📦 Packaging

| | |
|---|---|
| Application id | `shiroikuma.sokki` (upstream: `com.xnotes`) — both installable at once |
| Label | 白い熊 速記 |
| ABI | `arm64-v8a` only — upstream ships three, and the vendored native libraries (tree-sitter + PDFium) dominate the APK |
| Version | `<upstream version>+NNN`, where `NNN` counts our builds on that upstream base |

The code namespace stays `com.xnotes` and the `.xnote` document format is untouched, so notes written
in either build open in the other, and rebases onto upstream stay small.

| Branch | Role |
|---|---|
| `custom` | all fork work — the default branch |
| `master` | mirrors the newest upstream **release tag**, no fork work |

Upstream is followed by release tag rather than by branch tip, so every base is a state upstream
itself called finished.

---

## Built on xnotes

A fork of [xnotes](https://github.com/shardulvs/xnotes-android) by Shardul Vikram Singh (app id
`shiroikuma.sokki`, so it coexists with the official build). All of the app — the GLES infinite
canvas, the stroke engine, the `.xnote` format, the vendored tree-sitter highlighting — is
upstream's work, and so is the optional Google Drive sync of 0.9.14; this fork adds to it and
repackages it. The code remains
under MIT, same as upstream — see [LICENSE](LICENSE).

## Building

Requires JDK 21 to run Gradle (the project itself compiles to Java 17), the Android SDK, NDK
`27.0.12077973` and CMake `3.22.1` for the vendored native builds (tree-sitter and, since
upstream 0.9.0, PDFium).

```bash
git clone https://github.com/ShiroiKuma0/shiroikuma-sokki
cd shiroikuma-sokki
./gradlew buildFork           # signed release -> ~/tmp, raises the build counter and version code
./gradlew :app:assembleDebug  # fast, debug-signed, installs alongside the release build
./gradlew :app:testReleaseUnitTest
```

Release signing reads a gitignored `keystore.properties` at the repo root; without it the release
build comes out unsigned.
