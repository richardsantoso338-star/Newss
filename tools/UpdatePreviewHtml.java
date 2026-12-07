import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;

/**
 * Memperbarui blok ASSEMBLE_STAGE_ENGINE di MallHuntAI_Preview.html agar
 * merender 13 sprite atlas asli (app/src/main/assets/atlas/char_01..char_13.png)
 * menggunakan arsitektur PixelEngine (Scene 356x156, scale integer, pixelated).
 */
public class UpdatePreviewHtml {
    public static void main(String[] args) throws Exception {
        File htmlFile = new File("MallHuntAI_Preview.html");
        String html = Files.readString(htmlFile.toPath(), StandardCharsets.UTF_8);

        String startMarker = "<!-- ASSEMBLE_STAGE_ENGINE_START -->";
        String endMarker = "<!-- ASSEMBLE_STAGE_ENGINE_END -->";
        int sIdx = html.indexOf(startMarker);
        int eIdx = html.indexOf(endMarker);
        if (sIdx < 0 || eIdx < 0 || eIdx <= sIdx) {
            throw new IllegalStateException("Marker ASSEMBLE_STAGE_ENGINE tidak ditemukan di MallHuntAI_Preview.html");
        }

        StringBuilder atlasMapJs = new StringBuilder("const ATLAS_DATA_URLS = {\n");
        for (int i = 1; i <= 13; i++) {
            String key = String.format("char_%02d", i);
            File png = new File("app/src/main/assets/atlas/" + key + ".png");
            if (!png.exists()) {
                throw new IllegalStateException("Atlas tidak ditemukan: " + png.getPath());
            }
            byte[] bytes = Files.readAllBytes(png.toPath());
            String b64 = Base64.getEncoder().encodeToString(bytes);
            atlasMapJs.append("  '").append(key).append("': 'data:image/png;base64,").append(b64).append("'");
            if (i < 13) atlasMapJs.append(",");
            atlasMapJs.append("\n");
        }
        atlasMapJs.append("};\n");

        String engineJs = """
<!-- ASSEMBLE_STAGE_ENGINE_START -->
<script>
(function () {
"use strict";

const SCENE_SIZE = { width: 356, height: 148 };
const CELL = 80;
const AnimType = {
  IDLE: 'IDLE',
  MOVEMENT: 'MOVEMENT',
  ATTACK: 'ATTACK',
  SPECIAL: 'SPECIAL',
  ULTIMATE: 'ULTIMATE',
};
const TravelMode = {
  NONE: 'NONE',
  FORWARD_BACK: 'FORWARD_BACK',
  HOP: 'HOP',
  SIDESTEP: 'SIDESTEP',
};
const PIVOT_GROUND = { x: 0.5, y: 0.90 };
const PIVOT_FLOAT = { x: 0.5, y: 0.5 };

""" + atlasMapJs + """
function rowFrames(row, count, holds = {}) {
  const frames = [];
  for (let i = 0; i < count; i++) {
    frames.push({ col: i, row, holdTicks: holds[i] || 1 });
  }
  return frames;
}

function buildAnimations(key, pivot, spec) {
  return {
    [AnimType.IDLE]: {
      type: AnimType.IDLE, atlasKey: key, frameWidth: CELL, frameHeight: CELL,
      frames: rowFrames(0, 4), tickMs: spec.idleTick, loop: true,
      pivot, nextOnFinish: null, travelMode: TravelMode.NONE, travelPx: 0,
    },
    [AnimType.MOVEMENT]: {
      type: AnimType.MOVEMENT, atlasKey: key, frameWidth: CELL, frameHeight: CELL,
      frames: rowFrames(1, 6), tickMs: 90, loop: false,
      pivot, nextOnFinish: AnimType.IDLE, travelMode: spec.moveMode, travelPx: spec.movePx,
    },
    [AnimType.ATTACK]: {
      type: AnimType.ATTACK, atlasKey: key, frameWidth: CELL, frameHeight: CELL,
      frames: rowFrames(2, 6, { 3: 2 }), tickMs: spec.attackTick, loop: false,
      pivot, nextOnFinish: AnimType.IDLE, travelMode: TravelMode.NONE, travelPx: 0,
    },
    [AnimType.SPECIAL]: {
      type: AnimType.SPECIAL, atlasKey: key, frameWidth: CELL, frameHeight: CELL,
      frames: rowFrames(3, 8, { 4: 2 }), tickMs: 80, loop: false,
      pivot, nextOnFinish: AnimType.IDLE, travelMode: spec.specialMode, travelPx: spec.specialPx,
    },
    [AnimType.ULTIMATE]: {
      type: AnimType.ULTIMATE, atlasKey: key, frameWidth: CELL, frameHeight: CELL,
      frames: rowFrames(4, 12, { 2: 3, 7: 2 }), tickMs: spec.ultTick, loop: false,
      pivot, nextOnFinish: AnimType.IDLE, travelMode: TravelMode.NONE, travelPx: 0,
    },
  };
}

const SPECS = [
  { id: 1,  name: 'War Machine',     anchorX: 48,  anchorY: 58,  floating: true,  moveMode: TravelMode.FORWARD_BACK, movePx: 6, specialMode: TravelMode.SIDESTEP,     specialPx: 6, idleTick: 150, attackTick: 62, ultTick: 86, zBias: 0 },
  { id: 2,  name: 'Falcon',          anchorX: 112, anchorY: 42,  floating: true,  moveMode: TravelMode.FORWARD_BACK, movePx: 6, specialMode: TravelMode.SIDESTEP,     specialPx: 6, idleTick: 128, attackTick: 70, ultTick: 80, zBias: 0 },
  { id: 3,  name: 'Doctor Strange',  anchorX: 186, anchorY: 55,  floating: true,  moveMode: TravelMode.FORWARD_BACK, movePx: 4, specialMode: TravelMode.NONE,         specialPx: 0, idleTick: 172, attackTick: 76, ultTick: 96, zBias: 1 },
  { id: 4,  name: 'Spider-Man',      anchorX: 254, anchorY: 64,  floating: true,  moveMode: TravelMode.FORWARD_BACK, movePx: 7, specialMode: TravelMode.HOP,          specialPx: 9, idleTick: 120, attackTick: 58, ultTick: 72, zBias: 0 },
  { id: 5,  name: 'Vision',          anchorX: 317, anchorY: 49,  floating: true,  moveMode: TravelMode.FORWARD_BACK, movePx: 5, specialMode: TravelMode.SIDESTEP,     specialPx: 5, idleTick: 160, attackTick: 72, ultTick: 92, zBias: 0 },
  { id: 6,  name: 'Hawkeye',         anchorX: 26,  anchorY: 138, floating: false, moveMode: TravelMode.SIDESTEP,     movePx: 6, specialMode: TravelMode.NONE,         specialPx: 0, idleTick: 156, attackTick: 68, ultTick: 88, zBias: 0 },
  { id: 7,  name: 'Scarlet Witch',   anchorX: 70,  anchorY: 138, floating: false, moveMode: TravelMode.FORWARD_BACK, movePx: 4, specialMode: TravelMode.NONE,         specialPx: 0, idleTick: 164, attackTick: 74, ultTick: 92, zBias: 0 },
  { id: 8,  name: 'Captain America', anchorX: 117, anchorY: 138, floating: false, moveMode: TravelMode.FORWARD_BACK, movePx: 6, specialMode: TravelMode.FORWARD_BACK, specialPx: 8, idleTick: 146, attackTick: 66, ultTick: 84, zBias: 0 },
  { id: 9,  name: 'Thor',            anchorX: 165, anchorY: 138, floating: false, moveMode: TravelMode.FORWARD_BACK, movePx: 5, specialMode: TravelMode.NONE,         specialPx: 0, idleTick: 158, attackTick: 78, ultTick: 98, zBias: 0 },
  { id: 10, name: 'Hulk',            anchorX: 208, anchorY: 139, floating: false, moveMode: TravelMode.FORWARD_BACK, movePx: 4, specialMode: TravelMode.HOP,          specialPx: 8, idleTick: 190, attackTick: 92, ultTick: 108, zBias: 2 },
  { id: 11, name: 'Iron Man',        anchorX: 258, anchorY: 138, floating: false, moveMode: TravelMode.FORWARD_BACK, movePx: 7, specialMode: TravelMode.SIDESTEP,     specialPx: 6, idleTick: 148, attackTick: 64, ultTick: 82, zBias: 0 },
  { id: 12, name: 'Black Widow',     anchorX: 292, anchorY: 138, floating: false, moveMode: TravelMode.SIDESTEP,     movePx: 7, specialMode: TravelMode.HOP,          specialPx: 9, idleTick: 124, attackTick: 56, ultTick: 76, zBias: 0 },
  { id: 13, name: 'Black Panther',   anchorX: 328, anchorY: 138, floating: false, moveMode: TravelMode.FORWARD_BACK, movePx: 8, specialMode: TravelMode.HOP,          specialPx: 10, idleTick: 132, attackTick: 54, ultTick: 74, zBias: 0 },
];

const CHARACTERS = SPECS.map((spec) => {
  const key = 'char_' + String(spec.id).padStart(2, '0');
  const pivot = spec.floating ? PIVOT_FLOAT : PIVOT_GROUND;
  return {
    id: spec.id,
    name: spec.name,
    anchor: { x: spec.anchorX, y: spec.anchorY },
    sizeMultiplier: 1,
    zOrder: spec.anchorY * 10 + spec.zBias,
    animations: buildAnimations(key, pivot, spec),
  };
});

class CharacterAnimState {
  constructor(def) {
    this.def = def;
    this.current = def.animations[AnimType.IDLE];
    this.frameIndex = 0;
    this.travel = { x: 0, y: 0 };
    this.accMs = 0;
    this.holdLeft = this.current.frames[0].holdTicks;
    this.elapsedTicks = 0;
    this.totalTicks = this.current.frames.reduce((s, f) => s + f.holdTicks, 0);
  }
  play(type, force = false) {
    const next = this.def.animations[type];
    if (!next) return;
    if (!force && next.type === this.current.type) return;
    this.current = next;
    this.frameIndex = 0;
    this.accMs = 0;
    this.holdLeft = next.frames[0].holdTicks;
    this.elapsedTicks = 0;
    this.totalTicks = next.frames.reduce((s, f) => s + f.holdTicks, 0);
    this.travel = { x: 0, y: 0 };
  }
  advance(dtMs) {
    const anim = this.current;
    this.accMs += dtMs;
    let guard = 0;
    while (this.accMs >= anim.tickMs) {
      this.accMs -= anim.tickMs;
      this.elapsedTicks++;
      if (++guard > 240) {
        this.accMs = 0;
        break;
      }
      this.holdLeft--;
      if (this.holdLeft > 0) continue;
      const isLastFrame = this.frameIndex === anim.frames.length - 1;
      if (isLastFrame && !anim.loop) {
        if (anim.nextOnFinish && anim.nextOnFinish !== anim.type) {
          this.play(anim.nextOnFinish, true);
          return;
        }
        this.holdLeft = anim.frames[this.frameIndex].holdTicks;
        return;
      }
      if (isLastFrame) {
        this.elapsedTicks = 0;
        this.frameIndex = 0;
      } else {
        this.frameIndex++;
      }
      this.holdLeft = anim.frames[this.frameIndex].holdTicks;
    }
    this.travel = this.computeTravel(anim);
  }
  computeTravel(anim) {
    if (anim.travelMode === TravelMode.NONE || anim.travelPx === 0) return { x: 0, y: 0 };
    const progress = this.totalTicks <= 0 ? 0 : Math.min(1, Math.max(0, this.elapsedTicks / this.totalTicks));
    const d = Math.round(Math.sin(progress * Math.PI) * anim.travelPx);
    if (anim.travelMode === TravelMode.FORWARD_BACK) return { x: d, y: 0 };
    if (anim.travelMode === TravelMode.SIDESTEP) return { x: -d, y: 0 };
    if (anim.travelMode === TravelMode.HOP) return { x: 0, y: -d };
    return { x: 0, y: 0 };
  }
}

function uHash(a, b) {
  let h = (Math.imul(a, 0x27D4EB2D) ^ ((b + 0x9E3779B9) | 0)) | 0;
  h = Math.imul(h ^ (h >>> 15), 0x2C1B3C6D);
  h = Math.imul(h ^ (h >>> 12), 0x297A2D39);
  h = h ^ (h >>> 15);
  return h >>> 0;
}

function integerScaleFor(canvasW, canvasH, scene) {
  if (scene.width <= 0 || scene.height <= 0) return 1;
  const byW = Math.floor(canvasW / scene.width);
  const byH = Math.floor(canvasH / scene.height);
  return Math.max(1, Math.min(byW, byH));
}

function loadAllAtlases(onReady) {
  const keys = Object.keys(ATLAS_DATA_URLS);
  const images = {};
  let pending = keys.length;
  for (const key of keys) {
    const img = new Image();
    img.onload = () => {
      images[key] = img;
      if (--pending === 0) onReady(images);
    };
    img.onerror = () => {
      if (--pending === 0) onReady(images);
    };
    img.src = ATLAS_DATA_URLS[key];
  }
}

function initMallHuntPixelStage() {
  const container = document.getElementById('pixelHeroesStage');
  const displayCanvas = document.getElementById('pixelHeroesCanvas');
  const debugLabel = document.getElementById('ultDebugBadge');
  if (!container || !displayCanvas) return;
  const ctx = displayCanvas.getContext('2d');
  if (!ctx) return;

  const states = CHARACTERS.map((def) => new CharacterAnimState(def));
  const ordered = [...states].sort((a, b) => a.def.zOrder - b.def.zOrder);
  const ultimateIndex = Math.floor(Math.random() * states.length);
  const ultHeroName = CHARACTERS[ultimateIndex].name;

  let showDebug = true;
  if (debugLabel) {
    debugLabel.textContent = `Ultimate: ${ultHeroName}`;
    debugLabel.addEventListener('click', () => {
      showDebug = !showDebug;
      debugLabel.style.opacity = showDebug ? '1' : '0';
      debugLabel.style.pointerEvents = showDebug ? 'auto' : 'none';
    });
  }

  let viewW = 1;
  let viewH = 1;
  function syncCanvasSize() {
    const rect = container.getBoundingClientRect();
    const dpr = Math.min(3, Math.max(1, window.devicePixelRatio || 1));
    viewW = Math.max(1, Math.round(rect.width * dpr));
    viewH = Math.max(1, Math.round(rect.height * dpr));
    if (displayCanvas.width !== viewW || displayCanvas.height !== viewH) {
      displayCanvas.width = viewW;
      displayCanvas.height = viewH;
    }
  }
  syncCanvasSize();
  if (typeof ResizeObserver !== 'undefined') {
    new ResizeObserver(() => syncCanvasSize()).observe(container);
  }
  window.addEventListener('resize', syncCanvasSize);

  loadAllAtlases((atlases) => {
    let elapsedMs = 0;
    const nextActionAtMs = states.map((_, idx) => 750 + idx * 380);
    const actionCounters = states.map((_, idx) => idx);
    let nextUltAtMs = 950;
    let lastMs = performance.now();

    function tick(nowMs) {
      const dtMs = Math.min(64, Math.max(0, nowMs - lastMs));
      lastMs = nowMs;
      elapsedMs += dtMs;

      if (elapsedMs >= nextUltAtMs) {
        states[ultimateIndex].play(AnimType.ULTIMATE, true);
        nextUltAtMs = elapsedMs + 7600;
      }

      for (let i = 0; i < states.length; i++) {
        const st = states[i];
        st.advance(dtMs);
        if (st.current.type === AnimType.ULTIMATE) continue;
        if (elapsedMs >= nextActionAtMs[i]) {
          if (st.current.type === AnimType.IDLE) {
            const step = ++actionCounters[i];
            const mod = uHash(i * 41 + 7, step) % 5;
            const pick = (mod <= 1) ? AnimType.MOVEMENT : (mod <= 3 ? AnimType.ATTACK : AnimType.SPECIAL);
            st.play(pick, true);
          }
          nextActionAtMs[i] = elapsedMs + 1550 + (uHash(i * 19, actionCounters[i]) % 1650);
        }
      }

      ctx.clearRect(0, 0, viewW, viewH);
      ctx.imageSmoothingEnabled = false;
      const scale = integerScaleFor(viewW, viewH, SCENE_SIZE);
      const sceneW = SCENE_SIZE.width * scale;
      const sceneH = SCENE_SIZE.height * scale;
      const originX = Math.round((viewW - sceneW) * 0.5);
      const originY = Math.round((viewH - sceneH) * 0.5);

      for (const st of ordered) {
        const def = st.def;
        const isFloating = st.current.pivot.y < 0.7;
        const floorY = isFloating ? 138 : def.anchor.y;
        const lift = Math.max(0, floorY - (def.anchor.y + st.travel.y));
        const shadowW = Math.max(10, (def.id === 10 ? 26 : 18) - Math.floor(lift / 12)) * scale;
        const shadowH = (isFloating ? 2 : 3) * scale;
        ctx.fillStyle = isFloating ? 'rgba(0,0,0,0.22)' : 'rgba(0,0,0,0.42)';
        const cx = originX + (def.anchor.x + st.travel.x) * scale;
        const cy = originY + floorY * scale;
        ctx.fillRect(Math.round(cx - shadowW / 2), cy, shadowW, shadowH);
      }

      for (const st of ordered) {
        const def = st.def;
        const anim = st.current;
        const atlas = atlases[anim.atlasKey];
        const frame = anim.frames[st.frameIndex];
        if (!atlas || !frame) continue;
        const unit = scale * def.sizeMultiplier;
        const dstW = anim.frameWidth * unit;
        const dstH = anim.frameHeight * unit;
        const anchorX = originX + def.anchor.x * scale + st.travel.x * scale;
        const anchorY = originY + def.anchor.y * scale + st.travel.y * scale;
        const x = anchorX - Math.round(anim.pivot.x * dstW);
        const y = anchorY - Math.round(anim.pivot.y * dstH);
        ctx.drawImage(
          atlas,
          frame.col * anim.frameWidth,
          frame.row * anim.frameHeight,
          anim.frameWidth,
          anim.frameHeight,
          x,
          y,
          dstW,
          dstH
        );
      }
      requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  });
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initMallHuntPixelStage);
} else {
  initMallHuntPixelStage();
}
})();
</script>
<!-- ASSEMBLE_STAGE_ENGINE_END -->""";

        String updated = html.substring(0, sIdx) + engineJs + html.substring(eIdx + endMarker.length());
        Files.writeString(htmlFile.toPath(), updated, StandardCharsets.UTF_8);
        System.out.println("MallHuntAI_Preview.html diperbarui dengan 13 atlas PNG asli.");
    }
}
