(() => {
  const wsProto = location.protocol === "https:" ? "wss" : "ws";
  let callWs = null;
  let guardianWs = null;

  let isMicActive = false;
  let audioCtx = null;
  let micStream = null;
  let processorNode = null;
  let speechRec = null;
  let scenarioTimer = null;
  let lastChimeTime = 0;
  let alertCounter = 0;

  // DOM references
  const wsStatus = document.getElementById("wsStatus");
  const wsStatusText = document.getElementById("wsStatusText");
  const callerLabel = document.getElementById("callerLabel");
  const threatBadge = document.getElementById("threatBadge");
  const overallRiskVal = document.getElementById("overallRiskVal");
  const nlpScoreVal = document.getElementById("nlpScoreVal");
  const synthScoreVal = document.getElementById("synthScoreVal");
  const gaugeArc = document.getElementById("gaugeArc");
  const speechIndicator = document.getElementById("speechIndicator");
  const rmsVal = document.getElementById("rmsVal");
  const flatnessVal = document.getElementById("flatnessVal");
  const pitchVal = document.getElementById("pitchVal");
  const hfVal = document.getElementById("hfVal");
  const banner = document.getElementById("recommendationBanner");
  const bannerTitle = document.getElementById("bannerTitle");
  const bannerText = document.getElementById("bannerText");
  const killCallBtn = document.getElementById("killCallBtn");
  const redFlagsContainer = document.getElementById("redFlagsContainer");
  const transcriptBox = document.getElementById("transcriptBox");
  const manualForm = document.getElementById("manualForm");
  const manualInput = document.getElementById("manualInput");
  const micBtn = document.getElementById("micBtn");
  const micBtnText = document.getElementById("micBtnText");
  const micBtnIcon = document.getElementById("micBtnIcon");
  const synthProbeBtn = document.getElementById("synthProbeBtn");
  const resetBtn = document.getElementById("resetBtn");
  const soundToggle = document.getElementById("soundToggle");
  const guardianFeed = document.getElementById("guardianFeed");
  const alertCount = document.getElementById("alertCount");
  const upiLockState = document.getElementById("upiLockState");
  const canvas = document.getElementById("spectrumCanvas");
  const ctx = canvas.getContext("2d");

  const SCENARIOS = {
    safe_bank: {
      caller: "HDFC Official Support (Verified)",
      syntheticAudio: false,
      lines: [
        "Hello sir, this is an informational reminder regarding your upcoming credit card statement.",
        "Please note we never ask for OTP, CVV, or UPI PIN over any phone call.",
        "You can visit your nearest branch or use the official mobile app. Thanks for calling."
      ]
    },
    digital_arrest: {
      caller: "+91-92140-88319 (Suspected VoIP)",
      syntheticAudio: false,
      lines: [
        "I am Inspector Sharma calling from CBI Mumbai Cyber Crime branch.",
        "Your Aadhaar card is linked to a FedEx parcel containing drugs and money laundering.",
        "An arrest warrant has been issued. Stay on video call, this is a digital arrest.",
        "Do not disconnect or tell anyone, transfer verification amount to safe custody account immediately."
      ]
    },
    ai_relative: {
      caller: "+91-70112-44901 (AI Voice Clone Alert)",
      syntheticAudio: true,
      lines: [
        "Papa mera abhi bada accident ho gaya hai, main hospital ICU ke bahar hu.",
        "Mera phone toot gaya hai isliye naya number se call kar raha hu.",
        "Doctor urgent admission maang rahe hain, turant 25000 UPI transfer bhej do abhi ke abhi."
      ]
    },
    kyc_anydesk: {
      caller: "+91-88902-11044 (Unverified)",
      syntheticAudio: false,
      lines: [
        "Sir your bank KYC has expired and your account will freeze within 10 minutes.",
        "Download AnyDesk screen share app immediately so we can verify your account.",
        "Tell me the 6 digit OTP and scan the QR code to receive your verification refund."
      ]
    }
  };

  function connectCallSocket() {
    callWs = new WebSocket(`${wsProto}://${location.host}/ws/call`);
    callWs.binaryType = "arraybuffer";

    callWs.onopen = () => {
      wsStatus.className = "status-pill status-live";
      wsStatusText.textContent = "WebSocket: LIVE";
    };

    callWs.onmessage = (event) => {
      const data = JSON.parse(event.data);
      if (data.type === "telemetry") {
        renderTelemetry(data);
      }
    };

    callWs.onclose = () => {
      wsStatus.className = "status-pill status-error";
      wsStatusText.textContent = "Reconnecting...";
      setTimeout(connectCallSocket, 1500);
    };
  }

  function connectGuardianSocket() {
    guardianWs = new WebSocket(`${wsProto}://${location.host}/ws/guardian`);
    guardianWs.onmessage = (event) => {
      const data = JSON.parse(event.data);
      if (data.type === "guardian_alert") {
        prependGuardianAlert(data);
      }
    };
    guardianWs.onclose = () => setTimeout(connectGuardianSocket, 2000);
  }

  function renderTelemetry(data) {
    const risk = Math.round(data.overall_risk || 0);
    const level = data.threat_level || "SAFE";
    const acoustic = data.acoustic || {};
    const nlp = data.nlp || {};

    callerLabel.textContent = data.caller || "Unknown Caller";
    overallRiskVal.textContent = risk;
    nlpScoreVal.textContent = `${Math.round(nlp.nlp_risk_score || 0)}%`;
    synthScoreVal.textContent = `${Math.round(acoustic.synthetic_probability || 0)}%`;

    // Update arc gauge (total length = 220)
    const offset = 220 - (220 * Math.min(100, risk)) / 100;
    gaugeArc.style.strokeDashoffset = offset.toFixed(1);
    gaugeArc.style.stroke = levelColor(level);

    // Threat badge & banner
    threatBadge.textContent = level;
    threatBadge.className = `threat-badge threat-${level.toLowerCase()}`;
    banner.className = `banner banner-${level.toLowerCase()}`;
    bannerTitle.textContent =
      level === "SAFE"
        ? "Shield Active — Monitoring Stream"
        : `${level} THREAT DETECTED (${risk}%)`;
    bannerText.textContent = data.recommendation || "";

    if (level === "CRITICAL") {
      killCallBtn.classList.remove("hidden");
      upiLockState.textContent = "AUTO-LOCKED";
      upiLockState.style.color = "#f87171";
      maybePlayChime();
    } else {
      killCallBtn.classList.add("hidden");
    }

    // Acoustic telemetry
    speechIndicator.textContent = acoustic.is_speech ? "SPEECH ACTIVE" : "IDLE";
    speechIndicator.className = acoustic.is_speech ? "mini-pill mini-live" : "mini-pill";
    rmsVal.textContent = `${(acoustic.rms_db ?? -80).toFixed(1)} dB`;
    flatnessVal.textContent = (acoustic.spectral_flatness ?? 0).toFixed(2);
    pitchVal.textContent = (acoustic.pitch_stability ?? 0).toFixed(2);
    hfVal.textContent = (acoustic.high_freq_cutoff_ratio ?? 0).toFixed(3);

    drawSpectrum(acoustic.spectrum_bins || [], level);

    // Red flag chips
    redFlagsContainer.innerHTML = "";
    (nlp.red_flags || []).forEach((flag) => {
      const chip = document.createElement("span");
      chip.className = "flag-chip";
      chip.textContent = flag;
      redFlagsContainer.appendChild(chip);
    });

    // Transcript with highlighted matched phrases
    if (data.transcript) {
      transcriptBox.innerHTML = highlightTranscript(
        data.transcript,
        nlp.matched_phrases || []
      );
      transcriptBox.scrollTop = transcriptBox.scrollHeight;
    } else {
      transcriptBox.innerHTML =
        '<span class="placeholder">Waiting for live speech, synthetic probe, or stage scenario...</span>';
    }
  }

  function levelColor(level) {
    if (level === "CRITICAL") return "#ef4444";
    if (level === "HIGH") return "#f97316";
    if (level === "SUSPICIOUS") return "#f59e0b";
    return "#10b981";
  }

  function highlightTranscript(text, phrases) {
    let escaped = text
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
    const sorted = [...phrases].sort((a, b) => b.length - a.length);
    sorted.forEach((p) => {
      const safePat = p.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      escaped = escaped.replace(
        new RegExp(`(${safePat})`, "gi"),
        '<mark class="scam-hit">$1</mark>'
      );
    });
    return escaped;
  }

  function drawSpectrum(bins, level) {
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    const count = Math.max(bins.length, 24);
    const gap = 5;
    const barW = (w - gap * (count + 1)) / count;
    const color = levelColor(level);

    for (let i = 0; i < count; i++) {
      const val = bins[i] || 0.04;
      const barH = Math.max(4, val * (h - 18));
      const x = gap + i * (barW + gap);
      const y = h - barH - 6;

      ctx.fillStyle = color;
      ctx.globalAlpha = 0.35 + val * 0.65;
      ctx.fillRect(x, y, barW, barH);
    }
    ctx.globalAlpha = 1.0;
  }

  function prependGuardianAlert(alert) {
    const empty = guardianFeed.querySelector(".empty-feed");
    if (empty) empty.remove();

    alertCounter += 1;
    alertCount.textContent = String(alertCounter);

    const item = document.createElement("div");
    item.className = `alert-item ${alert.threat_level === "HIGH" ? "high" : ""}`;
    const timeStr = new Date((alert.timestamp || Date.now() / 1000) * 1000).toLocaleTimeString();
    const flags = (alert.red_flags || []).join(" • ") || "Acoustic / Voice Anomaly";

    item.innerHTML = `
      <div class="alert-head">
        <span>🚨 ${alert.threat_level} (${alert.overall_risk}%)</span>
        <span>${timeStr}</span>
      </div>
      <div><strong>Caller:</strong> ${escapeHtml(alert.caller)}</div>
      <div><strong>Signals:</strong> ${escapeHtml(flags)} (AI Voice: ${alert.synthetic_probability}%)</div>
      ${alert.transcript_snippet ? `<p class="alert-snippet">"${escapeHtml(alert.transcript_snippet)}"</p>` : ""}
    `;
    guardianFeed.prepend(item);
  }

  function escapeHtml(str) {
    return String(str || "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
  }

  function maybePlayChime() {
    if (!soundToggle.checked) return;
    const now = Date.now();
    if (now - lastChimeTime < 3500) return;
    lastChimeTime = now;

    try {
      const ac = new (window.AudioContext || window.webkitAudioContext)();
      const osc = ac.createOscillator();
      const gain = ac.createGain();
      osc.type = "triangle";
      osc.frequency.setValueAtTime(880, ac.currentTime);
      osc.frequency.setValueAtTime(660, ac.currentTime + 0.12);
      gain.gain.setValueAtTime(0.08, ac.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ac.currentTime + 0.28);
      osc.connect(gain);
      gain.connect(ac.destination);
      osc.start();
      osc.stop(ac.currentTime + 0.3);
    } catch (_) {
      // Ignore autoplay restrictions
    }
  }

  // Downsample Float32 audio buffer to 16kHz Int16 PCM bytes
  function floatTo16kInt16(floatSamples, inputSampleRate) {
    const ratio = inputSampleRate / 16000;
    const outLen = Math.floor(floatSamples.length / ratio);
    const pcm = new Int16Array(outLen);
    for (let i = 0; i < outLen; i++) {
      const idx = Math.min(floatSamples.length - 1, Math.floor(i * ratio));
      const clamped = Math.max(-1, Math.min(1, floatSamples[idx]));
      pcm[i] = clamped < 0 ? clamped * 0x8000 : clamped * 0x7fff;
    }
    return pcm.buffer;
  }

  async function toggleMic() {
    if (isMicActive) {
      stopMic();
      return;
    }
    try {
      micStream = await navigator.mediaDevices.getUserMedia({ audio: true });
      audioCtx = new (window.AudioContext || window.webkitAudioContext)();
      const source = audioCtx.createMediaStreamSource(micStream);
      processorNode = audioCtx.createScriptProcessor(2048, 1, 1);

      processorNode.onaudioprocess = (ev) => {
        if (!callWs || callWs.readyState !== WebSocket.OPEN) return;
        const input = ev.inputBuffer.getChannelData(0);
        callWs.send(floatTo16kInt16(input, audioCtx.sampleRate));
      };

      source.connect(processorNode);
      processorNode.connect(audioCtx.destination);
      startSpeechRecognition();

      isMicActive = true;
      micBtn.classList.add("recording");
      micBtnIcon.textContent = "⏹️";
      micBtnText.textContent = "Stop Live Mic Shield";
    } catch (err) {
      alert("Microphone permission unavailable or blocked. Use Stage Scenarios or Manual Input instead.");
    }
  }

  function stopMic() {
    if (processorNode) processorNode.disconnect();
    if (audioCtx) audioCtx.close();
    if (micStream) micStream.getTracks().forEach((t) => t.stop());
    if (speechRec) {
      try { speechRec.stop(); } catch (_) {}
    }
    isMicActive = false;
    micBtn.classList.remove("recording");
    micBtnIcon.textContent = "🎙️";
    micBtnText.textContent = "Start Live Mic Shield";
  }

  function startSpeechRecognition() {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) return;
    speechRec = new SR();
    speechRec.continuous = true;
    speechRec.interimResults = false;
    speechRec.lang = "en-IN";
    speechRec.onresult = (event) => {
      for (let i = event.resultIndex; i < event.results.length; i++) {
        if (event.results[i].isFinal && callWs && callWs.readyState === WebSocket.OPEN) {
          const txt = event.results[i][0].transcript;
          callWs.send(JSON.stringify({ type: "transcript", text: txt }));
        }
      }
    };
    speechRec.onerror = () => {};
    try { speechRec.start(); } catch (_) {}
  }

  // Generate a synthetic vocoder-like tone burst (monotone harmonics, zero >4kHz energy)
  function sendSyntheticAudioFrames(frames = 6) {
    if (!callWs || callWs.readyState !== WebSocket.OPEN) return;
    const sampleRate = 16000;
    const len = 2048;
    let count = 0;

    const timer = setInterval(() => {
      if (count >= frames || !callWs || callWs.readyState !== WebSocket.OPEN) {
        clearInterval(timer);
        return;
      }
      const pcm = new Int16Array(len);
      for (let i = 0; i < len; i++) {
        const t = i / sampleRate;
        // Strict fixed-pitch harmonics (150 Hz + 300 Hz + 450 Hz) mimicking neural vocoder monotony
        const wave =
          0.42 * Math.sin(2 * Math.PI * 150 * t) +
          0.25 * Math.sin(2 * Math.PI * 300 * t) +
          0.15 * Math.sin(2 * Math.PI * 450 * t);
        pcm[i] = Math.round(wave * 18000);
      }
      callWs.send(pcm.buffer);
      count += 1;
    }, 140);
  }

  function runScenario(key) {
    const sc = SCENARIOS[key];
    if (!sc || !callWs || callWs.readyState !== WebSocket.OPEN) return;
    if (scenarioTimer) clearInterval(scenarioTimer);

    callWs.send(JSON.stringify({ type: "reset" }));
    callWs.send(JSON.stringify({ type: "caller", caller: sc.caller }));

    if (sc.syntheticAudio) {
      sendSyntheticAudioFrames(10);
    }

    let idx = 0;
    const pushNext = () => {
      if (idx >= sc.lines.length) {
        clearInterval(scenarioTimer);
        scenarioTimer = null;
        return;
      }
      callWs.send(
        JSON.stringify({
          type: "transcript",
          caller: sc.caller,
          text: sc.lines[idx]
        })
      );
      idx += 1;
    };

    pushNext();
    scenarioTimer = setInterval(pushNext, 1350);
  }

  function resetCall() {
    if (scenarioTimer) clearInterval(scenarioTimer);
    if (callWs && callWs.readyState === WebSocket.OPEN) {
      callWs.send(JSON.stringify({ type: "reset" }));
    }
    upiLockState.textContent = "STANDBY";
    upiLockState.style.color = "";
  }

  // Event listeners
  micBtn.addEventListener("click", toggleMic);
  synthProbeBtn.addEventListener("click", () => sendSyntheticAudioFrames(8));
  resetBtn.addEventListener("click", resetCall);
  killCallBtn.addEventListener("click", () => {
    alert("Call disconnected & Guardian SMS/UPI Safe-Lock dispatched!");
    resetCall();
  });

  manualForm.addEventListener("submit", (e) => {
    e.preventDefault();
    const txt = manualInput.value.trim();
    if (!txt || !callWs || callWs.readyState !== WebSocket.OPEN) return;
    callWs.send(JSON.stringify({ type: "transcript", text: txt }));
    manualInput.value = "";
  });

  document.querySelectorAll(".scenario-btn").forEach((btn) => {
    btn.addEventListener("click", () => runScenario(btn.dataset.scenario));
  });

  drawSpectrum([], "SAFE");
  connectCallSocket();
  connectGuardianSocket();
})();
