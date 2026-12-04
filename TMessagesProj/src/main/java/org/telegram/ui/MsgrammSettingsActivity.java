package org.telegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

import app.msgramm.mod.AntiDelete;
import app.msgramm.mod.Fx;
import app.msgramm.mod.Ghost;
import app.msgramm.mod.Wavy;

/** msvgram mod settings: a hub of cards (ghost mode, avatars, animations, intro, chats). */
public class MsgrammSettingsActivity extends BaseFragment {

    public static final int MODE_HUB = 0;
    public static final int MODE_GHOST = 1;
    public static final int MODE_AVATARS = 2;
    public static final int MODE_ANIM = 3;
    public static final int MODE_INTRO = 4;
    public static final int MODE_CHATS = 5;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SHADOW = 2;
    private static final int TYPE_CARD = 3;
    private static final int TYPE_CHOICE = 4;

    private static final int CH_SHAPE = 0;
    private static final int CH_COLOR = 1;
    private static final int CH_SPEED = 2;

    private static class Row {
        final int type;
        final String key;
        final String text;
        final int arg;
        final int icon;
        final int group;

        Row(int type, String key, String text, int arg, int icon, int group) {
            this.type = type;
            this.key = key;
            this.text = text;
            this.arg = arg;
            this.icon = icon;
            this.group = group;
        }
    }

    private final int mode;
    private RecyclerListView listView;
    private ListAdapter adapter;
    private final ArrayList<Row> rows = new ArrayList<>();

    public MsgrammSettingsActivity() {
        this(MODE_HUB);
    }

    public MsgrammSettingsActivity(int mode) {
        this.mode = mode;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    private String title() {
        switch (mode) {
            case MODE_GHOST:
                return "Режим призрака";
            case MODE_AVATARS:
                return "Аватарки";
            case MODE_ANIM:
                return "Анимации";
            case MODE_INTRO:
                return "Заставка входа";
            case MODE_CHATS:
                return "Чаты и каналы";
            default:
                return "Настройки мода";
        }
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);

        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(title());
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        fragmentView = new FrameLayout(context);
        FrameLayout frameLayout = (FrameLayout) fragmentView;
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        buildRows();

        listView = new RecyclerListView(context);
        if (mode != MODE_HUB) {
            listView.setSections();
            listView.setSectionsDrawBackground(true);
        }
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false) {
            @Override
            public boolean supportsPredictiveItemAnimations() {
                return false;
            }
        });
        listView.setVerticalScrollBarEnabled(false);
        listView.setLayoutAnimation(null);
        listView.setAdapter(adapter = new ListAdapter());
        DefaultItemAnimator itemAnimator = new DefaultItemAnimator();
        itemAnimator.setDurations(350);
        itemAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        itemAnimator.setDelayAnimations(false);
        itemAnimator.setSupportsChangeAnimations(false);
        listView.setItemAnimator(itemAnimator);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= rows.size()) {
                return;
            }
            Row row = rows.get(position);
            if (row.type == TYPE_CHECK) {
                boolean now = !Ghost.get(row.key, defaultFor(row.key));
                Ghost.set(row.key, now);
                ((TextCheckCell) view).setChecked(now);
            } else if (row.type == TYPE_CARD) {
                presentFragment(new MsgrammSettingsActivity(row.arg));
            } else if (row.type == TYPE_CHOICE) {
                if (row.group == CH_SHAPE) {
                    Wavy.setShape(row.arg);
                } else if (row.group == CH_COLOR) {
                    Ghost.setInt(Fx.KEY_INTRO_COLOR, row.arg);
                } else {
                    Ghost.setInt(Fx.KEY_INTRO_SPEED, row.arg);
                }
                adapter.notifyDataSetChanged();
            }
        });
        return fragmentView;
    }

    private static boolean defaultFor(String key) {
        // master ghost switch is off by default, every other switch is on
        return !Ghost.KEY_ENABLED.equals(key);
    }

    private void header(String text) {
        rows.add(new Row(TYPE_HEADER, null, text, 0, 0, 0));
    }

    private void check(String key, String text) {
        rows.add(new Row(TYPE_CHECK, key, text, 0, 0, 0));
    }

    private void shadow(String text) {
        rows.add(new Row(TYPE_SHADOW, null, text, 0, 0, 0));
    }

    private void card(String title, String subtitle, int icon, int targetMode) {
        rows.add(new Row(TYPE_CARD, subtitle, title, targetMode, icon, 0));
    }

    private void choice(String text, int value, int group) {
        rows.add(new Row(TYPE_CHOICE, null, text, value, 0, group));
    }

    private void buildRows() {
        rows.clear();
        if (mode == MODE_GHOST) {
            header("Режим призрака");
            check(Ghost.KEY_ENABLED, "Включить режим призрака");
            shadow("Собеседники не узнают, что ты читал их сообщения. Ниже выбери, что именно скрывать.");
            header("Что скрывать");
            check(Ghost.KEY_NO_READ, "Не отмечать прочитанным");
            check(Ghost.KEY_NO_TYPING, "Не показывать «печатает»");
            check(Ghost.KEY_NO_ONLINE, "Не показывать «в сети»");
            check(Ghost.KEY_NO_LISTEN, "Не отмечать прослушанные голосовые и кружки");
            check(Ghost.KEY_NO_STORY, "Не показывать просмотр историй");
            shadow(null);
        } else if (mode == MODE_AVATARS) {
            header("Форма аватарок");
            for (int i = 0; i < Wavy.NAMES.length; i++) {
                choice(Wavy.NAMES[i], i, CH_SHAPE);
            }
            shadow("Форма применяется ко всем аватаркам: людей, чатов, каналов и сообществ. Откройте список чатов заново, чтобы увидеть изменение.");
        } else if (mode == MODE_ANIM) {
            header("Анимации");
            check(Fx.KEY_BOUNCE, "Пружинка при нажатии");
            check(Fx.KEY_BLUR, "Размытие при быстрой прокрутке");
            check(Fx.KEY_APPEAR, "Плавное появление чатов при прокрутке");
            check(Fx.KEY_TABPOP, "Желейная анимация нижней панели");
            check(Fx.KEY_RINGS, "Цветные кольца: шапка чата, поле ввода");
            shadow(null);
            header("Поиск");
            check(Fx.KEY_SEARCH_ICON, "Поиск только значком лупы");
            shadow("Изменение поиска применится после повторного входа в список чатов.");
        } else if (mode == MODE_INTRO) {
            header("Цвет круга на экране входа");
            for (int i = 0; i < Fx.COLOR_NAMES.length; i++) {
                choice(Fx.COLOR_NAMES[i], i, CH_COLOR);
            }
            shadow(null);
            header("Скорость волн");
            for (int i = 0; i < Fx.SPEED_NAMES.length; i++) {
                choice(Fx.SPEED_NAMES[i], i, CH_SPEED);
            }
            shadow("Круг с мягкими волнами виден на экране входа, когда ты выходишь из аккаунта или добавляешь новый.");
        } else if (mode == MODE_CHATS) {
            header("Удалённые сообщения");
            check(AntiDelete.KEY_KEEP_DELETED, "Сохранять удалённые собеседником сообщения");
            shadow("Такие сообщения остаются в чате с пометкой «удалено». Пометка видна после повторного открытия чата.");
        } else {
            header("msvgram");
            card("Режим призрака", "Скрыть прочтение, набор текста, онлайн", R.drawable.msg2_secret, MODE_GHOST);
            card("Аватарки", "10 форм для людей, каналов и чатов", R.drawable.msg_palette, MODE_AVATARS);
            card("Анимации", "Пружинки, размытие, нижняя панель, поиск", R.drawable.msg_reactions, MODE_ANIM);
            card("Заставка входа", "Цвет и скорость круга с волнами", R.drawable.msg_theme, MODE_INTRO);
            card("Чаты и каналы", "Удалённые сообщения", R.drawable.msg_discussion, MODE_CHATS);
            shadow("msvgram • Версия Альфа 3.1");
        }
    }

    /** One rounded card of the hub: icon in the chosen avatar shape, title and a short description. */
    private static class CardCell extends View {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF rect = new android.graphics.RectF();
        private String title = "";
        private String subtitle = "";
        private Drawable icon;

        CardCell(Context context) {
            super(context);
            titlePaint.setTypeface(AndroidUtilities.bold());
            titlePaint.setTextSize(AndroidUtilities.dp(16));
            subPaint.setTextSize(AndroidUtilities.dp(13));
            arrow.setStyle(Paint.Style.STROKE);
            arrow.setStrokeWidth(AndroidUtilities.dp(2));
            arrow.setStrokeCap(Paint.Cap.ROUND);
            setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(90)));
        }

        void set(String title, String subtitle, int iconRes) {
            this.title = title;
            this.subtitle = subtitle == null ? "" : subtitle;
            this.icon = getContext().getResources().getDrawable(iconRes).mutate();
            invalidate();
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), AndroidUtilities.dp(90));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            float m = AndroidUtilities.dp(14);
            float top = AndroidUtilities.dp(6);
            float bottom = getHeight() - AndroidUtilities.dp(6);
            rect.set(m, top, w - m, bottom);
            bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            canvas.drawRoundRect(rect, AndroidUtilities.dp(22), AndroidUtilities.dp(22), bg);

            float r = AndroidUtilities.dp(25);
            float cx = m + AndroidUtilities.dp(16) + r;
            float cy = (top + bottom) / 2f;
            iconBg.setColor(Fx.introColor());
            Wavy.circle(canvas, cx, cy, r, iconBg);
            if (icon != null) {
                int s = AndroidUtilities.dp(24);
                icon.setBounds((int) cx - s / 2, (int) cy - s / 2, (int) cx + s / 2, (int) cy + s / 2);
                icon.setColorFilter(0xFFFFFFFF, android.graphics.PorterDuff.Mode.MULTIPLY);
                icon.draw(canvas);
            }

            float tx = cx + r + AndroidUtilities.dp(14);
            float maxW = w - m - AndroidUtilities.dp(40) - tx;
            titlePaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            subPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            CharSequence t = TextUtils.ellipsize(title, new android.text.TextPaint(titlePaint), maxW, TextUtils.TruncateAt.END);
            CharSequence s = TextUtils.ellipsize(subtitle, new android.text.TextPaint(subPaint), maxW, TextUtils.TruncateAt.END);
            canvas.drawText(t, 0, t.length(), tx, cy - AndroidUtilities.dp(3), titlePaint);
            canvas.drawText(s, 0, s.length(), tx, cy + AndroidUtilities.dp(17), subPaint);

            arrow.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            float ax = w - m - AndroidUtilities.dp(22);
            canvas.drawLine(ax, cy - AndroidUtilities.dp(6), ax + AndroidUtilities.dp(6), cy, arrow);
            canvas.drawLine(ax + AndroidUtilities.dp(6), cy, ax, cy + AndroidUtilities.dp(6), arrow);
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_HEADER) {
                view = new HeaderCell(getContext());
            } else if (viewType == TYPE_CHECK) {
                view = new TextCheckCell(getContext());
            } else if (viewType == TYPE_CARD) {
                view = new CardCell(getContext());
            } else if (viewType == TYPE_CHOICE) {
                view = new TextCell(getContext());
            } else {
                view = new TextInfoPrivacyCell(getContext());
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            boolean divider = position + 1 < rows.size() && rows.get(position + 1).type == row.type;
            if (row.type == TYPE_HEADER) {
                ((HeaderCell) holder.itemView).setText(row.text);
            } else if (row.type == TYPE_SHADOW) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                if (TextUtils.isEmpty(row.text)) {
                    cell.setFixedSize(12);
                    cell.setText(null);
                } else {
                    cell.setFixedSize(0);
                    cell.setText(row.text);
                }
            } else if (row.type == TYPE_CARD) {
                ((CardCell) holder.itemView).set(row.text, row.key, row.icon);
            } else if (row.type == TYPE_CHOICE) {
                int current = row.group == CH_SHAPE ? Wavy.getShape()
                        : row.group == CH_COLOR ? Ghost.getInt(Fx.KEY_INTRO_COLOR, 0)
                        : Ghost.getInt(Fx.KEY_INTRO_SPEED, 1);
                ((TextCell) holder.itemView).setTextAndValue(row.text, current == row.arg ? "✓" : "", divider);
            } else {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                cell.setTextAndCheck(row.text, Ghost.get(row.key, defaultFor(row.key)), divider);
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int t = holder.getItemViewType();
            return t == TYPE_CHECK || t == TYPE_CARD || t == TYPE_CHOICE;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }
    }

    @Nullable
    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }
}
