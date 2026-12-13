package com.stepx.gapps.installer;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 关于：把「哪几条是 StepX Companion 的思路、哪几条是本项目自有」写在用户看得到的地方。
 *
 * 为什么要做成 App 内的一页而不是只在仓库文档里：这个包的注入载荷（inject.py / boot.py /
 * launcher.py）直接来自上游，上游是 AGPL-3.0-only。谁把 APK 转给别人，就该能在手机上看清
 * 来源和许可，而不是只能翻源码目录。
 *
 * 内容分三段：取自上游（逐条给出上游文件路径，可核对）／本项目自有／许可与边界。
 * 每条都写「上游怎么做、我们改了什么」，不写「参考了某某」这种对不上号的话。
 */
final class About {

    static final String REPO = "https://github.com/xydzf520/stepx";
    static final String SELF_REPO = "https://github.com/oXnMe/stepx-gapps-installer";

    private About() {}

    static void show(Activity a) {
        Ui.Theme th = Ui.T;

        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout shell = new FrameLayout(a);
        final int padH = Ui.dp(a, 14);
        final int padV = Ui.dp(a, 24);
        shell.setPadding(padH, padV, padH, padV);
        shell.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(padH, padV + bars.top, padH, padV + bars.bottom);
            return insets;
        });

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.modalBg(a, 22f));
        card.setElevation(Ui.dp(a, 12));

        // ---- 头 ----
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 12));

        Glyph.Mark mark = new Glyph.Mark(a, th.brand, th.brand2);
        LinearLayout.LayoutParams mkLp = new LinearLayout.LayoutParams(Ui.dp(a, 30), Ui.dp(a, 30));
        mkLp.setMarginEnd(Ui.dp(a, 10));
        head.addView(mark, mkLp);

        LinearLayout titles = new LinearLayout(a);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView ttl = Ui.text(a, "关于", 17, th.text, true);
        ttl.setTypeface(Ui.semiBold());
        titles.addView(ttl);
        TextView sub = Ui.label(a, "PROVENANCE / SOURCES");
        sub.setPadding(0, Ui.dp(a, 3), 0, 0);
        titles.addView(sub);
        head.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View close = Ui.closeButton(a, dlg::dismiss);
        head.addView(close, new LinearLayout.LayoutParams(Ui.dp(a, 32), Ui.dp(a, 32)));

        card.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(Ui.divider(a));

        // ---- 正文 ----
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 12), Ui.dp(a, 16), Ui.dp(a, 8));

        body.addView(Ui.mono(a, "StepX GApps 安装器  v" + verName(a), 12, th.text, true));
        body.addView(para(a, "StepX Neo（Android 16 / StepOS）手机端 GApps 安装与权限注入工具，无需电脑。",
                th.sub, 6, 8));

        // ---------- 01 上游来源 ----------
        body.addView(section(a, "01  上游来源（AGPL-3.0）"));
        TextView repo = link(a, REPO, th.brand);
        repo.setPadding(0, 0, 0, Ui.dp(a, 8));
        body.addView(repo);

        body.addView(item(a, "原样", th.ok, "注入本体",
                "ptrace 注入 system_server 内存态权限位。",
                "module/inject.py · sha256 27930528…", th));
        body.addView(item(a, "衍生", th.info, "启动适配与时序",
                "保留开机注入骨架，增加解禁与 probe 通道。",
                "launcher.py / boot.py → boot-adapter.py / boot.py / inject-enable.py", th));
        body.addView(item(a, "思路", th.warn, "校验与恢复策略",
                "原厂签名校验、按需补齐、版本记账、StepOS 白名单与容器提权均为独立实现。",
                null, th));

        // ---------- 02 本项目能力 ----------
        body.addView(section(a, "02  核心功能"));
        Trio.Spec sp = Trio.spec(a);
        body.addView(bullet(a, "Shizuku 手机端一键安装、部署、注入与自愈。", th));
        body.addView(bullet(a, "在线按需拉取三件套"
                + (sp.ok() ? "（" + Installer.mb(sp.download) + "）" : "")
                + "，支持 .apkm 与分包安装。", th));
        body.addView(bullet(a, "Play 本地认证拦截修补、缓存/Checkin 刷新与一键回滚。", th));
        body.addView(bullet(a, "12 项实时状态监控、诊断导出与明暗主题。", th));

        // ---------- 03 许可与声明 ----------
        body.addView(section(a, "03  许可与声明"));
        body.addView(para(a, "本应用含上游 AGPL-3.0-only 代码，按同协议开源；与 STEPX、Google 无隶属关系。",
                th.sub, 0, 6));
        body.addView(para(a, "三件套版权归 Google，只按原厂签名取用；安装不等于通过 Google 设备认证。",
                th.sub, 0, 6));
        body.addView(para(a, "权限为内存态，重启自动重注入；系统 OTA 后偏移变更将被自检拦截。",
                th.sub, 0, 4));

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(sc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        card.addView(Ui.divider(a));

        // ---- 底 ----
        LinearLayout foot = new LinearLayout(a);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 14));

        View up = Ui.button(a, "上游仓库", Ui.GHOST);
        View self = Ui.button(a, "本项目仓库", Ui.PRIMARY);
        up.setOnClickListener(v -> openUrl(a, REPO));
        self.setOnClickListener(v -> openUrl(a, SELF_REPO));
        foot.addView(Ui.row(a, Ui.dp(a, 8), up, self),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 46)));

        card.addView(foot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        shell.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dlg.setContentView(shell);

        Window w = dlg.getWindow();
        Ui.styleDialogWindow(w);
        dlg.show();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        Ui.animateEnter(card);
    }

    // ------------------------------ 排版小件 ------------------------------

    private static View section(Activity a, String s) {
        Ui.Theme th = Ui.T;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 6));

        // 分组标题带中文，不能套 Ui.label 的 0.09 字距 —— 中英混排时中文字会被拉开，
        // 看着像「一  ·  文件级取自上游」这种散架效果。等宽加粗 + 零字距更紧凑。
        TextView t = Ui.mono(a, s, 10, th.step, true);
        t.setLetterSpacing(0f);
        box.addView(t);
        return box;
    }

    /**
     * 一条来源：标签 + 标题 + 说明 + 上游路径（等宽小字）。
     *
     * 标签是这一页的重点：同样挂在「和上游有关系」下面，到底是原样搬的、只改几处的，
     * 还是只借了思路，必须一眼分得出来，否则「有出处」和「抄来的」就混成一句话。
     */
    private static View item(Activity a, String tag, int tagTone, String title, String body,
                             String src, Ui.Theme th) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 11), Ui.dp(a, 9), Ui.dp(a, 11), Ui.dp(a, 9));
        box.setBackground(Ui.surface(a, th.cardTop, th.cardAlt, 11f, th.line, th.highlight));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(a, 8);
        box.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView chip = Ui.text(a, tag, 8.5f, tagTone, true);
        chip.setIncludeFontPadding(false);
        chip.setPadding(Ui.dp(a, 6), Ui.dp(a, 2), Ui.dp(a, 6), Ui.dp(a, 2.5f));
        chip.setBackground(Ui.outline(Ui.soft(tagTone), Ui.dp(a, 5),
                Math.max(1, Ui.dp(a, 0.75f)), Ui.alpha(tagTone, th.dark ? 0x48 : 0x32)));
        head.addView(chip, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView t = Ui.text(a, title, 12.5f, th.text, true);
        t.setTypeface(Ui.semiBold());
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(Ui.dp(a, 7));
        head.addView(t, tlp);
        box.addView(head);

        TextView b = para(a, body, th.sub, 0, 0);
        b.setPadding(0, Ui.dp(a, 5), 0, 0);
        box.addView(b);

        if (src != null && !src.isEmpty()) {
            TextView s = Ui.mono(a, src, 9.5f, th.info, false);
            s.setLineSpacing(Ui.dp(a, 2), 1f);
            s.setPadding(0, Ui.dp(a, 5), 0, 0);
            box.addView(s);
        }
        return box;
    }

    private static View bullet(Activity a, String s, Ui.Theme th) {
        TextView t = para(a, "· " + s, th.sub, 0, 0);
        t.setPadding(0, 0, 0, Ui.dp(a, 6));
        return t;
    }

    private static TextView para(Activity a, String s, int color, int top, int bottom) {
        TextView t = Ui.text(a, s, 11.5f, color, false);
        t.setLineSpacing(Ui.dp(a, 3.5f), 1f);
        t.setPadding(0, Ui.dp(a, top), 0, Ui.dp(a, bottom));
        return t;
    }

    private static TextView link(Activity a, String url, int color) {
        TextView t = Ui.mono(a, url, 10, color, false);
        t.setLineSpacing(Ui.dp(a, 2), 1f);
        t.setClickable(true);
        t.setBackground(Ui.ripple(Ui.round(0x00000000, Ui.dp(a, 6)), Ui.T.ripple));
        t.setOnClickListener(v -> openUrl(a, url));
        return t;
    }

    private static void openUrl(Activity a, String url) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable ignored) {
            // 没有浏览器不是错误，界面上已经写了完整 URL
        }
    }

    private static String verName(Activity a) {
        try {
            PackageInfo p = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            return p.versionName;
        } catch (Throwable t) {
            return "?";
        }
    }
}
