package jp.masamasa1029.animscaletuner;

import android.app.Activity;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * アニメーション倍率を任意の値に設定するアプリ。
 *
 * 用語ガイド:
 * - window_animation_scale: ウィンドウアニメーションの倍率
 * - transition_animation_scale: 画面遷移アニメーションの倍率
 * - animator_duration_scale: アニメーターの再生時間の倍率
 *
 * 書き込みには WRITE_SECURE_SETTINGS 権限が必要で、通常の許可
 * ダイアログでは付与できない。adb か root で一度だけ付与する:
 *   adb shell pm grant jp.masamasa1029.animscaletuner \
 *       android.permission.WRITE_SECURE_SETTINGS
 */
public class MainActivity extends Activity {

    /** 設定キーと表示名の組。 */
    private static final String[][] SCALE_SETTINGS = {
            {Settings.Global.WINDOW_ANIMATION_SCALE, "ウィンドウ"},
            {Settings.Global.TRANSITION_ANIMATION_SCALE, "画面遷移"},
            {Settings.Global.ANIMATOR_DURATION_SCALE, "アニメーター"},
    };

    /** スライダーの最大値。0.01刻みで0.00〜1.00倍を表す。 */
    private static final int SLIDER_MAX = 100;

    /** リフレッシュレートの設定キーと表示名の組。 */
    private static final String[][] REFRESH_SETTINGS = {
            {"peak_refresh_rate", "peak_refresh_rate"},
            {"min_refresh_rate", "min_refresh_rate"},
    };

    /** リフレッシュレート用スライダーの最大値 (Hz)。 */
    private static final int REFRESH_SLIDER_MAX = 120;

    private final SeekBar[] scaleSliders = new SeekBar[SCALE_SETTINGS.length];
    private final TextView[] scaleLabels = new TextView[SCALE_SETTINGS.length];
    private final SeekBar[] refreshSliders = new SeekBar[REFRESH_SETTINGS.length];
    private final TextView[] refreshLabels = new TextView[REFRESH_SETTINGS.length];

    /** 画面を作り、現在値をスライダーへ反映する。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        // Android 17のedge-to-edge表示で、アクションバーの下へ
        // 先頭の項目が隠れないようにする。
        rootLayout.setFitsSystemWindows(true);
        int paddingPixels = (int) (24 * getResources().getDisplayMetrics().density);
        rootLayout.setPadding(paddingPixels, paddingPixels, paddingPixels, paddingPixels);

        TextView titleLabel = new TextView(this);
        titleLabel.setText("アニメーション倍率 (0.01刻み)");
        titleLabel.setTextSize(20);
        rootLayout.addView(titleLabel);

        for (int index = 0; index < SCALE_SETTINGS.length; index++) {
            final int settingIndex = index;
            scaleLabels[index] = new TextView(this);
            scaleLabels[index].setTextSize(16);
            rootLayout.addView(scaleLabels[index]);

            scaleSliders[index] = new SeekBar(this);
            scaleSliders[index].setMax(SLIDER_MAX);
            scaleSliders[index].setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(SeekBar seekBar, int progress,
                                                      boolean fromUser) {
                            updateLabel(settingIndex);
                        }

                        @Override
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override
                        public void onStopTrackingTouch(SeekBar seekBar) {
                            applyScale(settingIndex);
                        }
                    });
            rootLayout.addView(scaleSliders[index]);
        }

        Button applyAllButton = new Button(this);
        applyAllButton.setText("3つともウィンドウの値に揃える");
        applyAllButton.setOnClickListener(view -> {
            int progress = scaleSliders[0].getProgress();
            for (int index = 0; index < SCALE_SETTINGS.length; index++) {
                scaleSliders[index].setProgress(progress);
                applyScale(index);
            }
        });
        rootLayout.addView(applyAllButton);

        TextView refreshTitleLabel = new TextView(this);
        refreshTitleLabel.setText("リフレッシュレート (Hz)");
        refreshTitleLabel.setTextSize(20);
        rootLayout.addView(refreshTitleLabel);

        for (int index = 0; index < REFRESH_SETTINGS.length; index++) {
            final int settingIndex = index;
            refreshLabels[index] = new TextView(this);
            refreshLabels[index].setTextSize(16);
            rootLayout.addView(refreshLabels[index]);

            refreshSliders[index] = new SeekBar(this);
            refreshSliders[index].setMax(REFRESH_SLIDER_MAX);
            refreshSliders[index].setOnSeekBarChangeListener(
                    new SeekBar.OnSeekBarChangeListener() {
                        @Override
                        public void onProgressChanged(SeekBar seekBar, int progress,
                                                      boolean fromUser) {
                            updateRefreshLabel(settingIndex);
                        }

                        @Override
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override
                        public void onStopTrackingTouch(SeekBar seekBar) {
                            applyRefreshRate(settingIndex);
                        }
                    });
            rootLayout.addView(refreshSliders[index]);
        }

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFitsSystemWindows(true);
        scrollView.addView(rootLayout);
        setContentView(scrollView);
        loadCurrentScales();
        loadCurrentRefreshRates();
    }

    /** 現在の設定値を読み、スライダーとラベルへ反映する。 */
    private void loadCurrentScales() {
        for (int index = 0; index < SCALE_SETTINGS.length; index++) {
            float currentScale = Settings.Global.getFloat(
                    getContentResolver(), SCALE_SETTINGS[index][0], 1.0f);
            int progress = Math.round(currentScale * SLIDER_MAX);
            scaleSliders[index].setProgress(Math.max(0, Math.min(SLIDER_MAX, progress)));
            updateLabel(index);
        }
    }

    /** ラベルへ現在のスライダー値を表示する。 */
    private void updateLabel(int settingIndex) {
        float scale = scaleSliders[settingIndex].getProgress() / (float) SLIDER_MAX;
        scaleLabels[settingIndex].setText(
                SCALE_SETTINGS[settingIndex][1] + ": " + String.format("%.2fx", scale));
    }

    /** 現在のリフレッシュレートを読み、スライダーへ反映する。 */
    private void loadCurrentRefreshRates() {
        for (int index = 0; index < REFRESH_SETTINGS.length; index++) {
            float currentRate = Settings.System.getFloat(
                    getContentResolver(), REFRESH_SETTINGS[index][0], 60.0f);
            int progress = Math.round(currentRate);
            refreshSliders[index].setProgress(
                    Math.max(0, Math.min(REFRESH_SLIDER_MAX, progress)));
            updateRefreshLabel(index);
        }
    }

    /** ラベルへ現在のリフレッシュレートを表示する。 */
    private void updateRefreshLabel(int settingIndex) {
        refreshLabels[settingIndex].setText(
                REFRESH_SETTINGS[settingIndex][1] + ": "
                        + refreshSliders[settingIndex].getProgress() + "Hz");
    }

    /** スライダーの値をリフレッシュレート設定へ書き込む。 */
    private void applyRefreshRate(int settingIndex) {
        float rate = refreshSliders[settingIndex].getProgress();
        try {
            // peak/min_refresh_rateはSystem設定として読まれるが、
            // Settings.System APIではSecureへ移されたキーとして弾かれる。
            // そのためroot経由でsettingsコマンドから書く。
            Process process = Runtime.getRuntime().exec(new String[]{
                    "su", "-c",
                    "settings put system " + REFRESH_SETTINGS[settingIndex][0]
                            + " " + rate});
            if (process.waitFor() != 0) {
                throw new SecurityException("su settings failed");
            }
        } catch (Exception exception) {
            Toast.makeText(this,
                    "root許可が必要だよ。KowSUで許可してね",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** スライダーの値を設定へ書き込む。権限が無ければ知らせる。 */
    private void applyScale(int settingIndex) {
        float scale = scaleSliders[settingIndex].getProgress() / (float) SLIDER_MAX;
        try {
            Settings.Global.putFloat(
                    getContentResolver(), SCALE_SETTINGS[settingIndex][0], scale);
        } catch (SecurityException | IllegalArgumentException exception) {
            Toast.makeText(this,
                    "WRITE_SECURE_SETTINGS権限が未付与だよ。adbで付与してね",
                    Toast.LENGTH_LONG).show();
        }
    }
}
