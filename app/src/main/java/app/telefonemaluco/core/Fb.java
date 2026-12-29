package app.telefonemaluco.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Framebuffer de software com fonte própria, incluindo acentos. */
public final class Fb {
    public final int w, h;
    public final int[] px;
    public static final int LINE = 10;

    public Fb(int w, int h) { this.w = w; this.h = h; px = new int[w * h]; }

    public void set(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = c; }

    public void rect(int x, int y, int rw, int rh, int c) {
        for (int j = Math.max(0, y); j < Math.min(h, y + rh); j++)
            for (int i = Math.max(0, x); i < Math.min(w, x + rw); i++) px[j * w + i] = c;
    }

    /** Retângulo com os cantos cortados em 2 pixels. */
    public void card(int x, int y, int rw, int rh, int c) {
        rect(x + 2, y, rw - 4, rh, c); rect(x, y + 2, rw, rh - 4, c); rect(x + 1, y + 1, rw - 2, rh - 2, c);
    }

    public void disc(int cx, int cy, int r, int c) {
        for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) if (i * i + j * j <= r * r + r / 2) set(cx + i, cy + j, c);
    }

    public static int mix(int a, int b, int t) {
        int r = ((a >> 16 & 255) * (256 - t) + (b >> 16 & 255) * t) >> 8;
        int g = ((a >> 8 & 255) * (256 - t) + (b >> 8 & 255) * t) >> 8;
        int l = ((a & 255) * (256 - t) + (b & 255) * t) >> 8;
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    public void bitmap(String[] rows, int x, int y, int s, int c) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++)
            if (rows[j].charAt(i) == '#') rect(x + i * s, y + j * s, s, s, c);
    }

    private static final Map<Character, String[]> FONT = new HashMap<>();
    private static void g(char c, String s) { FONT.put(c, s.split("/")); }
    static {
        g('A', " ## /#  #/####/#  #/#  #"); g('B', "### /#  #/### /#  #/### "); g('C', " ###/#   /#   /#   / ###");
        g('D', "### /#  #/#  #/#  #/### "); g('E', "####/#   /### /#   /####"); g('F', "####/#   /### /#   /#   ");
        g('G', " ###/#   /# ##/#  #/ ###"); g('H', "#  #/#  #/####/#  #/#  #"); g('I', "#/#/#/#/#");
        g('J', "   #/   #/   #/#  #/ ## "); g('K', "#  #/# # /##  /# # /#  #"); g('L', "#   /#   /#   /#   /####");
        g('M', "#   #/## ##/# # #/#   #/#   #"); g('N', "#  #/## #/# ##/#  #/#  #"); g('O', " ## /#  #/#  #/#  #/ ## ");
        g('P', "### /#  #/### /#   /#   "); g('Q', " ## /#  #/#  #/# # / # #"); g('R', "### /#  #/### /# # /#  #");
        g('S', " ###/#   / ## /   #/### "); g('T', "###/ # / # / # / # "); g('U', "#  #/#  #/#  #/#  #/ ## ");
        g('V', "#   #/#   #/#   #/ # # /  #  "); g('W', "#   #/#   #/# # #/## ##/#   #"); g('X', "#  #/#  #/ ## /#  #/#  #");
        g('Y', "# #/# #/ # / # / # "); g('Z', "####/  # / #  /#   /####");
        g('0', " ## /#  #/#  #/#  #/ ## "); g('1', " #/##/ #/ #/ #"); g('2', "### /   #/ ## /#   /####"); g('3', "### /   #/ ## /   #/### ");
        g('4', "#  #/#  #/####/   #/   #"); g('5', "####/#   /### /   #/### "); g('6', " ## /#   /### /#  #/ ## "); g('7', "####/   #/  # / #  / #  ");
        g('8', " ## /#  #/ ## /#  #/ ## "); g('9', " ## /#  #/ ###/   #/ ## ");
        g('?', "### /   #/ ## /    / #  "); g('!', "#/#/#/ /#"); g('.', " / / / /#"); g(',', "  /  /  / #/# "); g(':', " /#/ /#/ ");
        g('-', "   /   /###/   /   "); g('_', "   /   /   /   /###"); g('+', "   / # /###/ # /   "); g(' ', "  /  /  /  /  ");
        g('´', "  #/ # /   /   /   "); g('~', "    / # #/# # /    /    "); g('^', " # /# #/   /   /   ");
    }
    private static final String ACC = "ÁÉÍÓÚÃÕÂÊÔÀÇ", BASE = "AEIOUAOAEOAC", MARK = "´´´´´~~^^^`,";

    /** Põe ou tira o acento da letra; devolve a própria letra se a combinação não existe. */
    public static char accent(char c, char mark) {
        int i = ACC.indexOf(c);
        char base = i >= 0 ? BASE.charAt(i) : c;
        if (i >= 0 && MARK.charAt(i) == mark) return base;
        for (int k = 0; k < ACC.length(); k++) if (BASE.charAt(k) == base && MARK.charAt(k) == mark) return ACC.charAt(k);
        return c;
    }

    private static String[] glyph(char c) {
        int i = ACC.indexOf(c);
        String[] r = FONT.get(i >= 0 ? BASE.charAt(i) : c);
        return r != null ? r : FONT.get(' ');
    }

    public static boolean known(String s) {
        for (char c : s.toCharArray()) if (ACC.indexOf(c) < 0 && !FONT.containsKey(c)) return false;
        return true;
    }

    public static int width(String s, int k) {
        int n = 0;
        for (char c : s.toCharArray()) n += glyph(c)[0].length() + 1;
        return Math.max(0, n - 1) * k;
    }

    public void text(String s, int x, int y, int k, int c) {
        for (char ch : s.toCharArray()) {
            String[] gl = glyph(ch);
            int gw = gl[0].length(), i = ACC.indexOf(ch);
            bitmap(gl, x, y, k, c);
            if (i >= 0) {
                int m = x + (gw - 3) * k / 2;
                switch (MARK.charAt(i)) {
                    case '´': rect(m + k, y - 2 * k, k, k, c); rect(m + 2 * k, y - 3 * k, k, k, c); break;
                    case '`': rect(m + k, y - 2 * k, k, k, c); rect(m, y - 3 * k, k, k, c); break;
                    case '^': rect(m, y - 2 * k, k, k, c); rect(m + k, y - 3 * k, k, k, c); rect(m + 2 * k, y - 2 * k, k, k, c); break;
                    case '~': rect(x, y - 2 * k, k, k, c); rect(x + k, y - 3 * k, k, k, c); rect(x + 2 * k, y - 2 * k, k, k, c); rect(x + 3 * k, y - 3 * k, k, k, c); break;
                    default: rect(m + k, y + 5 * k, k, k, c); rect(m, y + 6 * k, k, k, c);
                }
            }
            x += (gw + 1) * k;
        }
    }

    public void center(String s, int cx, int y, int k, int c) { text(s, cx - width(s, k) / 2, y, k, c); }

    public static List<String> wrap(String s, int maxW, int k) {
        List<String> out = new ArrayList<>();
        String line = "";
        for (String word : s.split(" ")) {
            while (width(word, k) > maxW) { // palavra maior que a linha: quebra no meio
                if (!line.isEmpty()) { out.add(line); line = ""; }
                int n = 1;
                while (width(word.substring(0, n + 1), k) <= maxW) n++;
                out.add(word.substring(0, n)); word = word.substring(n);
            }
            String next = line.isEmpty() ? word : line + " " + word;
            if (width(next, k) > maxW) { out.add(line); line = word; } else line = next;
        }
        if (!line.isEmpty()) out.add(line);
        return out;
    }

    private static boolean accented(String s) { for (char c : s.toCharArray()) if (c != 'Ç' && ACC.indexOf(c) >= 0) return true; return false; }

    /** Texto centralizado na caixa, no maior tamanho que couber. */
    public void fit(String s, int x, int y, int bw, int bh, int maxK, int c) {
        if (s.trim().isEmpty()) return;
        for (int k = maxK; k >= 1; k--) {
            List<String> l = wrap(s, bw, k);
            int up = accented(l.get(0)) ? 3 : 0, down = l.get(l.size() - 1).indexOf('Ç') >= 0 ? 2 : 0;
            int hh = (up + (l.size() - 1) * LINE + 5 + down) * k;
            boolean split = false;
            for (String word : s.split(" ")) split |= width(word, k) > bw;
            if ((hh > bh || split) && k > 1) continue;
            int ty = y + (bh - hh) / 2 + up * k;
            for (String q : l) { center(q, x + bw / 2, ty, k, c); ty += LINE * k; }
            return;
        }
    }
}
