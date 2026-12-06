package tw.kc.jjysim;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTimestamp;
import android.media.AudioTrack;

/**
 * Streams a JJY-modulated tone. Sample n is mapped to a wall-clock instant using
 * AudioTrack timestamps, so the second edges come out of the speaker/earphone on time.
 */
public final class JjyPlayer implements Runnable {

    public interface Listener { void onError(String msg); }

    private final int sampleRate;
    private final double toneHz;
    private final boolean invertRight;
    private final float lowLevel;
    private final Listener listener;

    /** extra offsets in ms (NTP correction + user offset), may be changed while running */
    public volatile double clockOffsetMs = 0;
    public volatile double userOffsetMs = 0;
    /** measured latency correction (ms), informational */
    public volatile double latencyMs = 0;
    public volatile boolean timestampOk = false;

    private volatile boolean running;
    private Thread thread;
    private AudioTrack track;

    public JjyPlayer(int sampleRate, double toneHz, boolean invertRight, float lowLevel, Listener l) {
        this.sampleRate = sampleRate;
        this.toneHz = toneHz;
        this.invertRight = invertRight;
        this.lowLevel = lowLevel;
        this.listener = l;
    }

    public void start() {
        running = true;
        thread = new Thread(this, "jjy-audio");
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null) {
            try { thread.join(1500); } catch (InterruptedException ignored) {}
        }
    }

    @Override
    public void run() {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO);
        } catch (Throwable ignored) {}

        int minBuf = AudioTrack.getMinBufferSize(sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) {
            fail("此手機不支援取樣率 " + sampleRate + " Hz");
            return;
        }
        int bufBytes = Math.max(minBuf * 2, sampleRate / 10 * 4); // >= ~100 ms
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build())
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
        } catch (Exception e) {
            fail("無法建立音訊輸出：" + e.getMessage());
            return;
        }

        final int chunk = 512;
        short[] buf = new short[chunk * 2];
        double phase = 0;
        final double dPhase = 2 * Math.PI * toneHz / sampleRate;

        // Provisional mapping: frame 0 is heard at t0 (wall ms). Refined from timestamps.
        double t0 = System.currentTimeMillis() + (bufBytes / 4.0) * 1000.0 / sampleRate;
        long written = 0;
        boolean corrected = false;
        long lastCheckFrames = 0;
        AudioTimestamp ts = new AudioTimestamp();

        long cachedMinute = Long.MIN_VALUE;
        int[] frame = null;

        track.play();
        while (running) {
            for (int i = 0; i < chunk; i++) {
                long n = written + i;
                double wall = t0 + n * 1000.0 / sampleRate + clockOffsetMs + userOffsetMs;
                long jst = (long) Math.floor(wall) + JjyEncoder.JST_OFFSET_MS;
                long minuteStart = (jst / 60_000L) * 60_000L;
                if (minuteStart != cachedMinute) {
                    cachedMinute = minuteStart;
                    frame = JjyEncoder.frame(minuteStart);
                }
                long inMinute = jst - minuteStart;
                int sec = (int) (inMinute / 1000);
                int ms = (int) (inMinute % 1000);
                boolean high = ms < JjyEncoder.highMs(frame[sec]);
                double amp = high ? 1.0 : lowLevel;
                double v = Math.sin(phase) * amp;
                phase += dPhase;
                if (phase > 2 * Math.PI) phase -= 2 * Math.PI;
                short sv = (short) Math.round(v * 32767);
                buf[2 * i] = sv;
                buf[2 * i + 1] = invertRight ? (short) -sv : sv;
            }
            int r = track.write(buf, 0, buf.length);
            if (r < 0) {
                fail("音訊寫入失敗 (" + r + ")");
                break;
            }
            written += r / 2;

            // Every ~0.5 s, compare the provisional mapping with the real presentation time.
            if (written - lastCheckFrames > sampleRate / 2) {
                lastCheckFrames = written;
                if (track.getTimestamp(ts) && ts.framePosition > sampleRate / 4) {
                    timestampOk = true;
                    double wallAtTs = System.currentTimeMillis()
                            - (System.nanoTime() - ts.nanoTime) / 1e6;
                    double actualT0 = wallAtTs - ts.framePosition * 1000.0 / sampleRate;
                    double err = actualT0 - t0;
                    latencyMs = (written - ts.framePosition) * 1000.0 / sampleRate;
                    // Correct once after start-up, afterwards only on noticeable drift.
                    if (!corrected || Math.abs(err) > 15) {
                        t0 = actualT0;
                        corrected = true;
                    }
                }
            }
        }
        try {
            track.pause();
            track.flush();
            track.stop();
        } catch (Exception ignored) {}
        track.release();
        track = null;
    }

    private void fail(String msg) {
        running = false;
        if (listener != null) listener.onError(msg);
    }
}
