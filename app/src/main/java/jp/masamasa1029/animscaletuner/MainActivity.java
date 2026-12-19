package jp.masamasa1029.animscaletuner;

import android.app.Activity;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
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

    private final SeekBar[] scaleSliders = new SeekBar[SCALE_SETTINGS.length];
    private final TextView[] scaleLabels = new TextView[SCALE_SETTINGS.length];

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

        LinearLayout.LayoutParams buttonSpacing = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonSpacing.topMargin = paddingPixels / 2;
        applyAllButton.setLayoutParams(buttonSpacing);

        Button reloadButton = new Button(this);
        reloadButton.setText("再読み込み");
        reloadButton.setOnClickListener(view -> loadCurrentScales());
        reloadButton.setLayoutParams(buttonSpacing);
        rootLayout.addView(reloadButton);

        setContentView(rootLayout);
        loadCurrentScales();
    }

    /** 画面へ戻るたびに現在値を読み直す。 */
    @Override
    protected void onResume() {
        super.onResume();
        if (scaleSliders[0] != null) {
            loadCurrentScales();
        }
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

    /** スライダーの値を設定へ書き込む。権限が無ければ知らせる。 */
    private void applyScale(int settingIndex) {
        float scale = scaleSliders[settingIndex].getProgress() / (float) SLIDER_MAX;
        try {
            Settings.Global.putFloat(
                    getContentResolver(), SCALE_SETTINGS[settingIndex][0], scale);
        } catch (SecurityException exception) {
            Toast.makeText(this,
                    "WRITE_SECURE_SETTINGS権限が未付与だよ。adbで付与してね",
                    Toast.LENGTH_LONG).show();
        }
    }
}
