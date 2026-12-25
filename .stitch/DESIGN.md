# Design System: FlashLang (Onyx OLED Refined)
**Package:** `com.cristiano.flashlang`
**Project ID:** `3604846990968092175`
**Platform:** Android mobile (`412x915` viewport), Material 3 / Jetpack Compose
**Language:** UI copy strictly in Brazilian Portuguese (`pt-BR`). Code identifiers in English (`en-US`).

---

## 1. Product Identity & Context

**FlashLang** is a local, offline-first Android flashcard app for learning English (`en-US`) and Spanish (`es-ES`) with Brazilian Portuguese (`pt-BR`) translations, SM-2 spaced repetition, native TextToSpeech audio, IPA pronunciation notes, and Cloze (fill-in-the-blank) decks.

- **Core Architecture:** Three top-level tabs inside a floating bottom capsule dock — `Baralhos`, `Prompts`, and `Backup`.
- **Target Feel:** Focused nocturnal study instrument built for OLED screens — calm, legible, architectural, and free of decorative clutter.

---

## 2. Visual Theme & Atmosphere

- **Aesthetic Direction:** Pure OLED Minimalism — serene, razor-sharp, architectural dark mode with generous negative space, crisp typographic hierarchy, and ultra-thin hairline borders (`1px`) in place of filled charcoal or slate card boxes.
- **Density:** Balanced (4/10) — spacious vertical rhythm, generous padding, minimum `48dp` interactive touch targets, zero visual crowding.
- **Variance:** Editorial Asymmetric (6/10) — confident typographic focal points and hairline rules rather than cookie-cutter symmetrical dashboards.
- **Depth & Elevation:** Completely flat on the OLED canvas (`#000000`). Layer separation comes exclusively from `1px` structural hairline borders and subtle surface tint on floating overlays (`FloatingBottomDock`, popup menus). No heavy drop shadows, no muddy radial glows, no glass-card-on-glass-card stacking.

---

## 3. Color Palette & Roles

Strictly contained palette: **black, white, calibrated neutral grays, and Onyx Orange as the single accent**. No competing neon blues, greens, yellows, or purples.

### Base & Structural Surfaces
- **Pure OLED Black** (`#000000`) — Primary canvas background across every screen and hollow card interior.
- **Deep Obsidian** (`#0A0A0C`) — Floating overlays only (`FloatingBottomDock`, popup menus, modal sheets) and subtle tonal anchor strips when strictly needed.
- **Soft Ivory White** (`#FAF7F6`) — Primary headlines, dominant numeric figures, primary list titles, and inverted active monochrome filter chips (paired with `#000000` ink).
- **Warm Neutral Gray** (`#A1A1AA`) — Secondary body text, deck metadata, captions, subtitles, and inactive icons.
- **Muted Graphite** (`#52525B`) — Subtle tertiary metadata, chart axis baselines, empty-day ticks, and quiet footnotes.
- **Hairline Border** (`#222226` / `rgba(255, 255, 255, 0.12)`) — `1px` structural outlines for hollow cards, row dividers, and inactive pills. Elevates subtly to `rgba(255, 255, 255, 0.22)` on focus/pressed state.
- **Subtle Rule** (`#1D1D21`) — Quieter `1px` horizontal dividers for unboxed editorial layouts.

### Single Accent
- **Onyx Orange** (`#FF7A00`) — Sole brand accent used sparingly for maximum signal: primary Extended FAB (`+ Importar`), pending review counts and indicators, today's active bar in the weekly activity chart, active streak indicator, and active focus border.
- **Ink on Onyx Orange** (`#000000`) — Pure black text and icons on any `#FF7A00` fill for maximum contrast (WCAG AAA, `8.04:1`).

### Tonal Onyx Chart Scale (Learning Distribution — zero rainbow hues)
- **Novos:** Slate Charcoal (`#2E2E33`) — Unstudied backlog.
- **Em aprendizado:** Warm Silver (`#D4D4D8`) — Active in-progress cards.
- **Dominados:** Onyx Orange (`#FF7A00`) — Consolidated long-term memory (`≥ 21d`).

### Destructive Utility (Menus Only)
- **Alert Red** (`#F87171`) — Reserved exclusively for destructive actions such as the "Excluir" menu item and delete confirmation buttons. Never used in charts or statistics.

---

## 4. Typography Rules

- **Display / Screen Titles / Hero Numerals:** **Archivo** (Bold `700`, ExtraBold `800`), tight negative tracking (`-0.5px` to `-1.5px`), crisp line-height. Gives FlashLang its unmistakable editorial strength.
- **Numeric Rigor:** All counters, percentages, dates, and chart labels must use **`tabular-nums`** (`font-variant-numeric: tabular-nums`) so numbers align cleanly.
- **Body / Controls / Metadata:** Android System Sans-Serif (`Roboto` / `Plus Jakarta Sans` fallback in web previews — never `Inter`), pairing Medium (`500`) / SemiBold (`600`) for primary labels against Regular (`400`) for secondary metadata.
- **Micro-Tags & Eyebrows:** Uppercase `10px–11px` SemiBold with generous tracking (`+0.8px` to `+1.2px`), e.g., `PARA REVISAR HOJE`, `CLOZE`, `LACUNA`.
- **Banned Fonts:** No `Inter`, no generic serifs (`Georgia`, `Times New Roman`).

---

## 5. Component Stylings

- **Icons:** **Material Icons / Material Symbols Outlined** exclusively (stroke style, crisp optical size). Every interactive element has a minimum `48dp` touch target.
- **Category & Period Chips:** Pill-shaped (`999px` radius), wrapping layout (`FlowRow` compatible). **Harmonized active state** across both *Meus baralhos* and *Estatísticas* ("Esta semana" / "Este mês"): Soft Ivory White (`#FAF7F6`) fill with `#000000` bold text in dark mode (`#191817` / `#FFFFFF` in light mode). Onyx Orange (`#FF7A00`) is reserved strictly for primary CTAs (`+ Importar`) and progress/data highlights. Inactive chips are hollow (`#000000` fill, `1px` `#222226` hairline border, `#A1A1AA` text).
- **Reusable Compose Primitives (`ui/components/OnyxComponents.kt`):** `OnyxHairlineCard` (static and clickable `Surface(onClick, shape)` with inner `Modifier.clip(shape)` so child ripples never leak past corners), `OnyxFilterChip`, `OnyxSectionEyebrow`, `OnyxPrimaryPillButton`, `OnyxHairlinePillButton`, `OnyxHorizontalDivider`, `OnyxVerticalDivider`, and `OnyxMicroTag`.
- **Cards & List Rows:** Hollow outlined containers (`#000000` fill, `1px` `#222226` hairline border, `16px` rounded corners on Home/Prompts / `14px` on Stats/Backup). Never solid washed-out charcoal/gray slabs.
- **Approved Screen Directions (Phase 2 — Locked):**
  - *Meus baralhos (`HomeScreen`):* **Hairline Architectural** (`node_17061906392702599283`) — hollow Hero card with flush `2.5dp` vertical `#FF7A00` left accent bar (zero gradient), hollow deck rows without filled icon squares, `CLOZE` micro-tag driven strictly by `DeckListItem.hasClozeCards` (`cards.format == "cloze"`), and pending dot + `X hoje`.
  - *Estatísticas (`StatsScreen`):* **Swiss Hairline Telemetry** (`node_827620395330561035`) — asymmetric two-tier hairline header (Retenção % + Revisados hoje; Sequência with `Icons.Outlined.Whatshot` + Dominados), slim vertical stems (`8dp` weekly / `4dp` responsive monthly) with dashed midpoint line and empty-day baseline dots, Tonal Onyx segmented bar (`#2E2E33` / `#D4D4D8` / `#FF7A00`), exact Largest Remainder distribution math (`0%` for zero counts), and unboxed SM-2 footnote outside the card.
  - *Prompts (`PromptsScreen`):* **Grouped Hairline Ledger** (`node_16090209540874081069`) — slim hairline empty state for `"Você ainda não criou prompts"`, neutral category eyebrows with dynamic counts (`VOCABULÁRIO`, `PRONÚNCIA`, `CONVERSA`), one grouped `OnyxHairlineCard(16dp)` per category with `1dp` `#1D1D21` internal dividers, zero repetitive sparkle icon squares, inline `CLOZE` micro-tag via `isClozePrompt(id, body)`, and `+ Criar prompt` as the sole `#FF7A00` element.
  - *Backup (`BackupScreen`):* **Compact Swiss Ledger** (`node_16269746688510454830`) — compact single-row `DADOS ARMAZENADOS` telemetry strip, monochrome `GOOGLE DRIVE` card backed by `GoogleDriveBackupState` (`ComingSoon` / `Disconnected` / `Connected`, showing honest `"Meu Drive / FlashLang · Em breve"` with zero fake account/timestamp), unboxed SRS Switch row, and **strictly one solid `#FF7A00` CTA** enforced by `isLocalExportPrimaryCta` (`Exportar tudo (JSON)` while Drive is not connected; yields automatically to `Fazer backup agora` when connected).
- **Cloze vs Standard Deck Differentiation:** Subtle typographic micro-tag (`CLOZE` in `10px` hairline pill) or quiet unboxed outlined glyph indicator — never bulky square boxes filled with identical orange book icons.
- **Extended Floating Action Button (`+ Importar`):** Pill-shaped (`999px` radius), solid Onyx Orange (`#FF7A00`) fill, pure black (`#000000`) bold label and Outlined `+` icon, positioned cleanly above the bottom dock with generous clearance.
- **FloatingBottomDock:** Capsule bar (`70px` height, `36px` radius), Deep Obsidian (`#0A0A0C`) surface with `1px` hairline border (`rgba(255, 255, 255, 0.14)`). Three tabs: `Baralhos`, `Prompts`, `Backup` with Outlined icons. Active tab highlighted by a restrained monochrome capsule (`rgba(255, 255, 255, 0.10)`) and `#FAF7F6` icon/label; inactive tabs in `#A1A1AA`.
- **Charts (Weekly Activity & Learning Distribution):**
  - *Weekly Activity:* Real proportional vertical bars anchored on a delicate `1px` horizontal baseline (`#222226`). Days with zero reviews show only a subtle hairline tick (`2px`) or tiny muted dot (`3px–4px`) — never tall heavy gray track pillars. Active/today bar highlighted in solid crisp Onyx Orange (`#FF7A00`).
  - *Learning Distribution:* Single sleek segmented horizontal bar (`10px` height) with `2px` pure black gaps separating non-zero segments, weighted by exact card counts using the Tonal Onyx scale (`#2E2E33`, `#D4D4D8`, `#FF7A00`). Percentages use the Largest Remainder Method strictly over buckets with `count > 0` (guaranteeing `0 (0%)` for zero counts). Followed by a clean tabular legend and plain muted footnote text directly outside/below the card (no nested callout card).

---

## 5b. Dialogs & Overlays

All 17 modals and bottom sheets share the reusable primitives in `ui/components/OnyxOverlays.kt`, maintaining full Light Mode compatibility via `MaterialTheme.onyxColors`.

- **Modal Pattern — D2 Precision Architectural (`OnyxDialog`, 13 screens):** Deep Obsidian overlay surface (`#0A0A0C` dark / `#FFFFFF` light), `1.dp` hairline border (`#222226` dark / `#E4E2DF` light), `20.dp` rounded corners, `0.dp` tonal elevation, `72%` black scrim (`0xB8000000`, ripple-free), `Archivo` ExtraBold (`24.sp`) title with optional discreet `tnum` subtitle (`13.sp`), `imePadding()`, and **zero "box inside box" nesting** — every section sits directly on `#0A0A0C` separated by full-bleed `1.dp` `#1D1D21` horizontal rules (`OnyxDialogDivider`), with `.clip(RoundedCornerShape(20.dp))` clipping all row ripples cleanly.
- **Confirmation Hierarchy (`OnyxConfirmDialog`):** Body copy in `#A1A1AA` (`14.sp` / `21.sp` line height), separated from actions by a full-bleed `#1D1D21` rule:
  - **Primary action (non-destructive):** `OnyxPrimaryPillButton` — solid Onyx Orange (`#FF7A00`) with `#000000` ink (`48.dp`, `999.dp` radius).
  - **Destructive action (`isDestructive = true`):** `OnyxDestructivePillButton` — soft alert tint (`#F87171 @ 10%`), `1.dp` border (`#F87171 @ 40%`), and `#F87171` Bold ink (`48.dp`, `999.dp` radius). Never `#FF5467`.
  - **Cancel action:** `OnyxNeutralTextPillButton` (borderless neutral pill in `#A1A1AA`, `48.dp`) in confirmation dialogs, `OnyxDialogCancelFooterRow` (full-bleed bottom row after `#1D1D21` divider) in choice/list dialogs, or left column of `OnyxFormDialogFooter` in form dialogs. **Never** Onyx Orange (`#FF7A00`).
- **Bottom Sheet Pattern — Hybrid D1+D2 (`OnyxBottomSheet`, 4 screens):** Wraps `ModalBottomSheet` (`skipPartiallyExpanded = true`, transparent host container) around a floating `#0A0A0C` `Surface` with `24.dp` corners on all sides, continuous `1.dp` `#222226` hairline border, subtle outer margins (`12.dp` horizontal / `8.dp` vertical above `navigationBarsPadding()` + `imePadding()`), centered drag handle (`36.dp × 4.dp`, `#2E2E33`), and D2 interior with full-bleed `1.dp` `#1D1D21` dividers, clean `OnyxRadioIndicator` (`20.dp`), and zero nested bordered boxes.
- **Form Input (`OnyxTextField`):** Label rendered above the field (`12.sp` SemiBold `#A1A1AA`), `#000000` fill, `12.dp` radius, `#222226` unfocused border, `#FF7A00` focused border and cursor, `#FAF7F6` text.
- **Onyx Snackbar (`OnyxSnackbarHost` + `LocalOnyxSnackbarHostState`):** Rendered at the root of `FlashLangNavHost` above `FloatingBottomDock` (`zIndex(10f)` and `98.dp` + `navigationBarsPadding()` clearance on dock screens; `8.dp` + `imePadding()` otherwise). Styled with `#111114` surface, `1.dp` `#222226` border, `14.dp` radius, `#FAF7F6` message, and `#FF7A00` action label.

---

## 6. Layout Principles

- **Target Frame:** Android mobile portrait `412x915`.
- **Outer Margins:** `16px` to `20px` horizontal padding; comfortable vertical spacing (`20px–28px` between major sections) letting pure `#000000` canvas breathe.
- **System Insets:** Leave clean space at top for Android status bar and at bottom for gesture navigation bar below the `FloatingBottomDock`.
- **Asymmetric Analytics Composition:** Lead with 1 primary focal metric in oversized Archivo ExtraBold, supported by secondary metrics laid out horizontally or inline with thin vertical/horizontal hairline dividers.
- **Single-Column Discipline:** Keep content comfortably scannable with zero horizontal overflow and generous tap targets (`48dp` minimum).

---

## 7. Anti-Patterns (STRICTLY BANNED — Anti-"AI Slop")

1. **NO symmetrical 2×2 KPI card grid** with identical rounded boxes, tiny uppercase labels, and colored corner icons.
2. **NO "box inside box" nesting** — no filled icon squares inside deck cards; no bordered `(i)` info callout box trapped inside the distribution section.
3. **NO washed-out gray fills** (`#1E1D20`, `#242327`, `#28272B`) on deck cards or main content sections, and **NO muddy brownish radial glow gradients** on the review summary banner.
4. **NO rainbow palettes** — never mix neon cyan/blue, emerald green, bright yellow, and orange competing on the same screen.
5. **NO tall heavy gray track pillars** representing zero-review days in the weekly activity chart.
6. **NO neon outer glows or fake frosted glass bloat** — keep borders razor-thin (`1px`), crisp, and restrained.
7. **NO fabricated metrics or English copy** — use strictly the exact Brazilian Portuguese (`pt-BR`) copy and real user numbers provided.
8. **NO emojis** anywhere in the UI.
