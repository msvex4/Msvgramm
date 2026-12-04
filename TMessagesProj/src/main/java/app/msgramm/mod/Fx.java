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
}
