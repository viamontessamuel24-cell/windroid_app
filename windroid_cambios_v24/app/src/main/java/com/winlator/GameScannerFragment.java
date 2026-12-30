package com.winlator;

import android.content.Context;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.container.GameScanner;

import java.util.ArrayList;

/** Busca juegos y programas ya instalados que todavía no tienen acceso directo, y los crea de un tirón. */
public class GameScannerFragment extends Fragment {
    private int dp(float v) {
        return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        final MainActivity activity = (MainActivity)getActivity();
        activity.getSupportActionBar().setTitle(R.string.scan_games_title);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        scroll.addView(root);

        TextView sub = new TextView(activity);
        sub.setText(R.string.scan_games_sub);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sub.setTextColor(0xFFA394C7);
        sub.setPadding(0, 0, 0, dp(16));
        root.addView(sub);

        ArrayList<Container> containers = new ContainerManager(activity).getContainers();
        if (containers.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(R.string.scan_games_no_container);
            empty.setTextColor(0xFFA394C7);
            root.addView(empty);
            return scroll;
        }
        final Container activeContainer = containers.get(0);

        final ArrayList<GameScanner.Found> results = GameScanner.scanMissing(activeContainer);
        if (results.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(R.string.scan_games_none_found);
            empty.setTextColor(0xFFA394C7);
            root.addView(empty);
            return scroll;
        }

        final ArrayList<CheckBox> checks = new ArrayList<>();
        for (final GameScanner.Found found : results) {
            CheckBox check = new CheckBox(activity);
            check.setText(found.name);
            check.setChecked(true);
            check.setTextColor(0xFFF5F3FF);
            check.setPadding(dp(4), dp(8), dp(4), dp(8));
            checks.add(check);
            root.addView(check);
        }

        Button add = new Button(activity);
        add.setText(getString(R.string.scan_games_add, results.size()));
        add.setAllCaps(false);
        add.setTextColor(0xFFFFFFFF);
        add.setBackgroundColor(0xFFA855F7);
        add.setOnClickListener((v) -> {
            SoundFx.tap();
            int created = 0;
            for (int i = 0; i < results.size(); i++) {
                if (checks.get(i).isChecked() && GameScanner.createShortcut(activeContainer, results.get(i))) created++;
            }
            com.winlator.core.AppUtils.showToast(activity, getString(R.string.scan_games_done, created));
            activity.selectTab(R.id.menu_item_shortcuts);
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(16);
        root.addView(add, params);
        return scroll;
    }
}
