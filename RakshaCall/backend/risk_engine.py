"""Multi-signal fusion engine combining live acoustic DSP and NLP scam intent."""

from dataclasses import dataclass
import time

from backend.audio_analyzer import AcousticAnalysis, RealTimeAudioAnalyzer
from backend.nlp_detector import NlpAnalysis, ScamScriptDetector


@dataclass
class CallRiskSnapshot:
    """Unified real-time risk state streamed to frontend and Guardian SOC."""

    overall_risk: float
    threat_level: str  # SAFE | SUSPICIOUS | HIGH | CRITICAL
    recommendation: str
    acoustic: AcousticAnalysis
    nlp: NlpAnalysis
    transcript: str
    timestamp: float

    def to_dict(self) -> dict:
        return {
            "overall_risk": round(self.overall_risk, 1),
            "threat_level": self.threat_level,
            "recommendation": self.recommendation,
            "acoustic": self.acoustic.to_dict(),
            "nlp": self.nlp.to_dict(),
            "transcript": self.transcript,
            "timestamp": self.timestamp,
        }


class CallRiskEngine:
    """Fuses acoustic deepfake signals and live transcript NLP into one risk score."""

    def __init__(self, sample_rate: int = 16000) -> None:
        self.audio_analyzer = RealTimeAudioAnalyzer(sample_rate=sample_rate)
        self.nlp_detector = ScamScriptDetector()
        self._last_acoustic = self.audio_analyzer._silent_frame()
        self._last_nlp = self.nlp_detector.analyze_text("")
        self._smoothed_acoustic_prob = 0.0

    def reset(self) -> None:
        """Reset all per-call trackers."""
        self.audio_analyzer.reset()
        self.nlp_detector.reset()
        self._last_acoustic = self.audio_analyzer._silent_frame()
        self._last_nlp = self.nlp_detector.analyze_text("")
        self._smoothed_acoustic_prob = 0.0

    def process_audio(self, pcm_bytes: bytes) -> CallRiskSnapshot:
        """Analyze an incoming PCM chunk and recompute overall call risk."""
        acoustic = self.audio_analyzer.analyze_pcm_int16(pcm_bytes)
        self._last_acoustic = acoustic
        if acoustic.is_speech:
            # Exponential smoothing avoids noisy single-frame UI flicker
            self._smoothed_acoustic_prob = (
                0.65 * self._smoothed_acoustic_prob
                + 0.35 * acoustic.synthetic_probability
            )
        return self._build_snapshot()

    def process_transcript(self, text_chunk: str) -> CallRiskSnapshot:
        """Analyze a new transcript segment and recompute overall call risk."""
        self._last_nlp = self.nlp_detector.add_chunk(text_chunk)
        return self._build_snapshot()

    def _build_snapshot(self) -> CallRiskSnapshot:
        nlp_score = self._last_nlp.nlp_risk_score
        acoustic_score = self._smoothed_acoustic_prob

        # If strong scam script is detected, NLP dominates; if acoustic vocoder artifacts
        # accompany suspicious intent, both amplify the threat.
        if nlp_score >= 45.0:
            combined = max(nlp_score, 0.72 * nlp_score + 0.28 * acoustic_score)
        else:
            combined = 0.55 * nlp_score + 0.45 * acoustic_score

        overall = float(max(0.0, min(100.0, combined)))
        threat_level, recommendation = self._classify(overall, acoustic_score, nlp_score)

        return CallRiskSnapshot(
            overall_risk=overall,
            threat_level=threat_level,
            recommendation=recommendation,
            acoustic=self._last_acoustic,
            nlp=self._last_nlp,
            transcript=self.nlp_detector.full_transcript,
            timestamp=time.time(),
        )

    @staticmethod
    def _classify(
        overall: float, acoustic_score: float, nlp_score: float
    ) -> tuple[str, str]:
        if overall >= 72.0:
            if acoustic_score >= 55.0 and nlp_score >= 45.0:
                msg = (
                    "CRITICAL: Synthetic AI voice + active scam coercion detected. "
                    "Disconnect immediately and notify family guardian!"
                )
            else:
                msg = (
                    "CRITICAL: High-confidence scam script (Digital Arrest / Extortion). "
                    "Hang up now — do NOT share OTP, UPI PIN, or stay on video."
                )
            return "CRITICAL", msg
        if overall >= 45.0:
            return (
                "HIGH",
                "WARNING: Suspicious authority/urgency claims or voice anomalies. "
                "Verify caller independently before taking any action.",
            )
        if overall >= 22.0:
            return (
                "SUSPICIOUS",
                "CAUTION: Mild anomaly detected. Stay alert and never share credentials.",
            )
        return "SAFE", "Call behavior and voice signature appear normal."
