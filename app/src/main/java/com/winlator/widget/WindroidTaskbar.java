package com.winlator.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;
import com.winlator.XServerDisplayActivity;
import com.winlator.core.UnitUtils;
import com.winlator.xserver.Property;
import com.winlator.xserver.Window;
import com.winlator.xserver.WindowManager;
import com.winlator.xserver.XLock;
import com.winlator.xserver.XServer;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** Barra de tareas nativa estilo Windows 11: inicio, ventanas abiertas, reloj y "mostrar escritorio". */
public class WindroidTaskbar extends FrameLayout implements WindowManager.OnWindowModificationListener {
    private XServerDisplayActivity activity;
    private LinearLayout windowsLayout;
    private TextView clockView;
    private boolean refreshPending = false;
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("HH:mm\ndd/MM/yyyy", Locale.getDefault());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            postDelayed(this, 15000);
        }
    };

    public WindroidTaskbar(Context context) {
        super(context);
        init(context);
    }

    public WindroidTaskbar(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public WindroidTaskbar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private static int dp(float value) {
        return (int)UnitUtils.dpToPx(value);
    }

    private void init(Context context) {
        setBackgroundResource(R.drawable.windroid_taskbar_bg);
        setClickable(true);

        LinearLayout center = new LinearLayout(context);
        center.setOrientation(LinearLayout.HORIZONTAL);
        center.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams centerParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.CENTER);
        centerParams.leftMargin = dp(130);
        centerParams.rightMargin = dp(130);
        addView(center, centerParams);

        ImageView startButton = new ImageView(context);
        startButton.setImageResource(R.drawable.windroid_icon_fg);
        startButton.setScaleType(ImageView.ScaleType.FIT_CENTER);
        startButton.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);
        startButton.setOnClickListener((v) -> {
            if (activity != null) activity.openMenuDrawer();
        });
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(dp(48), dp(36));
        startParams.rightMargin = dp(6);
        center.addView(startButton, startParams);

        HorizontalScrollView scrollView = new HorizontalScrollView(context);
        scrollView.setHorizontalScrollBarEnabled(false);
        windowsLayout = new LinearLayout(context);
        windowsLayout.setOrientation(LinearLayout.HORIZONTAL);
        windowsLayout.setGravity(Gravity.CENTER_VERTICAL);
        scrollView.addView(windowsLayout, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        center.addView(scrollView, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));

        LinearLayout right = new LinearLayout(context);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        clockView = new TextView(context);
        clockView.setTextColor(Color.WHITE);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        clockView.setGravity(Gravity.CENTER);
        clockView.setPadding(dp(12), 0, dp(12), 0);
        right.addView(clockView, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        View showDesktop = new View(context);
        showDesktop.setBackgroundColor(0x33FFFFFF);
        showDesktop.setOnClickListener((v) -> {
            if (activity != null) activity.getWinHandler().showDesktop();
        });
        right.addView(showDesktop, new LinearLayout.LayoutParams(dp(8), LayoutParams.MATCH_PARENT));
        addView(right, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.END));
    }

    public void attach(XServerDisplayActivity activity, boolean enabled) {
        this.activity = activity;
        if (!enabled) {
            setVisibility(GONE);
            return;
        }

        setVisibility(VISIBLE);
        activity.getXServer().windowManager.addOnWindowModificationListener(this);
        removeCallbacks(clockTick);
        clockTick.run();
        scheduleRefresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(clockTick);
        if (activity != null && activity.getXServer() != null) {
            activity.getXServer().windowManager.removeOnWindowModificationListener(this);
        }
    }

    private void updateClock() {
        clockView.setText(clockFormat.format(new Date()));
    }

    private void scheduleRefresh() {
        if (refreshPending) return;
        refreshPending = true;
        postDelayed(() -> {
            refreshPending = false;
            refreshWindows();
        }, 200);
    }

    @Override
    public void onMapWindow(Window window) {
        scheduleRefresh();
    }

    @Override
    public void onUnmapWindow(Window window) {
        scheduleRefresh();
    }

    @Override
    public void onChangeWindowZOrder(Window window) {
        scheduleRefresh();
    }

    @Override
    public void onModifyWindowProperty(Window window, Property property) {
        scheduleRefresh();
    }

    private void collectWindows(XServer xServer, Window window, ArrayList<Window> result) {
        if (!window.isRenderable()) return;

        if ((window != xServer.windowManager.rootWindow && !window.isDesktopWindow() && !window.getName().isEmpty()) || window.isSurface()) {
            result.add(window);
        }

        for (Window child : window.getChildren()) {
            collectWindows(xServer, child, result);
        }
    }

    private boolean isFocused(Window focused, Window window) {
        for (Window current = focused; current != null; current = current.getParent()) {
            if (current == window) return true;
        }
        return false;
    }

    private void refreshWindows() {
        if (activity == null) return;
        final XServer xServer = activity.getXServer();
        if (xServer == null) return;

        ArrayList<Window> windows = new ArrayList<>();
        Window focused;
        try (XLock lock = xServer.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.DRAWABLE_MANAGER)) {
            collectWindows(xServer, xServer.windowManager.rootWindow, windows);
            focused = xServer.windowManager.getFocusedWindow();
        }

        windowsLayout.removeAllViews();
        Context context = getContext();
        for (final Window window : windows) {
            Window parent = window.getParent();
            String title = window.getName();
            if (title.isEmpty() && parent != null) title = parent.getName();

            Bitmap icon = xServer.pixmapManager.getWindowIcon(window);
            if (icon == null && parent != null) icon = xServer.pixmapManager.getWindowIcon(parent);

            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(10), 0, dp(10), 0);
            item.setBackgroundResource(isFocused(focused, window) ? R.drawable.windroid_taskbar_item_active : R.drawable.windroid_taskbar_item_bg);
            item.setOnClickListener((v) -> activity.getWinHandler().bringToFront(window.getClassName(), window.getHandle()));

            ImageView iconView = new ImageView(context);
            iconView.setImageResource(R.drawable.taskmgr_process);
            if (icon != null) iconView.setImageBitmap(icon);
            item.addView(iconView, new LinearLayout.LayoutParams(dp(20), dp(20)));

            TextView titleView = new TextView(context);
            titleView.setText(title);
            titleView.setTextColor(Color.WHITE);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            titleView.setSingleLine(true);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            titleView.setMaxWidth(dp(110));
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            titleParams.leftMargin = dp(8);
            item.addView(titleView, titleParams);

            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(36));
            itemParams.rightMargin = dp(4);
            windowsLayout.addView(item, itemParams);
        }
    }
}
