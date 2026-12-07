---
version: "DESIGN.md Pro"
name: MallHunt AI Design System
inspiredBy:
  - "VoltAgent/awesome-design-md (threads, mydealz, apple)"
  - "NEORUAA/Glasmio (iOS 26/27 Liquid Glass)"
---

# MallHunt AI — DESIGN.md

MallHunt AI merges three design languages from `awesome-design-md` with **Glasmio's Liquid Glass** rendering architecture:

1. **Threads (`design-md/threads/DESIGN.md`)**:
   - Content-first monochrome stage (`#FFFFFF` light / `#101010` dark) with a centered max-640dp feed column, 38dp circular avatars, vertical reply spines, and `0.6dp` hairline dividers (`#D9D9D9` / `#2D2D2D`).
   - Signature **Trending Yellow Highlight (`#FAEA4E` with `#002A06` ink)** for fresh `<30m` & trending deal markers, **Verified Blue (`#0095F6`)**, and **Notification Red (`#FF0034`)**.

2. **MyDealz (`design-md/mydealz/DESIGN.md`)**:
   - Deal-community **Temperature Indicator** on every card:
     - `HOT` (`#CE1736` on `#FEE2E2` / dark `#3E0F14`)
     - `HANGAT` (`#FB6001` on `#FFF1E6` / dark `#3B1E06`)
     - `SEGAR` (`#197E25` on `#DEFDE4` / dark `#0D2E20`)
     - `DINGIN` (`#034EB1` on `#EAF3FF` / dark `#10243E`)
   - High-clarity green benefit callout pills (`#DEFDE4` / `#197E25`).

3. **Apple & Glasmio (`design-md/apple/DESIGN.md` + `NEORUAA/Glasmio`)**:
   - **Live Backdrop Recording & Optical Glass Surfaces**: Floating glass top header, glass search capsule, glass segmented sort control, and a floating **Liquid Glass Bottom Tab Bar** with an elastic draggable lens indicator (`64dp` bar height, continuous corner curves, specular rim highlights, Clear-to-Tinted diffusion slider, API 31+ `RenderEffect` blur, API 33+ AGSL refraction shader).
   - **Grouped iOS Preference Rows** (`#F2F2F7` / `#000000` grouped background with `#FFFFFF` / `#1C1C1E` elevated cards), `63x28dp` spring capsule `GlasmioSwitch` (`#34C759` / `#30D158`), and accessible `Reduce Transparency` fallback.
