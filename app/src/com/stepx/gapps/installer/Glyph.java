package com.stepx.gapps.installer;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * 自绘矢量图形与状态仪表件。
 *
 * 零资源文件、零 VectorDrawable 依赖；所有 Paint / Path / RectF 均在构造或尺寸变化时准备，
 * onDraw 内不产生临时对象。
 */
final class Glyph {

    private Glyph() {}

    enum Action {
        PICK, INSTALL, INJECT, REPAIR, CERT,
        PATCH, REFRESH, ROLLBACK, REINSTALL
    }

    private static Paint stroke(int color, float widthPx) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(color);
        p.setStrokeWidth(widthPx);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    // ------------------------------ 发光指示点 ------------------------------

    static final class Led extends View {
        private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint core = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int color;
        private float coreR;

        Led(Context c, int color) {
            super(c);
            this.color = color;
            halo.setStyle(Paint.Style.FILL);
        }

        void setColor(int c) {
            if (color == c) return;
            color = c;
            build();
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            build();
        }

        private void build() {
            float r = Math.min(getWidth(), getHeight()) / 2f;
            if (r <= 0) return;
            int rgb = color & 0x00FFFFFF;
            halo.setShader(new RadialGradient(getWidth() / 2f, getHeight() / 2f, r,
                    new int[]{rgb | 0x99000000, rgb | 0x33000000, rgb},
                    new float[]{0f, 0.54f, 1f}, Shader.TileMode.CLAMP));
            core.setColor(color);
            coreR = r * 0.42f;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            if (coreR <= 0) build();
            cv.drawCircle(cx, cy, Math.min(cx, cy), halo);
            cv.drawCircle(cx, cy, coreR, core);
        }
    }

    // ------------------------------ 12 段实时健康带 ------------------------------

    /**
     * 顶栏下方 12 段精密状态带，与下方 12 个状态格一一对应。
     * 探测进行时平滑扫过一道微光，让「正在刷新」在余光里清晰可感。
     */
    static final class HealthBar extends View {
        private final int[] tones;
        private final Paint segPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF seg = new RectF();
        private final float gap;
        private final float barH;
        private final float radius;
        private ValueAnimator scanAnim;
        private float scanPos = -1f;

        HealthBar(Context c, int count, int defaultTone) {
            super(c);
            tones = new int[count];
            for (int i = 0; i < count; i++) tones[i] = defaultTone;
            gap = Ui.dpf(c, 3.5f);
            barH = Math.max(2f, Ui.dpf(c, 2.5f));
            radius = barH * 0.5f;
            segPaint.setStyle(Paint.Style.FILL);
            sweepPaint.setStyle(Paint.Style.FILL);
        }

        void setTone(int idx, int tone) {
            if (idx < 0 || idx >= tones.length) return;
            if (tones[idx] == tone) return;
            tones[idx] = tone;
            invalidate();
        }

        void setAll(int tone) {
            for (int i = 0; i < tones.length; i++) tones[i] = tone;
            invalidate();
        }

        void scanning(boolean on) {
            if (on) {
                if (scanAnim == null) {
                    scanAnim = ValueAnimator.ofFloat(-0.25f, 1.25f);
                    scanAnim.setDuration(1100);
                    scanAnim.setRepeatCount(ValueAnimator.INFINITE);
                    scanAnim.setInterpolator(new LinearInterpolator());
                    scanAnim.addUpdateListener(a -> {
                        scanPos = (Float) a.getAnimatedValue();
                        invalidate();
                    });
                }
                if (!scanAnim.isStarted()) scanAnim.start();
            } else {
                if (scanAnim != null) scanAnim.cancel();
                scanPos = -1f;
                invalidate();
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            if (scanAnim != null) scanAnim.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0 || tones.length == 0) return;
            float n = tones.length;
            float segW = (w - gap * (n - 1f)) / n;
            float top = (h - barH) * 0.5f;
            float bot = top + barH;

            for (int i = 0; i < tones.length; i++) {
                float left = i * (segW + gap);
                seg.set(left, top, left + segW, bot);
                int c = tones[i];
                // 正常绿保持沉稳柔和，异常红/黄全亮以突出对比
                int a = (c == Ui.T.ok) ? (Ui.T.dark ? 0xB8 : 0xCC)
                        : (c == Ui.T.sub) ? (Ui.T.dark ? 0x45 : 0x3A)
                        : 0xEE;
                segPaint.setColor(Ui.alpha(c, a));
                cv.drawRoundRect(seg, radius, radius, segPaint);

                if (scanPos >= 0f) {
                    float center = (i + 0.5f) / n;
                    float dist = Math.abs(center - scanPos);
                    if (dist < 0.22f) {
                        float k = 1f - dist / 0.22f;
                        sweepPaint.setColor(Ui.alpha(Ui.T.brand, Math.round(220 * k * k)));
                        cv.drawRoundRect(seg, radius, radius, sweepPaint);
                    }
                }
            }
        }
    }

    /**
     * 双对称圆弧刷新图标（供状态栏 Refresh 与弹窗 ActionIcon.REFRESH 共用）。
     * 箭头顶点精确落在圆弧端点 (px, py)，两翼相对圆弧局部回退弦向 ±42° 对称展开。
     */
    private static void drawDualRefresh(Canvas cv, float cx, float cy, float r,
                                        Paint p, RectF oval, Path arrow) {
        final float start1 = -148f;
        final float start2 = 32f;
        final float sweep = 122f;
        oval.set(cx - r, cy - r, cx + r, cy + r);
        cv.drawArc(oval, start1, sweep, false, p);
        cv.drawArc(oval, start2, sweep, false, p);

        final float len = r * 0.44f;
        final float[] ends = {start1 + sweep, start2 + sweep};
        for (float deg : ends) {
            double rad = Math.toRadians(deg);
            float px = cx + r * (float) Math.cos(rad);
            float py = cy + r * (float) Math.sin(rad);
            // 顺时针圆弧末端的局部回退弦向约为 (deg - 100°)
            double w1 = Math.toRadians(deg - 100f + 42f);
            double w2 = Math.toRadians(deg - 100f - 42f);
            arrow.reset();
            arrow.moveTo(px + len * (float) Math.cos(w1), py + len * (float) Math.sin(w1));
            arrow.lineTo(px, py);
            arrow.lineTo(px + len * (float) Math.cos(w2), py + len * (float) Math.sin(w2));
            cv.drawPath(arrow, p);
        }
    }

    // ------------------------------ 刷新图标（双弧精密矢量） ------------------------------

    static final class Refresh extends View {
        private final Paint p;
        private final Path arrow = new Path();
        private final RectF oval = new RectF();
        private int color;
        private ObjectAnimator spin;
        private final float inset;

        Refresh(Context c, int color, float insetDp) {
            super(c);
            this.color = color;
            this.inset = Ui.dpf(c, insetDp);
            p = stroke(color, Ui.dpf(c, 1.55f));
        }

        void setColor(int c) {
            if (color == c) return;
            color = c;
            p.setColor(c);
            invalidate();
        }

        void spinning(boolean on) {
            if (on) {
                if (spin == null) {
                    spin = ObjectAnimator.ofFloat(this, "rotation", 0f, 360f);
                    spin.setDuration(780);
                    spin.setRepeatCount(ValueAnimator.INFINITE);
                    spin.setInterpolator(new LinearInterpolator());
                }
                if (!spin.isStarted()) spin.start();
            } else {
                if (spin != null) spin.cancel();
                setRotation(0f);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            if (spin != null) spin.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = Math.min(w, h) * 0.5f - inset - p.getStrokeWidth();
            if (r <= 1f) return;
            drawDualRefresh(cv, w * 0.5f, h * 0.5f, r, p, oval, arrow);
        }
    }

    // ------------------------------ 版本检查矢量状态章 ------------------------------

    /**
     * 版本号旁的 5 态自绘矢量图标，彻底替代文本符号（↻ / … / ✓ / ↑ / !）。
     *   0 IDLE: 轻循环图标   1 CHECKING: 旋转进度弧   2 FAIL: 警示叹号
     *   3 LATEST: 圆形校验勾 4 NEW: 品牌色升级上箭头
     */
    static final class UpdateBadge extends View {
        static final int IDLE = 0;
        static final int CHECKING = 1;
        static final int FAIL = 2;
        static final int LATEST = 3;
        static final int NEW = 4;

        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sym;
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF oval = new RectF();
        private int state = IDLE;
        private int tone;
        private ObjectAnimator spin;

        UpdateBadge(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Math.max(1f, Ui.dpf(c, 1.0f)));
            bg.setStyle(Paint.Style.FILL);
            sym = stroke(Ui.T.sub, Ui.dpf(c, 1.45f));
            dot.setStyle(Paint.Style.FILL);
            tone = Ui.T.sub;
        }

        void setState(int st, int color) {
            state = st;
            tone = color;
            sym.setColor(color);
            dot.setColor(color);
            ring.setColor(Ui.alpha(color, Ui.T.dark ? 0x66 : 0x4C));
            bg.setColor(Ui.soft(color));
            if (st == CHECKING) {
                if (spin == null) {
                    spin = ObjectAnimator.ofFloat(this, "rotation", 0f, 360f);
                    spin.setDuration(720);
                    spin.setRepeatCount(ValueAnimator.INFINITE);
                    spin.setInterpolator(new LinearInterpolator());
                }
                if (!spin.isStarted()) spin.start();
            } else {
                if (spin != null) spin.cancel();
                setRotation(0f);
            }
            invalidate();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (spin != null) spin.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float r = Math.min(w, h) * 0.38f;

            if (state == CHECKING) {
                ring.setColor(Ui.alpha(tone, 0x30));
                cv.drawCircle(cx, cy, r * 0.85f, ring);
                oval.set(cx - r * 0.85f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.85f);
                cv.drawArc(oval, -90f, 115f, false, sym);
                return;
            }

            // 精致微圆底章：LATEST / NEW / FAIL 均带柔和底色与细框，与 v0.36 胶囊视觉齐平
            if (state == LATEST || state == NEW || state == FAIL) {
                cv.drawCircle(cx, cy, r, bg);
                cv.drawCircle(cx, cy, r, ring);
            }

            path.reset();
            if (state == LATEST) {
                path.moveTo(cx - r * 0.42f, cy + r * 0.02f);
                path.lineTo(cx - r * 0.10f, cy + r * 0.34f);
                path.lineTo(cx + r * 0.44f, cy - r * 0.28f);
                cv.drawPath(path, sym);
            } else if (state == NEW) {
                cv.drawLine(cx, cy + r * 0.44f, cx, cy - r * 0.42f, sym);
                path.moveTo(cx - r * 0.38f, cy - r * 0.08f);
                path.lineTo(cx, cy - r * 0.46f);
                path.lineTo(cx + r * 0.38f, cy - r * 0.08f);
                cv.drawPath(path, sym);
            } else if (state == FAIL) {
                cv.drawLine(cx, cy - r * 0.42f, cx, cy + r * 0.08f, sym);
                cv.drawCircle(cx, cy + r * 0.42f, Math.max(1.5f, r * 0.14f), dot);
            } else {
                // IDLE：双弧轻刷新
                float sr = r * 0.82f;
                oval.set(cx - sr, cy - sr, cx + sr, cy + sr);
                cv.drawArc(oval, -150f, 120f, false, sym);
                cv.drawArc(oval, 30f, 120f, false, sym);
            }
        }
    }

    // ------------------------------ 品牌标识 ------------------------------

    /**
     * 精密六边形节点徽章：斜向渐变底 + 内折高光框 + 双层几何六边形 + 中心微光核。
     */
    static final class Mark extends View {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint;
        private final Paint outerHex;
        private final Paint innerRing;
        private final Paint dotPaint;
        private final Path hex = new Path();
        private final RectF box = new RectF();
        private final int from;
        private final int to;
        private final float radius;

        Mark(Context c, int from, int to) {
            super(c);
            this.from = from;
            this.to = to;
            this.radius = Ui.dpf(c, 11f);
            rimPaint = stroke(0x44FFFFFF, Math.max(1f, Ui.dpf(c, 1f)));
            outerHex = stroke(0xF0FFFFFF, Ui.dpf(c, 1.55f));
            innerRing = stroke(0x55FFFFFF, Ui.dpf(c, 1f));
            dotPaint = fill(0xFFFFFFFF);
            setElevation(Ui.dp(c, 3));
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            if (w <= 0 || h <= 0) return;
            bgPaint.setShader(new LinearGradient(0, 0, w, h, from, to, Shader.TileMode.CLAMP));
            float inset = rimPaint.getStrokeWidth() * 0.5f;
            box.set(inset, inset, w - inset, h - inset);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            cv.drawRoundRect(box, radius, radius, bgPaint);
            cv.drawRoundRect(box, radius, radius, rimPaint);

            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float r = Math.min(w, h) * 0.30f;

            hex.reset();
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(-90 + i * 60);
                float x = (float) (cx + Math.cos(a) * r);
                float y = (float) (cy + Math.sin(a) * r);
                if (i == 0) hex.moveTo(x, y);
                else hex.lineTo(x, y);
            }
            hex.close();
            cv.drawPath(hex, outerHex);
            cv.drawCircle(cx, cy, r * 0.52f, innerRing);
            cv.drawCircle(cx, cy, r * 0.26f, dotPaint);
        }
    }

    // ------------------------------ 矢量主题图标（替代 emoji） ------------------------------

    /**
     * 三态矢量主题图标：0 跟随系统（半月光圈）/ 1 浅色（精密太阳）/ 2 深色（几何弯月）。
     */
    static final class ThemeIcon extends View {
        private final int mode;
        private final Paint line;
        private final Paint solid;
        private final RectF oval = new RectF();
        private final Path path = new Path();
        private final Path cut = new Path();

        ThemeIcon(Context c, int mode, int color) {
            super(c);
            this.mode = mode;
            this.line = stroke(color, Ui.dpf(c, 1.55f));
            this.solid = fill(color);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float s = Math.min(w, h) * 0.25f;

            if (mode == 1) {
                // 浅色：太阳内核 + 8 条等距短芒
                cv.drawCircle(cx, cy, s * 0.52f, line);
                float r1 = s * 0.86f;
                float r2 = s * 1.18f;
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    float ca = (float) Math.cos(a);
                    float sa = (float) Math.sin(a);
                    cv.drawLine(cx + ca * r1, cy + sa * r1, cx + ca * r2, cy + sa * r2, line);
                }
            } else if (mode == 2) {
                // 深色：布尔差集精确弯月 + 右上微星
                float r = s * 0.96f;
                path.reset();
                cut.reset();
                path.addCircle(cx - s * 0.06f, cy + s * 0.04f, r, Path.Direction.CW);
                cut.addCircle(cx + s * 0.42f, cy - s * 0.34f, r * 0.84f, Path.Direction.CW);
                path.op(cut, Path.Op.DIFFERENCE);
                cv.drawPath(path, line);
                cv.drawCircle(cx + s * 0.68f, cy - s * 0.54f, Math.max(1.8f, s * 0.16f), solid);
            } else {
                // 跟随系统：精密半实半空圆环
                float r = s * 0.90f;
                cv.drawCircle(cx, cy, r, line);
                oval.set(cx - r, cy - r, cx + r, cy + r);
                cv.drawArc(oval, 90f, 180f, true, solid);
            }
        }
    }

    // ------------------------------ 底部与弹窗矢量功能图标 ------------------------------

    static final class ActionIcon extends View {
        private final Action kind;
        private final Paint p;
        private final Path path = new Path();
        private final RectF oval = new RectF();

        ActionIcon(Context c, Action kind, int color) {
            super(c);
            this.kind = kind;
            this.p = stroke(color, Ui.dpf(c, 1.55f));
        }

        void setColor(int color) {
            if (p.getColor() == color) return;
            p.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float r = Math.min(w, h) * 0.39f;

            path.reset();
            switch (kind) {
                case PICK:
                    // 等距立方包体（选包）
                    for (int i = 0; i < 6; i++) {
                        double a = Math.toRadians(-90 + i * 60);
                        float x = cx + (float) Math.cos(a) * r;
                        float y = cy + (float) Math.sin(a) * r;
                        if (i == 0) path.moveTo(x, y);
                        else path.lineTo(x, y);
                    }
                    path.close();
                    cv.drawPath(path, p);
                    float dx = r * 0.866f;
                    float dy = r * 0.5f;
                    cv.drawLine(cx - dx, cy - dy, cx, cy, p);
                    cv.drawLine(cx + dx, cy - dy, cx, cy, p);
                    cv.drawLine(cx, cy, cx, cy + r, p);
                    break;

                case INSTALL:
                    // 下落箭头 + 托盘（安装）
                    cv.drawLine(cx, cy - r * 0.92f, cx, cy + r * 0.32f, p);
                    path.moveTo(cx - r * 0.44f, cy - r * 0.08f);
                    path.lineTo(cx, cy + r * 0.36f);
                    path.lineTo(cx + r * 0.44f, cy - r * 0.08f);
                    cv.drawPath(path, p);
                    path.reset();
                    path.moveTo(cx - r * 0.88f, cy + r * 0.38f);
                    path.lineTo(cx - r * 0.88f, cy + r * 0.82f);
                    path.lineTo(cx + r * 0.88f, cy + r * 0.82f);
                    path.lineTo(cx + r * 0.88f, cy + r * 0.38f);
                    cv.drawPath(path, p);
                    break;

                case INJECT:
                    // 精密闪电（特权注入）
                    path.moveTo(cx + r * 0.14f, cy - r * 0.96f);
                    path.lineTo(cx - r * 0.62f, cy + r * 0.08f);
                    path.lineTo(cx + r * 0.04f, cy + r * 0.08f);
                    path.lineTo(cx - r * 0.14f, cy + r * 0.96f);
                    path.lineTo(cx + r * 0.62f, cy - r * 0.08f);
                    path.lineTo(cx - r * 0.04f, cy - r * 0.08f);
                    path.close();
                    cv.drawPath(path, p);
                    break;

                case REPAIR:
                    // 心电自愈脉冲波（修复）
                    path.moveTo(cx - r * 0.95f, cy);
                    path.lineTo(cx - r * 0.46f, cy);
                    path.lineTo(cx - r * 0.22f, cy - r * 0.72f);
                    path.lineTo(cx + r * 0.16f, cy + r * 0.72f);
                    path.lineTo(cx + r * 0.44f, cy);
                    path.lineTo(cx + r * 0.95f, cy);
                    cv.drawPath(path, p);
                    break;

                case CERT:
                case PATCH:
                    // 保护盾牌 + 内部校验勾（认证 / 修补）
                    path.moveTo(cx, cy - r * 0.96f);
                    path.lineTo(cx + r * 0.80f, cy - r * 0.56f);
                    path.lineTo(cx + r * 0.80f, cy + r * 0.06f);
                    path.quadTo(cx + r * 0.76f, cy + r * 0.68f, cx, cy + r * 0.98f);
                    path.quadTo(cx - r * 0.76f, cy + r * 0.68f, cx - r * 0.80f, cy + r * 0.06f);
                    path.lineTo(cx - r * 0.80f, cy - r * 0.56f);
                    path.close();
                    cv.drawPath(path, p);
                    path.reset();
                    path.moveTo(cx - r * 0.34f, cy + r * 0.02f);
                    path.lineTo(cx - r * 0.08f, cy + r * 0.28f);
                    path.lineTo(cx + r * 0.36f, cy - r * 0.22f);
                    cv.drawPath(path, p);
                    break;

                case REFRESH:
                    // 与顶栏刷新共用精确几何双弧箭头
                    drawDualRefresh(cv, cx, cy, r * 0.84f, p, oval, path);
                    break;

                case ROLLBACK:
                    // 逆时针回退箭头（回滚）
                    oval.set(cx - r * 0.78f, cy - r * 0.62f, cx + r * 0.78f, cy + r * 0.94f);
                    cv.drawArc(oval, -125f, 255f, false, p);
                    path.moveTo(cx - r * 0.48f, cy - r * 0.84f);
                    path.lineTo(cx - r * 0.76f, cy - r * 0.36f);
                    path.lineTo(cx - r * 0.22f, cy - r * 0.28f);
                    cv.drawPath(path, p);
                    break;

                case REINSTALL:
                    // 重置警示三角形（完全卸载重装）
                    path.moveTo(cx, cy - r * 0.88f);
                    path.lineTo(cx + r * 0.90f, cy + r * 0.78f);
                    path.lineTo(cx - r * 0.90f, cy + r * 0.78f);
                    path.close();
                    cv.drawPath(path, p);
                    cv.drawLine(cx, cy - r * 0.24f, cx, cy + r * 0.24f, p);
                    cv.drawPoint(cx, cy + r * 0.50f, p);
                    break;
            }
        }
    }

    // ------------------------------ 微型通用符号 ------------------------------

    static final class Close extends View {
        private final Paint p;

        Close(Context c, int color) {
            super(c);
            p = stroke(color, Ui.dpf(c, 1.6f));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float d = Math.min(getWidth(), getHeight()) * 0.18f;
            cv.drawLine(cx - d, cy - d, cx + d, cy + d, p);
            cv.drawLine(cx + d, cy - d, cx - d, cy + d, p);
        }
    }

    static final class Chevron extends View {
        private final Paint p;
        private final Path path = new Path();

        Chevron(Context c, int color) {
            super(c);
            p = stroke(color, Ui.dpf(c, 1.55f));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float dx = Math.min(getWidth(), getHeight()) * 0.16f;
            float dy = Math.min(getWidth(), getHeight()) * 0.28f;
            path.reset();
            path.moveTo(cx - dx, cy - dy);
            path.lineTo(cx + dx, cy);
            path.lineTo(cx - dx, cy + dy);
            cv.drawPath(path, p);
        }
    }

    static final class External extends View {
        private final Paint p;
        private final Path path = new Path();

        External(Context c, int color) {
            super(c);
            p = stroke(color, Ui.dpf(c, 1.5f));
        }

        @Override
        protected void onDraw(Canvas cv) {
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float d = Math.min(getWidth(), getHeight()) * 0.24f;
            cv.drawLine(cx - d, cy + d, cx + d, cy - d, p);
            path.reset();
            path.moveTo(cx - d * 0.2f, cy - d);
            path.lineTo(cx + d, cy - d);
            path.lineTo(cx + d, cy + d * 0.2f);
            cv.drawPath(path, p);
        }
    }
}
