package app.telefonemaluco;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import app.telefonemaluco.core.Fb;
import app.telefonemaluco.core.Game;

/** Mostra a tela de cima ou a de baixo, ampliado sem suavizar. */
final class PixelView extends View {
    private final Game game;
    private final boolean top;
    private final Fb fb;
    private final Bitmap bmp;
    private final Paint paint = new Paint();
    private final Rect dst = new Rect();
    private long last;
    private int finger = -1;

    PixelView(Context c, boolean top) {
        super(c);
        this.top = top;
        game = App.game(c);
        fb = top ? game.top : game.bottom;
        bmp = Bitmap.createBitmap(fb.w, fb.h, Bitmap.Config.ARGB_8888);
        paint.setFilterBitmap(false);
        setBackgroundColor(top ? 0xFF000000 : 0xFF1F1D2B);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float s = Math.min(w / (float) fb.w, h / (float) fb.h);
        int dw = Math.round(fb.w * s), dh = Math.round(fb.h * s);
        dst.set((w - dw) / 2, (h - dh) / 2, (w - dw) / 2 + dw, (h - dh) / 2 + dh);
    }

    @Override protected void onDraw(Canvas c) {
        if (top) {
            long now = System.nanoTime();
            game.update(last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f));
            last = now;
            game.renderTop();
        } else game.renderBottom();
        bmp.setPixels(fb.px, 0, fb.w, 0, 0, fb.w, fb.h);
        c.drawBitmap(bmp, null, dst, paint);
        postInvalidateOnAnimation();
    }

    private float fx(float x) { return (x - dst.left) * fb.w / dst.width(); }
    private float fy(float y) { return (y - dst.top) * fb.h / dst.height(); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int i = e.getActionIndex();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                finger = e.getPointerId(0);
                if (!top) game.down(fx(e.getX()), fy(e.getY()));
                break;
            case MotionEvent.ACTION_MOVE: {
                int p = e.findPointerIndex(finger);
                if (top || p < 0) break;
                for (int h = 0; h < e.getHistorySize(); h++) game.move(fx(e.getHistoricalX(p, h)), fy(e.getHistoricalY(p, h)));
                game.move(fx(e.getX(p)), fy(e.getY(p)));
                break;
            }
            case MotionEvent.ACTION_POINTER_UP:
                if (e.getPointerId(i) != finger) break; // só o primeiro dedo desenha
                // continua: o dedo que desenhava saiu
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                finger = -1;
                if (!top) game.up();
                break;
            default: break;
        }
        return true;
    }
}
