package tw.kc.jjysim;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends Activity {

    /** label, tone Hz, sample rate */
    private static final Object[][] PRESETS = {
            {"40kHz（東日本）← 13,333Hz 三次諧波", 40000.0 / 3.0, 48000},
            {"60kHz（西日本）← 20,000Hz 三次諧波", 20000.0, 48000},
            {"40kHz ← 8,000Hz 取樣鏡像（48k-8k）", 8000.0, 48000},
            {"60kHz ← 12,000Hz 取樣鏡像（48k+12k）", 12000.0, 48000},
            {"40kHz ← 4,100Hz 取樣鏡像（44.1k-4.1k）", 4100.0, 44100},
            {"40kHz 直出 192kHz（需高解析 DAC）", 40000.0, 192000},
            {"60kHz 直出 192kHz（需高解析 DAC）", 60000.0, 192000},
    };

    private final Handler ui = new Handler(Looper.getMainLooper());
    private JjyPlayer player;
    private volatile double ntpOffsetMs = 0;
    private boolean ntpDone = false;

    private TextView clockView, frameView, statusView;
    private Spinner presetSpinner;
    private EditText offsetEdit;
    private CheckBox lowLevelBox, invertBox;
    private Button startBtn;
    private SharedPreferences prefs;

    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); ui.postDelayed(this, 100); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("jjy", MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        buildUi();
        ui.post(tick);
        doNtp(false);
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(tick);
        stopPlayer();
        super.onDestroy();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void buildUi() {
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("JJY 電波鐘模擬器");
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        clockView = new TextView(this);
        clockView.setTextSize(26);
        clockView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        clockView.setGravity(Gravity.CENTER);
        clockView.setPadding(0, dp(12), 0, dp(4));
        root.addView(clockView);

        frameView = new TextView(this);
        frameView.setTypeface(Typeface.MONOSPACE);
        frameView.setTextSize(12);
        frameView.setGravity(Gravity.CENTER);
        root.addView(frameView);

        statusView = new TextView(this);
        statusView.setPadding(0, dp(8), 0, dp(8));
        statusView.setTextSize(13);
        root.addView(statusView);

        root.addView(label("發射頻率 / 方式"));
        presetSpinner = new Spinner(this);
        String[] names = new String[PRESETS.length];
        for (int i = 0; i < PRESETS.length; i++) names[i] = (String) PRESETS[i][0];
        ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, names);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        presetSpinner.setAdapter(ad);
        presetSpinner.setSelection(Math.min(prefs.getInt("preset", 0), PRESETS.length - 1));
        root.addView(presetSpinner);

        root.addView(label("時間微調（毫秒，藍牙耳機約 +150～+300）"));
        offsetEdit = new EditText(this);
        offsetEdit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        offsetEdit.setText(String.valueOf(prefs.getInt("offset", 0)));
        root.addView(offsetEdit);

        lowLevelBox = new CheckBox(this);
        lowLevelBox.setText("低電平保留 10%（標準 JJY；預設 0% 收訊較好）");
        lowLevelBox.setChecked(prefs.getBoolean("low10", false));
        root.addView(lowLevelBox);

        invertBox = new CheckBox(this);
        invertBox.setText("左右聲道反相（換個試試，有時較強）");
        invertBox.setChecked(prefs.getBoolean("invert", false));
        root.addView(invertBox);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button ntpBtn = new Button(this);
        ntpBtn.setText("NTP 校時");
        ntpBtn.setOnClickListener(v -> doNtp(true));
        Button volBtn = new Button(this);
        volBtn.setText("音量調最大");
        volBtn.setOnClickListener(v -> maxVolume());
        row.addView(ntpBtn, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(volBtn, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(row);

        startBtn = new Button(this);
        startBtn.setText("開始發送");
        startBtn.setTextSize(20);
        startBtn.setOnClickListener(v -> { if (player == null) startPlayer(); else stopPlayer(); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(64));
        lp.topMargin = dp(8);
        root.addView(startBtn, lp);

        TextView help = new TextView(this);
        help.setTextSize(13);
        help.setPadding(0, dp(16), 0, 0);
        help.setText(
                "使用方式\n" +
                "1. 先按「NTP 校時」，確認手機時間誤差已修正。\n" +
                "2. 插上有線耳機（建議 3.5mm 或 USB-C 轉接頭），音量開到最大。\n" +
                "   ⚠ 會發出很大的高頻聲，耳機不要戴在耳朵上！\n" +
                "3. 按「開始發送」，把錶的天線側（多數在 9 點鐘側）直接貼在耳塞的發聲單體上，\n" +
                "   兩顆耳塞夾住錶更好。不要繞耳機線（電流一去一回，磁場會抵消）。\n" +
                "4. 在錶上執行「強制收訊」，保持不動 6～15 分鐘。\n" +
                "5. 收不到就換頻率選項（先試 40kHz 三次諧波，再試 60kHz、鏡像），或試左右反相。\n\n" +
                "發送內容為日本標準時間 JST（UTC+9），含年、日序、星期，錶會自動換算日期。\n" +
                "收訊成功後錶會顯示日本時間，請用錶的時差功能切到台灣（-1 小時）。");
        root.addView(help);

        setContentView(sv);
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setPadding(0, dp(10), 0, 0);
        t.setTextColor(Color.GRAY);
        return t;
    }

    private int parseOffset() {
        try { return Integer.parseInt(offsetEdit.getText().toString().trim()); }
        catch (Exception e) { return 0; }
    }

    private void startPlayer() {
        int idx = presetSpinner.getSelectedItemPosition();
        double hz = (Double) PRESETS[idx][1];
        int sr = (Integer) PRESETS[idx][2];
        int off = parseOffset();
        prefs.edit().putInt("preset", idx).putInt("offset", off)
                .putBoolean("low10", lowLevelBox.isChecked())
                .putBoolean("invert", invertBox.isChecked()).apply();

        player = new JjyPlayer(sr, hz, invertBox.isChecked(),
                lowLevelBox.isChecked() ? 0.1f : 0f,
                msg -> ui.post(() -> {
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    stopPlayer();
                }));
        player.clockOffsetMs = ntpOffsetMs;
        player.userOffsetMs = off;
        player.start();
        startBtn.setText("停止發送");
        setControlsEnabled(false);
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (cur < max) Toast.makeText(this, "提醒：音量未到最大（" + cur + "/" + max + "）", Toast.LENGTH_SHORT).show();
    }

    private void stopPlayer() {
        if (player != null) { player.stop(); player = null; }
        if (startBtn != null) startBtn.setText("開始發送");
        setControlsEnabled(true);
    }

    private void setControlsEnabled(boolean en) {
        if (presetSpinner == null) return;
        presetSpinner.setEnabled(en);
        lowLevelBox.setEnabled(en);
        invertBox.setEnabled(en);
        offsetEdit.setEnabled(en);
    }

    private void maxVolume() {
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        am.setStreamVolume(AudioManager.STREAM_MUSIC,
                am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), AudioManager.FLAG_SHOW_UI);
    }

    private void doNtp(boolean manual) {
        if (manual) statusView.setText("NTP 校時中…");
        new Thread(() -> {
            String[] hosts = {"time.google.com", "time.stdtime.gov.tw", "pool.ntp.org"};
            Exception err = null;
            for (String h : hosts) {
                try {
                    double off = Sntp.queryOffsetMs(h, 2000);
                    ntpOffsetMs = off;
                    ntpDone = true;
                    JjyPlayer p = player;
                    if (p != null) p.clockOffsetMs = off;
                    final String msg = String.format(Locale.US, "NTP（%s）手機時間誤差 %+.0f ms，已修正", h, off);
                    ui.post(() -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
                    return;
                } catch (Exception e) { err = e; }
            }
            final Exception fe = err;
            if (manual) ui.post(() -> Toast.makeText(this,
                    "NTP 失敗，將使用手機時間：" + (fe != null ? fe.getMessage() : ""), Toast.LENGTH_LONG).show());
        }).start();
    }

    private void refresh() {
        double wall = System.currentTimeMillis() + ntpOffsetMs + parseOffsetSafe();
        long jst = (long) wall + JjyEncoder.JST_OFFSET_MS;
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"));
        c.setTimeInMillis(jst);
        String[] wd = {"日", "一", "二", "三", "四", "五", "六"};
        clockView.setText(String.format(Locale.US, "JST %04d-%02d-%02d (%s)\n%02d:%02d:%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                wd[c.get(Calendar.DAY_OF_WEEK) - 1],
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND)));
        int[] f = JjyEncoder.frame((jst / 60000L) * 60000L);
        int sec = c.get(Calendar.SECOND);
        String fs = JjyEncoder.frameString(f);
        int pos = sec + sec / 10; // account for spaces
        frameView.setText(fs.substring(0, pos) + "[" + fs.charAt(pos) + "]" + fs.substring(pos + 1));

        StringBuilder st = new StringBuilder();
        st.append(ntpDone ? String.format(Locale.US, "NTP 修正 %+.0f ms", ntpOffsetMs) : "NTP 未校時（使用手機時間）");
        JjyPlayer p = player;
        if (p != null) {
            st.append("\n● 發送中");
            if (p.timestampOk) st.append(String.format(Locale.US, "，音訊延遲 %.0f ms 已自動補償", p.latencyMs));
            else st.append("（音訊延遲以估計值補償）");
        } else {
            st.append("\n○ 停止");
        }
        statusView.setText(st.toString());
    }

    private int parseOffsetSafe() {
        JjyPlayer p = player;
        return p != null ? (int) p.userOffsetMs : 0;
    }
}
