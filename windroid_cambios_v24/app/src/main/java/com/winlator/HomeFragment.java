package com.winlator;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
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
        View view = inflater.inflate(R.layout.home_fragment, container, false);

        view.findViewById(R.id.CardCreate).setOnClickListener((v) -> { SoundFx.tap(); activity.showFragment(new ContainerDetailFragment()); });
        view.findViewById(R.id.CardContainers).setOnClickListener((v) -> { SoundFx.tap(); activity.selectTab(R.id.menu_item_containers); });
        view.findViewById(R.id.CardShortcuts).setOnClickListener((v) -> { SoundFx.tap(); activity.selectTab(R.id.menu_item_shortcuts); });
        view.findViewById(R.id.CardControls).setOnClickListener((v) -> { SoundFx.tap(); activity.selectTab(R.id.menu_item_input_controls); });
        view.findViewById(R.id.CardSettings).setOnClickListener((v) -> { SoundFx.tap(); activity.selectTab(R.id.menu_item_settings); });
        view.findViewById(R.id.CardDrivers).setOnClickListener((v) -> { SoundFx.tap(); activity.showFragment(new DriversFragment()); });
        view.findViewById(R.id.CardAppearance).setOnClickListener((v) -> { SoundFx.tap(); showAppearanceDialog(activity); });
        view.findViewById(R.id.CardScan).setOnClickListener((v) -> { SoundFx.tap(); activity.showFragment(new GameScannerFragment()); });
        view.findViewById(R.id.CardMusic).setOnClickListener((v) -> { SoundFx.tap(); showMusicDialog(activity); });
        final android.widget.ImageView musicToggle = view.findViewById(R.id.IVMusicToggle);
        final com.winlator.widget.WaveView musicWave = view.findViewById(R.id.MusicWave);
        musicToggle.setImageAlpha(MusicPlayer.isEnabled(activity) ? 255 : 90);
        musicWave.setContinuous(MusicPlayer.isEnabled(activity));
        musicToggle.setOnClickListener((v) -> {
            boolean on = !MusicPlayer.isEnabled(activity);
            if (on) SoundFx.toggleOn(); else SoundFx.toggleOff();
            MusicPlayer.setEnabled(activity, on);
            if (on) MusicPlayer.start(activity); else MusicPlayer.stop();
            musicToggle.setImageAlpha(on ? 255 : 90);
            musicWave.setContinuous(on);
            ((TextView)view.findViewById(R.id.CardMusicSub)).setText(on ? MusicPlayer.name(activity, MusicPlayer.getTrack()) : "OFF");
        });
        View rootCard = view.findViewById(R.id.CardRoot);
        if (com.winlator.core.RootBoost.isRooted()) {
            rootCard.setOnClickListener((v) -> {
                boolean on = !com.winlator.core.RootBoost.isEnabled(activity);
                if (on) SoundFx.toggleOn(); else SoundFx.toggleOff();
                com.winlator.core.RootBoost.setEnabled(activity, on);
                ((TextView)view.findViewById(R.id.CardRootSub)).setText(on ? "ON" : "OFF");
            });
            ((TextView)view.findViewById(R.id.CardRootSub)).setText(com.winlator.core.RootBoost.isEnabled(activity) ? "ON" : "OFF");
        }
        else {
            ((TextView)view.findViewById(R.id.CardRootSub)).setText(R.string.root_guide_cta);
            rootCard.setOnClickListener((v) -> showMagiskGuide(activity));
        }
        ((TextView)view.findViewById(R.id.CardMusicSub)).setText(MusicPlayer.isEnabled(activity) ? MusicPlayer.name(activity, MusicPlayer.getTrack()) : "OFF");
        view.findViewById(R.id.TVAbout).setOnClickListener((v) -> { SoundFx.tap(); (new AboutDialog(activity)).show(); });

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
        String chipName = getProcessorName();
        ((TextView)view.findViewById(R.id.TVDeviceCpu)).setText(chipName+" · "+Runtime.getRuntime().availableProcessors()+" núcleos");
        ((android.widget.ImageView)view.findViewById(R.id.IVChipLogo)).setImageResource(getChipLogo(chipName));
        int[] tiles = {R.id.CardCreate, R.id.CardDrivers, R.id.CardAppearance, R.id.CardContainers, R.id.CardShortcuts, R.id.CardControls, R.id.CardSettings};
        if (UiMode.get(activity) == UiMode.ECO) UiMode.applyEco(view, tiles);
        UiMode.decorate(view, tiles);
        return view;
    }

    private void showMagiskGuide(final MainActivity activity) {
        new android.app.AlertDialog.Builder(activity)
            .setTitle(R.string.root_guide_title)
            .setMessage(R.string.root_guide_body)
            .setPositiveButton(R.string.root_guide_open_magisk, (dialog, which) -> {
                try {
                    activity.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://topjohnwu.github.io/Magisk/install.html")));
                }
                catch (Exception e) {
                    com.winlator.core.AppUtils.showToast(activity, R.string.root_guide_no_browser);
                }
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    private void showMusicDialog(final MainActivity activity) {
        final int count = MusicPlayer.count(activity);
        final String[] items = new String[count + 3];
        for (int i = 0; i < count; i++) items[i] = MusicPlayer.name(activity, i);
        items[count] = getString(R.string.music_add_own);
        items[count + 1] = getString(R.string.music_toggle);
        items[count + 2] = getString(R.string.music_off);
        new android.app.AlertDialog.Builder(activity)
            .setTitle(R.string.card_music)
            .setItems(items, (dialog, which) -> {
                if (which < count) {
                    MusicPlayer.setTrack(which);
                    MusicPlayer.setEnabled(activity, true);
                    MusicPlayer.stop();
                    MusicPlayer.start(activity);
                }
                else if (which == count) activity.pickCustomMusic();
                else if (which == count + 1) {
                    boolean on = !MusicPlayer.isEnabled(activity);
                    MusicPlayer.setEnabled(activity, on);
                    if (on) MusicPlayer.start(activity); else MusicPlayer.stop();
                }
                else {
                    MusicPlayer.setEnabled(activity, false);
                    MusicPlayer.stop();
                }
                activity.recreate();
            })
            .show();
    }

    private void showAppearanceDialog(final MainActivity activity) {
        final String[] names = {getString(R.string.ui_windroid), getString(R.string.ui_eco), getString(R.string.ui_glass)};
        new android.app.AlertDialog.Builder(activity)
            .setTitle(R.string.appearance_title)
            .setSingleChoiceItems(names, UiMode.get(activity), (dialog, which) -> {
                UiMode.set(activity, which);
                dialog.dismiss();
                activity.recreate();
            })
            .show();
    }

    private String getProcessorName() {
        String name = null;
        if (Build.VERSION.SDK_INT >= 31) {
            String model = Build.SOC_MODEL;
            String manufacturer = Build.SOC_MANUFACTURER;
            if (model != null && !model.isEmpty() && !model.equals(Build.UNKNOWN)) {
                name = (manufacturer != null && !manufacturer.isEmpty() && !manufacturer.equals(Build.UNKNOWN) ? manufacturer+" " : "")+model;
            }
        }
        if (name == null) {
            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader("/proc/cpuinfo"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("Hardware")) {
                        name = line.substring(line.indexOf(':')+1).trim();
                        break;
                    }
                }
            }
            catch (Exception e) {}
        }
        return name != null && !name.isEmpty() ? name : Build.HARDWARE;
    }

    private int getChipLogo(String chipName) {
        String name = chipName.toLowerCase(Locale.ENGLISH);
        if (name.contains("snapdragon") || name.contains("qualcomm") || name.contains("qcom") || name.contains("sm")) return R.drawable.chip_snapdragon;
        if (name.contains("mediatek") || name.contains("mtk") || name.contains("dimensity") || name.contains("helio")) return R.drawable.chip_mediatek;
        if (name.contains("kirin") || name.contains("hisilicon")) return R.drawable.chip_kirin;
        if (name.contains("exynos") || name.contains("samsung")) return R.drawable.chip_exynos;
        if (name.contains("tensor") || name.contains("google")) return R.drawable.chip_tensor;
        if (name.contains("unisoc") || name.contains("spreadtrum")) return R.drawable.chip_unisoc;
        return R.drawable.chip_generic;
    }
}
