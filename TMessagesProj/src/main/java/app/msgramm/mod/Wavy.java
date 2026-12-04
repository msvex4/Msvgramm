package app.msgramm.mod;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** msvgram avatar shapes: circle, soft waves, big waves, flower. */
public class Wavy {

    public static final String KEY_SHAPE = "fx_shape";

    public static final String[] NAMES = {"Круг", "Мягкие волны", "Крупные волны", "Цветок", "Шестерёнка", "Звезда", "Ромашка", "Клевер", "Капли", "Зубчики"};
    private static final int[] BUMPS = {0, 10, 8, 6, 12, 5, 14, 4, 7, 20};
    private static final float[] DEPTH = {0f, 0.05f, 0.09f, 0.14f, 0.07f, 0.2f, 0.12f, 0.16f, 0.11f, 0.04f};

    private static volatile int cachedShape = -1;
    private static final Path[] UNITS = new Path[NAMES.length];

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

    public static int getShape() {
        int s = cachedShape;
        if (s < 0) {
            try {
                s = Ghost.getInt(KEY_SHAPE, 1);
            } catch (Throwable t) {
                s = 1;
            }
            if (s < 0 || s >= NAMES.length) {
                s = 1;
            }
            cachedShape = s;
        }
        return s;
    }

    public static void setShape(int shape) {
        if (shape < 0 || shape >= NAMES.length) {
            return;
        }
        cachedShape = shape;
        Ghost.setInt(KEY_SHAPE, shape);
    }

    private static synchronized Path unit(int shape) {
        Path p = UNITS[shape];
        if (p != null) {
            return p;
        }
        p = new Path();
        final int steps = 240;
        for (int i = 0; i <= steps; i++) {
            double a = Math.PI * 2 * i / steps;
            double r = (1.0 - DEPTH[shape]) + DEPTH[shape] * Math.cos(a * BUMPS[shape]);
            float x = (float) (Math.cos(a) * r);
            float y = (float) (Math.sin(a) * r);
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.close();
        UNITS[shape] = p;
        return p;
    }

    /** Replacement for canvas.drawCircle for avatar backgrounds. */
    public static void circle(Canvas canvas, float cx, float cy, float radius, Paint paint) {
        int shape = getShape();
        if (shape == 0 || radius < 10f) {
            canvas.drawCircle(cx, cy, radius, paint);
            return;
        }
        Path path = TMP_PATH.get();
        Matrix m = TMP_MATRIX.get();
        m.reset();
        m.postScale(radius, radius);
        m.postTranslate(cx, cy);
        path.reset();
        unit(shape).transform(m, path);
        canvas.drawPath(path, paint);
    }

    /**
     * Replacement for canvas.drawRoundRect in ImageReceiver: when the rounded rect is really a circle
     * (an avatar) it is drawn in the chosen shape, everything else stays as it was.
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
