/* SPDX-License-Identifier: Apache-2.0 */

import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import {
  ALL_ANIM_STATES,
  ALL_HERO_STYLES,
  HeroAnimState,
  HeroStyle,
  POSE_TABLE,
  randomMoveFor,
  shadeHex,
  validateSpriteInfrastructure,
} from '../src/pixelSpriteParts.ts';
import {
  ASSEMBLE_ROSTER,
  getFormationFrameSnapshot,
  GROUND_ONLY_STATES,
  rosterMoveFor,
  runStartupGate,
  selectReloadUltimate,
  Tier,
  UltKind,
  ultHeroAnimState,
  ultKindForStyle,
  verifyRosterLayout,
  verifyUltimateCoverage,
} from '../src/assembleRoster.ts';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

test('palette ramp shading matches outline ×0.34, dark ×0.62, light ×1.26', () => {
  assert.equal(shadeHex('#646464', 0.34), '#222222');
  assert.equal(shadeHex('#646464', 0.62), '#3e3e3e');
  assert.equal(shadeHex('#646464', 1.26), '#7e7e7e');
});

test('sprite grid & 20-move pose validation passes cleanly', () => {
  assert.equal(ALL_ANIM_STATES.length, 20);
  assert.equal(Object.keys(POSE_TABLE).length, 20);
  const issues = validateSpriteInfrastructure();
  assert.deepEqual(issues, []);
});

test('AssembleRoster preserves exact 13 figures, tiers (4 AIR, 5 BACK, 4 FRONT), positions, and layout gate', () => {
  assert.equal(ASSEMBLE_ROSTER.length, 13);
  assert.equal(ASSEMBLE_ROSTER.filter((s) => s.tier === Tier.AIR).length, 4);
  assert.equal(ASSEMBLE_ROSTER.filter((s) => s.tier === Tier.BACK).length, 5);
  assert.equal(ASSEMBLE_ROSTER.filter((s) => s.tier === Tier.FRONT).length, 4);

  const expectedSummary = [
    ['Gale Runner', HeroStyle.WINGS, 0.95, 44, 150, Tier.AIR, true],
    ['Sigil', HeroStyle.MAGIC, 1.05, 92, 142, Tier.AIR, true],
    ['Lumen Weaver', HeroStyle.ACROBAT, 0.88, 128, 158, Tier.AIR, false],
    ['Hornet', HeroStyle.STINGER, 0.82, 160, 150, Tier.AIR, false],
    ['Bulwark', HeroStyle.HEAVY_ARMOUR, 1.14, 22, 212, Tier.BACK, true],
    ['Ember Hex', HeroStyle.HEX, 0.96, 52, 212, Tier.BACK, true],
    ['Nightshade', HeroStyle.AGENT, 0.94, 80, 212, Tier.BACK, true],
    ['Onyx Fang', HeroStyle.CLAW, 0.98, 134, 212, Tier.BACK, false],
    ['Iron Warden', HeroStyle.SOLDIER, 1.0, 162, 212, Tier.BACK, false],
    ['Bastion Vale', HeroStyle.SHIELD, 1.02, 40, 240, Tier.FRONT, true],
    ['Forge Kestrel', HeroStyle.ARMOUR, 1.0, 72, 240, Tier.FRONT, true],
    ['Granite', HeroStyle.HEAVY, 1.38, 106, 242, Tier.FRONT, false],
    ['Solar Lance', HeroStyle.COSMIC, 1.0, 142, 240, Tier.FRONT, false],
  ];

  ASSEMBLE_ROSTER.forEach((slot, i) => {
    assert.deepEqual(
      [
        slot.hero.name,
        slot.hero.style,
        slot.hero.scale,
        slot.x,
        slot.y,
        slot.tier,
        slot.facingRight,
      ],
      expectedSummary[i],
    );
  });

  assert.deepEqual(verifyRosterLayout(), []);
  assert.deepEqual(verifyUltimateCoverage(4000), []);
  assert.equal(runStartupGate().ok, true);
});

test('AIR tier NEVER receives WALK/RUN/DASH/CROUCH/KNOCKDOWN/GETUP/LAND/JUMP', () => {
  const forbidden = new Set([
    HeroAnimState.WALK,
    HeroAnimState.RUN,
    HeroAnimState.DASH,
    HeroAnimState.CROUCH,
    HeroAnimState.KNOCKDOWN,
    HeroAnimState.GETUP,
    HeroAnimState.LAND,
    HeroAnimState.JUMP,
  ]);

  assert.equal(GROUND_ONLY_STATES.size, 8);
  for (const s of forbidden) {
    assert.equal(GROUND_ONLY_STATES.has(s), true);
  }

  for (let i = 0; i < ASSEMBLE_ROSTER.length; i++) {
    const slot = ASSEMBLE_ROSTER[i];
    if (slot.tier !== Tier.AIR) continue;
    for (let step = 0; step <= 2000; step++) {
      const t = step * 0.1;
      const move = rosterMoveFor(i, slot, t);
      assert.equal(
        forbidden.has(move.state),
        false,
        `AIR hero ${slot.hero.name} received forbidden move ${move.state} at t=${t}`,
      );
    }
  }
});

test('randomMoveFor is deterministic and covers all 20 HeroAnimStates across ground slots', () => {
  const seen = new Set();
  for (let i = 0; i < ASSEMBLE_ROSTER.length; i++) {
    const slot = ASSEMBLE_ROSTER[i];
    for (let slotIdx = 0; slotIdx < 160; slotIdx++) {
      const t = slotIdx * 1.45 + 0.2;
      const a = randomMoveFor(i, slot.hero.style, t);
      const b = randomMoveFor(i, slot.hero.style, t);
      assert.deepEqual(a, b);
      seen.add(a.state);
    }
  }
  assert.equal(seen.size, 20, `Expected 20 moves covered, got ${seen.size}`);
});

test('all 8 UltKinds are reachable and Math.random appears only inside selectReloadUltimate', () => {
  const ultKinds = new Set(ALL_HERO_STYLES.map((s) => ultKindForStyle(s)));
  assert.deepEqual(ultKinds, new Set(Object.values(UltKind)));
  for (const k of Object.values(UltKind)) {
    assert.ok(POSE_TABLE[ultHeroAnimState(k)]);
  }

  // Pressing Reload 5 times calls Math.random once per press and yields valid varied indices
  const picks = [];
  for (let i = 0; i < 5; i++) {
    const pick = selectReloadUltimate();
    assert.ok(pick.slotIndex >= 0 && pick.slotIndex < ASSEMBLE_ROSTER.length);
    picks.push(pick.slotIndex);
    const snap = getFormationFrameSnapshot(2.5, pick);
    assert.equal(snap.ultActive, true);
    assert.equal(snap.heroStates[pick.slotIndex].isUltActive, true);
  }
  assert.ok(new Set(picks).size >= 2, `5 reloads should produce varied picks, got ${picks}`);

  const stripComments = (src: string) =>
    src.replace(/\/\*[\s\S]*?\*\//g, '').replace(/\/\/.*$/gm, '');

  const partsSource = stripComments(
    fs.readFileSync(path.join(__dirname, '../src/pixelSpriteParts.ts'), 'utf8'),
  );
  const rosterSource = stripComments(
    fs.readFileSync(path.join(__dirname, '../src/assembleRoster.ts'), 'utf8'),
  );
  const mainSource = stripComments(
    fs.readFileSync(path.join(__dirname, '../src/main.ts'), 'utf8'),
  );

  assert.equal((partsSource.match(/Math\.random\s*\(/g) || []).length, 0);
  assert.equal((mainSource.match(/Math\.random\s*\(/g) || []).length, 0);
  assert.equal((rosterSource.match(/Math\.random\s*\(/g) || []).length, 1);
  assert.match(rosterSource, /function selectReloadUltimate[\s\S]{0,200}Math\.random\s*\(/);
});

test('bundled AssemblePreview.html contains valid JS syntax and drawAssembleFormation renders cleanly across all 8 UltKinds', async () => {
  const { drawAssembleFormation } = await import('../src/assembleRoster.ts');
  let fillRectCalls = 0;
  let arcCalls = 0;
  let strokeCalls = 0;

  const mockCtx = {
    imageSmoothingEnabled: true,
    globalAlpha: 1,
    globalCompositeOperation: 'source-over',
    fillStyle: '#000',
    strokeStyle: '#000',
    lineWidth: 1,
    save() {},
    restore() {},
    beginPath() {},
    moveTo() {},
    lineTo() {},
    arc() { arcCalls++; },
    fill() {},
    stroke() { strokeCalls++; },
    fillRect() { fillRectCalls++; },
  };

  // Uji render seluruh 8 jenis ultimate (via slot indeks representatif)
  const sampleUltSlots = [0, 1, 2, 4, 5, 8, 9, 11];
  for (const slotIndex of sampleUltSlots) {
    const info = drawAssembleFormation(mockCtx, 2.5, { slotIndex });
    assert.equal(info.ultActive, true);
    assert.equal(info.heroStates.length, 13);
  }
  assert.ok(fillRectCalls > 5000);
  assert.ok(arcCalls > 0);
  assert.ok(strokeCalls > 0);

  const html = fs.readFileSync(path.join(__dirname, '../../AssemblePreview.html'), 'utf8');
  const match = html.match(/<script>([\s\S]*?)<\/script>/);
  assert.ok(match, 'Bundled <script> tag must exist in AssemblePreview.html');
  // Validasi sintaksis JS hasil bundle tanpa mengeksekusi DOM
  assert.doesNotThrow(() => new Function(match[1]));
});
