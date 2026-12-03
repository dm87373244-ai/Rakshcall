"""RakshaCall / ScamShield real-time Tornado HTTP + WebSocket server."""

from __future__ import annotations

import json
import os
import time
from typing import Set

import tornado.ioloop
import tornado.web
import tornado.websocket

from backend.risk_engine import CallRiskEngine, CallRiskSnapshot

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
FRONTEND_DIR = os.path.join(BASE_DIR, "frontend")

# Active Family Guardian / SOC subscribers
GUARDIAN_CLIENTS: Set["GuardianWebSocketHandler"] = set()


def broadcast_guardian_alert(snapshot: CallRiskSnapshot, caller_label: str) -> None:
    """Push high/critical threat events in real time to connected guardians."""
    if snapshot.threat_level not in ("HIGH", "CRITICAL"):
        return

    payload = json.dumps(
        {
            "type": "guardian_alert",
            "caller": caller_label,
            "overall_risk": round(snapshot.overall_risk, 1),
            "threat_level": snapshot.threat_level,
            "recommendation": snapshot.recommendation,
            "red_flags": snapshot.nlp.red_flags,
            "synthetic_probability": round(snapshot.acoustic.synthetic_probability, 1),
            "transcript_snippet": snapshot.transcript[-220:],
            "timestamp": snapshot.timestamp,
        }
    )
    stale: list[GuardianWebSocketHandler] = []
    for client in list(GUARDIAN_CLIENTS):
        try:
            client.write_message(payload)
        except Exception:
            stale.append(client)
    for client in stale:
        GUARDIAN_CLIENTS.discard(client)


class HealthHandler(tornado.web.RequestHandler):
    """Lightweight health check endpoint."""

    def get(self) -> None:
        self.set_header("Content-Type", "application/json")
        self.write(
            json.dumps(
                {
                    "status": "ok",
                    "service": "RakshaCall / ScamShield",
                    "active_guardians": len(GUARDIAN_CLIENTS),
                    "timestamp": time.time(),
                }
            )
        )


class CallWebSocketHandler(tornado.websocket.WebSocketHandler):
    """Handles live PCM audio streams and transcript chunks for one call session."""

    def check_origin(self, origin: str) -> bool:
        return True

    def open(self) -> None:
        self.engine = CallRiskEngine(sample_rate=16000)
        self.caller_label = "Unknown Caller (+91-98XXXXXX12)"
        self._last_guardian_push = 0.0
        snapshot = self.engine._build_snapshot()
        self._send_snapshot(snapshot)

    def on_message(self, message: str | bytes) -> None:
        if isinstance(message, bytes):
            snapshot = self.engine.process_audio(message)
            self._send_snapshot(snapshot)
            self._maybe_notify_guardian(snapshot)
            return

        try:
            data = json.loads(message)
        except json.JSONDecodeError:
            self.write_message(json.dumps({"type": "error", "message": "Invalid JSON"}))
            return

        msg_type = data.get("type")
        if msg_type == "transcript":
            text = str(data.get("text", ""))
            if data.get("caller"):
                self.caller_label = str(data["caller"])
            snapshot = self.engine.process_transcript(text)
            self._send_snapshot(snapshot)
            self._maybe_notify_guardian(snapshot, force=True)
        elif msg_type == "caller":
            self.caller_label = str(data.get("caller", self.caller_label))
        elif msg_type == "reset":
            self.engine.reset()
            self._last_guardian_push = 0.0
            self._send_snapshot(self.engine._build_snapshot())
        elif msg_type == "ping":
            self.write_message(json.dumps({"type": "pong"}))

    def _send_snapshot(self, snapshot: CallRiskSnapshot) -> None:
        payload = snapshot.to_dict()
        payload["type"] = "telemetry"
        payload["caller"] = self.caller_label
        self.write_message(json.dumps(payload))

    def _maybe_notify_guardian(
        self, snapshot: CallRiskSnapshot, force: bool = False
    ) -> None:
        now = time.time()
        if snapshot.threat_level in ("HIGH", "CRITICAL") and (
            force or now - self._last_guardian_push >= 2.0
        ):
            self._last_guardian_push = now
            broadcast_guardian_alert(snapshot, self.caller_label)


class GuardianWebSocketHandler(tornado.websocket.WebSocketHandler):
    """Pushes live family/SOC alerts to guardian dashboards."""

    def check_origin(self, origin: str) -> bool:
        return True

    def open(self) -> None:
        GUARDIAN_CLIENTS.add(self)
        self.write_message(
            json.dumps(
                {
                    "type": "guardian_connected",
                    "message": "Guardian SOC Live Feed armed.",
                    "timestamp": time.time(),
                }
            )
        )

    def on_close(self) -> None:
        GUARDIAN_CLIENTS.discard(self)


class IndexHandler(tornado.web.RequestHandler):
    """Serve main RakshaCall web application."""

    def get(self) -> None:
        self.render(os.path.join(FRONTEND_DIR, "index.html"))


def make_app() -> tornado.web.Application:
    return tornado.web.Application(
        [
            (r"/", IndexHandler),
            (r"/api/health", HealthHandler),
            (r"/ws/call", CallWebSocketHandler),
            (r"/ws/guardian", GuardianWebSocketHandler),
            (
                r"/static/(.*)",
                tornado.web.StaticFileHandler,
                {"path": FRONTEND_DIR},
            ),
        ],
        debug=False,
    )


def main() -> None:
    port = int(os.environ.get("PORT", "8080"))
    app = make_app()
    app.listen(port, address="127.0.0.1")
    print(f"RakshaCall / ScamShield running at http://127.0.0.1:{port}")
    tornado.ioloop.IOLoop.current().start()


if __name__ == "__main__":
    main()
