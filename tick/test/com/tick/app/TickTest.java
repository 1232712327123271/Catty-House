package com.tick.app;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;

/** Desktop-JVM checks for Parse and Store. Run: bash test.sh */
public class TickTest {

    static int pass = 0;
    static int fail = 0;
    static File dir;

    static void ok(String name, boolean cond, String detail) {
        if (cond) {
            pass++;
            System.out.println("PASS  " + name);
        } else {
            fail++;
            System.out.println("FAIL  " + name + "  -> " + detail);
        }
    }

    static void eq(String name, Object got, Object want) {
        String g = String.valueOf(got);
        String w = String.valueOf(want);
        ok(name, g.equals(w), "got [" + g + "] want [" + w + "]");
    }

    static File write(String name, byte[] bytes) throws Exception {
        File f = new File(dir, name);
        FileOutputStream fo = new FileOutputStream(f);
        fo.write(bytes);
        fo.close();
        return f;
    }

    static File write(String name, String text) throws Exception {
        return write(name, text.getBytes("UTF-8"));
    }

    static Student at(ArrayList<Student> l, int i) {
        return l.get(i);
    }

    static String dumpList(ArrayList<Student> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            Student s = l.get(i);
            sb.append("[").append(s.seq).append("|").append(s.name).append("|").append(s.sno).append("|").append(s.extra).append("]");
        }
        return sb.toString();
    }

    public static void main(String[] args) throws Exception {
        String base = args.length > 0 ? args[0] : "build/test-tmp";
        dir = new File(base);
        dir.mkdirs();
        System.out.println("work dir: " + dir.getAbsolutePath());

        parseTests();
        xlsxTests();
        sampleFileTests();
        pasteTests();
        storeTests();

        System.out.println();
        System.out.println("RESULT  pass=" + pass + " fail=" + fail);
        if (fail > 0) System.exit(1);
    }

    // ---------------- Parse ----------------

    static void parseTests() throws Exception {
        // 1. csv with the documented header
        File f1 = write("h.csv", "序号,姓名,学号,信息\n1,张三,2024001,班长\n2,李四,2024002,\n3,王五,,体育\n");
        ArrayList<Student> a1 = Parse.parse(f1, "h.csv");
        eq("csv/header count", a1.size(), 3);
        eq("csv/header row1", dumpList(a1).split("\\]")[0] + "]", "[1|张三|2024001|班长]");
        eq("csv/header name3", at(a1, 2).name, "王五");
        eq("csv/header empty sno", at(a1, 2).sno, "");
        eq("csv/header extra3", at(a1, 2).extra, "体育");

        // 2. tab separated, no header
        File f2 = write("n.txt", "1\t张三\t2024001\n2\t李四\t2024002\n");
        ArrayList<Student> a2 = Parse.parse(f2, "n.txt");
        eq("txt/tab count", a2.size(), 2);
        eq("txt/tab row1", dumpList(a2).split("\\]")[0] + "]", "[1|张三|2024001|]");

        // 3. one column: names only, sequence auto-numbered
        File f3 = write("names.txt", "张三\n李四\n王五\n");
        ArrayList<Student> a3 = Parse.parse(f3, "names.txt");
        eq("txt/one-col count", a3.size(), 3);
        eq("txt/one-col seq", at(a3, 2).seq, "3");
        eq("txt/one-col name", at(a3, 1).name, "李四");
        eq("txt/one-col sno", at(a3, 1).sno, "");

        // 4. two columns, second looks like a student number
        File f4 = write("two-a.txt", "张三,2024001\n李四,2024002\n");
        ArrayList<Student> a4 = Parse.parse(f4, "two-a.txt");
        eq("two-col/num name", at(a4, 0).name, "张三");
        eq("two-col/num sno", at(a4, 0).sno, "2024001");

        // 5. two columns, second is a name
        File f5 = write("two-b.txt", "1,张三\n2,李四\n");
        ArrayList<Student> a5 = Parse.parse(f5, "two-b.txt");
        eq("two-col/seq seq", at(a5, 0).seq, "1");
        eq("two-col/seq name", at(a5, 0).name, "张三");
        eq("two-col/seq sno", at(a5, 0).sno, "");

        // 6. GBK encoded file falls back to GBK decoding
        String gbkText = "序号,姓名,学号\n1,张三,2024001\n2,李四,2024002\n";
        File f6 = write("gbk.csv", gbkText.getBytes(Charset.forName("GBK")));
        ArrayList<Student> a6 = Parse.parse(f6, "gbk.csv");
        eq("gbk count", a6.size(), 2);
        eq("gbk name", at(a6, 1).name, "李四");

        // 7. duplicate name+number collapses
        File f7 = write("dup.csv", "张三,2024001\n张三,2024001\n李四,2024002\n");
        ArrayList<Student> a7 = Parse.parse(f7, "dup.csv");
        eq("dedupe count", a7.size(), 2);

        // 8. header columns in a different order
        File f8 = write("reorder.csv", "姓名,学号,序号,信息\n张三,2024001,7,班长\n李四,2024002,8,\n");
        ArrayList<Student> a8 = Parse.parse(f8, "reorder.csv");
        eq("reorder seq", at(a8, 0).seq, "7");
        eq("reorder name", at(a8, 0).name, "张三");
        eq("reorder sno", at(a8, 0).sno, "2024001");
        eq("reorder extra", at(a8, 0).extra, "班长");

        // 9. old .xls is rejected with an actionable message
        File f9 = write("old.xls", "not really xls");
        String msg = "";
        try {
            Parse.parse(f9, "old.xls");
        } catch (Exception e) {
            msg = e.getMessage();
        }
        ok("xls rejection message", msg.contains("另存为"), "msg=" + msg);

        // 10. empty file reports a readable error
        File f10 = write("empty.txt", "");
        String msg10 = "";
        try {
            Parse.parse(f10, "empty.txt");
        } catch (Exception e) {
            msg10 = e.getMessage();
        }
        ok("empty file error", msg10.length() > 0, "msg=" + msg10);

        // 11. blank lines and trailing commas do not break the grid
        File f11 = write("messy.csv", "\n1,张三,2024001,班长\n\n2,李四,2024002,\n\n");
        ArrayList<Student> a11 = Parse.parse(f11, "messy.csv");
        eq("messy count", a11.size(), 2);
    }

    static void xlsxTests() throws Exception {
        File x = new File("samples/示例名单.xlsx");
        ok("xlsx sample exists", x.exists(), x.getAbsolutePath());
        if (!x.exists()) return;
        ArrayList<Student> l = Parse.parse(x, "示例名单.xlsx");
        eq("xlsx count", l.size(), 12);
        eq("xlsx first name", at(l, 0).name, "陈嘉禾");
        eq("xlsx first seq", at(l, 0).seq, "1");
        eq("xlsx first sno", at(l, 0).sno, "2024010101");
        eq("xlsx first extra", at(l, 0).extra, "班长");
        eq("xlsx empty extra", at(l, 1).extra, "");
        eq("xlsx last name", at(l, 11).name, "程与川");
        eq("xlsx last sno", at(l, 11).sno, "2024010112");

        // a zip-looking file without the .xlsx extension still goes through the sheet reader
        File copy = new File(dir, "renamed.bin");
        byte[] b = Parse.readAll(x);
        FileOutputStream fo = new FileOutputStream(copy);
        fo.write(b);
        fo.close();
        ArrayList<Student> l2 = Parse.parse(copy, "renamed.bin");
        eq("xlsx by content", l2.size(), 12);

        // numeric cells: trailing .0 and scientific notation are normalised
        eq("plainNumber .0", Parse.plainNumber("2024001.0"), "2024001");
        eq("plainNumber sci", Parse.plainNumber("1.234E+9"), "1234000000");
        eq("plainNumber text", Parse.plainNumber("007"), "007");
        eq("colIndex A", Parse.colIndex("A1"), 0);
        eq("colIndex AA", Parse.colIndex("AA3"), 26);
        eq("colIndex none", Parse.colIndex("1"), -1);
    }

    static void sampleFileTests() throws Exception {
        String[][] cases = new String[][]{
                {"samples/示例名单.csv", "12"},
                {"samples/示例名单.txt", "12"},
                {"samples/只有姓名.txt", "12"},
        };
        for (int i = 0; i < cases.length; i++) {
            File f = new File(cases[i][0]);
            ok("sample exists " + f.getName(), f.exists(), f.getAbsolutePath());
            if (!f.exists()) continue;
            ArrayList<Student> l = Parse.parse(f, f.getName());
            eq("sample count " + f.getName(), l.size(), Integer.parseInt(cases[i][1]));
            eq("sample first " + f.getName(), at(l, 0).name, "陈嘉禾");
            eq("sample last " + f.getName(), at(l, l.size() - 1).name, "程与川");
        }
        ArrayList<Student> byName = Parse.parse(new File("samples/只有姓名.txt"), "只有姓名.txt");
        eq("names-only seq", at(byName, 0).seq, "1");
        eq("names-only no sno", at(byName, 0).sno, "");
        ArrayList<Student> tabbed = Parse.parse(new File("samples/示例名单.txt"), "示例名单.txt");
        eq("tabbed extra", at(tabbed, 0).extra, "班长");
        eq("tabbed sno", at(tabbed, 2).sno, "2024010103");
    }

    static void pasteTests() throws Exception {
        // 固定列序：序号 姓名 学号 信息，首行表头跳过
        ArrayList<Student> a = Parse.parsePaste("序号\t姓名\t学号\t信息\n1\t陈嘉禾\t2024010101\t班长\n2\t李沐\t2024010102\t");
        eq("paste body count", a.size(), 2);
        eq("paste seq", at(a, 0).seq, "1");
        eq("paste name", at(a, 0).name, "陈嘉禾");
        eq("paste sno", at(a, 0).sno, "2024010101");
        eq("paste extra", at(a, 0).extra, "班长");
        eq("paste empty extra", at(a, 1).extra, "");

        // 三列：信息留空
        ArrayList<Student> b = Parse.parsePaste("3,王五,2024010103\n4,赵六,2024010104");
        eq("paste 3col count", b.size(), 2);
        eq("paste 3col name", at(b, 0).name, "王五");
        eq("paste 3col extra", at(b, 0).extra, "");

        // 单列：只当姓名，序号补齐
        ArrayList<Student> c = Parse.parsePaste("张三\n\n李四");
        eq("paste single count", c.size(), 2);
        eq("paste single name", at(c, 1).name, "李四");
        eq("paste single seq", at(c, 1).seq, "2");

        // 序号空着：自动补
        ArrayList<Student> d = Parse.parsePaste("\t钱七\t2024010105");
        eq("paste auto seq", at(d, 0).seq, "1");
        eq("paste auto name", at(d, 0).name, "钱七");

        // 表头变体也跳过
        ArrayList<Student> e = Parse.parsePaste("no\tname\t学号\n1\t孙八\t2024010106");
        eq("paste en header count", e.size(), 1);
        eq("paste en header name", at(e, 0).name, "孙八");

        // 没有姓名的一行被丢掉
        ArrayList<Student> f = Parse.parsePaste("1\t\t2024010107\n2\t周九\t2024010108");
        eq("paste blank name skipped", f.size(), 1);
        eq("paste blank name kept", at(f, 0).name, "周九");

        boolean threw = false;
        String msg = "";
        try {
            Parse.parsePaste("   \n\n  ");
        } catch (Exception ex) {
            threw = true;
            msg = String.valueOf(ex.getMessage());
        }
        ok("paste blank throws", threw, "blank text");
        ok("paste blank message", msg.indexOf("剪贴板") >= 0, msg);
    }

    // ---------------- Store ----------------

    static void storeTests() throws Exception {
        File data = new File(dir, "tick.json");
        if (data.exists()) data.delete();

        Store s = new Store();
        s.file = data;

        Admin a1 = s.addAdmin("李老师");
        Admin a2 = s.addAdmin("王老师");
        eq("admin count", s.admins.size(), 2);
        eq("first admin active", s.activeAdminId, a1.id);
        ok("hasAdminName 李老师", s.hasAdminName("李老师"), "");
        ok("hasAdminName 赵老师 false", !s.hasAdminName("赵老师"), "");

        s.activeAdminId = a2.id;
        Klass k1 = s.addClass("三(2)班");
        Klass k2 = s.addClass("三(3)班");
        eq("class owner", s.classCount(a2.id), 2);
        eq("class owner other", s.classCount(a1.id), 0);
        eq("classesOf", s.classesOf(a2.id).size(), 2);
        eq("klass lookup", s.klass(k1.id).name, "三(2)班");

        k1.students.add(new Student("1", "张三", "2024001", "班长"));
        k1.students.add(new Student("2", "李四", "2024002", ""));
        k1.students.add(new Student("3", "王五", "", "转学生"));

        RollSession r1 = s.newSession(k1, "seq");
        eq("session roster size", r1.rosterSize, 3);
        Mark m1 = new Mark();
        m1.idx = 0;
        m1.st = 1;
        m1.at = 1000L;
        r1.marks.add(m1);
        Mark m2 = new Mark();
        m2.idx = 1;
        m2.st = 2;
        m2.at = 1001L;
        r1.marks.add(m2);
        r1.startedAt = 5000L;
        s.saveSession(r1);
        eq("session count(1)", r1.count(1), 1);
        eq("session count(2)", r1.count(2), 1);
        eq("session count(0)", r1.count(0), 0);

        RollSession r2 = s.newSession(k1, "rand");
        Mark m3 = new Mark();
        m3.idx = 2;
        m3.st = 1;
        m3.at = 2000L;
        r2.marks.add(m3);
        r2.startedAt = 9000L;
        s.saveSession(r2);
        eq("sessions of class", s.sessionsOf(k1.id).size(), 2);
        eq("sessions newest first", s.sessionsOf(k1.id).get(0).id, r2.id);
        eq("lastOf", s.lastOf(k1.id).id, r2.id);
        eq("other class has no session", s.sessionsOf(k2.id).size(), 0);

        // round trip through the on-disk JSON
        s.save();
        ok("json file written", data.exists(), data.getAbsolutePath());
        Store back = new Store();
        back.file = data;
        back.parse(Store.readFile(data));
        eq("reload admins", back.admins.size(), 2);
        eq("reload classes", back.classes.size(), 2);
        eq("reload sessions", back.sessions.size(), 2);
        eq("reload active admin", back.activeAdminId, a2.id);
        eq("reload student count", back.klass(k1.id).students.size(), 3);
        eq("reload student extra", back.klass(k1.id).students.get(2).extra, "转学生");
        eq("reload session mode", back.session(r2.id).mode, "rand");
        eq("reload mark state", back.session(r1.id).marks.get(0).st, 1);
        eq("reload mark time", back.session(r1.id).marks.get(1).at, 1001L);

        // deleting a class also drops its sessions
        back.removeClass(k1.id);
        eq("removeClass drops sessions", back.sessionsOf(k1.id).size(), 0);
        eq("removeClass drops class", back.classes.size(), 1);
        eq("removeClass cleans admin ids", back.admin(a2.id).classIds.size(), 1);

        // deleting an admin takes his classes with him, the last admin stays
        back.removeAdmin(a2.id);
        eq("removeAdmin count", back.admins.size(), 1);
        eq("removeAdmin drops his classes", back.classes.size(), 0);
        eq("active admin restored", back.activeAdminId, a1.id);
        back.removeAdmin(a1.id);
        eq("last admin kept", back.admins.size(), 1);

        // ten-class cap: the UI guard is classCount() >= 10
        Store cap = new Store();
        cap.file = new File(dir, "cap.json");
        Admin ca = cap.addAdmin("班主任");
        cap.activeAdminId = ca.id;
        for (int i = 0; i < 10; i++) cap.addClass("班" + (i + 1));
        eq("cap reached", cap.classCount(ca.id) >= 10, true);
        cap.addClass("班11");
        eq("classCount after 11", cap.classCount(ca.id), 11);

        // session history is capped at MAX_SESSIONS
        Store many = new Store();
        many.file = new File(dir, "many.json");
        Admin ma = many.addAdmin("X");
        many.activeAdminId = ma.id;
        Klass mk = many.addClass("K");
        for (int i = 0; i < 405; i++) {
            RollSession rs = many.newSession(mk, "seq");
            rs.startedAt = 1000L + i;
            many.saveSession(rs);
        }
        eq("session history cap", many.sessions.size(), Store.MAX_SESSIONS);
        eq("cap keeps newest", many.lastOf(mk.id).startedAt, 1000L + 404);
    }
}
