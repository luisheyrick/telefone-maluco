package app.telefonemaluco;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.Presentation;
import android.content.Intent;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.LinearLayout;

/** Abre em qualquer uma das telas e coloca a outra metade do app na tela que sobrar. */
public class MainActivity extends Activity implements DisplayManager.DisplayListener {
    static MainActivity live;
    static boolean swapped;

    private DisplayManager displays;
    private Presentation second;
    private boolean started;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        live = this;
        displays = getSystemService(DisplayManager.class);
        displays.registerDisplayListener(this, null);
    }

    @Override protected void onStart() { super.onStart(); started = true; arrange(); }

    @Override protected void onStop() {
        started = false;
        closeSecond();
        super.onStop();
    }

    @Override protected void onPause() { App.save(this); super.onPause(); }

    @Override protected void onDestroy() {
        displays.unregisterDisplayListener(this);
        if (live == this) live = null;
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private void arrange() {
        if (!started) return;
        closeSecond();
        Display mine = getWindowManager().getDefaultDisplay(), other = null;
        for (Display d : displays.getDisplays()) if (d.getDisplayId() != mine.getDisplayId() && d.getState() != Display.STATE_OFF) { other = d; break; }
        if (other == null) { // aparelho de uma tela só: divide ao meio
            boolean tall = ratio(mine) < 1;
            LinearLayout l = new LinearLayout(this);
            l.setOrientation(tall ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
            l.addView(new PixelView(this, true), tall ? new LinearLayout.LayoutParams(-1, 0, 1) : new LinearLayout.LayoutParams(0, -1, 1));
            l.addView(new PixelView(this, false), tall ? new LinearLayout.LayoutParams(-1, 0, 1.55f) : new LinearLayout.LayoutParams(0, -1, 1));
            setContentView(l);
            Pad.fullscreen(getWindow());
            return;
        }
        // a tela de cima do jogo vai para a tela mais larga; SELECT inverte
        boolean worldHere = (ratio(mine) >= ratio(other)) != swapped;
        setContentView(new PixelView(this, worldHere));
        Pad.fullscreen(getWindow());
        try {
            second = new Second(other, !worldHere);
            second.show();
        } catch (WindowManager.InvalidDisplayException e) { // o Android não deixa usar Presentation na tela padrão
            second = null;
            openCompanion(other, !worldHere);
        }
    }

    private void openCompanion(Display d, boolean world) {
        try {
            startActivity(new Intent(this, CompanionActivity.class).putExtra("world", world)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK),
                    ActivityOptions.makeBasic().setLaunchDisplayId(d.getDisplayId()).toBundle());
        } catch (RuntimeException e) { Log.e("TelefoneMaluco", "sem acesso a segunda tela", e); }
    }

    private void closeSecond() {
        if (second != null) { second.dismiss(); second = null; }
        if (CompanionActivity.live != null) CompanionActivity.live.finishAndRemoveTask();
    }

    @SuppressWarnings("deprecation")
    private static float ratio(Display d) { Point p = new Point(); d.getRealSize(p); return p.x / (float) p.y; }

    void swap() { swapped = !swapped; getWindow().getDecorView().post(this::arrange); }

    @Override public boolean dispatchKeyEvent(KeyEvent e) { return Pad.key(App.game(this), e, this::swap) || super.dispatchKeyEvent(e); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) Pad.fullscreen(getWindow()); }

    @Override public void onDisplayAdded(int id) { arrange(); }
    @Override public void onDisplayRemoved(int id) { arrange(); }
    @Override public void onDisplayChanged(int id) { }

    private final class Second extends Presentation {
        private final boolean world;
        Second(Display d, boolean world) {
            super(MainActivity.this, d, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            this.world = world;
        }
        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            setCancelable(false);
            setContentView(new PixelView(getContext(), world));
            Pad.fullscreen(getWindow());
        }
        @Override public boolean dispatchKeyEvent(KeyEvent e) {
            if (Pad.key(App.game(getContext()), e, MainActivity.this::swap)) return true;
            if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) { if (e.getAction() == KeyEvent.ACTION_UP) MainActivity.this.finish(); return true; }
            return super.dispatchKeyEvent(e);
        }
    }
}
