package app.msgramm.mod;

import android.animation.ValueAnimator;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import java.util.WeakHashMap;

/** Msgramm effects: press "bounce" for every list item and blur while a list scrolls fast. */
public class Fx {

    public static final String KEY_BOUNCE = "fx_bounce";
    public static final String KEY_BLUR = "fx_blur";

    private static class BlurState {
        float radius;
        long lastTime;
        ValueAnimator fade;
    }

    private static final WeakHashMap<View, BlurState> blurStates = new WeakHashMap<>();
    private static final WeakHashMap<View, Integer> lastDy = new WeakHashMap<>();

    public static final String KEY_APPEAR = "fx_appear";

    // ---------------------------------------------------------------- items appear while scrolling

    /** Call when a row is attached to the list while the list is scrolling: it floats in and fades in. */
    public static void itemAttached(View list, View child, boolean scrolling) {
        try {
            if (!scrolling || child == null || !Ghost.get(KEY_APPEAR, true)) {
                return;
            }
            Integer dy = lastDy.get(list);
            float dir = (dy != null && dy < 0) ? -1f : 1f;
            float shift = 36f * child.getResources().getDisplayMetrics().density;
            child.animate().cancel();
            child.setAlpha(0f);
            child.setTranslationY(dir * shift);
            child.animate().alpha(1f).translationY(0f).setDuration(280)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        } catch (Throwable ignore) {
        }
    }

    /** Call when a row leaves the list: restore it, because rows are recycled. */
    public static void itemDetached(View child) {
        try {
            if (child == null) {
                return;
            }
            child.animate().cancel();
            child.setAlpha(1f);
            child.setTranslationY(0f);
        } catch (Throwable ignore) {
        }
    }

    // ---------------------------------------------------------------- press bounce

    public static void press(View v, boolean pressed) {
        try {
            if (v == null || !Ghost.get(KEY_BOUNCE, true)) {
                return;
            }
            v.animate().cancel();
            if (pressed) {
                v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else {
                v.animate().scaleX(1f).scaleY(1f).setDuration(320)
                        .setInterpolator(new OvershootInterpolator(2.4f)).start();
            }
        } catch (Throwable ignore) {
        }
    }

    // ---------------------------------------------------------------- scroll blur

    /** Call from the list's onScrolled. Blur grows with scroll speed (works on Android 12+). */
    public static void onScrolled(View list, int dy) {
        if (list != null && dy != 0) {
            lastDy.put(list, dy);
        }
        if (Build.VERSION.SDK_INT < 31 || list == null || dy == 0) {
            return;
        }
        try {
            if (!Ghost.get(KEY_BLUR, true)) {
                return;
            }
            BlurState st = blurStates.get(list);
            if (st == null) {
                st = new BlurState();
                blurStates.put(list, st);
            }
            long now = SystemClock.uptimeMillis();
            long dt = Math.max(1, Math.min(100, now - st.lastTime));
            st.lastTime = now;
            float speed = Math.abs(dy) / (float) dt; // px per ms
            float target = Math.max(0f, Math.min(14f, (speed - 2.2f) * 3.2f));
            if (st.fade != null) {
                st.fade.cancel();
                st.fade = null;
            }
            st.radius = st.radius * 0.6f + target * 0.4f;
            apply(list, st.radius);
        } catch (Throwable ignore) {
        }
    }

    /** Call when the list stops: fade the blur out smoothly. */
    public static void onIdle(View list) {
        if (Build.VERSION.SDK_INT < 31 || list == null) {
            return;
        }
        try {
            final BlurState st = blurStates.get(list);
            if (st == null || st.radius <= 0.3f) {
                if (st != null) {
                    st.radius = 0f;
                }
                apply(list, 0f);
                return;
            }
            if (st.fade != null) {
                st.fade.cancel();
            }
            ValueAnimator a = ValueAnimator.ofFloat(st.radius, 0f);
            a.setDuration(260);
            a.addUpdateListener(an -> {
                st.radius = (float) an.getAnimatedValue();
                apply(list, st.radius);
            });
            st.fade = a;
            a.start();
        } catch (Throwable ignore) {
        }
    }

    private static void apply(View list, float radius) {
        if (Build.VERSION.SDK_INT < 31) {
            return;
        }
        if (radius < 0.3f) {
            list.setRenderEffect(null);
        } else {
            list.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        }
    }

    public static final String KEY_SEARCH_ICON = "fx_search_icon";

    /** true = the chat list shows only the magnifier button instead of the wide search field. */
    public static boolean searchIconOnly() {
        return Ghost.get(KEY_SEARCH_ICON, true);
    }

    /** Jelly pop for a bottom-bar tab: squash, then springy overshoot with a small lift. */
    public static void tabPop(final android.view.View v) {
        if (!Ghost.get(KEY_TABPOP, true)) {
            return;
        }
        try {
            v.setScaleX(0.7f);
            v.setScaleY(0.7f);
            v.setTranslationY(org.telegram.messenger.AndroidUtilities.dp(4));
            androidx.dynamicanimation.animation.DynamicAnimation.ViewProperty[] props = {
                    androidx.dynamicanimation.animation.DynamicAnimation.SCALE_X,
                    androidx.dynamicanimation.animation.DynamicAnimation.SCALE_Y,
                    androidx.dynamicanimation.animation.DynamicAnimation.TRANSLATION_Y};
            for (androidx.dynamicanimation.animation.DynamicAnimation.ViewProperty prop : props) {
                androidx.dynamicanimation.animation.SpringAnimation anim =
                        new androidx.dynamicanimation.animation.SpringAnimation(v, prop, prop == androidx.dynamicanimation.animation.DynamicAnimation.TRANSLATION_Y ? 0f : 1f);
                anim.getSpring().setStiffness(260f).setDampingRatio(0.32f);
                anim.start();
            }
        } catch (Throwable ignore) {
        }
    }

    public static final String KEY_TABPOP = "fx_tabpop";
    public static final String KEY_INTRO_COLOR = "intro_color";
    public static final String KEY_INTRO_SPEED = "intro_speed";

    public static final String[] COLOR_NAMES = {"Голубой", "Фиолетовый", "Розовый", "Зелёный", "Оранжевый", "Белый"};
    public static final int[] COLORS = {0xFF3AA0FF, 0xFF8E5CFF, 0xFFFF5C9E, 0xFF35D07F, 0xFFFF9A3C, 0xFFEFF3FF};
    public static final String[] SPEED_NAMES = {"Медленно", "Обычно", "Быстро"};

    public static int introColor() {
        int i = Ghost.getInt(KEY_INTRO_COLOR, 0);
        return COLORS[Math.max(0, Math.min(COLORS.length - 1, i))];
    }

    public static float introSpeed() {
        int i = Ghost.getInt(KEY_INTRO_SPEED, 1);
        return i == 0 ? 0.5f : i == 2 ? 1.8f : 1f;
    }

    private static final android.graphics.Paint RING = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private static final android.graphics.Paint TINT = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private static final android.graphics.RectF RING_RECT = new android.graphics.RectF();

    private static final android.graphics.Path RING_PATH = new android.graphics.Path();
    private static final android.graphics.Path BASE_PATH = new android.graphics.Path();
    private static final android.graphics.PathMeasure MEASURE = new android.graphics.PathMeasure();
    private static final float[] POS = new float[2];
    private static final float[] TAN = new float[2];

    /** msvgram signature: a soft tint and a gradient outline with gentle waves around a glass pill. */
    public static void ring(android.graphics.Canvas canvas, android.graphics.Rect r, float radius) {
        if (r == null || r.isEmpty() || !Ghost.get(KEY_RINGS, true)) {
            return;
        }
        try {
            int color = introColor();
            float dp = org.telegram.messenger.AndroidUtilities.density;
            float rad = Math.min(radius, Math.min(r.width(), r.height()) / 2f);
            float amp = 1.6f * dp;
            RING_RECT.set(r.left + amp, r.top + amp, r.right - amp, r.bottom - amp);
            BASE_PATH.reset();
            BASE_PATH.addRoundRect(RING_RECT, rad, rad, android.graphics.Path.Direction.CW);
            MEASURE.setPath(BASE_PATH, true);
            float length = MEASURE.getLength();
            int waves = Math.max(6, Math.round(length / (30f * dp)));
            int steps = Math.max(40, (int) (length / (3f * dp)));
            RING_PATH.reset();
            for (int i = 0; i <= steps; i++) {
                float d = length * i / steps;
                MEASURE.getPosTan(d, POS, TAN);
                float off = amp * (float) Math.sin(Math.PI * 2 * waves * i / steps);
                float x = POS[0] + TAN[1] * off;
                float y = POS[1] - TAN[0] * off;
                if (i == 0) {
                    RING_PATH.moveTo(x, y);
                } else {
                    RING_PATH.lineTo(x, y);
                }
            }
            RING_PATH.close();
            TINT.setStyle(android.graphics.Paint.Style.FILL);
            TINT.setShader(new android.graphics.LinearGradient(r.left, r.top, r.right, r.bottom,
                    (color & 0x00FFFFFF) | (46 << 24), (color & 0x00FFFFFF) | (10 << 24), android.graphics.Shader.TileMode.CLAMP));
            canvas.drawPath(RING_PATH, TINT);
            TINT.setShader(null);
            RING.setStyle(android.graphics.Paint.Style.STROKE);
            RING.setStrokeWidth(1.5f * dp);
            RING.setShader(new android.graphics.LinearGradient(r.left, r.top, r.right, r.bottom,
                    (color & 0x00FFFFFF) | (220 << 24), (color & 0x00FFFFFF) | (50 << 24), android.graphics.Shader.TileMode.CLAMP));
            canvas.drawPath(RING_PATH, RING);
            RING.setShader(null);
        } catch (Throwable ignore) {
        }
    }

    /** Springy pop of a view (scale from 0.9). */
    public static void pop(android.view.View v) {
        try {
            v.setScaleX(0.9f);
            v.setScaleY(0.9f);
            for (androidx.dynamicanimation.animation.DynamicAnimation.ViewProperty prop : new androidx.dynamicanimation.animation.DynamicAnimation.ViewProperty[]{
                    androidx.dynamicanimation.animation.DynamicAnimation.SCALE_X, androidx.dynamicanimation.animation.DynamicAnimation.SCALE_Y}) {
                androidx.dynamicanimation.animation.SpringAnimation sp = new androidx.dynamicanimation.animation.SpringAnimation(v, prop, 1f);
                sp.getSpring().setStiffness(220f).setDampingRatio(0.45f);
                sp.start();
            }
        } catch (Throwable ignore) {
        }
    }

    /** Springy slide-up of a view (translation only, no alpha, so nothing can get stuck invisible). */
    public static void slideUp(android.view.View v) {
        try {
            v.setTranslationY(org.telegram.messenger.AndroidUtilities.dp(40));
            androidx.dynamicanimation.animation.SpringAnimation sp = new androidx.dynamicanimation.animation.SpringAnimation(
                    v, androidx.dynamicanimation.animation.DynamicAnimation.TRANSLATION_Y, 0f);
            sp.getSpring().setStiffness(200f).setDampingRatio(0.7f);
            sp.start();
        } catch (Throwable ignore) {
        }
    }

    public static final String KEY_RINGS = "fx_rings";

    /** Staggered entrance: every view slides up and fades in with a springy overshoot. */
    public static void stagger(android.view.View... views) {
        try {
            for (int i = 0; i < views.length; i++) {
                final android.view.View v = views[i];
                if (v == null) {
                    continue;
                }
                v.setAlpha(0f);
                v.setTranslationY(org.telegram.messenger.AndroidUtilities.dp(36));
                v.animate().alpha(1f).setStartDelay(120L + i * 90L).setDuration(260).start();
                androidx.dynamicanimation.animation.SpringAnimation sp = new androidx.dynamicanimation.animation.SpringAnimation(
                        v, androidx.dynamicanimation.animation.DynamicAnimation.TRANSLATION_Y, 0f);
                sp.getSpring().setStiffness(180f).setDampingRatio(0.62f);
                final long delay = 120L + i * 90L;
                v.postDelayed(sp::start, delay);
            }
        } catch (Throwable ignore) {
        }
    }
}
