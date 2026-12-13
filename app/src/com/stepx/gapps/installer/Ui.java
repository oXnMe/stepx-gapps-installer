package com.stepx.gapps.installer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 设计系统与控件工厂：Obsidian Titanium（深色）与 Swiss Ceramic（浅色）。
 *
 * 全部纯 Android Framework 代码绘制，零额外资源、零 AndroidX 依赖。
 * 视觉质感来自四件可维护的底层原语：
 *   1. 零分配大气底图（{@link Backdrop}）：柔和双色环境光 + 边缘渐隐微点阵；
 *   2. 顶边高光材质面（{@link SurfaceDrawable}）：纵向微渐变 + 1px 细描边 + 顶沿高光线；
 *   3. 清晰语义层级：正常态克制静谧，告警/异常态才点亮局部色晕；
 *   4. 轻触压感（{@link #pressable}）：仅做轻量缩放反馈，不抢占点击与水波纹。
 */
final class Ui {

    static Theme T = Theme.light();

    private Ui() {}

    // ------------------------------- 主题 -------------------------------

    static final class Theme {
        final boolean dark;
        final int bg;
        final int bgDeep;
        final int card;
        final int cardTop;
        final int cardAlt;
        final int well;
        final int line;
        final int lineStrong;
        final int highlight;
        final int text;
        final int sub;
        final int muted;
        final int brand;
        final int brand2;
        final int cyan;
        final int ok;
        final int warn;
        final int bad;
        final int info;
        final int step;
        final int ripple;

        private Theme(boolean dark, int bg, int bgDeep, int card, int cardTop, int cardAlt,
                      int well, int line, int lineStrong, int highlight, int text, int sub,
                      int muted, int brand, int brand2, int cyan, int ok, int warn, int bad,
                      int info, int step, int ripple) {
            this.dark = dark;
            this.bg = bg;
            this.bgDeep = bgDeep;
            this.card = card;
            this.cardTop = cardTop;
            this.cardAlt = cardAlt;
            this.well = well;
            this.line = line;
            this.lineStrong = lineStrong;
            this.highlight = highlight;
            this.text = text;
            this.sub = sub;
            this.muted = muted;
            this.brand = brand;
            this.brand2 = brand2;
            this.cyan = cyan;
            this.ok = ok;
            this.warn = warn;
            this.bad = bad;
            this.info = info;
            this.step = step;
            this.ripple = ripple;
        }

        static Theme light() {
            return new Theme(false,
                    0xFFF3F5F9,   // bg: Swiss ceramic alabaster
                    0xFFEAEEF5,   // bgDeep
                    0xFFFFFFFF,   // card
                    0xFFFFFFFF,   // cardTop
                    0xFFF7F9FC,   // cardAlt
                    0xFFEDF0F6,   // well: recessed terminal / track
                    0xFFE0E5EE,   // line
                    0xFFCFD6E4,   // lineStrong
                    0xD8FFFFFF,   // highlight
                    0xFF0D121C,   // text
                    0xFF5D697E,   // sub
                    0xFF8C97AB,   // muted
                    0xFF4740E5,   // brand: royal indigo
                    0xFF7A3DF0,   // brand2: electric violet
                    0xFF0891B2,   // cyan
                    0xFF12804A,   // ok: crisp emerald
                    0xFFC26A0A,   // warn: refined amber
                    0xFFD92D20,   // bad: precision crimson
                    0xFF2563EB,   // info
                    0xFF6D28D9,   // step
                    0x14000000);  // ripple
        }

        static Theme dark() {
            return new Theme(true,
                    0xFF06080E,   // bg: obsidian ink
                    0xFF04060A,   // bgDeep
                    0xFF0E121B,   // card: titanium slate
                    0xFF131824,   // cardTop: subtle studio top light
                    0xFF141A26,   // cardAlt
                    0xFF090C13,   // well: recessed console / track
                    0xFF1E2636,   // line
                    0xFF2A3449,   // lineStrong
                    0x1CFFFFFF,   // highlight: top bevel rim
                    0xFFEEF2FA,   // text
                    0xFF818EA5,   // sub
                    0xFF5A657A,   // muted
                    0xFF6B8AFF,   // brand: luminous indigo
                    0xFF9C76FF,   // brand2: orchid violet
                    0xFF38BDF8,   // cyan
                    0xFF2DD4A0,   // ok: emerald mint
                    0xFFF6AE32,   // warn: warm amber
                    0xFFF75962,   // bad: coral crimson
                    0xFF60A5FA,   // info
                    0xFFA98BFF,   // step
                    0x22FFFFFF);  // ripple
        }

        /** 语义色统一取口，日志和状态格共用一套。 */
        int tone(int level) {
            switch (level) {
                case Reporter.OK:   return ok;
                case Reporter.WARN: return warn;
                case Reporter.BAD:  return bad;
                case Reporter.STEP: return step;
                default:            return sub;
            }
        }
    }

    // ------------------------------ 色彩工具 ------------------------------

    static int alpha(int color, int a) {
        return ((Math.max(0, Math.min(255, a))) << 24) | (color & 0x00FFFFFF);
    }

    /** 柔和语义底色：深色 16% / 浅色 10%，用于徽标和状态胶囊。 */
    static int soft(int color) {
        return alpha(color, T.dark ? 0x29 : 0x1A);
    }

    /** 将 accent 按比例混入 base，做极克制的卡片染色（避免半透明叠加发脏）。 */
    static int blend(int base, int accent, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(Color.red(base) * inv + Color.red(accent) * ratio);
        int g = Math.round(Color.green(base) * inv + Color.green(accent) * ratio);
        int b = Math.round(Color.blue(base) * inv + Color.blue(accent) * ratio);
        return Color.argb(255, r, g, b);
    }

    // ------------------------------ 基础度量与图形 ------------------------------

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static float dpf(Context c, float v) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    static GradientDrawable round(int color, int radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable outline(int color, int radiusPx, int strokePx, int strokeColor) {
        GradientDrawable g = round(color, radiusPx);
        g.setStroke(strokePx, strokeColor);
        return g;
    }

    static GradientDrawable gradient(int from, int to, int radiusPx) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        g.setCornerRadius(radiusPx);
        return g;
    }

    static RippleDrawable ripple(Drawable content, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    static RippleDrawable ripple(Drawable content, int radiusPx, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content,
                round(0xFFFFFFFF, radiusPx));
    }

    /** 只有按下涟漪、平时透明，给文字链接 / 微图标用。 */
    static RippleDrawable rippleFlat(int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), null,
                new ColorDrawable(0xFFFFFFFF));
    }

    static Drawable surface(Context c, int topColor, int botColor, float radiusDp,
                            int strokeColor, int highlightColor) {
        return new SurfaceDrawable(topColor, botColor, dpf(c, radiusDp),
                Math.max(1f, dpf(c, 0.9f)), strokeColor, highlightColor);
    }

    static Drawable cardBg(Context c, float radiusDp) {
        return surface(c, T.cardTop, T.card, radiusDp, T.line, T.highlight);
    }

    static Drawable modalBg(Context c, float radiusDp) {
        return surface(c, T.cardTop, T.card, radiusDp, T.lineStrong, T.highlight);
    }

    /**
     * 状态格材质：健康态保持静谧中性；告警/异常态才混入极淡色晕并点亮细描边，
     * 让 12 格「全绿时沉稳高级、一格红时视线秒聚焦」。
     */
    static Drawable cellBg(Context c, int tone, boolean alert) {
        if (!alert) {
            return surface(c, T.cardTop, T.card, 11f, T.line, T.highlight);
        }
        int top = blend(T.cardTop, tone, T.dark ? 0.12f : 0.07f);
        int bot = blend(T.card, tone, T.dark ? 0.06f : 0.03f);
        int stroke = alpha(tone, T.dark ? 0x7A : 0x5C);
        int hi = alpha(tone, T.dark ? 0x44 : 0x30);
        return surface(c, top, bot, 11f, stroke, hi);
    }

    /**
     * 带纵向微渐变 + 1px 外描边 + 顶沿高光线的通用材质面。
     * 所有 Shader 均在 onBoundsChange 中缓存，draw() 零对象分配。
     */
    private static final class SurfaceDrawable extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private final int topColor;
        private final int botColor;
        private final float radius;
        private final float strokeW;
        private final int highlightColor;

        SurfaceDrawable(int topColor, int botColor, float radius, float strokeW,
                        int strokeColor, int highlightColor) {
            this.topColor = topColor;
            this.botColor = botColor;
            this.radius = radius;
            this.strokeW = strokeW;
            this.highlightColor = highlightColor;
            fill.setStyle(Paint.Style.FILL);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(strokeW);
            stroke.setColor(strokeColor);
            sheen.setStyle(Paint.Style.STROKE);
            sheen.setStrokeWidth(Math.max(1f, strokeW));
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            float half = strokeW * 0.5f;
            box.set(b.left + half, b.top + half, b.right - half, b.bottom - half);
            if (b.height() > 0) {
                fill.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                        topColor, botColor, Shader.TileMode.CLAMP));
                if (highlightColor != 0) {
                    int mid = alpha(highlightColor, Color.alpha(highlightColor));
                    int end = highlightColor & 0x00FFFFFF;
                    sheen.setShader(new LinearGradient(b.left, 0, b.right, 0,
                            new int[]{end, mid, end}, new float[]{0.06f, 0.5f, 0.94f},
                            Shader.TileMode.CLAMP));
                }
            }
        }

        @Override
        public void draw(Canvas cv) {
            if (box.width() <= 0 || box.height() <= 0) return;
            cv.drawRoundRect(box, radius, radius, fill);
            cv.drawRoundRect(box, radius, radius, stroke);
            if (highlightColor != 0 && box.width() > radius * 2f) {
                float y = box.top + strokeW * 0.9f;
                float inset = Math.min(radius * 0.85f, box.width() * 0.25f);
                cv.drawLine(box.left + inset, y, box.right - inset, y, sheen);
            }
        }

        @Override
        public void getOutline(Outline outline) {
            Rect b = getBounds();
            if (!b.isEmpty()) {
                outline.setRoundRect(b, radius);
            }
        }

        @Override public void setAlpha(int a) { fill.setAlpha(a); stroke.setAlpha(a); sheen.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); stroke.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * 整屏大气背景：纵向基底渐变 + 双层环境光晕 + 渐隐微点阵。
     * 所有 Shader 仅在尺寸变化时构建一次，杜绝每帧 GC。
     */
    static Drawable backdrop(Context c) {
        return new Backdrop(c);
    }

    private static final class Backdrop extends Drawable {
        private final Paint base = new Paint();
        private final Paint glow1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float step;
        private final float dotR;
        private final int dotRgb;
        private final int dotMaxAlpha;

        Backdrop(Context c) {
            step = dpf(c, 22f);
            dotR = Math.max(1f, dpf(c, 0.75f));
            dotRgb = T.dark ? 0x00DCE6FF : 0x00334155;
            dotMaxAlpha = T.dark ? 0x1E : 0x16;
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            if (b.width() <= 0 || b.height() <= 0) return;
            base.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                    T.bg, T.bgDeep, Shader.TileMode.CLAMP));

            int g1From = alpha(T.brand, T.dark ? 0x34 : 0x18);
            int g1To = T.brand & 0x00FFFFFF;
            glow1.setShader(new RadialGradient(
                    b.left + b.width() * 0.22f, b.top + b.height() * 0.02f,
                    b.width() * 0.92f, g1From, g1To, Shader.TileMode.CLAMP));

            int c2 = T.dark ? T.cyan : T.brand2;
            int g2From = alpha(c2, T.dark ? 0x1C : 0x10);
            int g2To = c2 & 0x00FFFFFF;
            glow2.setShader(new RadialGradient(
                    b.right - b.width() * 0.10f, b.top + b.height() * 0.10f,
                    b.width() * 0.78f, g2From, g2To, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(Canvas cv) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            cv.drawRect(b, base);
            cv.drawRect(b, glow1);
            cv.drawRect(b, glow2);

            // 仅在上半屏铺极细微点阵并随高度平滑淡出，既有精密仪器感，又不会显得像素材底纹
            float maxY = b.top + b.height() * 0.56f;
            float span = Math.max(1f, maxY - b.top);
            for (float y = b.top + step * 0.5f; y < maxY; y += step) {
                float fade = 1f - (y - b.top) / span;
                int a = Math.round(dotMaxAlpha * fade * fade);
                if (a <= 1) continue;
                dot.setColor((a << 24) | dotRgb);
                for (float x = b.left + step * 0.5f; x < b.right; x += step) {
                    cv.drawCircle(x, y, dotR, dot);
                }
            }
        }

        @Override public void setAlpha(int a) { base.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter cf) { base.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    // ------------------------------ 字体 ------------------------------

    static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    static Typeface semiBold() {
        return Typeface.create("sans-serif-medium", Typeface.BOLD);
    }

    static Typeface mono(boolean bold) {
        return Typeface.create("monospace", bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    // ------------------------------ 控件工厂 ------------------------------

    static TextView text(Context c, String s, float sp, int color, boolean medium) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (medium) t.setTypeface(medium());
        return t;
    }

    /** 小号等宽大写标签：状态格与区块标题。 */
    static TextView label(Context c, String s) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        t.setTextColor(T.sub);
        t.setTypeface(mono(true));
        t.setLetterSpacing(0.08f);
        t.setSingleLine(true);
        return t;
    }

    static TextView mono(Context c, String s, float sp, int color, boolean bold) {
        TextView t = text(c, s, sp, color, false);
        t.setTypeface(mono(bold));
        return t;
    }

    static final int PRIMARY = 0;
    static final int GHOST = 1;
    /** 破坏性动作确认键：深红渐变，不与品牌紫混淆。 */
    static final int DANGER = 2;

    static TextView button(Context c, String label, int kind) {
        TextView t = new TextView(c);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, kind == GHOST ? 13 : 15f);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(kind == PRIMARY ? semiBold() : medium());
        t.setSingleLine(true);
        t.setClickable(true);
        t.setFocusable(true);
        t.setLetterSpacing(kind == PRIMARY ? 0.02f : 0f);
        styleButton(c, t, kind);
        pressable(t);
        return t;
    }

    static void styleButton(Context c, View v, int kind) {
        int r = dp(c, kind == PRIMARY ? 14 : 11);
        if (kind == PRIMARY) {
            if (v instanceof TextView) ((TextView) v).setTextColor(0xFFFFFFFF);
            Drawable bg = new SurfaceDrawable(T.brand, T.brand2, r,
                    Math.max(1f, dpf(c, 1f)), 0x38FFFFFF, 0x58FFFFFF);
            v.setBackground(ripple(bg, r, 0x38FFFFFF));
            v.setElevation(dp(c, T.dark ? 4 : 3));
        } else if (kind == DANGER) {
            if (v instanceof TextView) ((TextView) v).setTextColor(0xFFFFFFFF);
            int top = T.dark ? 0xFFF96B73 : 0xFFE53E3E;
            int bot = T.dark ? 0xFFD93644 : 0xFFC5221F;
            Drawable bg = new SurfaceDrawable(top, bot, r,
                    Math.max(1f, dpf(c, 1f)), 0x30FFFFFF, 0x48FFFFFF);
            v.setBackground(ripple(bg, r, 0x33FFFFFF));
            v.setElevation(dp(c, 2));
        } else {
            if (v instanceof TextView) ((TextView) v).setTextColor(T.text);
            Drawable bg = surface(c, T.cardTop, T.cardAlt, 11f, T.line, T.highlight);
            v.setBackground(ripple(bg, r, T.ripple));
            v.setElevation(T.dark ? 0 : dp(c, 0.5f));
        }
    }

    /** 主按钮处于「恢复三件套」态时的琥珀告警主色。 */
    static void stylePrimaryTone(Context c, TextView v, boolean recover) {
        if (!recover) {
            styleButton(c, v, PRIMARY);
            return;
        }
        int r = dp(c, 14);
        v.setTextColor(T.dark ? 0xFF140D02 : 0xFFFFFFFF);
        int top = T.dark ? 0xFFF8BE4B : 0xFFD97706;
        int bot = T.dark ? 0xFFE69119 : 0xFFB45309;
        Drawable bg = new SurfaceDrawable(top, bot, r,
                Math.max(1f, dpf(c, 1f)), 0x38FFFFFF, 0x58FFFFFF);
        v.setBackground(ripple(bg, r, 0x33FFFFFF));
        v.setElevation(dp(c, 3));
    }

    /**
     * 底部次级操作键：16dp 自绘矢量图标 + 10.5sp 中文标签，像实体仪器按键。
     */
    static LinearLayout dockKey(Context c, Glyph.Action action, String label) {
        LinearLayout key = new LinearLayout(c);
        key.setOrientation(LinearLayout.VERTICAL);
        key.setGravity(Gravity.CENTER);
        key.setClickable(true);
        key.setFocusable(true);
        key.setPadding(dp(c, 2), dp(c, 6), dp(c, 2), dp(c, 6));
        int r = dp(c, 12);
        Drawable bg = surface(c, T.cardTop, T.cardAlt, 12f, T.line, T.highlight);
        key.setBackground(ripple(bg, r, T.ripple));
        key.setElevation(T.dark ? 0 : dp(c, 0.8f));

        Glyph.ActionIcon icon = new Glyph.ActionIcon(c, action, T.sub);
        key.addView(icon, new LinearLayout.LayoutParams(dp(c, 17), dp(c, 17)));

        TextView t = text(c, label, 10.5f, T.text, true);
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(c, 4);
        key.addView(t, tlp);

        pressable(key);
        return key;
    }

    /** 轻触微缩动画，不消费事件、不影响水波纹与 onClick。 */
    static void pressable(View v) {
        v.setOnTouchListener((view, ev) -> {
            if (!view.isEnabled()) return false;
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.975f).scaleY(0.975f).setDuration(70).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return false;
        });
    }

    static void enabled(View v, boolean on) {
        v.setEnabled(on);
        v.setAlpha(on ? 1f : 0.36f);
        if (!on) {
            v.setScaleX(1f);
            v.setScaleY(1f);
        }
    }

    /** 弹窗右上角圆形矢量关闭钮，统一替代纯文本 ✕。 */
    static View closeButton(Context c, Runnable onClick) {
        Glyph.Close x = new Glyph.Close(c, T.sub);
        int r = dp(c, 16);
        x.setBackground(ripple(outline(T.cardAlt, r, Math.max(1, dp(c, 1)), T.line), r, T.ripple));
        x.setClickable(true);
        x.setFocusable(true);
        x.setOnClickListener(v -> onClick.run());
        pressable(x);
        return x;
    }

    static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(T.line);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f))));
        return v;
    }

    /** 统一弹窗窗口透明度与遮罩（深色下加深压暗，浅色下保持通透）。 */
    static void styleDialogWindow(Window w) {
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.dimAmount = T.dark ? 0.68f : 0.44f;
        w.setAttributes(lp);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    }

    /** 弹窗轻量入场动画：微缩放 + 渐显，无 XML 依赖。 */
    static void animateEnter(View card) {
        card.setAlpha(0f);
        card.setScaleX(0.96f);
        card.setScaleY(0.96f);
        card.setTranslationY(dp(card.getContext(), 10));
        card.animate()
                .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(190)
                .start();
    }

    static LinearLayout row(Context c, int gapPx, View... views) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setClipChildren(false);
        r.setClipToPadding(false);
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) p.setMarginStart(gapPx);
            r.addView(views[i], p);
        }
        return r;
    }

    static LinearLayout.LayoutParams lp(int heightPx, int topMarginPx) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, heightPx);
        p.topMargin = topMarginPx;
        return p;
    }
}
