import app.telefonemaluco.core.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Joga partidas inteiras sem Android e gera imagens das telas. */
public class Preview {
    static String out;
    static BufferedImage img(Fb f, int s) {
        BufferedImage im = new BufferedImage(f.w * s, f.h * s, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < f.h * s; y++) for (int x = 0; x < f.w * s; x++) im.setRGB(x, y, f.px[y / s * f.w + x / s]);
        return im;
    }
    static void shot(Game g, String n) throws IOException {
        g.renderTop(); g.renderBottom();
        BufferedImage im = new BufferedImage(1160, 432, BufferedImage.TYPE_INT_RGB);
        im.getGraphics().drawImage(img(g.top, 2), 0, 0, null); im.getGraphics().drawImage(img(g.bottom, 2), 660, 0, null);
        ImageIO.write(im, "png", new File(out + n + ".png"));
    }
    static void check(boolean b, String m) { if (!b) throw new AssertionError(m); }
    static void wait(Game g, float s) { for (float k = 0; k < s; k += 1 / 60f) g.update(1 / 60f); g.renderTop(); g.renderBottom(); }
    static void tap(Game g, int x, int y) { wait(g, .5f); g.down(x, y); g.up(); wait(g, .5f); }
    static void a(Game g) { wait(g, .5f); g.press(Game.Btn.A); g.renderBottom(); }
    static void type(Game g, String s) {
        String rows = "QWERTYUIOPASDFGHJKLÇZXCVBNM´~^";
        for (char c : s.toCharArray()) { if (c == ' ') tap(g, 90, 190); else { int i = rows.indexOf(c); tap(g, 4 + i % 10 * 24 + 12, 75 + i / 10 * 32 + 15); } }
    }
    static void cat(Game g) {
        int[][] st = {{50,60,60,30},{60,30,75,50},{75,50,110,50},{110,50,125,30},{125,30,135,60},{135,60,140,100},{140,100,120,125},{120,125,70,125},{70,125,45,100},{45,100,50,60}};
        for (int[] s : st) { g.down(s[0] + 4, s[1] + 4); g.move(s[2] + 4, s[3] + 4); g.up(); }
        g.color = 1; int[][] e = {{75,75,75,85},{112,75,112,85},{85,102,93,107},{93,107,102,102},{20,90,60,95},{128,95,168,88}};
        for (int[] s : e) { g.down(s[0] + 4, s[1] + 4); g.move(s[2] + 4, s[3] + 4); g.up(); }
        g.color = 4; g.press(Game.Btn.X); g.down(98, 70); g.up(); g.press(Game.Btn.X); g.renderBottom();
    }
    static void play(int n, boolean quick, boolean shots, long seed) throws Exception {
        Game g = new Game(new Random(seed)); g.players = n; g.quick = quick;
        wait(g, 1);
        if (shots) { shot(g, "01menu"); }
        a(g); check(g.phase == Game.Phase.NAMES, "nomes");
        if (shots) {
            String[] nm = {"LÉO", "JOÃO", "ANA", "BIA"};
            for (int i = 0; i < 4; i++) { tap(g, 120, 15 + i * 39 + 15); check(g.phase == Game.Phase.KEYS, "teclado");
                type(g, i == 0 ? "LE´O" : i == 1 ? "JOA~O" : nm[i]); a(g); check(g.names[i].equals(nm[i]), "nome " + g.names[i]); }
            wait(g, .5f); shot(g, "02nomes");
        }
        a(g);
        for (int t = 0; t < g.turns() + 0; t++) {
            check(g.phase == Game.Phase.PASS && g.turn == t, "passar " + t + " " + g.phase);
            int who = g.player();
            for (Game.Entry e : g.books.get(g.bookOfTurn()).entries) check(e.player != who, "jogador repetido na historia");
            if (shots && t == 0) { wait(g, .4f); shot(g, "03passe"); }
            if (t == g.turns() / 2) { // fecha e abre no meio da partida
                ByteArrayOutputStream b = new ByteArrayOutputStream(); g.save(b);
                Game h = Game.load(new ByteArrayInputStream(b.toByteArray()), new Random(1));
                ByteArrayOutputStream c = new ByteArrayOutputStream(); h.save(c);
                check(Arrays.equals(b.toByteArray(), c.toByteArray()) && h.phase == Game.Phase.PASS, "salvar e abrir");
                boolean threw = false;
                try { Game.load(new ByteArrayInputStream(Arrays.copyOf(b.toByteArray(), b.size() - 9)), new Random()); } catch (IOException e) { threw = true; }
                check(threw, "arquivo cortado e recusado");
                g = h;
            }
            a(g);
            if (g.round() == 0) { check(g.phase == Game.Phase.PICK, "escolher"); if (shots && t == 0) { wait(g, .4f); shot(g, "04frase"); } tap(g, 120, 30); }
            if (g.drawing()) {
                check(g.phase == Game.Phase.DRAW, "desenhar");
                wait(g, .5f); g.press(Game.Btn.A); g.press(Game.Btn.A); check(g.phase == Game.Phase.DRAW, "em branco nao termina");
                if (t % 5 == 4) { wait(g, 61); check(g.phase != Game.Phase.DRAW, "tempo acabou"); }
                else { cat(g); if (shots && t == 0) { wait(g, 20); shot(g, "05desenho"); }
                    a(g); check(g.phase == Game.Phase.DRAW, "pede confirmacao"); g.press(Game.Btn.A); }
            } else {
                check(g.phase == Game.Phase.WRITE, "escrever"); wait(g, .5f); g.press(Game.Btn.A); check(g.phase == Game.Phase.WRITE, "vazio nao passa");
                type(g, "UM GATO LARANJA BRAVO"); if (shots && t == n) shot(g, "06escreve"); a(g);
            }
            g.renderBottom();
        }
        check(g.phase == Game.Phase.REVEAL, "revelar");
        int guard = 0, k = 0;
        while (g.phase == Game.Phase.REVEAL) {
            check(guard++ < 400, "revelacao termina"); wait(g, 1.6f);
            if (shots && g.book == 0 && g.step <= n + 1 && k == g.step) { shot(g, "07rev" + k++); }
            g.press(Game.Btn.A);
        }
        check(g.phase == Game.Phase.VOTE, "votar"); wait(g, .5f); g.press(Game.Btn.A); check(g.phase == Game.Phase.VOTE, "sem voto nao termina");
        tap(g, 40, 30); check(g.winner == 0, "voto"); if (shots) shot(g, "08voto"); a(g); check(g.phase == Game.Phase.END, "fim"); wait(g, 1); if (shots) shot(g, "09fim");
        System.out.println("ok  partida " + n + " jogadores " + (quick ? "rapida" : "completa"));
    }
    public static void main(String[] x) throws Exception {
        out = x[0] + "/";
        for (int n = 3; n <= 6; n++) { play(n, false, n == 4, n); play(n, true, false, n); }
        Drawing d = new Drawing(); Random r = new Random(3); List<byte[]> st = new ArrayList<>();
        for (int i = 0; i < 60; i++) { st.add(d.px.clone()); d.add(i % 7 == 6 ? 1 : i == 40 ? 2 : 0, r.nextInt(13), r.nextInt(3), true, r.nextInt(192), r.nextInt(168), r.nextInt(192), r.nextInt(168)); }
        for (int i = 59; i >= 0; i--) { d.undo(); check(Arrays.equals(d.px, st.get(i)), "desfazer " + i); }
        System.out.println("ok  desfazer volta exatamente");
        java.lang.reflect.Field[] fs = Class.forName("app.telefonemaluco.core.Phrases").getDeclaredFields(); int mx = 0;
        List<String> all = new ArrayList<>(); for (java.lang.reflect.Field f : fs) { f.setAccessible(true); for (String s : (String[]) f.get(null)) { check(Fb.known(s), "letra sem fonte: " + s); all.add(s); } }
        System.out.println("ok  fonte cobre " + all.size() + " trechos de frase");
        // estresse de toques e botoes aleatorios
        Game g = new Game(new Random(5)); int seen = 0;
        for (int i = 0; i < 60000; i++) { int q = r.nextInt(10); if (q < 4) g.down(r.nextInt(260) - 6, r.nextInt(230) - 6); else if (q < 7) g.move(r.nextInt(400) - 80, r.nextInt(400) - 80); else if (q == 7) g.up(); else if (q == 8) g.press(Game.Btn.values()[r.nextInt(9)]);
            g.update(.05f); if (i % 4 == 0) { g.renderBottom(); g.renderTop(); } seen |= 1 << g.phase.ordinal(); }
        System.out.println("ok  estresse, telas visitadas " + Integer.bitCount(seen) + "/10");
        Fb f = new Fb(32, 32); f.rect(0, 0, 32, 32, 0xFF2BB3A3); g = new Game();
        java.lang.reflect.Method m = Game.class.getDeclaredMethod("can", Fb.class, int.class, int.class, int.class, int.class, float.class, boolean.class); m.setAccessible(true);
        m.invoke(null, f, 8, 7, 1, 0xFFEF5B4C, 1f, false); f.rect(24, 17, 8, 1, 0xFFFFFBF0); f.rect(0, 17, 8, 1, 0xFFFFFBF0);
        ImageIO.write(img(f, 12), "png", new File(out + "icon.png"));
    }
}
