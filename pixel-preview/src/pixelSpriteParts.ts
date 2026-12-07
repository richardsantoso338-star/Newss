/* SPDX-License-Identifier: Apache-2.0 */

/**
 * PixelSpriteParts.ts
 *
 * Rekonstruksi infrastruktur sprite pixel berbasis grid huruf peran,
 * palet ramp (outline ×0.34, dark ×0.62, mid ×1.0, light ×1.26),
 * tabel pose 20 gerakan, scheduler deterministik hash(indeks, slot),
 * dan renderer drawSpriteHero untuk kanvas logis 180x320.
 */

export const HeroStyle = {
  ARMOUR: 'ARMOUR',
  HEAVY_ARMOUR: 'HEAVY_ARMOUR',
  BLASTER: 'BLASTER',
  WEAPON: 'WEAPON',
  SOLDIER: 'SOLDIER',
  LIGHTNING: 'LIGHTNING',
  HEAVY: 'HEAVY',
  BRUTE: 'BRUTE',
  TREE: 'TREE',
  MAGIC: 'MAGIC',
  SORCERER: 'SORCERER',
  HEX: 'HEX',
  EMPATH: 'EMPATH',
  BLADE: 'BLADE',
  CLAW: 'CLAW',
  RIDER: 'RIDER',
  SHIELD: 'SHIELD',
  WINGS: 'WINGS',
  STINGER: 'STINGER',
  COSMIC: 'COSMIC',
  ARCHER: 'ARCHER',
  ACROBAT: 'ACROBAT',
  AGENT: 'AGENT',
  SIZE_SHIFT: 'SIZE_SHIFT',
} as const;

export type HeroStyle = (typeof HeroStyle)[keyof typeof HeroStyle];

export const ALL_HERO_STYLES: readonly HeroStyle[] = Object.values(HeroStyle);

export const HeroAnimState = {
  IDLE: 'IDLE',
  IDLE_ALERT: 'IDLE_ALERT',
  WALK: 'WALK',
  RUN: 'RUN',
  DASH: 'DASH',
  JUMP: 'JUMP',
  LAND: 'LAND',
  CROUCH: 'CROUCH',
  GUARD: 'GUARD',
  DODGE: 'DODGE',
  ATTACK_LIGHT: 'ATTACK_LIGHT',
  ATTACK_HEAVY: 'ATTACK_HEAVY',
  ATTACK_SPIN: 'ATTACK_SPIN',
  RANGED: 'RANGED',
  CAST: 'CAST',
  POWER_UP: 'POWER_UP',
  AERIAL: 'AERIAL',
  VICTORY: 'VICTORY',
  KNOCKDOWN: 'KNOCKDOWN',
  GETUP: 'GETUP',
} as const;

export type HeroAnimState = (typeof HeroAnimState)[keyof typeof HeroAnimState];

export const ALL_ANIM_STATES: readonly HeroAnimState[] = Object.values(HeroAnimState);

export interface HeroSpec {
  readonly name: string;
  readonly primary: string;
  readonly secondary: string;
  readonly energy: string;
  readonly style: HeroStyle;
  readonly scale: number;
}

export interface ActiveMove {
  readonly state: HeroAnimState;
  readonly localTime: number;
}

export const ALLOWED_ROLE_CHARS = 'ODMLABCESs.';
const ALLOWED_CHAR_SET = new Set(ALLOWED_ROLE_CHARS.split(''));

export type RolePalette = Record<'O' | 'D' | 'M' | 'L' | 'A' | 'B' | 'C' | 'E' | 'S' | 's', string>;

export interface RgbColor {
  readonly r: number;
  readonly g: number;
  readonly b: number;
}

export function parseHexColor(hex: string): RgbColor {
  const clean = hex.trim().replace(/^#/, '');
  if (!/^[0-9a-fA-F]{6}$/.test(clean)) {
    throw new Error(`Invalid hex color: ${hex}`);
  }
  return {
    r: parseInt(clean.slice(0, 2), 16),
    g: parseInt(clean.slice(2, 4), 16),
    b: parseInt(clean.slice(4, 6), 16),
  };
}

export function clampByte(n: number): number {
  return Math.max(0, Math.min(255, Math.round(n)));
}

export function rgbToHex(r: number, g: number, b: number): string {
  const hr = clampByte(r).toString(16).padStart(2, '0');
  const hg = clampByte(g).toString(16).padStart(2, '0');
  const hb = clampByte(b).toString(16).padStart(2, '0');
  return `#${hr}${hg}${hb}`;
}

export function shadeHex(hex: string, factor: number): string {
  const { r, g, b } = parseHexColor(hex);
  return rgbToHex(r * factor, g * factor, b * factor);
}

export function hexWithAlpha(hex: string, alpha: number): string {
  const { r, g, b } = parseHexColor(hex);
  const a = Math.max(0, Math.min(1, alpha));
  return `rgba(${r}, ${g}, ${b}, ${a.toFixed(4)})`;
}

/**
 * Membangun palet ramp lengkap untuk satu figur:
 * O = outline (×0.34), D = dark (×0.62), M = mid (×1.0), L = light (×1.26)
 * A = secondary mid, B = secondary dark (×0.62), C = secondary light (×1.26)
 * E = energy, S = skin/visor terang, s = skin/visor gelap
 */
export function buildRolePalette(hero: HeroSpec): RolePalette {
  const skinLight = '#ECC2A1';
  return {
    O: shadeHex(hero.primary, 0.34),
    D: shadeHex(hero.primary, 0.62),
    M: shadeHex(hero.primary, 1.0),
    L: shadeHex(hero.primary, 1.26),
    A: shadeHex(hero.secondary, 1.0),
    B: shadeHex(hero.secondary, 0.62),
    C: shadeHex(hero.secondary, 1.26),
    E: shadeHex(hero.energy, 1.0),
    S: skinLight,
    s: shadeHex(skinLight, 0.62),
  };
}

export type SpriteGrid = readonly string[];

// ============================================================================
// KOMPONEN GRID SPRITE BERBASIS HURUF PERAN (O D M L A B C E S s .)
// Setiap grid memiliki lebar baris seragam dan karakter tervalidasi di startup.
// ============================================================================

type HeadKind =
  | 'HELM_VISOR'
  | 'COWL_MASK'
  | 'MAGE_HAIR'
  | 'SHIELD_CREST'
  | 'BRUTE_BROW'
  | 'COSMIC_CREST'
  | 'ACRO_LENS';

type TorsoKind = 'ARMOUR' | 'MYSTIC' | 'TACTICAL' | 'AGILE' | 'BRUTE';
type BackKind = 'NONE' | 'WINGS' | 'STINGER' | 'CAPE' | 'JETPACK';
type WeaponKind = 'NONE' | 'SHIELD' | 'CLAW' | 'LANCE' | 'RIFLE' | 'ORB' | 'CANNON';

interface StyleProfile {
  readonly head: HeadKind;
  readonly torso: TorsoKind;
  readonly back: BackKind;
  readonly weapon: WeaponKind;
}

const STYLE_PROFILES: Record<HeroStyle, StyleProfile> = {
  ARMOUR: { head: 'HELM_VISOR', torso: 'ARMOUR', back: 'JETPACK', weapon: 'NONE' },
  HEAVY_ARMOUR: { head: 'HELM_VISOR', torso: 'ARMOUR', back: 'JETPACK', weapon: 'CANNON' },
  BLASTER: { head: 'HELM_VISOR', torso: 'TACTICAL', back: 'NONE', weapon: 'RIFLE' },
  WEAPON: { head: 'COWL_MASK', torso: 'TACTICAL', back: 'NONE', weapon: 'RIFLE' },
  SOLDIER: { head: 'COWL_MASK', torso: 'TACTICAL', back: 'JETPACK', weapon: 'RIFLE' },
  LIGHTNING: { head: 'COSMIC_CREST', torso: 'ARMOUR', back: 'CAPE', weapon: 'LANCE' },
  HEAVY: { head: 'BRUTE_BROW', torso: 'BRUTE', back: 'NONE', weapon: 'NONE' },
  BRUTE: { head: 'BRUTE_BROW', torso: 'BRUTE', back: 'NONE', weapon: 'NONE' },
  TREE: { head: 'BRUTE_BROW', torso: 'BRUTE', back: 'NONE', weapon: 'NONE' },
  MAGIC: { head: 'MAGE_HAIR', torso: 'MYSTIC', back: 'CAPE', weapon: 'ORB' },
  SORCERER: { head: 'MAGE_HAIR', torso: 'MYSTIC', back: 'CAPE', weapon: 'ORB' },
  HEX: { head: 'MAGE_HAIR', torso: 'MYSTIC', back: 'CAPE', weapon: 'ORB' },
  EMPATH: { head: 'MAGE_HAIR', torso: 'MYSTIC', back: 'NONE', weapon: 'ORB' },
  BLADE: { head: 'COWL_MASK', torso: 'TACTICAL', back: 'NONE', weapon: 'CLAW' },
  CLAW: { head: 'COWL_MASK', torso: 'AGILE', back: 'NONE', weapon: 'CLAW' },
  RIDER: { head: 'HELM_VISOR', torso: 'TACTICAL', back: 'NONE', weapon: 'CLAW' },
  SHIELD: { head: 'SHIELD_CREST', torso: 'ARMOUR', back: 'NONE', weapon: 'SHIELD' },
  WINGS: { head: 'COWL_MASK', torso: 'TACTICAL', back: 'WINGS', weapon: 'NONE' },
  STINGER: { head: 'HELM_VISOR', torso: 'AGILE', back: 'STINGER', weapon: 'NONE' },
  COSMIC: { head: 'COSMIC_CREST', torso: 'ARMOUR', back: 'CAPE', weapon: 'LANCE' },
  ARCHER: { head: 'MAGE_HAIR', torso: 'TACTICAL', back: 'NONE', weapon: 'RIFLE' },
  ACROBAT: { head: 'ACRO_LENS', torso: 'AGILE', back: 'NONE', weapon: 'NONE' },
  AGENT: { head: 'MAGE_HAIR', torso: 'TACTICAL', back: 'NONE', weapon: 'RIFLE' },
  SIZE_SHIFT: { head: 'HELM_VISOR', torso: 'AGILE', back: 'NONE', weapon: 'NONE' },
};

// Semua head grid berukuran 8x6
const HEAD_GRIDS: Record<HeadKind, SpriteGrid> = {
  HELM_VISOR: [
    '..OOOO..',
    '.OLLLLO.',
    '.OMAAAO.',
    '.OEEEEO.',
    '.ODMMDO.',
    '..OOOO..',
  ],
  COWL_MASK: [
    '.O....O.',
    '.OOLLOO.',
    '.OMMMMO.',
    '.OMEEMO.',
    '.ODSsDO.',
    '..OOOO..',
  ],
  MAGE_HAIR: [
    '.OCCCCO.',
    'OCCCCCC.',
    'OCSSSSO.',
    '.OSEESO.',
    '.ODSSDO.',
    '..OOOO..',
  ],
  SHIELD_CREST: [
    '..OAAO..',
    '.OLLLLo.'.replace('o', 'O'),
    '.OMMMMO.',
    '.OMEEMO.',
    '.OSSssO.',
    '..OOOO..',
  ],
  BRUTE_BROW: [
    '.OOOOOO.',
    'OLLLLLLO',
    'OMEMMEMO',
    'OMMMMMMO',
    'ODDDDDDO',
    '.OOOOOO.',
  ],
  COSMIC_CREST: [
    '..OCCO..',
    '.OAAAAO.',
    '.OLLLLO.',
    '.OMEEEO.',
    '.ODSSDO.',
    '..OOOO..',
  ],
  ACRO_LENS: [
    '..OOOO..',
    '.OLLLLo.'.replace('o', 'O'),
    '.OEEOEO.',
    '.OMMMMO.',
    '.ODDDDO.',
    '..OOOO..',
  ],
};

// Semua torso grid berukuran 10x7
const TORSO_GRIDS: Record<TorsoKind, SpriteGrid> = {
  ARMOUR: [
    '.OOOOOOOO.',
    'OALLLLLLAO',
    'OBMMEEMMBO',
    '.OMMMMMMO.',
    '.ODDDDDDO.',
    '.OABBBBBO.',
    '..OOOOOO..',
  ],
  MYSTIC: [
    '..OOOOOO..',
    '.OCLLLLCO.',
    '.OBMEEMBO.',
    '.OMMMMMMO.',
    '.OCAAAACO.',
    '.OBDDDDDO.',
    '..OOOOOO..',
  ],
  TACTICAL: [
    '..OOOOOO..',
    '.OLLLLLLO.',
    '.OBMEEMBO.',
    '.OMMMMMMO.',
    '.OABBBBBO.',
    '.ODDDDDDO.',
    '..OOOOOO..',
  ],
  AGILE: [
    '..OOOOOO..',
    '.OLLLLLLO.',
    '.OMAAAAMO.',
    '.OMMEEMMO.',
    '.ODDDDDDO.',
    '.OABBBBBO.',
    '..OOOOOO..',
  ],
  BRUTE: [
    'OOOOOOOOOO',
    'OLLLLLLLLO',
    'OMMMMMMMMO',
    'OMDMMMMDMO',
    'ODDDDDDDDO',
    'OBBBBBBBBO',
    '.OOOOOOOO.',
  ],
};

// Back attachment grids (ukuran 18x13, diletakkan di belakang torso)
const BACK_GRIDS: Record<BackKind, { readonly rest: SpriteGrid; readonly flared: SpriteGrid }> = {
  NONE: {
    rest: Array(13).fill('..................'),
    flared: Array(13).fill('..................'),
  },
  WINGS: {
    rest: [
      'OO..............OO',
      'OAO............OAO',
      'OBAO..........OABO',
      '.OBEO........OEBO.',
      '..OBMO......OMBO..',
      '..OOBMO....OMBOO..',
      '...OBB......BBO...',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
    ],
    flared: [
      'OOO............OOO',
      'OAAO..........OAAO',
      'OBEEO........OEEBO',
      'OBBMOO......OOMBBO',
      '.OBMMO......OMMBO.',
      '..OOBO......OBOO..',
      '...OO........OO...',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
    ],
  },
  STINGER: {
    rest: [
      '..OO..........OO..',
      '.OEEO........OEEO.',
      '.OEEEO......OEEEO.',
      '..OEO........OEO..',
      '...OO..OOOO..OO...',
      '.......OABO.......',
      '.......OABO.......',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
    ],
    flared: [
      '.OOO..........OOO.',
      'OEEEO........OEEEO',
      'OEECEO......OCEEEO',
      '.OEEO........OEEO.',
      '..OO...OOOO...OO..',
      '.......OEEO.......',
      '.......OABO.......',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
    ],
  },
  CAPE: {
    rest: [
      '..................',
      '...OOOOOOOOOOOO...',
      '...OCCCCCCCCCCO...',
      '..OBBBBBBBBBBBBO..',
      '..OBBAAAAAAAAABO..',
      '..OBBAAAAAAAAABO..',
      '.OBBAAAAAAAAAAABO.',
      '.OBBAAAAAAAAAAABO.',
      '.OBBBBBBBBBBBBBBO.',
      '..OOOOOOOOOOOOOO..',
      '..................',
      '..................',
      '..................',
    ],
    flared: [
      '..................',
      '..OOOOOOOOOOOOOO..',
      '.OCCCCCCCCCCCCCCO.',
      'OBBBBBBBBBBBBBBBBO',
      'OBBAAAAAAAAAAAAABO',
      'OBBAAAAAAAAAAAAABO',
      'OBBAAAAAAAAAAAAABO',
      '.OBBBBBBBBBBBBBBO.',
      '.OBCCCCCCCCCCCCBO.',
      '..OOOOOOOOOOOOOO..',
      '..................',
      '..................',
      '..................',
    ],
  },
  JETPACK: {
    rest: [
      '..................',
      '....OOOOOOOOOO....',
      '...OABBBBBBBBAO...',
      '...OAMMMMMMMMAO...',
      '...OEEEEEEEEEEO...',
      '....OOOOOOOOOO....',
      '....OEO....OEO....',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
      '..................',
    ],
    flared: [
      '..................',
      '....OOOOOOOOOO....',
      '...OABBBBBBBBAO...',
      '...OAMMMMMMMMAO...',
      '...OEEEEEEEEEEO...',
      '....OOOOOOOOOO....',
      '...OEEO....OEEO...',
      '....EE......EE....',
      '....E........E....',
      '..................',
      '..................',
      '..................',
      '..................',
    ],
  },
};

type LegPose =
  | 'STAND'
  | 'ALERT'
  | 'WALK_A'
  | 'WALK_B'
  | 'RUN_A'
  | 'RUN_B'
  | 'CROUCH'
  | 'JUMP'
  | 'HOVER_A'
  | 'HOVER_B'
  | 'FALLEN'
  | 'KNEEL';

// Semua leg grid berukuran 12x7
const LEG_GRIDS: Record<LegPose, SpriteGrid> = {
  STAND: [
    '..OO....OO..',
    '..ODO..ODO..',
    '..OMO..OMO..',
    '..ODO..ODO..',
    '..OBO..OBO..',
    '.OAAO..OAAO.',
    '.OOOO..OOOO.',
  ],
  ALERT: [
    '.OO......OO.',
    '.ODO....ODO.',
    '.OMO....OMO.',
    '.ODO....ODO.',
    '.OBO....OBO.',
    'OAAO....OAAO',
    'OOOO....OOOO',
  ],
  WALK_A: [
    '..OO...OO...',
    '.ODO....ODO.',
    '.OMO....OMO.',
    'OBAO.....ODO',
    'OOOO.....OBO',
    '........OAAO',
    '........OOOO',
  ],
  WALK_B: [
    '...OO...OO..',
    '.ODO....ODO.',
    '.OMO....OMO.',
    '.ODO.....OBO',
    '.OBO....OAAO',
    'OAAO....OOOO',
    'OOOO........',
  ],
  RUN_A: [
    'OO......OO..',
    'ODO......ODO',
    'OMO......OMO',
    'OBO.....OBAO',
    'OAAO....OOOO',
    'OOOO........',
    '............',
  ],
  RUN_B: [
    '..OO......OO',
    '.ODO.....ODO',
    '.OMO.....OMO',
    '.OBAO....OBO',
    '.OOOO...OAAO',
    '........OOOO',
    '............',
  ],
  CROUCH: [
    '.OOO....OOO.',
    'ODDD....DDDO',
    'OBBO....OBBO',
    'OAAO....OAAO',
    'OOOO....OOOO',
    '............',
    '............',
  ],
  JUMP: [
    '.OO......OO.',
    'ODO......ODO',
    'OBO......OBO',
    'OAAO....OAAO',
    'OOOO....OOOO',
    '............',
    '............',
  ],
  HOVER_A: [
    '...OO..OO...',
    '...ODO.ODO..',
    '...OMO.OMO..',
    '....OBOOBO..',
    '....OAAOAO..',
    '.....OOOO...',
    '............',
  ],
  HOVER_B: [
    '...OO..OO...',
    '...ODO.ODO..',
    '...OBO.OMO..',
    '....OAAOBO..',
    '....OOOOAO..',
    '........OO..',
    '............',
  ],
  FALLEN: [
    '............',
    '............',
    '............',
    'OOOOOOOOOO..',
    'ODMMBAAAABO.',
    '.OOOOOOOOOO.',
    '............',
  ],
  KNEEL: [
    '..OO....OO..',
    '..ODO..ODO..',
    '..OBO..OMBO.',
    '.OAAO..OAAO.',
    '.OOOO..OOOO.',
    '............',
    '............',
  ],
};

type ArmPose =
  | 'RELAXED'
  | 'READY'
  | 'SWING_A'
  | 'SWING_B'
  | 'GUARD'
  | 'PUNCH'
  | 'SLAM_UP'
  | 'SLAM_DOWN'
  | 'WIDE_SLASH'
  | 'AIM'
  | 'CAST_UP'
  | 'RAISE'
  | 'FALLEN';

// Arm layer berukuran 18x9 (menutup bahu & lengan kiri/kanan relatif hadap kanan)
const ARM_GRIDS: Record<ArmPose, SpriteGrid> = {
  RELAXED: [
    '..OO..........OO..',
    '.ODO..........ODO.',
    '.OMO..........OMO.',
    '.OBO..........OBO.',
    '.OAO..........OAO.',
    '..OO..........OO..',
    '..................',
    '..................',
    '..................',
  ],
  READY: [
    '..OO..........OO..',
    '.ODO..........ODO.',
    '.OMO...........OMO',
    '.OBO..........OBAO',
    '.OAO..........OOOO',
    '..OO..............',
    '..................',
    '..................',
    '..................',
  ],
  SWING_A: [
    '..OO..........OO..',
    '.ODO..........ODO.',
    '.OMO..........OMO.',
    '.OBO...........OAO',
    '..OO............OO',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  SWING_B: [
    '..OO..........OO..',
    '.ODO..........ODO.',
    'OMO...........OMO.',
    'OAO...........OBO.',
    'OO............OAO.',
    '...............OO.',
    '..................',
    '..................',
    '..................',
  ],
  GUARD: [
    '..OO.......OOOO...',
    '.ODO......OAAAAO..',
    '.OMO......OABBAO..',
    '.OBO......OEEEEO..',
    '..OO.......OOOO...',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  PUNCH: [
    '..OO..........OOOO',
    '.ODO..........OMMA',
    '.OMO..........OEEE',
    '.OBO..........OOOO',
    '..OO..............',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  SLAM_UP: [
    '..OO..........OO..',
    '.OAO..........OAO.',
    '.OMO..........OMO.',
    '.ODO..........ODO.',
    '..OO..........OO..',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  SLAM_DOWN: [
    '..OO..............',
    '.ODO..........OO..',
    '.OMO..........ODO.',
    '.OBO..........OMO.',
    '..OO..........OAO.',
    '..............OEEO',
    '...............EE.',
    '..................',
    '..................',
  ],
  WIDE_SLASH: [
    'OOOO..........OOOO',
    'EEEO..........OEEE',
    '.OMO..........OMO.',
    '.ODO..........ODO.',
    '..OO..........OO..',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  AIM: [
    '..OO..............',
    '.ODO..........OOOO',
    '.OMO.........OAAEE',
    '.OBO..........OOOO',
    '..OO..............',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  CAST_UP: [
    '.OEEO........OEEO.',
    '.OAAO........OAAO.',
    '..OMO........OMO..',
    '..ODO........ODO..',
    '...OO........OO...',
    '..................',
    '..................',
    '..................',
    '..................',
  ],
  RAISE: [
    '..............OEEO',
    '..OO..........OAAO',
    '.ODO..........OMO.',
    '.OMO..........ODO.',
    '.OBO...........OO.',
    '..OO..............',
    '..................',
    '..................',
    '..................',
  ],
  FALLEN: [
    '..................',
    '..................',
    '..................',
    '..................',
    '.OOOO........OOOO.',
    '.OMAO........OAMO.',
    '.OOOO........OOOO.',
    '..................',
    '..................',
  ],
};

// Weapon / emblem overlay grids (6x8, diletakkan di tangan depan)
const WEAPON_GRIDS: Record<WeaponKind, SpriteGrid> = {
  NONE: Array(8).fill('......'),
  SHIELD: [
    '.OOOO.',
    'OACCC0'.replace('0', 'O'),
    'OABBAO',
    'OAEBAO',
    'OABBAO',
    '.OAAO.',
    '..OO..',
    '......',
  ],
  CLAW: [
    '......',
    '......',
    '...EEE',
    '..OEEE',
    '...EEE',
    '......',
    '......',
    '......',
  ],
  LANCE: [
    '..EE..',
    '..EA..',
    '..AA..',
    '..AA..',
    '..BA..',
    '..BA..',
    '..OO..',
    '......',
  ],
  RIFLE: [
    '......',
    '......',
    'OOOOOO',
    'OBBAAE',
    '.OO...',
    '......',
    '......',
    '......',
  ],
  ORB: [
    '..EE..',
    '.ECEE.',
    '.EEEE.',
    '..EE..',
    '......',
    '......',
    '......',
    '......',
  ],
  CANNON: [
    'OOOO..',
    'OAAEE.',
    'OBBB..',
    'OOOO..',
    '......',
    '......',
    '......',
    '......',
  ],
};

// ============================================================================
// TABEL POSE 20 GERAKAN (SUMBER KEBENARAN TUNGGAL)
// ============================================================================

export interface PoseFrame {
  readonly legs: LegPose;
  readonly arms: ArmPose;
  readonly bodyDy: number;
  readonly leanX: number;
  readonly flareBack: boolean;
  readonly flipSpin: boolean;
  readonly spark: boolean;
}

export interface PoseSpec {
  readonly state: HeroAnimState;
  readonly slotWeight: number;
  readonly frameRate: number;
  readonly frames: readonly PoseFrame[];
}

export const POSE_TABLE: Record<HeroAnimState, PoseSpec> = {
  IDLE: {
    state: HeroAnimState.IDLE,
    slotWeight: 1,
    frameRate: 2.2,
    frames: [
      { legs: 'STAND', arms: 'RELAXED', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'STAND', arms: 'RELAXED', bodyDy: 1, leanX: 0, flareBack: false, flipSpin: false, spark: false },
    ],
  },
  IDLE_ALERT: {
    state: HeroAnimState.IDLE_ALERT,
    slotWeight: 1,
    frameRate: 3.6,
    frames: [
      { legs: 'ALERT', arms: 'READY', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'ALERT', arms: 'READY', bodyDy: -1, leanX: 1, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  WALK: {
    state: HeroAnimState.WALK,
    slotWeight: 1,
    frameRate: 5.0,
    frames: [
      { legs: 'WALK_A', arms: 'SWING_A', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'STAND', arms: 'RELAXED', bodyDy: -1, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'WALK_B', arms: 'SWING_B', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'STAND', arms: 'RELAXED', bodyDy: -1, leanX: 0, flareBack: false, flipSpin: false, spark: false },
    ],
  },
  RUN: {
    state: HeroAnimState.RUN,
    slotWeight: 1,
    frameRate: 8.5,
    frames: [
      { legs: 'RUN_A', arms: 'SWING_A', bodyDy: 0, leanX: 1, flareBack: true, flipSpin: false, spark: false },
      { legs: 'JUMP', arms: 'SWING_B', bodyDy: -1, leanX: 1, flareBack: true, flipSpin: false, spark: false },
      { legs: 'RUN_B', arms: 'SWING_B', bodyDy: 0, leanX: 1, flareBack: true, flipSpin: false, spark: false },
    ],
  },
  DASH: {
    state: HeroAnimState.DASH,
    slotWeight: 1,
    frameRate: 9.0,
    frames: [
      { legs: 'RUN_A', arms: 'SWING_B', bodyDy: 1, leanX: 2, flareBack: true, flipSpin: false, spark: true },
      { legs: 'RUN_B', arms: 'AIM', bodyDy: 1, leanX: 2, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  JUMP: {
    state: HeroAnimState.JUMP,
    slotWeight: 1,
    frameRate: 4.5,
    frames: [
      { legs: 'CROUCH', arms: 'SWING_B', bodyDy: 1, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'JUMP', arms: 'RAISE', bodyDy: -3, leanX: 0, flareBack: true, flipSpin: false, spark: false },
      { legs: 'HOVER_A', arms: 'CAST_UP', bodyDy: -4, leanX: 0, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  LAND: {
    state: HeroAnimState.LAND,
    slotWeight: 1,
    frameRate: 4.0,
    frames: [
      { legs: 'CROUCH', arms: 'WIDE_SLASH', bodyDy: 2, leanX: 0, flareBack: false, flipSpin: false, spark: true },
      { legs: 'ALERT', arms: 'READY', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
    ],
  },
  CROUCH: {
    state: HeroAnimState.CROUCH,
    slotWeight: 1,
    frameRate: 2.5,
    frames: [
      { legs: 'CROUCH', arms: 'GUARD', bodyDy: 3, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'CROUCH', arms: 'READY', bodyDy: 3, leanX: 1, flareBack: false, flipSpin: false, spark: false },
    ],
  },
  GUARD: {
    state: HeroAnimState.GUARD,
    slotWeight: 1,
    frameRate: 3.0,
    frames: [
      { legs: 'ALERT', arms: 'GUARD', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: true },
      { legs: 'ALERT', arms: 'GUARD', bodyDy: 1, leanX: -1, flareBack: false, flipSpin: false, spark: true },
    ],
  },
  DODGE: {
    state: HeroAnimState.DODGE,
    slotWeight: 1,
    frameRate: 6.0,
    frames: [
      { legs: 'ALERT', arms: 'READY', bodyDy: 0, leanX: -2, flareBack: true, flipSpin: false, spark: false },
      { legs: 'CROUCH', arms: 'SWING_B', bodyDy: 1, leanX: -1, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  ATTACK_LIGHT: {
    state: HeroAnimState.ATTACK_LIGHT,
    slotWeight: 1,
    frameRate: 6.5,
    frames: [
      { legs: 'ALERT', arms: 'READY', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'RUN_A', arms: 'PUNCH', bodyDy: 0, leanX: 1, flareBack: true, flipSpin: false, spark: true },
      { legs: 'ALERT', arms: 'READY', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
    ],
  },
  ATTACK_HEAVY: {
    state: HeroAnimState.ATTACK_HEAVY,
    slotWeight: 1,
    frameRate: 5.5,
    frames: [
      { legs: 'ALERT', arms: 'SLAM_UP', bodyDy: -1, leanX: -1, flareBack: true, flipSpin: false, spark: true },
      { legs: 'CROUCH', arms: 'SLAM_DOWN', bodyDy: 2, leanX: 1, flareBack: true, flipSpin: false, spark: true },
      { legs: 'ALERT', arms: 'SLAM_DOWN', bodyDy: 1, leanX: 1, flareBack: false, flipSpin: false, spark: true },
    ],
  },
  ATTACK_SPIN: {
    state: HeroAnimState.ATTACK_SPIN,
    slotWeight: 1,
    frameRate: 10.0,
    frames: [
      { legs: 'ALERT', arms: 'WIDE_SLASH', bodyDy: -1, leanX: 0, flareBack: true, flipSpin: false, spark: true },
      { legs: 'JUMP', arms: 'WIDE_SLASH', bodyDy: -2, leanX: 0, flareBack: true, flipSpin: true, spark: true },
      { legs: 'ALERT', arms: 'WIDE_SLASH', bodyDy: -1, leanX: 0, flareBack: true, flipSpin: false, spark: true },
      { legs: 'HOVER_B', arms: 'WIDE_SLASH', bodyDy: -2, leanX: 0, flareBack: true, flipSpin: true, spark: true },
    ],
  },
  RANGED: {
    state: HeroAnimState.RANGED,
    slotWeight: 1,
    frameRate: 5.5,
    frames: [
      { legs: 'ALERT', arms: 'AIM', bodyDy: 0, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'ALERT', arms: 'AIM', bodyDy: 0, leanX: -1, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  CAST: {
    state: HeroAnimState.CAST,
    slotWeight: 1,
    frameRate: 5.0,
    frames: [
      { legs: 'STAND', arms: 'CAST_UP', bodyDy: 0, leanX: 0, flareBack: true, flipSpin: false, spark: true },
      { legs: 'STAND', arms: 'CAST_UP', bodyDy: -1, leanX: 0, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  POWER_UP: {
    state: HeroAnimState.POWER_UP,
    slotWeight: 1,
    frameRate: 6.0,
    frames: [
      { legs: 'ALERT', arms: 'CAST_UP', bodyDy: -1, leanX: 0, flareBack: true, flipSpin: false, spark: true },
      { legs: 'HOVER_A', arms: 'RAISE', bodyDy: -2, leanX: 0, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  AERIAL: {
    state: HeroAnimState.AERIAL,
    slotWeight: 1,
    frameRate: 4.5,
    frames: [
      { legs: 'HOVER_A', arms: 'READY', bodyDy: -1, leanX: 1, flareBack: true, flipSpin: false, spark: true },
      { legs: 'HOVER_B', arms: 'SWING_A', bodyDy: -2, leanX: 1, flareBack: true, flipSpin: false, spark: true },
    ],
  },
  VICTORY: {
    state: HeroAnimState.VICTORY,
    slotWeight: 1,
    frameRate: 3.0,
    frames: [
      { legs: 'STAND', arms: 'RAISE', bodyDy: 0, leanX: 0, flareBack: true, flipSpin: false, spark: true },
      { legs: 'STAND', arms: 'RAISE', bodyDy: -1, leanX: 0, flareBack: true, flipSpin: false, spark: false },
    ],
  },
  KNOCKDOWN: {
    state: HeroAnimState.KNOCKDOWN,
    slotWeight: 1,
    frameRate: 3.0,
    frames: [
      { legs: 'FALLEN', arms: 'FALLEN', bodyDy: 5, leanX: -1, flareBack: false, flipSpin: false, spark: false },
      { legs: 'FALLEN', arms: 'FALLEN', bodyDy: 5, leanX: 0, flareBack: false, flipSpin: false, spark: false },
    ],
  },
  GETUP: {
    state: HeroAnimState.GETUP,
    slotWeight: 1,
    frameRate: 3.5,
    frames: [
      { legs: 'KNEEL', arms: 'FALLEN', bodyDy: 3, leanX: 0, flareBack: false, flipSpin: false, spark: false },
      { legs: 'KNEEL', arms: 'READY', bodyDy: 2, leanX: 1, flareBack: false, flipSpin: false, spark: false },
    ],
  },
};

// ============================================================================
// VALIDASI GRID & INFRASTRUKTUR SAAT STARTUP
// ============================================================================

export interface SpriteValidationIssue {
  readonly component: string;
  readonly reason: string;
}

function validateNamedGrid(
  component: string,
  grid: SpriteGrid,
  expectedWidth: number,
  expectedHeight: number,
  issues: SpriteValidationIssue[],
): void {
  if (grid.length !== expectedHeight) {
    issues.push({ component, reason: `tinggi grid ${grid.length}, harus ${expectedHeight}` });
    return;
  }
  grid.forEach((row, r) => {
    if (row.length !== expectedWidth) {
      issues.push({
        component: `${component}[row ${r}]`,
        reason: `lebar baris ${row.length}, harus ${expectedWidth}`,
      });
    }
    for (let c = 0; c < row.length; c++) {
      const ch = row[c];
      if (!ALLOWED_CHAR_SET.has(ch)) {
        issues.push({
          component: `${component}[${r},${c}]`,
          reason: `karakter peran '${ch}' tidak valid (diizinkan: ${ALLOWED_ROLE_CHARS})`,
        });
      }
    }
  });
}

export function validateSpriteInfrastructure(): SpriteValidationIssue[] {
  const issues: SpriteValidationIssue[] = [];

  if (ALL_ANIM_STATES.length !== 20) {
    issues.push({
      component: 'HeroAnimState',
      reason: `jumlah gerakan ${ALL_ANIM_STATES.length}, wajib tepat 20`,
    });
  }

  for (const state of ALL_ANIM_STATES) {
    const pose = POSE_TABLE[state];
    if (!pose || pose.frames.length === 0) {
      issues.push({ component: `POSE_TABLE.${state}`, reason: 'pose atau frame kosong' });
    }
  }

  for (const style of ALL_HERO_STYLES) {
    const prof = STYLE_PROFILES[style];
    if (!prof) {
      issues.push({ component: `STYLE_PROFILES.${style}`, reason: 'profil style belum didefinisikan' });
    }
  }

  (Object.entries(HEAD_GRIDS) as [HeadKind, SpriteGrid][]).forEach(([k, g]) =>
    validateNamedGrid(`HEAD_GRIDS.${k}`, g, 8, 6, issues),
  );
  (Object.entries(TORSO_GRIDS) as [TorsoKind, SpriteGrid][]).forEach(([k, g]) =>
    validateNamedGrid(`TORSO_GRIDS.${k}`, g, 10, 7, issues),
  );
  (Object.entries(BACK_GRIDS) as [BackKind, { rest: SpriteGrid; flared: SpriteGrid }][]).forEach(([k, g]) => {
    validateNamedGrid(`BACK_GRIDS.${k}.rest`, g.rest, 18, 13, issues);
    validateNamedGrid(`BACK_GRIDS.${k}.flared`, g.flared, 18, 13, issues);
  });
  (Object.entries(LEG_GRIDS) as [LegPose, SpriteGrid][]).forEach(([k, g]) =>
    validateNamedGrid(`LEG_GRIDS.${k}`, g, 12, 7, issues),
  );
  (Object.entries(ARM_GRIDS) as [ArmPose, SpriteGrid][]).forEach(([k, g]) =>
    validateNamedGrid(`ARM_GRIDS.${k}`, g, 18, 9, issues),
  );
  (Object.entries(WEAPON_GRIDS) as [WeaponKind, SpriteGrid][]).forEach(([k, g]) =>
    validateNamedGrid(`WEAPON_GRIDS.${k}`, g, 6, 8, issues),
  );

  return issues;
}

// ============================================================================
// SCHEDULER ACAK DETERMINISTIK BERBASIS hash(indeks, slot)
// ============================================================================

export function spriteHash(a: number, b: number): number {
  let h = (Math.imul(a | 0, 0x27d4eb2d) ^ ((b | 0) + (0x9e3779b9 | 0))) | 0;
  h = Math.imul(h ^ (h >>> 15), 0x2c1b3c6d);
  h = Math.imul(h ^ (h >>> 12), 0x297a2d39);
  h = h ^ (h >>> 15);
  return h & 0x7fffffff;
}

export const MOVE_SLOT_SECONDS = 1.45;

export function randomMoveFor(index: number, style: HeroStyle, timeSeconds: number): ActiveMove {
  const styleOrdinal = ALL_HERO_STYLES.indexOf(style);
  const slot = Math.floor(timeSeconds / MOVE_SLOT_SECONDS);
  const localTime = Math.max(0, timeSeconds - slot * MOVE_SLOT_SECONDS);
  const h = spriteHash(index * 41 + Math.max(0, styleOrdinal) * 17, slot);
  const picked = ALL_ANIM_STATES[h % ALL_ANIM_STATES.length];
  return { state: picked, localTime };
}

export function poseFor(state: HeroAnimState): PoseSpec {
  return POSE_TABLE[state];
}

export function frameIndexFor(pose: PoseSpec, localTime: number): number {
  if (pose.frames.length <= 1) return 0;
  const idx = Math.floor(Math.max(0, localTime) * pose.frameRate);
  return idx % pose.frames.length;
}

// ============================================================================
// RENDERER DRAW SPRITE HERO
// Merakit grid huruf peran ke buffer 18x21 sel lalu menggambarnya ke Canvas 2D
// dengan snapping piksel bulat (tanpa image smoothing, tanpa PNG).
// ============================================================================

const SPRITE_W = 18;
const SPRITE_H = 21;

function blitGrid(
  buffer: string[][],
  grid: SpriteGrid,
  destX: number,
  destY: number,
): void {
  for (let r = 0; r < grid.length; r++) {
    const ty = destY + r;
    if (ty < 0 || ty >= SPRITE_H) continue;
    const row = grid[r];
    for (let c = 0; c < row.length; c++) {
      const ch = row[c];
      if (ch === '.') continue;
      const tx = destX + c;
      if (tx < 0 || tx >= SPRITE_W) continue;
      buffer[ty][tx] = ch;
    }
  }
}

export function composeHeroMatrix(hero: HeroSpec, move: ActiveMove): string[][] {
  const profile = STYLE_PROFILES[hero.style];
  const pose = poseFor(move.state);
  const frameIdx = frameIndexFor(pose, move.localTime);
  const frame = pose.frames[frameIdx];

  const buffer: string[][] = Array.from({ length: SPRITE_H }, () =>
    Array<string>(SPRITE_W).fill('.'),
  );

  const bx = frame.leanX;
  const by = frame.bodyDy;

  // 1. Lapisan belakang (sayap / jubah / jetpack)
  const backVariant = frame.flareBack ? BACK_GRIDS[profile.back].flared : BACK_GRIDS[profile.back].rest;
  blitGrid(buffer, backVariant, Math.round(bx * 0.5), 3 + by);

  // 2. Lapisan kaki (tertanam di bagian bawah matriks baris 14..20 kecuali terjatuh)
  const legY = frame.legs === 'FALLEN' ? 14 : 14 + Math.max(0, Math.min(2, by));
  blitGrid(buffer, LEG_GRIDS[frame.legs], 3, legY);

  // 3. Lapisan torso
  blitGrid(buffer, TORSO_GRIDS[profile.torso], 4 + bx, 7 + by);

  // 4. Lapisan kepala
  blitGrid(buffer, HEAD_GRIDS[profile.head], 5 + bx, 1 + by);

  // 5. Lapisan lengan
  blitGrid(buffer, ARM_GRIDS[frame.arms], bx, 7 + by);

  // 6. Lapisan senjata / perisai di tangan depan (kanan dalam koordinat lokal)
  if (profile.weapon !== 'NONE' && frame.arms !== 'FALLEN') {
    const wx = frame.arms === 'GUARD' ? 11 + bx : 12 + bx;
    const wy = frame.arms === 'RAISE' || frame.arms === 'CAST_UP' ? 2 + by : 7 + by;
    blitGrid(buffer, WEAPON_GRIDS[profile.weapon], wx, wy);
  }

  // 7. Percikan energi peran 'E' saat serangan/aura aktif
  if (frame.spark) {
    const sparkX = frame.arms === 'PUNCH' || frame.arms === 'AIM' ? 16 : 15;
    const sparkY = frame.arms === 'RAISE' || frame.arms === 'CAST_UP' ? 1 : 9 + by;
    if (sparkY >= 0 && sparkY < SPRITE_H && sparkX >= 0 && sparkX < SPRITE_W) {
      buffer[sparkY][sparkX] = 'E';
    }
    if (sparkY + 1 >= 0 && sparkY + 1 < SPRITE_H && sparkX - 1 >= 0 && sparkX - 1 < SPRITE_W) {
      if (buffer[sparkY + 1][sparkX - 1] === '.') {
        buffer[sparkY + 1][sparkX - 1] = 'E';
      }
    }
  }

  return buffer;
}

export function drawSpriteHero(
  ctx: CanvasRenderingContext2D,
  hero: HeroSpec,
  x: number,
  y: number,
  move: ActiveMove,
  facingRight: boolean,
  alpha: number,
  backingScale: number,
): void {
  if (alpha <= 0.01) return;

  const palette = buildRolePalette(hero);
  const pose = poseFor(move.state);
  const frame = pose.frames[frameIndexFor(pose, move.localTime)];
  const matrix = composeHeroMatrix(hero, move);

  const effectiveFacing = frame.flipSpin ? !facingRight : facingRight;
  const cell = hero.scale;
  const spriteWidthLogical = SPRITE_W * cell;
  const spriteHeightLogical = SPRITE_H * cell;
  const leftLogical = x - spriteWidthLogical * 0.5;
  const topLogical = y - spriteHeightLogical;

  const prevAlpha = ctx.globalAlpha;
  ctx.globalAlpha = Math.max(0, Math.min(1, alpha));

  for (let row = 0; row < SPRITE_H; row++) {
    const line = matrix[row];
    const py0 = Math.floor((topLogical + row * cell) * backingScale);
    const py1 = Math.floor((topLogical + (row + 1) * cell) * backingScale);
    const ph = Math.max(1, py1 - py0);

    for (let col = 0; col < SPRITE_W; col++) {
      const ch = line[col];
      if (ch === '.') continue;
      const drawCol = effectiveFacing ? col : SPRITE_W - 1 - col;
      const px0 = Math.floor((leftLogical + drawCol * cell) * backingScale);
      const px1 = Math.floor((leftLogical + (drawCol + 1) * cell) * backingScale);
      const pw = Math.max(1, px1 - px0);

      ctx.fillStyle = palette[ch as keyof RolePalette];
      ctx.fillRect(px0, py0, pw, ph);
    }
  }

  ctx.globalAlpha = prevAlpha;
}
