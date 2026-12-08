package com.example.officetimer;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import java.util.Random;

/** Small cartoon puppy sounds, generated in code. */
class Sounds {
    private static final int RATE = 22050;
    private AudioTrack track;

    /** 0 jump, 1 bow, 2 roll over, 3 happy dance. */
    void play(int trick) {
        short[] data = new short[RATE * 3 / 2];
        if (trick == 0) {           // woof woof
            tone(data, 0.00f, 0.16f, 520, 330, 0.25f);
            tone(data, 0.28f, 0.18f, 560, 340, 0.25f);
        } else if (trick == 1) {    // soft whine
            tone(data, 0.05f, 0.45f, 700, 1050, 0f);
            tone(data, 0.55f, 0.40f, 950, 620, 0f);
        } else if (trick == 2) {    // playful squeaks
            tone(data, 0.05f, 0.20f, 800, 1700, 0f);
            tone(data, 0.45f, 0.20f, 900, 1800, 0f);
            tone(data, 0.85f, 0.25f, 1000, 1900, 0f);
        } else {                    // excited yips
            for (int i = 0; i < 4; i++) tone(data, i * 0.24f, 0.10f, 900, 620, 0.12f);
        }
        stop();
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(data.length * 2)
                    .build();
            track.write(data, 0, data.length);
            track.play();
        } catch (RuntimeException e) {
            track = null; // sound is optional
        }
    }

    void stop() {
        if (track != null) {
            track.release();
            track = null;
        }
    }

    private static void tone(short[] out, float start, float length, float from, float to, float rough) {
        Random noise = new Random(7);
        int first = (int) (start * RATE), count = (int) (length * RATE);
        double phase = 0;
        for (int i = 0; i < count && first + i < out.length; i++) {
            float k = i / (float) count;
            phase += 2 * Math.PI * (from + (to - from) * k) / RATE;
            double v = Math.sin(phase) + 0.45 * Math.sin(2 * phase) + 0.2 * Math.sin(3 * phase)
                    + rough * (noise.nextDouble() * 2 - 1);
            double loud = Math.min(1, k * 12) * Math.pow(1 - k, 1.3);
            out[first + i] = (short) (v * loud * 13000);
        }
    }
}
