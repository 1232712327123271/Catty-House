package com.tick.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.UUID;

class Student {
    String seq = "";
    String name = "";
    String sno = "";
    String extra = "";
    /** Pinyin of the name, filled on import and by Store.migrate(). */
    String py = "";

    Student() {
    }

    Student(String seq, String name, String sno, String extra) {
        this(seq, name, sno, extra, null);
    }

    Student(String seq, String name, String sno, String extra, String py) {
        this.seq = seq == null ? "" : seq;
        this.name = name == null ? "" : name;
        this.sno = sno == null ? "" : sno;
        this.extra = extra == null ? "" : extra;
        this.py = py == null ? "" : py;
    }

    /** Pinyin to show after the name; computed on demand for records saved by 1.x. */
    String pyText() {
        if (py.length() == 0) py = Py.display(name);
        return py;
    }

    JSONObject json() {
        JSONObject o = new JSONObject();
        try {
            o.put("seq", seq);
            o.put("name", name);
            o.put("sno", sno);
            o.put("extra", extra);
            o.put("py", pyText());
        } catch (Exception e) {
        }
        return o;
    }

    static Student from(JSONObject o) {
        return new Student(o.optString("seq"), o.optString("name"), o.optString("sno"),
                o.optString("extra"), o.optString("py"));
    }
}

class Klass {
    String id = "";
    String name = "";
    String adminId = "";
    long createdAt = 0L;
    ArrayList<Student> students = new ArrayList<Student>();

    JSONObject json() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("adminId", adminId);
            o.put("createdAt", createdAt);
            JSONArray arr = new JSONArray();
            for (int i = 0; i < students.size(); i++) arr.put(students.get(i).json());
            o.put("students", arr);
        } catch (Exception e) {
        }
        return o;
    }

    static Klass from(JSONObject o) {
        Klass k = new Klass();
        k.id = o.optString("id");
        k.name = o.optString("name");
        k.adminId = o.optString("adminId");
        k.createdAt = o.optLong("createdAt");
        JSONArray arr = o.optJSONArray("students");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject so = arr.optJSONObject(i);
                if (so != null) k.students.add(Student.from(so));
            }
        }
        return k;
    }
}

class Admin {
    String id = "";
    String name = "";
    ArrayList<String> classIds = new ArrayList<String>();

    JSONObject json() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            JSONArray arr = new JSONArray();
            for (int i = 0; i < classIds.size(); i++) arr.put(classIds.get(i));
            o.put("classIds", arr);
        } catch (Exception e) {
        }
        return o;
    }

    static Admin from(JSONObject o) {
        Admin a = new Admin();
        a.id = o.optString("id");
        a.name = o.optString("name");
        JSONArray arr = o.optJSONArray("classIds");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) a.classIds.add(arr.optString(i));
        }
        return a;
    }
}

class Mark {
    int idx = 0;
    int st = 0;
    long at = 0L;

    JSONObject json() {
        JSONObject o = new JSONObject();
        try {
            o.put("i", idx);
            o.put("s", st);
            o.put("t", at);
        } catch (Exception e) {
        }
        return o;
    }

    static Mark from(JSONObject o) {
        Mark m = new Mark();
        m.idx = o.optInt("i");
        m.st = o.optInt("s");
        m.at = o.optLong("t");
        return m;
    }
}

class RollSession {
    String id = "";
    String classId = "";
    String adminId = "";
    String mode = "seq";
    long startedAt = 0L;
    long endedAt = 0L;
    int rosterSize = 0;
    ArrayList<Mark> marks = new ArrayList<Mark>();

    int count(int st) {
        int n = 0;
        for (int i = 0; i < marks.size(); i++) if (marks.get(i).st == st) n++;
        return n;
    }

    JSONObject json() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("classId", classId);
            o.put("adminId", adminId);
            o.put("mode", mode);
            o.put("startedAt", startedAt);
            o.put("endedAt", endedAt);
            o.put("rosterSize", rosterSize);
            JSONArray arr = new JSONArray();
            for (int i = 0; i < marks.size(); i++) arr.put(marks.get(i).json());
            o.put("marks", arr);
        } catch (Exception e) {
        }
        return o;
    }

    static RollSession from(JSONObject o) {
        RollSession s = new RollSession();
        s.id = o.optString("id");
        s.classId = o.optString("classId");
        s.adminId = o.optString("adminId");
        s.mode = o.optString("mode", "seq");
        s.startedAt = o.optLong("startedAt");
        s.endedAt = o.optLong("endedAt");
        s.rosterSize = o.optInt("rosterSize");
        JSONArray arr = o.optJSONArray("marks");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject mo = arr.optJSONObject(i);
                if (mo != null) s.marks.add(Mark.from(mo));
            }
        }
        return s;
    }
}

class Store {
    static final String FILE_NAME = "tick.json";
    /** 1 = initial release, 2 = students carry pinyin. */
    static final int VERSION = 2;
    static final int MAX_SESSIONS = 400;

    ArrayList<Admin> admins = new ArrayList<Admin>();
    ArrayList<Klass> classes = new ArrayList<Klass>();
    ArrayList<RollSession> sessions = new ArrayList<RollSession>();
    String activeAdminId = "";
    File file;

    static String uid() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    static Store load(Context c) {
        return load(new File(c.getFilesDir(), FILE_NAME));
    }

    /** Same as load(Context) without the Android dependency, so tests can use it. */
    static Store load(File f) {
        Store s = new Store();
        s.file = f;
        if (f != null && f.exists()) {
            try {
                String txt = readFile(f);
                s.parse(txt);
            } catch (Exception e) {
            }
        }
        return s;
    }

    /**
     * Fills in pinyin for students saved by 1.x (and any record still missing it).
     * Returns how many records were touched; call save() when it is not zero.
     */
    int migrate() {
        int n = 0;
        for (int i = 0; i < classes.size(); i++) {
            Klass k = classes.get(i);
            for (int j = 0; j < k.students.size(); j++) {
                Student st = k.students.get(j);
                if (st.py.length() == 0) {
                    String p = Py.display(st.name);
                    if (p.length() > 0) {
                        st.py = p;
                        n++;
                    }
                }
            }
        }
        return n;
    }

    static String readFile(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    void parse(String t) throws Exception {
        JSONObject o = new JSONObject(t);
        activeAdminId = o.optString("activeAdminId", "");
        JSONArray ja = o.optJSONArray("admins");
        if (ja != null) {
            for (int i = 0; i < ja.length(); i++) {
                JSONObject ao = ja.optJSONObject(i);
                if (ao != null) admins.add(Admin.from(ao));
            }
        }
        JSONArray jc = o.optJSONArray("classes");
        if (jc != null) {
            for (int i = 0; i < jc.length(); i++) {
                JSONObject ko = jc.optJSONObject(i);
                if (ko != null) classes.add(Klass.from(ko));
            }
        }
        JSONArray js = o.optJSONArray("sessions");
        if (js != null) {
            for (int i = 0; i < js.length(); i++) {
                JSONObject so = js.optJSONObject(i);
                if (so != null) sessions.add(RollSession.from(so));
            }
        }
    }

    String dump() {
        JSONObject o = new JSONObject();
        try {
            o.put("version", VERSION);
            o.put("activeAdminId", activeAdminId);
            JSONArray ja = new JSONArray();
            for (int i = 0; i < admins.size(); i++) ja.put(admins.get(i).json());
            o.put("admins", ja);
            JSONArray jc = new JSONArray();
            for (int i = 0; i < classes.size(); i++) jc.put(classes.get(i).json());
            o.put("classes", jc);
            JSONArray js = new JSONArray();
            for (int i = 0; i < sessions.size(); i++) js.put(sessions.get(i).json());
            o.put("sessions", js);
        } catch (Exception e) {
        }
        return o.toString();
    }

    void save() {
        if (file == null) return;
        try {
            File tmp = new File(file.getAbsolutePath() + ".tmp");
            FileOutputStream fo = new FileOutputStream(tmp);
            fo.write(dump().getBytes("UTF-8"));
            fo.flush();
            fo.close();
            if (file.exists()) file.delete();
            tmp.renameTo(file);
        } catch (Exception e) {
        }
    }

    Admin active() {
        for (int i = 0; i < admins.size(); i++) {
            if (admins.get(i).id.equals(activeAdminId)) return admins.get(i);
        }
        return admins.isEmpty() ? null : admins.get(0);
    }

    Admin admin(String id) {
        for (int i = 0; i < admins.size(); i++) if (admins.get(i).id.equals(id)) return admins.get(i);
        return null;
    }

    Klass klass(String id) {
        for (int i = 0; i < classes.size(); i++) if (classes.get(i).id.equals(id)) return classes.get(i);
        return null;
    }

    RollSession session(String id) {
        for (int i = 0; i < sessions.size(); i++) if (sessions.get(i).id.equals(id)) return sessions.get(i);
        return null;
    }

    ArrayList<Klass> classesOf(String adminId) {
        ArrayList<Klass> r = new ArrayList<Klass>();
        for (int i = 0; i < classes.size(); i++) {
            Klass k = classes.get(i);
            if (k.adminId.equals(adminId)) r.add(k);
        }
        return r;
    }

    int classCount(String adminId) {
        int n = 0;
        for (int i = 0; i < classes.size(); i++) if (classes.get(i).adminId.equals(adminId)) n++;
        return n;
    }

    Admin addAdmin(String name) {
        Admin a = new Admin();
        a.id = uid();
        a.name = name;
        admins.add(a);
        if (activeAdminId.length() == 0) activeAdminId = a.id;
        save();
        return a;
    }

    boolean hasAdminName(String name) {
        for (int i = 0; i < admins.size(); i++) if (admins.get(i).name.equals(name)) return true;
        return false;
    }

    void removeAdmin(String id) {
        if (admins.size() <= 1 || id == null) return;
        ArrayList<String> cids = new ArrayList<String>();
        for (int i = 0; i < classes.size(); i++) if (classes.get(i).adminId.equals(id)) cids.add(classes.get(i).id);
        for (int i = 0; i < cids.size(); i++) removeClass(cids.get(i));
        for (int i = admins.size() - 1; i >= 0; i--) if (admins.get(i).id.equals(id)) admins.remove(i);
        if (activeAdminId.equals(id)) activeAdminId = admins.isEmpty() ? "" : admins.get(0).id;
        save();
    }

    Klass addClass(String name) {
        Admin a = active();
        if (a == null) return null;
        Klass k = new Klass();
        k.id = uid();
        k.name = name;
        k.adminId = a.id;
        k.createdAt = System.currentTimeMillis();
        classes.add(k);
        a.classIds.add(k.id);
        save();
        return k;
    }

    void removeClass(String id) {
        for (int i = classes.size() - 1; i >= 0; i--) {
            if (classes.get(i).id.equals(id)) classes.remove(i);
        }
        for (int i = 0; i < admins.size(); i++) {
            Admin a = admins.get(i);
            for (int j = a.classIds.size() - 1; j >= 0; j--) if (a.classIds.get(j).equals(id)) a.classIds.remove(j);
        }
        for (int i = sessions.size() - 1; i >= 0; i--) if (sessions.get(i).classId.equals(id)) sessions.remove(i);
        save();
    }

    void renameClass(String id, String name) {
        Klass k = klass(id);
        if (k == null) return;
        k.name = name;
        save();
    }

    RollSession newSession(Klass k, String mode) {
        RollSession s = new RollSession();
        s.id = uid();
        s.classId = k.id;
        s.adminId = k.adminId;
        s.mode = mode;
        s.startedAt = System.currentTimeMillis();
        s.rosterSize = k.students.size();
        return s;
    }

    void saveSession(RollSession s) {
        s.endedAt = System.currentTimeMillis();
        sessions.add(s);
        while (sessions.size() > MAX_SESSIONS) sessions.remove(0);
        save();
    }

    ArrayList<RollSession> sessionsOf(String classId) {
        ArrayList<RollSession> r = new ArrayList<RollSession>();
        for (int i = 0; i < sessions.size(); i++) {
            RollSession s = sessions.get(i);
            if (s.classId.equals(classId)) r.add(s);
        }
        Collections.sort(r, new Comparator<RollSession>() {
            public int compare(RollSession a, RollSession b) {
                if (a.startedAt == b.startedAt) return 0;
                return a.startedAt > b.startedAt ? -1 : 1;
            }
        });
        return r;
    }

    RollSession lastOf(String classId) {
        ArrayList<RollSession> r = sessionsOf(classId);
        return r.isEmpty() ? null : r.get(0);
    }
}
