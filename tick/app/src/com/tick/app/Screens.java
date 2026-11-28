package com.tick.app;

import android.graphics.Color;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

class Screens {
    static final int PAD = 18;

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    static int MT(Main m, View v, int top) {
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (p == null) return 0;
        p.topMargin = Ui.dp(m, top);
        v.setLayoutParams(p);
        return top;
    }

    static LinearLayout page(Main m) {
        LinearLayout v = new LinearLayout(m);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackgroundColor(Ui.BG);
        int p = Ui.dp(m, PAD);
        v.setPadding(p, Ui.dp(m, 12), p, Ui.dp(m, 16));
        return v;
    }

    static EditText input(Main m, String hint, int maxLen) {
        EditText e = new EditText(m);
        e.setHint(hint);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        e.setTextColor(Ui.INK);
        e.setHintTextColor(Ui.SUB);
        e.setBackground(Ui.round(Ui.SOFT, Ui.dp(m, 14)));
        e.setPadding(Ui.dp(m, 16), Ui.dp(m, 14), Ui.dp(m, 16), Ui.dp(m, 14));
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        if (maxLen > 0) {
            InputFilter[] f = new InputFilter[]{new InputFilter.LengthFilter(maxLen)};
            e.setFilters(f);
        }
        return e;
    }

    static LinearLayout topBar(final Main m, String title, String rightText, final Runnable onRight, final Runnable onBack) {
        LinearLayout row = new LinearLayout(m);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Ui.label(m, "\u2039", 30f, Ui.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (onBack != null) onBack.run();
            }
        });
        row.addView(back, lp(Ui.dp(m, 32), Ui.dp(m, 42)));
        TextView t = Ui.label(m, title, 19f, Ui.INK, true);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(t, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (rightText != null) {
            TextView r = Ui.ghost(m, rightText);
            r.setPadding(Ui.dp(m, 12), Ui.dp(m, 7), Ui.dp(m, 12), Ui.dp(m, 7));
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (onRight != null) onRight.run();
                }
            });
            row.addView(r, lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        row.setPadding(0, 0, 0, Ui.dp(m, 10));
        return row;
    }

    // ---------- first run ----------

    static View setup(final Main m) {
        LinearLayout page = page(m);
        page.setGravity(Gravity.CENTER);
        LinearLayout box = new LinearLayout(m);
        box.setOrientation(LinearLayout.VERTICAL);

        TextView title = Ui.label(m, "Tick", 44f, Ui.INK, true);
        title.setTypeface(Ui.black());
        title.setLetterSpacing(0.02f);
        box.addView(title);
        TextView sub = Ui.label(m, "本地点名 · 数据只存在这台手机上", 13f, Ui.SUB, false);
        LinearLayout.LayoutParams sp = lp(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(m, 8);
        box.addView(sub, sp);

        final EditText name = input(m, "你的名字，如：张老师", 20);
        LinearLayout.LayoutParams np = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        np.topMargin = Ui.dp(m, 28);
        box.addView(name, np);

        final TextView go = Ui.pill(m, "创建管理员并进入", Ui.INK, Color.WHITE);
        LinearLayout.LayoutParams gp = lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(m, 54));
        gp.topMargin = Ui.dp(m, 14);
        box.addView(go, gp);
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String n = name.getText().toString().trim();
                if (n.length() == 0) {
                    m.toast("先填一个名字");
                    return;
                }
                Admin a = m.store.addAdmin(n);
                m.store.activeAdminId = a.id;
                m.store.save();
                m.openHome();
            }
        });
        box.setPadding(Ui.dp(m, 4), 0, Ui.dp(m, 4), 0);
        page.addView(box, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return page;
    }

    // ---------- home ----------

    static View home(final Main m) {
        final Store st = m.store;
        LinearLayout page = page(m);

        LinearLayout head = new LinearLayout(m);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = Ui.label(m, "Tick", 32f, Ui.INK, true);
        logo.setTypeface(Ui.black());
        head.addView(logo, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final Admin a = st.active();
        TextView chip = Ui.label(m, a == null ? "无管理员" : a.name, 13f, Ui.INK, true);
        chip.setPadding(Ui.dp(m, 13), Ui.dp(m, 8), Ui.dp(m, 13), Ui.dp(m, 8));
        chip.setBackground(Ui.ripple(m, 0xFFE9E9E4, Ui.dp(m, 20)));
        chip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.openAdmin();
            }
        });
        head.addView(chip);
        page.addView(head, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ArrayList<Klass> ks = a == null ? new ArrayList<Klass>() : st.classesOf(a.id);
        int total = 0;
        for (int i = 0; i < ks.size(); i++) total += ks.get(i).students.size();
        String meta = a == null ? "先建一个管理员" : ("分管 " + ks.size() + "/10 个班级 · 共 " + total + " 名学生");
        TextView metaT = Ui.label(m, meta, 12.5f, Ui.SUB, false);
        LinearLayout.LayoutParams mp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mp.topMargin = Ui.dp(m, 6);
        mp.bottomMargin = Ui.dp(m, 16);
        page.addView(metaT, mp);

        ScrollView sc = new ScrollView(m);
        sc.setClipToPadding(false);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(m);
        list.setOrientation(LinearLayout.VERTICAL);
        sc.addView(list, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(sc, lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (ks.isEmpty()) {
            list.addView(emptyBox(m, "还没有班级", "点下面「新建班级」，再导入名单"));
        } else {
            for (int i = 0; i < ks.size(); i++) {
                View card = classCard(m, ks.get(i));
                LinearLayout.LayoutParams cp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                cp.bottomMargin = Ui.dp(m, 10);
                list.addView(card, cp);
            }
        }

        final TextView add = Ui.pill(m, "＋ 新建班级", Ui.INK, Color.WHITE);
        LinearLayout.LayoutParams ap = lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(m, 52));
        ap.topMargin = Ui.dp(m, 12);
        page.addView(add, ap);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.newClassDialog();
            }
        });
        return page;
    }

    static View emptyBox(Main m, String title, String sub) {
        LinearLayout box = new LinearLayout(m);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(m, 4), Ui.dp(m, 40), Ui.dp(m, 4), Ui.dp(m, 40));
        TextView t = Ui.label(m, title, 15f, Ui.INK, true);
        TextView s = Ui.label(m, sub, 12.5f, Ui.SUB, false);
        s.setPadding(0, Ui.dp(m, 6), 0, 0);
        box.addView(t);
        box.addView(s);
        return box;
    }

    static View classCard(final Main m, final Klass k) {
        LinearLayout card = new LinearLayout(m);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(m, 16), Ui.dp(m, 15), Ui.dp(m, 14), Ui.dp(m, 15));
        card.setBackground(Ui.ripple(m, Ui.CARD, Ui.dp(m, 18)));
        card.setElevation(Ui.fdp(m, 1f));

        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.label(m, k.name, 16.5f, Ui.INK, true);
        RollSession last = m.store.lastOf(k.id);
        String meta = k.students.size() + " 人";
        if (last != null) meta = meta + " · " + Ui.ago(last.startedAt) + "点过名";
        else meta = meta + " · 还没点名";
        TextView sub = Ui.label(m, meta, 12.5f, Ui.SUB, false);
        sub.setPadding(0, Ui.dp(m, 5), 0, 0);
        col.addView(name);
        col.addView(sub);
        card.addView(col, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView chev = Ui.label(m, "\u203a", 22f, Ui.LINE_STRONG, false);
        card.addView(chev);

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.openClass(k.id);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                m.classMenu(k.id);
                return true;
            }
        });
        return card;
    }

    // ---------- class ----------

    static View klass(final Main m, final String classId) {
        final Klass k = m.store.klass(classId);
        if (k == null) return home(m);
        LinearLayout page = page(m);
        page.addView(topBar(m, k.name, "\u22ef", new Runnable() {
            public void run() {
                m.classMenu(classId);
            }
        }, new Runnable() {
            public void run() {
                m.back();
            }
        }));

        RollSession last = m.store.lastOf(k.id);
        String meta = "共 " + k.students.size() + " 人";
        if (last != null) {
            meta = meta + " · 上次点名 " + Ui.ago(last.startedAt) + "（到 " + last.count(1) + " / 缺 " + last.count(2) + "）";
        }
        TextView metaT = Ui.label(m, meta, 12.5f, Ui.SUB, false);
        LinearLayout.LayoutParams mp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mp.topMargin = Ui.dp(m, 2);
        mp.bottomMargin = Ui.dp(m, 14);
        page.addView(metaT, mp);

        final TextView start = Ui.pill(m, "开始点名", Ui.INK, Color.WHITE);
        page.addView(start, lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(m, 54)));
        start.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (k.students.isEmpty()) {
                    m.toast("先导入名单再点名");
                    return;
                }
                m.openRoll(classId);
            }
        });

        LinearLayout row = new LinearLayout(m);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rp = lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(m, 44));
        rp.topMargin = Ui.dp(m, 10);
        rp.bottomMargin = Ui.dp(m, 14);
        page.addView(row, rp);

        TextView imp = Ui.ghost(m, "导入文件");
        LinearLayout.LayoutParams ip = lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        ip.rightMargin = Ui.dp(m, 8);
        row.addView(imp, ip);
        imp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.pickFile(classId);
            }
        });

        TextView paste = Ui.ghost(m, "粘贴名单");
        LinearLayout.LayoutParams pp = lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        pp.rightMargin = Ui.dp(m, 8);
        row.addView(paste, pp);
        paste.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.importFromClipboard(classId);
            }
        });

        TextView hist = Ui.ghost(m, "点名记录");
        row.addView(hist, lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        hist.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.openHistory(classId);
            }
        });

        ScrollView sc = new ScrollView(m);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(m);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackground(Ui.round(Ui.CARD, Ui.dp(m, 16)));
        sc.addView(list, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(sc, lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (k.students.isEmpty()) {
            list.addView(emptyBox(m, "名单是空的", "「导入文件」支持 .xlsx / .csv / .txt；把名单复制后点「粘贴名单」也行"));
        } else {
            for (int i = 0; i < k.students.size(); i++) {
                list.addView(studentRow(m, k.students.get(i), i, i == k.students.size() - 1));
            }
        }
        return page;
    }

    static View studentRow(Main m, Student s, int index, boolean lastRow) {
        LinearLayout row = new LinearLayout(m);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(m, 16), Ui.dp(m, 12), Ui.dp(m, 16), Ui.dp(m, 12));

        TextView idx = Ui.label(m, s.seq.length() > 0 ? s.seq : String.valueOf(index + 1), 12.5f, Ui.SUB, false);
        row.addView(idx, lp(Ui.dp(m, 30), LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.label(m, s.name, 15.5f, Ui.INK, false);
        col.addView(name);
        if (s.sno.length() > 0) {
            TextView sno = Ui.label(m, s.sno, 12f, Ui.SUB, false);
            sno.setPadding(0, Ui.dp(m, 3), 0, 0);
            col.addView(sno);
        }
        row.addView(col, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (s.extra.length() > 0) {
            TextView ex = Ui.label(m, s.extra, 12f, Ui.SUB, false);
            ex.setSingleLine(true);
            ex.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(ex, lp(Ui.dp(m, 90), LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        if (!lastRow) {
            LinearLayout wrap = new LinearLayout(m);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(row, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            View line = new View(m);
            line.setBackgroundColor(Ui.LINE);
            LinearLayout.LayoutParams lpLine = lp(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(m, 0.6f)));
            lpLine.leftMargin = Ui.dp(m, 46);
            wrap.addView(line, lpLine);
            return wrap;
        }
        return row;
    }

    // ---------- admins ----------

    static View admins(final Main m) {
        LinearLayout page = page(m);
        page.addView(topBar(m, "管理员", null, null, new Runnable() {
            public void run() {
                m.back();
            }
        }));

        TextView hint = Ui.label(m, "管理员只记名字，用来区分各自分管的班级，每个管理员最多 10 个班。", 12.5f, Ui.SUB, false);
        LinearLayout.LayoutParams hp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.bottomMargin = Ui.dp(m, 14);
        page.addView(hint, hp);

        ScrollView sc = new ScrollView(m);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(m);
        list.setOrientation(LinearLayout.VERTICAL);
        sc.addView(list, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(sc, lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        final String activeId = m.store.activeAdminId;
        for (int i = 0; i < m.store.admins.size(); i++) {
            final Admin a = m.store.admins.get(i);
            LinearLayout card = new LinearLayout(m);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(Ui.dp(m, 16), Ui.dp(m, 15), Ui.dp(m, 16), Ui.dp(m, 15));
            card.setBackground(Ui.ripple(m, Ui.CARD, Ui.dp(m, 16)));

            LinearLayout col = new LinearLayout(m);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView name = Ui.label(m, a.name, 16f, Ui.INK, true);
            TextView meta = Ui.label(m, m.store.classCount(a.id) + "/10 个班级", 12.5f, Ui.SUB, false);
            meta.setPadding(0, Ui.dp(m, 4), 0, 0);
            col.addView(name);
            col.addView(meta);
            card.addView(col, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tag = Ui.label(m, a.id.equals(activeId) ? "当前" : "切换", 12.5f, a.id.equals(activeId) ? Ui.GREEN : Ui.SUB, true);
            tag.setPadding(Ui.dp(m, 12), Ui.dp(m, 7), Ui.dp(m, 12), Ui.dp(m, 7));
            tag.setBackground(Ui.round(a.id.equals(activeId) ? Ui.GREEN_SOFT : Ui.SOFT, Ui.dp(m, 14)));
            card.addView(tag);

            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    m.store.activeAdminId = a.id;
                    m.store.save();
                    m.openHome();
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    if (m.store.admins.size() <= 1) {
                        m.toast("至少保留一个管理员");
                        return true;
                    }
                    m.confirmDeleteAdmin(a.id, a.name);
                    return true;
                }
            });

            LinearLayout.LayoutParams cp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = Ui.dp(m, 10);
            list.addView(card, cp);
        }

        final TextView add = Ui.pill(m, "＋ 新建管理员", Ui.INK, Color.WHITE);
        LinearLayout.LayoutParams ap = lp(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(m, 52));
        ap.topMargin = Ui.dp(m, 12);
        page.addView(add, ap);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                m.newAdminDialog();
            }
        });
        return page;
    }

    // ---------- history ----------

    static View history(final Main m, final String classId) {
        final Klass k = m.store.klass(classId);
        LinearLayout page = page(m);
        page.addView(topBar(m, "点名记录", null, null, new Runnable() {
            public void run() {
                m.back();
            }
        }));

        ArrayList<RollSession> list = m.store.sessionsOf(classId);
        TextView hint = Ui.label(m, k == null ? "" : (k.name + " · 共 " + list.size() + " 次"), 12.5f, Ui.SUB, false);
        LinearLayout.LayoutParams hp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.bottomMargin = Ui.dp(m, 14);
        page.addView(hint, hp);

        ScrollView sc = new ScrollView(m);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(m);
        box.setOrientation(LinearLayout.VERTICAL);
        sc.addView(box, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(sc, lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (list.isEmpty()) {
            box.addView(emptyBox(m, "还没有点名记录", "回到班级，点「开始点名」"));
            return page;
        }
        for (int i = 0; i < list.size(); i++) {
            final RollSession s = list.get(i);
            LinearLayout card = new LinearLayout(m);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(Ui.dp(m, 16), Ui.dp(m, 14), Ui.dp(m, 16), Ui.dp(m, 14));
            card.setBackground(Ui.ripple(m, Ui.CARD, Ui.dp(m, 16)));

            LinearLayout col = new LinearLayout(m);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView when = Ui.label(m, Ui.time(s.startedAt) + " · " + (s.marks.size() > 0 ? "" : "") + modeName(s.mode), 15f, Ui.INK, true);
            int unmarked = s.rosterSize - s.marks.size();
            if (unmarked < 0) unmarked = 0;
            TextView stat = Ui.label(m, "到 " + s.count(1) + " · 缺 " + s.count(2) + " · 未点 " + unmarked, 12.5f, Ui.SUB, false);
            stat.setPadding(0, Ui.dp(m, 4), 0, 0);
            col.addView(when);
            col.addView(stat);
            card.addView(col, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView chev = Ui.label(m, "\u203a", 22f, Ui.LINE_STRONG, false);
            card.addView(chev);

            final String sid = s.id;
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    m.openSession(sid);
                }
            });
            LinearLayout.LayoutParams cp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = Ui.dp(m, 10);
            box.addView(card, cp);
        }
        return page;
    }

    static String modeName(String mode) {
        return "rand".equals(mode) ? "随机点名" : "顺序点名";
    }

    static View sessionDetail(final Main m, final String sessionId) {
        final RollSession s = m.store.session(sessionId);
        if (s == null) return page(m);
        final Klass k = m.store.klass(s.classId);
        LinearLayout page = page(m);
        page.addView(topBar(m, k == null ? "记录" : k.name, null, null, new Runnable() {
            public void run() {
                m.back();
            }
        }));

        int unmarked = s.rosterSize - s.marks.size();
        if (unmarked < 0) unmarked = 0;
        LinearLayout stats = new LinearLayout(m);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setBackground(Ui.round(Ui.CARD, Ui.dp(m, 16)));
        stats.setPadding(Ui.dp(m, 6), Ui.dp(m, 14), Ui.dp(m, 6), Ui.dp(m, 14));
        stats.addView(statCell(m, "到", s.count(1), Ui.GREEN, 1f));
        stats.addView(statCell(m, "缺", s.count(2), Ui.RED, 1f));
        stats.addView(statCell(m, "未点", unmarked, Ui.SUB, 1f));
        LinearLayout.LayoutParams sp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.bottomMargin = Ui.dp(m, 10);
        page.addView(stats, sp);

        TextView when = Ui.label(m, Ui.time(s.startedAt) + " 开始 · " + modeName(s.mode) + " · 名单 " + s.rosterSize + " 人", 12.5f, Ui.SUB, false);
        LinearLayout.LayoutParams wp = lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wp.bottomMargin = Ui.dp(m, 12);
        page.addView(when, wp);

        ScrollView sc = new ScrollView(m);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(m);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackground(Ui.round(Ui.CARD, Ui.dp(m, 16)));
        sc.addView(list, lp(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        page.addView(sc, lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (k == null) return page;
        int[] status = new int[k.students.size()];
        for (int i = 0; i < s.marks.size(); i++) {
            Mark mk = s.marks.get(i);
            if (mk.idx >= 0 && mk.idx < status.length) status[mk.idx] = mk.st;
        }
        for (int i = 0; i < k.students.size(); i++) {
            Student st = k.students.get(i);
            LinearLayout row = new LinearLayout(m);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(m, 16), Ui.dp(m, 12), Ui.dp(m, 16), Ui.dp(m, 12));
            TextView idx = Ui.label(m, st.seq.length() > 0 ? st.seq : String.valueOf(i + 1), 12.5f, Ui.SUB, false);
            row.addView(idx, lp(Ui.dp(m, 30), LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView name = Ui.label(m, st.name, 15.5f, Ui.INK, false);
            row.addView(name, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            int stt = status[i];
            TextView tag = Ui.label(m, stt == 1 ? "到" : (stt == 2 ? "缺" : "未点"), 12.5f,
                    stt == 1 ? Ui.GREEN : (stt == 2 ? Ui.RED : Ui.SUB), true);
            row.addView(tag);
            list.addView(row);
            if (i < k.students.size() - 1) {
                View line = new View(m);
                line.setBackgroundColor(Ui.LINE);
                LinearLayout.LayoutParams lpLine = lp(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(m, 0.6f)));
                lpLine.leftMargin = Ui.dp(m, 46);
                list.addView(line, lpLine);
            }
        }
        return page;
    }

    static View statCell(Main m, String label, int value, int color, float weight) {
        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        TextView v = Ui.label(m, String.valueOf(value), 22f, color, true);
        v.setGravity(Gravity.CENTER);
        TextView l = Ui.label(m, label, 12f, Ui.SUB, false);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, Ui.dp(m, 3), 0, 0);
        col.addView(v);
        col.addView(l);
        LinearLayout.LayoutParams p = lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        col.setLayoutParams(p);
        return col;
    }
}
