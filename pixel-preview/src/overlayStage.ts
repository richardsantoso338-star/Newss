/* SPDX-License-Identifier: Apache-2.0 */

import {
  ASSEMBLE_ROSTER,
  BACKING_SCALE,
  drawAssembleFormation,
  LOGICAL_HEIGHT,
  LOGICAL_WIDTH,
  runStartupGate,
  selectReloadUltimate,
} from './assembleRoster.ts';

function initMallHuntPixelStage(): void {
  const container = document.getElementById('pixelHeroesStage') as HTMLElement | null;
  const displayCanvas = document.getElementById('pixelHeroesCanvas') as HTMLCanvasElement | null;
  const debugLabel = document.getElementById('ultDebugBadge') as HTMLElement | null;
  if (!container || !displayCanvas) return;

  const gate = runStartupGate();
  if (!gate.ok) {
    if (debugLabel) {
      debugLabel.textContent = 'Gate Error: cek konsol';
    }
    return;
  }

  const displayCtx = displayCanvas.getContext('2d');
  if (!displayCtx) return;

  // Kanvas internal tetap logical 180x320 (dikali BACKING_SCALE untuk ketajaman piksel skala pecahan)
  const offscreen = document.createElement('canvas');
  offscreen.width = LOGICAL_WIDTH * BACKING_SCALE;
  offscreen.height = LOGICAL_HEIGHT * BACKING_SCALE;
  const offCtx = offscreen.getContext('2d');
  if (!offCtx) return;

  // Satu-satunya Math.random() dipanggil saat halaman dimuat
  const ultimate = selectReloadUltimate();
  const ultHeroName = ASSEMBLE_ROSTER[ultimate.slotIndex].hero.name;

  let showDebug = true;
  if (debugLabel) {
    debugLabel.textContent = `Ultimate: ${ultHeroName}`;
    debugLabel.addEventListener('click', () => {
      showDebug = !showDebug;
      debugLabel.style.opacity = showDebug ? '1' : '0';
      debugLabel.style.pointerEvents = showDebug ? 'auto' : 'none';
    });
  }

  // Fokus kamera ke area formasi bawah (y = 118..246, tinggi 128 unit dari 320) -> ~2.5x scale
  const CROP_TOP = 118;
  const CROP_HEIGHT = 128;

  let viewW = 1;
  let viewH = 1;
  let dpr = 1;

  function syncCanvasSize(): void {
    const rect = container.getBoundingClientRect();
    dpr = Math.min(3, Math.max(1, window.devicePixelRatio || 1));
    viewW = Math.max(1, Math.round(rect.width * dpr));
    viewH = Math.max(1, Math.round(rect.height * dpr));
    if (displayCanvas.width !== viewW || displayCanvas.height !== viewH) {
      displayCanvas.width = viewW;
      displayCanvas.height = viewH;
    }
  }

  syncCanvasSize();

  if (typeof ResizeObserver !== 'undefined') {
    const observer = new ResizeObserver(() => syncCanvasSize());
    observer.observe(container);
  }
  window.addEventListener('resize', syncCanvasSize);

  let sceneTime = 0;
  let lastMs = performance.now();

  function frame(nowMs: number): void {
    const dt = Math.min(0.1, Math.max(0, (nowMs - lastMs) / 1000));
    lastMs = nowMs;
    sceneTime += dt;

    drawAssembleFormation(offCtx, sceneTime, ultimate, true);

    displayCtx.clearRect(0, 0, viewW, viewH);
    displayCtx.imageSmoothingEnabled = false;

    const srcX = 0;
    const srcY = CROP_TOP * BACKING_SCALE;
    const srcW = LOGICAL_WIDTH * BACKING_SCALE;
    const srcH = CROP_HEIGHT * BACKING_SCALE;

    const destH = viewH;
    const scale = destH / CROP_HEIGHT;
    const destW = LOGICAL_WIDTH * scale;
    const destX = Math.round((viewW - destW) * 0.5);

    displayCtx.drawImage(offscreen, srcX, srcY, srcW, srcH, destX, 0, Math.round(destW), destH);

    requestAnimationFrame(frame);
  }

  requestAnimationFrame(frame);
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initMallHuntPixelStage);
} else {
  initMallHuntPixelStage();
}
