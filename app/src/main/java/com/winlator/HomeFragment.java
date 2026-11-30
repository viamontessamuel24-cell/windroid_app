package com.winlator;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.winlator.container.ContainerManager;
import com.winlator.contentdialog.AboutDialog;

import java.util.Locale;

public class HomeFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        final MainActivity activity = (MainActivity)getActivity();
        activity.getSupportActionBar().setTitle(R.string.app_name);
        View view = inflater.inflate(R.layout.home_fragment, container, false);

        view.findViewById(R.id.CardCreate).setOnClickListener((v) -> activity.showFragment(new ContainerDetailFragment()));
        view.findViewById(R.id.CardContainers).setOnClickListener((v) -> activity.selectTab(R.id.menu_item_containers));
        view.findViewById(R.id.CardShortcuts).setOnClickListener((v) -> activity.selectTab(R.id.menu_item_shortcuts));
        view.findViewById(R.id.CardControls).setOnClickListener((v) -> activity.selectTab(R.id.menu_item_input_controls));
        view.findViewById(R.id.CardSettings).setOnClickListener((v) -> activity.selectTab(R.id.menu_item_settings));
        view.findViewById(R.id.TVAbout).setOnClickListener((v) -> (new AboutDialog(activity)).show());

        int containersCount = 0;
        try {
            containersCount = (new ContainerManager(activity)).getContainers().size();
        }
        catch (Exception e) {}
        ((TextView)view.findViewById(R.id.TVContainersCount)).setText(String.valueOf(containersCount));

        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        ((ActivityManager)activity.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(memoryInfo);
        ((TextView)view.findViewById(R.id.TVDeviceRam)).setText(String.format(Locale.getDefault(), getString(R.string.device_ram),
            Formatter.formatShortFileSize(activity, memoryInfo.availMem), Formatter.formatShortFileSize(activity, memoryInfo.totalMem)));
        ((TextView)view.findViewById(R.id.TVDeviceCpu)).setText(String.format(Locale.getDefault(), getString(R.string.device_cpu),
            Runtime.getRuntime().availableProcessors()));
        return view;
    }
}
