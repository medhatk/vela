# Vela (Android Rewrite of PSP5 REMAKE) — Phase 0 Porting Notes

*Source analyzed: `PSP5-REMAKE` (GPL-3.0, fork by medhatk of `08Weber/psp5`, source version `1.1.3` in `src/settings.c:372-374`).*
*Target project: **Vela** (`org.medhatk.vela`), GPL-3.0-or-later, Android (`minSdk 26`), workspace `vela/`.*

---

## 1. Confirmed & Pending Project Decisions

| Topic | Status | Decision / Proposal |
|---|---|---|
| App name & package ID | **Confirmed (temporary codename)** | `Vela` / `org.medhatk.vela` (isolated in a single constant/resource for one-line rename). |
| Project location | **Confirmed** | Inside `vela/` (initialized as an independent Git repository in Phase 1). |
| Minimum Android SDK | **Confirmed** | `minSdk 26` (Android 8.0 Oreo); `targetSdk` = latest stable Android API. |
| Phase 9 optional extras | **Confirmed (Include)** | Opt-in Accessibility service (lock screen & screenshot via `performGlobalAction`, API 28+), opt-in Notification listener (Now Playing from external media apps), optional SAF file manager, optional game previews. |
| Theme names & logo | **Approved (temporary)** | Original trademark-free 18-theme palette names & Vela geometric sail-V emblem approved in Section 3.4. |
| Distribution targets | **Confirmed** | F-Droid + GitHub Releases first; Google Play possible in the future (keep branding 100% Sony-free and Phase 9 Accessibility opt-in). |

---

## 2. Screen & Layout Metrics (Fractions of 480×272)

All coordinates in the source are defined against `SCREEN_W = 480`, `SCREEN_H = 272` (`src/gfx.h:8-9`, aspect ratio `1.7647`, ~16:9). Card icon geometry uses `ICON_W = 144`, `ICON_H = 80` (`src/art.h:8-9`, aspect ratio `1.80`).

### 2.1 Shared Chrome (Top Bar & Docked Footer)

| Element | Source Ref | PSP Pixels (480×272) | Fraction of W / H |
|---|---|---|---|
| Top bar left margin | `src/ui.c:4065` | `x = 14` | `2.92% W` |
| Active tab pill | `src/ui.c:4077-4095` | `y = 9`, `h = 22`, `r = 11`, `w = 40 + labelW` | `y = 3.31% H`, `h = 8.09% H` |
| Inactive tab icon slot | `src/ui.c:4077-4080` | `w = 26`, gap `4` (active gap `8`) | `w = 5.42% W` |
| Tab icon center | `src/ui.c:4097` | `cy = 20`, `cx = item_x + lerp(13, 17, sel)` | `cy = 7.35% H` |
| Right clock edge | `src/ui.c:4017-4018` | `right = 466` (`W - 14`), baseline `y = 24.5`, scale `0.74` | `right = 97.08% W` |
| Battery glyph | `src/ui.c:3849-3851,4019,4045` | `20 × 10`, `r = 2.5`, `y = 15`, `x = right - clockW - 30` | `4.17% W × 3.68% H` |
| Now Playing pill (top bar) | `src/ui.c:4113-4133` | Between `tabs_end + 4` and `status_left - 8` (hidden if span ≤ `40`) | Flexible middle slot |
| Docked footer bar | `src/ui.c:59,4350-4363` | `y = 242`, `h = 30`, `1 px` top divider, controls baseline `y = 257` | `y = 88.97% H`, `h = 11.03% H` |
| Scrollbar track | `src/ui.c:4365-4378` | `w = 3`, `r = 1.5`, min thumb `12` | `w = 0.63% W` |

### 2.2 Games, Apps & Media Hero Row (`draw_games_redesign` & `draw_media_row`)

Note: `src/ui.c:38-48` still contains earlier `BIG_W = 112, BIG_H = 62, SMALL_W = 60, SMALL_H = 33` constants used by legacy `draw_row`, but `ui_draw` (`src/ui.c:7003-7021`) renders Games, Apps, and Media exclusively with `games_card_geom` (`src/ui.c:4382-4409`):

| Element | Source Ref | PSP Pixels (480×272) | Fraction of W / H |
|---|---|---|---|
| Selected hero card (`d = 0`) | `src/ui.c:4384` | `x = 16`, `y = 40`, `w = 144`, `h = 80`, `r = 7` | `x = 3.33% W`, `y = 14.71% H`, `30.00% W × 29.41% H` |
| First neighbor card (`d = 1`) | `src/ui.c:4385,4402` | `x = 176`, `y = 40`, `w = 90`, `h = 50`, `r = 4.5` | `x = 36.67% W`, `y = 14.71% H`, `18.75% W × 18.38% H` |
| Neighbor gap & step (`d ≥ 1`) | `src/ui.c:4385,4402` | `gap = 9`, `step = 99` | `gap = 1.88% W`, `step = 20.63% W` |
| Right fade-out range | `src/ui.c:4407` | Fades linearly over `d ∈ [3.0, 3.75]` | Visible window `d ∈ [-1, +4]` |
| Left exiting card (`d < 0`) | `src/ui.c:4386-4393` | Shrinks to `108 × 60`, shifts `-92 px`, alpha `1 + 1.15d` | Smooth left exit |
| Focus selection ring | `src/ui.c:4464-4468` | Outset `1.5 px` all sides, `r + 1.5`, alpha `0.92` | Crisp outer highlight |
| Reorder ("Move") lift | `src/ui.c:4501-4502` | `y -= 3.5` + pulsing side arrows (`sin(5t)`) | `1.29% H` lift |
| Selected item title | `src/ui.c:4548-4551` | `x = 16 + (1 - la) * 14`, baseline `y = 138`, scale `0.66..0.48` bold | `y = 50.74% H` |
| Active category badge | `src/ui.c:4552-4561` | `y = 124.5`, `h = 16`, `r = 8`, `x = title_end + 10` | `h = 5.88% H` |
| Hero row unpinned cap | `src/ui.c:482` | `RECENT_GAMES = 8` unpinned recent items (+ all pinned + trailing Library card) | Overridden by `g_all_games` |
| Background art scrims | `src/ui.c:3834-3836` | Top `0..120` (`a=165→0`), left `0..300` (`a=120→0`), bottom `160..272` (`a=0→175`) | Top `44.1% H`, left `62.5% W`, bottom `41.2% H` |

### 2.3 Library Grid, Search & Media Sub-views

| Screen / Element | Source Ref | PSP Pixels (480×272) | Fraction of W / H |
|---|---|---|---|
| Library grid | `src/ui.c:51-60,5089` | 4 cols, margin `16`, gap `7`, `y = 72` (`86` if ≤8 items), cell `106.75 × 59.31` (144:80), row step `69.31`, 2 visible rows, selected tile scales `1.08×` | Cell `22.24% W × 21.80% H` |
| Library header & Sort pill | `src/ui.c:5046-5084` | Title baseline `y = 49`, count pill `h = 16`, sort pill `h = 20, r = 10` at `y = 35.5` right-aligned | Header zone `13%..26% H` |
| Search bar | `src/ui.c:6202` | `x = 24`, `y = 42`, `w = 432`, `h = 24`, `r = 12` | `90.00% W × 8.82% H` |
| Search OSK & results | `src/ui.c:2757-2760,6232,6271` | Left OSK: `7 cols × 5+ rows` (38 keys, `22 × 20`, gap `3`); Right results: 5 rows × `31 px`, thumbs `38 × 21` | Left `36.5% W`, Right `51.7% W` (Android uses system IME + gamepad OSK fallback) |
| Music left list / cover grid | `src/ui.c:69-83` | `x = 12`, `y = 36`, `w = 232`; Grid: `3 × 2` tiles `62 × 62`, gap `16`, row h `91`; List: 6 rows × `30 px` | Left pane `48.33% W` |
| Music right Now Playing | `src/ui.c:72-73` | `x = 256`, `y = 36`, `w = 212`, `h = 204` | Right pane `44.17% W × 75.00% H` |
| Pictures / Videos split view | `src/ui.c:63-66` | Left list `y = 54`, 7 rows × `25 px`; Right preview panel `x = 274` | Preview starts at `57.08% W` |

### 2.4 Overlays, Panels, Settings & Standby Screen

| Overlay / Screen | Source Ref | PSP Pixels (480×272) | Fraction of W / H |
|---|---|---|---|
| Options popup (`□` menu) | `src/ui.c:4820-4822` | `w = 214`, `h = 26 + rows*26 + 34`, `x = 18`, bottom anchored `y = 258 - h`, `r = 9`, dim `a = 110` | `44.58% W` bottom-left card |
| Control Center sidebar | `src/ui.c:6537-6567` | Left slide-in `w = 174`, full height, row `h = 22`, highlight pill `h = 20, r = 7`, dim `a = 165`; Now Playing mini-card at `sx + sw + 14`, `y = 186` | `36.25% W × 100% H` |
| Quick Settings drawer | `src/ui.c:6625-6645` | Right slide-in `w = 196`, full height, 4 cards (`h = 40, 40, 34, 68/42`, `r = 8`), dim `a = 125` | `40.83% W × 100% H` |
| Standby Screen | `src/ui.c:7467-7672` | Music card (right when active): `224 × 184`, `x = 240`, `y = 40`, cover `92 × 92`; Clock centered (or left column center), scale `1.8..1.25`; Bottom hints `y = 252`; Power overlay `276 × 76`, `r = 14`, bottom `y = 236` | Card `46.67% W × 67.65% H`; Power panel `57.50% W × 27.94% H` |
| Settings screen | `src/settings.c:25-33` | Title `y = 50`, panel `y = 56`, `h = 182`, detail `x = 32`, `w = 416`, category row `h = 22`, item row `h = 25` | Content `86.67% W × 66.91% H` |
| Volume / Screenshot OSD | `src/osd.c:517-550` | Centered at `y = 36`, `h = 28`, pill `r = 14`, volume `w = 192` | `40.00% W × 10.29% H` |
| Charging Halo OSD | `src/osd.c:384-480` | Centered medallion `r = 45`, progress ring `r = 36.5` (`w = 4.2`), shockwaves `r = 38 → 84` | Medallion `33.09% H` diameter |

### 2.5 Android Responsive Adaptation Rules

- **Landscape / Tablets / Foldables (width > height):** Faithful 16:9 proportional layout derived directly from the percentages above, clamped with sensible `dp` bounds for typography and touch targets (`≥ 48dp` interactive hitboxes).
- **Portrait phones (height > width):** Compact top bar (icon+label active tab pill + status cluster), hero card centered/left-aligned at ~`72% W` (`16:9` or square-icon-in-card framing) with horizontal neighbor strip immediately below/right, title + category pill beneath hero card, and bottom docked action/hint bar or swipe-up Library affordance.

---

## 3. Colour Palettes, Themes & Proposed Vela Equivalents

### 3.1 Source Theme Inventory (`src/theme.c:199-245`)

PSP5 REMAKE defines **19 themes**: 12 console-cover spot themes (`DECO_SPOT`), 2 Anniversary light/dark themes (`DECO_ANNIV`, `DECO_ANNIV_DARK`), 1 `Carbon Matte` theme (`DECO_SPOT`, `no_glow = 1`), and 4 classic console themes (`PS1`–`PS4`, `THEME_FIRST_CLASSIC = 15`).

| # | Source Code | Source Name | Top | Bottom | Glow (RGB, A) | Haze (RGB, A) | Sheen (RGB, A) | Accent | Card | Deco | Tone% |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 0 | `ps5` | PS5 *(default calm bg `#090D13`)* | `#14141A` | `#0C0C10` | `D7C8BE` (95) | `8291A0` (45) | — | `#EEEEF2` | `#282930` | `SPOT` | 20 |
| 1 | `black` | Midnight Black | `#0E0E11` | `#030305` | `969CAC` (62) | `5A6070` (32) | — | `#CED2DC` | `#1E1E23` | `SPOT` | 10 |
| 2 | `red` | Cosmic Red | `#4A0A14` | `#100307` | `FF8080` (72) | `D23C48` (42) | — | `#EE4C58` | `#3E161C` | `SPOT` | 8 |
| 3 | `pink` | Nova Pink | `#5A1842` | `#140611` | `FFACD6` (78) | `E86EAC` (42) | — | `#F688BE` | `#461E38` | `SPOT` | 8 |
| 4 | `blue` | Starlight Blue | `#14346A` | `#050D20` | `ACD4FF` (82) | `5C98E8` (44) | — | `#74B0F8` | `#203456` | `SPOT` | 8 |
| 5 | `purple` | Galactic Purple | `#341A62` | `#0C061A` | `CCACFF` (78) | `8E64DE` (42) | — | `#B088F4` | `#322450` | `SPOT` | 8 |
| 6 | `volcanic` | Volcanic Red | `#581C0C` | `#140603` | `FF9C60` (82) | `E85C2A` (44) | — | `#FC7440` | `#462016` | `SPOT` | 8 |
| 7 | `cobalt` | Cobalt Blue | `#0E227A` | `#030824` | `8EACFF` (82) | `3E68F2` (44) | — | `#5688FF` | `#1C2860` | `SPOT` | 8 |
| 8 | `silver` | Sterling Silver | `#4E525C` | `#15171B` | `ECF2FC` (82) | `ACB6C6` (42) | — | `#D6DCE6` | `#40444C` | `SPOT` | 10 |
| 9 | `indigo` | Chroma Indigo | `#241E5E` | `#08071A` | `9C90FF` (78) | `705CE8` (42) | `5AD2E4` (44) | `#8A7EFC` | `#282650` | `SPOT` | 8 |
| 10 | `teal` | Chroma Teal | `#08464C` | `#021113` | `92F4E8` (78) | `2AB6AC` (42) | `7E7EFF` (40) | `#42D6CC` | `#143C3E` | `SPOT` | 8 |
| 11 | `pearl` | Chroma Pearl | `#48444E` | `#131117` | `FFF2F8` (86) | `CCC0E0` (42) | `ACDEFF` (44) | `#EEE4F2` | `#403C46` | `SPOT` | 10 |
| 12 | `anniv30` | PlayStation 30th Anniversary *(DROP branding/bg)* | `#C7C6C0` | `#BDBCB6` | `DEDDD7` (40) | `A9A8A2` (28) | — | `#383838` | `#BDBCB6` | `ANNIV` | 0 |
| 13 | `anniv30_dark` | 30th Anniversary Dark *(DROP branding/bg)* | `#212121` | `#1B1B1D` | `36373B` (36) | `18A696` (20) | — | `#18A696` | `#2B2B2E` | `ANNIV_DARK` | 0 |
| 14 | `carbon` | Carbon Matte | `#18181A` | `#121214` | — | — | — | `#D4D4DC` | `#212124` | `SPOT` (`no_glow`) | 0 |
| 15 | `ps1` | PS1 *(DROP trademark/symbols)* | `#6C6C74` | `#2A2A30` | `F4F4F8` (56) | `B0B0BA` (30) | — | `#E0E0E8` | `#505058` | `PS1` | 0 |
| 16 | `ps2` | PS2 *(DROP name; adapt abstract deco)* | `#060A1C` | `#000004` | `3C6EFF` (58) | `2850D2` (40) | — | `#6092FF` | `#121830` | `PS2` | 0 |
| 17 | `ps3` | PS3 *(DROP name; adapt wave deco)* | `#1A2A56` | `#050918` | `BED2FF` (50) | `7896DC` (34) | — | `#9CC2FF` | `#1E2842` | `PS3` | 0 |
| 18 | `ps4` | PS4 *(DROP name; adapt wave+particles)* | `#063286` | `#020D30` | `7CB8FF` (70) | `3C8CFF` (42) | — | `#4C9CFF` | `#142E60` | `PS4` | 0 |

### 3.2 Semantic Surface Palettes (`ThemeInk` in `src/theme.c:26-195`)

Three themes define full semantic surface/ink token sets (`ThemeInk`) that map cleanly onto Compose Material/custom design tokens:
- **Default dark UI inks (`src/ui.c:91-95`):** `clear=#0A0A0E`, `calm_bg=#090D13`, `text=#F2F2F6`, `text_dim=#A5A8B2`, `light=#EEEEF2`, `dark=#121216`, active pill `#255496`.
- **Warm Matte Light (`INK_ANNIV`):** `bg=#C7C6C0`, `panel=#D2D1CB`, `panel_alt=#BDBCB6`, `panel_deep=#A9A8A2`, `panel_hi=#DEDDD7`, `graphite=#292929`, `border=#A4A39D`, `text=#292929`, `text_dim=#55544F`, `text_muted=#74736D`, `ok=#4F8060`, `warn=#A77A35`, `err=#B54A45`.
- **Charcoal Teal (`INK_ANNIV_DARK`):** `bg=#212121`, `panel=#2B2B2E`, `panel_deep=#1B1B1D`, `border=#43444A`, `text=#ECECE8`, `text_dim=#A4A5A1`, `accent/toggle_on=#18A696`, `pill_fill=#159485`, `ok=#52B87A`, `warn=#E0A84B`, `err=#E0625C`.
- **Carbon Matte (`INK_CARBON`, `no_glow=1`):** `top=#18181A`, `bot=#121214`, `panel=#212124`, `border=#333338`, `text=#EAEAEF`, `text_dim=#9A9AA3`, semantic switches (`switch_on=#2B8F57`, `switch_off=#362326`) and semantic action boxes (`confirm=#1F4A33/#3DB070`, `warn=#3F2F17/#DE9E36`, `danger=#471F23/#DF5454`).

### 3.3 Calm Backdrop Effects (`ui_draw_calm_backdrop`, `src/ui.c:3755-3814`)

- `g_backdrop_fx` bitmask: `0 = Off`, `1 = Waves`, `2 = Watermark` (replace PS watermark with Vela geometric emblem or omit), `3 = All`.
- Ambient waves: 2 broad swell ribbons (`y = 204/219`, width `18/14 px`, `sin(4.2t + 0.14*time)`) + 2 crisp highlight ridges (`y = 212/223`, width `2.0/1.5 px`, `sin(4.6t + 0.18*time)`).

### 3.4 Proposed Original Vela Themes & Temporary Logo (For Owner Approval)

To eliminate all Sony trademarks ("PS5", "PlayStation", "30th Anniversary", "PS1–PS4", console cover product names) while preserving the visual mood:

| Proposed Vela Theme Name | Backdrop Style (AGSL / Canvas) | Inspired Mood / Palette |
|---|---|---|
| **Vela Deep** *(default)* | Soft spotlight + calm horizon waves | Deep slate-navy (`#090D13` / `#14141A`, cobalt pill `#255496`) |
| **Obsidian** | Minimal spotlight | Ultra-dark charcoal (`#0E0E11 → #030305`) |
| **Carbon Matte** | Flat matte (`no_glow`) + semantic action colors | Pure monochrome graphite with green/amber/red semantic actions |
| **Paper Stone** *(light)* | Soft matte light gradient | Warm tactile grey (`#C7C6C0`) + graphite ink (no Sony imagery/symbols) |
| **Slate Emerald** | Matte dark charcoal + subtle glow | Deep charcoal (`#212121`) + turquoise-emerald accent (`#18A696`) |
| **Crimson Nebula** | Spotlight + haze | Deep burgundy-red (`#4A0A14 → #100307`, accent `#EE4C58`) |
| **Blossom Pulse** | Spotlight + haze | Magenta-rose (`#5A1842 → #140611`, accent `#F688BE`) |
| **Astral Blue** | Spotlight + haze | Celestial blue (`#14346A → #050D20`, accent `#74B0F8`) |
| **Ultraviolet** | Spotlight + haze | Deep violet (`#341A62 → #0C061A`, accent `#B088F4`) |
| **Ember Forge** | Spotlight + haze | Burnt volcanic orange (`#581C0C → #140603`, accent `#FC7440`) |
| **Cobalt Depth** | Spotlight + haze | Rich cobalt (`#0E227A → #030824`, accent `#5688FF`) |
| **Quicksilver** | Spotlight + haze | Cool metallic silver (`#4E525C → #15171B`, accent `#D6DCE6`) |
| **Prism Indigo** | Dual-light sheen | Indigo + cyan secondary sheen (`#241E5E`, sheen `#5AD2E4`) |
| **Prism Teal** | Dual-light sheen | Deep teal + periwinkle sheen (`#08464C`, sheen `#7E7EFF`) |
| **Prism Pearl** | Dual-light sheen | Iridescent pearl + sky sheen (`#48444E`, sheen `#ACDEFF`) |
| **Monolith Drift** *(animated)* | Rising glass pillars + drifting luminous orbs | Deep indigo void (`#060A1C → #000004`, abstract geometry) |
| **Silk Ribbon** *(animated)* | 3 slow undulating translucent silk waves | Midnight blue (`#1A2A56 → #050918`, white luminous ribbons) |
| **Starlight Drift** *(animated)* | Broad oceanic swells + 16 rising bokeh particles | Deep ocean blue (`#063286 → #020D30`, sky-blue waves) |

- **Proposed temporary Vela logo & button glyphs:**
  - **Logo:** Clean geometric sail / compass-star **"V"** monogram (two intersecting tapered arcs forming an ascending V-sail, referencing *Vela*, the constellation "The Sails") paired with the wordmark `VELA` in an OFL sans-serif font (proposed: **Plus Jakarta Sans** or **Inter** + **Space Grotesk** for display/clock — all SIL OFL 1.1).
  - **Original button glyphs (drawn as Android vectors, zero Sony shapes):**
    - Confirm: filled/outlined **Check / Diamond-dot** (or standard A/B gamepad labels when a controller is connected)
    - Back: **Return arrow** (`↩`)
    - Options: **Three-bar / Dots menu glyph** (`≡` / `•••`)
    - Secondary / Search: **Spark / Search lens** or **Top action pill**

---

## 4. Animation Durations, Curves & Easing

### 4.1 Core Math (`src/ui.c:97-106`, `src/ui.c:6532`)

- **Smoothstep:** `smooth(t) = t² * (3 - 2t)` clamped to `[0, 1]`.
- **Exponential damping:** `approach(cur, target, speed, dt) = lerp(cur, target, 1 - exp(-speed * dt))`. When `g_reduce_motion == 1`, `approach()` snaps immediately to `target`.
- **Drawer ease-out (CC & QS):** `e = 1 - (1 - t)³` (cubic ease-out).
- **Reduced motion multiplier (`src/ui.c:3317`):** `anim_mul = g_reduce_motion ? 4.0f : 1.0f` (linear progress timers run 4× faster; `bg_fade` runs 3.5× faster; `launch` runs at `0.4×` length).

### 4.2 Exact Timing Table

| Animation | Source Ref | Rate / Duration | Curve / Notes |
|---|---|---|---|
| Launcher intro fade | `src/ui.c:3322` | `2.2/s` (~455 ms) | Linear `intro` (`0→1`) |
| Tab switch transition | `src/ui.c:3323,4063` | `4.0/s` (250 ms) | `smooth(tab_anim)`; row entry offset `±0.45..0.7` |
| Row scroll (`pos`) | `src/ui.c:3598` | `approach(speed = 11.5)` (row) / `13.0` (other) | Snaps when `|pos - sel| < 0.001` |
| Grid / List scroll | `src/ui.c:2135,2336,2734,2900,3595` | `approach(speed = 14.0)` | Library, Music, Pictures, Videos, Search |
| Drawer cursor (`cc_pos`, `qs_pos`) | `src/ui.c:3083,3205` | `approach(speed = 18.0)` | Glides highlight pill across rows |
| Title label reveal (`label_anim`) | `src/ui.c:3640,4548` | `5.0/s` (200 ms) | `smooth()`, slides left `14 px` |
| Icon texture fade-in | `src/ui.c:4183,4425` | `+1/9` per 60Hz frame (~150 ms) | Linear alpha fade over placeholder |
| Background art delay & crossfade | `src/ui.c:85-86,1378` | Delay `180 ms`, fade `3.5/s` (~286 ms) | Only fetches art after `still >= 0.18s` |
| Accent tint blend | `src/ui.c:3634` | `approach(speed = 5.0)` | Smooth RGB transition from selected icon |
| Options menu (`menu_anim`) | `src/ui.c:3383` | `±7.0/s` (~143 ms) | `smooth()`, slides up `10 px` |
| Control Center / Quick Settings | `src/ui.c:3082,3204` | Open `5.5/s` (~182 ms), close `8.0/s` (125 ms) | Cubic ease-out slide from edge |
| Launch confirm dialog | `src/ui.c:3329` | `7.5/s` (~133 ms) | Fade/scale in |
| App launch transition (`launch`) | `src/ui.c:87,3379,4508` | `450 ms` (`180 ms` reduced) | Selected card grows `2.4×` toward center, screen fades to black at `t > 0.35` |
| Control Center leave fade | `src/ui.c:3004` | `220 ms` | Smooth fade to black before action |
| Game preview delay & fade | `src/ui.c:88,3616,3625` | Delay `900 ms`, fade `4.0/s` (250 ms) | Only when `g_previews == 1` |
| Toast display duration | `src/ui.c:1302` | `2.8 s` | Pill at bottom/top |
| Volume / Screenshot OSD | `src/osd.c:28,145,284-294` | Hold `1.6 s` (vol) / `2.0 s` (shot); enter `18/s`, exit `8/s`, bar `20/s` | Drops `8 px` into place |
| Charging Halo OSD | `src/osd.c:30-33,364-437` | Total `2.65 s`: enter `340 ms` (3% back-ease overshoot), arc sweep `780 ms` (starts at `60 ms`, cubic ease-out), 2 shockwave rings `880 ms` (stagger `140 ms`), exit `480 ms`, early unplug fade `250 ms`, cooldown `3.5 s` | Respects `g_reduce_motion` & `no_glow` |
| Standby fade-in & hints | `src/ui.c:7734`, `README.md:182` | Fade-in `250 ms` (`80 ms` reduced), bottom hints auto-hide after `5 s` idle | Input guard `300 ms` on entry |

---

## 5. Startup Sequence Timeline (`src/boot.c`)

**Code vs. Plan note:** Section 6 Phase 8 of the porting plan mentions an older 4-stage flow ("logo on black → notice → light and dust → Welcome back → home"). The actual current implementation in `src/boot.c:15-274` is a **unified 4.80 s animated startup screen** (no separate welcome photo or mandatory warning screen; `res/WELCOME.JPG` is no longer used by `boot.c`):

| Time Window | Visual / Audio Event | Source Ref |
|---|---|---|
| `0.00 s` | Pure black canvas; deterministic PRNG (`seed = 0x5eed5`) initializes 16 glow orbs, 160 fine dust particles, 28 bokeh sparks along an S-curve wave (`cyan RGB(24,178,235)` left → `cobalt RGB(38,100,255)` right). | `src/boot.c:19-21,91-139` |
| `0.00 – 0.70 s` | Dust wave fades in (`smooth(t / 0.70)`). | `src/boot.c:209` |
| `0.00 – 0.85 s` | Left-to-right reveal sweep across wave particles (`smooth(t / 0.85)`). | `src/boot.c:147` |
| `0.20 s` | Startup sound triggers (`SND_BOOT`) if not skipped. | `src/boot.c:17,249-252` |
| `0.25 – 1.10 s` | Centered white Vela logo fades in (`smooth((t - 0.25) / 0.85)`) while rising `4 px` (`1.47% H`). | `src/boot.c:212-222` |
| `> 0.30 s` | Any tap/button press sets `skip_req = 1`; once background app scan finishes (`ready`), fades out over `300 ms` and fades audio out. | `src/boot.c:245-272` |
| `4.10 – 4.80 s` | Normal smooth fade to black (`700 ms`) once scan is ready; transitions straight into Home intro (`ui->intro`). | `src/boot.c:15-16,261-272` |

*Android note:* Keep the unified dust-wave + Vela logo startup (skippable on tap/key, toggleable in Settings, respects reduced motion), and run `AppRepository` initial load in parallel so cold start stays snappy.

---

## 6. Audio System & Synthesis Specification

### 6.1 Critical Asset Finding (`src/sound.c` & `tools/make_sounds.py`)

Contrary to the older `README.md` note ("synthesized in code"), **current `PSP5-REMAKE` embeds 24 Valve SteamOS Deck UI `.flac` files** from `Deck-UI_Sound/` compiled into `src/deck_sounds.h` as 44.1 kHz mono 4-bit IMA ADPCM, plus **1 synthesized sound** (`SND_CHARGE`).

- **Action for Vela:** Do **NOT** copy `Deck-UI_Sound/*.flac` or `src/deck_sounds.h`. Re-implement all 25 cues in pure Kotlin PCM synthesis (`SoundEngine` generating short 44.1 kHz PCM buffers loaded into `SoundPool` / `AudioTrack`), keeping the exact engine contract below.

### 6.2 Mixer & Playback Behavior (`src/sound.c:12-255`)

- **Format:** 44,100 Hz, 16-bit PCM.
- **Polyphony:** 8 voices (`VOICES = 8`); rapid re-trigger of the same `SoundId` reuses its active voice (keeps navigation ticks crisp without muddying); if all 8 voices are busy, steals the voice with the fewest samples remaining.
- **Perceptual volume curve (`0..10` = Off..100%):** `gain = (level / 10.0).pow(1.6)`.
- **Cooldown guards (`src/sound.c:166-182`):**
  - `SND_CHARGE`: `500 ms`
  - `SND_VOLUME`: `90 ms`
  - `SND_MOVE`, `SND_TILE`, `SND_TYPE`, `SND_SLIDER_UP`, `SND_SLIDER_DN`: `25 ms`
  - All other cues: `0 ms`
- **Fade-out:** `~300 ms` linear fade across all active voices (used when skipping boot).

### 6.3 Exact GPL-3.0 Formula for `SND_CHARGE` (`tools/make_sounds.py:407-442`)

Two-tone ascending warm harmonic chime (`0.58 s`, 44,100 Hz, normalized to 28,000 peak, target playback peak `0.64`):
- **Note 1 (E5):** `start = 0.000 s`, `f0 = 659.25 Hz`, `amp = 0.72`, raised-cosine attack `6 ms` (`0.5 * (1 - cos(π t / 0.006))`).
  - Partials `(mult, rel_amp, decay_tau_s)`: `(0.5, 0.08, 0.14)`, `(1.0, 1.00, 0.16)`, `(2.0, 0.26, 0.085)`, `(3.0, 0.06, 0.045)`.
- **Note 2 (B5):** `start = 0.092 s`, `f0 = 987.77 Hz`, `amp = 1.00`, raised-cosine attack `6 ms`.
  - Partials `(mult, rel_amp, decay_tau_s)`: `(0.5, 0.10, 0.22)`, `(1.0, 1.00, 0.21)`, `(2.0, 0.22, 0.095)`, `(3.0, 0.04, 0.040)`.

### 6.4 Complete 25-Event Sound Catalog (`src/sound.h:6-33`)

| SoundId | Trigger Event | Target Peak | Kotlin Synthesis Design Direction |
|---|---|---|---|
| `SND_MOVE` | Vertical list / menu focus move | `0.68` | Soft muted woody tick (~35 ms, damped sine + brief filtered click) |
| `SND_TILE` | Horizontal card carousel scroll | `0.76` | Crisp glassy focus click (~45 ms, slightly warmer than `MOVE`) |
| `SND_BUMPER` | Wrap-around / end-of-row hit | `0.66` | Soft low thud (~60 ms, low pitch drop 180→95 Hz) |
| `SND_SWIPE` | Top-bar tab transition (`L`/`R` / swipe) | `0.68` | Airy filtered noise whoosh + soft harmonic (~110 ms) |
| `SND_SELECT` | Confirm / positive action | `0.74` | Clean ascending two-partial chime (~95 ms) |
| `SND_BACK` | Cancel / navigate back | `0.62` | Soft descending interval (~85 ms) |
| `SND_TOGGLE` | Switch ON / mark item | `0.76` | Crisp rising two-step click (~55 ms) |
| `SND_TOGGLE_OFF` | Switch OFF / unmark item | `0.82` | Crisp falling two-step click (~55 ms) |
| `SND_SLIDER_UP` | Slider / choice increment | `0.78` | Bright micro-pip (~30 ms, slightly higher pitch) |
| `SND_SLIDER_DN` | Slider / choice decrement | `0.74` | Soft micro-pip (~30 ms, slightly lower pitch) |
| `SND_OPEN` | Show modal / Options menu | `0.78` | Warm ascending bloom (~140 ms) |
| `SND_CLOSE` | Hide modal / close menu | `0.78` | Soft descending close (~130 ms) |
| `SND_SIDE_IN` | Open Control Center / Quick Settings / Settings | `0.88` | Smooth airy slide-in sweep (~180 ms) |
| `SND_SIDE_OUT` | Close Control Center / Quick Settings / Settings | `0.88` | Smooth airy slide-out sweep (~160 ms) |
| `SND_DETAIL_IN` | Enter App Info / subpage | `0.80` | Gentle resonant forward chime (~150 ms) |
| `SND_DETAIL_OUT` | Exit App Info / subpage | `0.80` | Gentle resonant return chime (~140 ms) |
| `SND_TYPE` | Search keyboard keystroke | `0.74` | Short tactile key click (~25 ms) |
| `SND_TOAST` | Toast / screenshot saved | `0.72` | Subtle double chime (~140 ms) |
| `SND_MSG_TOAST` | Confirmation / notice toast | `0.74` | Warm single bell ping (~160 ms) |
| `SND_VOLUME` | Volume change feedback | `0.72` | Clean neutral pip (~40 ms) |
| `SND_MUSIC_ACT` | Music play/pause/skip action | `0.68` | Soft musical pluck (~70 ms) |
| `SND_LAUNCH` | Launch app / game | `0.85` | Rich warm major-9th chord swell (~420 ms) |
| `SND_ERROR` | Error / rejected action | `0.74` | Low muted double-buzz (~130 ms) |
| `SND_BOOT` | Launcher startup / wake | `0.86` | Ethereal ambient fifth-chord shimmer (~2.8 s) |
| `SND_CHARGE` | Charger connected | `0.64` | Exact `synth_charge_chime` E5→B5 formula (Section 6.3) |

---

## 7. Navigation Rules & Input Mapping (`src/ui.c:1308-1344,3385-3590`)

- **Analog stick deadzone:** Triggers at `< 40` or `> 215` in `[0..255]` (`|axis| > 0.6875`).
- **Hold-to-repeat (`step_input`):**
  - First press: fires immediately (`repeat_held = 0`).
  - Initial repeat delay: `320 ms`.
  - Standard repeat interval: `85 ms` while held `≤ 1.2 s`.
  - Accelerated repeat interval: `45 ms` after held `> 1.2 s`.
- **Edge wrap vs. stop (`step_wrap`):**
  - Fresh press (`repeat_held == 0`) at index `0` (going left/up) or `n - 1` (going right/down) **wraps around** to the opposite end, plays `SND_BUMPER`, and offsets `pos` by `±0.7` for a clean arrival slide.
  - Held repeat (`repeat_held > 0`) **stops at the edge** so users never accidentally overshoot past the end.
- **Tab switching (`L` / `R` or horizontal swipe):** Cycles circularly through visible top-bar tabs (`Games`, `Apps`, `Library`, `Media`), skipping hidden tabs.
- **Confirm / Back swap:** `confirm_circle` swaps Confirm (`A`/`Cross`) and Back (`B`/`Circle`) globally across launcher, menus, dialogs, and Settings.
- **Remappable shortcuts (`Settings → Customization → Button Shortcuts`):**
  - `Triangle` / Top action: `Search` (default) | `Settings` | `Off`
  - `Start` / Secondary action: `Quick Settings` (default) | `Launch` | `Off`
  - `Select` / Utility action: `Categories` (default) | `Music`
- **Double-press safety confirmation (`confirm_time = 3.0 s`):** Destructive actions (Delete, Sleep/Lock/Power actions in Standby/CC) require pressing Confirm twice within 3 seconds.
- **Music seek vs. skip:** Short tap `←`/`→` skips tracks; holding `≥ 350 ms` (`SEEK_HOLD`) enters continuous scrub/seek mode.
- **Android touch parity:** Every gamepad action maps to a direct touch gesture (tap card to select/launch, long-press for Options sheet, swipe down for Control Center, swipe left/right on top bar or tap tab pills to switch tabs, tap Standby screen or press Back/Home to exit).

---

## 8. Complete Asset & License Audit

| Path / Artifact | Type / Size | Origin & License | Reuse in Vela? | Replacement Strategy |
|---|---|---|---|---|
| `res/ANNIV30_BG.JPG` | 480×272 JPEG | PlayStation 30th Anniversary art (Sony trademark/imagery) | **NO — DROP** | Procedural Vela themes (AGSL / Canvas) |
| `res/ANNIV30_DARK_BG.JPG` | 480×272 JPEG | PlayStation 30th Anniversary dark art (Sony trademark/imagery) | **NO — DROP** | Procedural Vela themes |
| `res/BOOT_LOGO_SOURCE.png` | 1666×944 PNG | PSP wordmark artwork (Sony trademark) | **NO — DROP** | Original Vela SVG/Vector logo |
| `res/BOOT_SOURCE.png` | 1024×580 PNG | PSP5 REMAKE logo artwork | **NO — DROP** | Original Vela SVG/Vector logo |
| `res/ICON0.PNG` | 144×80 PNG | Generated by `tools/make_icon.py` (contains `"psp5"` text & Segoe UI font) | **NO — DROP** | Original Android adaptive icon (vector) |
| `res/PIC1.PNG` | 480×272 PNG | Generated by `tools/make_icon.py` (PSP XMB banner) | **NO — DROP** | Not needed on Android |
| `res/WELCOME.JPG` | 480×272 JPEG | External photo converted by `tools/make_welcome.ps1`; unclear upstream license; unused in `boot.c` | **NO — DROP** | Procedural dust-wave startup |
| `RESOURCE-ICONS/game_9534510.png` | 512×512 PNG | Flaticon-style numeric ID; non-GPL/unclear license | **NO — DROP** | Original Android VectorDrawable |
| `RESOURCE-ICONS/image-folder_12075459.png` | 512×512 PNG | Flaticon-style numeric ID; non-GPL/unclear license | **NO — DROP** | Original Android VectorDrawable |
| `RESOURCE-ICONS/music-folder_10178426.png` | 512×512 PNG | Flaticon-style numeric ID; non-GPL/unclear license | **NO — DROP** | Original Android VectorDrawable |
| `RESOURCE-ICONS/video-folder_12075453.png` | 512×512 PNG | Flaticon-style numeric ID; non-GPL/unclear license | **NO — DROP** | Original Android VectorDrawable |
| `RESOURCE-ICONS/playstation-logotype_1443.png` | 512×512 PNG | Sony PlayStation logo trademark + third-party icon | **NO — DROP** | Original Vela emblem vector |
| `Deck-UI_Sound/*.flac` (25 files) & `src/deck_sounds.h` | 44.1/48 kHz FLAC / ADPCM | Valve SteamOS Deck UI sound pack (proprietary) | **NO — DROP** | Pure-Kotlin PCM synthesis (`SoundEngine`) |
| `docs/sounds/*.wav` (9 files) | 44.1 kHz mono WAV | Legacy 08Weber GPL-3.0 synthesized renders (unused by current build) | **NO — SUPERSEDED** | Synthesize all 25 cues natively in Kotlin |
| `src/icons.h` (`tools/make_icons.ps1`) | Baked 16/24/64 px alpha masks | Mixed: procedural GPL icons + Sony PS logo + PS face buttons + `RESOURCE-ICONS` bitmaps | **NO — REWRITE AS VECTORS** | Write 100% clean Android VectorDrawables / Compose Canvas paths |
| `src/logo.h`, `src/psp_boot_logo.h`, `src/anniv_bg.h`, `src/anniv_dark_bg.h`, `src/welcome.h` | C byte arrays | Compiled outputs of the rejected `res/` images above | **NO — DROP** | None copied |
| `src/lang.c` (string translations) | 314 strings × 10 locales | GPL-3.0 (`08Weber/psp5` + `medhatk/PSP5-REMAKE`) | **YES — ADAPT** | Port applicable strings to `strings.xml`; strip/adapt 28 PSP/Sony/ARK-specific entries |
| `tools/make_sounds.py` (`synth_charge_chime`) | Python synthesis function | GPL-3.0 (`medhatk/PSP5-REMAKE`) | **YES — PORT** | Port math directly to Kotlin `SoundEngine` |
| `src/theme.c` (non-Sony color constants & procedural wave/orb math) | C math & color palettes | GPL-3.0 (`08Weber/psp5` + `medhatk/PSP5-REMAKE`) | **YES — ADAPT** | Port color tokens & AGSL wave/orb math under original Vela theme names |
| Fonts (`intraFont` / `flash0`) | PSP system fonts | Sony proprietary PSP firmware fonts | **NO — DROP** | Use SIL OFL / Apache-2.0 fonts (e.g. Inter / Plus Jakarta Sans) |

**Result:** **Zero binary image or audio files** are copied from `PSP5-REMAKE` into Vela. Only GPL-3.0 code logic, layout geometry, color tokens, `synth_charge_chime` math, and cleaned localization strings carry over.

---

## 9. Feature Matrix (Carry Over / Adapt / Drop)

| Feature | Disposition | Android Implementation Plan (Phase) |
|---|---|---|
| Home top bar (Games, Apps, Library, Media, Now Playing, Battery, Clock) | **Carry over** | Phase 3 — Responsive Compose top bar + hideable tabs in Settings |
| Games tab (pinned + recent 8 or all, hero card, backdrop fade, Move reorder) | **Carry over** | Phase 3 — `ApplicationInfo.CATEGORY_GAME` + manual Games/Apps override in Room |
| Apps tab (dedicated non-game apps row) | **Carry over** | Phase 3 — Shared hero-row engine with `LauncherApps` |
| Card Options menu (`□` / long-press: Pin, Move, Move tab, Info, Category, Uninstall) | **Adapt** | Phase 3 & 4 — Replace PSP Saved Data with Android App Info intent, Uninstall intent, Add to Category |
| Launch confirmation dialog & launch zoom animation | **Carry over** | Phase 3 — Optional pre-launch dialog + smooth transition |
| Library 4-col grid (Name / Recently Added sort, pin, remembered scroll) | **Carry over** | Phase 4 — Adaptive grid columns (4 landscape, 3–4 portrait) |
| User Categories (picker, active tab pill, per-tab filters, optional category bg) | **Adapt** | Phase 4 — Room-backed categories instead of `ISO/<dir>` folders |
| Live Search | **Adapt** | Phase 4 — Android system IME + instant filter; optional gamepad OSK when using controller |
| Persist last position (tab, category, selected item) | **Carry over** | Phase 4 — DataStore persistence |
| Media Hub — Music (Albums/Folders/Artists/Album Artists, Now Playing, shuffle, seek) | **Adapt** | Phase 5 — MediaStore + Media3 foreground `MediaSessionService` + audio focus |
| Media Hub — Pictures (grid, fullscreen viewer, set as launcher wallpaper) | **Adapt** | Phase 5 — MediaStore images; wallpaper stored internally in Vela |
| Media Hub — Videos (Media3 player, resume position, 10s seek) | **Adapt** | Phase 5 — Media3 ExoPlayer (replaces PSP ME H.264/AAC decoder; drop UMD Video) |
| Control Center (left slide-in / pull-down panel) | **Adapt** | Phase 6 — Real Android controls only: Music, Standby, Settings, System Wi-Fi/BT/Volume panels, Brightness/Volume; plus Phase 9 Lock/Screenshot when Accessibility enabled |
| Quick Settings right drawer (Volume, Brightness, Music) | **Adapt** | Phase 6 — Merge cleanly with Control Center or keep as controller `START` drawer (drop CPU clock) |
| Standby Screen (clock, date, battery, music card, dim, burn-in shift, Sleep Timer) | **Adapt** | Phase 7 — `FLAG_KEEP_SCREEN_ON`, window brightness dimming, periodic pixel shift for AMOLED, low-power frame cadence |
| Charging Halo animation + chime | **Carry over** | Phase 8 — `ACTION_POWER_CONNECTED` broadcast receiver + Compose Canvas halo + `SND_CHARGE` |
| Volume OSD overlay | **Adapt** | Phase 6/8 — Reflect hardware/in-app volume adjustments where appropriate without fighting system volume UI |
| Settings (System, Theme, Customization, Language, About) | **Adapt** | Phase 8 — Clean Android settings pages; drop ARK Performance, Plugins, Power/USB/XMB/Recovery |
| Themes & custom launcher wallpaper | **Adapt** | Phase 8 — 18 original Vela themes (Section 3.4), AGSL shaders on API 33+ with Canvas fallback |
| Startup animation + 25 synthesized UI sounds | **Adapt** | Phase 8 — Unified dust wave + Vela logo; pure-Kotlin PCM synthesizer for all 25 cues |
| Localization (10 languages + RTL readiness) | **Carry over** | Phase 8 — `strings.xml` for `en`, `sv`, `de`, `fr`, `es`, `it`, `nl`, `pt`, `ru`, `ja` (plus RTL-safe layouts for future `ar`) |
| Accessibility actions (Lock screen, Screenshot) | **Phase 9 Extra (Approved)** | Phase 9 — Opt-in `AccessibilityService` (`performGlobalAction`, API 28+), hidden if disabled |
| External Now Playing pill | **Phase 9 Extra (Approved)** | Phase 9 — Opt-in `NotificationListenerService` reading active `MediaController` sessions |
| Reduced File Manager | **Phase 9 Extra (Approved)** | Phase 9 — Opt-in Storage Access Framework (SAF) browser with copy/move/rename/delete & conflict sheet |
| Game Previews | **Phase 9 Extra (Approved)** | Phase 9 — Optional user-assigned preview loop/banner, off by default |
| ARK CFW settings (CPU clock, high mem, MS/ISO cache, plugins, recovery, XMB, USB mode, flash0, UMD, Saved Data Manager, In-Game HOME PRX, PSP hardware info) | **Drop** | PSP/ARK hardware-specific; non-goal on Android |

---

## 10. Complete Source String Table (`src/lang.h` & `src/lang.c`)

All **314** `StrId` entries exist in `src/lang.c` across 10 languages: `en`, `sv`, `de`, `fr`, `es`, `it`, `nl`, `pt`, `ru`, `ja` (exception: `S_HEALTH` at `src/lang.c:269-276` only has `en` and `sv`, falling back to `en` for the other 8).

Disposition legend: **Carry** = reuse all 10 translations directly in Android `strings.xml`; **Adapt** = rewrite PSP/Sony/ARK wording for Vela/Android; **Drop** = PSP/ARK-only feature not present in Vela.


Summary: **191 Carry**, **20 Adapt**, **103 Drop** (Total: 314).

| # | StrId | English (`src/lang.c`) | Locales | Disposition |
|---|---|---|---|---|
| 1 | `S_TAB_GAMES` | Games | 10/10 | Carry |
| 2 | `S_TAB_APPS` | Apps | 10/10 | Carry |
| 3 | `S_LAUNCH` | Start | 10/10 | Carry |
| 4 | `S_LAUNCH_CONFIRM` | Launch this item? | 10/10 | Carry |
| 5 | `S_HINT_TAB` | Tab | 10/10 | Carry |
| 6 | `S_SETTINGS` | Settings | 10/10 | Carry |
| 7 | `S_NO_GAMES` | No games found | 10/10 | Carry |
| 8 | `S_NO_APPS` | No apps found | 10/10 | Carry |
| 9 | `S_HINT_GAMES` | Put ISO, CSO or ZSO files in ms0:/ISO | 10/10 | Adapt |
| 10 | `S_HINT_APPS` | Put apps in ms0:/PSP/GAME | 10/10 | Adapt |
| 11 | `S_NO_ARK` | ARK not found. Games can only be started on a PSP | 10/10 | Drop |
| 12 | `S_LOADING` | Loading games | 10/10 | Carry |
| 13 | `S_SAVED` | Saved. Changes apply after a restart | 10/10 | Carry |
| 14 | `S_LAUNCH_FAILED` | Couldn't start the game | 10/10 | Carry |
| 15 | `S_USB_MODE` | USB mode | 10/10 | Drop |
| 16 | `S_USB_CONNECTED` | Connected to computer | 10/10 | Drop |
| 17 | `S_USB_WAITING` | Waiting for USB cable | 10/10 | Drop |
| 18 | `S_USB_EJECT` | Eject the PSP on your computer before leaving | 10/10 | Drop |
| 19 | `S_USB_EXIT` | Exit USB | 10/10 | Drop |
| 20 | `S_SELECT` | Select | 10/10 | Carry |
| 21 | `S_BACK` | Back | 10/10 | Carry |
| 22 | `S_YES` | Yes | 10/10 | Carry |
| 23 | `S_NO` | No | 10/10 | Carry |
| 24 | `S_CONFIRM` | Press again to confirm | 10/10 | Carry |
| 25 | `S_OFF` | Off | 10/10 | Carry |
| 26 | `S_AUTO` | Auto | 10/10 | Carry |
| 27 | `S_STANDARD` | Default | 10/10 | Carry |
| 28 | `S_ALL` | All | 10/10 | Carry |
| 29 | `S_CAT_PERF` | Performance | 10/10 | Drop |
| 30 | `S_CAT_SYSTEM` | System | 10/10 | Carry |
| 31 | `S_CAT_PLUGINS` | Plugins | 10/10 | Drop |
| 32 | `S_CAT_POWER` | Power and USB | 10/10 | Adapt |
| 33 | `S_DESC_PSP5` | ARK settings are saved in SETTINGS.TXT and apply after a restart. Hold SELECT while the PSP starts to skip them and go to the XMB. | 10/10 | Drop |
| 34 | `S_DESC_PERF` | A higher clock speed makes games run smoother but uses more battery. Above 333 MHz is overclocking. | 10/10 | Drop |
| 35 | `S_DESC_PLUGINS` | Plugins are loaded by ARK on the next start. Hold START while the PSP starts to skip them all. | 10/10 | Drop |
| 36 | `S_BOOT_PSP5` | Boot into PSP5 REMAKE | 10/10 | Drop |
| 37 | `S_SOUNDS` | Interface sounds | 10/10 | Carry |
| 38 | `S_LANGUAGE` | Language | 10/10 | Carry |
| 39 | `S_IS_LAUNCHER` | PSP5 REMAKE is ARK's launcher | 10/10 | Drop |
| 40 | `S_CLEAR_CACHE` | Clear image cache | 10/10 | Carry |
| 41 | `S_VERSION` | Version | 10/10 | Carry |
| 42 | `S_CPU_GAME` | CPU in games | 10/10 | Drop |
| 43 | `S_CPU_XMB` | CPU in XMB and launcher | 10/10 | Drop |
| 44 | `S_EXTRA_MEM` | Extra memory | 10/10 | Drop |
| 45 | `S_MS_CACHE` | Memory Stick cache | 10/10 | Drop |
| 46 | `S_ISO_CACHE` | ISO cache (Inferno) | 10/10 | Drop |
| 47 | `S_USB_CHARGE` | USB charging | 10/10 | Drop |
| 48 | `S_WPA2` | WPA2 for Wi-Fi | 10/10 | Drop |
| 49 | `S_SKIP_LOGOS` | Skip logos | 10/10 | Drop |
| 50 | `S_HIDE_PICS` | Hide game pictures in XMB | 10/10 | Drop |
| 51 | `S_HIDE_MAC` | Hide MAC address | 10/10 | Drop |
| 52 | `S_HIDE_DLC` | Hide DLC | 10/10 | Drop |
| 53 | `S_NO_LED` | Turn off LEDs | 10/10 | Drop |
| 54 | `S_NO_UMD` | Disable UMD drive | 10/10 | Drop |
| 55 | `S_NO_ANALOG` | Disable analog stick | 10/10 | Drop |
| 56 | `S_VITA_MUTE` | Mute with HOME + volume | 10/10 | Drop |
| 57 | `S_QA_FLAGS` | QA flags | 10/10 | Drop |
| 58 | `S_UMD_REGION` | UMD region | 10/10 | Drop |
| 59 | `S_XMB_REGION` | XMB region | 10/10 | Drop |
| 60 | `S_NO_PLUGINS` | No plugins installed | 10/10 | Drop |
| 61 | `S_TO_XMB` | Exit to XMB | 10/10 | Drop |
| 62 | `S_SLEEP` | Sleep | 10/10 | Adapt |
| 63 | `S_RESTART` | Restart | 10/10 | Drop |
| 64 | `S_SHUTDOWN` | Shut down | 10/10 | Drop |
| 65 | `S_RECOVERY` | Recovery menu | 10/10 | Drop |
| 66 | `S_LOGOS_GAME` | On game start | 10/10 | Drop |
| 67 | `S_LOGOS_BOOT` | On boot | 10/10 | Drop |
| 68 | `S_R_JAPAN` | Japan | 10/10 | Drop |
| 69 | `S_R_AMERICA` | America | 10/10 | Drop |
| 70 | `S_R_EUROPE` | Europe | 10/10 | Drop |
| 71 | `S_R_KOREA` | Korea | 10/10 | Drop |
| 72 | `S_R_UK` | United Kingdom | 10/10 | Drop |
| 73 | `S_R_LATAM` | Latin America | 10/10 | Drop |
| 74 | `S_R_AUSTRALIA` | Australia | 10/10 | Drop |
| 75 | `S_R_HONGKONG` | Hong Kong | 10/10 | Drop |
| 76 | `S_R_TAIWAN` | Taiwan | 10/10 | Drop |
| 77 | `S_R_RUSSIA` | Russia | 10/10 | Drop |
| 78 | `S_R_CHINA` | China | 10/10 | Drop |
| 79 | `S_RL_PSP` | PSP games | 10/10 | Drop |
| 80 | `S_LANG_AUTO` | Automatic | 10/10 | Carry |
| 81 | `S_TAB_LIBRARY` | Library | 10/10 | Carry |
| 82 | `S_LIB_ALL` | All games and apps | 10/10 | Carry |
| 83 | `S_SORT` | Sort | 10/10 | Carry |
| 84 | `S_SORT_NAME` | Name (A-Z) | 10/10 | Carry |
| 85 | `S_SORT_RECENT` | Recently added | 10/10 | Carry |
| 86 | `S_SORT_XMB` | Like the XMB | 10/10 | Drop |
| 87 | `S_HIDE_DUPES` | Hide duplicates | 10/10 | Carry |
| 88 | `S_BATTERY` | Battery | 10/10 | Carry |
| 89 | `S_BAT_ICON` | Icon only | 10/10 | Carry |
| 90 | `S_BAT_PERCENT` | Percentage | 10/10 | Carry |
| 91 | `S_BAT_TIME` | Time left | 10/10 | Carry |
| 92 | `S_PREVIEWS` | Game previews | 10/10 | Carry |
| 93 | `S_WALLPAPER` | Wallpaper | 10/10 | Carry |
| 94 | `S_BOOT_ANIM` | Startup animation | 10/10 | Carry |
| 95 | `S_HEALTH` | Photosensitivity warning / Some people may have seizures when exposed to flashing lights or patterns, / even without any history of epilepsy. If you feel unwell while playing, / stop immediately and consult a doctor. Take regular breaks. | 2/10 (`en, sv` only) | Adapt |
| 96 | `S_TAB_MUSIC` | Music | 10/10 | Carry |
| 97 | `S_NO_MUSIC` | No music found | 10/10 | Carry |
| 98 | `S_HINT_MUSIC` | Put MP3 or M4A files in ms0:/MUSIC | 10/10 | Adapt |
| 99 | `S_NOW_PLAYING` | Now playing | 10/10 | Carry |
| 100 | `S_NOTHING_PLAYING` | Nothing playing | 10/10 | Carry |
| 101 | `S_PLAY` | Play | 10/10 | Carry |
| 102 | `S_PAUSE` | Pause | 10/10 | Carry |
| 103 | `S_TRACK` | Track · hold to seek | 10/10 | Carry |
| 104 | `S_LOADING_MUSIC` | Loading music | 10/10 | Carry |
| 105 | `S_UNKNOWN_ARTIST` | Unknown artist | 10/10 | Carry |
| 106 | `S_SAFE_START` | Safe start: the last start didn't finish | 10/10 | Drop |
| 107 | `S_NO_PAUSE` | Disable Pause Game | 10/10 | Drop |
| 108 | `S_HIB_BLOCK` | Keep the paused game | 10/10 | Drop |
| 109 | `S_CAT_THEME` | Theme | 10/10 | Carry |
| 110 | `S_DESC_THEME` | Choose the colours of PSP5 REMAKE: the PS5 console covers, or the classic look of PS1 to PS4. | 10/10 | Adapt |
| 111 | `S_THEME_ART` | Game art in the background | 10/10 | Carry |
| 112 | `S_MOVE_TO_GAMES` | Move to Games | 10/10 | Carry |
| 113 | `S_MOVE_TO_APPS` | Move to Apps | 10/10 | Carry |
| 114 | `S_MOVED_TO_GAMES` | Moved to Games | 10/10 | Carry |
| 115 | `S_MOVED_TO_APPS` | Moved to Apps | 10/10 | Carry |
| 116 | `S_OPTIONS` | Options | 10/10 | Carry |
| 117 | `S_FILES` | File manager | 10/10 | Carry |
| 118 | `S_F_OPEN` | Open | 10/10 | Carry |
| 119 | `S_F_MARK` | Mark | 10/10 | Carry |
| 120 | `S_F_COPY` | Copy | 10/10 | Carry |
| 121 | `S_F_MOVE` | Move | 10/10 | Carry |
| 122 | `S_F_PASTE` | Paste here | 10/10 | Carry |
| 123 | `S_F_RENAME` | Rename | 10/10 | Carry |
| 124 | `S_F_DELETE` | Delete | 10/10 | Carry |
| 125 | `S_F_NEWDIR` | New folder | 10/10 | Carry |
| 126 | `S_F_CANCEL` | Cancel | 10/10 | Carry |
| 127 | `S_F_EMPTY` | This folder is empty | 10/10 | Carry |
| 128 | `S_F_ITEMS` | %d items | 10/10 | Carry |
| 129 | `S_F_COPYING` | Copying | 10/10 | Carry |
| 130 | `S_F_MOVING` | Moving | 10/10 | Carry |
| 131 | `S_F_DELETING` | Deleting | 10/10 | Carry |
| 132 | `S_F_DONE` | Done | 10/10 | Carry |
| 133 | `S_F_FAILED` | Something went wrong | 10/10 | Carry |
| 134 | `S_F_NO_SPACE` | Not enough free space | 10/10 | Carry |
| 135 | `S_F_CANCELLED` | Cancelled | 10/10 | Carry |
| 136 | `S_F_FREE` | %s free | 10/10 | Carry |
| 137 | `S_F_MS` | Memory Stick | 10/10 | Drop |
| 138 | `S_F_INTERNAL` | System Storage | 10/10 | Carry |
| 139 | `S_F_BAD_NAME` | That name can't be used | 10/10 | Carry |
| 140 | `S_CATEGORIES` | Categories | 10/10 | Carry |
| 141 | `S_NO_CATEGORIES` | No categories: make folders in ISO or PSP/GAME | 10/10 | Adapt |
| 142 | `S_SHUFFLE_ON` | Shuffle on | 10/10 | Carry |
| 143 | `S_SHUFFLE_OFF` | Shuffle off | 10/10 | Carry |
| 144 | `S_SHUFFLE` | Shuffle | 10/10 | Carry |
| 145 | `S_SORT_PLAYED` | Recently played | 10/10 | Carry |
| 146 | `S_SORT_CUSTOM` | Custom | 10/10 | Carry |
| 147 | `S_PIN` | Pin to front | 10/10 | Carry |
| 148 | `S_UNPIN` | Unpin | 10/10 | Carry |
| 149 | `S_SCREEN_OFF` | Turn off screen | 10/10 | Carry |
| 150 | `S_AUTO_SLEEP` | Sleep when idle | 10/10 | Carry |
| 151 | `S_SET_WALLPAPER` | Set as wallpaper | 10/10 | Carry |
| 152 | `S_WALLPAPER_SET` | Wallpaper set | 10/10 | Carry |
| 153 | `S_CONTROL_CENTER` | Control Center on HOME | 10/10 | Carry |
| 154 | `S_TAB_PICTURES` | Pictures | 10/10 | Carry |
| 155 | `S_NO_PICTURES` | No pictures found | 10/10 | Carry |
| 156 | `S_HINT_PICTURES` | Put JPG, PNG or BMP files in ms0:/PICTURE | 10/10 | Adapt |
| 157 | `S_SCREENSHOT` | Screenshot | 10/10 | Carry |
| 158 | `S_SCREENSHOT_SAVED` | Screenshot saved | 10/10 | Carry |
| 159 | `S_PIC_TOO_LARGE` | Image is too large | 10/10 | Carry |
| 160 | `S_TAB_MEDIA` | Media | 10/10 | Carry |
| 161 | `S_TAB_VIDEO` | Videos | 10/10 | Carry |
| 162 | `S_NO_VIDEOS` | No videos found | 10/10 | Carry |
| 163 | `S_HINT_VIDEOS` | Put PMF or MP4 files in ms0:/VIDEO | 10/10 | Adapt |
| 164 | `S_SEARCH` | Search | 10/10 | Carry |
| 165 | `S_NO_RESULTS` | No matches found | 10/10 | Carry |
| 166 | `S_ALBUMS` | Albums | 10/10 | Carry |
| 167 | `S_FOLDERS` | Folders | 10/10 | Carry |
| 168 | `S_TRACKS` | Tracks | 10/10 | Carry |
| 169 | `S_VARIOUS_ARTISTS` | Various artists | 10/10 | Carry |
| 170 | `S_ALL_TRACKS` | All tracks | 10/10 | Carry |
| 171 | `S_WELCOME` | Welcome back | 10/10 | Carry |
| 172 | `S_ALL_GAMES` | All games on Games screen | 10/10 | Carry |
| 173 | `S_LOADING_MEDIA` | Loading... | 10/10 | Carry |
| 174 | `S_MP4_IN_XMB` | Play MP4 videos in the XMB: Video | 10/10 | Drop |
| 175 | `S_VIDEO_FAILED` | Couldn't start the video | 10/10 | Carry |
| 176 | `S_UMD_VIDEO_CONFIRM` | UMD Video is ready. You will be redirected to XMB. Open the Video section and select the movie manually to start playback. Continue? | 10/10 | Drop |
| 177 | `S_UMD_VIDEO_CONTINUE` | Continue | 10/10 | Drop |
| 178 | `S_UMD_VIDEO_CANCEL` | Cancel | 10/10 | Drop |
| 179 | `S_VID_RESUME` | Continue from %s? | 10/10 | Carry |
| 180 | `S_VID_RESTART` | From the beginning | 10/10 | Carry |
| 181 | `S_VID_POISON` | Restart PSP5 to play video | 10/10 | Drop |
| 182 | `S_VID_CANT` | Can't play this video | 10/10 | Carry |
| 183 | `S_VID_MP4_ONLY` | Only MP4 video is supported | 10/10 | Drop |
| 184 | `S_VID_CODEC` | Unsupported H.264 stream | 10/10 | Carry |
| 185 | `S_VID_OUTPUT` | Unsupported video output format | 10/10 | Carry |
| 186 | `S_VID_MEMORY` | Not enough memory for video | 10/10 | Carry |
| 187 | `S_VID_THREAD` | Couldn't start video or audio | 10/10 | Carry |
| 188 | `S_VID_PLAYBACK` | Video playback failed | 10/10 | Carry |
| 189 | `S_VID_AUDIO` | Video audio is unavailable | 10/10 | Carry |
| 190 | `S_VID_BUSY` | Another video player is already open | 10/10 | Carry |
| 191 | `S_STANDBY` | Standby Screen | 10/10 | Carry |
| 192 | `S_STANDBY_UNLOCK` | Press HOME to unlock | 10/10 | Adapt |
| 193 | `S_POWER` | Power | 10/10 | Carry |
| 194 | `S_QUICK_SETTINGS` | Quick Settings | 10/10 | Carry |
| 195 | `S_BRIGHTNESS` | Brightness | 10/10 | Carry |
| 196 | `S_VOLUME` | Volume | 10/10 | Carry |
| 197 | `S_BUTTON_ASSIGN` | Button assign | 10/10 | Carry |
| 198 | `S_BTN_CROSS` | Cross | 10/10 | Adapt |
| 199 | `S_BTN_CIRCLE` | Circle | 10/10 | Adapt |
| 200 | `S_DATETIME` | Date and time | 10/10 | Carry |
| 201 | `S_DT_CURRENT` | Current date and time | 10/10 | Carry |
| 202 | `S_DT_DST` | Daylight saving | 10/10 | Carry |
| 203 | `S_DT_DST_REMOVE` | Remove one hour | 10/10 | Carry |
| 204 | `S_DT_DST_KEEP` | Keep unchanged | 10/10 | Carry |
| 205 | `S_DT_DST_ADD` | Add one hour | 10/10 | Carry |
| 206 | `S_DT_DATE_FORMAT` | Date format | 10/10 | Carry |
| 207 | `S_DT_TIME_FORMAT` | Time format | 10/10 | Carry |
| 208 | `S_DT_24H` | 24-hour clock | 10/10 | Carry |
| 209 | `S_DT_12H` | 12-hour clock | 10/10 | Carry |
| 210 | `S_CAT_INFO` | Console Information | 10/10 | Adapt |
| 211 | `S_ABOUT_ORIGINAL` | Made by | 10/10 | Adapt |
| 212 | `S_ABOUT_FORK` | Forked by | 10/10 | Adapt |
| 213 | `S_ABOUT_NICKNAME` | Nickname | 10/10 | Drop |
| 214 | `S_ABOUT_MODEL` | Model | 10/10 | Carry |
| 215 | `S_ABOUT_SYSTEM` | System software | 10/10 | Carry |
| 216 | `S_ABOUT_MAC` | MAC address | 10/10 | Drop |
| 217 | `S_ABOUT_IP` | Last IP address | 10/10 | Drop |
| 218 | `S_ABOUT_NO_IP` | Not recorded yet | 10/10 | Drop |
| 219 | `S_ABOUT_RAM_FREE` | Free RAM | 10/10 | Carry |
| 220 | `S_ABOUT_BATTERY` | Battery | 10/10 | Carry |
| 221 | `S_ABOUT_CHARGING` | charging | 10/10 | Carry |
| 222 | `S_ABOUT_VOLTAGE` | Battery voltage | 10/10 | Carry |
| 223 | `S_ABOUT_TEMP` | Battery temperature | 10/10 | Carry |
| 224 | `S_ABOUT_CAPACITY` | Battery capacity | 10/10 | Carry |
| 225 | `S_STORAGE` | Storage | 10/10 | Carry |
| 226 | `S_STORAGE_TOTAL` | Total | 10/10 | Carry |
| 227 | `S_STORAGE_USED` | Used | 10/10 | Carry |
| 228 | `S_STORAGE_FREE` | Free | 10/10 | Carry |
| 229 | `S_STORAGE_NOT_INSERTED` | Not inserted | 10/10 | Drop |
| 230 | `S_STORAGE_UNAVAILABLE` | Unavailable | 10/10 | Carry |
| 231 | `S_INFO` | Information | 10/10 | Carry |
| 232 | `S_I_TYPE` | Type | 10/10 | Carry |
| 233 | `S_I_LOCATION` | Location | 10/10 | Carry |
| 234 | `S_I_FOLDER` | Folder | 10/10 | Carry |
| 235 | `S_I_FILE` | File | 10/10 | Carry |
| 236 | `S_I_SIZE` | Size | 10/10 | Carry |
| 237 | `S_I_CONTENTS` | Folder contents | 10/10 | Carry |
| 238 | `S_I_SIZE_FILES` | %s, %d files | 10/10 | Carry |
| 239 | `S_I_MODIFIED` | Modified | 10/10 | Carry |
| 240 | `S_I_LAST_PLAYED` | Last played | 10/10 | Carry |
| 241 | `S_I_UNCOMPRESSED` | Uncompressed size | 10/10 | Drop |
| 242 | `S_I_COMPRESSION` | Compression | 10/10 | Drop |
| 243 | `S_I_VOLUME` | Volume name | 10/10 | Drop |
| 244 | `S_I_IMAGE` | %s image | 10/10 | Drop |
| 245 | `S_I_HOMEBREW` | Homebrew app | 10/10 | Drop |
| 246 | `S_I_PSN` | PSN game | 10/10 | Drop |
| 247 | `S_I_POPS` | PS1 game | 10/10 | Drop |
| 248 | `S_I_UMD` | UMD disc | 10/10 | Drop |
| 249 | `S_I_UMD_DRIVE` | UMD drive | 10/10 | Drop |
| 250 | `S_SAVEDATA` | Saved Data | 10/10 | Drop |
| 251 | `S_SD_NO_DATA` | No saved data found | 10/10 | Drop |
| 252 | `S_SD_NO_GAME_DATA` | No saved data found for this game | 10/10 | Drop |
| 253 | `S_SD_SHOW_ALL` | Show all saved data | 10/10 | Drop |
| 254 | `S_SD_SORT_DATE` | Date | 10/10 | Drop |
| 255 | `S_SD_SORT_SIZE` | Size | 10/10 | Drop |
| 256 | `S_SD_DETAILS` | Details | 10/10 | Drop |
| 257 | `S_SD_SAVE_TITLE` | Save title | 10/10 | Drop |
| 258 | `S_SD_DESC` | Description | 10/10 | Drop |
| 259 | `S_SD_GAME_ID` | Game ID | 10/10 | Drop |
| 260 | `S_SD_FILES` | Files | 10/10 | Drop |
| 261 | `S_SD_STATUS` | Status | 10/10 | Drop |
| 262 | `S_SD_OK` | Valid | 10/10 | Drop |
| 263 | `S_SD_INCOMPLETE` | Incomplete | 10/10 | Drop |
| 264 | `S_SD_CORRUPTED` | Corrupted | 10/10 | Drop |
| 265 | `S_SD_PROTECTED` | Protected | 10/10 | Drop |
| 266 | `S_SD_CONFIRM_DEL` | Delete this saved data? | 10/10 | Drop |
| 267 | `S_SD_DELETED` | Saved data deleted | 10/10 | Drop |
| 268 | `S_SD_DEL_FAILED` | Could not delete saved data | 10/10 | Drop |
| 269 | `S_SD_PROTECTED_MSG` | This folder is protected and cannot be deleted from the application. You can delete it using a computer. | 10/10 | Drop |
| 270 | `S_SD_CALCULATING` | Calculating... | 10/10 | Drop |
| 271 | `S_SD_ALL_STORAGE` | All storage | 10/10 | Drop |
| 272 | `S_F_FILE_EXISTS` | File already exists | 10/10 | Carry |
| 273 | `S_F_DIR_EXISTS` | Folder already exists | 10/10 | Carry |
| 274 | `S_F_TYPE_CONFLICT` | Cannot replace a folder with a file | 10/10 | Carry |
| 275 | `S_F_REPLACE` | Replace | 10/10 | Carry |
| 276 | `S_F_MERGE` | Merge | 10/10 | Carry |
| 277 | `S_F_SKIP` | Skip | 10/10 | Carry |
| 278 | `S_F_KEEP_BOTH` | Rename (keep both) | 10/10 | Carry |
| 279 | `S_F_APPLY_ALL` | Apply to all | 10/10 | Carry |
| 280 | `S_F_SOURCE` | New | 10/10 | Carry |
| 281 | `S_F_EXISTING` | Existing | 10/10 | Carry |
| 282 | `S_F_SRC_KEEP` | Copied, but original could not be removed | 10/10 | Carry |
| 283 | `S_CAT_CUSTOMIZE` | Customization | 10/10 | Carry |
| 284 | `S_DESC_CUSTOMIZE` | Customize the interface layout and visible tabs. | 10/10 | Carry |
| 285 | `S_TOP_TABS` | Top Bar Tabs | 10/10 | Carry |
| 286 | `S_DESC_TOP_TABS` | Choose which tabs appear in the top bar. Games is always shown. | 10/10 | Carry |
| 287 | `S_LAUNCH_CONFIRM_OPT` | Launch Confirmation | 10/10 | Carry |
| 288 | `S_MEDIA_SECTIONS` | Media Sections | 10/10 | Carry |
| 289 | `S_DESC_MEDIA_SECTIONS` | Choose which cards appear inside Media. At least one stays on. | 10/10 | Carry |
| 290 | `S_KEEP_ONE_MEDIA` | Keep at least one Media section enabled | 10/10 | Carry |
| 291 | `S_REDUCE_MOTION` | Reduce Motion | 10/10 | Carry |
| 292 | `S_BACKDROP_FX` | Backdrop Effects | 10/10 | Carry |
| 293 | `S_FX_WAVES` | Waves | 10/10 | Carry |
| 294 | `S_FX_WATERMARK` | Watermark | 10/10 | Adapt |
| 295 | `S_UI_SOUND_VOL` | UI Sound Volume | 10/10 | Carry |
| 296 | `S_SHORTCUTS` | Button Shortcuts | 10/10 | Carry |
| 297 | `S_DESC_SHORTCUTS` | Customize what Triangle, START, and SELECT do on the home screen. | 10/10 | Carry |
| 298 | `S_BTN_TRIANGLE` | Triangle Button | 10/10 | Adapt |
| 299 | `S_BTN_START` | START Button | 10/10 | Adapt |
| 300 | `S_BTN_SELECT` | SELECT Button | 10/10 | Adapt |
| 301 | `S_AUTO_STANDBY` | Auto Standby | 10/10 | Carry |
| 302 | `S_SLEEP_TIMER` | Sleep Timer | 10/10 | Carry |
| 303 | `S_KEEP_CC_SHORTCUT` | Keep at least one Control Center shortcut | 10/10 | Carry |
| 304 | `S_SHORTCUTS_RESET` | Shortcuts reset to defaults | 10/10 | Carry |
| 305 | `S_ARTISTS` | Artists | 10/10 | Carry |
| 306 | `S_ALBUM_ARTISTS` | Album Artists | 10/10 | Carry |
| 307 | `S_UNKNOWN_ALBUM` | Unknown album | 10/10 | Carry |
| 308 | `S_INGAME_HOME` | In-Game HOME Menu | 10/10 | Drop |
| 309 | `S_HOME_RESUME` | Resume Game | 10/10 | Drop |
| 310 | `S_HOME_QUIT` | Quit Game | 10/10 | Drop |
| 311 | `S_HOME_EXIT_PSP5` | Exit to PSP5 | 10/10 | Drop |
| 312 | `S_HOME_RESTART` | Restart Game | 10/10 | Drop |
| 313 | `S_HOME_MUTED` | Muted | 10/10 | Drop |
| 314 | `S_CHARGE_FX` | Charging animation | 10/10 | Carry |

