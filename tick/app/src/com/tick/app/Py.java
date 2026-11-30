package com.tick.app;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Han -> pinyin lookup used to annotate student names.
 *
 * The table ships in assets/pinyin.txt as two lines: line 1 holds every mapped
 * character, line 2 holds one syllable per character in the same order. Only the
 * most common reading of each character is stored; surname readings and the few
 * two-character surnames that are read differently are corrected in code.
 */
class Py {
    private static final HashMap<Character, String> TABLE = new HashMap<Character, String>();
    private static final HashMap<Character, String> SURNAME = new HashMap<Character, String>();
    private static final HashMap<String, String> COMPOUND_PY = new HashMap<String, String>();
    private static final HashSet<String> COMPOUND = new HashSet<String>();
    private static int loaded = 0;

    static {
        // Surname readings that differ from the everyday reading of the character.
        String[] sur = {
                "单=shàn", "曾=zēng", "解=xiè", "查=zhā", "仇=qiú", "区=ōu", "朴=piáo",
                "乐=yuè", "覃=qín", "盖=gě", "翟=zhái", "华=huà", "任=rén", "纪=jǐ",
                "过=guō", "牟=mù", "缪=miào", "句=gōu", "折=shé", "种=chóng", "繁=pó",
                "祭=zhài", "隗=wěi", "莘=shēn", "贲=bēn", "员=yùn", "蕃=pí", "召=shào",
                "重=chóng", "都=dū", "阚=kàn", "秘=bì", "阿=ē", "臧=zāng", "相=xiàng"
        };
        for (int i = 0; i < sur.length; i++) {
            int eq = sur[i].indexOf('=');
            SURNAME.put(Character.valueOf(sur[i].charAt(0)), sur[i].substring(eq + 1));
        }

        // Two-character surnames (split before the given name).
        String[] comp = {
                "欧阳", "司马", "上官", "诸葛", "东方", "皇甫", "令狐", "公孙", "慕容",
                "宇文", "司徒", "端木", "南宫", "独孤", "夏侯", "西门", "呼延", "申屠",
                "太史", "第五", "赫连", "拓跋", "钟离", "闾丘", "颛孙", "夹谷", "谷梁",
                "东郭", "南门", "微生", "羊舌", "乐正", "公冶", "左丘", "宗政", "濮阳",
                "淳于", "单于", "太叔", "轩辕", "鲜于", "亓官", "司寇", "子车", "巫马",
                "公西", "漆雕", "公良", "段干", "百里", "东门", "梁丘", "万俟", "尉迟",
                "澹台", "长孙", "宰父", "钟离"
        };
        for (int i = 0; i < comp.length; i++) COMPOUND.add(comp[i]);

        // Readings of compound surnames that the per-character table gets wrong.
        String[] compPy = {
                "单于=chán yú", "万俟=mò qí", "尉迟=yù chí", "澹台=tán tái",
                "长孙=zhǎng sūn", "宰父=zǎi fǔ", "乐正=yuè zhèng", "子车=zǐ jū",
                "段干=duàn gān", "亓官=qí guān"
        };
        for (int i = 0; i < compPy.length; i++) {
            int eq = compPy[i].indexOf('=');
            COMPOUND_PY.put(compPy[i].substring(0, eq), compPy[i].substring(eq + 1));
        }
    }

    /** Reads the table. Safe to call more than once. */
    static synchronized void load(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        String txt = new String(bo.toByteArray(), "UTF-8");
        int nl = txt.indexOf('\n');
        if (nl < 0) return;
        String chars = txt.substring(0, nl);
        String syl = txt.substring(nl + 1).replace("\r", "").trim();
        if (syl.length() == 0) return;
        String[] parts = syl.split(" ");
        if (parts.length != chars.length()) {
            throw new IllegalStateException("pinyin table mismatch: " + chars.length() + " chars, " + parts.length + " syllables");
        }
        HashMap<Character, String> next = new HashMap<Character, String>(chars.length() * 2);
        for (int i = 0; i < chars.length(); i++) next.put(Character.valueOf(chars.charAt(i)), parts[i]);
        TABLE.clear();
        TABLE.putAll(next);
        loaded = TABLE.size();
    }

    static synchronized void load(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        try {
            load(in);
        } finally {
            try {
                in.close();
            } catch (Exception e) {
            }
        }
    }

    static boolean ready() {
        return loaded > 0;
    }

    static int size() {
        return loaded;
    }

    /** Single character reading, "" when the character is not in the table. */
    static String syllable(char c) {
        String s = TABLE.get(Character.valueOf(c));
        return s == null ? "" : s;
    }

    /**
     * Pinyin for a full name, e.g. 陈嘉禾 -> "Chén Jiāhé", 欧阳修 -> "Ōuyáng Xiū".
     * Returns "" when the name is not written in Han characters, so callers
     * simply skip the annotation.
     */
    static String display(String name) {
        if (name == null) return "";
        String n = name.trim();
        if (n.length() == 0) return "";
        int sn = 1;
        if (n.length() >= 3 && COMPOUND.contains(n.substring(0, 2))) sn = 2;
        if (sn > n.length()) sn = n.length();
        String sur = COMPOUND_PY.get(n.substring(0, sn));
        if (sur == null) sur = run(n, 0, sn, true);
        else sur = sur.replace(" ", "");
        if (sur.length() == 0) return "";
        String given = sn < n.length() ? run(n, sn, n.length(), false) : "";
        if (given.length() == 0) return cap(sur);
        return cap(sur) + " " + cap(given);
    }

    /** Pinyin without capitals, spaces or tone marks, e.g. 陈嘉禾 -> "chenjiahe". */
    static String flat(String name) {
        String d = display(name);
        if (d.length() == 0) return "";
        return tone(d.toLowerCase().replace(" ", ""));
    }

    private static final String TONED = "āáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜǹḿ";
    private static final String PLAIN = "aaaaeeeeiiiioooouuuuvvvvnm";

    private static String tone(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int at = TONED.indexOf(c);
            sb.append(at >= 0 ? PLAIN.charAt(at) : c);
        }
        return sb.toString();
    }

    private static String run(String s, int from, int to, boolean surnamePos) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            char c = s.charAt(i);
            String p = surnamePos && i == from ? SURNAME.get(Character.valueOf(c)) : null;
            if (p == null) p = TABLE.get(Character.valueOf(c));
            if (p == null) p = "";
            sb.append(p);
        }
        return sb.toString();
    }

    private static String cap(String s) {
        if (s.length() == 0) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
