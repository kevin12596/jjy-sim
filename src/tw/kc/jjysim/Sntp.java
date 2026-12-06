package tw.kc.jjysim;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

/** Minimal SNTP client. Returns offset (ms) to add to System.currentTimeMillis(). */
public final class Sntp {
    private static final long OFFSET_1900_TO_1970 = ((365L * 70L) + 17L) * 24L * 60L * 60L;

    private Sntp() {}

    public static double queryOffsetMs(String host, int timeoutMs) throws Exception {
        double best = Double.NaN;
        double bestRtt = Double.MAX_VALUE;
        Exception last = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            try (DatagramSocket socket = new DatagramSocket()) {
                socket.setSoTimeout(timeoutMs);
                InetAddress addr = InetAddress.getByName(host);
                byte[] buf = new byte[48];
                buf[0] = 0x1B; // LI=0, VN=3, Mode=3 (client)
                long t1 = System.currentTimeMillis();
                long n1 = System.nanoTime();
                writeTs(buf, 40, t1);
                socket.send(new DatagramPacket(buf, buf.length, addr, 123));
                DatagramPacket resp = new DatagramPacket(new byte[48], 48);
                socket.receive(resp);
                long n4 = System.nanoTime();
                double t4 = t1 + (n4 - n1) / 1e6;
                byte[] r = resp.getData();
                double t2 = readTs(r, 32);
                double t3 = readTs(r, 40);
                double rtt = (t4 - t1) - (t3 - t2);
                double off = ((t2 - t1) + (t3 - t4)) / 2.0;
                if (rtt < bestRtt) { bestRtt = rtt; best = off; }
            } catch (Exception e) {
                last = e;
            }
        }
        if (Double.isNaN(best)) throw last != null ? last : new Exception("NTP 無回應");
        return best;
    }

    private static double readTs(byte[] b, int off) {
        long sec = 0, frac = 0;
        for (int i = 0; i < 4; i++) sec = (sec << 8) | (b[off + i] & 0xFF);
        for (int i = 4; i < 8; i++) frac = (frac << 8) | (b[off + i] & 0xFF);
        return (sec - OFFSET_1900_TO_1970) * 1000.0 + frac * 1000.0 / 4294967296.0;
    }

    private static void writeTs(byte[] b, int off, long ms) {
        long sec = ms / 1000 + OFFSET_1900_TO_1970;
        long frac = (ms % 1000) * 4294967296L / 1000;
        for (int i = 3; i >= 0; i--) { b[off + i] = (byte) (sec & 0xFF); sec >>= 8; }
        for (int i = 7; i >= 4; i--) { b[off + i] = (byte) (frac & 0xFF); frac >>= 8; }
    }
}
