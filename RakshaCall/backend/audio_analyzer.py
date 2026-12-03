"""Real-time acoustic DSP analyzer for synthetic/vocoder voice detection."""

from dataclasses import dataclass
import numpy as np


@dataclass
class AcousticAnalysis:
    """Acoustic telemetry extracted from a live PCM audio frame."""

    rms_db: float
    zero_crossing_rate: float
    spectral_flatness: float
    high_freq_cutoff_ratio: float
    pitch_stability: float
    synthetic_probability: float
    spectrum_bins: list[float]
    is_speech: bool

    def to_dict(self) -> dict:
        return {
            "rms_db": round(self.rms_db, 2),
            "zero_crossing_rate": round(self.zero_crossing_rate, 4),
            "spectral_flatness": round(self.spectral_flatness, 4),
            "high_freq_cutoff_ratio": round(self.high_freq_cutoff_ratio, 4),
            "pitch_stability": round(self.pitch_stability, 4),
            "synthetic_probability": round(self.synthetic_probability, 1),
            "spectrum_bins": [round(x, 3) for x in self.spectrum_bins],
            "is_speech": self.is_speech,
        }


class RealTimeAudioAnalyzer:
    """Analyzes short PCM audio frames for vocoder and TTS voice-clone artifacts.

    Real human speech exhibits natural micro-jitter in pitch, rich breathing/fricative
    high-frequency energy, and organic spectral variation. Many real-time neural TTS
    and voice-conversion pipelines introduce phase/harmonic regularity, bandwidth
    cutoffs, or unnatural spectral flatness across frames.
    """

    def __init__(self, sample_rate: int = 16000) -> None:
        self.sample_rate = sample_rate
        self._recent_pitch_hz: list[float] = []

    def reset(self) -> None:
        """Clear temporal pitch history between calls."""
        self._recent_pitch_hz.clear()

    def analyze_pcm_int16(self, pcm_bytes: bytes) -> AcousticAnalysis:
        """Analyze raw little-endian 16-bit mono PCM audio bytes."""
        if not pcm_bytes or len(pcm_bytes) < 64:
            return self._silent_frame()
        samples = np.frombuffer(pcm_bytes, dtype=np.int16).astype(np.float32) / 32768.0
        return self.analyze_samples(samples)

    def analyze_samples(self, samples: np.ndarray) -> AcousticAnalysis:
        """Compute spectral and prosodic indicators on normalized [-1, 1] audio."""
        if samples.size < 128:
            return self._silent_frame()

        # Remove DC offset
        centered = samples - np.mean(samples)
        rms = float(np.sqrt(np.mean(centered ** 2)) + 1e-9)
        rms_db = float(20.0 * np.log10(rms))
        is_speech = rms > 0.012

        if not is_speech:
            return AcousticAnalysis(
                rms_db=max(rms_db, -80.0),
                zero_crossing_rate=0.0,
                spectral_flatness=0.0,
                high_freq_cutoff_ratio=0.0,
                pitch_stability=0.0,
                synthetic_probability=0.0,
                spectrum_bins=[0.0] * 24,
                is_speech=False,
            )

        # Zero crossing rate
        signs = np.signbit(centered)
        zcr = float(np.mean(signs[1:] != signs[:-1]))

        # Windowed FFT magnitude spectrum
        window = np.hanning(centered.size)
        spectrum = np.abs(np.fft.rfft(centered * window)) + 1e-9
        freqs = np.fft.rfftfreq(centered.size, d=1.0 / self.sample_rate)

        # Spectral flatness (geometric mean / arithmetic mean of power spectrum)
        power = spectrum ** 2
        geo_mean = float(np.exp(np.mean(np.log(power + 1e-12))))
        arith_mean = float(np.mean(power) + 1e-12)
        spectral_flatness = min(1.0, max(0.0, geo_mean / arith_mean))

        # High-frequency energy ratio (> 4 kHz vs total speech band)
        # Neural vocoders / compressed TTS clones often drop energy sharply above 4-5 kHz
        speech_band = power[(freqs >= 100) & (freqs <= 7500)]
        high_band = power[(freqs >= 4000) & (freqs <= 7500)]
        total_energy = float(np.sum(speech_band) + 1e-12)
        high_ratio = float(np.sum(high_band) / total_energy)

        # Estimate fundamental pitch (80 Hz - 350 Hz) via autocorrelation
        pitch_hz = self._estimate_pitch(centered)
        if pitch_hz > 0:
            self._recent_pitch_hz.append(pitch_hz)
            if len(self._recent_pitch_hz) > 12:
                self._recent_pitch_hz.pop(0)

        pitch_stability = self._compute_pitch_stability()

        # Heuristic fusion for synthetic / vocoder artifact likelihood (0 - 100)
        # 1) Unusually flat spectrum or robotic monotone pitch stability
        # 2) Sharp high-frequency vocoder cutoff (very low >4kHz energy during voiced speech)
        cutoff_score = max(0.0, min(1.0, (0.08 - high_ratio) / 0.08))
        flatness_score = max(0.0, min(1.0, (spectral_flatness - 0.18) / 0.45))
        monotony_score = pitch_stability

        raw_prob = 100.0 * (
            0.40 * monotony_score + 0.35 * cutoff_score + 0.25 * flatness_score
        )
        synthetic_probability = float(max(0.0, min(99.0, raw_prob)))

        # Downsample spectrum to 24 clean bars for UI equalizer visualization
        spectrum_bins = self._downsample_spectrum(spectrum, num_bins=24)

        return AcousticAnalysis(
            rms_db=max(rms_db, -80.0),
            zero_crossing_rate=zcr,
            spectral_flatness=spectral_flatness,
            high_freq_cutoff_ratio=high_ratio,
            pitch_stability=pitch_stability,
            synthetic_probability=synthetic_probability,
            spectrum_bins=spectrum_bins,
            is_speech=True,
        )

    def _estimate_pitch(self, samples: np.ndarray) -> float:
        """Estimate fundamental frequency in Hz using normalized autocorrelation."""
        min_lag = max(1, int(self.sample_rate / 350))
        max_lag = min(samples.size // 2, int(self.sample_rate / 75))
        if max_lag <= min_lag:
            return 0.0

        corr = np.correlate(samples, samples, mode="full")[samples.size - 1 :]
        zero_lag = corr[0] + 1e-9
        segment = corr[min_lag:max_lag] / zero_lag
        if segment.size == 0:
            return 0.0

        peak_idx = int(np.argmax(segment))
        if segment[peak_idx] < 0.25:
            return 0.0
        return float(self.sample_rate / (min_lag + peak_idx))

    def _compute_pitch_stability(self) -> float:
        """Measure lack of natural pitch micro-jitter across recent frames."""
        if len(self._recent_pitch_hz) < 3:
            return 0.15
        arr = np.array(self._recent_pitch_hz, dtype=np.float32)
        cv = float(np.std(arr) / (np.mean(arr) + 1e-6))
        # Natural human speech usually has CV > 0.05; robotic/cloned clips often < 0.025
        stability = 1.0 - min(1.0, cv / 0.08)
        return float(max(0.0, min(1.0, stability)))

    @staticmethod
    def _downsample_spectrum(spectrum: np.ndarray, num_bins: int = 24) -> list[float]:
        """Convert FFT magnitudes into normalized [0, 1] frequency bars."""
        usable = spectrum[: max(num_bins, spectrum.size // 2)]
        chunks = np.array_split(usable, num_bins)
        log_vals = [float(np.log1p(np.mean(c))) for c in chunks]
        peak = max(log_vals) if log_vals else 1.0
        peak = max(peak, 1e-6)
        return [min(1.0, v / peak) for v in log_vals]

    @staticmethod
    def _silent_frame() -> AcousticAnalysis:
        return AcousticAnalysis(
            rms_db=-80.0,
            zero_crossing_rate=0.0,
            spectral_flatness=0.0,
            high_freq_cutoff_ratio=0.0,
            pitch_stability=0.0,
            synthetic_probability=0.0,
            spectrum_bins=[0.0] * 24,
            is_speech=False,
        )
