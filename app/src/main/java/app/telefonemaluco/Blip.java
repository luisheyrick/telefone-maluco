package app.telefonemaluco;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import app.telefonemaluco.core.Game;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Notas curtas de onda triangular, fora da thread de UI. */
final class Blip implements Game.Sound {
    private static final int RATE = 22050;
    // no máximo 4 notas na fila; o excesso é descartado
    private final ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 1, 1, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(4), new ThreadPoolExecutor.DiscardPolicy());
    private AudioTrack track;

    @Override public void note(int semitone, int ms) { pool.execute(() -> play(semitone, ms)); }

    private void play(int semitone, int ms) {
        try {
            if (track == null) {
                int min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                        .setBufferSizeInBytes(Math.max(min, 2048)).build();
                track.play();
            }
            double f = 523.25 * Math.pow(2, semitone / 12.0);
            // silêncio no fim: empurra a nota para fora do buffer
            int n = RATE * ms / 1000;
            short[] b = new short[n + 1024];
            for (int i = 0; i < n; i++) {
                double ph = i * f / RATE % 1, tri = 4 * Math.abs(ph - 0.5) - 1;
                double env = Math.min(1, i / 60.0) * (1 - i / (double) n);
                b[i] = (short) (tri * env * 5500);
            }
            track.write(b, 0, b.length);
        } catch (RuntimeException e) { track = null; } // sem áudio o app continua
    }
}
