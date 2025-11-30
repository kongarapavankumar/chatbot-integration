package org.example.chatbot.service;


import java.nio.charset.StandardCharsets;
import java.util.StringTokenizer;

public class SimHashUtil {

    public static long computeSimHash64(String text) {
        int[] v = new int[64];
        StringTokenizer st = new StringTokenizer(text);
        while (st.hasMoreTokens()) {
            String token = st.nextToken().toLowerCase();
            long h = fnv64(token);
            for (int i = 0; i < 64; i++) {
                long bit = (h >>> i) & 1L;
                v[i] += (bit == 1L) ? 1 : -1;
            }
        }
        long hash = 0L;
        for (int i = 0; i < 64; i++) {
            if (v[i] > 0) hash |= (1L << i);
        }
        return hash;
    }

    public static int hammingDistance(long a, long b) {
        long x = a ^ b;
        int count = 0;
        while (x != 0) {
            count += (x & 1);
            x >>>= 1;
        }
        return count;
    }

    public static double similarityFromHamming(int h) {
        return 1.0 - (h / 64.0);
    }

    private static long fnv64(String data) {
        long hash = 0xcbf29ce484222325L;
        long prime = 0x100000001b3L;
        byte[] bytes = data.getBytes(StandardCharsets.UTF_8);
        for (byte b : bytes) {
            hash ^= (b & 0xff);
            hash *= prime;
        }
        return hash;
    }
}




