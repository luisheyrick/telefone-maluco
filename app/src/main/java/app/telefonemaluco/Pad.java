package app.telefonemaluco;

import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import app.telefonemaluco.core.Game;

/** Botões do console. As duas janelas repassam para cá, pois o foco muda com o toque. */
final class Pad {
    private Pad() { }

    static boolean key(Game g, KeyEvent e, Runnable swap) {
        boolean first = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        Game.Btn b;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BUTTON_SELECT: if (first) swap.run(); return true;
            case KeyEvent.KEYCODE_BUTTON_A: b = Game.Btn.A; break;
            case KeyEvent.KEYCODE_BUTTON_B: b = Game.Btn.B; break;
            case KeyEvent.KEYCODE_BUTTON_X: b = Game.Btn.X; break;
            case KeyEvent.KEYCODE_BUTTON_Y: b = Game.Btn.Y; break;
            case KeyEvent.KEYCODE_BUTTON_L1: b = Game.Btn.L1; break;
            case KeyEvent.KEYCODE_BUTTON_R1: b = Game.Btn.R1; break;
            case KeyEvent.KEYCODE_BUTTON_L2: b = Game.Btn.L2; break;
            case KeyEvent.KEYCODE_BUTTON_R2: b = Game.Btn.R2; break;
            case KeyEvent.KEYCODE_BUTTON_START: b = Game.Btn.START; break;
            default: return false;
        }
        if (first) g.press(b);
        return true;
    }

    @SuppressWarnings("deprecation")
    static void fullscreen(Window w) {
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        w.getAttributes().layoutInDisplayCutoutMode = 1; // SHORT_EDGES
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }
}
