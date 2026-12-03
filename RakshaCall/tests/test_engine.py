"""Unit and integration tests for RakshaCall audio DSP and scam risk engine."""

import json
import unittest
import numpy as np
from tornado.testing import AsyncHTTPTestCase, gen_test
import tornado.websocket

from backend.audio_analyzer import RealTimeAudioAnalyzer
from backend.nlp_detector import ScamScriptDetector
from backend.risk_engine import CallRiskEngine
from server import make_app


class TestScamDetector(unittest.TestCase):
    def test_digital_arrest_hinglish_critical(self) -> None:
        detector = ScamScriptDetector()
        detector.add_chunk("Main CBI Cyber Crime se bol raha hu.")
        res = detector.add_chunk(
            "Aapka Aadhaar money laundering mein hai, digital arrest hai, turant OTP aur UPI PIN batao."
        )
        self.assertGreaterEqual(res.nlp_risk_score, 75.0)
        self.assertIn("digital_arrest", res.matched_categories)
        self.assertIn("credential_extortion", res.matched_categories)

    def test_safe_bank_disclaimer_low_risk(self) -> None:
        detector = ScamScriptDetector()
        res = detector.add_chunk(
            "Hello sir, we never ask for OTP. Please visit your nearest branch. Thanks for calling."
        )
        self.assertLess(res.nlp_risk_score, 20.0)


class TestAudioAnalyzer(unittest.TestCase):
    def test_synthetic_monotone_scores_higher_than_noisy_human_speech(self) -> None:
        sr = 16000
        t = np.linspace(0, 0.25, int(sr * 0.25), endpoint=False)

        # Synthetic vocoder-like fixed pitch harmonics with no >4kHz energy
        synth_analyzer = RealTimeAudioAnalyzer(sample_rate=sr)
        for _ in range(5):
            wave = (
                0.45 * np.sin(2 * np.pi * 150 * t)
                + 0.25 * np.sin(2 * np.pi * 300 * t)
                + 0.15 * np.sin(2 * np.pi * 450 * t)
            )
            pcm = (wave * 18000).astype(np.int16).tobytes()
            synth_res = synth_analyzer.analyze_pcm_int16(pcm)

        # Simulated natural speech with pitch variation + high-frequency fricative breathiness
        rng = np.random.default_rng(42)
        human_analyzer = RealTimeAudioAnalyzer(sample_rate=sr)
        for idx in range(5):
            f0 = 135 + idx * 14
            breath = 0.08 * rng.normal(0, 1, size=t.size)
            wave = 0.4 * np.sin(2 * np.pi * f0 * t) + 0.12 * np.sin(2 * np.pi * 4800 * t) + breath
            pcm = np.clip(wave * 18000, -32767, 32767).astype(np.int16).tobytes()
            human_res = human_analyzer.analyze_pcm_int16(pcm)

        self.assertTrue(synth_res.is_speech)
        self.assertGreater(synth_res.synthetic_probability, human_res.synthetic_probability)


class TestRiskEngine(unittest.TestCase):
    def test_risk_escalation_and_reset(self) -> None:
        engine = CallRiskEngine()
        snap = engine.process_transcript(
            "Papa mera accident ho gaya hospital ICU me hu, turant UPI transfer bhej do!"
        )
        self.assertIn(snap.threat_level, ("HIGH", "CRITICAL"))
        engine.reset()
        fresh = engine.process_transcript("Hello how are you?")
        self.assertEqual(fresh.threat_level, "SAFE")


class TestServerWebSocket(AsyncHTTPTestCase):
    def get_app(self):
        return make_app()

    def test_health_and_index(self) -> None:
        resp = self.fetch("/api/health")
        self.assertEqual(resp.code, 200)
        body = json.loads(resp.body.decode("utf-8"))
        self.assertEqual(body["status"], "ok")

        idx = self.fetch("/")
        self.assertEqual(idx.code, 200)
        self.assertIn(b"RakshaCall", idx.body)

    @gen_test
    async def test_websocket_call_and_guardian_alert(self) -> None:
        ws_url_call = f"ws://127.0.0.1:{self.get_http_port()}/ws/call"
        ws_url_guard = f"ws://127.0.0.1:{self.get_http_port()}/ws/guardian"

        guard_ws = await tornado.websocket.websocket_connect(ws_url_guard)
        hello = json.loads(await guard_ws.read_message())
        self.assertEqual(hello["type"], "guardian_connected")

        call_ws = await tornado.websocket.websocket_connect(ws_url_call)
        initial = json.loads(await call_ws.read_message())
        self.assertEqual(initial["threat_level"], "SAFE")

        await call_ws.write_message(
            json.dumps(
                {
                    "type": "transcript",
                    "caller": "+91-99999-00001",
                    "text": "I am CBI officer. Digital arrest warrant issued. Share OTP immediately.",
                }
            )
        )
        telemetry = json.loads(await call_ws.read_message())
        self.assertEqual(telemetry["threat_level"], "CRITICAL")

        alert = json.loads(await guard_ws.read_message())
        self.assertEqual(alert["type"], "guardian_alert")
        self.assertEqual(alert["threat_level"], "CRITICAL")

        call_ws.close()
        guard_ws.close()


if __name__ == "__main__":
    unittest.main()
