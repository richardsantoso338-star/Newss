import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.util.*;

/**
 * Pipeline Produksi 65 Animasi Pixel Art dari Sprite Komposit Asli.
 *
 * Mengimplementasikan seluruh operasi cutout-band animation (sprite_ops):
 *   - shiftBand, shiftSide, squash, widen, lean, mirror, flash, outlineGlow, phaseDither, placeInCell
 * dan 18 efek visual piksel keras (fx):
 *   - beam, ring, arcRing, orb, bolt, shockwave, dust, sparks, flame, wind,
 *     webLine, webBall, arrow, shieldDisc, slash, mandala, portal
 * untuk 13 karakter x 5 kategori (IDLE 4f, MOVEMENT 6f, ATTACK 6f, SPECIAL 8f, ULTIMATE 12f = 468 frame).
 *
 * Output:
 *   - app/src/main/assets/atlas/char_01..char_13.png (12x5 cell 96x96 = 1152x480)
 *   - app/src/main/assets/atlas/manifest.json
 *   - tools/sprites_raw/sprite_01..13_<profile>.png & _contact_sheet.png
 */
public class BuildRealAtlases {

    static final int CELL = 80;
    static final int COLS = 12;
    static final int ROWS = 5;
    static final int GROUND_BOTTOM_MARGIN = 8;

    static final int[] ROW_FRAMES = {4, 6, 6, 8, 12};
    static final String[] ROW_NAMES = {"idle", "move", "attack", "special", "ultimate"};

    static final double[] BAND_HEAD  = {0.00, 0.28};
    static final double[] BAND_TORSO = {0.28, 0.62};
    static final double[] BAND_ARMS  = {0.32, 0.58};
    static final double[] BAND_LEGS  = {0.66, 1.00};

    static final int WHITE = 0xFFFFFF;

    record HeroMeta(
        int id,
        String name,
        int x0, int y0, int x1, int y1,
        boolean floating,
        int coreRgb,
        int glowRgb,
        String profile,
        int idleTick,
        int attackTick,
        int ultTick,
        int zBias
    ) {}

    static final List<HeroMeta> HEROES = List.of(
        new HeroMeta(1,  "War Machine",     27, 142,  75, 184, true,  WHITE,    0xFF9628, "repulsor_heavy", 150, 62, 86, 0),
        new HeroMeta(2,  "Falcon",          79, 116, 151, 177, true,  WHITE,    0xEB5A46, "wings",          128, 70, 80, 0),
        new HeroMeta(3,  "Doctor Strange", 155, 128, 224, 189, true,  0xFFF0AA, 0xF0AA28, "mystic",         172, 76, 96, 1),
        new HeroMeta(4,  "Spider-Man",     235, 143, 284, 191, true,  WHITE,    0xDCE1EB, "spider",         120, 58, 72, 0),
        new HeroMeta(5,  "Vision",         298, 129, 342, 179, true,  0xFFFAC8, 0xFAC83C, "mindstone",      160, 72, 92, 0),
        new HeroMeta(6,  "Hawkeye",         12, 198,  47, 241, false, WHITE,    0xBE82F0, "archer",         156, 68, 88, 0),
        new HeroMeta(7,  "Scarlet Witch",   48, 189,  99, 241, false, 0xFFBED7, 0xE6326E, "chaos",          164, 74, 92, 0),
        new HeroMeta(8,  "Captain America",102, 193, 138, 241, false, 0xEBEBF0, 0x3C6EC8, "shield",         146, 66, 84, 0),
        new HeroMeta(9,  "Thor",           140, 190, 196, 241, false, 0xF0FAFF, 0x78C8FF, "thunder",        158, 78, 98, 0),
        new HeroMeta(10, "Hulk",           190, 183, 234, 242, false, 0xC8F0C8, 0x5ABE5A, "titan",          190, 92, 108, 2),
        new HeroMeta(11, "Iron Man",       244, 206, 278, 241, false, WHITE,    0xFFCD46, "repulsor",       148, 64, 82, 0),
        new HeroMeta(12, "Black Widow",    279, 194, 312, 241, false, 0xDCF0FF, 0x5AAAF5, "agent",          124, 56, 76, 0),
        new HeroMeta(13, "Black Panther",  315, 199, 347, 241, false, 0xD2D2FF, 0x8278F0, "panther",        132, 54, 74, 0)
    );

    public static void main(String[] args) throws Exception {
        BufferedImage src = ImageIO.read(new File("public/assets/aistudio/dbxae9c-fafb1ccc-7978-49a0-a555-ceb19548aff8_456fdadc.png"));
        int sw = src.getWidth(), sh = src.getHeight();

        File atlasDir = new File("app/src/main/assets/atlas");
        File rawDir = new File("tools/sprites_raw");
        atlasDir.mkdirs();
        rawDir.mkdirs();

        List<BufferedImage> trimmedSprites = new ArrayList<>();
        StringBuilder manifestJson = new StringBuilder("[\n");
        int totalFrames = 0;

        for (int idx = 0; idx < HEROES.size(); idx++) {
            HeroMeta h = HEROES.get(idx);
            int bw = h.x1 - h.x0 + 1;
            int bh = h.y1 - h.y0 + 1;
            BufferedImage raw = new BufferedImage(bw, bh, BufferedImage.TYPE_INT_ARGB);

            int keptPixels = 0;
            int minPx = bw, maxPx = -1, minPy = bh, maxPy = -1;

            for (int y = h.y0; y <= h.y1; y++) {
                for (int x = h.x0; x <= h.x1; x++) {
                    if (x < 0 || x >= sw || y < 0 || y >= sh) continue;
                    if (!belongsToHero(src, h, x, y)) continue;
                    int argb = src.getRGB(x, y);
                    int lx = x - h.x0;
                    int ly = y - h.y0;
                    raw.setRGB(lx, ly, argb);
                    keptPixels++;
                    if (lx < minPx) minPx = lx;
                    if (lx > maxPx) maxPx = lx;
                    if (ly < minPy) minPy = ly;
                    if (ly > maxPy) maxPy = ly;
                }
            }

            if (keptPixels < 200) {
                throw new IllegalStateException("Terlalu sedikit piksel untuk " + h.name + ": " + keptPixels);
            }

            int trimmedW = maxPx - minPx + 1;
            int trimmedH = maxPy - minPy + 1;
            BufferedImage sprite = new BufferedImage(trimmedW, trimmedH, BufferedImage.TYPE_INT_ARGB);
            for (int sy = minPy; sy <= maxPy; sy++) {
                for (int sx = minPx; sx <= maxPx; sx++) {
                    sprite.setRGB(sx - minPx, sy - minPy, raw.getRGB(sx, sy));
                }
            }
            trimmedSprites.add(sprite);

            ImageIO.write(sprite, "png", new File(rawDir, String.format("sprite_%02d.png", h.id)));
            ImageIO.write(sprite, "png", new File(rawDir, String.format("sprite_%02d_%s.png", h.id, h.profile)));

            int anchorX = h.x0 + minPx + trimmedW / 2;
            int anchorY = h.floating ? (h.y0 + minPy + trimmedH / 2) : (h.y0 + maxPy + 1);

            BufferedImage atlas = new BufferedImage(CELL * COLS, CELL * ROWS, BufferedImage.TYPE_INT_ARGB);
            for (int row = 0; row < ROWS; row++) {
                List<BufferedImage> frames = switch (row) {
                    case 0 -> buildIdle(sprite, h);
                    case 1 -> buildMovement(sprite, h);
                    case 2 -> buildAttack(sprite, h);
                    case 3 -> buildSpecial(sprite, h);
                    case 4 -> buildUltimate(sprite, h);
                    default -> throw new IllegalStateException();
                };
                totalFrames += frames.size();
                for (int col = 0; col < frames.size(); col++) {
                    pasteAt(atlas, frames.get(col), col * CELL, row * CELL);
                }
            }

            String outName = String.format("char_%02d.png", h.id);
            ImageIO.write(atlas, "png", new File(atlasDir, outName));

            System.out.printf("[%2d] %-16s %dx%d anchor=(%d,%d) frames=36 (%s)%n",
                h.id, h.name, trimmedW, trimmedH, anchorX, anchorY, h.profile);

            manifestJson.append(String.format(
                "  {\"id\": %d, \"name\": \"%s\", \"atlas\": \"char_%02d\", \"profile\": \"%s\", \"anchorX\": %d, \"anchorY\": %d, \"floating\": %s, \"w\": %d, \"h\": %d}%s\n",
                h.id, h.name, h.id, h.profile, anchorX, anchorY, h.floating, trimmedW, trimmedH,
                (idx < HEROES.size() - 1 ? "," : "")
            ));
        }

        manifestJson.append("]\n");
        try (FileWriter fw = new FileWriter(new File(atlasDir, "manifest.json"))) {
            fw.write(manifestJson.toString());
        }
        try (FileWriter fw = new FileWriter(new File(rawDir, "manifest.json"))) {
            fw.write(manifestJson.toString());
        }

        BufferedImage contact = buildContactSheet(trimmedSprites);
        ImageIO.write(contact, "png", new File(rawDir, "_contact_sheet.png"));

        System.out.printf("Selesai: 13 atlas (%dx%d), total %d frame di 65 animasi, _contact_sheet.png ditulis.%n",
            CELL * COLS, CELL * ROWS, totalFrames);
    }

    static BufferedImage buildContactSheet(List<BufferedImage> sprites) {
        int cols = 7, rows = 2;
        int cw = sprites.stream().mapToInt(BufferedImage::getWidth).max().orElse(64) + 6;
        int ch = sprites.stream().mapToInt(BufferedImage::getHeight).max().orElse(64) + 6;
        BufferedImage sheet = new BufferedImage(cw * cols, ch * rows, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixelG2D(sheet);
        g.setColor(new Color(24, 26, 34));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        g.dispose();
        for (int i = 0; i < sprites.size(); i++) {
            int x = (i % cols) * cw + 3;
            int y = (i / cols) * ch + 3;
            pasteAt(sheet, sprites.get(i), x, y);
        }
        return sheet;
    }

    // =========================================================================
    // EKSTRAKSI BERSIH DARI COMPOSITE PNG
    // =========================================================================

    static boolean isForegroundPixel(BufferedImage src, int x, int y) {
        int argb = src.getRGB(x, y);
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        int maxDiff = Math.max(Math.abs(r - g), Math.max(Math.abs(g - b), Math.abs(r - b)));
        boolean isWatermarkOrWebShadow = (a > 0 && a <= 175 && maxDiff <= 14);
        boolean isColoredGlow = (a >= 55 && maxDiff >= 25 && Math.max(r, Math.max(g, b)) >= 95);
        return !isWatermarkOrWebShadow && (a >= 190 || isColoredGlow);
    }

    static boolean belongsToHero(BufferedImage src, HeroMeta h, int x, int y) {
        if (!isForegroundPixel(src, x, y)) return false;

        int argb = src.getRGB(x, y);
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        boolean isPureWhite = (r > 235 && g > 235 && b > 235);
        if (h.id == 4 && isPureWhite && (y <= 146 || x >= 278)) return false;
        if (h.id == 5 && isPureWhite && x <= 306 && y <= 140) return false;
        if (h.id == 11 && isPureWhite && y <= 214) return false;

        if (h.id == 3 && x >= 198 && y >= 183 && g > r + 15 && g > b + 10) return false;
        if (h.id == 10 && y <= 189 && x <= 204) return false;

        if (h.id == 9 && x >= 191) {
            if (g > r + 12 && g > b + 10) return false;
            if (y <= 213 && x >= 192) return false;
            if (y >= 227 && x >= 193) return false;
        }
        if (h.id == 10 && x <= 196) {
            boolean isRedCape = (r > 130 && g < 100 && b < 100);
            boolean isCyanBolt = (b > 170 && g > 170 && r < 150);
            if (isRedCape || isCyanBolt) return false;
            if (y >= 214 && y <= 235 && x <= 194) return false;
            if (y >= 248 && x <= 195) return false;
        }
        return true;
    }

    // =========================================================================
    // 5 BUILDER ANIMASI (IDLE, MOVEMENT, ATTACK, SPECIAL, ULTIMATE)
    // =========================================================================

    record AnchorPoints(int left, int right, int top, int bottom, int cx, int cy, int handY, int headY, int feetY) {}

    static AnchorPoints anchorPoints(HeroMeta spec, BufferedImage sprite) {
        int top = spec.floating ? (CELL - sprite.getHeight()) / 2 : (CELL - GROUND_BOTTOM_MARGIN) - sprite.getHeight();
        int left = (CELL - sprite.getWidth()) / 2;
        return new AnchorPoints(
            left,
            left + sprite.getWidth(),
            top,
            top + sprite.getHeight(),
            left + sprite.getWidth() / 2,
            top + sprite.getHeight() / 2,
            top + (int) (sprite.getHeight() * 0.45),
            top + (int) (sprite.getHeight() * 0.15),
            top + sprite.getHeight()
        );
    }

    static BufferedImage compose(BufferedImage baseCell, BufferedImage fxImg, boolean behind) {
        if (fxImg == null) return baseCell;
        if (behind) {
            BufferedImage out = newLayer(CELL, CELL);
            pasteAt(out, fxImg, 0, 0);
            pasteAt(out, baseCell, 0, 0);
            return out;
        }
        BufferedImage out = copyImg(baseCell);
        pasteAt(out, fxImg, 0, 0);
        return out;
    }

    static List<BufferedImage> buildIdle(BufferedImage sprite, HeroMeta spec) {
        int n = ROW_FRAMES[0];
        List<BufferedImage> frames = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            BufferedImage cell;
            if (spec.floating) {
                BufferedImage body = shiftBand(sprite, BAND_HEAD, 0, (int) Math.round(Math.sin(t * Math.PI * 2.0)));
                int dy = (int) Math.round(Math.sin(t * Math.PI * 2.0) * 2.0);
                cell = placeInCell(body, CELL, true, 0, dy);
            } else {
                BufferedImage body = squash(sprite, (i == 1 || i == 2) ? 1 : 0);
                cell = placeInCell(body, CELL, false, 0, 0);
            }
            AnchorPoints p = anchorPoints(spec, sprite);
            BufferedImage layer = newLayer(CELL, CELL);
            Graphics2D d = pixelG2D(layer);
            idleFx(spec, d, p, t, i);
            d.dispose();
            frames.add(compose(cell, layer, spec.floating));
        }
        return frames;
    }

    static void idleFx(HeroMeta spec, Graphics2D d, AnchorPoints p, double t, int i) {
        switch (spec.profile) {
            case "repulsor", "repulsor_heavy" -> {
                flame(d, p.cx - 4, p.feetY - 2, t, spec.coreRgb, spec.glowRgb, 5);
                flame(d, p.cx + 4, p.feetY - 2, t + 0.3, spec.coreRgb, spec.glowRgb, 5);
                if (i % 2 == 0) orb(d, p.cx, p.cy - 2, 2, spec.coreRgb, spec.glowRgb);
            }
            case "wings" -> wind(d, p.left - 2, p.cy, t, spec.glowRgb, 2);
            case "mystic" -> mandala(d, p.right - 2, p.handY, 6, spec.glowRgb, 8, t * 3.0);
            case "mindstone" -> orb(d, p.cx, p.headY, 2 + (i % 2), spec.coreRgb, spec.glowRgb);
            case "chaos" -> sparks(d, p.right - 3, p.handY, t, spec.glowRgb, 4, 5);
            case "thunder" -> {
                if (i % 2 == 0) bolt(d, p.cx + 8, p.headY, p.cx + 10, p.handY, spec.glowRgb, i, 3);
            }
            case "titan" -> {
                if (i == 1 || i == 2) dust(d, p.cx, p.feetY - 1, 0.15, spec.glowRgb);
            }
            case "agent" -> {
                if (i == 2) sparks(d, p.right - 2, p.handY, 0.3, spec.glowRgb, 3, 4);
            }
            case "panther" -> {
                if (i % 2 == 1) sparks(d, p.cx, p.cy, 0.2, spec.glowRgb, 4, 6);
            }
            default -> {}
        }
    }

    static List<BufferedImage> buildMovement(BufferedImage sprite, HeroMeta spec) {
        int n = ROW_FRAMES[1];
        List<BufferedImage> frames = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            BufferedImage cell;
            if (spec.floating) {
                BufferedImage body = lean(sprite, 2, true);
                body = shiftBand(body, BAND_LEGS, -1, 0);
                int dy = (int) Math.round(Math.sin(t * Math.PI * 2.0) * 2.0);
                cell = placeInCell(body, CELL, true, 0, dy);
            } else if ("titan".equals(spec.profile)) {
                BufferedImage body = squash(sprite, (i == 1 || i == 4) ? 2 : 0);
                body = lean(body, i < 3 ? 1 : -1, true);
                body = shiftSide(body, BAND_LEGS, i < 3 ? 2 : -2, 0, i < 3 ? "left" : "right");
                cell = placeInCell(body, CELL, false, 0, 0);
            } else if ("panther".equals(spec.profile)) {
                BufferedImage body = squash(sprite, 3);
                body = lean(body, 3, true);
                body = shiftSide(body, BAND_LEGS, (i % 2 == 0) ? 3 : -3, 0, (i % 2 == 0) ? "left" : "right");
                cell = placeInCell(body, CELL, false, 0, (i % 2 != 0) ? -1 : 0);
            } else {
                BufferedImage body = shiftSide(sprite, BAND_LEGS, (i % 2 == 0) ? 2 : -2, 0, (i % 2 == 0) ? "left" : "right");
                body = shiftSide(body, BAND_ARMS, (i % 2 == 0) ? -2 : 2, 0, "right");
                body = squash(body, (i == 1 || i == 4) ? 1 : 0);
                cell = placeInCell(body, CELL, false, 0, (i == 2 || i == 5) ? -1 : 0);
            }
            AnchorPoints p = anchorPoints(spec, sprite);
            BufferedImage layer = newLayer(CELL, CELL);
            Graphics2D d = pixelG2D(layer);
            moveFx(spec, d, p, t, i);
            d.dispose();
            frames.add(compose(cell, layer, true));
        }
        return frames;
    }

    static void moveFx(HeroMeta spec, Graphics2D d, AnchorPoints p, double t, int i) {
        switch (spec.profile) {
            case "repulsor", "repulsor_heavy" -> {
                flame(d, p.cx - 4, p.feetY - 4, t, spec.coreRgb, spec.glowRgb, 8);
                flame(d, p.cx + 4, p.feetY - 4, t + 0.4, spec.coreRgb, spec.glowRgb, 8);
                wind(d, p.left - 3, p.cy, t, spec.glowRgb, 2);
            }
            case "wings" -> {
                wind(d, p.left - 2, p.cy - 4, t, spec.glowRgb, 3);
                wind(d, p.left - 2, p.cy + 4, t + 0.5, spec.glowRgb, 2);
            }
            case "mystic", "mindstone", "chaos" -> sparks(d, p.cx, p.feetY - 2, t, spec.glowRgb, 4, 7);
            case "titan" -> {
                if (i == 1 || i == 4) dust(d, p.cx, p.feetY - 1, 0.4, spec.glowRgb);
            }
            case "panther" -> wind(d, p.left - 2, p.cy + 4, t, spec.glowRgb, 2);
            case "spider" -> {
                if (i == 0 || i == 3) dust(d, p.cx, p.feetY - 1, 0.2, 0xC8C8C8);
            }
            default -> {
                if (i == 1 || i == 4) dust(d, p.cx, p.feetY - 1, 0.18, 0xBEBEBE);
            }
        }
    }

    static List<BufferedImage> buildAttack(BufferedImage sprite, HeroMeta spec) {
        int n = ROW_FRAMES[2];
        List<BufferedImage> frames = new ArrayList<>(n);
        String pr = spec.profile;
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            boolean windup = i < 2;
            BufferedImage body = lean(sprite, windup ? -2 : (int) (2 + t * 3), true);
            if (pr.equals("titan") || pr.equals("panther") || pr.equals("agent") || pr.equals("spider") || pr.equals("shield")) {
                body = shiftSide(body, BAND_ARMS, windup ? -3 : (int) (t * 7), 0, "right");
            }
            if (pr.equals("archer")) {
                body = shiftSide(body, BAND_ARMS, windup ? 2 : -1, 0, "left");
            }
            if (pr.equals("titan")) {
                body = squash(body, windup ? 2 : 0);
                if (i == 3) body = widen(body, 2);
            }
            BufferedImage cell = placeInCell(body, CELL, spec.floating, windup ? 0 : 1, 0);
            AnchorPoints p = anchorPoints(spec, sprite);
            BufferedImage layer = newLayer(CELL, CELL);
            Graphics2D d = pixelG2D(layer);
            attackFx(spec, d, p, t, i, windup);
            d.dispose();
            frames.add(compose(cell, layer, false));
        }
        return frames;
    }

    static void attackFx(HeroMeta spec, Graphics2D d, AnchorPoints p, double t, int i, boolean windup) {
        int hx = p.right - 1;
        int hy = p.handY;
        switch (spec.profile) {
            case "repulsor", "repulsor_heavy" -> {
                if (windup) {
                    orb(d, hx, hy, 2 + i, spec.coreRgb, spec.glowRgb);
                } else {
                    beam(d, hx, hy, (int) ((t - 0.3) * 30), 3, spec.coreRgb, spec.glowRgb, 1);
                    if ("repulsor_heavy".equals(spec.profile)) {
                        sparks(d, p.cx, p.headY - 2, t, spec.glowRgb, 4, 5);
                    }
                }
            }
            case "wings" -> {
                if (!windup) {
                    wind(d, p.right + 4, hy, t, spec.glowRgb, 3);
                    slash(d, p.right, hy, t, spec.glowRgb, 2);
                }
            }
            case "mystic" -> {
                if (windup) {
                    mandala(d, hx, hy, 5 + i * 2, spec.glowRgb, 8, t * 4.0);
                } else {
                    beam(d, hx, hy, (int) ((t - 0.3) * 26), 2, spec.coreRgb, spec.glowRgb, 1);
                    ring(d, hx, hy, 4, spec.coreRgb, 1);
                }
            }
            case "spider" -> {
                if (!windup) {
                    int wx = Math.min(CELL - 2, hx + (int) (t * 22));
                    webLine(d, hx, hy, wx, hy - 3, spec.glowRgb);
                    webBall(d, wx, hy - 3, 2, spec.glowRgb);
                }
            }
            case "mindstone" -> {
                if (windup) {
                    orb(d, p.cx, p.headY, 2 + i, spec.coreRgb, spec.glowRgb);
                } else {
                    beam(d, p.cx + 2, p.headY, (int) ((t - 0.3) * 32), 2, spec.coreRgb, spec.glowRgb, 1);
                }
            }
            case "archer" -> {
                if (windup) {
                    d.setColor(rgba(230, 230, 230, 255));
                    d.drawLine(hx - 2, hy - 6, hx - 2, hy + 6);
                } else {
                    arrow(d, hx, hy, (int) (6 + t * 18), spec.glowRgb, 1);
                }
            }
            case "chaos" -> {
                if (windup) {
                    orb(d, hx, hy, 2 + i, spec.coreRgb, spec.glowRgb);
                } else {
                    beam(d, hx, hy, (int) ((t - 0.3) * 24), 3, spec.coreRgb, spec.glowRgb, 1);
                    sparks(d, hx, hy, t, spec.glowRgb, 5, 8);
                }
            }
            case "shield" -> {
                if (!windup) {
                    shieldDisc(d, hx + (int) (t * 8), hy, 5, spec.glowRgb, 0xE6E6EB, 0xBE2832);
                }
            }
            case "thunder" -> {
                if (windup) {
                    sparks(d, hx, hy - 4, t, spec.glowRgb, 5, 6);
                } else {
                    bolt(d, hx, hy - 6, hx + (int) (t * 16), hy + 2, spec.glowRgb, i, 6);
                    slash(d, hx, hy, t, spec.coreRgb, 2);
                }
            }
            case "titan" -> {
                if (!windup) {
                    dust(d, p.right, p.feetY - 2, t, spec.glowRgb);
                    slash(d, p.right - 2, hy, t, 0xE6E6E6, 2);
                }
            }
            case "agent" -> {
                if (!windup) {
                    slash(d, p.right - 2, hy, t, spec.coreRgb, 2);
                    sparks(d, p.right + 2, hy, t, spec.glowRgb, 4, 5);
                }
            }
            case "panther" -> {
                if (!windup) slash(d, p.right - 2, hy, t, spec.glowRgb, 3);
            }
        }
    }

    static List<BufferedImage> buildSpecial(BufferedImage sprite, HeroMeta spec) {
        int n = ROW_FRAMES[3];
        List<BufferedImage> frames = new ArrayList<>(n);
        String pr = spec.profile;
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            double arc = Math.sin(t * Math.PI);
            BufferedImage cell;
            switch (pr) {
                case "repulsor", "repulsor_heavy" -> {
                    BufferedImage body = lean(sprite, (int) (-6 * arc), true);
                    cell = placeInCell(body, CELL, spec.floating, (int) (-6 * arc), 0);
                }
                case "wings" -> {
                    BufferedImage body = lean(sprite, (int) (6 * arc), true);
                    cell = placeInCell(body, CELL, spec.floating, (int) (5 * arc), (int) (-3 * arc));
                }
                case "mystic" -> cell = placeInCell(copyImg(sprite), CELL, spec.floating, 0, 0);
                case "spider" -> {
                    BufferedImage body = squash(sprite, (int) (6 * arc));
                    if (t > 0.35 && t < 0.75) body = mirror(body);
                    cell = placeInCell(body, CELL, spec.floating, 0, (int) (-12 * arc));
                }
                case "mindstone" -> {
                    BufferedImage body = phaseDither(sprite, (t > 0.3 && t < 0.8) ? 2 : 4);
                    cell = placeInCell(body, CELL, spec.floating, (int) (4 * arc), 0);
                }
                case "archer" -> {
                    BufferedImage body = shiftSide(sprite, BAND_ARMS, -2, 0, "left");
                    cell = placeInCell(body, CELL, spec.floating, 0, 0);
                }
                case "chaos" -> {
                    BufferedImage body = squash(sprite, t > 0.4 ? -1 : 0);
                    cell = placeInCell(body, CELL, spec.floating, 0, 0);
                }
                case "shield" -> {
                    BufferedImage body = lean(sprite, (int) (3 * arc), true);
                    cell = placeInCell(body, CELL, spec.floating, (int) (3 * arc), 0);
                }
                case "thunder" -> {
                    BufferedImage body = squash(sprite, t > 0.5 ? -2 : 0);
                    body = shiftBand(body, BAND_ARMS, 0, (int) (-3 * arc));
                    cell = placeInCell(body, CELL, spec.floating, 0, 0);
                }
                case "titan" -> {
                    BufferedImage body = squash(sprite, (t < 0.5) ? (int) (-4 * arc) : (int) (5 * arc));
                    cell = placeInCell(body, CELL, spec.floating, 0, (int) (-8 * arc));
                }
                case "agent" -> {
                    BufferedImage body = squash(sprite, (int) (5 * arc));
                    if (t > 0.4 && t < 0.8) body = mirror(body);
                    cell = placeInCell(body, CELL, spec.floating, 0, (int) (-10 * arc));
                }
                default -> { // panther
                    BufferedImage body = lean(sprite, (int) (5 * arc), true);
                    body = squash(body, (int) (3 * arc));
                    cell = placeInCell(body, CELL, spec.floating, (int) (7 * arc), (int) (-9 * arc));
                }
            }
            AnchorPoints p = anchorPoints(spec, sprite);
            BufferedImage layer = newLayer(CELL, CELL);
            Graphics2D d = pixelG2D(layer);
            specialFx(spec, d, p, t, i, arc);
            d.dispose();
            frames.add(compose(cell, layer, pr.equals("mystic") || pr.equals("chaos")));
        }
        return frames;
    }

    static void specialFx(HeroMeta spec, Graphics2D d, AnchorPoints p, double t, int i, double arc) {
        int hx = p.right - 1;
        int hy = p.handY;
        switch (spec.profile) {
            case "repulsor", "repulsor_heavy" -> {
                flame(d, p.cx + 5, p.cy, t, spec.coreRgb, spec.glowRgb, (int) (4 + arc * 6));
                wind(d, p.right + 2, p.cy, t, spec.glowRgb, 3);
            }
            case "wings" -> {
                wind(d, p.left - 2, p.cy, t, spec.glowRgb, 3);
                sparks(d, p.cx, p.cy, t, spec.glowRgb, 4, (int) (6 + arc * 6));
            }
            case "mystic" -> {
                portal(d, Math.min(CELL - 14, hx + 6), hy, (int) (4 + arc * 9), spec.glowRgb, t);
                mandala(d, Math.max(10, p.left - 4), hy, (int) (3 + arc * 5), spec.coreRgb, 6, -t * 4.0);
            }
            case "spider" -> webLine(d, p.cx, Math.max(0, p.top - 2), Math.min(CELL - 1, p.cx + 10), 0, spec.glowRgb);
            case "mindstone" -> {
                ring(d, p.cx, p.cy, (int) (4 + arc * 10), spec.glowRgb, 1);
                orb(d, p.cx, p.headY, 2, spec.coreRgb, spec.glowRgb);
            }
            case "archer" -> {
                int len = (int) (8 + t * 20);
                arrow(d, hx, hy, len, spec.glowRgb, 1);
                if (t > 0.5) ring(d, Math.min(CELL - 6, hx + len), hy, (int) ((t - 0.5) * 12), spec.coreRgb, 1);
            }
            case "chaos" -> {
                for (int k = 0; k < 3; k++) {
                    arcRing(d, p.cx, p.cy, (int) (8 + k * 3 + arc * 5), spec.glowRgb, -60, 120);
                }
                sparks(d, p.cx, p.cy, t, spec.coreRgb, 6, (int) (8 + arc * 6));
            }
            case "shield" -> {
                int thrown = (int) (arc * 24);
                int sx = Math.min(CELL - 8, hx + thrown);
                int sy = hy - (int) (arc * 4);
                shieldDisc(d, sx, sy, 6, spec.glowRgb, 0xEBEBF0, 0xBE2832);
                ring(d, sx, sy, 7, WHITE, 1);
            }
            case "thunder" -> {
                bolt(d, p.cx, 0, p.cx, p.headY, spec.glowRgb, i, 8);
                if (t > 0.5) sparks(d, p.cx, p.headY, t, spec.coreRgb, 6, 9);
            }
            case "titan" -> {
                if (t > 0.6) {
                    shockwave(d, p.cx, p.feetY - 2, (int) ((t - 0.6) * 55), spec.glowRgb);
                    dust(d, p.cx, p.feetY - 2, t, spec.glowRgb);
                }
            }
            case "agent" -> {
                slash(d, p.right - 2, p.cy, t, spec.coreRgb, 2);
                sparks(d, p.cx, p.cy, t, spec.glowRgb, 5, 7);
            }
            case "panther" -> {
                slash(d, p.right, p.cy, t, spec.glowRgb, 3);
                wind(d, p.left - 2, p.cy, t, spec.coreRgb, 2);
            }
        }
    }

    static List<BufferedImage> buildUltimate(BufferedImage sprite, HeroMeta spec) {
        int n = ROW_FRAMES[4];
        List<BufferedImage> frames = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double t = (double) i / (n - 1);
            BufferedImage cell;
            if (i <= 4) {
                double amt = (i / 4.0) * 0.55;
                BufferedImage body = flash(sprite, spec.glowRgb, amt);
                body = squash(body, (int) (i * 0.8));
                if (i >= 3) body = outlineGlow(body, spec.glowRgb);
                cell = placeInCell(body, CELL, spec.floating, 0, -i / 2);
            } else if (i <= 8) {
                int k = i - 5;
                BufferedImage body = flash(sprite, spec.coreRgb, Math.max(0.0, 0.45 - k * 0.12));
                body = squash(body, -2 + k);
                body = lean(body, 3 - k, true);
                if (k == 0) body = widen(body, 2);
                cell = placeInCell(body, CELL, spec.floating, 0, -2 + k);
            } else {
                int k = i - 9;
                BufferedImage body = squash(sprite, 2 - k);
                cell = placeInCell(body, CELL, spec.floating, 0, 0);
            }
            AnchorPoints p = anchorPoints(spec, sprite);
            BufferedImage layer = newLayer(CELL, CELL);
            Graphics2D d = pixelG2D(layer);
            ultimateFx(spec, d, p, t, i);
            d.dispose();
            frames.add(compose(cell, layer, i <= 4));
        }
        return frames;
    }

    static void ultimateFx(HeroMeta spec, Graphics2D d, AnchorPoints p, double t, int i) {
        int cx = p.cx, cy = p.cy;
        if (i <= 4) {
            int r = 3 + i * 3;
            ring(d, cx, cy, r, spec.glowRgb, 1);
            sparks(d, cx, cy, t, spec.coreRgb, 6, r);
            return;
        }
        if (i > 8) {
            sparks(d, cx, cy, t, spec.glowRgb, 3, Math.max(3, 12 - (i - 9) * 3));
            return;
        }
        int rel = i - 5;
        switch (spec.profile) {
            case "repulsor", "repulsor_heavy" -> {
                beam(d, p.right - 2, cy, 12 + rel * 10, 6 - rel, spec.coreRgb, spec.glowRgb, 1);
                ring(d, p.right - 2, cy, 5 + rel * 3, spec.glowRgb, 1);
                flame(d, cx - 4, p.feetY - 4, t, spec.coreRgb, spec.glowRgb, 9);
            }
            case "wings" -> {
                wind(d, p.left - 2, cy - 6, t, spec.glowRgb, 4);
                slash(d, p.right, cy, t, spec.glowRgb, 3);
                shockwave(d, cx, p.feetY - 2, 10 + rel * 8, spec.glowRgb);
            }
            case "mystic" -> {
                mandala(d, cx, cy, 10 + rel * 5, spec.glowRgb, 12, t * 5.0);
                mandala(d, cx, cy, 5 + rel * 3, spec.coreRgb, 8, -t * 5.0);
                beam(d, p.right - 2, p.handY, 10 + rel * 9, 4, spec.coreRgb, spec.glowRgb, 1);
            }
            case "spider" -> {
                for (int k = 0; k < 3; k++) {
                    webLine(d, p.right - 2, p.handY + k * 3 - 3,
                        Math.min(CELL - 1, p.right + 8 + rel * 7),
                        p.handY + k * 5 - 6, spec.glowRgb);
                }
                slash(d, p.right - 2, cy, t, WHITE, 3);
            }
            case "mindstone" -> {
                beam(d, cx + 2, p.headY, 14 + rel * 10, 5 - rel, spec.coreRgb, spec.glowRgb, 1);
                ring(d, cx, cy, 8 + rel * 5, spec.glowRgb, 1);
            }
            case "archer" -> {
                for (int k = 0; k < 3; k++) {
                    arrow(d, p.right - 2, p.handY + k * 4 - 4, 12 + rel * 8, spec.glowRgb, 1);
                }
                ring(d, Math.min(CELL - 4, p.right + 10 + rel * 8), p.handY, 3 + rel, spec.coreRgb, 1);
            }
            case "chaos" -> {
                orb(d, cx, cy, 6 + rel * 3, spec.coreRgb, spec.glowRgb);
                ring(d, cx, cy, 12 + rel * 7, spec.glowRgb, 1);
                sparks(d, cx, cy, t, spec.coreRgb, 8, 14 + rel * 5);
            }
            case "shield" -> {
                shieldDisc(d, Math.min(CELL - 8, p.right + rel * 6), cy, 7, spec.glowRgb, 0xEBEBF0, 0xBE2832);
                slash(d, p.right - 4, cy, t, WHITE, 3);
                shockwave(d, cx, p.feetY - 2, 8 + rel * 7, spec.glowRgb);
            }
            case "thunder" -> {
                for (int k = 0; k < 3; k++) {
                    bolt(d, cx - 8 + k * 8, 0, cx - 4 + k * 6, p.feetY - 2, spec.glowRgb, i + k, 9);
                }
                shockwave(d, cx, p.feetY - 2, 10 + rel * 9, spec.coreRgb);
            }
            case "titan" -> {
                shockwave(d, cx, p.feetY - 2, 12 + rel * 10, spec.glowRgb);
                dust(d, cx, p.feetY - 2, 0.5 + rel * 0.15, spec.glowRgb);
                sparks(d, cx, p.feetY - 6, t, 0xE6E6D2, 6, 12 + rel * 4);
            }
            case "agent" -> {
                sparks(d, p.right - 2, p.handY, t, spec.glowRgb, 8, 10 + rel * 4);
                for (int k = 0; k < 2; k++) {
                    bolt(d, p.right - 2, p.handY, p.right + 6 + rel * 5, p.handY - 6 + k * 12, spec.glowRgb, i + k, 5);
                }
            }
            case "panther" -> {
                slash(d, p.right - 2, cy, t, spec.glowRgb, 3);
                ring(d, cx, cy, 9 + rel * 6, spec.coreRgb, 1);
                shockwave(d, cx, p.feetY - 2, 8 + rel * 8, spec.glowRgb);
            }
        }
    }

    // =========================================================================
    // SPRITE_OPS (TRANSFORMASI INTEGER NEAREST-NEIGHBOR)
    // =========================================================================

    static BufferedImage newLayer(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    static BufferedImage copyImg(BufferedImage src) {
        BufferedImage out = newLayer(src.getWidth(), src.getHeight());
        pasteAt(out, src, 0, 0);
        return out;
    }

    static void pasteAt(BufferedImage dst, BufferedImage src, int x, int y) {
        if (src == null) return;
        int sx0 = Math.max(0, -x);
        int sy0 = Math.max(0, -y);
        int dx0 = Math.max(0, x);
        int dy0 = Math.max(0, y);
        int w = Math.min(src.getWidth() - sx0, dst.getWidth() - dx0);
        int h = Math.min(src.getHeight() - sy0, dst.getHeight() - dy0);
        if (w <= 0 || h <= 0) return;

        for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
                int s = src.getRGB(sx0 + xx, sy0 + yy);
                int sa = (s >>> 24) & 0xFF;
                if (sa == 0) continue;
                if (sa == 255) {
                    dst.setRGB(dx0 + xx, dy0 + yy, s);
                } else {
                    dst.setRGB(dx0 + xx, dy0 + yy, alphaOver(dst.getRGB(dx0 + xx, dy0 + yy), s));
                }
            }
        }
    }

    static int alphaOver(int dstArgb, int srcArgb) {
        int sa = (srcArgb >>> 24) & 0xFF;
        int da = (dstArgb >>> 24) & 0xFF;
        if (da == 0) return srcArgb;
        double fa = sa / 255.0;
        double fda = da / 255.0;
        double outA = fa + fda * (1.0 - fa);
        int sr = (srcArgb >>> 16) & 0xFF, sg = (srcArgb >>> 8) & 0xFF, sb = srcArgb & 0xFF;
        int dr = (dstArgb >>> 16) & 0xFF, dg = (dstArgb >>> 8) & 0xFF, db = dstArgb & 0xFF;
        int r = (int) Math.round((sr * fa + dr * fda * (1.0 - fa)) / outA);
        int g = (int) Math.round((sg * fa + dg * fda * (1.0 - fa)) / outA);
        int b = (int) Math.round((sb * fa + db * fda * (1.0 - fa)) / outA);
        int a = (int) Math.round(outA * 255.0);
        return (Math.min(255, a) << 24) | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    static BufferedImage cropRegion(BufferedImage src, int x0, int y0, int x1, int y1) {
        int w = Math.max(1, x1 - x0);
        int h = Math.max(1, y1 - y0);
        BufferedImage out = newLayer(w, h);
        for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
                int sx = x0 + xx, sy = y0 + yy;
                if (sx >= 0 && sx < src.getWidth() && sy >= 0 && sy < src.getHeight()) {
                    out.setRGB(xx, yy, src.getRGB(sx, sy));
                }
            }
        }
        return out;
    }

    static void clearRect(BufferedImage img, int x0, int y0, int x1, int y1) {
        for (int y = Math.max(0, y0); y < Math.min(img.getHeight(), y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(img.getWidth(), x1); x++) {
                img.setRGB(x, y, 0);
            }
        }
    }

    static BufferedImage shiftBand(BufferedImage img, double[] band, int dx, int dy) {
        int y0 = (int) (img.getHeight() * band[0]);
        int y1 = Math.max(y0 + 1, (int) (img.getHeight() * band[1]));
        BufferedImage out = copyImg(img);
        BufferedImage strip = cropRegion(img, 0, y0, img.getWidth(), y1);
        clearRect(out, 0, y0, img.getWidth(), y1);
        // Jaga sambungan 1-2px di batas leher agar tidak meninggalkan celah transparan
        if (dy < 0 && y1 < img.getHeight()) {
            for (int y = Math.max(y0, y1 + dy); y < y1; y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    out.setRGB(x, y, img.getRGB(x, Math.min(img.getHeight() - 1, y1)));
                }
            }
        }
        pasteAt(out, strip, dx, y0 + dy);
        return out;
    }

    static BufferedImage shiftSide(BufferedImage img, double[] band, int dx, int dy, String side) {
        int w = img.getWidth();
        int h = img.getHeight();
        int y0 = (int) (h * band[0]);
        int y1 = Math.max(y0 + 1, (int) (h * band[1]));
        boolean isArm = (band == BAND_ARMS);
        int x0, x1;
        if (isArm) {
            // Hanya geser sepertiga sisi luar lengan agar dada/torso tetap utuh
            x0 = "left".equals(side) ? 0 : (int) Math.round(w * 0.64);
            x1 = "left".equals(side) ? (int) Math.round(w * 0.36) : w;
        } else {
            int mid = w / 2;
            x0 = "left".equals(side) ? 0 : mid;
            x1 = "left".equals(side) ? mid : w;
        }
        BufferedImage out = copyImg(img);
        BufferedImage strip = cropRegion(img, x0, y0, x1, y1);
        clearRect(out, x0, y0, x1, y1);
        // Jembatan bahu agar lengan yang memanjang tidak terputus dari torso
        if (isArm && "right".equals(side) && dx > 0 && x0 > 0) {
            int gapEnd = Math.min(w, x0 + dx);
            for (int y = y0; y < y1; y++) {
                int shoulderPx = img.getRGB(x0 - 1, y);
                if (((shoulderPx >>> 24) & 0xFF) == 0) continue;
                for (int x = x0; x < gapEnd; x++) {
                    out.setRGB(x, y, shoulderPx);
                }
            }
        } else if (isArm && "left".equals(side) && dx < 0 && x1 < w) {
            int gapStart = Math.max(0, x1 + dx);
            for (int y = y0; y < y1; y++) {
                int shoulderPx = img.getRGB(x1, y);
                if (((shoulderPx >>> 24) & 0xFF) == 0) continue;
                for (int x = gapStart; x < x1; x++) {
                    out.setRGB(x, y, shoulderPx);
                }
            }
        }
        int clampedDx = isArm ? dx : Math.max(-1, Math.min(1, dx));
        int strideDy = (!isArm && dx != 0 && dy == 0) ? -1 : dy;
        pasteAt(out, strip, x0 + clampedDx, y0 + strideDy);
        return out;
    }

    static BufferedImage resizeNearest(BufferedImage img, int nw, int nh) {
        BufferedImage out = newLayer(nw, nh);
        int sw = img.getWidth(), sh = img.getHeight();
        for (int y = 0; y < nh; y++) {
            int sy = Math.min(sh - 1, (y * sh) / nh);
            for (int x = 0; x < nw; x++) {
                int sx = Math.min(sw - 1, (x * sw) / nw);
                out.setRGB(x, y, img.getRGB(sx, sy));
            }
        }
        return out;
    }

    static BufferedImage squash(BufferedImage img, int dy) {
        if (dy == 0) return copyImg(img);
        int nh = Math.max(2, img.getHeight() - dy);
        BufferedImage scaled = resizeNearest(img, img.getWidth(), nh);
        BufferedImage out = newLayer(img.getWidth(), img.getHeight());
        pasteAt(out, scaled, 0, img.getHeight() - nh);
        return out;
    }

    static BufferedImage widen(BufferedImage img, int dx) {
        if (dx == 0) return copyImg(img);
        int nw = Math.max(2, img.getWidth() + dx);
        BufferedImage scaled = resizeNearest(img, nw, img.getHeight());
        BufferedImage out = newLayer(img.getWidth(), img.getHeight());
        pasteAt(out, scaled, (img.getWidth() - nw) / 2, 0);
        return out;
    }

    static BufferedImage lean(BufferedImage img, int maxDx, boolean anchorBottom) {
        if (maxDx == 0) return copyImg(img);
        BufferedImage out = newLayer(img.getWidth(), img.getHeight());
        int h = img.getHeight();
        for (int y = 0; y < h; y++) {
            double t = anchorBottom ? (double) (h - 1 - y) / Math.max(1, h - 1) : (double) y / Math.max(1, h - 1);
            int dx = (int) Math.round(maxDx * t);
            pasteAt(out, cropRegion(img, 0, y, img.getWidth(), y + 1), dx, y);
        }
        return out;
    }

    static BufferedImage mirror(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        BufferedImage out = newLayer(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(w - 1 - x, y, img.getRGB(x, y));
            }
        }
        return out;
    }

    static BufferedImage flash(BufferedImage img, int rgb, double amount) {
        if (amount <= 0.0) return copyImg(img);
        BufferedImage out = copyImg(img);
        int r2 = (rgb >>> 16) & 0xFF, g2 = (rgb >>> 8) & 0xFF, b2 = rgb & 0xFF;
        double a = Math.min(1.0, amount);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                int p = out.getRGB(x, y);
                int al = (p >>> 24) & 0xFF;
                if (al == 0) continue;
                int r = (p >>> 16) & 0xFF, g = (p >>> 8) & 0xFF, b = p & 0xFF;
                int nr = (int) (r + (r2 - r) * a);
                int ng = (int) (g + (g2 - g) * a);
                int nb = (int) (b + (b2 - b) * a);
                out.setRGB(x, y, (al << 24) | (nr << 16) | (ng << 8) | nb);
            }
        }
        return out;
    }

    static BufferedImage outlineGlow(BufferedImage img, int rgb) {
        int w = img.getWidth(), h = img.getHeight();
        BufferedImage out = newLayer(w, h);
        int glowArgb = (255 << 24) | (rgb & 0xFFFFFF);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) != 0) continue;
                boolean touching = false;
                for (int[] d : dirs) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx >= 0 && nx < w && ny >= 0 && ny < h && ((img.getRGB(nx, ny) >>> 24) & 0xFF) > 0) {
                        touching = true;
                        break;
                    }
                }
                if (touching) out.setRGB(x, y, glowArgb);
            }
        }
        pasteAt(out, img, 0, 0);
        return out;
    }

    static BufferedImage phaseDither(BufferedImage img, int step) {
        BufferedImage out = copyImg(img);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                if (((out.getRGB(x, y) >>> 24) & 0xFF) > 0 && ((x + y) % step == 0)) {
                    out.setRGB(x, y, 0);
                }
            }
        }
        return out;
    }

    static BufferedImage placeInCell(BufferedImage sprite, int cell, boolean floating, int dx, int dy) {
        BufferedImage out = newLayer(cell, cell);
        int x = (cell - sprite.getWidth()) / 2 + dx;
        int y = (floating ? (cell - sprite.getHeight()) / 2 : (cell - GROUND_BOTTOM_MARGIN) - sprite.getHeight()) + dy;
        pasteAt(out, sprite, x, y);
        return out;
    }

    // =========================================================================
    // FX (PIKSEL KERAS TANPA ANTI-ALIASING)
    // =========================================================================

    static Graphics2D pixelG2D(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }

    static Color col(int rgb) {
        return new Color((rgb >>> 16) & 0xFF, (rgb >>> 8) & 0xFF, rgb & 0xFF, 255);
    }

    static Color rgba(int r, int g, int b, int a) {
        return new Color(r, g, b, a);
    }

    static void beam(Graphics2D d, int x, int y, int length, int thick, int core, int glow, int dirx) {
        int len = Math.max(0, length);
        for (int i = 0; i < len; i++) {
            double t = (double) i / Math.max(1, len - 1);
            int th = Math.max(1, (int) Math.round(thick * (1.0 - t * 0.55)));
            int xx = x + dirx * i;
            d.setColor(col(glow));
            d.fillRect(xx, y - th, 1, th * 2 + 1);
            if (th > 1) {
                d.setColor(col(core));
                d.fillRect(xx, y - th + 1, 1, Math.max(1, (th - 1) * 2 + 1));
            }
        }
    }

    static void ring(Graphics2D d, int cx, int cy, int r, int color, int thickness) {
        if (r < 1) return;
        d.setColor(col(color));
        for (int k = 0; k < thickness; k++) {
            int rr = r - k;
            if (rr >= 1) d.drawOval(cx - rr, cy - rr, rr * 2, rr * 2);
        }
    }

    static void arcRing(Graphics2D d, int cx, int cy, int r, int color, int startDeg, int sweepDeg) {
        if (r < 1) return;
        d.setColor(col(color));
        d.drawArc(cx - r, cy - r, r * 2, r * 2, startDeg, sweepDeg);
    }

    static void orb(Graphics2D d, int cx, int cy, int r, int core, int glow) {
        if (r < 1) return;
        d.setColor(col(glow));
        d.fillOval(cx - r, cy - r, r * 2, r * 2);
        if (r > 1) {
            d.setColor(col(core));
            d.fillOval(cx - r + 1, cy - r + 1, (r - 1) * 2, (r - 1) * 2);
        }
    }

    static void bolt(Graphics2D d, int x0, int y0, int x1, int y1, int color, int seed, int segments) {
        d.setColor(col(color));
        int[] xs = new int[segments + 1];
        int[] ys = new int[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double x = x0 + (x1 - x0) * t;
            double y = y0 + (y1 - y0) * t;
            int jitter = ((seed * 7 + i * 13) % 5) - 2;
            xs[i] = (int) (x + jitter);
            ys[i] = (int) y;
        }
        for (int i = 0; i < segments; i++) {
            d.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }
    }

    static void shockwave(Graphics2D d, int cx, int cy, int r, int color) {
        if (r < 2) return;
        d.setColor(col(color));
        d.drawArc(cx - r, cy - r / 3, r * 2, Math.max(2, (r / 3) * 2), 0, 360);
        if (r > 4) {
            int r2 = r - 3;
            d.drawArc(cx - r2, cy - r / 4, r2 * 2, Math.max(2, (r / 4) * 2), 0, 360);
        }
    }

    static void dust(Graphics2D d, int cx, int cy, double t, int color) {
        d.setColor(col(color));
        int spread = (int) (4 + t * 14);
        for (int sx : new int[]{-1, 1}) {
            for (int k = 0; k < 3; k++) {
                int dx = sx * (spread - k * 3);
                int dy = -(int) (t * 5) - k;
                int size = Math.max(1, 3 - k - (int) (t * 2));
                if (size > 0) d.fillRect(cx + dx, cy + dy, size + 1, size + 1);
            }
        }
    }

    static void sparks(Graphics2D d, int cx, int cy, double t, int color, int count, int radius) {
        d.setColor(col(color));
        for (int i = 0; i < count; i++) {
            double ang = ((double) i / count) * Math.PI * 2.0 + t * 1.4;
            double r = radius * (0.35 + t * 0.65);
            int x = (int) (cx + Math.cos(ang) * r);
            int y = (int) (cy + Math.sin(ang) * r * 0.7);
            d.fillRect(x, y, 2, 2);
        }
    }

    static void flame(Graphics2D d, int x, int y, double t, int core, int glow, int length) {
        int h = (int) (length * (0.6 + 0.4 * Math.sin(t * Math.PI * 2.0)));
        for (int i = 0; i < h; i++) {
            int w = Math.max(0, 2 - i / 2);
            d.setColor(col(glow));
            d.fillRect(x - w, y + i, w * 2 + 1, 1);
            if (w > 0) {
                d.setColor(col(core));
                d.fillRect(x, y + i, 1, 1);
            }
        }
    }

    static void wind(Graphics2D d, int x, int y, double t, int color, int lines) {
        d.setColor(col(color));
        for (int i = 0; i < lines; i++) {
            int yy = y + i * 4 - 4;
            int ln = (int) (5 + (i % 2) * 4 + t * 6);
            d.drawLine(x, yy, x - ln, yy);
        }
    }

    static void webLine(Graphics2D d, int x0, int y0, int x1, int y1, int color) {
        d.setColor(col(color));
        d.drawLine(x0, y0, x1, y1);
        for (int i = 1; i < 4; i++) {
            double t = i / 4.0;
            int x = (int) (x0 + (x1 - x0) * t);
            int y = (int) (y0 + (y1 - y0) * t);
            d.drawLine(x - 1, y - 1, x + 1, y + 1);
        }
    }

    static void webBall(Graphics2D d, int cx, int cy, int r, int color) {
        ring(d, cx, cy, r, color, 1);
        d.setColor(col(color));
        d.drawLine(cx - r, cy, cx + r, cy);
        d.drawLine(cx, cy - r, cx, cy + r);
    }

    static void arrow(Graphics2D d, int x, int y, int length, int color, int dirx) {
        d.setColor(col(color));
        int tip = x + dirx * length;
        d.drawLine(x, y, tip, y);
        d.drawLine(tip, y, tip - dirx * 3, y - 2);
        d.drawLine(tip, y, tip - dirx * 3, y + 2);
    }

    static void shieldDisc(Graphics2D d, int cx, int cy, int r, int outer, int mid, int inner) {
        d.setColor(col(outer));
        d.fillOval(cx - r, cy - r, r * 2, r * 2);
        if (r > 2) {
            d.setColor(col(mid));
            d.fillOval(cx - r + 2, cy - r + 2, (r - 2) * 2, (r - 2) * 2);
        }
        if (r > 4) {
            d.setColor(col(inner));
            d.fillOval(cx - r + 4, cy - r + 4, (r - 4) * 2, (r - 4) * 2);
        }
    }

    static void slash(Graphics2D d, int x, int y, double t, int color, int count) {
        d.setColor(col(color));
        int ln = (int) (6 + t * 10);
        for (int i = 0; i < count; i++) {
            int ox = i * 4;
            d.drawArc(x + ox - 4, y - ln / 2, 12, Math.max(2, ln), -60, 120);
        }
    }

    static void mandala(Graphics2D d, int cx, int cy, int r, int color, int spokes, double phase) {
        ring(d, cx, cy, r, color, 1);
        if (r > 4) ring(d, cx, cy, r - 4, color, 1);
        d.setColor(col(color));
        for (int i = 0; i < spokes; i++) {
            double ang = ((double) i / spokes) * Math.PI * 2.0 + phase;
            int x0 = (int) (cx + Math.cos(ang) * Math.max(1, r - 4));
            int y0 = (int) (cy + Math.sin(ang) * Math.max(1, r - 4));
            int x1 = (int) (cx + Math.cos(ang) * r);
            int y1 = (int) (cy + Math.sin(ang) * r);
            d.drawLine(x0, y0, x1, y1);
        }
    }

    static void portal(Graphics2D d, int cx, int cy, int r, int color, double t) {
        ring(d, cx, cy, r, color, 2);
        d.setColor(col(color));
        for (int i = 0; i < 10; i++) {
            double ang = (i / 10.0) * Math.PI * 2.0 + t * 2.0;
            int x = (int) (cx + Math.cos(ang) * (r + 1));
            int y = (int) (cy + Math.sin(ang) * (r + 1));
            d.fillRect(x, y, 1, 1);
        }
    }
}
