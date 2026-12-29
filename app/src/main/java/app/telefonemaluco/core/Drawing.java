package app.telefonemaluco.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

/** Desenho guardado como lista de gestos: serve para desfazer e para passar o "filme" no final. */
public final class Drawing {
    public static final int W = 192, H = 168, LINE = 0, FILL = 1, CLEAR = 2;
    public static final int[] PAL = {
        0xFFFFFBF0, 0xFF1F1D2B, 0xFF7B7A8C, 0xFFE23B3F, 0xFFF58A35, 0xFFFFD23F, 0xFF6CC24A,
        0xFF1F7F5C, 0xFF3EC1D3, 0xFF2F62D9, 0xFF8A4FC9, 0xFFF48FB8, 0xFF8A5535
    };
    public static final int[] SIZE = {2, 5, 10};
    private static final int MAX_OPS = 60000;

    public final byte[] px = new byte[W * H];
    private int[] ops = new int[64];
    private int n; // número de gestos; cada um ocupa 2 ints

    public int count() { return n; }
    public boolean blank() { for (byte b : px) if (b != 0) return false; return true; }

    /** start marca o primeiro gesto de um traço, que é até onde o desfazer volta. */
    public void add(int type, int color, int size, boolean start, int x0, int y0, int x1, int y1) {
        if (n >= MAX_OPS) return;
        if (n * 2 + 2 > ops.length) ops = Arrays.copyOf(ops, ops.length * 2);
        ops[n * 2] = type | color << 2 | size << 6 | (start ? 256 : 0);
        ops[n * 2 + 1] = cl(x0, W) << 24 | cl(y0, H) << 16 | cl(x1, W) << 8 | cl(y1, H);
        apply(px, n++);
    }

    private static int cl(int v, int m) { return Math.max(0, Math.min(m - 1, v)); }

    public boolean undo() {
        if (n == 0) return false;
        do n--; while (n > 0 && (ops[n * 2] & 256) == 0);
        Arrays.fill(px, (byte) 0);
        for (int i = 0; i < n; i++) apply(px, i);
        return true;
    }

    public void apply(byte[] p, int i) {
        int a = ops[i * 2], b = ops[i * 2 + 1], type = a & 3;
        byte c = (byte) (a >> 2 & 15);
        int x0 = b >>> 24, y0 = b >> 16 & 255, x1 = b >> 8 & 255, y1 = b & 255;
        if (type == CLEAR) { Arrays.fill(p, (byte) 0); return; }
        if (type == FILL) { fill(p, x0, y0, c); return; }
        int d = SIZE[a >> 6 & 3], steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int s = 0; s <= steps; s++) {
            int cx = x0 + Math.round((x1 - x0) * s / (float) steps), cy = y0 + Math.round((y1 - y0) * s / (float) steps);
            for (int j = 0; j < d; j++) for (int k = 0; k < d; k++) {
                int u = 2 * k - d + 1, v = 2 * j - d + 1, x = cx + k - d / 2, y = cy + j - d / 2;
                if (u * u + v * v <= d * d && x >= 0 && y >= 0 && x < W && y < H) p[y * W + x] = c;
            }
        }
    }

    private static void fill(byte[] p, int x, int y, byte c) {
        byte from = p[y * W + x];
        if (from == c) return;
        int[] q = new int[W * H];
        int head = 0, tail = 0;
        q[tail++] = y * W + x; p[y * W + x] = c;
        while (head < tail) {
            int k = q[head++], i = k % W;
            if (i > 0 && p[k - 1] == from) { p[k - 1] = c; q[tail++] = k - 1; }
            if (i < W - 1 && p[k + 1] == from) { p[k + 1] = c; q[tail++] = k + 1; }
            if (k >= W && p[k - W] == from) { p[k - W] = c; q[tail++] = k - W; }
            if (k < W * (H - 1) && p[k + W] == from) { p[k + W] = c; q[tail++] = k + W; }
        }
    }

    void save(DataOutputStream d) throws IOException { d.writeInt(n); for (int i = 0; i < n * 2; i++) d.writeInt(ops[i]); }

    static Drawing load(DataInputStream d) throws IOException {
        Drawing r = new Drawing();
        int n = d.readInt();
        if (n < 0 || n > MAX_OPS) throw new IOException("desenho invalido");
        r.ops = new int[Math.max(64, n * 2)];
        for (int i = 0; i < n * 2; i++) r.ops[i] = d.readInt();
        for (int i = 0; i < n; i++) {
            int a = r.ops[i * 2], b = r.ops[i * 2 + 1];
            if ((a & 3) == 3 || (a >> 2 & 15) >= PAL.length || (a >> 6 & 3) == 3
                    || b >>> 24 >= W || (b >> 16 & 255) >= H || (b >> 8 & 255) >= W || (b & 255) >= H) throw new IOException("desenho invalido");
            r.n = i + 1;
            r.apply(r.px, i);
        }
        return r;
    }
}
