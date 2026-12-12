# Design brief

> [Português](pt/design-brief.md)


## 1. Character

**Stage colour, quiet motion.** Riffs is a personal music notebook lit like a small stage: the purple is loud, the layout and the movement are quiet. The interface stays open without noise and answers a question at a glance: **what comes back next?**

The anti-references in [`PRODUCT.md`](../PRODUCT.md) apply: it must not look like a social feed, a gamified habit tracker or a copy of a streaming application.

## 2. Principles

1. **Time is the hero.** The next date is the most legible element after the title.
2. **One primary action per screen.** Create, postpone or complete; never three identical buttons. On Android it sits in thumb reach: a FAB on the list and the calendar, a fixed action bar on the detail and the form.
3. **Calm motion.** Short, functional transitions; no confetti, sequences or celebration loops.
4. **Content first.** The application works without a cover, metadata or network.
5. **Accessible by default.** Contrast, touch targets, text scaling and screen readers are part of the component, not an extra.

## 3. Tokens

**Colour.** Fixed palette with light, dark and system themes. The application follows the system theme by default (`theme = system`); light and dark are both first-class. No dynamic colour in the MVP; the palette is the same on every device.

| Token | Light | Dark | Use |
|---|---|---|---|
| `primary` | `#9146FF` | `#9146FF` | Primary action, selected state, stage screens |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` | Text and icons on the primary |
| `primaryPressed` | `#772CE8` | `#772CE8` | Pressed primary |
| `accentText` | `#772CE8` | `#A970FF` | Accent text, icons, active navigation |
| `background` | `#FFFFFF` | `#0E0E10` | Application background |
| `surface` | `#EFEFF1` | `#1F1F23` | Cards, empty states, inputs |
| `surfacePressed` | `#E5E5E8` | `#2A2A30` | Pressed card |
| `onSurface` | `#0E0E10` | `#FFFFFF` | Main text |
| `onSurfaceMuted` | `#53535F` | `#ADADB8` | Secondary text, metadata |
| `outline` | `#DEDEE3` | `#2F2F35` | Dividers, block edges |
| `controlOutline` | `#8E8E99` | `#6F6F7A` | Field and outlined-button borders |
| `error` | `#C4000B` | `#FF8280` | Errors, destructive text |
| `focus` | `#0E0E10` | `#FFFFFF` | Focus ring |
| `disabled` | `#8E8E99` | `#6F6F7A` | Disabled text and icons |
| `ink` | `#0E0E10` | `#0E0E10` | Blocks and primary buttons on stage screens |
| `snackbarSurface` | `#0E0E10` | `#EFEFF1` | Snackbar background |
| `onSnackbar` | `#FFFFFF` | `#0E0E10` | Snackbar text |

The calendar view (P1) adds four density levels. They are decorative in the calendar; the count is always written in the cell:

| Token | Light | Dark | Text on it |
|---|---|---|---|
| `calendarLevel1` | `#E6DAFF` | `#34285A` | `#0E0E10` / `#FFFFFF` |
| `calendarLevel2` | `#CBB0FF` | `#5A3AA6` | `#0E0E10` / `#FFFFFF` |
| `calendarLevel3` | `#A272FF` | `#7A3FDB` | `#0E0E10` / `#FFFFFF` |
| `calendarLevel4` | `#772CE8` | `#9146FF` | `#FFFFFF` / `#FFFFFF` |

White on `primary` measures **4.64:1**: the tightest pair in the system. Do not lighten the purple without re-measuring it.

**Typography.** Space Grotesk, weights 400, 500 and 700, bundled with the application under the SIL Open Font License 1.1. No other typeface.

| Token | Size / line | Weight | Use |
|---|---|---|---|
| `display` | 32 / 35 | 700 | Detail title |
| `title` | 28 / 32 | 700 | Stage screen title |
| `headline` | 22 / 28 | 700 | Screen heading |
| `heading` | 18 / 23 | 700 | Section and empty-state title |
| `metric` | 36 / 36 | 700 | The date on the detail stamp |
| `body` | 17 / 24 | 400 | Reading text, questions |
| `bodySmall` | 15 / 22 | 400 | Supporting text |
| `label` | 13 / 20 | 700 | Buttons, card titles, tags; uppercase, +0.09em |
| `caption` | 12 / 16 | 700 | Weekdays, kickers, counters; uppercase, +0.06em |

Labels, buttons, card titles and section headers are uppercase with letter-spacing. Reading text is sentence case. Never set a paragraph in uppercase.

**Spacing.** 4, 8, 12, 16, 20, 24, 32 dp. Screen margin 20 dp; gap between list items 8 dp; gap between sections 20 dp; top bar 56 dp; primary button 56 dp; minimum touch target 48 dp; 8 dp between adjacent targets, such as a primary and a secondary button.

**Radius.** 6 dp on cards, buttons, fields, tags and calendar cells. Full circle only on radio dots and status dots.

**Elevation.** 0 everywhere. Separation comes from the surface colour and a 1 dp outline; there are no shadows. Overlays are full-screen, not floating sheets.

**Motion.** 180 ms ease-out on entry and exit (8 dp rise and fade). The loading skeleton pulses at 1.2 s. The FAB collapse and the snap-back of a released swipe also take 180 ms. Respect the system's reduced motion preference: no rise, no pulse and no transition.

## 4. Components

- **CMP-001 — Reminder card:** uppercase title, artist or source on the second line, date on the third; recurrence tag and chevron. The artist or source is 13/18 in `onSurfaceMuted`; the date line is `onSurface` at 15/20, weight 500, so time stays the most legible line after the title. `surface`, radius 6, minimum height 68 dp. The card of the next reminder to come back, the first one that is not overdue, is the only filled card: `primary` with white text, its date line at `body` 17/24 weight 700 followed by the relative time («Hoje, às 14:00 · daqui a 3 h 30»). An overdue card is never filled. Swiping a card right completes it and swiping left postpones it to tomorrow, both with Undo; this is a shortcut, never the only path (CMP-014), and TalkBack gets the same two actions as custom actions.
- **CMP-002 — Date:** relative day and time, for example «Hoje, às 18:00»; the exact format is in [`ui-copy.md`](./ui-copy.md).
- **CMP-003 — Recurrence tag:** icon plus uppercase `caption` text, outlined with `currentColor`, 24 dp high; short forms `recurrence_chip_weekly` and `recurrence_chip_daily`. Hidden on a one-off reminder.
- **CMP-004 — Primary button:** one per screen, full width in forms; `primary` fill, white uppercase label, 56 dp high, radius 6. On a stage screen the fill is `ink`. A destructive action never takes this slot (CMP-006).
- **CMP-005 — Text button:** cancel and secondary actions; uppercase label in `accentText`, minimum height 48 dp.
- **CMP-006 — Destructive confirmation:** full-screen overlay; title, consequence, the name of the item in an `ink` block, then two 56 dp buttons 8 dp apart. The safe button is the filled one and takes first focus (`delete_keep`, `db_delete_keep`, `discard_keep`); the destructive button is outlined with a 1.5 dp line in the label colour. Delete never uses `primary` and is never the filled button.
- **CMP-007 — Empty state:** `surface` block, uppercase `heading`, `bodySmall`, one action.
- **CMP-008 — Permission warning:** inline alert with icon, text and action; it does not block the list.
- **CMP-009 — Duplicate warning:** non-blocking; open the existing item (outlined button) or save anyway (text button). The form's fixed Save (CMP-014) stays the only filled button.
- **CMP-010 — Date and time picker:** custom month grid with 48 dp cells, a 1.5 dp ring on today and a `primary` fill on the selected day, plus a 24-hour time field; local time, no time zone picker.
- **CMP-011 — Recurrence picker:** full-screen radio list with no repeat, daily and weekly. Monthly and custom stay hidden until P1.
- **CMP-012 — Stage screen:** full-bleed `primary` background with white text; 96 dp icon, `title`, `body` limited to 30 characters per line, an `ink` block for technical data such as a date or file name, an `ink` primary button and a white text button. It is the reminder detail and the confirmation or explanation screens.
- **CMP-013 — Calendar month grid:** header with the month and the year, 48 dp previous and next controls and «Hoje»; seven columns, weeks starting on Monday, cells of at least 48 dp that grow with the text scale. Each cell has a fixed top slot: a hollow 6 dp mark on the left for a projected occurrence and, on the right, an inverted badge with the count of active reminders (radius 6, compact, 1 or 2 digits). The day number sits below the slot, so it does not move when the badge is absent; the four density levels are decoration behind it. Today gets a 1.5 dp inset ring in `onSurface`; the selected day gets a 2 dp `onSurface` outline with a 2 dp offset. A conditional one-line note under the grid explains the mark, and a daily summary line sits under the month title. The overdue section reuses CMP-001; an empty day uses CMP-007.
- **CMP-014 — Action bar:** fixed bar at the bottom of the detail and of the creation/edit form, above the gesture inset, so the screen's actions stay in thumb reach while the content scrolls. Detail: Postpone (outlined) and Complete (`ink` fill on a stage screen), 56 dp, in a 1 : 1.4 grid; the content link is a row of the facts list, not a button. Form: the one filled Save, with a one-line summary of the first error above it; a failed save also scrolls to the first invalid field. The snackbar sits above the bar and never covers it, and the bar rises above the keyboard.
- **CMP-015 — Extended FAB:** the one primary action of the list and the calendar: `create` with the link icon, `primary` fill, white uppercase label, 56 dp high, radius 6, no shadow, 16 dp from the edge and above the navigation bar. It collapses to the icon while the list is scrolled and lifts above the snackbar. In the calendar it creates a reminder on the selected day when that day is today or later. It is hidden while the list is empty, loading or in error; the empty state carries its own action.
- **CMP-016 — Overdue row:** the overdue group is one quiet row (`caption`, `onSurfaceMuted`, 48 dp) with the count, the title of the first overdue reminder and a chevron; touching it expands the cards below. It opens by itself only when nothing else is pending.

Each component has the normal, pressed, focused, disabled and error states, when applicable.

## 5. Accessibility

WCAG 2.2 AA target. Contrast is measured against the tokens; the critical pairs:

| Pair | Ratio | Minimum |
|---|---|---|
| `onSurface` on `background`, light | 19.28 | 4.5 |
| `onSurfaceMuted` on `background`, light | 7.58 | 4.5 |
| `onSurface` on `surface`, light | 16.79 | 4.5 |
| `onSurface` on `background`, dark | 19.28 | 4.5 |
| `onSurfaceMuted` on `background`, dark | 8.67 | 4.5 |
| white on `primary` | 4.64 | 4.5 |
| `accentText`, light / dark | 6.34 / 5.92 | 4.5 |
| `error`, light / dark | 6.26 / 8.04 | 4.5 |
| `focus` on `background`, light | 19.28 | 3 |
| `focus` on `primary` | 4.15 | 3 |
| `controlOutline`, light / dark | 3.24 / 3.89 | 3 |

Calendar density levels, from level 1 to level 4: dark **13.15 / 8.11 / 5.90 / 4.64**; light **14.54 / 10.28 / 5.87 / 6.34**.

- Minimum contrast of 4.5:1 for normal text and 3:1 for large text.
- Touch targets of at least 48 × 48 dp.
- TalkBack announces name, state and action; the date reads as a full sentence.
- Text scales up to 200% without clipping or overlapping; cells and cards grow with it.
- No action and no value depends on colour alone; the calendar writes the count and the other states use words or icons.
- Motion respects the system preference.
- The primary action is reachable without gesture shortcuts. Swipe on a card is only a shortcut: the same actions are always in the detail.
- Text fields show the `accentText` border and a 3 dp `focus` ring when focused.

## 6. Responsive behaviour

- **Phone in portrait:** one column; list, detail and forms are separate screens.
- **Phone in landscape:** list and detail may sit side by side when the width allows it.
- **Tablet:** two list/detail columns are P1; the phone layout remains valid until then.

## 7. Resources

- **Icons:** the Riffs icon set (SVG on a 48-unit grid, 1.5-unit stroke, round caps and joins), rendered at 24 dp; detail and stage screens use 36 to 96 dp. Filled variants mark the selected state. There is no Material Symbols dependency.
- **Application icon:** the riff mark, adaptive and safe in black and white. It is produced in the design phase; it is not a code dependency.
- **Fonts:** Space Grotesk, bundled with the SIL Open Font License 1.1 notice and text; no font is fetched from the network.
- **Covers:** optional and future; the layout must work without them.
