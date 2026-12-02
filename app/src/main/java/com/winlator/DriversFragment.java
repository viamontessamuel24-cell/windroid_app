package com.winlator;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Drivers y redistribuibles: descarga Visual C++ oficial de Microsoft y acceso a la actualización de componentes. */
public class DriversFragment extends Fragment {
    /** Enlaces oficiales de Microsoft (documentación de Visual C++ y sus descargas). */
    private static final String[][] REDISTS = {
        {"Visual C++ 2008 (x64)", "https://download.microsoft.com/download/2/d/6/2d61c766-107b-409d-8fba-c39e61ca08e8/vcredist_x64.exe", "vc2008_x64.exe"},
        {"Visual C++ 2010 (x64)", "https://download.microsoft.com/download/1/6/5/165255E7-1014-4D0A-B094-B6A430A6BFFC/vcredist_x64.exe", "vc2010_x64.exe"},
        {"Visual C++ 2012 (x64)", "https://download.microsoft.com/download/1/6/B/16B06F60-3B20-4FF2-B699-5E9B7962F9AE/VSU_4/vcredist_x64.exe", "vc2012_x64.exe"},
        {"Visual C++ 2015-2022 (x64)", "https://aka.ms/vc14/vc_redist.x64.exe", "vc2015_2022_x64.exe"},
        {"Visual C++ 2015-2022 (x86)", "https://aka.ms/vc14/vc_redist.x86.exe", "vc2015_2022_x86.exe"},
    };
    private final Handler ui = new Handler(Looper.getMainLooper());

    public static File redistDir(Context context) {
        File dir = new File(context.getExternalFilesDir(null), "redist");
        dir.mkdirs();
        return dir;
    }

    private int dp(float v) {
        return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        final MainActivity activity = (MainActivity)getActivity();
        ScrollView scroll = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        scroll.addView(root);

        TextView title = new TextView(activity);
        title.setText(R.string.drivers_title);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTextColor(0xFFF5F3FF);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(activity);
        sub.setText(R.string.drivers_sub);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sub.setTextColor(0xFFA394C7);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        Button update = styledButton(activity, R.string.update_components, 0xFFA855F7);
        update.setOnClickListener((v) -> activity.showFragment(new SettingsFragment()));
        root.addView(update, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView section = new TextView(activity);
        section.setText(R.string.redist_section);
        section.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        section.setTextColor(0xFFC084FC);
        section.setPadding(0, dp(20), 0, dp(8));
        root.addView(section);

        for (final String[] item : REDISTS) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setBackgroundResource(R.drawable.windroid_panel_bg);

            TextView name = new TextView(activity);
            name.setText(item[0]);
            name.setTextColor(0xFFF5F3FF);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final File target = new File(redistDir(activity), item[2]);
            final Button button = styledButton(activity, target.exists() ? R.string.installed : R.string.download, 0xFF22D3EE);
            button.setOnClickListener((v) -> download(activity, item[1], target, button));
            row.addView(button, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(8);
            root.addView(row, params);
        }
        return scroll;
    }

    private Button styledButton(Context context, int textRes, int color) {
        Button button = new Button(context);
        button.setText(textRes);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundColor(color & 0x66FFFFFF | 0xFF000000 & color);
        return button;
    }

    private void download(final Context context, final String url, final File target, final Button button) {
        button.setEnabled(false);
        button.setText(R.string.downloading);
        new Thread(() -> {
            boolean ok = false;
            try {
                HttpURLConnection connection = (HttpURLConnection)new URL(url).openConnection();
                connection.setInstanceFollowRedirects(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(60000);
                try (InputStream in = connection.getInputStream(); FileOutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[1 << 16];
                    int read;
                    while ((read = in.read(buffer)) > 0) out.write(buffer, 0, read);
                    ok = true;
                }
                catch (Exception e) {
                    target.delete();
                }
            }
            catch (Exception e) {
                target.delete();
            }
            final boolean success = ok;
            ui.post(() -> {
                button.setEnabled(!success);
                button.setText(success ? R.string.installed : R.string.download_failed);
            });
        }).start();
    }
}
