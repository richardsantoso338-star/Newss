/* SPDX-License-Identifier: Apache-2.0 */

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { stripTypeScriptTypes } from 'node:module';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const rootDir = path.resolve(__dirname, '..');

function transpileForBundle(tsPath) {
  const raw = fs.readFileSync(tsPath, 'utf8');
  const js = stripTypeScriptTypes(raw, { mode: 'transform' });
  // Hapus deklarasi import lokal antar-file dan kata kunci export agar bisa digabung rapi dalam satu IIFE
  return js
    .replace(/^\s*import\s+[\s\S]*?from\s+['"]\.\/[^'"]+['"];\s*$/gm, '')
    .replace(/^\s*export\s+(?=(const|let|var|function|class|async)\b)/gm, '');
}

const partsJs = transpileForBundle(path.join(__dirname, 'src', 'pixelSpriteParts.ts'));
const rosterJs = transpileForBundle(path.join(__dirname, 'src', 'assembleRoster.ts'));
const mainJs = transpileForBundle(path.join(__dirname, 'src', 'main.ts'));

const bundledScript = [
  '/* Bundled from TypeScript sources via node:module stripTypeScriptTypes */',
  '(function () {',
  '"use strict";',
  partsJs,
  rosterJs,
  mainJs,
  '})();',
].join('\n');

const htmlTemplate = fs.readFileSync(path.join(__dirname, 'index.html'), 'utf8');
const marker = '<!-- BUILD_SCRIPT_PLACEHOLDER -->';
if (!htmlTemplate.includes(marker)) {
  throw new Error(`Missing placeholder ${marker} in index.html`);
}

const finalHtml = htmlTemplate.replace(marker, `<script>\n${bundledScript}\n</script>`);

const outRootHtml = path.join(rootDir, 'AssemblePreview.html');
const outAndroidAsset = path.join(rootDir, 'app', 'src', 'main', 'assets', 'assemble_preview.html');

fs.mkdirSync(path.dirname(outAndroidAsset), { recursive: true });
fs.writeFileSync(outRootHtml, finalHtml, 'utf8');
fs.writeFileSync(outAndroidAsset, finalHtml, 'utf8');

console.log(`Built ${outRootHtml} (${finalHtml.length} bytes)`);
console.log(`Built ${outAndroidAsset} (${finalHtml.length} bytes)`);

const mallHuntPreviewPath = path.join(rootDir, 'MallHuntAI_Preview.html');
if (fs.existsSync(mallHuntPreviewPath)) {
  const overlayJs = transpileForBundle(path.join(__dirname, 'src', 'overlayStage.ts'));
  const overlayBundle = [
    '(function () {',
    '"use strict";',
    partsJs,
    rosterJs,
    overlayJs,
    '})();',
  ].join('\n');

  const startMarker = '<!-- ASSEMBLE_STAGE_ENGINE_START -->';
  const endMarker = '<!-- ASSEMBLE_STAGE_ENGINE_END -->';
  const prevHtml = fs.readFileSync(mallHuntPreviewPath, 'utf8');
  const startIdx = prevHtml.indexOf(startMarker);
  const endIdx = prevHtml.indexOf(endMarker);
  if (startIdx !== -1 && endIdx !== -1 && endIdx > startIdx) {
    const updatedMallHunt =
      prevHtml.slice(0, startIdx + startMarker.length) +
      `\n<script>\n${overlayBundle}\n</script>\n` +
      prevHtml.slice(endIdx);
    fs.writeFileSync(mallHuntPreviewPath, updatedMallHunt, 'utf8');
    console.log(`Updated ${mallHuntPreviewPath} (${updatedMallHunt.length} bytes)`);
  }
}
