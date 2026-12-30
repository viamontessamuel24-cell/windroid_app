package com.winlator.widget;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;
import com.winlator.XServerDisplayActivity;
import com.winlator.core.UnitUtils;

/** Menú de inicio estilo Windows 11: sale desde el centro, con accesos anclados, perfil (ajustes del contenedor) y apagado. */
public class WindroidStartMenu extends FrameLayout {
    private static final int[] COLORS = {0xFF22D3EE, 0xFFF472B6, 0xFFFBBF24, 0xFF4ADE80, 0xFFC084FC, 0xFFFB923C};
    private XServerDisplayActivity activity;
    private LinearLayout panel;
    private boolean open = false;

    public WindroidStartMenu(Context context) {
        super(context);
        init(context);
    }

    public WindroidStartMenu(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public WindroidStartMenu(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private static int dp(float value) {
        return (int)UnitUtils.dpToPx(value);
    }

    private void init(Context context) {
        setVisibility(GONE);
        setClickable(true);
        setOnClickListener((v) -> close());

        panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundResource(R.drawable.windroid_start_bg);
        panel.setClickable(true);
        panel.setPadding(dp(10), dp(8), dp(10), dp(8));
        addView(panel, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    }

    public void attach(XServerDisplayActivity activity) {
        this.activity = activity;
    }

    public boolean isOpen() {
        return open;
    }

    private View createCell(final MenuItem item, int color) {
        Context context = getContext();
        LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(3), dp(5), dp(3), dp(4));
        cell.setMinimumWidth(dp(60));
        cell.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);

        ImageView icon = new ImageView(context);
        if (item.getIcon() != null) icon.setImageDrawable(item.getIcon().getConstantState() != null ? item.getIcon().getConstantState().newDrawable().mutate() : item.getIcon());
        icon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        cell.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));

        TextView label = new TextView(context);
        label.setText(item.getTitle());
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setMaxWidth(dp(60));
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = dp(4);
        cell.addView(label, labelParams);

        cell.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            close();
            activity.onNavigationItemSelected(item);
        });
        return cell;
    }

    private View createActionCell(String glyph, String label, final Runnable action, int color) {
        Context context = getContext();
        LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(3), dp(4), dp(3), dp(3));
        cell.setMinimumWidth(dp(60));
        cell.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);
        TextView icon = new TextView(context);
        icon.setText(glyph);
        icon.setTextColor(color);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        icon.setGravity(Gravity.CENTER);
        cell.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextColor(Color.WHITE);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(2);
        text.setMaxWidth(dp(60));
        cell.addView(text, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        cell.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            close();
            action.run();
        });
        return cell;
    }

    private View createToolCell(String glyph, String label, final String command, int color) {
        Context context = getContext();
        LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(dp(3), dp(4), dp(3), dp(3));
        cell.setMinimumWidth(dp(60));
        cell.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);

        TextView icon = new TextView(context);
        icon.setText(glyph);
        icon.setTextColor(color);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        icon.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        icon.setGravity(Gravity.CENTER);
        cell.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));

        TextView text = new TextView(context);
        text.setText(label);
        text.setTextColor(Color.WHITE);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(2);
        text.setMaxWidth(dp(60));
        cell.addView(text, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        cell.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            close();
            activity.getWinHandler().exec(command);
        });
        return cell;
    }

    private void build() {
        Context context = getContext();
        panel.removeAllViews();

        TextView title = new TextView(context);
        title.setText(R.string.start_pinned);
        title.setTextColor(0xFFC4B5FD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        title.setPadding(dp(6), 0, 0, dp(6));
        panel.addView(title);

        int screenDp = (int)(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(screenDp >= 560 ? 8 : 5);

        Menu menu = activity.getStartMenuItems();
        MenuItem exitItem = null;
        int index = 0;
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (!item.isVisible()) continue;
            if (item.getItemId() == R.id.menu_item_exit) {
                exitItem = item;
                continue;
            }
            grid.addView(createCell(item, COLORS[index++ % COLORS.length]));
        }
        panel.addView(grid);

        TextView toolsTitle = new TextView(context);
        toolsTitle.setText(R.string.start_tools);
        toolsTitle.setTextColor(0xFFC4B5FD);
        toolsTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        toolsTitle.setPadding(dp(6), dp(8), 0, dp(4));
        panel.addView(toolsTitle);

        GridLayout tools = new GridLayout(context);
        tools.setColumnCount(screenDp >= 560 ? 8 : 5);
        tools.addView(createToolCell(">_", getContext().getString(R.string.tool_cmd), "wineconsole cmd", COLORS[0]));
        tools.addView(createToolCell("RG", getContext().getString(R.string.tool_regedit), "regedit", COLORS[1]));
        tools.addView(createToolCell("⚙", getContext().getString(R.string.tool_winecfg), "winecfg", COLORS[2]));
        tools.addView(createToolCell("☰", getContext().getString(R.string.tool_control), "control", COLORS[3]));
        tools.addView(createToolCell("▤", getContext().getString(R.string.tool_files), "wfm", COLORS[4]));
        tools.addView(createActionCell("⤓", getContext().getString(R.string.tool_redist), () -> activity.installRedists(), COLORS[3]));
        tools.addView(createActionCell("▶", getContext().getString(R.string.tool_run), () -> activity.showRunDialog(), COLORS[1]));
        panel.addView(tools);

        View divider = new View(context);
        divider.setBackgroundColor(0x33FFFFFF);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(1));
        dividerParams.topMargin = dp(8);
        dividerParams.bottomMargin = dp(8);
        panel.addView(divider, dividerParams);

        LinearLayout bottom = new LinearLayout(context);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout profile = new LinearLayout(context);
        profile.setOrientation(LinearLayout.HORIZONTAL);
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setPadding(dp(8), dp(4), dp(14), dp(4));
        profile.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);
        ImageView avatar = new ImageView(context);
        avatar.setImageResource(R.drawable.windroid_profile);
        profile.addView(avatar, new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView name = new TextView(context);
        name.setText(activity.getContainerName());
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        name.setSingleLine(true);
        name.setMaxWidth(dp(160));
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        nameParams.leftMargin = dp(8);
        profile.addView(name, nameParams);
        profile.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            close();
            activity.openContainerSettings();
        });
        bottom.addView(profile, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        final MenuItem finalExitItem = exitItem;
        if (finalExitItem != null) {
            ImageView power = new ImageView(context);
            if (finalExitItem.getIcon() != null) power.setImageDrawable(finalExitItem.getIcon().getConstantState() != null ? finalExitItem.getIcon().getConstantState().newDrawable().mutate() : finalExitItem.getIcon());
            power.setColorFilter(0xFFF87171, PorterDuff.Mode.SRC_IN);
            power.setPadding(dp(8), dp(8), dp(8), dp(8));
            power.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);
            power.setOnClickListener((v) -> {
                com.winlator.SoundFx.tap();
                close();
                activity.onNavigationItemSelected(finalExitItem);
            });
            bottom.addView(power, new LinearLayout.LayoutParams(dp(40), dp(40)));
        }
        panel.addView(bottom);
    }

    public void toggle() {
        if (open) close();
        else open();
    }

    public void open() {
        if (open || activity == null) return;
        build();
        open = true;
        setVisibility(VISIBLE);
        panel.setAlpha(0f);
        panel.setTranslationY(dp(24));
        panel.animate().alpha(1f).translationY(0).setDuration(160).start();
    }

    public void close() {
        if (!open) return;
        open = false;
        panel.animate().alpha(0f).translationY(dp(24)).setDuration(120).withEndAction(() -> {
            if (!open) setVisibility(GONE);
        }).start();
    }
}
