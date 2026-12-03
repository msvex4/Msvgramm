package org.telegram.ui;

import android.content.Context;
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
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

import app.msgramm.mod.Ghost;

/** msvgramm settings: ghost mode, kept deleted messages, look and animations. */
public class MsgrammSettingsActivity extends BaseFragment {

    private RecyclerListView listView;
    private ListAdapter adapter;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SHADOW = 2;

    private static class Row {
        final int type;
        final String key;
        final String text;

        Row(int type, String key, String text) {
            this.type = type;
            this.key = key;
            this.text = text;
        }
    }

    private final ArrayList<Row> rows = new ArrayList<>();

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);

        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle("msvgramm");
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
            if (row.type != TYPE_CHECK) {
                return;
            }
            boolean now = !Ghost.get(row.key, defaultFor(row.key));
            Ghost.set(row.key, now);
            ((TextCheckCell) view).setChecked(now);
        });
        return fragmentView;
    }

    private static boolean defaultFor(String key) {
        // master ghost switch is off by default, every other switch is on
        return !Ghost.KEY_ENABLED.equals(key);
    }

    private void buildRows() {
        rows.clear();
        rows.add(new Row(TYPE_HEADER, null, "Режим призрака"));
        rows.add(new Row(TYPE_CHECK, Ghost.KEY_ENABLED, "Включить режим призрака"));
        rows.add(new Row(TYPE_SHADOW, null, "Собеседники не узнают, что ты читал их сообщения. Ниже выбери, что именно скрывать."));
        rows.add(new Row(TYPE_HEADER, null, "Что скрывать"));
        rows.add(new Row(TYPE_CHECK, Ghost.KEY_NO_READ, "Не отмечать прочитанным"));
        rows.add(new Row(TYPE_CHECK, Ghost.KEY_NO_TYPING, "Не показывать «печатает»"));
        rows.add(new Row(TYPE_CHECK, Ghost.KEY_NO_ONLINE, "Не показывать «в сети»"));
        rows.add(new Row(TYPE_CHECK, Ghost.KEY_NO_LISTEN, "Не отмечать прослушанные голосовые и кружки"));
        rows.add(new Row(TYPE_CHECK, Ghost.KEY_NO_STORY, "Не показывать просмотр историй"));
        rows.add(new Row(TYPE_SHADOW, null, null));
        rows.add(new Row(TYPE_HEADER, null, "Удалённые сообщения"));
        rows.add(new Row(TYPE_CHECK, app.msgramm.mod.AntiDelete.KEY_KEEP_DELETED, "Сохранять удалённые собеседником сообщения"));
        rows.add(new Row(TYPE_SHADOW, null, "Такие сообщения остаются в чате с пометкой «удалено». Пометка видна после повторного открытия чата."));
        rows.add(new Row(TYPE_HEADER, null, "Вид и анимации"));
        rows.add(new Row(TYPE_CHECK, app.msgramm.mod.Wavy.KEY_WAVY, "Волнистые аватарки"));
        rows.add(new Row(TYPE_CHECK, app.msgramm.mod.Fx.KEY_BOUNCE, "Пружинка при нажатии"));
        rows.add(new Row(TYPE_CHECK, app.msgramm.mod.Fx.KEY_BLUR, "Размытие при быстрой прокрутке"));
        rows.add(new Row(TYPE_CHECK, app.msgramm.mod.Fx.KEY_APPEAR, "Плавное появление чатов при прокрутке"));
        rows.add(new Row(TYPE_SHADOW, null, "Изменения вида применяются, когда экран перерисуется (откройте чат заново)."));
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
            return holder.getItemViewType() == TYPE_CHECK;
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
