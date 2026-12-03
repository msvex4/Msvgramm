package app.msgramm.mod;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Msgramm "wavy" (scalloped) avatar shape: a circle with soft bumps around the edge. */
public class Wavy {

    public static final String KEY_WAVY = "fx_wavy";

    private static final int BUMPS = 10;
    private static final float DEPTH = 0.05f; // how deep the waves are (fraction of the radius)

    private static final Path UNIT = buildUnit();

    private static final ThreadLocal<Path> TMP_PATH = new ThreadLocal<Path>() {
        @Override
        protected Path initialValue() {
            return new Path();
        }
    };
    private static final ThreadLocal<Matrix> TMP_MATRIX = new ThreadLocal<Matrix>() {
        @Override
        protected Matrix initialValue() {
            return new Matrix();
        }
    };

    /** Shape with radius 1 around (0,0). */
    private static Path buildUnit() {
        Path p = new Path();
        final int steps = 180;
        for (int i = 0; i <= steps; i++) {
            double a = Math.PI * 2 * i / steps;
            double r = (1.0 - DEPTH) + DEPTH * Math.cos(a * BUMPS);
            float x = (float) (Math.cos(a) * r);
            float y = (float) (Math.sin(a) * r);
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.close();
        return p;
    }

    private static boolean enabled() {
        try {
            return Ghost.get(KEY_WAVY, true);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Replacement for canvas.drawCircle for avatar backgrounds. */
    public static void circle(Canvas canvas, float cx, float cy, float radius, Paint paint) {
        if (radius < 10f || !enabled()) {
            canvas.drawCircle(cx, cy, radius, paint);
            return;
        }
        Path path = TMP_PATH.get();
        Matrix m = TMP_MATRIX.get();
        m.reset();
        m.postScale(radius, radius);
        m.postTranslate(cx, cy);
        path.reset();
        UNIT.transform(m, path);
        canvas.drawPath(path, paint);
    }

    /**
     * Replacement for canvas.drawRoundRect in ImageReceiver: when the rounded rect is really a circle
     * (an avatar) it is drawn with waves, everything else stays as it was.
     */
    public static void roundRect(Canvas canvas, RectF rect, float rx, float ry, Paint paint) {
        float w = rect.width();
        float h = rect.height();
        if (rx == ry && Math.abs(w - h) < 1.5f && rx >= Math.min(w, h) / 2f - 1f && w >= 20f) {
            circle(canvas, rect.centerX(), rect.centerY(), w / 2f, paint);
        } else {
            canvas.drawRoundRect(rect, rx, ry, paint);
        }
    }
}
