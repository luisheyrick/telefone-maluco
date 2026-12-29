package app.telefonemaluco;

import android.content.Context;
import android.util.Log;
import app.telefonemaluco.core.Game;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;

/** Estado único, compartilhado pelas duas telas (tudo roda na thread de UI). */
final class App {
    private static Game game;

    static Game game(Context c) {
        if (game == null) {
            File f = file(c);
            if (f.exists()) {
                try (FileInputStream in = new FileInputStream(f)) { game = Game.load(in, new Random()); }
                catch (IOException e) {
                    Log.w("TelefoneMaluco", "partida salva ilegivel; guardado como .bak", e);
                    f.renameTo(new File(f.getPath() + ".bak"));
                }
            }
            if (game == null) game = new Game();
            game.sound = new Blip();
        }
        return game;
    }

    /** Grava em arquivo temporário e renomeia, para nunca deixar um salvamento pela metade. */
    static void save(Context c) {
        if (game == null) return;
        File f = file(c), tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            game.save(out);
            out.getFD().sync();
        } catch (IOException e) { Log.e("TelefoneMaluco", "falha ao salvar", e); return; }
        if (!tmp.renameTo(f)) Log.e("TelefoneMaluco", "falha ao salvar");
    }

    private static File file(Context c) { return new File(c.getFilesDir(), "partida.bin"); }
}
