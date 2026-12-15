---
name: "Lunelle — Menstrual Cycle & Ovulation Tracker"
description: "Warm, calm, private, and empowering mobile design system for offline cycle and wellness tracking."
---

## Overview

Lunelle embodies a warm, calm, private, and empowering aesthetic—feminine without being childish. The interface pairs generous whitespace and soft rounded containers with clear, supportive typography and color-plus-icon phase indicators. Every surface feels like a quiet, trustworthy personal journal that stays 100% on-device.

## Colors

Lunelle uses a warm cream ground (`#FFF8F9`) paired with Rose primary (`#D94F7C`), Lavender secondary (`#8E6BBF`), and Fertile Teal tertiary (`#2FA39A`) in light mode, and a soft plum-night dark mode (`#15101A`, never pure black). Cycle phases always pair colour with an icon or pattern so meaning never relies on colour alone.

```yaml
colors:
  luteal-amber: "#F4A261"
  luteal-tint: "#FFE8D6"
  light:
    background: "#FFF8F9"
    surface: "#FFFFFF"
    surface-variant: "#FDEFF3"
    primary: "#D94F7C"
    on-primary: "#181818"
    primary-container: "#FFD9E3"
    on-primary-container: "#4A0E24"
    secondary: "#8E6BBF"
    on-secondary: "#111111"
    secondary-container: "#EBDDFB"
    on-secondary-container: "#2D184D"
    tertiary: "#2FA39A"
    on-tertiary: "#2C2C2C"
    tertiary-container: "#D4F1EE"
    on-tertiary-container: "#0A3834"
    on-surface: "#2A1F25"
    on-surface-variant: "#6E5C66"
    outline: "#E8D5DC"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
  dark:
    background: "#15101A"
    surface: "#1F1824"
    surface-variant: "#2A2030"
    primary: "#FF8FB1"
    on-primary: "#3D0A1E"
    primary-container: "#6B1F40"
    on-primary-container: "#FFD9E3"
    secondary: "#D0B3F5"
    on-secondary: "#2A1548"
    secondary-container: "#452D6B"
    on-secondary-container: "#EBDDFB"
    tertiary: "#5FD4C8"
    on-tertiary: "#05332F"
    tertiary-container: "#184D48"
    on-tertiary-container: "#D4F1EE"
    on-surface: "#F5E9EF"
    on-surface-variant: "#BBA6B1"
    outline: "#3E3144"
    error: "#FFB4AB"
    on-error: "#690005"
```

## Typography

Headings use **Poppins** (SemiBold, 600) for friendly warmth and clarity. Body copy, labels, and tabular cycle metrics use **Inter** (Regular/Medium/SemiBold) for crisp legibility up to 200% font scaling.

```yaml
typography:
  display-lg:
    fontFamily: "Poppins"
    fontSize: 32px
    fontWeight: 600
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Poppins"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Poppins"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Inter"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Inter"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Inter"
    fontSize: 15px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  caption-sm:
    fontFamily: "Inter"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column fluid layout on an 8px spacing grid with 20px screen padding and minimum 48px touch targets on all interactive controls.

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 16px
  page: 20px
  lg: 24px
  xl: 32px
```

## Elevation & Depth

Light mode uses soft, diffused ambient shadows on `#FFFFFF` cards over `#FFF8F9` cream ground. Dark mode uses tonal surface stepping (`#15101A` → `#1F1824` → `#2A2030`) without heavy drop shadows or pure black.

## Shapes

Soft, welcoming geometry: 20px rounded cards, 28px bottom sheets, and pill buttons (`9999px`).

```yaml
rounded:
  sm: 8px
  md: 12px
  card: 20px
  sheet: 28px
  full: 9999px
```

## Motion & Micro-interaction

Calm, unhurried transitions (200–300ms ease-in-out), animated cycle ring progress, gentle screen fades, and subtle haptic feedback on logging. No confetti or jarring bounces.

```yaml
motion:
  state-change:
    duration: 200ms
    delay: 0ms
    timingFunction: ease-in-out
  ring-progress:
    duration: 300ms
    delay: 0ms
    timingFunction: cubic-bezier(0.4, 0, 0.2, 1)
  sheet-enter:
    duration: 260ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Warm, direct, non-judgmental, and medically responsible. Use sentence case across headings, buttons, and chips. Action labels describe outcomes ("Period started", "Save log", "Export JSON"). Empty states are encouraging and include a clear single next action.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
