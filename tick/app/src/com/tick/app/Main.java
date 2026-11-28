package com.tick.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.provider.OpenableColumns;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

public class Main extends Activity {
    static final int REQ_IMPORT = 1001;

    public Store store;
    public FrameLayout root;
    public Runnable rollGuard;
    private final ArrayList<Make> nav = new ArrayList<Make>();
    private String importTarget;
    private static ToneGenerator tone;

    public interface Make {
        View make();
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = Store.load(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        if (Build.VERSION.SDK_INT >= 23) {
            View dv = getWindow().getDecorView();
            dv.setSystemUiVisibility(dv.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        if (store.admins.isEmpty()) reset(new Make() {
            public View make() {
                return Screens.setup(Main.this);
            }
        });
        else reset(homeMake());
    }

    private Make homeMake() {
        return new Make() {
            public View make() {
                return Screens.home(Main.this);
            }
        };
    }

    public void openHome() {
        reset(homeMake());
    }

    public void openAdmin() {
        push(new Make() {
            public View make() {
                return Screens.admins(Main.this);
            }
        });
    }

    public void openClass(final String id) {
        push(new Make() {
            public View make() {
                return Screens.klass(Main.this, id);
            }
        });
    }

    public void openRoll(final String id) {
        push(new Make() {
            public View make() {
                return new RollScreen(Main.this, id).build();
            }
        });
    }

    public void openHistory(final String id) {
        push(new Make() {
            public View make() {
                return Screens.history(Main.this, id);
            }
        });
    }

    public void openSession(final String id) {
        push(new Make() {
            public View make() {
                return Screens.sessionDetail(Main.this, id);
            }
        });
    }

    public void back() {
        rollGuard = null;
        if (nav.size() > 1) {
            nav.remove(nav.size() - 1);
            render(true);
        }
    }

    public void popRefresh() {
        rollGuard = null;
        if (nav.size() > 1) {
            nav.remove(nav.size() - 1);
            render(true);
        }
    }

    public void refresh() {
        render(true);
    }

    private void push(Make f) {
        nav.add(f);
        render(true);
    }

    private void reset(Make f) {
        nav.clear();
        nav.add(f);
        render(false);
    }

    private void render(boolean animate) {
        if (nav.isEmpty()) return;
        View v = nav.get(nav.size() - 1).make();
        root.removeAllViews();
        root.addView(v, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (animate) {
            v.setAlpha(0f);
            v.setTranslationY(Ui.fdp(this, 8));
            v.animate().alpha(1f).translationY(0f).setDuration(190)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    public void onBackPressed() {
        if (rollGuard != null) {
            rollGuard.run();
            return;
        }
        if (nav.size() > 1) {
            back();
            return;
        }
        super.onBackPressed();
    }

    // ---------- dialogs ----------

    public AlertDialog.Builder dlg() {
        return new AlertDialog.Builder(this, android.R.style.Theme_Material_Light_Dialog_Alert);
    }

    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    public void newClassDialog() {
        final Admin a = store.active();
        if (a == null) {
            toast("先创建管理员");
            return;
        }
        if (store.classCount(a.id) >= 10) {
            toast(a.name + " 已经有 10 个班级了");
            return;
        }
        final EditText e = Screens.input(this, "班级名称，如：三(2)班", 30);
        dlg().setTitle("新建班级")
                .setView(e)
                .setPositiveButton("创建", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n = e.getText().toString().trim();
                        if (n.length() == 0) {
                            toast("班级名称是空的");
                            return;
                        }
                        Klass k = store.addClass(n);
                        refresh();
                        if (k != null) openClass(k.id);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public void renameClassDialog(final String id) {
        final Klass k = store.klass(id);
        if (k == null) return;
        final EditText e = Screens.input(this, "班级名称", 30);
        e.setText(k.name);
        dlg().setTitle("重命名班级")
                .setView(e)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n = e.getText().toString().trim();
                        if (n.length() == 0) {
                            toast("班级名称是空的");
                            return;
                        }
                        store.renameClass(id, n);
                        refresh();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public void confirmDeleteClass(final String id) {
        final Klass k = store.klass(id);
        if (k == null) return;
        dlg().setTitle("删除「" + k.name + "」？")
                .setMessage("名单和这个班的点名记录会一起删掉。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        store.removeClass(id);
                        openHome();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public void classMenu(final String id) {
        final Klass k = store.klass(id);
        if (k == null) return;
        String[] items = new String[]{"重命名", "点名记录", "导入文件", "粘贴导入", "删除班级"};
        dlg().setItems(items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int which) {
                if (which == 0) renameClassDialog(id);
                else if (which == 1) openHistory(id);
                else if (which == 2) pickFile(id);
                else if (which == 3) importFromClipboard(id);
                else confirmDeleteClass(id);
            }
        }).show();
    }

    public void newAdminDialog() {
        final EditText e = Screens.input(this, "管理员名字，如：李老师", 20);
        dlg().setTitle("新建管理员")
                .setView(e)
                .setPositiveButton("创建", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String n = e.getText().toString().trim();
                        if (n.length() == 0) {
                            toast("名字是空的");
                            return;
                        }
                        if (store.hasAdminName(n)) {
                            toast("已经有同名管理员");
                            return;
                        }
                        store.addAdmin(n);
                        refresh();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public void confirmDeleteAdmin(final String id, String name) {
        dlg().setTitle("删除管理员「" + name + "」？")
                .setMessage("他名下的班级和点名记录会一起删掉。")
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        store.removeAdmin(id);
                        openHome();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // ---------- import ----------

    public void pickFile(final String classId) {
        importTarget = classId;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_IMPORT);
        } catch (Exception e) {
            toast("这台设备没有文件选择器");
        }
    }

    /** 直接粘贴名单：剪贴板里的文字按「序号 姓名 学号 信息」同一套规则解析。 */
    public void importFromClipboard(final String classId) {
        importTarget = classId;
        String text = clipboardText();
        if (text == null || text.trim().length() == 0) {
            toast("剪贴板里没有文字");
            return;
        }
        toast("正在读剪贴板");
        try {
            onParsed(Parse.parsePaste(text), null);
        } catch (Exception e) {
            onParsed(null, e);
        }
    }

    private String clipboardText() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) return null;
            ClipData cd = cm.getPrimaryClip();
            if (cd == null || cd.getItemCount() == 0) return null;
            CharSequence cs = cd.getItemAt(0).coerceToText(this);
            return cs == null ? null : cs.toString();
        } catch (Exception e) {
            return null;
        }
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMPORT && res == RESULT_OK && data != null && data.getData() != null) {
            importFrom(data.getData());
        }
    }

    private String displayName(Uri uri) {
        String name = null;
        try {
            Cursor c = getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (c.moveToFirst() && i >= 0) name = c.getString(i);
                c.close();
            }
        } catch (Exception e) {
        }
        if (name == null) name = uri.getLastPathSegment();
        return name == null ? "import" : name;
    }

    private void importFrom(final Uri uri) {
        final String name = displayName(uri);
        toast("正在读 " + name);
        new Thread(new Runnable() {
            public void run() {
                ArrayList<Student> parsed = null;
                Exception err = null;
                File tmp = null;
                try {
                    String lower = name.toLowerCase();
                    String ext = ".txt";
                    if (lower.endsWith(".xlsx")) ext = ".xlsx";
                    else if (lower.endsWith(".xlsm")) ext = ".xlsm";
                    else if (lower.endsWith(".xls")) ext = ".xls";
                    else if (lower.endsWith(".csv")) ext = ".csv";
                    tmp = new File(getCacheDir(), "tick_import_" + System.currentTimeMillis() + ext);
                    InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("读不到这个文件");
                    FileOutputStream fo = new FileOutputStream(tmp);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
                    in.close();
                    fo.flush();
                    fo.close();
                    parsed = Parse.parse(tmp, name);
                } catch (Exception e) {
                    err = e;
                } finally {
                    if (tmp != null) tmp.delete();
                }
                final ArrayList<Student> out = parsed;
                final Exception ferr = err;
                runOnUiThread(new Runnable() {
                    public void run() {
                        onParsed(out, ferr);
                    }
                });
            }
        }).start();
    }

    private void onParsed(final ArrayList<Student> list, Exception err) {
        if (err != null) {
            String msg = err.getMessage();
            if (msg == null) msg = err.getClass().getSimpleName();
            dlg().setTitle("导入失败").setMessage(msg).setPositiveButton("好", null).show();
            return;
        }
        if (list == null || list.isEmpty()) {
            dlg().setTitle("没读到学生")
                    .setMessage("检查内容：第 1 列序号、第 2 列姓名、第 3 列学号，第 4 列信息（可选）。也可以把名单复制后点「粘贴名单」。")
                    .setPositiveButton("好", null).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        int show = Math.min(4, list.size());
        for (int i = 0; i < show; i++) {
            Student s = list.get(i);
            sb.append(s.seq).append("  ").append(s.name).append("  ").append(s.sno);
            if (s.extra.length() > 0) sb.append("  ").append(s.extra);
            sb.append("\n");
        }
        if (list.size() > show) sb.append("…\n");
        sb.append("\n覆盖当前名单，还是追加到后面？");
        dlg().setTitle("读到 " + list.size() + " 名学生")
                .setMessage(sb.toString())
                .setPositiveButton("覆盖", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        commit(list, true);
                    }
                })
                .setNeutralButton("追加", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        commit(list, false);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void commit(ArrayList<Student> list, boolean replace) {
        Klass k = store.klass(importTarget);
        if (k == null) {
            toast("班级已经不在了");
            return;
        }
        if (replace) {
            k.students.clear();
            for (int i = 0; i < list.size(); i++) {
                Student s = list.get(i);
                if (s.seq.length() == 0) s.seq = String.valueOf(i + 1);
                k.students.add(s);
            }
        } else {
            int base = k.students.size();
            for (int i = 0; i < list.size(); i++) {
                Student s = list.get(i);
                if (s.seq.length() == 0) s.seq = String.valueOf(base + i + 1);
                k.students.add(s);
            }
        }
        store.save();
        toast((replace ? "已覆盖 " : "已追加 ") + list.size() + " 人");
        refresh();
    }

    // ---------- feedback ----------

    public static void beep(boolean ok) {
        try {
            if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 55);
            tone.startTone(ok ? ToneGenerator.TONE_PROP_ACK : ToneGenerator.TONE_PROP_NACK, 60);
        } catch (Exception e) {
        }
    }

    public void buzz(int ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(ms);
        } catch (Exception e) {
        }
    }

    protected void onDestroy() {
        super.onDestroy();
        try {
            if (tone != null) {
                tone.release();
                tone = null;
            }
        } catch (Exception e) {
        }
    }
}
