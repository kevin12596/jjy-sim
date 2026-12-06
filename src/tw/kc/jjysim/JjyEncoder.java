package tw.kc.jjysim;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * JJY (40kHz Fukushima / 60kHz Kyushu) time code encoder.
 * One frame per minute; the frame carries the time of second :00 of that minute (JST).
 * Symbols: 0 = bit 0 (0.8 s carrier on), 1 = bit 1 (0.5 s on), 2 = marker (0.2 s on).
 */
public final class JjyEncoder {
    public static final int BIT0 = 0, BIT1 = 1, MARK = 2;
    public static final long JST_OFFSET_MS = 9L * 3600_000L;

    private JjyEncoder() {}

    /** @param minuteStartJstMs epoch ms + 9h, truncated to the minute */
    public static int[] frame(long minuteStartJstMs) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"));
        c.setTimeInMillis(minuteStartJstMs);
        int min = c.get(Calendar.MINUTE);
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int doy = c.get(Calendar.DAY_OF_YEAR);
        int year = c.get(Calendar.YEAR) % 100;
        int dow = c.get(Calendar.DAY_OF_WEEK) - 1; // Sunday = 0

        int[] s = new int[60];
        int[] marks = {0, 9, 19, 29, 39, 49, 59};
        for (int m : marks) s[m] = MARK;

        // minute: 40,20,10 | 0 | 8,4,2,1
        bcd(s, 1, min / 10, 3);
        bcd(s, 5, min % 10, 4);
        // hour: 20,10 | 0 | 8,4,2,1
        bcd(s, 12, hour / 10, 2);
        bcd(s, 15, hour % 10, 4);
        // day of year: 200,100 | 0 | 80,40,20,10 | P3 | 8,4,2,1
        bcd(s, 22, doy / 100, 2);
        bcd(s, 25, (doy / 10) % 10, 4);
        bcd(s, 30, doy % 10, 4);
        // parity (even): PA1 over hour bits, PA2 over minute bits
        s[36] = parity(s, 12, 18);
        s[37] = parity(s, 1, 8);
        // 38 SU1 = 0, 40 SU2 = 0
        // year (last two digits): 80,40,20,10,8,4,2,1
        bcd(s, 41, year / 10, 4);
        bcd(s, 45, year % 10, 4);
        // day of week: 4,2,1
        bcd(s, 50, dow, 3);
        // 53 LS1, 54 LS2 = 0 (no leap second), 55-58 = 0
        return s;
    }

    private static void bcd(int[] s, int pos, int value, int width) {
        for (int i = 0; i < width; i++) {
            s[pos + i] = (value >> (width - 1 - i)) & 1;
        }
    }

    private static int parity(int[] s, int from, int to) {
        int p = 0;
        for (int i = from; i <= to; i++) if (s[i] == BIT1) p ^= 1;
        return p;
    }

    /** carrier-on duration in ms for a symbol */
    public static int highMs(int sym) {
        switch (sym) {
            case BIT1: return 500;
            case MARK: return 200;
            default: return 800;
        }
    }

    public static String frameString(int[] f) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            sb.append(f[i] == MARK ? 'M' : (char) ('0' + f[i]));
            if (i % 10 == 9 && i != 59) sb.append(' ');
        }
        return sb.toString();
    }
}
