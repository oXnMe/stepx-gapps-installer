package com.stepx.gapps.installer;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 诊断面板：全量输出的唯一出口。
 *
 * 主界面只留最近几条活动，细节全在这里；默认不打开，所以不会挤占正常使用的视线。
 * 内容是可选中文本，复制和导出各给一个按钮 —— 导出走 SAF，app 不需要任何存储权限。
 */
final class Diag {

    interface Host {
        /** 取当前完整报告（含设备信息头 + 全量日志）。 */
        String report();

        /**
         * 需要 shell 才能读到的补充段（部署产物、网关、进程…）。
         * 采集可能要一两秒，所以是异步的：先让面板显示已有一半，采完再整篇替换。
         */
        void collect(java.util.function.Consumer<String> done);

        /** 发起 SAF 保存，具体实现由 Activity 做（它才收得到 result）。 */
        void export(String text);
    }

    private Diag() {}

    static void show(Activity a, Host host) {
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

        LinearLayout titles = new LinearLayout(a);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView ttl = Ui.text(a, "诊断信息", 17, th.text, true);
        ttl.setTypeface(Ui.semiBold());
        titles.addView(ttl);
        TextView sub = Ui.label(a, "FULL LOG / EXPORTABLE");
        sub.setPadding(0, Ui.dp(a, 3), 0, 0);
        titles.addView(sub);
        head.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View close = Ui.closeButton(a, dlg::dismiss);
        head.addView(close, new LinearLayout.LayoutParams(Ui.dp(a, 32), Ui.dp(a, 32)));

        card.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(Ui.divider(a));

        // ---- 正文（凹槽终端容器） ----
        final TextView body = Ui.mono(a, host.report(), 10.5f, th.text, false);
        body.setTextIsSelectable(true);
        body.setLineSpacing(Ui.dp(a, 3.5f), 1f);
        body.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 12));

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        sc.setBackground(Ui.outline(th.well, Ui.dp(a, 12), Math.max(1, Ui.dp(a, 0.8f)), th.line));
        sc.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scLp.setMargins(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        card.addView(sc, scLp);

        card.addView(Ui.divider(a));

        // ---- 底 ----
        LinearLayout foot = new LinearLayout(a);
        foot.setOrientation(LinearLayout.VERTICAL);
        foot.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 14));

        TextView hint = Ui.text(a, "反馈问题时附上此报告。", 11, th.sub, false);
        hint.setLineSpacing(Ui.dp(a, 3), 1f);
        hint.setPadding(0, 0, 0, Ui.dp(a, 10));
        foot.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View copy = Ui.button(a, "复制全文", Ui.GHOST);
        View exp = Ui.button(a, "导出文件", Ui.PRIMARY);
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("stepx-diag", host.report()));
            Toast.makeText(a, "已复制到剪贴板", Toast.LENGTH_SHORT).show();
        });
        exp.setOnClickListener(v -> {
            String text = host.report();
            dlg.dismiss();
            host.export(text);
        });
        foot.addView(Ui.row(a, Ui.dp(a, 8), copy, exp),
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

        // 打开就开采：面板先给已有的一半，shell 那段回来之后整篇替换。
        // 用 isShowing() 挡一下 —— 用户可能两秒内就关了面板。
        body.setText(host.report() + "\n\n（正在读设备实况：部署产物 / 网关 / 进程…）\n");
        host.collect(text -> {
            if (dlg.isShowing()) body.setText(text);
        });
    }
}
