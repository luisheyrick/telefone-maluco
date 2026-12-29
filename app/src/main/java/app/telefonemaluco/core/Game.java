package app.telefonemaluco.core;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Telefone sem fio desenhado, passando o console de mão em mão. */
public final class Game {
    public interface Sound { void note(int semitone, int ms); }

    public enum Phase { MENU, NAMES, KEYS, PASS, PICK, DRAW, WRITE, REVEAL, VOTE, END }
    public enum Btn { A, B, X, Y, L1, R1, L2, R2, START }

    public static final class Entry { public int player; public String text; public Drawing art; }
    public static final class Book { public String prompt; public final List<Entry> entries = new ArrayList<>(); }

    public static final int MIN = 3, MAX = 6, NAME = 8, TEXT = 48;
    static final int[] TIMES = {30, 60, 90, 0};
    static final int[] TEAM = {0xFFEF5B4C, 0xFF2BB3A3, 0xFFF4B032, 0xFF6C63D9, 0xFFEE7FAE, 0xFF4C9BE8};
    private static final int INK = 0xFF1F1D2B, PAPER = 0xFFFFFBF0, PANEL = 0xFF39364F, DEEP = 0xFF141320, SOFT = 0xFFA5A2BC, YES = 0xFFFFD23F;

    public final Fb top = new Fb(320, 180), bottom = new Fb(248, 216);
    public Sound sound = (n, ms) -> { };
    public Phase phase = Phase.MENU;
    public int players = 4, timeIx = 1, turn, start;
    public boolean quick;
    public final String[] names = new String[MAX];
    public final List<Book> books = new ArrayList<>();

    // vez atual
    public Drawing art = new Drawing();
    public String typed = "";
    public String[] options = new String[3];
    public float left;
    public int color = 1, size = 1;
    private int tool; // 0 lápis, 1 balde, 2 borracha
    private int editing = -1;
    private boolean ownPhrase;
    // final
    public int book, step;
    private final byte[] film = new byte[Drawing.W * Drawing.H];
    private float filmPos; private int filmDone;
    public int winner = -1;

    private final Random rnd;
    private float t, guard, sure, pop;
    private String sureKey = "";
    private boolean stroke; private int lx, ly;

    private static final class Hit { int x, y, w, h; Runnable run; }
    private final List<Hit> hits = new ArrayList<>();
    private Runnable primary, secondary;

    public Game(Random r) { rnd = r; for (int i = 0; i < MAX; i++) names[i] = "J" + (i + 1); }
    public Game() { this(new Random()); }

    // ---- regras ----
    public int turns() { return quick ? players : players * players; }
    public int round() { return quick ? turn : turn / players; }
    private int seat() { return quick ? turn : turn % players; }
    public int player() { return (start + seat()) % players; }
    /** Em cada rodada todo mundo pega a história de quem jogou antes; nunca a mesma pessoa duas vezes. */
    public int bookOfTurn() { return quick ? 0 : (seat() - round() + players) % players; }
    public boolean drawing() { return round() % 2 == 0; }
    private Entry previous() { List<Entry> e = books.get(bookOfTurn()).entries; return e.isEmpty() ? null : e.get(e.size() - 1); }
    public String task() { Entry e = previous(); return e == null ? books.get(bookOfTurn()).prompt : e.text; }

    private void go(Phase p) {
        phase = p; guard = 0.35f; sure = 0; pop = 0; stroke = false; hits.clear(); primary = secondary = null;
    }

    public void startMatch() {
        books.clear();
        for (int i = 0; i < (quick ? 1 : players); i++) books.add(new Book());
        turn = 0; start = rnd.nextInt(players); winner = -1;
        go(Phase.PASS);
        jingle(0, 4, 7);
    }

    private void beginTurn() {
        typed = ""; ownPhrase = false;
        sound.note(7, 80);
        if (round() == 0) { options = Phrases.three(rnd); go(Phase.PICK); }
        else if (drawing()) beginDraw();
        else go(Phase.WRITE);
    }

    private void beginDraw() { art = new Drawing(); left = TIMES[timeIx]; color = 1; size = 1; tool = 0; go(Phase.DRAW); }

    private void choose(String s) { books.get(bookOfTurn()).prompt = s; beginDraw(); sound.note(12, 90); }

    private void finishTurn(String text, Drawing d) {
        Entry e = new Entry();
        e.player = player(); e.text = text; e.art = d;
        books.get(bookOfTurn()).entries.add(e);
        jingle(7, 12);
        if (++turn >= turns()) { book = 0; showStep(0); } else go(Phase.PASS);
    }

    private void showStep(int s) {
        step = s;
        Arrays.fill(film, (byte) 0); filmPos = 0; filmDone = 0;
        go(Phase.REVEAL);
        guard = 0.15f;
        sound.note(s * 2, 100);
    }

    private Entry shown() { return step >= 1 && step <= books.get(book).entries.size() ? books.get(book).entries.get(step - 1) : null; }

    private void next() {
        Entry e = shown();
        if (e != null && e.art != null && filmDone < e.art.count()) { filmPos = e.art.count(); return; } // pula o filme
        if (step <= books.get(book).entries.size()) { showStep(step + 1); if (step > books.get(book).entries.size()) jingle(0, 4, 7, 12); }
        else if (book + 1 < books.size()) { book++; showStep(0); }
        else go(Phase.VOTE);
    }

    private void back() {
        if (step > 0) showStep(step - 1);
        else if (book > 0) { book--; showStep(books.get(book).entries.size() + 1); }
    }

    public List<Entry> arts() {
        List<Entry> r = new ArrayList<>();
        for (Book b : books) for (Entry e : b.entries) if (e.art != null) r.add(e);
        return r;
    }

    private void jingle(int... n) { for (int i : n) sound.note(i, 90); }

    // ---- tempo ----
    public void update(float dt) {
        t += dt; pop = Math.min(1, pop + dt * 5); guard = Math.max(0, guard - dt); sure = Math.max(0, sure - dt);
        if (phase == Phase.DRAW && TIMES[timeIx] > 0) {
            float was = left;
            left -= dt;
            if (left <= 5 && Math.ceil(was) != Math.ceil(left) && left > 0) sound.note(14, 60);
            if (left <= 0) finishTurn(null, art);
        }
        if (phase == Phase.REVEAL) {
            Entry e = shown();
            if (e != null && e.art != null) {
                int n = e.art.count();
                filmPos = Math.min(n, filmPos + dt * Math.max(20, n / 4f)); // no máximo 4 segundos
                while (filmDone < (int) filmPos) e.art.apply(film, filmDone++);
            }
        }
    }

    // ---- entrada ----
    public void down(float x, float y) {
        if (guard > 0) return;
        stroke = false;
        if (phase == Phase.DRAW && x >= 4 && y >= 4 && x < 4 + Drawing.W && y < 4 + Drawing.H) {
            lx = (int) x - 4; ly = (int) y - 4;
            if (tool == 1) { art.add(Drawing.FILL, color, 0, true, lx, ly, lx, ly); sound.note(color - 1, 120); }
            else { stroke = true; art.add(Drawing.LINE, tool == 2 ? 0 : color, size, true, lx, ly, lx, ly); }
            return;
        }
        for (Hit h : hits) if (x >= h.x && y >= h.y && x < h.x + h.w && y < h.y + h.h) { h.run.run(); return; }
    }

    public void move(float x, float y) {
        if (!stroke || phase != Phase.DRAW) return;
        int nx = (int) Math.floor(x) - 4, ny = (int) Math.floor(y) - 4;
        nx = Math.max(0, Math.min(Drawing.W - 1, nx)); ny = Math.max(0, Math.min(Drawing.H - 1, ny));
        if (nx == lx && ny == ly) return;
        art.add(Drawing.LINE, tool == 2 ? 0 : color, size, false, lx, ly, nx, ny);
        lx = nx; ly = ny;
    }

    public void up() { stroke = false; }

    public void press(Btn b) {
        if (guard > 0) return;
        if (b == Btn.A || b == Btn.START) { if (primary != null) primary.run(); return; }
        if (b == Btn.B) { if (secondary != null) secondary.run(); return; }
        if (phase != Phase.DRAW || stroke) return;
        switch (b) {
            case L1: case R1: color = (color - 1 + (b == Btn.R1 ? 1 : 11)) % 12 + 1; if (tool == 2) tool = 0; break;
            case L2: size = Math.max(0, size - 1); break;
            case R2: size = Math.min(2, size + 1); break;
            case X: tool = tool == 1 ? 0 : 1; break;
            default: tool = tool == 2 ? 0 : 2;
        }
        sound.note(4, 40);
    }

    /** Ação que pede um segundo toque, para ninguém encerrar sem querer. */
    private void confirm(String key, Runnable r) {
        if (sure > 0 && sureKey.equals(key)) { sure = 0; r.run(); } else { sureKey = key; sure = 2.5f; sound.note(-3, 80); }
    }
    private boolean asking(String key) { return sure > 0 && sureKey.equals(key); }

    private void key(char c) {
        int max = editing >= 0 ? NAME : TEXT;
        if (c == '<') { if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1); }
        else if (c == '´' || c == '~' || c == '^') {
            if (typed.isEmpty()) return;
            int n = typed.length() - 1;
            typed = typed.substring(0, n) + Fb.accent(typed.charAt(n), c);
        } else if (typed.length() < max && !(c == ' ' && (typed.isEmpty() || typed.endsWith(" ")))) typed += c;
        sound.note(c == '<' ? -5 : 5, 35);
    }

    private void doneTyping() {
        String s = typed.trim();
        if (s.isEmpty()) { sound.note(-5, 90); return; }
        if (editing >= 0) { names[editing] = s; editing = -1; go(Phase.NAMES); }
        else if (ownPhrase) { ownPhrase = false; choose(s); }
        else finishTurn(s, null);
    }

    // ---- peças de interface ----
    private void hit(int x, int y, int w, int h, Runnable r) { Hit k = new Hit(); k.x = x; k.y = y; k.w = w; k.h = h; k.run = r; hits.add(k); }

    private void button(String s, int x, int y, int w, int h, int c, int k, Runnable r) {
        bottom.card(x, y, w, h, DEEP);
        bottom.card(x + 1, y + 1, w - 2, h - 2, Fb.mix(c, INK, 90));
        bottom.card(x + 1, y + 1, w - 2, h - 5, c);
        int lum = (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255);
        bottom.fit(s, x + 3, y + 1, w - 6, h - 5, k, lum > 1250 ? INK : PAPER);
        if (r != null) hit(x, y, w, h, r);
    }

    /** Latinha de telefone com carinha: o avatar de cada jogador. */
    private static void can(Fb f, int x, int y, int s, int c, float t, boolean talk) {
        int dark = Fb.mix(c, INK, 80), metal = 0xFFD9DCE3;
        f.rect(x + 2 * s, y, 12 * s, s, metal); f.rect(x, y + s, 16 * s, 2 * s, metal); f.rect(x + 2 * s, y + s, 12 * s, s, 0xFF8E93A3);
        f.rect(x, y + 3 * s, 16 * s, 13 * s, c); f.rect(x + 13 * s, y + 3 * s, 3 * s, 13 * s, dark);
        f.rect(x + s, y + 4 * s, s, 11 * s, Fb.mix(c, PAPER, 120));
        f.rect(x, y + 16 * s, 16 * s, s, metal); f.rect(x + 2 * s, y + 17 * s, 12 * s, s, 0xFF8E93A3);
        boolean blink = t % 3.4f < 0.14f;
        f.rect(x + 4 * s, y + (blink ? 9 : 7) * s, 2 * s, (blink ? 1 : 3) * s, INK);
        f.rect(x + 10 * s, y + (blink ? 9 : 7) * s, 2 * s, (blink ? 1 : 3) * s, INK);
        boolean open = talk && Math.sin(t * 16) > 0;
        f.rect(x + 6 * s, y + 12 * s, 4 * s, (open ? 3 : 1) * s, open ? 0xFF7A1F2B : INK);
    }

    private void backdrop(int c) {
        int d = Fb.mix(c, INK, 34), o = (int) (t * 7);
        for (int y = 0; y < top.h; y++) for (int x = 0; x < top.w; x++) top.px[y * top.w + x] = ((x + y + o) / 20 & 1) == 0 ? c : d;
    }

    private void paper(Fb f, int x, int y, int w, int h) { f.card(x + 3, y + 3, w, h, Fb.mix(INK, 0xFF000000, 60)); f.card(x, y, w, h, PAPER); }

    private static void blit(Fb f, byte[] p, int x, int y) {
        for (int j = 0; j < Drawing.H; j++) for (int i = 0; i < Drawing.W; i++) f.set(x + i, y + j, Drawing.PAL[p[j * Drawing.W + i]]);
    }

    private static void thumb(Fb f, byte[] p, int x, int y, int w) {
        int h = w * Drawing.H / Drawing.W;
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) f.set(x + i, y + j, Drawing.PAL[p[j * Drawing.H / h * Drawing.W + i * Drawing.W / w]]);
    }

    private void who(int p, String verb, int y) {
        can(top, 238, y + (int) (Math.sin(t * 4) * 2), 3, TEAM[p], t, phase == Phase.REVEAL);
        paper(top, 214, y + 62, 96, 40);
        top.fit(names[p], 218, y + 65, 88, 18, 2, INK);
        top.fit(verb, 218, y + 84, 88, 12, 1, INK);
    }

    // ---- tela de cima ----
    public void renderTop() {
        switch (phase) {
            case MENU: case NAMES: case KEYS: title(); break;
            case PASS: topPass(); break;
            case PICK:
                backdrop(TEAM[player()]);
                can(top, 136, 20 + (int) (Math.sin(t * 4) * 3), 3, TEAM[player()], t, false);
                paper(top, 40, 92, 240, 66);
                top.fit("ESCOLHA UMA FRASE PARA DESENHAR", 50, 96, 220, 58, 3, INK);
                break;
            case DRAW: topDraw(); break;
            case WRITE:
                backdrop(TEAM[player()]);
                if (previous() == null) { // escrevendo a própria frase inicial
                    paper(top, 40, 50, 240, 80); top.fit("INVENTE UMA FRASE BEM MALUCA", 50, 54, 220, 72, 3, INK);
                } else {
                    paper(top, 5, 4, Drawing.W + 4, Drawing.H + 4); blit(top, previous().art.px, 7, 6);
                    who(player(), "O QUE É ISSO?", 40);
                }
                break;
            case REVEAL: topReveal(); break;
            default: topVote();
        }
    }

    private void title() {
        backdrop(0xFF2BB3A3);
        for (int x = 74; x < 246; x++) { // barbante
            double k = (x - 74) / 172.0;
            top.rect(x, 125 + (int) (Math.sin(k * Math.PI) * 16 + Math.sin(k * 25 - t * 9) * 3 * Math.sin(k * Math.PI)), 1, 2, PAPER);
        }
        can(top, 22, 98, 3, TEAM[0], t, (int) (t / 1.6f) % 2 == 0);
        can(top, 250, 98, 3, TEAM[2], t + 1.3f, (int) (t / 1.6f) % 2 == 1);
        for (int k = 3; k >= 0; k--) {
            int c = k == 0 ? PAPER : INK;
            top.center("TELEFONE", 160, 18 + k, 6, c); top.center("MALUCO", 160, 56 + k, 6, k == 0 ? YES : INK);
        }
        top.center("DESENHE, PASSE E ADIVINHE", 160, 164, 1, INK);
    }

    private void topPass() {
        int p = player();
        backdrop(TEAM[p]);
        can(top, 30, 48 + (int) (Math.sin(t * 5) * 3), 5, TEAM[p], t, true);
        paper(top, 128, 40, 178, 100);
        top.fit("PASSE O CONSOLE PARA", 134, 44, 166, 18, 1, INK);
        top.fit(names[p], 134, 60, 166, 46, 5, INK);
        top.fit(round() == 0 ? "VOCÊ COMEÇA UMA HISTÓRIA" : drawing() ? "VOCÊ VAI DESENHAR" : "VOCÊ VAI ADIVINHAR", 134, 112, 166, 20, 1, INK);
        progress();
    }

    private void progress() {
        int w = 292;
        top.rect(14, 164, w, 6, INK);
        top.rect(15, 165, (w - 2) * turn / turns(), 4, YES);
    }

    private void topDraw() {
        backdrop(TEAM[player()]);
        paper(top, 16, 14, 288, 106);
        top.center("DESENHE ISTO:", 160, 22, 1, 0xFF7B7A8C);
        top.fit(task(), 24, 32, 272, 82, 4, INK);
        can(top, 18, 125, 2, TEAM[player()], t, false);
        if (TIMES[timeIx] > 0) {
            boolean hurry = left < 10;
            top.card(62, 134, 200, 18, INK);
            top.rect(64, 136, (int) (196 * left / TIMES[timeIx]), 14, hurry && Math.sin(t * 14) > 0 ? PAPER : hurry ? 0xFFE23B3F : YES);
            top.center("" + (int) Math.ceil(left), 285, 136, 3, INK);
        } else top.text("SEM PRESSA", 66, 138, 2, INK);
    }

    private void topReveal() {
        Book b = books.get(book);
        Entry e = shown();
        if (step == 0) {
            int p = b.entries.get(0).player;
            backdrop(TEAM[p]);
            paper(top, 16, 24, 288, 122);
            top.center("TUDO COMEÇOU ASSIM:", 160, 34, 1, 0xFF7B7A8C);
            top.fit(b.prompt, 24, 44, 272, 94, 4, INK);
            top.center("HISTÓRIA " + (book + 1) + " DE " + books.size(), 160, 160, 1, INK);
        } else if (e == null) { // comparação final
            backdrop(TEAM[2]);
            Entry last = b.entries.get(b.entries.size() - 1), lastText = null;
            for (Entry q : b.entries) if (q.text != null) lastText = q;
            top.card(10, 12, 146, 16, INK); top.center("COMEÇOU ASSIM", 83, 18, 1, PAPER);
            paper(top, 10, 32, 146, 136); top.fit(b.prompt, 16, 36, 134, 128, 3, INK);
            top.card(164, 12, 146, 16, INK); top.center("TERMINOU ASSIM", 237, 18, 1, PAPER);
            paper(top, 164, 32, 146, 136);
            if (last.art != null) { thumb(top, last.art.px, 168, 36, 138); if (lastText != null) top.rect(164, 157, 146, 1, 0xFFD8D1C0); }
            else top.fit(last.text, 170, 36, 134, 128, 3, INK);
        } else {
            backdrop(TEAM[e.player]);
            if (e.art != null) {
                paper(top, 5, 4, Drawing.W + 4, Drawing.H + 4); blit(top, film, 7, 6);
                who(e.player, "DESENHOU", 40);
            } else {
                paper(top, 5, 34, Drawing.W + 4, 110);
                int n = Math.min(e.text.length(), (int) (pop * 5 * e.text.length()));
                top.fit(e.text.substring(0, Math.max(1, n)), 12, 40, Drawing.W - 10, 98, 4, INK);
                who(e.player, "ACHOU QUE ERA", 40);
            }
        }
    }

    private void topVote() {
        List<Entry> a = arts();
        backdrop(winner >= 0 ? TEAM[a.get(winner).player] : 0xFF6C63D9);
        if (winner < 0) {
            paper(top, 40, 46, 240, 84);
            top.fit("QUAL FOI O MELHOR DESENHO?", 50, 50, 220, 76, 4, INK);
        } else {
            Entry e = a.get(winner);
            paper(top, 5, 4, Drawing.W + 4, Drawing.H + 4); blit(top, e.art.px, 7, 6);
            who(e.player, phase == Phase.END ? "GANHOU!" : "DESENHOU", 40);
            if (phase == Phase.END) for (int i = 0; i < 60; i++) { // confete
                int x = (i * 71 + (int) (Math.sin(t * 2 + i) * 6)) % 320, y = (int) (i * 47 + t * (40 + i % 5 * 9)) % 190 - 5;
                top.rect(x, y, 3, 2 + i % 2, TEAM[i % 6]);
            }
        }
    }

    // ---- tela de baixo ----
    private static final String[][] ICON = {
        {"       ## ", "      ####", "     ### #", "    ##### ", "   #####  ", "  #####   ", " #####    ", " ####     ", "###       "},
        {"    #     ", "   # #    ", "  #####   ", " #######  ", "######### ", " ####### #", "  #####  #", "   ###   #", "    #     "},
        {"     ###  ", "    ##### ", "   #######", "  # ##### ", " #   ###  ", "#     #   ", "##   #    ", " ####     ", "##########"},
        {"   #      ", "  ##      ", " ######   ", "########  ", " ######## ", "  ##   ## ", "   #   ## ", "    ####  ", "    ###   "},
        {"   ###    ", "######### ", "          ", " #######  ", " # # # #  ", " # # # #  ", " # # # #  ", " # # # #  ", " #######  "}
    };

    private void icon(int i, int x, int y, int w, int h, boolean on, Runnable r) {
        button("", x, y, w, h, on ? YES : PANEL, 1, r);
        bottom.bitmap(ICON[i], x + (w - 10) / 2, y + (h - 12) / 2, 1, on ? INK : PAPER);
    }

    public void renderBottom() {
        hits.clear(); primary = secondary = null;
        bottom.rect(0, 0, 248, 216, INK);
        switch (phase) {
            case MENU: menu(); break;
            case NAMES: namesScreen(); break;
            case KEYS: case WRITE: keyboard(); break;
            case PASS: pass(); break;
            case PICK: pick(); break;
            case DRAW: draw(); break;
            case REVEAL: reveal(); break;
            case VOTE: vote(); break;
            default:
                primary = () -> { go(Phase.NAMES); jingle(0, 7); };
                button("JOGAR DE NOVO", 24, 44, 200, 60, YES, 3, primary);
                button("VER AS HISTÓRIAS", 24, 112, 200, 36, PANEL, 2, () -> { book = 0; showStep(0); });
                button("MENU", 24, 156, 200, 36, PANEL, 2, () -> { books.clear(); go(Phase.MENU); });
        }
    }

    private void row(String label, String value, int y, Runnable minus, Runnable plus) {
        bottom.text(label, 8, y + 12, 1, SOFT);
        button("-", 78, y, 34, 32, PANEL, 3, minus);
        bottom.center(value, 162, y + 11, 2, PAPER);
        button("+", 210, y, 34, 32, PANEL, 3, plus);
    }

    private void menu() {
        row("JOGADORES", "" + players, 8, () -> setPlayers(-1), () -> setPlayers(1));
        row("TEMPO", TIMES[timeIx] == 0 ? "LIVRE" : TIMES[timeIx] + " SEG", 48,
                () -> { timeIx = (timeIx + 3) % 4; sound.note(2, 50); }, () -> { timeIx = (timeIx + 1) % 4; sound.note(4, 50); });
        Runnable flip = () -> { quick = !quick; sound.note(4, 50); };
        row("PARTIDA", quick ? "RÁPIDA" : "COMPLETA", 88, flip, flip);
        bottom.fit((quick ? "UMA HISTÓRIA SÓ, QUE PASSA POR TODOS" : "CADA JOGADOR COMEÇA UMA HISTÓRIA") + ". " + turns() + " VEZES NO TOTAL.", 8, 126, 232, 24, 1, SOFT);
        primary = () -> { go(Phase.NAMES); sound.note(7, 90); };
        button("JOGAR", 4, 156, 240, 56, YES, 4, primary);
    }

    private void setPlayers(int d) { players = Math.max(MIN, Math.min(MAX, players + d)); sound.note(players, 50); }

    private void namesScreen() {
        bottom.center("TOQUE PARA MUDAR O NOME", 124, 5, 1, SOFT);
        int h = players > 4 ? 26 : 38;
        for (int i = 0; i < players; i++) {
            final int p = i;
            int y = 15 + i * (h + 1);
            button(names[i], 28, y, 216, h, TEAM[i], 2, () -> { editing = p; typed = ""; go(Phase.KEYS); });
            can(bottom, 6, y + (h - 18) / 2, 1, TEAM[i], t + i, false);
        }
        secondary = () -> go(Phase.MENU);
        button("VOLTAR", 4, 180, 74, 34, PANEL, 1, secondary);
        primary = this::startMatch;
        button("COMEÇAR", 82, 180, 162, 34, YES, 3, primary);
    }

    private void keyboard() {
        bottom.card(4, 4, 240, 66, PAPER);
        String cur = typed + (Math.sin(t * 7) > 0 ? "_" : " ");
        if (typed.isEmpty()) bottom.fit(editing >= 0 ? "NOVO NOME DE " + names[editing] : ownPhrase ? "ESCREVA A SUA FRASE" : "O QUE VOCÊ ACHA QUE É?", 12, 8, 224, 58, 2, SOFT);
        else bottom.fit(cur, 12, 8, 224, 58, 3, INK);
        String[] rows = {"QWERTYUIOP", "ASDFGHJKLÇ", "ZXCVBNM´~^"};
        for (int j = 0; j < 3; j++) for (int i = 0; i < 10; i++) {
            char c = rows[j].charAt(i);
            button("" + c, 4 + i * 24, 75 + j * 32, 24, 31, "´~^".indexOf(c) >= 0 ? 0xFF57527A : PANEL, 2, () -> key(c));
        }
        secondary = () -> key('<');
        button("APAGA", 4, 173, 48, 40, 0xFF57527A, 1, secondary);
        button("ESPAÇO", 53, 173, 72, 40, PANEL, 1, () -> key(' '));
        button("!", 126, 173, 20, 40, PANEL, 2, () -> key('!'));
        button("?", 147, 173, 20, 40, PANEL, 2, () -> key('?'));
        primary = this::doneTyping;
        button("PRONTO", 168, 173, 76, 40, typed.trim().isEmpty() ? PANEL : YES, 2, primary);
    }

    private void pass() {
        int p = player();
        bottom.fit("SÓ " + names[p] + " PODE OLHAR AGORA", 10, 8, 228, 44, 2, PAPER);
        primary = this::beginTurn;
        button("SOU EU!", 24, 60, 200, 84, TEAM[p], 4, primary);
        bottom.center("VEZ " + (turn + 1) + " DE " + turns(), 124, 156, 1, SOFT);
        button(asking("sair") ? "TOQUE DE NOVO PARA SAIR" : "SAIR DA PARTIDA", 54, 178, 140, 32, asking("sair") ? 0xFFE23B3F : PANEL, 1,
                () -> confirm("sair", () -> { books.clear(); go(Phase.MENU); }));
    }

    private void pick() {
        for (int i = 0; i < 3; i++) { final String s = options[i]; button(s, 4, 4 + i * 54, 240, 52, TEAM[i], 2, () -> choose(s)); }
        button("OUTRAS", 4, 168, 90, 44, PANEL, 2, () -> { options = Phrases.three(rnd); sound.note(9, 60); });
        button("ESCREVER A MINHA", 98, 168, 146, 44, PANEL, 2, () -> { ownPhrase = true; typed = ""; editing = -1; go(Phase.WRITE); });
    }

    private void draw() {
        bottom.rect(2, 2, Drawing.W + 4, Drawing.H + 4, DEEP);
        blit(bottom, art.px, 4, 4);
        for (int i = 0; i < 12; i++) {
            final int c = i + 1;
            int x = 200 + i % 2 * 23, y = 3 + i / 2 * 23;
            boolean on = c == color && tool != 2;
            bottom.card(x, y, 22, 22, on ? PAPER : DEEP);
            bottom.card(x + (on ? 3 : 1), y + (on ? 3 : 1), on ? 16 : 20, on ? 16 : 20, Drawing.PAL[c]);
            hit(x, y, 23, 23, () -> { color = c; if (tool == 2) tool = 0; sound.note(c, 50); });
        }
        button("", 200, 143, 22, 30, PANEL, 1, () -> { size = (size + 1) % 3; sound.note(size * 3, 50); });
        bottom.disc(211, 156, new int[]{1, 3, 6}[size], PAPER);
        icon(2, 223, 143, 22, 30, tool == 2, () -> { tool = tool == 2 ? 0 : 2; sound.note(3, 50); });
        icon(0, 3, 177, 34, 36, tool == 0, () -> { tool = 0; sound.note(3, 50); });
        icon(1, 38, 177, 34, 36, tool == 1, () -> { tool = 1; sound.note(3, 50); });
        secondary = () -> { stroke = false; if (art.undo()) sound.note(-3, 60); };
        icon(3, 73, 177, 34, 36, false, secondary);
        icon(4, 108, 177, 34, 36, false, () -> { if (!art.blank()) art.add(Drawing.CLEAR, 0, 0, true, 0, 0, 0, 0); });
        boolean ok = !art.blank();
        primary = () -> { if (!stroke) { if (art.blank()) sound.note(-5, 90); else confirm("fim", () -> finishTurn(null, art)); } };
        button(asking("fim") ? "CERTEZA?" : "PRONTO", 146, 177, 99, 36, !ok ? PANEL : asking("fim") ? 0xFF6CC24A : YES, 2, primary);
    }

    private void reveal() {
        Book b = books.get(book);
        bottom.center("JUNTEM TODO MUNDO PARA VER!", 124, 7, 1, SOFT);
        int n = b.entries.size(), w = Math.min(34, 236 / n);
        for (int i = 0; i < n; i++) { // trilha de quem participou
            int x = 124 - n * w / 2 + i * w, p = b.entries.get(i).player;
            if (i + 1 <= step) can(bottom, x + w / 2 - 8, 22, 1, TEAM[p], t + i, i + 1 == step);
            else bottom.fit("?", x, 22, w, 18, 2, PANEL);
        }
        primary = this::next;
        boolean end = step > n, last = book + 1 >= books.size();
        button(!end ? "CONTINUAR" : last ? "VOTAR NO MELHOR DESENHO" : "PRÓXIMA HISTÓRIA", 14, 52, 220, 104, YES, 3, primary);
        secondary = this::back;
        button("VOLTAR", 14, 164, 108, 44, PANEL, 2, secondary);
        Entry e = shown();
        button("REVER", 126, 164, 108, 44, PANEL, 2, e != null && e.art != null ? () -> showStep(step) : null);
    }

    private void vote() {
        List<Entry> a = arts();
        int cols = a.size() <= 4 ? 2 : a.size() <= 9 ? 3 : a.size() <= 12 ? 4 : 6, rows = (a.size() + cols - 1) / cols;
        int cw = 240 / cols, ch = 166 / rows, w = Math.min(cw - 6, (ch - 6) * Drawing.W / Drawing.H);
        for (int i = 0; i < a.size(); i++) {
            final int k = i;
            int x = 4 + i % cols * cw + (cw - w) / 2, y = 4 + i / cols * ch, h = w * Drawing.H / Drawing.W;
            bottom.rect(x - 2, y - 2, w + 4, h + 4, k == winner ? YES : DEEP);
            thumb(bottom, a.get(i).art.px, x, y, w);
            hit(4 + i % cols * cw, y - 2, cw, ch, () -> { winner = k; sound.note(k % 12, 90); });
        }
        primary = () -> { if (winner >= 0) { go(Phase.END); jingle(0, 4, 7, 12); } else sound.note(-5, 90); };
        button(winner < 0 ? "TOQUEM NO MELHOR" : "ESSE GANHOU!", 4, 176, 240, 37, winner < 0 ? PANEL : YES, 2, primary);
    }

    // ---- salvar: fechar o console no meio não perde a partida ----
    private static final int MAGIC = 0x544D4C31;

    public void save(OutputStream out) throws IOException {
        DataOutputStream d = new DataOutputStream(new BufferedOutputStream(out));
        d.writeInt(MAGIC); d.writeByte(players); d.writeByte(timeIx); d.writeBoolean(quick);
        for (String s : names) d.writeUTF(s);
        d.writeByte(books.size()); d.writeByte(turn); d.writeByte(start);
        for (Book b : books) {
            d.writeUTF(b.prompt == null ? "" : b.prompt); d.writeByte(b.entries.size());
            for (Entry e : b.entries) { d.writeByte(e.player); d.writeBoolean(e.art != null); if (e.art != null) e.art.save(d); else d.writeUTF(e.text); }
        }
        d.flush();
    }

    /** Volta sempre para a tela de passar o console, para não mostrar segredo a quem abriu. */
    public static Game load(InputStream in, Random r) throws IOException {
        DataInputStream d = new DataInputStream(new BufferedInputStream(in));
        Game g = new Game(r);
        if (d.readInt() != MAGIC) throw new IOException("formato desconhecido");
        g.players = d.readByte(); g.timeIx = d.readByte(); g.quick = d.readBoolean();
        if (g.players < MIN || g.players > MAX || g.timeIx < 0 || g.timeIx > 3) throw new IOException("arquivo invalido");
        for (int i = 0; i < MAX; i++) g.names[i] = d.readUTF();
        int n = d.readByte(); g.turn = d.readByte(); g.start = d.readByte();
        if (n == 0) return g;
        if (n != (g.quick ? 1 : g.players) || g.turn < 0 || g.turn > g.turns() || g.start < 0 || g.start >= g.players) throw new IOException("arquivo invalido");
        int total = 0;
        for (int i = 0; i < n; i++) {
            Book b = new Book(); g.books.add(b);
            b.prompt = d.readUTF();
            int m = d.readByte(); total += m;
            for (int k = 0; k < m; k++) {
                Entry e = new Entry(); b.entries.add(e);
                e.player = d.readByte();
                if (e.player < 0 || e.player >= g.players) throw new IOException("arquivo invalido");
                boolean art = d.readBoolean();
                if (art != (k % 2 == 0)) throw new IOException("arquivo invalido");
                if (art) e.art = Drawing.load(d); else e.text = d.readUTF();
            }
        }
        if (total != g.turn) throw new IOException("arquivo invalido");
        if (g.turn >= g.turns()) g.showStep(0); else g.go(Phase.PASS);
        return g;
    }
}
