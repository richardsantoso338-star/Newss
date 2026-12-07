/* SPDX-License-Identifier: Apache-2.0 */

/**
 * AssembleRoster.ts
 *
 * Port web TypeScript + Canvas 2D dari AssembleRoster.kt:
 * - 13 figur formasi tetap (4 AIR, 5 BACK, 4 FRONT), posisi x/y, scale, tier, facingRight, dan warna persis.
 * - Gate startup: verifyRosterLayout(), verifyUltimateCoverage(), dan validateSpriteInfrastructure().
 * - Penapis gerakan tier AIR agar tidak pernah memakai WALK/RUN/DASH/CROUCH/KNOCKDOWN/GETUP/LAND/JUMP.
 * - Satu-satunya Math.random() ada di selectReloadUltimate() (sekali saat load / reload).
 * - Delapan efek ultimate: BEAM, STORM, QUAKE, RUNE, SWARM, SLASH, SKYFALL, PULSE.
 */

import {
  ALL_HERO_STYLES,
  drawSpriteHero,
  HeroAnimState,
  HeroStyle,
  hexWithAlpha,
  randomMoveFor,
  validateSpriteInfrastructure,
} from './pixelSpriteParts.ts';
import type {
  ActiveMove,
  HeroSpec,
  SpriteValidationIssue,
} from './pixelSpriteParts.ts';

export const LOGICAL_WIDTH = 180;
export const LOGICAL_HEIGHT = 320;
export const BACKING_SCALE = 3;

export const Tier = {
  AIR: 'AIR',
  BACK: 'BACK',
  FRONT: 'FRONT',
} as const;

export type Tier = (typeof Tier)[keyof typeof Tier];

export interface RosterSlot {
  readonly hero: HeroSpec;
  readonly x: number;
  readonly y: number;
  readonly tier: Tier;
  readonly facingRight: boolean;
}

export const ASSEMBLE_ROSTER: readonly RosterSlot[] = [
  // --- tingkat udara, empat figur, ditempatkan di celah baris belakang ----
  {
    hero: {
      name: 'Gale Runner',
      primary: '#4C5A68',
      secondary: '#D9E2EC',
      energy: '#8FD4FF',
      style: HeroStyle.WINGS,
      scale: 0.95,
    },
    x: 44,
    y: 150,
    tier: Tier.AIR,
    facingRight: true,
  },
  {
    hero: {
      name: 'Sigil',
      primary: '#1F3550',
      secondary: '#8E2F3A',
      energy: '#FFB13C',
      style: HeroStyle.MAGIC,
      scale: 1.05,
    },
    x: 92,
    y: 142,
    tier: Tier.AIR,
    facingRight: true,
  },
  {
    hero: {
      name: 'Lumen Weaver',
      primary: '#CC3A3A',
      secondary: '#2A5A8E',
      energy: '#F2F8FF',
      style: HeroStyle.ACROBAT,
      scale: 0.88,
    },
    x: 128,
    y: 158,
    tier: Tier.AIR,
    facingRight: false,
  },
  {
    hero: {
      name: 'Hornet',
      primary: '#8C4A1E',
      secondary: '#D9A431',
      energy: '#FFE87A',
      style: HeroStyle.STINGER,
      scale: 0.82,
    },
    x: 160,
    y: 150,
    tier: Tier.AIR,
    facingRight: false,
  },

  // --- baris belakang, lima figur ----------------------------------------
  {
    hero: {
      name: 'Bulwark',
      primary: '#3B434B',
      secondary: '#7D868F',
      energy: '#FF6A3C',
      style: HeroStyle.HEAVY_ARMOUR,
      scale: 1.14,
    },
    x: 22,
    y: 212,
    tier: Tier.BACK,
    facingRight: true,
  },
  {
    hero: {
      name: 'Ember Hex',
      primary: '#6E2342',
      secondary: '#C94A7A',
      energy: '#FF6FA8',
      style: HeroStyle.HEX,
      scale: 0.96,
    },
    x: 52,
    y: 212,
    tier: Tier.BACK,
    facingRight: true,
  },
  {
    hero: {
      name: 'Nightshade',
      primary: '#26222C',
      secondary: '#8E3230',
      energy: '#7FD4FF',
      style: HeroStyle.AGENT,
      scale: 0.94,
    },
    x: 80,
    y: 212,
    tier: Tier.BACK,
    facingRight: true,
  },
  {
    hero: {
      name: 'Onyx Fang',
      primary: '#17171E',
      secondary: '#6B45A8',
      energy: '#A978FF',
      style: HeroStyle.CLAW,
      scale: 0.98,
    },
    x: 134,
    y: 212,
    tier: Tier.BACK,
    facingRight: false,
  },
  {
    hero: {
      name: 'Iron Warden',
      primary: '#2B3138',
      secondary: '#8A9199',
      energy: '#6FA8DC',
      style: HeroStyle.SOLDIER,
      scale: 1.0,
    },
    x: 162,
    y: 212,
    tier: Tier.BACK,
    facingRight: false,
  },

  // --- baris depan, empat figur ------------------------------------------
  {
    hero: {
      name: 'Bastion Vale',
      primary: '#27518C',
      secondary: '#D5DBE0',
      energy: '#D23A3A',
      style: HeroStyle.SHIELD,
      scale: 1.02,
    },
    x: 40,
    y: 240,
    tier: Tier.FRONT,
    facingRight: true,
  },
  {
    hero: {
      name: 'Forge Kestrel',
      primary: '#8A3A28',
      secondary: '#CB9A3A',
      energy: '#8CF0E4',
      style: HeroStyle.ARMOUR,
      scale: 1.0,
    },
    x: 72,
    y: 240,
    tier: Tier.FRONT,
    facingRight: true,
  },
  {
    hero: {
      name: 'Granite',
      primary: '#3E7A3C',
      secondary: '#473058',
      energy: '#9BE870',
      style: HeroStyle.HEAVY,
      scale: 1.38,
    },
    x: 106,
    y: 242,
    tier: Tier.FRONT,
    facingRight: false,
  },
  {
    hero: {
      name: 'Solar Lance',
      primary: '#B83030',
      secondary: '#D9A93C',
      energy: '#FFE07A',
      style: HeroStyle.COSMIC,
      scale: 1.0,
    },
    x: 142,
    y: 240,
    tier: Tier.FRONT,
    facingRight: false,
  },
];

// ============================================================================
// BAGIAN 3 - GATE VALIDASI
// ============================================================================

export interface LayoutProblem {
  readonly slot: string;
  readonly reason: string;
}

export function verifyRosterLayout(): LayoutProblem[] {
  const problems: LayoutProblem[] = [];

  if (ASSEMBLE_ROSTER.length !== 13) {
    problems.push({ slot: 'AssembleRoster', reason: `jumlah figur ${ASSEMBLE_ROSTER.length}, wajib 13` });
  }

  const airCount = ASSEMBLE_ROSTER.filter((s) => s.tier === Tier.AIR).length;
  const backCount = ASSEMBLE_ROSTER.filter((s) => s.tier === Tier.BACK).length;
  const frontCount = ASSEMBLE_ROSTER.filter((s) => s.tier === Tier.FRONT).length;
  if (airCount !== 4 || backCount !== 5 || frontCount !== 4) {
    problems.push({
      slot: 'TierCounts',
      reason: `distribusi tier AIR=${airCount}/BACK=${backCount}/FRONT=${frontCount}, wajib 4/5/4`,
    });
  }

  for (const slot of ASSEMBLE_ROSTER) {
    const halfWidth = 7 * slot.hero.scale;
    const height = 21 * slot.hero.scale;

    if (slot.x - halfWidth < 10) {
      problems.push({ slot: slot.hero.name, reason: 'menabrak letterbox kiri' });
    }
    if (slot.x + halfWidth > 170) {
      problems.push({ slot: slot.hero.name, reason: 'menabrak letterbox kanan' });
    }
    if (slot.y - height < 26) {
      problems.push({ slot: slot.hero.name, reason: 'kepala masuk letterbox atas' });
    }
    if (slot.y > 296) {
      problems.push({ slot: slot.hero.name, reason: 'kaki masuk letterbox bawah' });
    }
    if (slot.tier === Tier.AIR && slot.y > 190) {
      problems.push({ slot: slot.hero.name, reason: 'tier AIR tapi berada di bawah garis tanah' });
    }
    if (slot.tier !== Tier.AIR && slot.y < 195) {
      problems.push({ slot: slot.hero.name, reason: 'tier darat tapi berada di atas garis tanah' });
    }
  }

  for (const tier of [Tier.AIR, Tier.BACK, Tier.FRONT] as const) {
    const row = ASSEMBLE_ROSTER.filter((s) => s.tier === tier).sort((a, b) => a.x - b.x);
    for (let i = 0; i < row.length - 1; i++) {
      const a = row[i];
      const b = row[i + 1];
      const needed = 7 * a.hero.scale + 7 * b.hero.scale + 3;
      const dist = b.x - a.x;
      if (dist < needed) {
        problems.push({
          slot: `${a.hero.name} / ${b.hero.name}`,
          reason: `jarak ${dist.toFixed(1)} px, minimal ${needed.toFixed(1)} px`,
        });
      }
    }
  }

  return problems;
}

/**
 * PRNG deterministik terpisah untuk verifyUltimateCoverage (tidak menyentuh Math.random).
 */
export function verifyUltimateCoverage(samples = 4000): LayoutProblem[] {
  const seen = new Array<boolean>(ASSEMBLE_ROSTER.length).fill(false);
  let state = 20261206;
  for (let i = 0; i < samples; i++) {
    state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
    const idx = state % ASSEMBLE_ROSTER.length;
    seen[idx] = true;
  }

  const missing: LayoutProblem[] = [];
  for (let i = 0; i < ASSEMBLE_ROSTER.length; i++) {
    if (!seen[i]) {
      missing.push({
        slot: ASSEMBLE_ROSTER[i].hero.name,
        reason: `tidak pernah terpilih dalam ${samples} undian`,
      });
    }
  }
  return missing;
}

export interface StartupGateResult {
  readonly ok: boolean;
  readonly spriteIssues: SpriteValidationIssue[];
  readonly layoutProblems: LayoutProblem[];
  readonly coverageProblems: LayoutProblem[];
}

export function runStartupGate(): StartupGateResult {
  const spriteIssues = validateSpriteInfrastructure();
  const layoutProblems = verifyRosterLayout();
  const coverageProblems = verifyUltimateCoverage();

  // Pastikan semua HeroStyle di roster memiliki pemetaan UltKind yang valid
  for (const style of ALL_HERO_STYLES) {
    if (!ultKindForStyle(style)) {
      spriteIssues.push({ component: `UltKind.${style}`, reason: 'tidak ada pemetaan UltKind' });
    }
  }

  const ok =
    spriteIssues.length === 0 && layoutProblems.length === 0 && coverageProblems.length === 0;
  return { ok, spriteIssues, layoutProblems, coverageProblems };
}

// ============================================================================
// BAGIAN 4 - PENYARING GERAKAN PER TIER
// ============================================================================

export const GROUND_ONLY_STATES: ReadonlySet<HeroAnimState> = new Set([
  HeroAnimState.WALK,
  HeroAnimState.RUN,
  HeroAnimState.DASH,
  HeroAnimState.CROUCH,
  HeroAnimState.KNOCKDOWN,
  HeroAnimState.GETUP,
  HeroAnimState.LAND,
  HeroAnimState.JUMP,
]);

export const AIR_FALLBACK_STATES: readonly HeroAnimState[] = [
  HeroAnimState.AERIAL,
  HeroAnimState.RANGED,
  HeroAnimState.POWER_UP,
  HeroAnimState.ATTACK_LIGHT,
  HeroAnimState.IDLE_ALERT,
  HeroAnimState.DODGE,
];

export function rosterMoveFor(
  index: number,
  slot: RosterSlot,
  timeSeconds: number,
): ActiveMove {
  const base = randomMoveFor(index, slot.hero.style, timeSeconds);

  if (slot.tier !== Tier.AIR) return base;
  if (!GROUND_ONLY_STATES.has(base.state)) return base;

  const bucket = Math.floor(timeSeconds * 0.7) + index * 13;
  const pickIdx = ((bucket % AIR_FALLBACK_STATES.length) + AIR_FALLBACK_STATES.length) % AIR_FALLBACK_STATES.length;
  return {
    state: AIR_FALLBACK_STATES[pickIdx],
    localTime: base.localTime,
  };
}

// ============================================================================
// BAGIAN 5 - ULTIMATE ACAK PER RELOAD & DELAPAN ULTIMATE
// ============================================================================

export interface ReloadUltimate {
  readonly slotIndex: number;
}

/**
 * Satu-satunya pemanggilan Math.random() di seluruh aplikasi.
 * Dipanggil sekali saat halaman dimuat dan sekali tiap tombol Reload ditekan.
 */
export function selectReloadUltimate(): ReloadUltimate {
  const slotIndex = Math.floor(Math.random() * ASSEMBLE_ROSTER.length);
  return { slotIndex };
}

export const UltKind = {
  BEAM: 'BEAM',
  STORM: 'STORM',
  QUAKE: 'QUAKE',
  RUNE: 'RUNE',
  SWARM: 'SWARM',
  SLASH: 'SLASH',
  SKYFALL: 'SKYFALL',
  PULSE: 'PULSE',
} as const;

export type UltKind = (typeof UltKind)[keyof typeof UltKind];

export function ultKindForStyle(style: HeroStyle): UltKind {
  switch (style) {
    case HeroStyle.ARMOUR:
    case HeroStyle.HEAVY_ARMOUR:
    case HeroStyle.BLASTER:
    case HeroStyle.WEAPON:
    case HeroStyle.SOLDIER:
      return UltKind.BEAM;
    case HeroStyle.LIGHTNING:
      return UltKind.STORM;
    case HeroStyle.HEAVY:
    case HeroStyle.BRUTE:
    case HeroStyle.TREE:
      return UltKind.QUAKE;
    case HeroStyle.MAGIC:
    case HeroStyle.SORCERER:
      return UltKind.RUNE;
    case HeroStyle.HEX:
    case HeroStyle.EMPATH:
      return UltKind.SWARM;
    case HeroStyle.BLADE:
    case HeroStyle.CLAW:
    case HeroStyle.RIDER:
    case HeroStyle.SHIELD:
      return UltKind.SLASH;
    case HeroStyle.WINGS:
    case HeroStyle.STINGER:
    case HeroStyle.COSMIC:
    case HeroStyle.ARCHER:
      return UltKind.SKYFALL;
    case HeroStyle.ACROBAT:
    case HeroStyle.AGENT:
    case HeroStyle.SIZE_SHIFT:
      return UltKind.PULSE;
  }
}

export function ultHeroAnimState(kind: UltKind): HeroAnimState {
  switch (kind) {
    case UltKind.BEAM:
      return HeroAnimState.RANGED;
    case UltKind.STORM:
    case UltKind.RUNE:
    case UltKind.SWARM:
      return HeroAnimState.POWER_UP;
    case UltKind.QUAKE:
      return HeroAnimState.ATTACK_HEAVY;
    case UltKind.SLASH:
    case UltKind.PULSE:
      return HeroAnimState.ATTACK_SPIN;
    case UltKind.SKYFALL:
      return HeroAnimState.AERIAL;
  }
}

// ============================================================================
// BAGIAN 6 - RENDERER ADEGAN FORMASI + 8 ULTIMATE
// ============================================================================

export interface FrameHeroSnapshot {
  readonly index: number;
  readonly name: string;
  readonly tier: Tier;
  readonly style: HeroStyle;
  readonly ultKind: UltKind;
  readonly move: HeroAnimState;
  readonly isUltActive: boolean;
}

export interface FormationFrameInfo {
  readonly ultHeroName: string;
  readonly ultStyle: HeroStyle;
  readonly ultKind: UltKind;
  readonly ultActive: boolean;
  readonly ultAlpha: number;
  readonly heroStates: readonly FrameHeroSnapshot[];
}

export function getFormationFrameSnapshot(
  sceneTime: number,
  ultimate: ReloadUltimate,
): FormationFrameInfo {
  const ultIndex = ultimate.slotIndex;
  const ultSlot = ASSEMBLE_ROSTER[ultIndex];
  const ultKind = ultKindForStyle(ultSlot.hero.style);
  const ultActiveWindow = sceneTime >= 1.15 && sceneTime <= 6.8;
  const ultLocal = sceneTime - 1.15;
  const ultAlpha = ultActiveWindow
    ? Math.max(0, Math.min(1, uSmooth(0, 0.6, ultLocal) * (1 - uSmooth(5.0, 5.65, ultLocal))))
    : 0;

  const heroStates: FrameHeroSnapshot[] = ASSEMBLE_ROSTER.map((slot, index) => {
    const isUlt = index === ultIndex && ultAlpha > 0.01;
    const move = isUlt
      ? { state: ultHeroAnimState(ultKind), localTime: ultLocal }
      : rosterMoveFor(index, slot, sceneTime + index * 0.41);

    return {
      index,
      name: slot.hero.name,
      tier: slot.tier,
      style: slot.hero.style,
      ultKind: ultKindForStyle(slot.hero.style),
      move: move.state,
      isUltActive: isUlt,
    };
  });

  return {
    ultHeroName: ultSlot.hero.name,
    ultStyle: ultSlot.hero.style,
    ultKind,
    ultActive: ultAlpha > 0.01,
    ultAlpha,
    heroStates,
  };
}

export function drawAssembleFormation(
  ctx: CanvasRenderingContext2D,
  sceneTime: number,
  ultimate: ReloadUltimate,
  transparentOverlay = false,
): FormationFrameInfo {
  ctx.imageSmoothingEnabled = false;

  if (transparentOverlay) {
    ctx.clearRect(0, 0, LOGICAL_WIDTH * BACKING_SCALE, LOGICAL_HEIGHT * BACKING_SCALE);
  } else {
    // Latar panggung & letterbox pixel art
    drawStageBackdrop(ctx, sceneTime);
  }
  drawStoneArch(ctx, sceneTime);

  const ultIndex = ultimate.slotIndex;
  const ultSlot = ASSEMBLE_ROSTER[ultIndex];
  const ultKind = ultKindForStyle(ultSlot.hero.style);
  const ultActiveWindow = sceneTime >= 1.15 && sceneTime <= 6.8;
  const ultLocal = sceneTime - 1.15;
  const ultAlpha = ultActiveWindow
    ? Math.max(0, Math.min(1, uSmooth(0, 0.6, ultLocal) * (1 - uSmooth(5.0, 5.65, ultLocal))))
    : 0;

  // Lampu panggung sebelum semua figur
  if (ultAlpha > 0.01) {
    const pulse = 0.65 + Math.abs(Math.sin(ultLocal * 4.2)) * 0.35;
    drawScreenCircle(
      ctx,
      ultSlot.x,
      ultSlot.y - 10,
      66 + Math.sin(ultLocal * 2) * 5,
      hexWithAlpha(ultSlot.hero.energy, 0.14 * ultAlpha * pulse),
    );
  }

  // Semua bayangan digambar lebih dulu dalam satu lapis
  for (const slot of ASSEMBLE_ROSTER) {
    drawCastShadow(ctx, slot, sceneTime);
  }

  const ordered = ASSEMBLE_ROSTER.map((slot, index) => ({ index, slot })).sort(
    (a, b) => a.slot.y - b.slot.y,
  );

  const snapshotByIndex = new Array<FrameHeroSnapshot>(ASSEMBLE_ROSTER.length);

  for (const { index, slot } of ordered) {
    const entry = uSmooth(index * 0.09, 0.55 + index * 0.09, sceneTime);
    const isUlt = index === ultIndex && ultAlpha > 0.01;
    const move = isUlt
      ? { state: ultHeroAnimState(ultKind), localTime: ultLocal }
      : rosterMoveFor(index, slot, sceneTime + index * 0.41);

    snapshotByIndex[index] = {
      index,
      name: slot.hero.name,
      tier: slot.tier,
      style: slot.hero.style,
      ultKind: ultKindForStyle(slot.hero.style),
      move: move.state,
      isUltActive: isUlt,
    };

    if (entry <= 0.01) continue;

    const bob =
      slot.tier === Tier.AIR ? Math.sin(sceneTime * 1.1 + index * 1.7) * 1.6 : 0;

    drawSpriteHero(
      ctx,
      slot.hero,
      slot.x,
      slot.y + bob,
      move,
      slot.facingRight,
      entry,
      BACKING_SCALE,
    );
  }

  if (ultAlpha > 0.01) {
    drawUltimateEffect(
      ctx,
      ultKind,
      ultSlot.hero,
      ultSlot.x,
      ultSlot.y,
      ultSlot.facingRight,
      ultLocal,
      ultAlpha,
    );
  }

  if (!transparentOverlay) {
    // Letterbox atas & bawah tetap mengunci bingkai sinematik (y < 26, y > 296)
    uPixel(ctx, 0, 0, LOGICAL_WIDTH, 26, '#090B10');
    uPixel(ctx, 0, 296, LOGICAL_WIDTH, LOGICAL_HEIGHT - 296, '#090B10');
    uPixel(ctx, 0, 26, 10, 270, 'rgba(9, 11, 16, 0.72)');
    uPixel(ctx, 170, 26, 10, 270, 'rgba(9, 11, 16, 0.72)');
  }

  return {
    ultHeroName: ultSlot.hero.name,
    ultStyle: ultSlot.hero.style,
    ultKind,
    ultActive: ultAlpha > 0.01,
    ultAlpha,
    heroStates: snapshotByIndex,
  };
}

function drawStageBackdrop(ctx: CanvasRenderingContext2D, t: number): void {
  // Langit malam pixel bertingkat
  uPixel(ctx, 0, 0, LOGICAL_WIDTH, LOGICAL_HEIGHT, '#0E121B');
  uPixel(ctx, 10, 26, 160, 62, '#131826');
  uPixel(ctx, 10, 88, 160, 52, '#171E2E');
  uPixel(ctx, 10, 140, 160, 48, '#1B2232');

  // Bintang/partikel langit deterministik
  for (let i = 0; i < 18; i++) {
    const sx = 14 + Math.floor(uRand(i, 1) * 152);
    const sy = 32 + Math.floor(uRand(i, 2) * 116);
    const twinkle = 0.2 + 0.35 * (0.5 + 0.5 * Math.sin(t * 1.4 + i * 2.1));
    uPixel(ctx, sx, sy, 1, 1, `rgba(190, 212, 245, ${twinkle.toFixed(3)})`);
  }

  // Bidang tanah y = 188..296
  uPixel(ctx, 10, 188, 160, 108, '#1A1D24');
  uPixel(ctx, 10, 188, 160, 2, '#2B313B');
  uPixel(ctx, 10, 224, 160, 72, '#161920');

  // Retakan batu lantai deterministik untuk referensi bidang tanah
  for (let i = 0; i < 14; i++) {
    const gx = 16 + Math.floor(uRand(i, 7) * 144);
    const gy = 194 + Math.floor(uRand(i, 8) * 92);
    const gw = 4 + Math.floor(uRand(i, 9) * 8);
    uPixel(ctx, gx, gy, gw, 1, 'rgba(46, 51, 61, 0.55)');
  }
}

function drawCastShadow(ctx: CanvasRenderingContext2D, slot: RosterSlot, t: number): void {
  const groundY = slot.tier === Tier.AIR ? 228 : slot.y + 3;
  const lift = Math.max(0, groundY - slot.y);

  const shrink = Math.max(0.35, Math.min(1, 1 - lift / 150));
  const fade = Math.max(0.07, 0.34 - lift / 420);
  const sway = slot.tier === Tier.AIR ? Math.sin(t * 1.1) * 1.4 : 0;

  const w = 15 * slot.hero.scale * shrink;
  const h = 3.2 * slot.hero.scale * shrink;

  uPixel(ctx, slot.x - w / 2 + 3 + sway, groundY, w, h, `rgba(0, 0, 0, ${fade.toFixed(4)})`);
  uPixel(
    ctx,
    slot.x - w / 2 + 6 + sway,
    groundY + h,
    w * 0.7,
    h * 0.6,
    `rgba(0, 0, 0, ${(fade * 0.55).toFixed(4)})`,
  );
}

function drawStoneArch(ctx: CanvasRenderingContext2D, t: number): void {
  const stone = '#2E3238';
  const stoneDark = '#23262B';

  uPixel(ctx, 34, 96, 16, 112, stone);
  uPixel(ctx, 34, 96, 5, 112, stoneDark);
  uPixel(ctx, 130, 96, 16, 112, stone);
  uPixel(ctx, 141, 96, 5, 112, stoneDark);

  for (let i = 0; i < 26; i++) {
    const a = Math.PI * (i / 25);
    const x = 90 - Math.cos(a) * 48;
    const y = 100 - Math.sin(a) * 34;
    const broken = i >= 11 && i <= 13;
    if (!broken) {
      uPixel(ctx, x - 4, y - 4, 9, 9, i % 3 === 0 ? stoneDark : stone);
    }
  }

  for (let i = 0; i < 4; i++) {
    const cycle = (t * 0.09 + i * 0.27) % 1;
    const alpha = Math.max(0, (1 - cycle) * 0.5);
    uPixel(
      ctx,
      86 + i * 3,
      104 + cycle * 96,
      2,
      2,
      hexWithAlpha(stone, alpha),
    );
  }
}

// ============================================================================
// BAGIAN 7 - DELAPAN BENTUK ULTIMATE
// ============================================================================

function drawUltimateEffect(
  ctx: CanvasRenderingContext2D,
  kind: UltKind,
  hero: HeroSpec,
  cx: number,
  cy: number,
  facingRight: boolean,
  t: number,
  alpha: number,
): void {
  const dir = facingRight ? 1 : -1;

  switch (kind) {
    case UltKind.BEAM: {
      const charge = uSmooth(0, 0.85, t);
      const fire = uSmooth(0.85, 1.15, t) * (1 - uSmooth(4.6, 5.3, t));

      drawScreenCircle(
        ctx,
        cx + dir * 10,
        cy - 11,
        7 + charge * 9,
        hexWithAlpha(hero.energy, charge * alpha * 0.55),
      );

      if (fire > 0) {
        const shake = Math.sin(t * 46) * 1.2;
        const len = 86;
        const x0 = dir > 0 ? cx + 12 : cx - 12 - len;
        uPixel(ctx, x0, cy - 12 + shake, len, 5, hexWithAlpha(hero.energy, fire * alpha));
        uPixel(
          ctx,
          x0,
          cy - 10.5 + shake,
          len,
          2,
          hexWithAlpha('#FFFFFF', fire * alpha * 0.9),
        );
        for (let i = 0; i < 20; i++) {
          uPixel(
            ctx,
            x0 + i * 4.3,
            cy - 10 + Math.sin(t * 11 + i) * 7,
            2,
            2,
            hexWithAlpha(hero.energy, fire * alpha * (0.3 + uRand(i, 9) * 0.45)),
          );
        }
      }
      break;
    }

    case UltKind.STORM: {
      const s = uSmooth(0.3, 0.85, t) * (1 - uSmooth(4.8, 5.4, t)) * alpha;
      for (let bolt = 0; bolt < 7; bolt++) {
        let bx = 20 + bolt * 23 + Math.sin(t * 3 + bolt) * 8;
        let by = 32;
        ctx.save();
        ctx.beginPath();
        ctx.moveTo(bx * BACKING_SCALE, by * BACKING_SCALE);
        for (let seg = 0; seg < 10; seg++) {
          bx += Math.sin(t * 12 + bolt * 2 + seg) * 5;
          by += 18;
          ctx.lineTo(bx * BACKING_SCALE, by * BACKING_SCALE);
        }
        ctx.strokeStyle =
          bolt % 2 === 0 ? hexWithAlpha(hero.energy, s) : hexWithAlpha('#FFFFFF', s * 0.7);
        ctx.lineWidth = (bolt % 2 === 0 ? 1.4 : 0.7) * BACKING_SCALE;
        ctx.stroke();
        ctx.restore();
      }
      drawScreenCircle(ctx, cx, cy, 46, hexWithAlpha(hero.energy, 0.24 * s));
      break;
    }

    case UltKind.QUAKE: {
      const s = uSmooth(0.35, 0.8, t) * (1 - uSmooth(3.8, 5.2, t)) * alpha;
      for (let ring = 0; ring < 5; ring++) {
        drawStrokeCircle(
          ctx,
          cx,
          cy,
          10 + ring * 15 + t * 8,
          hexWithAlpha(hero.energy, s * Math.max(0.04, 0.32 - ring * 0.045)),
          1.2,
        );
      }
      for (let i = 0; i < 24; i++) {
        const side = i % 2 === 0 ? -1 : 1;
        uPixel(
          ctx,
          cx + side * (10 + i * 3.1),
          cy + 3 + Math.sin(i * 0.7) * 2,
          3,
          2 + uRand(i, 3) * 4,
          hexWithAlpha('#8C7558', s * 0.75),
        );
      }
      break;
    }

    case UltKind.RUNE: {
      const s = uSmooth(0, 0.7, t) * (1 - uSmooth(4.6, 5.4, t)) * alpha;
      for (let ring = 0; ring < 3; ring++) {
        const r = 16 + ring * 13 + Math.sin(t * 2.4 + ring) * 2;
        drawStrokeCircle(
          ctx,
          cx,
          cy,
          r,
          hexWithAlpha(hero.energy, s * (0.7 - ring * 0.14)),
          1.1,
        );
        for (let i = 0; i < 12; i++) {
          const a = (i * Math.PI) / 6 + t * (1 + ring * 0.35);
          uPixel(
            ctx,
            cx + Math.cos(a) * r,
            cy + Math.sin(a) * r,
            1.5,
            1.5,
            hexWithAlpha(hero.energy, s),
          );
        }
      }
      break;
    }

    case UltKind.SWARM: {
      const s = uSmooth(0.2, 0.9, t) * (1 - uSmooth(4.8, 5.4, t)) * alpha;
      for (let i = 0; i < 34; i++) {
        const a = (i * Math.PI) / 17 + t * 2.2;
        const r = 12 + (i % 8) * 7 + Math.sin(t * 5 + i) * 4;
        uPixel(
          ctx,
          cx + Math.cos(a) * r,
          cy - 6 + Math.sin(a) * r * 0.72,
          2,
          2,
          hexWithAlpha(hero.energy, s * (0.35 + uRand(i, 5) * 0.55)),
        );
      }
      drawScreenCircle(ctx, cx, cy, 54, hexWithAlpha(hero.energy, s * 0.17));
      break;
    }

    case UltKind.SLASH: {
      const s = uSmooth(0.15, 0.65, t) * (1 - uSmooth(3.8, 5.0, t)) * alpha;
      for (let i = 0; i < 5; i++) {
        const y = cy - 34 + i * 14 + Math.sin(t * 7 + i) * 4;
        ctx.save();
        ctx.beginPath();
        ctx.moveTo((cx - 52) * BACKING_SCALE, y * BACKING_SCALE);
        for (let seg = 1; seg <= 8; seg++) {
          const f = seg / 8;
          ctx.lineTo(
            (cx - 52 + f * 108) * BACKING_SCALE,
            (y - Math.sin(f * Math.PI) * 23) * BACKING_SCALE,
          );
        }
        ctx.strokeStyle =
          i % 2 === 0 ? hexWithAlpha(hero.energy, s) : hexWithAlpha('#FFFFFF', s * 0.55);
        ctx.lineWidth = 1.3 * BACKING_SCALE;
        ctx.stroke();
        ctx.restore();
      }
      break;
    }

    case UltKind.SKYFALL: {
      const s = uSmooth(0.25, 0.85, t) * (1 - uSmooth(4.7, 5.4, t)) * alpha;
      for (let i = 0; i < 16; i++) {
        const x = 18 + i * 9.6;
        const y = 68 + Math.sin(t * 3 + i) * 15;
        const trail = i / 16;
        drawScreenCircle(
          ctx,
          x,
          y,
          2 + (1 - trail) * 4,
          hexWithAlpha(hero.energy, s * (1 - trail) * 0.72),
        );
        uPixel(
          ctx,
          x - 1,
          y + 3,
          2,
          32 + Math.sin(t * 4 + i) * 8,
          hexWithAlpha(hero.energy, s * 0.26),
        );
      }
      break;
    }

    case UltKind.PULSE: {
      const s = uSmooth(0.1, 0.8, t) * (1 - uSmooth(4.4, 5.2, t)) * alpha;
      for (let ring = 0; ring < 7; ring++) {
        drawStrokeCircle(
          ctx,
          cx,
          cy,
          8 + ring * 12 + Math.sin(t * 3 + ring) * 2,
          hexWithAlpha(hero.energy, s * (0.32 - ring * 0.025)),
          1.0,
        );
      }
      for (let i = 0; i < 18; i++) {
        const a = (i * Math.PI) / 9 + t * 1.3;
        const r = 20 + uRand(i, 14) * 54;
        uPixel(
          ctx,
          cx + Math.cos(a) * r,
          cy - 6 + Math.sin(a) * r * 0.58,
          1.5,
          1.5,
          hexWithAlpha(hero.energy, s * 0.72),
        );
      }
      break;
    }
  }
}

// ============================================================================
// BAGIAN 8 - HELPER
// ============================================================================

export function uSmooth(edge0: number, edge1: number, v: number): number {
  if (edge0 === edge1) return v < edge0 ? 0 : 1;
  const x = Math.max(0, Math.min(1, (v - edge0) / (edge1 - edge0)));
  return x * x * (3 - 2 * x);
}

export function uHash(a: number, b: number): number {
  let h = (Math.imul(a | 0, 0x27d4eb2d) ^ ((b | 0) + (0x9e3779b9 | 0))) | 0;
  h = Math.imul(h ^ (h >>> 15), 0x2c1b3c6d);
  h = Math.imul(h ^ (h >>> 12), 0x297a2d39);
  h = h ^ (h >>> 15);
  return h & 0x7fffffff;
}

export function uRand(a: number, b: number): number {
  return uHash(a, b) / 0x7fffffff;
}

function uPixel(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
  color: string,
): void {
  const px = Math.floor(x) * BACKING_SCALE;
  const py = Math.floor(y) * BACKING_SCALE;
  const pw = Math.max(1, Math.floor(Math.abs(width))) * BACKING_SCALE;
  const ph = Math.max(1, Math.floor(Math.abs(height))) * BACKING_SCALE;
  ctx.fillStyle = color;
  ctx.fillRect(px, py, pw, ph);
}

function drawScreenCircle(
  ctx: CanvasRenderingContext2D,
  cx: number,
  cy: number,
  radius: number,
  color: string,
): void {
  if (radius <= 0) return;
  ctx.save();
  ctx.globalCompositeOperation = 'lighter';
  ctx.fillStyle = color;
  ctx.beginPath();
  ctx.arc(cx * BACKING_SCALE, cy * BACKING_SCALE, radius * BACKING_SCALE, 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

function drawStrokeCircle(
  ctx: CanvasRenderingContext2D,
  cx: number,
  cy: number,
  radius: number,
  color: string,
  lineWidth: number,
): void {
  if (radius <= 0) return;
  ctx.save();
  ctx.strokeStyle = color;
  ctx.lineWidth = lineWidth * BACKING_SCALE;
  ctx.beginPath();
  ctx.arc(cx * BACKING_SCALE, cy * BACKING_SCALE, radius * BACKING_SCALE, 0, Math.PI * 2);
  ctx.stroke();
  ctx.restore();
}
