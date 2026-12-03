# RakshaCall / ScamShield

**Real-Time AI Voice-Clone & Digital Arrest Scam Detection System**

> Built for College Innovation Carnival — runs 100% locally with zero internet dependency on stage, real-time WebSocket audio + transcript streaming, `numpy`-powered acoustic vocoder/synthetic-voice DSP analysis, and multilingual (English + Hinglish/Hindi) scam intent detection.

---

## Project Structure

```text
RakshaCall/
├── .vscode/
│   ├── launch.json         # Press F5 in VS Code to run & debug server
│   └── tasks.json          # One-click "Start RakshaCall Server" task
├── backend/
│   ├── __init__.py
│   ├── audio_analyzer.py   # Real-time NumPy FFT acoustic & synthetic-voice DSP
│   ├── nlp_detector.py     # Real-time Hinglish/English scam script & urgency engine
│   └── risk_engine.py      # Multi-signal fusion (Acoustic + Behavioral + Acoustic-NLP)
├── frontend/
│   ├── index.html          # Main RakshaCall Live Shield + Stage Simulator + Guardian View
│   ├── styles.css          # Dark cyber-defense glassmorphic UI
│   └── app.js              # WebSocket audio streamer, Canvas waveform/FFT, Speech API
├── tests/
│   └── test_engine.py      # Automated verification tests for DSP & scam risk scoring
├── server.py               # Tornado HTTP + WebSocket real-time server
└── requirements.txt        # Python dependencies (tornado, numpy)
```

---

## How to Open & Run in VS Code

1. Open VS Code -> **File -> Open Folder...** -> Select `RakshaCall` (`/Users/deepak/Downloads/Club_manegement/RakshaCall`).
2. Open Terminal in VS Code (`Ctrl + ~`) and run:
   ```bash
   python3 server.py
   ```
   *(Or press **F5** in VS Code using the included launch configuration!)*
3. Open **http://localhost:8080** in Google Chrome (recommended for live Microphone + Speech Recognition) or VS Code's Simple Browser.

---

## Stage Demo Guide (For Judges)

1. **Live Mic Mode:** Click **Start Live Mic Shield**, speak a normal greeting -> stays **SAFE (Green)**. Now speak a scam phrase like *"I am calling from CBI, your Aadhaar is linked to money laundering, stay on video call, share OTP"* -> Risk meter spikes to **CRITICAL (Red)** in real time with highlighted triggers!
2. **Real-Time Synthetic Audio Test:** Click **Inject Synthetic Voice Probe** to send an actual synthesized vocoder-like audio tone stream through the WebSocket DSP pipeline and watch the **Spectral Flatness & AI Voice Probability** jump live.
3. **1-Click Stage Scenarios:** If the hall is noisy, click any scenario pill (**Digital Arrest**, **AI Relative Clone**, **KYC/OTP Freeze**, **Safe Bank Call**) to stream realistic timed audio + transcript chunks over WebSocket.
4. **Guardian Alert Feed:** Switch to or watch the right-hand **Family Guardian & Bank SOC Feed** — critical threats trigger instant live alerts with call-termination recommendations.
