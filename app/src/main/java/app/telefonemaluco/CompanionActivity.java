package app.telefonemaluco;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;

/** Plano B para a segunda tela, quando o app é aberto pela tela de baixo. */
public class CompanionActivity extends Activity {
    static CompanionActivity live;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (MainActivity.live == null) { finishAndRemoveTask(); return; }
        live = this;
        setContentView(new PixelView(this, getIntent().getBooleanExtra("world", true)));
        Pad.fullscreen(getWindow());
    }

    @Override protected void onDestroy() { if (live == this) live = null; super.onDestroy(); }

    private void swap() { if (MainActivity.live != null) MainActivity.live.swap(); }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (Pad.key(App.game(this), e, this::swap)) return true;
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP) { if (MainActivity.live != null) MainActivity.live.finish(); finishAndRemoveTask(); }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
}
