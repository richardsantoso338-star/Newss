/* SPDX-License-Identifier: Apache-2.0 */

import {
  BACKING_SCALE,
  drawAssembleFormation,
  LOGICAL_HEIGHT,
  LOGICAL_WIDTH,
  runStartupGate,
  selectReloadUltimate,
} from './assembleRoster.ts';
import type {
  FormationFrameInfo,
  ReloadUltimate,
} from './assembleRoster.ts';

function boot(): void {
  const errorBox = document.getElementById('startup-error-panel') as HTMLElement | null;
  const appShell = document.getElementById('app-shell') as HTMLElement | null;
  const canvas = document.getElementById('assemble-canvas') as HTMLCanvasElement | null;

  const gate = runStartupGate();
  if (!gate.ok) {
    const lines: string[] = [];
    for (const issue of gate.spriteIssues) {
      lines.push(`[SPRITE] ${issue.component}: ${issue.reason}`);
    }
    for (const issue of gate.layoutProblems) {
      lines.push(`[LAYOUT] ${issue.slot}: ${issue.reason}`);
    }
    for (const issue of gate.coverageProblems) {
      lines.push(`[COVERAGE] ${issue.slot}: ${issue.reason}`);
    }

    if (errorBox) {
      errorBox.hidden = false;
      errorBox.textContent =
        'VALIDASI STARTUP GAGAL — EKSEKUSI DIHENTIKAN:\n\n' + lines.join('\n');
    }
    if (appShell) {
      appShell.hidden = true;
    }
    return;
  }

  if (!canvas) {
    if (errorBox) {
      errorBox.hidden = false;
      errorBox.textContent = 'Canvas #assemble-canvas tidak ditemukan.';
    }
    return;
  }

  canvas.width = LOGICAL_WIDTH * BACKING_SCALE;
  canvas.height = LOGICAL_HEIGHT * BACKING_SCALE;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    if (errorBox) {
      errorBox.hidden = false;
      errorBox.textContent = 'Canvas 2D context tidak tersedia.';
    }
    return;
  }

  // Satu-satunya pemilihan acak saat halaman dimuat
  let currentUltimate: ReloadUltimate = selectReloadUltimate();
  let sceneTime = 0;
  let speed = 1;
  let paused = false;

  const ultHeroEl = document.getElementById('debug-ult-hero')!;
  const ultKindEl = document.getElementById('debug-ult-kind')!;
  const ultPhaseEl = document.getElementById('debug-ult-phase')!;
  const timeEl = document.getElementById('debug-time')!;
  const fpsEl = document.getElementById('debug-fps')!;
  const rosterBodyEl = document.getElementById('debug-roster-body')!;
  const reloadBtn = document.getElementById('btn-reload') as HTMLButtonElement;
  const pauseBtn = document.getElementById('btn-pause') as HTMLButtonElement;
  const speedBtns = Array.from(
    document.querySelectorAll<HTMLButtonElement>('[data-speed]'),
  );

  function renderDebugPanel(info: FormationFrameInfo, fpsValue: number): void {
    ultHeroEl.textContent = `${info.ultHeroName} (${info.ultStyle})`;
    ultKindEl.textContent = info.ultKind;

    if (sceneTime < 1.15) {
      ultPhaseEl.textContent = 'ENTRY / CHARGE';
      ultPhaseEl.className = 'badge badge-muted';
    } else if (info.ultActive) {
      ultPhaseEl.textContent = 'ULTIMATE AKTIF';
      ultPhaseEl.className = 'badge badge-ult';
    } else {
      ultPhaseEl.textContent = 'FORMASI SELESAI';
      ultPhaseEl.className = 'badge badge-muted';
    }

    timeEl.textContent = `${sceneTime.toFixed(2)}s`;
    fpsEl.textContent = `${fpsValue}`;

    // Bangun baris tabel 13 figur secara deterministik tanpa reflow berlebih
    if (rosterBodyEl.children.length !== info.heroStates.length) {
      rosterBodyEl.innerHTML = '';
      for (const h of info.heroStates) {
        const row = document.createElement('tr');
        row.dataset.index = String(h.index);
        row.innerHTML =
          `<td class="col-idx">${h.index + 1}</td>` +
          `<td class="col-name"></td>` +
          `<td class="col-tier"><span class="tier-pill"></span></td>` +
          `<td class="col-move"><code></code></td>`;
        rosterBodyEl.appendChild(row);
      }
    }

    for (let i = 0; i < info.heroStates.length; i++) {
      const h = info.heroStates[i];
      const row = rosterBodyEl.children[i] as HTMLTableRowElement;
      row.className = h.isUltActive ? 'row-ult-active' : '';
      const nameCell = row.children[1] as HTMLTableCellElement;
      const tierSpan = row.children[2].firstElementChild as HTMLSpanElement;
      const moveCode = row.children[3].firstElementChild as HTMLElement;

      nameCell.textContent = h.isUltActive ? `${h.name} ★` : h.name;
      tierSpan.textContent = h.tier;
      tierSpan.className = `tier-pill tier-${h.tier.toLowerCase()}`;
      moveCode.textContent = h.move;
    }
  }

  function updateSpeedButtons(): void {
    for (const btn of speedBtns) {
      const val = Number(btn.dataset.speed);
      btn.classList.toggle('active', val === speed);
    }
  }

  reloadBtn.addEventListener('click', () => {
    currentUltimate = selectReloadUltimate();
    sceneTime = 0;
    const info = drawAssembleFormation(ctx, sceneTime, currentUltimate);
    renderDebugPanel(info, currentFps);
  });

  pauseBtn.addEventListener('click', () => {
    paused = !paused;
    pauseBtn.textContent = paused ? 'Resume' : 'Pause';
    pauseBtn.classList.toggle('active', paused);
  });

  for (const btn of speedBtns) {
    btn.addEventListener('click', () => {
      const val = Number(btn.dataset.speed);
      if (val === 0.25 || val === 0.5 || val === 1) {
        speed = val;
        updateSpeedButtons();
      }
    });
  }

  updateSpeedButtons();

  // Pengukuran FPS aktual dari timestamp requestAnimationFrame
  const frameTimestamps: number[] = [];
  let currentFps = 0;
  let lastFrameMs = performance.now();
  let lastDebugUpdateMs = 0;

  // Render frame awal segera
  const initialInfo = drawAssembleFormation(ctx, sceneTime, currentUltimate);
  renderDebugPanel(initialInfo, 0);

  function tick(nowMs: number): void {
    const dtSeconds = Math.min(0.1, Math.max(0, (nowMs - lastFrameMs) / 1000));
    lastFrameMs = nowMs;

    frameTimestamps.push(nowMs);
    while (frameTimestamps.length > 0 && frameTimestamps[0] < nowMs - 1000) {
      frameTimestamps.shift();
    }
    currentFps = frameTimestamps.length;

    if (!paused) {
      sceneTime += dtSeconds * speed;
    }

    const info = drawAssembleFormation(ctx, sceneTime, currentUltimate);

    if (nowMs - lastDebugUpdateMs >= 80 || paused) {
      renderDebugPanel(info, currentFps);
      lastDebugUpdateMs = nowMs;
    }

    requestAnimationFrame(tick);
  }

  requestAnimationFrame(tick);
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', boot);
} else {
  boot();
}
