package com.tick.app;

import android.content.DialogInterface;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

class RollScreen {
    private final Main m;
    private final String classId;
    private Klass k;
    private final RollSession sess;
    private int[] st;
    private final ArrayList<int[]> acts = new ArrayList<int[]>();
    private boolean randomMode = false;
    private int current = -1;

    private final ArrayList<LinearLayout> rowViews = new ArrayList<LinearLayout>();
    private final ArrayList<TextView> yesViews = new ArrayList<TextView>();
    private final ArrayList<TextView> noViews = new ArrayList<TextView>();

    private TextView counter;
    private TextView remain;
    private TextView modeChip;
    private TextView randName;
    private TextView randSno;
    private TextView randPy;
    private TextView randHint;
    private TextView bigYes;
    private TextView bigNo;
    private Ui.Bar bar;
    private View seqPane;
    private View randPane;

    RollScreen(Main m, String classId) {
        this.m = m;
        this.classId = classId;
        this.k = m.store.klass(classId);
        this.sess = k == null ? null : m.store.newSession(k, "seq");
        this.st = k == null ? new int[0] : new int[k.students.size()];
    }

    View build() {
        if (k == null) return Screens.home(m);
        LinearLayout page = Screens.page(m);

        LinearLayout head = new LinearLayout(m);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Ui.label(m, k.name, 17f, Ui.INK, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        head.addView(title, Screens.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        modeChip = Ui.ghost(m, "随机 ⇄");
        modeChip.setPadding(Ui.dp(m, 12), Ui.dp(m, 7), Ui.dp(m, 12), Ui.dp(m, 7));
        modeChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                switchMode();
            }
        });
        head.addView(modeChip);
        page.addView(head, Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout crow = new LinearLayout(m);
        crow.setOrientation(LinearLayout.HORIZONTAL);
        crow.setGravity(Gravity.CENTER_VERTICAL);
        counter = Ui.label(m, "0 / " + st.length, 24f, Ui.INK, true);
        crow.addView(counter, Screens.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        remain = Ui.label(m, "剩 " + st.length, 12.5f, Ui.SUB, false);
        crow.addView(remain);
        LinearLayout.LayoutParams cp = Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.topMargin = Ui.dp(m, 12);
        page.addView(crow, cp);

        bar = new Ui.Bar(m);
        LinearLayout.LayoutParams bp = Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(m, 8));
        bp.topMargin = Ui.dp(m, 10);
        bp.bottomMargin = Ui.dp(m, 12);
        page.addView(bar, bp);

        FrameLayout content = new FrameLayout(m);

        ScrollView sc = new ScrollView(m);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(m);
        listBox.setOrientation(LinearLayout.VERTICAL);
        sc.addView(listBox, Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        content.addView(sc, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        seqPane = sc;

        LinearLayout rand = new LinearLayout(m);
        rand.setOrientation(LinearLayout.VERTICAL);
        rand.setGravity(Gravity.CENTER);
        randName = Ui.label(m, "—", 36f, Ui.INK, true);
        randName.setTypeface(Ui.black());
        randName.setGravity(Gravity.CENTER);
        randPy = Ui.label(m, "", 15f, Ui.SUB, false);
        randPy.setGravity(Gravity.CENTER);
        randPy.setPadding(0, Ui.dp(m, 6), 0, 0);
        randSno = Ui.label(m, "", 13f, Ui.SUB, false);
        randSno.setGravity(Gravity.CENTER);
        randSno.setPadding(0, Ui.dp(m, 8), 0, 0);
        rand.addView(randName);
        rand.addView(randPy);
        rand.addView(randSno);
        randHint = Ui.label(m, "", 12f, Ui.SUB, false);
        randHint.setGravity(Gravity.CENTER);
        randHint.setPadding(0, Ui.dp(m, 10), 0, 0);
        rand.addView(randHint);

        LinearLayout btns = new LinearLayout(m);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.CENTER);
        bigYes = circle("✓", Ui.GREEN, Color.WHITE, 78);
        bigNo = circle("✕", Ui.RED_SOFT, Ui.RED, 78);
        LinearLayout.LayoutParams b1 = Screens.lp(Ui.dp(m, 78), Ui.dp(m, 78));
        b1.rightMargin = Ui.dp(m, 20);
        btns.addView(bigYes, b1);
        btns.addView(bigNo, Screens.lp(Ui.dp(m, 78), Ui.dp(m, 78)));
        LinearLayout.LayoutParams bp2 = Screens.lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp2.topMargin = Ui.dp(m, 34);
        rand.addView(btns, bp2);

        TextView redraw = Ui.ghost(m, "重抽一个");
        LinearLayout.LayoutParams rp = Screens.lp(Ui.dp(m, 140), Ui.dp(m, 42));
        rp.topMargin = Ui.dp(m, 18);
        rand.addView(redraw, rp);
        redraw.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                current = -1;
                drawNext();
            }
        });

        content.addView(rand, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        randPane = rand;
        randPane.setVisibility(View.GONE);

        page.addView(content, Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bottom = new LinearLayout(m);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        TextView undo = Ui.ghost(m, "撤销");
        LinearLayout.LayoutParams up = Screens.lp(0, Ui.dp(m, 48), 1f);
        up.rightMargin = Ui.dp(m, 10);
        bottom.addView(undo, up);
        undo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                undo();
            }
        });
        TextView end = Ui.pill(m, "结束点名", Ui.INK, Color.WHITE);
        bottom.addView(end, Screens.lp(0, Ui.dp(m, 48), 1.5f));
        end.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                end();
            }
        });
        LinearLayout.LayoutParams botp = Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        botp.topMargin = Ui.dp(m, 10);
        page.addView(bottom, botp);

        bigYes.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                markCurrent(Ui.MarkDot.YES);
            }
        });
        bigNo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                markCurrent(Ui.MarkDot.NO);
            }
        });

        buildRows(listBox);
        applyStyles();
        updateProgress(false);

        m.rollGuard = new Runnable() {
            public void run() {
                end();
            }
        };
        return page;
    }

    private TextView circle(String glyph, int bgColor, int fgColor, int size) {
        TextView t = Ui.label(m, glyph, 26f, fgColor, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.ripple(m, bgColor, Ui.dp(m, size / 2)));
        return t;
    }

    private TextView mkSmall(String glyph) {
        TextView t = Ui.label(m, glyph, 16f, Ui.SUB, true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void buildRows(LinearLayout listBox) {
        rowViews.clear();
        yesViews.clear();
        noViews.clear();
        for (int i = 0; i < k.students.size(); i++) {
            final int idx = i;
            final Student s = k.students.get(i);
            LinearLayout row = new LinearLayout(m);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(m, 14), Ui.dp(m, 9), Ui.dp(m, 10), Ui.dp(m, 9));

            TextView idxT = Ui.label(m, s.seq.length() > 0 ? s.seq : String.valueOf(i + 1), 12f, Ui.SUB, false);
            row.addView(idxT, Screens.lp(Ui.dp(m, 28), LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout col = new LinearLayout(m);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView name = Ui.label(m, s.name, 16f, Ui.INK, true);
            name.setText(Ui.annotate(m, s.name, s.pyText()));
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(name);
            if (s.sno.length() > 0) {
                TextView sno = Ui.label(m, s.sno, 11.5f, Ui.SUB, false);
                sno.setPadding(0, Ui.dp(m, 2), 0, 0);
                col.addView(sno);
            }
            row.addView(col, Screens.lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView yes = mkSmall("✓");
            TextView no = mkSmall("✕");
            LinearLayout.LayoutParams yp = Screens.lp(Ui.dp(m, 34), Ui.dp(m, 34));
            yp.rightMargin = Ui.dp(m, 8);
            row.addView(yes, yp);
            row.addView(no, Screens.lp(Ui.dp(m, 34), Ui.dp(m, 34)));

            yes.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    set(idx, st[idx] == Ui.MarkDot.YES ? Ui.MarkDot.NONE : Ui.MarkDot.YES);
                }
            });
            no.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    set(idx, st[idx] == Ui.MarkDot.NO ? Ui.MarkDot.NONE : Ui.MarkDot.NO);
                }
            });
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    set(idx, st[idx] == Ui.MarkDot.YES ? Ui.MarkDot.NONE : Ui.MarkDot.YES);
                }
            });

            LinearLayout.LayoutParams rlp = Screens.lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(m, 6);
            listBox.addView(row, rlp);
            rowViews.add(row);
            yesViews.add(yes);
            noViews.add(no);
        }
    }

    private void applyStyles() {
        for (int i = 0; i < rowViews.size(); i++) {
            int s = st[i];
            LinearLayout row = rowViews.get(i);
            int bg = s == Ui.MarkDot.YES ? Ui.GREEN_SOFT : (s == Ui.MarkDot.NO ? Ui.RED_SOFT : Ui.CARD);
            row.setBackground(Ui.round(bg, Ui.dp(m, 14)));
            styleBtn(yesViews.get(i), Ui.MarkDot.YES, s == Ui.MarkDot.YES, Ui.GREEN);
            styleBtn(noViews.get(i), Ui.MarkDot.NO, s == Ui.MarkDot.NO, Ui.RED);
        }
    }

    private void styleBtn(TextView b, int kind, boolean on, int color) {
        b.setTextColor(on ? Color.WHITE : Ui.SUB);
        b.setBackground(Ui.round(on ? color : Ui.SOFT, Ui.dp(m, 17)));
    }

    private void set(int idx, int s) {
        if (idx < 0 || idx >= st.length) return;
        int prev = st[idx];
        if (prev == s) return;
        st[idx] = s;
        acts.add(new int[]{idx, prev});
        applyStyles();
        if (s == Ui.MarkDot.YES) {
            pop(yesViews.get(idx));
            Main.beep(true);
            m.buzz(12);
        } else if (s == Ui.MarkDot.NO) {
            pop(noViews.get(idx));
            Main.beep(false);
            m.buzz(22);
        }
        updateProgress(true);
    }

    private void pop(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setScaleX(1.24f);
        v.setScaleY(1.24f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(190).setInterpolator(new OvershootInterpolator(2.2f)).start();
    }

    private int marked() {
        int n = 0;
        for (int i = 0; i < st.length; i++) if (st[i] != 0) n++;
        return n;
    }

    private void updateProgress(boolean animate) {
        int mk = marked();
        int total = st.length;
        counter.setText(mk + " / " + total);
        remain.setText(total - mk == 0 ? "全部点到" : ("剩 " + (total - mk)));
        bar.setProgress(total == 0 ? 0f : (float) mk / (float) total, animate);
        if (randHint != null) {
            int left = 0;
            for (int i = 0; i < st.length; i++) if (st[i] == 0) left++;
            randHint.setText(left == 0 ? "没有未点的人了" : ("还有 " + left + " 人未点"));
        }
    }

    private void undo() {
        if (acts.isEmpty()) {
            m.toast("没有可撤销的");
            return;
        }
        int[] a = acts.remove(acts.size() - 1);
        st[a[0]] = a[1];
        applyStyles();
        updateProgress(true);
        m.buzz(8);
    }

    private void switchMode() {
        randomMode = !randomMode;
        modeChip.setText(randomMode ? "顺序 ⇄" : "随机 ⇄");
        View in = randomMode ? randPane : seqPane;
        View out = randomMode ? seqPane : randPane;
        out.setVisibility(View.GONE);
        in.setVisibility(View.VISIBLE);
        in.setAlpha(0f);
        in.animate().alpha(1f).setDuration(170).start();
        if (randomMode && current < 0) drawNext();
    }

    private void drawNext() {
        if (k.students.isEmpty()) return;
        ArrayList<Integer> pool = new ArrayList<Integer>();
        for (int i = 0; i < st.length; i++) if (st[i] == 0) pool.add(i);
        if (pool.isEmpty()) {
            current = -1;
            randName.setText("全部点完");
            randPy.setText("");
            randSno.setText("");
            return;
        }
        final int pick = pool.get((int) (Math.random() * pool.size()));
        final int n = k.students.size();
        final long t0 = System.currentTimeMillis();
        final long dur = 380;
        final Runnable step = new Runnable() {
            public void run() {
                long el = System.currentTimeMillis() - t0;
                if (el < dur) {
                    int r = (int) (Math.random() * n);
                    randName.setText(k.students.get(r).name);
                    randPy.setText(k.students.get(r).pyText());
                    randSno.setText(k.students.get(r).sno);
                    randName.postDelayed(this, 45);
                    return;
                }
                current = pick;
                randName.setText(k.students.get(pick).name);
                randPy.setText(k.students.get(pick).pyText());
                randSno.setText(k.students.get(pick).sno);
                randName.setAlpha(0f);
                randName.setScaleX(0.82f);
                randName.setScaleY(0.82f);
                randPy.setAlpha(0f);
                randName.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(230)
                        .setInterpolator(new OvershootInterpolator(1.2f)).start();
                randPy.animate().alpha(1f).setDuration(230).start();
            }
        };
        step.run();
    }

    private void markCurrent(int state) {
        if (current < 0) {
            drawNext();
            return;
        }
        set(current, st[current] == state ? Ui.MarkDot.NONE : state);
        final boolean advance = st[current] == state || st[current] == Ui.MarkDot.NONE;
        if (advance) {
            final int was = current;
            randName.postDelayed(new Runnable() {
                public void run() {
                    if (current != was) return;
                    current = -1;
                    drawNext();
                }
            }, 240);
        }
    }

    private void end() {
        int mk = marked();
        if (mk == 0) {
            m.toast("还没点名，已退出");
            m.rollGuard = null;
            m.popRefresh();
            return;
        }
        int ok = 0;
        int no = 0;
        for (int i = 0; i < st.length; i++) {
            if (st[i] == Ui.MarkDot.YES) ok++;
            else if (st[i] == Ui.MarkDot.NO) no++;
        }
        final int fok = ok;
        final int fno = no;
        m.dlg().setTitle("结束这次点名？")
                .setMessage("到 " + ok + " · 缺 " + no + " · 未点 " + (st.length - mk))
                .setPositiveButton("保存并结束", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        save(fok, fno);
                    }
                })
                .setNegativeButton("继续点名", null)
                .show();
    }

    private void save(int ok, int no) {
        RollSession s = m.store.newSession(k, randomMode ? "rand" : "seq");
        long now = System.currentTimeMillis();
        for (int i = 0; i < st.length; i++) {
            if (st[i] == 0) continue;
            Mark mk = new Mark();
            mk.idx = i;
            mk.st = st[i];
            mk.at = now;
            s.marks.add(mk);
        }
        m.store.saveSession(s);
        m.rollGuard = null;
        m.popRefresh();
        m.toast("已保存 · 到 " + ok + " 缺 " + no);
    }
}
