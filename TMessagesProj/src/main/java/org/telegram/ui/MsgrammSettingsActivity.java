package org.telegram.ui;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.widget.Toast;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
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
import app.msgramm.mod.Plugins;
import app.msgramm.mod.Wavy;

/** msvgram mod settings: a hub with sections (ghost mode, look, plugins). */
public class MsgrammSettingsActivity extends BaseFragment {

    public static final int MODE_HUB = 0;
    public static final int MODE_GHOST = 1;
    public static final int MODE_LOOK = 2;
    public static final int MODE_PLUGINS = 3;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SHADOW = 2;
    private static final int TYPE_BUTTON = 3;
    private static final int TYPE_CHOICE = 4;
    private static final int TYPE_PLUGIN = 5;
    private static final int TYPE_ADD = 6;
    private ArrayList<Plugins.Item> pluginItems = new ArrayList<>();

    private static class Row {
        final int type;
        final String key;
        final String text;
        final int arg;
        final int icon;

        Row(int type, String key, String text, int arg, int icon) {
            this.type = type;
            this.key = key;
            this.text = text;
            this.arg = arg;
            this.icon = icon;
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
            case MODE_LOOK:
                return "Внешний вид";
            case MODE_PLUGINS:
                return "Плагины";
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

        buildRows();

        listView = new RecyclerListView(context);
        listView.setSections();
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false) {
            @Override
            public boolean supportsPredictiveItemAnimations() {
                return false;
            }
        });
        listView.setVerticalScrollBarEnabled(false);
        listView.setSectionsDrawBackground(true);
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
            } else if (row.type == TYPE_BUTTON) {
                presentFragment(new MsgrammSettingsActivity(row.arg));
            } else if (row.type == TYPE_CHOICE) {
                Wavy.setShape(row.arg);
                adapter.notifyDataSetChanged();
            } else if (row.type == TYPE_ADD) {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(Intent.createChooser(intent, "Выбери файл плагина (.js)"), 7701);
            } else if (row.type == TYPE_PLUGIN) {
                Plugins.Item it = pluginItems.get(row.arg);
                if (it.enabled) {
                    Plugins.setEnabled(it, false);
                    Toast.makeText(getContext(), it.name() + ": выключен (применится после перезапуска)", Toast.LENGTH_SHORT).show();
                } else {
                    Plugins.setEnabled(it, true);
                    String err = Plugins.run(it);
                    Toast.makeText(getContext(), err == null ? it.name() + ": включён" : "Ошибка: " + err, Toast.LENGTH_LONG).show();
                }
                adapter.notifyDataSetChanged();
            }
        });
        listView.setOnItemLongClickListener((view, position) -> {
            if (position >= 0 && position < rows.size() && rows.get(position).type == TYPE_PLUGIN) {
                Plugins.delete(pluginItems.get(rows.get(position).arg));
                buildRows();
                adapter.notifyDataSetChanged();
                return true;
            }
            return false;
        });
        return fragmentView;
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == 7701 && resultCode == android.app.Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String name = null;
            try (Cursor c = getContext().getContentResolver().query(uri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        name = c.getString(idx);
                    }
                }
            } catch (Throwable ignore) {
            }
            String saved = Plugins.install(uri, name);
            Toast.makeText(getContext(), saved != null ? "Установлен: " + saved : "Не удалось установить файл", Toast.LENGTH_LONG).show();
            buildRows();
            adapter.notifyDataSetChanged();
        }
    }

    private static boolean defaultFor(String key) {
        // master ghost switch is off by default, every other switch is on
        return !Ghost.KEY_ENABLED.equals(key);
    }

    private void header(String text) {
        rows.add(new Row(TYPE_HEADER, null, text, 0, 0));
    }

    private void check(String key, String text) {
        rows.add(new Row(TYPE_CHECK, key, text, 0, 0));
    }

    private void shadow(String text) {
        rows.add(new Row(TYPE_SHADOW, null, text, 0, 0));
    }

    private void button(String text, int icon, int targetMode) {
        rows.add(new Row(TYPE_BUTTON, null, text, targetMode, icon));
    }

    private void choice(String text, int shape) {
        rows.add(new Row(TYPE_CHOICE, null, text, shape, 0));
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
            header("Удалённые сообщения");
            check(AntiDelete.KEY_KEEP_DELETED, "Сохранять удалённые собеседником сообщения");
            shadow("Такие сообщения остаются в чате с пометкой «удалено». Пометка видна после повторного открытия чата.");
        } else if (mode == MODE_LOOK) {
            header("Форма аватарок");
            for (int i = 0; i < Wavy.NAMES.length; i++) {
                choice(Wavy.NAMES[i], i);
            }
            shadow("Форма применяется ко всем аватаркам: людей, чатов, каналов и сообществ. Откройте список чатов заново, чтобы увидеть изменение.");
            header("Анимации");
            check(Fx.KEY_BOUNCE, "Пружинка при нажатии");
            check(Fx.KEY_BLUR, "Размытие при быстрой прокрутке");
            check(Fx.KEY_APPEAR, "Плавное появление чатов при прокрутке");
            check(Fx.KEY_SEARCH_ICON, "Поиск только значком лупы (перезайди в список чатов)");
            shadow(null);
        } else if (mode == MODE_PLUGINS) {
            header("Плагины");
            rows.add(new Row(TYPE_ADD, null, "Установить плагин с телефона (.js)", 0, 0));
            pluginItems = Plugins.list();
            for (int i = 0; i < pluginItems.size(); i++) {
                rows.add(new Row(TYPE_PLUGIN, null, pluginItems.get(i).name(), i, 0));
            }
            shadow("Плагин это файл .js. В нём доступен объект msv: msv.toast(\"текст\"), msv.log(\"текст\"), и функция onStart() вызывается при запуске. Нажми на плагин, чтобы включить или выключить. Плагины exteraGram (Python) пока не поддерживаются. Удалить плагин: долгое нажатие.");
        } else {
            header("msvgram");
            button("Режим призрака", R.drawable.msg2_secret, MODE_GHOST);
            button("Внешний вид и форма аватарок", R.drawable.msg_palette, MODE_LOOK);
            button("Плагины", R.drawable.msg_bots, MODE_PLUGINS);
            shadow(null);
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
            } else if (viewType == TYPE_BUTTON || viewType == TYPE_CHOICE || viewType == TYPE_PLUGIN || viewType == TYPE_ADD) {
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
            } else if (row.type == TYPE_BUTTON) {
                ((TextCell) holder.itemView).setTextAndIcon(row.text, row.icon, divider);
            } else if (row.type == TYPE_ADD) {
                ((TextCell) holder.itemView).setTextAndIcon(row.text, R.drawable.msg_add, divider);
            } else if (row.type == TYPE_PLUGIN) {
                ((TextCell) holder.itemView).setTextAndValue(row.text, pluginItems.get(row.arg).enabled ? "вкл" : "выкл", divider);
            } else if (row.type == TYPE_CHOICE) {
                ((TextCell) holder.itemView).setTextAndValue(row.text, Wavy.getShape() == row.arg ? "✓" : "", divider);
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
            return t == TYPE_CHECK || t == TYPE_BUTTON || t == TYPE_CHOICE || t == TYPE_PLUGIN || t == TYPE_ADD;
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
