package com.winlator.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Build;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;
import com.winlator.XServerDisplayActivity;
import com.winlator.core.AppUtils;
import com.winlator.core.UnitUtils;
import com.winlator.winhandler.TaskManagerDialog;
import com.winlator.xserver.Property;
import com.winlator.xserver.Window;
import com.winlator.xserver.WindowManager;
import com.winlator.xserver.XLock;
import com.winlator.xserver.XServer;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** Barra de tareas nativa estilo Windows 11 (modo tablet): inicio siempre al centro, ventanas, teclado, tareas y reloj. */
public class WindroidTaskbar extends FrameLayout implements WindowManager.OnWindowModificationListener {
    private static final int BAR_HEIGHT_DP = 34;
    private static final int WINE_TASKBAR_PX = 26;
    private XServerDisplayActivity activity;
    private LinearLayout windowsLayout;
    private TextView clockView;
    private boolean refreshPending = false;
    private boolean autoHide = false;
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("HH:mm\ndd/MM/yyyy", Locale.getDefault());
    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            postDelayed(this, 15000);
        }
    };
    private final Runnable hideRunnable = this::hideBar;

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

    private ImageView createToolButton(Context context, int iconResId, View.OnClickListener listener) {
        ImageView button = new ImageView(context);
        button.setImageResource(iconResId);
        button.setColorFilter(0xFFE9D5FF, PorterDuff.Mode.SRC_IN);
        button.setPadding(dp(6), dp(6), dp(6), dp(6));
        button.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);
        button.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            keepVisible();
            listener.onClick(v);
        });
        return button;
    }

    private void init(Context context) {
        setBackgroundResource(R.drawable.windroid_taskbar_bg);
        setClickable(true);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        // Mitad izquierda vacía + inicio + mitad derecha, con el mismo peso: el botón de inicio queda siempre en el centro exacto
        row.addView(new View(context), new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        ImageView startButton = new ImageView(context);
        startButton.setImageResource(R.drawable.windroid_icon_fg);
        startButton.setScaleType(ImageView.ScaleType.FIT_CENTER);
        startButton.setBackgroundResource(R.drawable.windroid_taskbar_item_bg);
        startButton.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            if (activity != null) activity.toggleStartMenu();
        });
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(dp(42), dp(28));
        startParams.leftMargin = dp(4);
        startParams.rightMargin = dp(4);
        row.addView(startButton, startParams);

        LinearLayout right = new LinearLayout(context);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(right, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        HorizontalScrollView scrollView = new HorizontalScrollView(context);
        scrollView.setHorizontalScrollBarEnabled(false);
        windowsLayout = new LinearLayout(context);
        windowsLayout.setOrientation(LinearLayout.HORIZONTAL);
        windowsLayout.setGravity(Gravity.CENTER_VERTICAL);
        scrollView.addView(windowsLayout, new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        right.addView(scrollView, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        right.addView(createToolButton(context, R.drawable.icon_keyboard, (v) -> {
            if (activity != null) AppUtils.showKeyboard(activity);
        }), new LinearLayout.LayoutParams(dp(28), dp(28)));
        right.addView(createToolButton(context, R.drawable.icon_task_manager, (v) -> {
            if (activity != null) (new TaskManagerDialog(activity)).show();
        }), new LinearLayout.LayoutParams(dp(28), dp(28)));

        clockView = new TextView(context);
        clockView.setTextColor(Color.WHITE);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        clockView.setGravity(Gravity.CENTER);
        clockView.setPadding(dp(10), 0, dp(10), 0);
        right.addView(clockView, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        View showDesktop = new View(context);
        showDesktop.setBackgroundColor(0x33FFFFFF);
        showDesktop.setOnClickListener((v) -> {
            com.winlator.SoundFx.tap();
            keepVisible();
            if (activity != null) activity.getWinHandler().showDesktop();
        });
        right.addView(showDesktop, new LinearLayout.LayoutParams(dp(8), LayoutParams.MATCH_PARENT));
    }

    public void attach(XServerDisplayActivity activity, boolean autoHide) {
        this.activity = activity;
        this.autoHide = autoHide;
        setVisibility(VISIBLE);

        activity.getXServer().windowManager.addOnWindowModificationListener(this);
        removeCallbacks(clockTick);
        clockTick.run();
        scheduleRefresh();

        post(() -> applyInset(!autoHide));

        if (autoHide) {
            setTranslationY(dp(BAR_HEIGHT_DP));
            View decorView = activity.getWindow().getDecorView();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                decorView.setOnApplyWindowInsetsListener((v, insets) -> {
                    if (insets.isVisible(WindowInsets.Type.statusBars())) showTemporarily();
                    return v.onApplyWindowInsets(insets);
                });
            }
            else {
                decorView.setOnSystemUiVisibilityChangeListener((visibility) -> {
                    if ((visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) showTemporarily();
                });
            }
        }
    }

    public boolean isBarHidden() {
        return autoHide && getTranslationY() > dp(BAR_HEIGHT_DP) / 2f;
    }

    private void applyInset(boolean barVisible) {
        if (activity == null) return;
        int barPx = dp(BAR_HEIGHT_DP);
        int inset = 0;
        if (barVisible) {
            if (autoHide) inset = barPx;
            else {
                // En modo escritorio la barra cubre justo la barra original de Wine, que queda oculta debajo
                int viewHeight = activity.getContentHeight();
                int screenHeight = activity.getXServer().screenInfo.height;
                if (viewHeight > 0 && screenHeight > 0) {
                    float fraction = WINE_TASKBAR_PX / (float)screenHeight;
                    inset = Math.max(0, Math.round((barPx - fraction * viewHeight) / (1f - fraction)));
                }
            }
        }
        activity.setContentBottomInset(inset);
    }

    public void showTemporarily() {
        if (!autoHide) return;
        if (isBarHidden()) applyInset(true);
        animate().translationY(0).setDuration(160).start();
        keepVisible();
    }

    public void keepVisible() {
        removeCallbacks(hideRunnable);
        if (autoHide) postDelayed(hideRunnable, 4000);
    }

    private void hideBar() {
        if (activity != null && activity.isStartMenuOpen()) {
            postDelayed(hideRunnable, 2000);
            return;
        }
        animate().translationY(dp(BAR_HEIGHT_DP)).setDuration(160).start();
        applyInset(false);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(clockTick);
        removeCallbacks(hideRunnable);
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

            // Solo la ventana activa se muestra grande (icono + título); las demás, minimizadas, solo con icono
            boolean active = isFocused(focused, window);

            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(active ? 10 : 8), 0, dp(active ? 10 : 8), 0);
            item.setBackgroundResource(active ? R.drawable.windroid_taskbar_item_active : R.drawable.windroid_taskbar_item_bg);
            item.setOnClickListener((v) -> {
                com.winlator.SoundFx.tap();
                keepVisible();
                activity.getWinHandler().bringToFront(window.getClassName(), window.getHandle());
            });

            ImageView iconView = new ImageView(context);
            iconView.setImageResource(R.drawable.taskmgr_process);
            if (icon != null) iconView.setImageBitmap(icon);
            item.addView(iconView, new LinearLayout.LayoutParams(dp(16), dp(16)));

            if (active) {
                TextView titleView = new TextView(context);
                titleView.setText(title);
                titleView.setTextColor(Color.WHITE);
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                titleView.setSingleLine(true);
                titleView.setEllipsize(TextUtils.TruncateAt.END);
                titleView.setMaxWidth(dp(110));
                LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                titleParams.leftMargin = dp(6);
                item.addView(titleView, titleParams);
            }

            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(28));
            itemParams.rightMargin = dp(4);
            windowsLayout.addView(item, itemParams);
        }
    }
}
