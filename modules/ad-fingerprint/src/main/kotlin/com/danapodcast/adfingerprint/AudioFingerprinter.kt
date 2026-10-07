package com.danapodcast.adfingerprint

import kotlin.math.*

/**
 * Generates spectral fingerprints from PCM audio data.
 *
 * Algorithm:
 * 1. Split audio into overlapping windows (1s windows, 0.5s hop)
 * 2. Apply Hann window function to reduce spectral leakage
 * 3. Compute FFT magnitude spectrum for each window
 * 4. Find top-N spectral peaks per window
 * 5. Combine peaks into compact hashes using anchor-target pairs
 *
 * This is a simplified version of the Chromaprint/AcoustID approach,
 * designed to run on-device without native dependencies.
 */
class AudioFingerprinter {

    companion object {
        /** Window size in samples (1 second at 44.1kHz, adjust for actual sample rate) */
        const val WINDOW_SIZE = 4096
        /** Hop between windows (50% overlap) */
        const val HOP_SIZE = 2048
        /** Number of spectral peaks to extract per window */
        const val PEAKS_PER_WINDOW = 5
        /** Frequency bins to consider (skip DC and very high frequencies) */
        const val MIN_BIN = 10
        const val MAX_BIN = 2000
    }

    /**
     * Generate fingerprint hashes from PCM audio samples.
     *
     * @param samples Mono PCM audio as float array (-1.0 to 1.0)
     * @param sampleRate Audio sample rate in Hz
     * @return List of hash values representing the audio
     */
    fun fingerprint(samples: FloatArray, sampleRate: Int): List<Long> {
        val hashes = mutableListOf<Long>()
        val windowed = FloatArray(WINDOW_SIZE)

        var pos = 0
        while (pos + WINDOW_SIZE <= samples.size) {
            // Copy window and apply Hann window function
            for (i in 0 until WINDOW_SIZE) {
                val hann = 0.5 * (1 - cos(2 * PI * i / WINDOW_SIZE))
                windowed[i] = (samples[pos + i] * hann).toFloat()
            }

            // Compute magnitude spectrum
            val spectrum = computeMagnitudeSpectrum(windowed)

            // Find spectral peaks
            val peaks = findPeaks(spectrum, PEAKS_PER_WINDOW)

            // Generate hashes from peak combinations
            for (i in peaks.indices) {
                for (j in i + 1 until peaks.size) {
                    val hash = combinePeaks(peaks[i], peaks[j], pos / HOP_SIZE)
                    hashes.add(hash)
                }
            }

            pos += HOP_SIZE
        }

        return hashes
    }

    /**
     * Compute magnitude spectrum using a simple DFT.
     * For production, replace with JTransforms for better performance.
     */
    private fun computeMagnitudeSpectrum(window: FloatArray): FloatArray {
        val n = window.size
        val spectrum = FloatArray(n / 2)

        for (k in MIN_BIN until minOf(MAX_BIN, n / 2)) {
            var real = 0.0
            var imag = 0.0
            for (t in 0 until n) {
                val angle = 2 * PI * k * t / n
                real += window[t] * cos(angle)
                imag -= window[t] * sin(angle)
            }
            spectrum[k] = sqrt(real * real + imag * imag).toFloat()
        }

        return spectrum
    }

    /**
     * Find the top-N peak bins in the spectrum.
     * A peak is a local maximum above the local average.
     */
    private fun findPeaks(spectrum: FloatArray, count: Int): List<Int> {
        val peaks = mutableListOf<Pair<Int, Float>>()

        for (i in 1 until spectrum.size - 1) {
            if (spectrum[i] > spectrum[i - 1] &&
                spectrum[i] > spectrum[i + 1] &&
                spectrum[i] > 0.01f
            ) {
                peaks.add(i to spectrum[i])
            }
        }

        return peaks
            .sortedByDescending { it.second }
            .take(count)
            .map { it.first }
            .sorted()
    }

    /**
     * Combine two spectral peaks and a time index into a single hash.
     * Format: [peak1: 12 bits][peak2: 12 bits][time_delta: 8 bits] (simplified)
     */
    private fun combinePeaks(peak1: Int, peak2: Int, timeIndex: Int): Long {
        val p1 = (peak1 and 0xFFF).toLong()
        val p2 = (peak2 and 0xFFF).toLong()
        val t = (timeIndex and 0xFF).toLong()
        return (p1 shl 20) or (p2 shl 8) or t
    }
}
