package com.lunarsolar.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Locale;

/**
 * Ported Ayana / Nothing OS frosted minimal Canvas renderer supporting:
 *   - Custom fonts: Space Grotesk (display) + JetBrains Mono (labels & tabular numerals)
 *   - Layouts: HORIZONTAL (2x4 landscape) & VERTICAL (4x2 portrait)
 *   - Styles:  SOLID, FROST, TRANSPARENT
 *   - Modes:   LIGHT SLATE & OBSIDIAN DARK (follows OS Light/Dark setting by default)
 */
public final class WidgetRenderer {

    public enum LayoutMode {
        HORIZONTAL, // 2x4 landscape (side-by-side panels)
        VERTICAL    // 4x2 portrait  (stacked panels)
    }

    public static final int COL_SIGNAL_RED = 0xFFD71921;

    private static final class Palette {
        final boolean isDark;
        final Prefs.ThemeStyle style;
        final int outerRim;
        final int cardTop;
        final int cardBottom;
        final int hairline;
        final int bevelHighlight;
        final int primaryInk;
        final int secondaryInk;
        final int mutedInk;
        final int orbitLine;
        final int dotMatrix;
        final int pillFill;
        final int pillStroke;
        final int chipFill;
        final int oceanLight;
        final int oceanDark;
        final int landLight;
        final int landDark;
        final int terminatorTint;
        final int moonShadow;
        final int textShadowColor;
        final float textShadowRadius;
        final boolean drawOuterFrame;

        Palette(boolean isDark, Prefs.ThemeStyle style,
                int outerRim, int cardTop, int cardBottom, int hairline, int bevelHighlight,
                int primaryInk, int secondaryInk, int mutedInk, int orbitLine, int dotMatrix,
                int pillFill, int pillStroke, int chipFill,
                int oceanLight, int oceanDark, int landLight, int landDark,
                int terminatorTint, int moonShadow,
                int textShadowColor, float textShadowRadius, boolean drawOuterFrame) {
            this.isDark = isDark;
            this.style = style;
            this.outerRim = outerRim;
            this.cardTop = cardTop;
            this.cardBottom = cardBottom;
            this.hairline = hairline;
            this.bevelHighlight = bevelHighlight;
            this.primaryInk = primaryInk;
            this.secondaryInk = secondaryInk;
            this.mutedInk = mutedInk;
            this.orbitLine = orbitLine;
            this.dotMatrix = dotMatrix;
            this.pillFill = pillFill;
            this.pillStroke = pillStroke;
            this.chipFill = chipFill;
            this.oceanLight = oceanLight;
            this.oceanDark = oceanDark;
            this.landLight = landLight;
            this.landDark = landDark;
            this.terminatorTint = terminatorTint;
            this.moonShadow = moonShadow;
            this.textShadowColor = textShadowColor;
            this.textShadowRadius = textShadowRadius;
            this.drawOuterFrame = drawOuterFrame;
        }
    }

    private static Palette paletteFor(boolean isDark, Prefs.ThemeStyle style) {
        if (style == Prefs.ThemeStyle.FROST) {
            if (isDark) {
                return new Palette(true, style,
                        0x9C1F242D, 0xB81A1E25, 0xAD101318, 0x4AFFFFFF, 0x50FFFFFF,
                        0xFFF5F7FA, 0xFFB8BFC9, 0xFF8C94A0, 0xFF6B7482, 0xFF535B68,
                        0x8020252E, 0x40FFFFFF, 0xA81D222A,
                        0xFF68717E, 0xFF282D36, 0xFFCBD1DA, 0xFF4F5763,
                        0xFF0A0C10, 0xCC0D0F14,
                        0x88000000, 1.8f, true);
            } else {
                return new Palette(false, style,
                        0xBAE6EBF1, 0xC8F5F7FA, 0xB8E2E8F0, 0x99C0C8D2, 0xEAFFFFFF,
                        0xFF1A1A1E, 0xFF555960, 0xFF757B84, 0xFF8A939E, 0xFFA2ABB6,
                        0x99EDF0F4, 0xAABCC4CE, 0xD8F8FAFC,
                        0xFFC5CDD7, 0xFF565D67, 0xFFF2F4F7, 0xFF7A818C,
                        0xFF232830, 0xC81C2028,
                        0x55FFFFFF, 1.2f, true);
            }
        }
        if (style == Prefs.ThemeStyle.TRANSPARENT) {
            if (isDark) {
                return new Palette(true, style,
                        0x00000000, 0x00000000, 0x00000000, 0x48FFFFFF, 0x00000000,
                        0xFFFFFFFF, 0xE2E6EC, 0xFFC2C8D0, 0x80FFFFFF, 0x55FFFFFF,
                        0x2A000000, 0x55FFFFFF, 0x44000000,
                        0xFF78808C, 0xFF2C313A, 0xFFDADFE6, 0xFF5A626E,
                        0xFF0A0D12, 0xCC0D1016,
                        0xD9000000, 3.2f, false);
            } else {
                return new Palette(false, style,
                        0x00000000, 0x00000000, 0x00000000, 0x40000000, 0x00000000,
                        0xFF111216, 0xFF33363E, 0xFF4F535C, 0x70000000, 0x4A000000,
                        0x22FFFFFF, 0x4D000000, 0x48FFFFFF,
                        0xFFC6CED7, 0xFF555C66, 0xFFF4F6F9, 0xFF787F8A,
                        0xFF20252E, 0xC81B1F27,
                        0xCCFFFFFF, 3.0f, false);
            }
        }
        // SOLID — Ayana's signature Light Slate / Obsidian Dark
        if (isDark) {
            return new Palette(true, style,
                    0xFF232832, 0xFF1A1E25, 0xFF111318, 0xFF2F3642, 0x2AFFFFFF,
                    0xFFF1F3F6, 0xFF9EA5AF, 0xFF727A86, 0xFF586270, 0xFF464F5C,
                    0xFF1D222A, 0xFF38404D, 0xFF1E232C,
                    0xFF5E6775, 0xFF222730, 0xFFBFC7D2, 0xFF434B57,
                    0xFF0A0C10, 0xD20C0E12,
                    0, 0f, true);
        } else {
            return new Palette(false, style,
                    0xFFFAFBFD, 0xFFF4F6F9, 0xFFE6EBF0, 0xFFC2C9D2, 0xE6FFFFFF,
                    0xFF1A1A1E, 0xFF63686E, 0xFF848A92, 0xFF9AA3AE, 0xFFAEB6C0,
                    0xFFEDF0F4, 0xFFBCC4CE, 0xFFF6F8FB,
                    0xFFBCC4CE, 0xFF4E545E, 0xFFECEFF3, 0xFF717884,
                    0xFF20242C, 0xCC1C1F26,
                    0, 0f, true);
        }
    }

    private static Bitmap cachedMoon;
    private static int[] cachedEarthPixels;
    private static int cachedEarthW;
    private static int cachedEarthH;
    private static Bitmap cachedEarthGlobe;
    private static String cachedEarthKey;
    private static Typeface cachedDisplayFont;
    private static Typeface cachedMonoFont;

    private WidgetRenderer() {}

    private static synchronized void ensureAssets(Context ctx) {
        if (cachedMoon == null) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            cachedMoon = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.moon_sphere, opts);
        }
        if (cachedEarthPixels == null) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap earth = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.earth_day, opts);
            if (earth != null) {
                cachedEarthW = earth.getWidth();
                cachedEarthH = earth.getHeight();
                cachedEarthPixels = new int[cachedEarthW * cachedEarthH];
                earth.getPixels(cachedEarthPixels, 0, cachedEarthW, 0, 0, cachedEarthW, cachedEarthH);
                earth.recycle();
            }
        }
        if (cachedDisplayFont == null) {
            try {
                cachedDisplayFont = ctx.getResources().getFont(R.font.space_grotesk);
            } catch (Throwable t) {
                cachedDisplayFont = Typeface.SANS_SERIF;
            }
        }
        if (cachedMonoFont == null) {
            try {
                cachedMonoFont = ctx.getResources().getFont(R.font.jetbrains_mono);
            } catch (Throwable t) {
                cachedMonoFont = Typeface.MONOSPACE;
            }
        }
    }

    public static Bitmap render(Context ctx, AstronomyEngine.CelestialSnapshot snap,
                                LayoutMode mode, int widthPx, int heightPx,
                                boolean isDark, Prefs.ThemeStyle style) {
        ensureAssets(ctx);
        Palette pal = paletteFor(isDark, style);

        int w = Math.max(420, Math.min(1260, widthPx));
        int h = Math.max(260, Math.min(1440, heightPx));

        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        if (mode == LayoutMode.HORIZONTAL) {
            drawHorizontal(canvas, w, h, snap, pal);
        } else {
            drawVertical(canvas, w, h, snap, pal);
        }
        return bitmap;
    }

    private static Paint makeDisplayPaint(float size, int color, boolean bold, Palette pal) {
        Paint p = new Paint();
        p.setTypeface(bold ? Typeface.create(cachedDisplayFont, Typeface.BOLD) : cachedDisplayFont);
        p.setTextSize(size);
        p.setColor(color);
        p.setFlags(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        p.setHinting(Paint.HINTING_ON);
        if (pal.textShadowRadius > 0f) {
            p.setShadowLayer(pal.textShadowRadius, 0f, 1f, pal.textShadowColor);
        }
        return p;
    }

    private static Paint makeMonoPaint(float size, int color, boolean bold, Palette pal) {
        Paint p = new Paint();
        p.setTypeface(bold ? Typeface.create(cachedMonoFont, Typeface.BOLD) : cachedMonoFont);
        p.setTextSize(size);
        p.setColor(color);
        p.setFlags(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        p.setHinting(Paint.HINTING_ON);
        p.setFontFeatureSettings("tnum");
        if (pal.textShadowRadius > 0f) {
            p.setShadowLayer(pal.textShadowRadius, 0f, 1f, pal.textShadowColor);
        }
        return p;
    }

    private static RectF drawCardShell(Canvas canvas, int w, int h, float scale, Palette pal) {
        if (pal.drawOuterFrame) {
            RectF outerRect = new RectF(2f * scale, 2f * scale, w - 2f * scale, h - 2f * scale);
            float outerR = 44f * scale;
            Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            outerPaint.setShader(new LinearGradient(0f, 0f, w, h,
                    pal.outerRim, pal.cardBottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(outerRect, outerR, outerR, outerPaint);

            Paint outerStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            outerStroke.setStyle(Paint.Style.STROKE);
            outerStroke.setStrokeWidth(Math.max(1f, 2f * scale));
            outerStroke.setColor(pal.hairline);
            canvas.drawRoundRect(outerRect, outerR, outerR, outerStroke);

            float inset = 14f * scale;
            RectF inner = new RectF(inset, inset, w - inset, h - inset);
            float innerR = 34f * scale;
            Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            cardPaint.setShader(new LinearGradient(0f, inner.top, 0f, inner.bottom,
                    pal.cardTop, pal.cardBottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(inner, innerR, innerR, cardPaint);

            Paint bevel = new Paint(Paint.ANTI_ALIAS_FLAG);
            bevel.setStyle(Paint.Style.STROKE);
            bevel.setStrokeWidth(Math.max(1f, 1.6f * scale));
            bevel.setColor(pal.bevelHighlight);
            canvas.drawRoundRect(inner, innerR, innerR, bevel);
            return inner;
        } else {
            // TRANSPARENT mode: crisp subtle hairline border only
            RectF inner = new RectF(3f * scale, 3f * scale, w - 3f * scale, h - 3f * scale);
            Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(1f, 1.3f * scale));
            border.setColor(pal.hairline);
            canvas.drawRoundRect(inner, 32f * scale, 32f * scale, border);
            return inner;
        }
    }

    // ==================== HORIZONTAL 2x4 (LANDSCAPE) ====================

    private static void drawHorizontal(Canvas canvas, int w, int h,
                                       AstronomyEngine.CelestialSnapshot snap, Palette pal) {
        float scale = Math.min(w / 1200f, h / 580f);
        RectF inner = drawCardShell(canvas, w, h, scale, pal);

        float midX = w * 0.5f;
        Paint divPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        divPaint.setColor(pal.hairline);
        divPaint.setStrokeWidth(Math.max(1f, 1.5f * scale));
        canvas.drawLine(midX, inner.top + 26f * scale, midX, inner.bottom - 26f * scale, divPaint);

        RectF leftRect = new RectF(inner.left, inner.top, midX, inner.bottom);
        RectF rightRect = new RectF(midX, inner.top, inner.right, inner.bottom);
        drawLunarPanel(canvas, leftRect, snap, scale, pal, false);
        drawSolarPanel(canvas, rightRect, snap, scale, pal, false);
        drawSyncButton(canvas, inner.right - 46f * scale, inner.top + 29f * scale, scale, pal);
    }

    // ==================== VERTICAL 4x2 (PORTRAIT) ====================

    private static void drawVertical(Canvas canvas, int w, int h,
                                     AstronomyEngine.CelestialSnapshot snap, Palette pal) {
        float scale = Math.min(w / 620f, h / 1180f);
        RectF inner = drawCardShell(canvas, w, h, scale, pal);

        float midY = (inner.top + inner.bottom) * 0.5f;
        Paint divPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        divPaint.setColor(pal.hairline);
        divPaint.setStrokeWidth(Math.max(1f, 1.5f * scale));
        canvas.drawLine(inner.left + 26f * scale, midY, inner.right - 26f * scale, midY, divPaint);

        RectF topRect = new RectF(inner.left, inner.top, inner.right, midY);
        RectF botRect = new RectF(inner.left, midY, inner.right, inner.bottom);
        drawLunarPanel(canvas, topRect, snap, scale, pal, true);
        drawSolarPanel(canvas, botRect, snap, scale, pal, true);
        drawSyncButton(canvas, inner.right - 40f * scale, inner.top + 29f * scale, scale, pal);
    }

    // ==================== LUNAR PANEL ====================

    private static void drawLunarPanel(Canvas canvas, RectF p,
                                       AstronomyEngine.CelestialSnapshot snap,
                                       float s, Palette pal, boolean isVert) {
        float padX = (isVert ? 26f : 32f) * s;
        float x0 = p.left + padX;
        float xR = p.right - padX;

        Paint eyebrowP = makeMonoPaint((isVert ? 15.5f : 16f) * s, pal.secondaryInk, false, pal);
        eyebrowP.setLetterSpacing(0.08f);
        Paint titleP = makeDisplayPaint((isVert ? 36f : 37f) * s, pal.primaryInk, true, pal);
        Paint subP = makeDisplayPaint((isVert ? 18.5f : 18.5f) * s, pal.secondaryInk, false, pal);
        Paint pillTextP = makeMonoPaint((isVert ? 12.8f : 13.0f) * s, pal.secondaryInk, false, pal);
        pillTextP.setLetterSpacing(0.05f);

        canvas.drawText("LUNAR MOVEMENT", x0, p.top + 48f * s, eyebrowP);

        float pillLeft = drawTogglePill(canvas, xR, p.top + 82f * s,
                "WANING", "WAXING", !snap.isWaxing, s, pillTextP, pal);

        String periodTitle = snap.isWaxing ? "WAXING PERIOD" : "WANING PERIOD";
        drawFittedText(canvas, periodTitle, x0, p.top + 95f * s, pillLeft - x0 - 12f * s, titleP);

        String subText = String.format(Locale.US, "%s • %d%% Illuminated",
                snap.moonPhaseName, Math.round(snap.moonIlluminationPct));
        canvas.drawText(subText, x0, p.top + 126f * s, subP);

        // Center Moon Orb
        float orbTop = p.top + 142f * s;
        float orbBot = p.bottom - 90f * s;
        float cx = p.centerX();
        float cy = (orbTop + orbBot) * 0.5f;
        float moonR = Math.min((orbBot - orbTop) * 0.36f, (p.width() - padX * 2f) * 0.23f);

        drawMoonOrb(canvas, cx, cy, moonR, snap.moonPhaseFraction, pal);

        // Bottom 3-column metrics (LEFT | CENTER | RIGHT aligned)
        Paint mHdrP = makeMonoPaint((isVert ? 13.5f : 14f) * s, pal.secondaryInk, false, pal);
        mHdrP.setLetterSpacing(0.04f);
        Paint mValP = makeMonoPaint((isVert ? 21.5f : 22f) * s, pal.primaryInk, true, pal);

        drawThreeColumnMetrics(canvas, x0, xR, p.bottom - 52f * s, p.bottom - 20f * s, mHdrP, mValP,
                new String[]{snap.nextMajorPhaseLabel + ":", "MOONRISE:", "MOONSET:"},
                new String[]{snap.nextMajorPhaseText, snap.moonriseText, snap.moonsetText});
    }

    // ==================== SOLAR & EARTH PANEL ====================

    private static void drawSolarPanel(Canvas canvas, RectF p,
                                       AstronomyEngine.CelestialSnapshot snap,
                                       float s, Palette pal, boolean isVert) {
        float padX = (isVert ? 26f : 32f) * s;
        float x0 = p.left + padX;
        float xR = p.right - padX;

        Paint eyebrowP = makeMonoPaint((isVert ? 15.5f : 16f) * s, pal.secondaryInk, false, pal);
        eyebrowP.setLetterSpacing(0.08f);
        Paint titleP = makeDisplayPaint((isVert ? 36f : 37f) * s, pal.primaryInk, true, pal);
        Paint subP = makeDisplayPaint((isVert ? 18.0f : 18.0f) * s, pal.secondaryInk, false, pal);
        Paint pillTextP = makeMonoPaint((isVert ? 11.2f : 11.5f) * s, pal.secondaryInk, false, pal);
        pillTextP.setLetterSpacing(0.03f);

        canvas.drawText("SOLAR & EARTH MOVEMENT", x0, p.top + 48f * s, eyebrowP);

        float pillLeft = drawTogglePill(canvas, xR, p.top + 82f * s,
                "UTTARAYANA", "DAKSHINAYANA", snap.isUttarayana, s, pillTextP, pal);

        String ayanaTitle = snap.isUttarayana ? "UTTARAYANA" : "DAKSHINAYANA";
        drawFittedText(canvas, ayanaTitle, x0, p.top + 95f * s, pillLeft - x0 - 10f * s, titleP);

        String dirLabel = snap.isUttarayana ? "Northward Journey" : "Southward Journey";
        String subText = String.format(Locale.US, "Live Position • %s • %+.1f°",
                dirLabel, snap.sunDeclinationDeg);
        drawFittedText(canvas, subText, x0, p.top + 126f * s, p.width() - padX * 2f, subP);

        // Clean Location Chip [ 📍 Bengaluru, KA ]
        String chipLabel = formatShortCity(snap.locationLabel);
        drawLocationChip(canvas, x0, p.top + 142f * s, chipLabel, s, pal);

        // Center Earth Globe
        float orbTop = p.top + 186f * s;
        float orbBot = p.bottom - 90f * s;
        float cx = p.centerX();
        float cy = (orbTop + orbBot) * 0.5f;
        float earthR = Math.min((orbBot - orbTop) * 0.37f, (p.width() - padX * 2f) * 0.23f);

        drawEarthGlobe(canvas, cx, cy, earthR, snap, s, pal);

        // Bottom 3-column solar metrics
        Paint mHdrP = makeMonoPaint((isVert ? 13.5f : 14f) * s, pal.secondaryInk, false, pal);
        mHdrP.setLetterSpacing(0.04f);
        Paint mValP = makeMonoPaint((isVert ? 21.5f : 22f) * s, pal.primaryInk, true, pal);

        drawThreeColumnMetrics(canvas, x0, xR, p.bottom - 52f * s, p.bottom - 20f * s, mHdrP, mValP,
                new String[]{"SUNRISE:", "SUNSET:", "DAYLIGHT:"},
                new String[]{snap.sunriseText, snap.sunsetText, snap.daylightText});
    }

    private static String formatShortCity(String full) {
        if (full == null) return "Bengaluru, KA";
        if (full.startsWith("Bengaluru")) return "Bengaluru, KA";
        if (full.startsWith("Mysuru")) return "Mysuru, KA";
        int comma = full.indexOf(',');
        if (comma > 0 && full.length() > 16) return full.substring(0, comma);
        return full;
    }

    // ==================== AYANA MOON ORB ====================

    private static void drawMoonOrb(Canvas canvas, float cx, float cy, float radius,
                                    double phaseFraction, Palette pal) {
        float orbitR = radius * 1.24f;

        // Outer subtle dot-matrix arcs (Ayana signature detail)
        Paint dotP = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotP.setColor(pal.dotMatrix);
        int dotCount = 72;
        for (int i = 0; i < dotCount; i++) {
            float deg = i * (360f / dotCount);
            boolean topArc = (deg >= 275f && deg <= 355f) || (deg >= 5f && deg <= 85f);
            boolean botArc = (deg >= 105f && deg <= 175f);
            if (topArc || botArc) {
                double rad = Math.toRadians(deg);
                float dx = cx + (float) (orbitR * 1.07f * Math.cos(rad));
                float dy = cy + (float) (orbitR * 1.07f * Math.sin(rad));
                canvas.drawCircle(dx, dy, Math.max(1.1f, radius * 0.012f), dotP);
            }
        }

        // Main orbital ring
        Paint ringP = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringP.setStyle(Paint.Style.STROKE);
        ringP.setStrokeWidth(Math.max(1.2f, radius * 0.015f));
        ringP.setColor(pal.orbitLine);
        canvas.drawCircle(cx, cy, orbitR, ringP);

        // Cardinal tick marks
        float tickLen = radius * 0.075f;
        int[] cardinals = {0, 90, 180, 270};
        for (int deg : cardinals) {
            double rad = Math.toRadians(deg);
            float inner = orbitR + radius * 0.09f;
            float outer = inner + tickLen;
            canvas.drawLine(
                    cx + (float) (inner * Math.cos(rad)), cy + (float) (inner * Math.sin(rad)),
                    cx + (float) (outer * Math.cos(rad)), cy + (float) (outer * Math.sin(rad)),
                    ringP);
        }

        // Highlighted partial arc showing elapsed cycle
        Paint arcP = new Paint(Paint.ANTI_ALIAS_FLAG);
        arcP.setStyle(Paint.Style.STROKE);
        arcP.setStrokeWidth(Math.max(2f, radius * 0.028f));
        arcP.setColor(pal.primaryInk);
        arcP.setAlpha(pal.isDark ? 150 : 120);
        float sweep = (float) Math.max(0.05, Math.min(0.95, phaseFraction)) * 360f;
        canvas.drawArc(new RectF(cx - orbitR, cy - orbitR, cx + orbitR, cy + orbitR),
                -90f, sweep, false, arcP);

        // 4 miniature phase indicator orbs along the orbit ring
        double[][] nodes = {{140.0, 0.0}, {312.0, 0.5}, {0.0, 0.95}, {50.0, 0.5}};
        for (double[] n : nodes) {
            double rad = Math.toRadians(n[0]);
            double frac = n[1];
            float nx = cx + (float) (orbitR * Math.cos(rad));
            float ny = cy + (float) (orbitR * Math.sin(rad));
            float nr = radius * 0.092f;

            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setColor(frac > 0.7 ? (pal.isDark ? pal.landLight : Color.WHITE) : pal.oceanLight);
            canvas.drawCircle(nx, ny, nr, fill);

            if (frac >= 0.2 && frac <= 0.8) {
                canvas.save();
                Path cp = new Path();
                cp.addCircle(nx, ny, nr, Path.Direction.CW);
                canvas.clipPath(cp);
                Paint halfP = new Paint(Paint.ANTI_ALIAS_FLAG);
                halfP.setColor(pal.oceanDark);
                halfP.setAlpha(185);
                canvas.drawRect(nx - nr, ny - nr, nx, ny + nr, halfP);
                canvas.restore();
            } else if (frac < 0.1) {
                fill.setColor(pal.secondaryInk);
                canvas.drawCircle(nx, ny, nr * 0.92f, fill);
            }
            Paint nStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            nStroke.setStyle(Paint.Style.STROKE);
            nStroke.setStrokeWidth(Math.max(1f, radius * 0.012f));
            nStroke.setColor(pal.orbitLine);
            canvas.drawCircle(nx, ny, nr, nStroke);
        }

        // Drop shadow behind Moon sphere (omitted on transparent to avoid halo)
        if (pal.drawOuterFrame) {
            Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
            sh.setShader(new RadialGradient(cx, cy + radius * 0.06f, radius * 1.12f,
                    new int[]{Color.argb(pal.isDark ? 90 : 48, 18, 22, 28), Color.TRANSPARENT},
                    new float[]{0.75f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy + radius * 0.05f, radius * 1.12f, sh);
        }

        // Clipped Ayana Moon sphere + real phase terminator shadow
        canvas.save();
        Path clip = new Path();
        clip.addCircle(cx, cy, radius, Path.Direction.CW);
        canvas.clipPath(clip);

        if (cachedMoon != null && !cachedMoon.isRecycled()) {
            RectF dst = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
            canvas.drawBitmap(cachedMoon, null, dst,
                    new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
        }
        drawLunarPhaseShadow(canvas, cx, cy, radius, phaseFraction, pal.moonShadow);

        // Soft rim vignette for 3D depth
        Paint vig = new Paint(Paint.ANTI_ALIAS_FLAG);
        vig.setShader(new RadialGradient(cx, cy, radius,
                new int[]{Color.TRANSPARENT, Color.TRANSPARENT,
                        Color.argb(pal.isDark ? 72 : 44, 20, 24, 30)},
                new float[]{0f, 0.80f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, vig);
        canvas.restore();

        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(0.9f, radius * 0.01f));
        rim.setColor(pal.hairline);
        rim.setAlpha(190);
        canvas.drawCircle(cx, cy, radius, rim);

        // Single restrained Signal Red dot riding on orbit
        double actRad = Math.toRadians(-90.0 + phaseFraction * 360.0);
        float ax = cx + (float) (orbitR * Math.cos(actRad));
        float ay = cy + (float) (orbitR * Math.sin(actRad));
        Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        halo.setColor(pal.isDark ? 0xFF14181E : 0xFFF4F6F9);
        canvas.drawCircle(ax, ay, radius * 0.062f, halo);
        Paint red = new Paint(Paint.ANTI_ALIAS_FLAG);
        red.setColor(COL_SIGNAL_RED);
        canvas.drawCircle(ax, ay, radius * 0.040f, red);
    }

    private static void drawLunarPhaseShadow(Canvas canvas, float cx, float cy, float r,
                                             double phaseFraction, int shadowColor) {
        double p = phaseFraction - Math.floor(phaseFraction);
        if (Math.abs(p - 0.5) < 0.015) return;

        Paint shadowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadowP.setColor(shadowColor);
        shadowP.setStyle(Paint.Style.FILL);

        if (p < 0.015 || p > 0.985) {
            canvas.drawCircle(cx, cy, r, shadowP);
            return;
        }

        double angle = p * 2.0 * Math.PI;
        float termX = (float) (Math.cos(angle) * r);
        boolean isWaxing = p < 0.5;
        Path path = new Path();
        int steps = 48;
        double startDeg = isWaxing ? 90.0 : -90.0;
        double endDeg = isWaxing ? 270.0 : 90.0;
        for (int i = 0; i <= steps; i++) {
            double rad = Math.toRadians(startDeg + (endDeg - startDeg) * (i / (double) steps));
            float x = cx + (float) (r * Math.cos(rad));
            float y = cy + (float) (r * Math.sin(rad));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        for (int i = steps; i >= 0; i--) {
            double rad = Math.toRadians(startDeg + (endDeg - startDeg) * (i / (double) steps));
            float y = cy + (float) (r * Math.sin(rad));
            float xf = (float) Math.abs(Math.cos(rad));
            float x = isWaxing ? (cx + termX * xf) : (cx - termX * xf);
            path.lineTo(x, y);
        }
        path.close();
        canvas.drawPath(path, shadowP);
    }

    // ==================== AYANA EARTH GLOBE ====================

    private static void drawEarthGlobe(Canvas canvas, float cx, float cy, float radius,
                                       AstronomyEngine.CelestialSnapshot snap,
                                       float s, Palette pal) {
        double tiltDeg = snap.isUttarayana ? -18.0 : 18.0;
        double tiltRad = Math.toRadians(tiltDeg);
        float orbitR = radius * 1.24f;

        Paint axisP = new Paint(Paint.ANTI_ALIAS_FLAG);
        axisP.setColor(pal.orbitLine);
        axisP.setStrokeWidth(Math.max(1.5f, radius * 0.02f));
        axisP.setStyle(Paint.Style.STROKE);

        float axIn = radius * 1.03f;
        float axOut = radius * 1.19f;
        float axDx = (float) Math.sin(tiltRad);
        float axDy = (float) -Math.cos(tiltRad);
        canvas.drawLine(cx + axDx * axIn, cy + axDy * axIn, cx + axDx * axOut, cy + axDy * axOut, axisP);
        canvas.drawLine(cx - axDx * axIn, cy - axDy * axIn, cx - axDx * axOut, cy - axDy * axOut, axisP);

        // Left orbital arc
        Paint orbP = new Paint(Paint.ANTI_ALIAS_FLAG);
        orbP.setColor(pal.orbitLine);
        orbP.setStrokeWidth(Math.max(1.1f, radius * 0.013f));
        orbP.setStyle(Paint.Style.STROKE);
        canvas.drawArc(new RectF(cx - orbitR, cy - orbitR, cx + orbitR, cy + orbitR),
                195f, 165f, false, orbP);

        // Right-hand precision ruler-tick Ayana journey arc
        float tickArcR = orbitR * 1.06f;
        float startDeg = -52f;
        float sweepDeg = 104f;
        Paint tArcP = new Paint(Paint.ANTI_ALIAS_FLAG);
        tArcP.setColor(pal.orbitLine);
        tArcP.setStrokeWidth(Math.max(1.3f, radius * 0.017f));
        tArcP.setStyle(Paint.Style.STROKE);
        canvas.drawArc(new RectF(cx - tickArcR, cy - tickArcR, cx + tickArcR, cy + tickArcR),
                startDeg, sweepDeg, false, tArcP);

        // Directional arrowhead (down = Dakshinayana, up = Uttarayana)
        float arrowDeg = snap.isUttarayana ? startDeg : (startDeg + sweepDeg);
        double arrowRad = Math.toRadians(arrowDeg);
        float tipX = cx + (float) (tickArcR * Math.cos(arrowRad));
        float tipY = cy + (float) (tickArcR * Math.sin(arrowRad));
        float dirSign = snap.isUttarayana ? -1f : 1f;
        float tanX = (float) (-Math.sin(arrowRad) * dirSign);
        float tanY = (float) (Math.cos(arrowRad) * dirSign);
        float normX = (float) Math.cos(arrowRad);
        float normY = (float) Math.sin(arrowRad);
        float aLen = radius * 0.09f;
        float aWid = radius * 0.048f;
        Path arrow = new Path();
        arrow.moveTo(tipX + tanX * aLen * 0.55f, tipY + tanY * aLen * 0.55f);
        arrow.lineTo(tipX - tanX * aLen * 0.45f + normX * aWid, tipY - tanY * aLen * 0.45f + normY * aWid);
        arrow.lineTo(tipX - tanX * aLen * 0.45f - normX * aWid, tipY - tanY * aLen * 0.45f - normY * aWid);
        arrow.close();
        Paint arrowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        arrowP.setColor(pal.orbitLine);
        canvas.drawPath(arrow, arrowP);

        // 28 ruler ticks tracking active Ayana progress
        Paint tickP = new Paint(Paint.ANTI_ALIAS_FLAG);
        tickP.setStyle(Paint.Style.STROKE);
        tickP.setStrokeWidth(Math.max(1f, radius * 0.012f));
        int ticks = 28;
        for (int i = 0; i <= ticks; i++) {
            float frac = i / (float) ticks;
            double rad = Math.toRadians(startDeg + sweepDeg * frac);
            boolean major = (i % 7 == 0);
            float inner = tickArcR + radius * 0.028f;
            float outer = inner + radius * (major ? 0.075f : 0.042f);
            boolean lit = snap.isUttarayana
                    ? ((1f - frac) <= snap.ayanaProgress)
                    : (frac <= snap.ayanaProgress);
            tickP.setColor(lit ? pal.primaryInk : pal.dotMatrix);
            canvas.drawLine(
                    cx + (float) (inner * Math.cos(rad)), cy + (float) (inner * Math.sin(rad)),
                    cx + (float) (outer * Math.cos(rad)), cy + (float) (outer * Math.sin(rad)),
                    tickP);
        }

        // Incoming solar vector arrow from the left
        float rX0 = cx - radius * 1.48f;
        float rX1 = cx - radius * 1.07f;
        float rSlope = snap.isUttarayana ? radius * 0.19f : -radius * 0.19f;
        float rY0 = cy + rSlope;
        float rY1 = cy + rSlope * 0.25f;
        Paint rayP = new Paint(Paint.ANTI_ALIAS_FLAG);
        rayP.setShader(new LinearGradient(rX0, rY0, rX1, rY1,
                Color.TRANSPARENT, pal.orbitLine, Shader.TileMode.CLAMP));
        rayP.setStrokeWidth(Math.max(1.6f, radius * 0.018f));
        canvas.drawLine(rX0, rY0, rX1, rY1, rayP);
        double rAng = Math.atan2(rY1 - rY0, rX1 - rX0);
        float rl = radius * 0.08f, rw = radius * 0.042f;
        Path rTip = new Path();
        rTip.moveTo(rX1, rY1);
        rTip.lineTo(rX1 - (float) (rl * Math.cos(rAng) - rw * Math.sin(rAng)),
                rY1 - (float) (rl * Math.sin(rAng) + rw * Math.cos(rAng)));
        rTip.lineTo(rX1 - (float) (rl * Math.cos(rAng) + rw * Math.sin(rAng)),
                rY1 - (float) (rl * Math.sin(rAng) - rw * Math.cos(rAng)));
        rTip.close();
        canvas.drawPath(rTip, arrowP);

        // Soft drop shadow beneath globe
        if (pal.drawOuterFrame) {
            Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
            sh.setShader(new RadialGradient(cx, cy + radius * 0.06f, radius * 1.12f,
                    new int[]{Color.argb(pal.isDark ? 92 : 48, 18, 22, 28), Color.TRANSPARENT},
                    new float[]{0.75f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy + radius * 0.05f, radius * 1.12f, sh);
        }

        // Ray-cast NASA monochrome Earth globe (cached across dual widgets & theme switches)
        double viewLatDeg = Math.max(-25.0, Math.min(42.0, snap.lat));
        double viewLonDeg = snap.lon;
        int d = Math.min(256, Math.max(96, Math.round(radius * 2f)));
        Bitmap globe = getCachedEarthGlobe(d, viewLatDeg, viewLonDeg,
                snap.subsolarLatDeg, snap.subsolarLonDeg, tiltDeg, pal);
        RectF dstGlobe = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        canvas.drawBitmap(globe, null, dstGlobe,
                new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));

        // Crisp 1px outer globe stroke
        Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
        outer.setStyle(Paint.Style.STROKE);
        outer.setStrokeWidth(Math.max(0.9f, radius * 0.01f));
        outer.setColor(pal.hairline);
        outer.setAlpha(195);
        canvas.drawCircle(cx, cy, radius, outer);

        // Iconic white-ringed Signal Red Bengaluru pin directly on Southern India
        float[] pin = projectPoint(snap.lat, snap.lon, viewLatDeg, viewLonDeg, tiltDeg, radius);
        if (pin != null) {
            float px = cx + pin[0];
            float py = cy + pin[1];
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setColor(Color.WHITE);
            canvas.drawCircle(px, py, radius * 0.075f, ring);
            Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
            dot.setColor(COL_SIGNAL_RED);
            canvas.drawCircle(px, py, radius * 0.046f, dot);
        }
    }

    private static float[] projectPoint(double latDeg, double lonDeg,
                                        double vLatDeg, double vLonDeg, double tiltDeg, float radius) {
        double lat = Math.toRadians(latDeg);
        double dLon = Math.toRadians(lonDeg - vLonDeg);
        double vLat = Math.toRadians(vLatDeg);
        double x = Math.cos(lat) * Math.sin(dLon);
        double y = Math.sin(lat);
        double z = Math.cos(lat) * Math.cos(dLon);
        double yCam = y * Math.cos(vLat) - z * Math.sin(vLat);
        double zCam = y * Math.sin(vLat) + z * Math.cos(vLat);
        if (zCam <= 0) return null;
        double tr = Math.toRadians(tiltDeg);
        double rx = x * Math.cos(tr) + yCam * Math.sin(tr);
        double ry = -x * Math.sin(tr) + yCam * Math.cos(tr);
        return new float[]{(float) (rx * radius), (float) (-ry * radius)};
    }

    private static synchronized Bitmap getCachedEarthGlobe(int size, double viewLatDeg, double viewLonDeg,
                                                           double subsolarLatDeg, double subsolarLonDeg,
                                                           double tiltDeg, Palette pal) {
        String key = size
                + "|" + Math.round(viewLatDeg * 2.0)
                + "|" + Math.round(viewLonDeg * 2.0)
                + "|" + Math.round(subsolarLatDeg * 2.0)
                + "|" + Math.round(subsolarLonDeg)
                + "|" + Math.round(tiltDeg)
                + "|" + (pal.isDark ? "D" : "L");
        if (cachedEarthGlobe != null && !cachedEarthGlobe.isRecycled() && key.equals(cachedEarthKey)) {
            return cachedEarthGlobe;
        }
        Bitmap fresh = renderAyanaEarth(size, viewLatDeg, viewLonDeg,
                subsolarLatDeg, subsolarLonDeg, tiltDeg, pal);
        cachedEarthGlobe = fresh;
        cachedEarthKey = key;
        return fresh;
    }

    private static Bitmap renderAyanaEarth(int size, double viewLatDeg, double viewLonDeg,
                                           double subsolarLatDeg, double subsolarLonDeg,
                                           double tiltDeg, Palette pal) {
        Bitmap dst = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        if (cachedEarthPixels == null) return dst;

        int ew = cachedEarthW;
        int eh = cachedEarthH;
        int[] src = cachedEarthPixels;
        int[] out = new int[size * size];

        double vLat = Math.toRadians(viewLatDeg);
        double vLon = Math.toRadians(viewLonDeg);
        double cosV = Math.cos(vLat), sinV = Math.sin(vLat);
        double tr = Math.toRadians(tiltDeg);
        double cosT = Math.cos(tr), sinT = Math.sin(tr);

        double sLat = Math.toRadians(subsolarLatDeg);
        double sLon = Math.toRadians(subsolarLonDeg) - vLon;
        double sxV = Math.cos(sLat) * Math.sin(sLon);
        double syV = Math.sin(sLat);
        double szV = Math.cos(sLat) * Math.cos(sLon);

        float half = size * 0.5f;
        float invR = 1.0f / half;

        // Subtle high-contrast silver-slate tonal stops inspired by Ayana hero mockup
        double oceanDay = pal.isDark ? 98.0 : 186.0;
        double oceanNight = pal.isDark ? 36.0 : 62.0;
        double landDay = pal.isDark ? 196.0 : 238.0;
        double landNight = pal.isDark ? 68.0 : 108.0;

        for (int y = 0; y < size; y++) {
            double ny = (y + 0.5 - half) * invR;
            double yUp = -ny;
            int row = y * size;
            for (int x = 0; x < size; x++) {
                double nx = (x + 0.5 - half) * invR;
                double r2 = nx * nx + ny * ny;
                if (r2 > 1.0) continue;

                double nz = Math.sqrt(1.0 - r2);
                // Undo visual axial tilt rotation
                double ux = nx * cosT - yUp * sinT;
                double uy = nx * sinT + yUp * cosT;

                double ex = ux;
                double ey = uy * cosV + nz * sinV;
                double ez = -uy * sinV + nz * cosV;

                double lat = Math.asin(Math.max(-1.0, Math.min(1.0, ey)));
                double lon = Math.atan2(ex, ez) + vLon;

                double u = (lon / (2.0 * Math.PI)) + 0.5;
                u -= Math.floor(u);
                double v = 0.5 - (lat / Math.PI);

                int tx = (int) (u * (ew - 1));
                int ty = (int) Math.max(0, Math.min(eh - 1, v * (eh - 1)));
                int col = src[ty * ew + tx];
                int r = (col >>> 16) & 0xFF;
                int g = (col >>> 8) & 0xFF;
                int b = col & 0xFF;

                double luma = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
                boolean isOcean = (b > r * 1.15 && b > g * 1.02 && b > 52);

                double dot = ex * sxV + ey * syV + ez * szV;
                // Crisp smooth terminator blend
                double blend = Math.max(0.0, Math.min(1.0, (dot + 0.025) / 0.065));
                blend = blend * blend * (3.0 - 2.0 * blend);

                double baseGray;
                if (isOcean) {
                    baseGray = oceanNight * (1.0 - blend) + oceanDay * blend;
                    baseGray += (luma - 0.35) * 28.0; // subtle clouds over ocean
                } else {
                    baseGray = landNight * (1.0 - blend) + landDay * blend;
                    baseGray += (luma - 0.55) * 52.0; // crisp mountain/desert relief
                }

                // Soft spherical shading + subtle crisp terminator edge glint
                double sphereLight = 0.84 + 0.22 * nz;
                baseGray *= sphereLight;
                double termGlint = Math.exp(-(dot * dot) / 0.0005);
                baseGray += (pal.isDark ? 34.0 : 28.0) * termGlint;

                // Subtle specular top-left sheen
                double spx = nx + 0.35, spy = ny + 0.35;
                double spec = Math.max(0.0, 1.0 - Math.sqrt(spx * spx + spy * spy) / 0.9);
                baseGray += spec * spec * 24.0;

                int vCol = clampByte(baseGray);
                // Slight cool slate blue-gray undertone matching Ayana mockup
                int rr = clampByte(vCol * 0.97);
                int gg = clampByte(vCol * 0.99);
                int bb = clampByte(vCol * 1.03);
                double edgeA = r2 > 0.975 ? Math.max(0.0, (1.0 - Math.sqrt(r2)) / 0.013) : 1.0;
                out[row + x] = (clampByte(edgeA * 255.0) << 24) | (rr << 16) | (gg << 8) | bb;
            }
        }
        dst.setPixels(out, 0, size, 0, 0, size, size);
        return dst;
    }

    // ==================== SHARED UI HELPERS ====================

    private static void drawFittedText(Canvas canvas, String text, float x, float baselineY,
                                       float maxWidth, Paint basePaint) {
        Paint p = new Paint(basePaint);
        float measured = p.measureText(text);
        if (measured > maxWidth && maxWidth > 20f) {
            p.setTextSize(Math.max(18f, basePaint.getTextSize() * (maxWidth / measured)));
        }
        canvas.drawText(text, x, baselineY, p);
    }

    private static float drawTogglePill(Canvas canvas, float rightX, float centerY,
                                        String leftLabel, String rightLabel,
                                        boolean leftActive, float s,
                                        Paint textPaint, Palette pal) {
        float dotR = 3.8f * s;
        float dotGap = 5.5f * s;
        float padX = 10f * s;
        float sepGap = 8.5f * s;

        Paint activeP = new Paint(textPaint);
        activeP.setFakeBoldText(true);
        activeP.setColor(pal.primaryInk);

        Paint inactiveP = new Paint(textPaint);
        inactiveP.setFakeBoldText(false);
        inactiveP.setColor(pal.secondaryInk);

        float leftW = (leftActive ? activeP : inactiveP).measureText(leftLabel)
                + (leftActive ? dotR * 2 + dotGap : 0f);
        float rightW = (!leftActive ? activeP : inactiveP).measureText(rightLabel)
                + (!leftActive ? dotR * 2 + dotGap : 0f);
        float pillW = padX + leftW + sepGap * 2 + rightW + padX;
        float pillH = 31f * s;
        float left = rightX - pillW;
        float top = centerY - pillH * 0.5f;

        RectF rect = new RectF(left, top, rightX, top + pillH);
        if (pal.pillFill != 0) {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(pal.pillFill);
            canvas.drawRoundRect(rect, 9.5f * s, 9.5f * s, bg);
        }
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, 1.2f * s));
        stroke.setColor(pal.pillStroke);
        canvas.drawRoundRect(rect, 9.5f * s, 9.5f * s, stroke);

        Paint redP = new Paint(Paint.ANTI_ALIAS_FLAG);
        redP.setColor(COL_SIGNAL_RED);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = centerY - (fm.ascent + fm.descent) * 0.5f;

        float curX = left + padX;
        if (leftActive) {
            canvas.drawCircle(curX + dotR, centerY, dotR, redP);
            curX += dotR * 2 + dotGap;
        }
        Paint lp = leftActive ? activeP : inactiveP;
        canvas.drawText(leftLabel, curX, baseline, lp);
        curX += lp.measureText(leftLabel) + sepGap;

        Paint sepP = new Paint(Paint.ANTI_ALIAS_FLAG);
        sepP.setColor(pal.hairline);
        sepP.setStrokeWidth(Math.max(1f, 1.2f * s));
        canvas.drawLine(curX, top + 7f * s, curX, top + pillH - 7f * s, sepP);
        curX += sepGap;

        if (!leftActive) {
            canvas.drawCircle(curX + dotR, centerY, dotR, redP);
            curX += dotR * 2 + dotGap;
        }
        Paint rp = !leftActive ? activeP : inactiveP;
        canvas.drawText(rightLabel, curX, baseline, rp);
        return left;
    }

    private static void drawLocationChip(Canvas canvas, float leftX, float topY,
                                         String label, float s, Palette pal) {
        Paint tp = makeDisplayPaint(15.5f * s, pal.primaryInk, false, pal);
        float textW = tp.measureText(label);
        float chipW = textW + 44f * s;
        float chipH = 33f * s;
        RectF rect = new RectF(leftX, topY, leftX + chipW, topY + chipH);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(pal.chipFill);
        canvas.drawRoundRect(rect, 11f * s, 11f * s, bg);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, 1.3f * s));
        stroke.setColor(pal.pillStroke);
        canvas.drawRoundRect(rect, 11f * s, 11f * s, stroke);

        // Pin icon
        float pinCx = leftX + 17f * s;
        float pinCy = topY + chipH * 0.44f;
        Paint pinP = new Paint(Paint.ANTI_ALIAS_FLAG);
        pinP.setColor(pal.primaryInk);
        Path pinPath = new Path();
        pinPath.addCircle(pinCx, pinCy, 5.0f * s, Path.Direction.CW);
        pinPath.moveTo(pinCx - 4.0f * s, pinCy + 2.1f * s);
        pinPath.lineTo(pinCx, pinCy + 8.9f * s);
        pinPath.lineTo(pinCx + 4.0f * s, pinCy + 2.1f * s);
        pinPath.close();
        canvas.drawPath(pinPath, pinP);
        Paint hole = new Paint(Paint.ANTI_ALIAS_FLAG);
        hole.setColor(pal.chipFill);
        canvas.drawCircle(pinCx, pinCy, 1.9f * s, hole);

        // City text
        Paint.FontMetrics fm = tp.getFontMetrics();
        float baseY = topY + chipH * 0.5f - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(label, leftX + 30f * s, baseY, tp);
    }

    /**
     * Visible monochrome double-loop sync button (matching the approved Nothing OS pill style)
     * tucked into the top-right corner headspace.
     */
    private static void drawSyncButton(Canvas canvas, float cx, float cy, float s, Palette pal) {
        float bw = 38f * s;
        float bh = 28f * s;
        RectF rect = new RectF(cx - bw * 0.5f, cy - bh * 0.5f, cx + bw * 0.5f, cy + bh * 0.5f);

        if (pal.pillFill != 0) {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(pal.pillFill);
            canvas.drawRoundRect(rect, 9f * s, 9f * s, bg);
        }
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1f, 1.3f * s));
        stroke.setColor(pal.pillStroke);
        canvas.drawRoundRect(rect, 9f * s, 9f * s, stroke);

        Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        lineP.setColor(pal.primaryInk);
        lineP.setStyle(Paint.Style.STROKE);
        lineP.setStrokeWidth(Math.max(1.4f, 1.9f * s));
        lineP.setStrokeCap(Paint.Cap.ROUND);
        if (pal.textShadowRadius > 0f) {
            lineP.setShadowLayer(pal.textShadowRadius * 0.6f, 0f, 1f, pal.textShadowColor);
        }

        Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillP.setColor(pal.primaryInk);
        fillP.setStyle(Paint.Style.FILL);

        float w = 9.5f * s;
        float h = 4.6f * s;
        float r = 3.2f * s;

        // Top loop line going right
        Path top = new Path();
        top.moveTo(cx - w, cy + 0.5f * s);
        top.lineTo(cx - w, cy - h + r);
        top.arcTo(new RectF(cx - w, cy - h, cx - w + 2f * r, cy - h + 2f * r), 180f, 90f, false);
        top.lineTo(cx + w - 2f * s, cy - h);
        canvas.drawPath(top, lineP);

        Path topHead = new Path();
        topHead.moveTo(cx + w + 1.2f * s, cy - h);
        topHead.lineTo(cx + w - 3.6f * s, cy - h - 3.2f * s);
        topHead.lineTo(cx + w - 3.6f * s, cy - h + 3.2f * s);
        topHead.close();
        canvas.drawPath(topHead, fillP);

        // Bottom loop line going left
        Path bot = new Path();
        bot.moveTo(cx + w, cy - 0.5f * s);
        bot.lineTo(cx + w, cy + h - r);
        bot.arcTo(new RectF(cx + w - 2f * r, cy + h - 2f * r, cx + w, cy + h), 0f, 90f, false);
        bot.lineTo(cx - w + 2f * s, cy + h);
        canvas.drawPath(bot, lineP);

        Path botHead = new Path();
        botHead.moveTo(cx - w - 1.2f * s, cy + h);
        botHead.lineTo(cx - w + 3.6f * s, cy + h - 3.2f * s);
        botHead.lineTo(cx - w + 3.6f * s, cy + h + 3.2f * s);
        botHead.close();
        canvas.drawPath(botHead, fillP);
    }

    private static void drawThreeColumnMetrics(Canvas canvas, float startX, float endX,
                                               float headerY, float valueY,
                                               Paint headerP, Paint valueP,
                                               String[] labels, String[] values) {
        for (int i = 0; i < 3; i++) {
            Paint.Align align;
            float ax;
            if (i == 0) {
                align = Paint.Align.LEFT;
                ax = startX;
            } else if (i == 1) {
                align = Paint.Align.CENTER;
                ax = (startX + endX) * 0.5f;
            } else {
                align = Paint.Align.RIGHT;
                ax = endX;
            }
            headerP.setTextAlign(align);
            valueP.setTextAlign(align);
            canvas.drawText(labels[i], ax, headerY, headerP);
            canvas.drawText(values[i], ax, valueY, valueP);
        }
        headerP.setTextAlign(Paint.Align.LEFT);
        valueP.setTextAlign(Paint.Align.LEFT);
    }

    private static int clampByte(double v) {
        if (v <= 0) return 0;
        if (v >= 255) return 255;
        return (int) Math.round(v);
    }
}
