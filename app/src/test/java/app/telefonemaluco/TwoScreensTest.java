package app.telefonemaluco;

import static org.junit.Assert.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import app.telefonemaluco.core.Game;
import java.io.File;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowDisplayManager;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "w960dp-h540dp-land-xhdpi")
public class TwoScreensTest {
    private static View pixels(android.view.Window w) { return ((ViewGroup) w.findViewById(android.R.id.content)).getChildAt(0); }
    private static void draw(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        v.draw(new Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)));
    }

    @Test public void partidaNasDuasTelas() {
        ShadowDisplayManager.addDisplay("w620dp-h540dp-xhdpi");
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).create().start().resume().visible();
        MainActivity a = c.get();
        assertTrue("segunda tela aberta", ShadowDialog.getLatestDialog().isShowing());
        View top = pixels(a.getWindow()), bottom = pixels(ShadowDialog.getLatestDialog().getWindow());
        draw(top, 1920, 1080); draw(bottom, 1240, 1080);
        Game g = App.game(a);
        assertEquals(Game.Phase.MENU, g.phase);
        long now = SystemClock.uptimeMillis();
        bottom.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 620, 920, 0)); // JOGAR
        bottom.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_UP, 620, 920, 0));
        assertEquals("toque", Game.Phase.NAMES, g.phase);
        g.update(1); draw(bottom, 1240, 1080);
        ShadowDialog.getLatestDialog().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_A));
        assertEquals("botao A na segunda tela", Game.Phase.PASS, g.phase);
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_SELECT));
        ShadowLooper.idleMainLooper();
        assertTrue("SELECT mantem as duas telas", ShadowDialog.getLatestDialog().isShowing());
        c.pause();
        assertTrue("salva ao pausar", new File(a.getFilesDir(), "partida.bin").length() > 20);
        c.stop().destroy();
    }

    @Test public void umaTela() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        assertEquals(2, ((ViewGroup) pixels(a.getWindow())).getChildCount());
    }
}
