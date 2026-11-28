package com.tick.app;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

class Parse {

    static final String[] H_SEQ = {"序号", "编号", "序", "no", "no.", "#"};
    static final String[] H_NAME = {"姓名", "名字", "学生", "name"};
    static final String[] H_SNO = {"学号", "学籍号", "考号", "学籍", "id"};
    static final String[] H_EXTRA = {"信息", "备注", "说明", "note", "remark", "班级"};

    static ArrayList<Student> parse(File f, String displayName) throws Exception {
        String n = displayName == null ? f.getName() : displayName;
        String lower = n.toLowerCase();
        if (lower.endsWith(".xls")) throw new Exception("这个 .xls 是老版格式，导入前请在 Excel 里另存为 .xlsx 或 .csv");
        if (lower.endsWith(".xlsx") || lower.endsWith(".xlsm") || lower.endsWith(".zip")) return fromXlsx(f);
        if (looksZip(f)) return fromXlsx(f);
        return fromText(f);
    }

    static boolean looksZip(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[2];
            int n = in.read(b);
            in.close();
            return n == 2 && (b[0] & 0xFF) == 0x50 && (b[1] & 0xFF) == 0x4B;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- xlsx ----------

    static ArrayList<Student> fromXlsx(File f) throws Exception {
        ZipFile zip = new ZipFile(f);
        try {
            ArrayList<String> shared = new ArrayList<String>();
            ZipEntry se = zip.getEntry("xl/sharedStrings.xml");
            if (se != null) {
                Document d = doc(read(zip, se));
                NodeList si = d.getElementsByTagName("si");
                for (int i = 0; i < si.getLength(); i++) shared.add(textOf((Element) si.item(i)));
            }
            String path = firstSheetPath(zip);
            ZipEntry sheet = zip.getEntry(path);
            if (sheet == null) throw new Exception("文件里没有可读的工作表");
            Document d = doc(read(zip, sheet));
            NodeList rows = d.getElementsByTagName("row");
            ArrayList<ArrayList<String>> grid = new ArrayList<ArrayList<String>>();
            for (int i = 0; i < rows.getLength(); i++) {
                Element row = (Element) rows.item(i);
                ArrayList<String> cells = new ArrayList<String>();
                NodeList cs = row.getElementsByTagName("c");
                int cursor = 0;
                for (int j = 0; j < cs.getLength(); j++) {
                    Element c = (Element) cs.item(j);
                    int ci = colIndex(c.getAttribute("r"));
                    if (ci < 0) ci = cursor;
                    while (cells.size() <= ci) cells.add("");
                    cells.set(ci, cellValue(c, shared));
                    cursor = ci + 1;
                }
                grid.add(cells);
            }
            if (grid.isEmpty()) throw new Exception("工作表是空的");
            return toStudents(grid);
        } finally {
            zip.close();
        }
    }

    static String firstSheetPath(ZipFile zip) {
        try {
            ZipEntry wb = zip.getEntry("xl/workbook.xml");
            ZipEntry rel = zip.getEntry("xl/_rels/workbook.xml.rels");
            if (wb != null && rel != null) {
                Document d = doc(read(zip, wb));
                Document r = doc(read(zip, rel));
                NodeList sh = d.getElementsByTagName("sheet");
                if (sh.getLength() > 0) {
                    Element s0 = (Element) sh.item(0);
                    String rid = s0.getAttribute("r:id");
                    if (rid.length() > 0) {
                        NodeList rs = r.getElementsByTagName("Relationship");
                        for (int i = 0; i < rs.getLength(); i++) {
                            Element e = (Element) rs.item(i);
                            if (rid.equals(e.getAttribute("Id"))) {
                                String target = e.getAttribute("Target");
                                if (target.startsWith("/")) return target.substring(1);
                                if (target.startsWith("xl/")) return target;
                                return "xl/" + target;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
        }
        return "xl/worksheets/sheet1.xml";
    }

    static String cellValue(Element c, ArrayList<String> shared) {
        String t = c.getAttribute("t");
        if ("inlineStr".equals(t)) {
            NodeList ts = c.getElementsByTagName("t");
            if (ts.getLength() > 0) return ts.item(0).getTextContent();
            return "";
        }
        NodeList vs = c.getElementsByTagName("v");
        if (vs.getLength() == 0) return "";
        String v = vs.item(0).getTextContent();
        if (v == null) return "";
        if ("s".equals(t)) {
            try {
                int idx = Integer.parseInt(v.trim());
                if (idx >= 0 && idx < shared.size()) return shared.get(idx);
            } catch (Exception e) {
            }
            return v;
        }
        if ("str".equals(t) || "b".equals(t) || "e".equals(t) || "inlineStr".equals(t)) return v;
        return plainNumber(v);
    }

    static String plainNumber(String v) {
        String s = v.trim();
        if (s.length() == 0) return s;
        try {
            if (s.indexOf('E') >= 0 || s.indexOf('e') >= 0) return new BigDecimal(s).toPlainString();
            if (s.endsWith(".0")) {
                boolean digits = true;
                for (int i = 0; i < s.length() - 2; i++) {
                    char ch = s.charAt(i);
                    if (i == 0 && (ch == '-' || ch == '+')) continue;
                    if (ch < '0' || ch > '9') {
                        digits = false;
                        break;
                    }
                }
                if (digits) return s.substring(0, s.length() - 2);
            }
        } catch (Exception e) {
        }
        return s;
    }

    static int colIndex(String ref) {
        if (ref == null || ref.length() == 0) return -1;
        int n = 0;
        boolean any = false;
        for (int i = 0; i < ref.length(); i++) {
            char ch = ref.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                n = n * 26 + (ch - 'A' + 1);
                any = true;
            } else if (ch >= 'a' && ch <= 'z') {
                n = n * 26 + (ch - 'a' + 1);
                any = true;
            } else if (ch >= '0' && ch <= '9') {
                break;
            } else {
                return -1;
            }
        }
        return any ? n - 1 : -1;
    }

    static String textOf(Element e) {
        StringBuilder sb = new StringBuilder();
        NodeList ts = e.getElementsByTagName("t");
        for (int i = 0; i < ts.getLength(); i++) sb.append(ts.item(i).getTextContent());
        return sb.toString();
    }

    static Document doc(byte[] bytes) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(false);
        f.setValidating(false);
        try {
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        } catch (Exception e) {
        }
        DocumentBuilder b = f.newDocumentBuilder();
        return b.parse(new ByteArrayInputStream(bytes));
    }

    static byte[] read(ZipFile zip, ZipEntry e) throws Exception {
        InputStream in = zip.getInputStream(e);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toByteArray();
    }

    // ---------- text / csv ----------

    static ArrayList<Student> fromText(File f) throws Exception {
        byte[] b = readAll(f);
        String s = decode(b);
        if (s.length() > 0 && s.charAt(0) == '\ufeff') s = s.substring(1);
        ArrayList<ArrayList<String>> grid = toGrid(s);
        if (grid.isEmpty()) throw new Exception("文件里没有可读的行");
        return toStudents(grid);
    }

    /** 剪贴板文本：固定列序「序号 姓名 学号 [信息]」，不做列推测。 */
    static ArrayList<Student> parsePaste(String text) throws Exception {
        if (text == null || text.trim().length() == 0) throw new Exception("剪贴板里没有文字");
        String s = text;
        if (s.charAt(0) == '\ufeff') s = s.substring(1);
        String[] lines = s.split("\r\n|\n|\r");
        ArrayList<Student> out = new ArrayList<Student>();
        boolean first = true;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.trim().length() == 0) continue;
            ArrayList<String> c = splitLine(line);
            String seq = "", name, sno = "", extra = "";
            if (c.size() == 1) {
                name = at(c, 0);
            } else {
                seq = at(c, 0);
                name = at(c, 1);
                sno = at(c, 2);
                extra = at(c, 3);
            }
            if (first) {
                first = false;
                String n = norm(name), q = norm(seq);
                if (n.equals("姓名") || n.equals("名字") || q.equals("序号") || q.equals("no") || q.equals("no.")) continue;
            }
            if (name.length() == 0) continue;
            if (seq.length() == 0) seq = String.valueOf(out.size() + 1);
            out.add(new Student(seq, name, sno, extra));
        }
        if (out.isEmpty()) throw new Exception("没有可读的行");
        return out;
    }

    static ArrayList<ArrayList<String>> toGrid(String s) {
        String[] lines = s.split("\r\n|\n|\r");
        ArrayList<ArrayList<String>> grid = new ArrayList<ArrayList<String>>();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.trim().length() == 0) continue;
            grid.add(splitLine(line));
        }
        return grid;
    }

    static byte[] readAll(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toByteArray();
    }

    static String decode(byte[] b) {
        if (b.length >= 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xFE) return new String(b, 2, b.length - 2, Charset.forName("UTF-16LE"));
        if (b.length >= 2 && (b[0] & 0xFF) == 0xFE && (b[1] & 0xFF) == 0xFF) return new String(b, 2, b.length - 2, Charset.forName("UTF-16BE"));
        try {
            CharsetDecoder dec = Charset.forName("UTF-8").newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT);
            return dec.decode(ByteBuffer.wrap(b)).toString();
        } catch (Exception e) {
            try {
                return new String(b, Charset.forName("GBK"));
            } catch (Exception e2) {
                return new String(b, Charset.forName("UTF-8"));
            }
        }
    }

    static ArrayList<String> splitLine(String line) {
        ArrayList<String> out = new ArrayList<String>();
        String[] parts;
        if (line.indexOf('\t') >= 0) parts = line.split("\t", -1);
        else if (line.indexOf(',') >= 0) parts = line.split(",", -1);
        else if (line.indexOf('\uff0c') >= 0) parts = line.split("\uff0c", -1);
        else if (line.indexOf(';') >= 0) parts = line.split(";", -1);
        else if (line.indexOf('\uff1b') >= 0) parts = line.split("\uff1b", -1);
        else if (line.indexOf('\u3001') >= 0) parts = line.split("\u3001", -1);
        else if (line.indexOf('|') >= 0) parts = line.split("\\|", -1);
        else parts = line.trim().split("\\s{2,}|\\s");
        for (int i = 0; i < parts.length; i++) out.add(unquote(parts[i].trim()));
        return out;
    }

    static String unquote(String s) {
        if (s.length() >= 2) {
            char a = s.charAt(0);
            char b = s.charAt(s.length() - 1);
            if ((a == '"' && b == '"') || (a == '\'' && b == '\'')) return s.substring(1, s.length() - 1).replace("\"\"", "\"");
        }
        return s;
    }

    // ---------- grid -> students ----------

    static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase().replace(" ", "");
    }

    static boolean hasAny(String v, String[] keys) {
        for (int i = 0; i < keys.length; i++) {
            String k = keys[i];
            if (k.length() <= 1) {
                if (v.equals(k)) return true;
            } else if (v.indexOf(k) >= 0) {
                return true;
            }
        }
        return false;
    }

    static boolean isHeader(ArrayList<String> row) {
        for (int i = 0; i < row.size(); i++) {
            String v = norm(row.get(i));
            if (v.length() == 0) continue;
            if (hasAny(v, H_NAME) || hasAny(v, H_SNO) || hasAny(v, H_SEQ) || hasAny(v, H_EXTRA)) return true;
        }
        return false;
    }

    static String at(ArrayList<String> row, int i) {
        if (i < 0 || i >= row.size()) return "";
        String s = row.get(i);
        return s == null ? "" : s.trim();
    }

    static ArrayList<Student> toStudents(ArrayList<ArrayList<String>> grid) {
        ArrayList<Student> out = new ArrayList<Student>();
        int maxCols = 0;
        for (int i = 0; i < grid.size(); i++) maxCols = Math.max(maxCols, grid.get(i).size());

        int seqCol = 0, nameCol = 1, snoCol = 2, extraCol = 3;
        int start = 0;
        if (isHeader(grid.get(0))) {
            start = 1;
            ArrayList<String> h = grid.get(0);
            int s = -1, n = -1, no = -1, ex = -1;
            for (int i = 0; i < h.size(); i++) {
                String v = norm(at(h, i));
                if (v.length() == 0) continue;
                if (n < 0 && hasAny(v, H_NAME)) {
                    n = i;
                    continue;
                }
                if (no < 0 && hasAny(v, H_SNO)) {
                    no = i;
                    continue;
                }
                if (ex < 0 && hasAny(v, H_EXTRA)) {
                    ex = i;
                    continue;
                }
                if (s < 0 && hasAny(v, H_SEQ)) s = i;
            }
            if (n >= 0) {
                nameCol = n;
                seqCol = s >= 0 ? s : -1;
                snoCol = no;
                extraCol = ex;
            }
        }

        if (maxCols == 1) {
            seqCol = -1;
            nameCol = 0;
            snoCol = -1;
            extraCol = -1;
        } else if (maxCols == 2 && start == 1 && snoCol < 0) {
            seqCol = 0;
            nameCol = 1;
            snoCol = -1;
            extraCol = -1;
        }
        // a column index past the widest row means the grid has no such column
        if (seqCol >= maxCols) seqCol = -1;
        if (nameCol >= maxCols) nameCol = -1;
        if (snoCol >= maxCols) snoCol = -1;
        if (extraCol >= maxCols) extraCol = -1;

        for (int r = start; r < grid.size(); r++) {
            ArrayList<String> row = grid.get(r);
            if (row == null || row.size() == 0) continue;
            String seq = seqCol >= 0 ? at(row, seqCol) : "";
            String name = at(row, nameCol);
            String sno = snoCol >= 0 ? at(row, snoCol) : "";
            String extra = extraCol >= 0 ? at(row, extraCol) : "";
            if (maxCols == 2 && snoCol < 0) {
                String second = at(row, 1);
                String first = at(row, 0);
                if (second.matches("[0-9]{3,}")) {
                    name = first;
                    sno = second;
                    seq = "";
                } else {
                    seq = first;
                    name = second;
                }
            }
            if (extraCol >= 0 && extraCol + 1 < row.size()) {
                StringBuilder sb = new StringBuilder(extra);
                for (int i = extraCol + 1; i < row.size(); i++) {
                    String v = at(row, i);
                    if (v.length() == 0) continue;
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(v);
                }
                extra = sb.toString();
            }
            if (name.length() == 0) {
                String second = at(row, 1);
                if (maxCols > 1 && second.length() > 0 && !second.matches("[0-9]{3,}")) name = second;
            }
            if (name.length() == 0) continue;
            if (seq.length() == 0) seq = String.valueOf(out.size() + 1);
            boolean dup = false;
            for (int i = 0; i < out.size(); i++) {
                if (out.get(i).name.equals(name) && out.get(i).sno.equals(sno)) {
                    dup = true;
                    break;
                }
            }
            if (dup) continue;
            out.add(new Student(seq, name, sno, extra));
        }
        return out;
    }
}
