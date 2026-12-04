package app.msgramm.mod;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** msvgram intro: a slowly spinning circle with soft waves on its edge (colour is set in the mod settings). */
public class WaveCircleView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private long last = System.nanoTime();
    private float time;

    public WaveCircleView(Context context) {
        super(context);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        time += dt * Fx.introSpeed();

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float base = Math.min(getWidth(), getHeight()) * 0.44f;
        int color = Fx.introColor();

        for (int layer = 0; layer < 3; layer++) {
            float scale = 1f - layer * 0.17f;
            float amp = base * (0.07f - layer * 0.012f);
            int bumps = 7 + layer * 2;
            float dir = layer % 2 == 0 ? 1f : -1f;
            path.reset();
            final int steps = 180;
            for (int i = 0; i <= steps; i++) {
                double a = Math.PI * 2 * i / steps;
                double wave = Math.sin(a * bumps + dir * time * 1.6 + layer)
                        + 0.5 * Math.sin(a * (bumps - 3) - dir * time * 1.1);
                double r = base * scale + amp * wave;
                float x = cx + (float) (Math.cos(a + dir * time * 0.25) * r);
                float y = cy + (float) (Math.sin(a + dir * time * 0.25) * r);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.close();
            int alpha = layer == 0 ? 70 : layer == 1 ? 120 : 255;
            int c = (color & 0x00FFFFFF) | (alpha << 24);
            if (layer == 2) {
                paint.setShader(new RadialGradient(cx - base * 0.2f, cy - base * 0.25f, base,
                        lighten(color), color, Shader.TileMode.CLAMP));
            } else {
                paint.setShader(null);
                paint.setColor(c);
            }
            canvas.drawPath(path, paint);
        }
        paint.setShader(null);
        postInvalidateOnAnimation();
    }

    private static int lighten(int c) {
        int r = Math.min(255, ((c >> 16) & 0xFF) + 70);
        int g = Math.min(255, ((c >> 8) & 0xFF) + 70);
        int b = Math.min(255, (c & 0xFF) + 70);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
