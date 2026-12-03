"""Real-time multilingual (English + Hinglish/Hindi) scam intent detector."""

from dataclasses import dataclass, field
import re


@dataclass(frozen=True)
class ScamRule:
    """Weighted pattern rule for real-time call transcript analysis."""

    category: str
    weight: float
    label: str
    patterns: tuple[str, ...]


SCAM_RULES: tuple[ScamRule, ...] = (
    ScamRule(
        category="digital_arrest",
        weight=28.0,
        label="Fake Law Enforcement / Digital Arrest",
        patterns=(
            r"\bdigital arrest\b",
            r"\bcbi\b",
            r"\btrai\b",
            r"\bncb\b",
            r"\benforcement directorate\b",
            r"\bcyber\s*crime\b",
            r"\bcustoms\b",
            r"\bfedex\b",
            r"\bmoney laundering\b",
            r"\barrest warrant\b",
            r"\bpolice case\b",
            r"\bfir\b",
            r"\bsupreme court\b",
            r"\bmumbai police\b",
            r"\bparcel\b.*\bdrugs\b",
            r"\baadhaar\b.*\b(link|block|suspend|misuse)\b",
            r"\bsim\b.*\b(block|disconnect|illegal)\b",
            r"\bvideo call\b.*\b(stay|on rakh|disconnect mat)\b",
        ),
    ),
    ScamRule(
        category="credential_extortion",
        weight=32.0,
        label="OTP / Banking Credential / Remote Access Request",
        patterns=(
            r"\botp\b",
            r"\bupi\s*pin\b",
            r"\bcvv\b",
            r"\batm\s*pin\b",
            r"\banydesk\b",
            r"\bteamviewer\b",
            r"\brustdesk\b",
            r"\bscreen\s*shar(e|ing)\b",
            r"\bkyc\b.*\b(update|expire|suspend|block)\b",
            r"\baccount\b.*\b(freeze|block|suspend|verify)\b",
            r"\bqr\s*code\b.*\b(scan|receive|paisa)\b",
            r"\bverification\s*amount\b",
            r"\bsafe\s*custody\b.*\b(transfer|account)\b",
            r"\brbi\b.*\b(account|verify|deposit)\b",
        ),
    ),
    ScamRule(
        category="coercion_secrecy",
        weight=22.0,
        label="High Urgency / Isolation / Secrecy Pressure",
        patterns=(
            r"\bimmediately\b",
            r"\bwithin\s*\d+\s*(minute|min|hour|ghante)\b",
            r"\bturant\b",
            r"\babhi\s*ke\s*abhi\b",
            r"\bjaldi\b",
            r"\bdon'?t\s*tell\s*anyone\b",
            r"\bkisi\s*ko\s*(mat\s*batana|nahi\s*batana)\b",
            r"\bdisconnect\s*(mat|nahi|don'?t)\b",
            r"\bphone\s*mat\s*katna\b",
            r"\bconfidential\b",
            r"\bjail\b",
            r"\bpolice\s*(bhej|aa\s*rahi)\b",
        ),
    ),
    ScamRule(
        category="relative_emergency",
        weight=26.0,
        label="Impersonated Family Emergency / Urgent UPI",
        patterns=(
            r"\b(accident|hospital|icu|emergency)\b.*\b(paisa|paise|money|upi|transfer|bhej)\b",
            r"\b(paisa|paise|money|upi|transfer|bhej)\b.*\b(accident|hospital|icu|emergency)\b",
            r"\bmera\s*phone\s*(kho|chori|toot)\b",
            r"\bnaya\s*number\b.*\b(bhej|transfer|upi)\b",
            r"\bbeta\b.*\b(police|station|arrest|paisa)\b",
        ),
    ),
)

SAFE_CONTEXT_PATTERNS: tuple[str, ...] = (
    r"\bnever\s*ask\s*for\s*otp\b",
    r"\bdo\s*not\s*share\s*otp\b",
    r"\bvisit\s*your\s*nearest\s*branch\b",
    r"\bthanks\s*for\s*calling\b",
)


@dataclass
class NlpAnalysis:
    """Result of scanning accumulated live transcript text."""

    nlp_risk_score: float
    matched_categories: list[str] = field(default_factory=list)
    matched_phrases: list[str] = field(default_factory=list)
    red_flags: list[str] = field(default_factory=list)

    def to_dict(self) -> dict:
        return {
            "nlp_risk_score": round(self.nlp_risk_score, 1),
            "matched_categories": self.matched_categories,
            "matched_phrases": self.matched_phrases,
            "red_flags": self.red_flags,
        }


class ScamScriptDetector:
    """Stateful real-time transcript analyzer over a sliding call history."""

    def __init__(self) -> None:
        self._transcript_chunks: list[str] = []

    def reset(self) -> None:
        """Reset conversation state for a fresh call."""
        self._transcript_chunks.clear()

    def add_chunk(self, text: str) -> NlpAnalysis:
        """Append a live transcript segment and evaluate full call context."""
        cleaned = (text or "").strip()
        if cleaned:
            self._transcript_chunks.append(cleaned)
        return self.analyze_text(" ".join(self._transcript_chunks))

    def analyze_text(self, full_text: str) -> NlpAnalysis:
        """Score transcript text against Indian scam script & coercion patterns."""
        if not full_text.strip():
            return NlpAnalysis(nlp_risk_score=0.0)

        lowered = full_text.lower()
        total_score = 0.0
        matched_categories: list[str] = []
        matched_phrases: list[str] = []
        red_flags: list[str] = []

        for rule in SCAM_RULES:
            rule_hits: list[str] = []
            for pattern in rule.patterns:
                for match in re.finditer(pattern, lowered):
                    phrase = match.group(0).strip()
                    if phrase and phrase not in rule_hits:
                        rule_hits.append(phrase)
                    if phrase and phrase not in matched_phrases:
                        matched_phrases.append(phrase)

            if rule_hits:
                matched_categories.append(rule.category)
                red_flags.append(rule.label)
                # Base rule weight + diminishing bonus for repeated distinct cues
                bonus = min(14.0, (len(rule_hits) - 1) * 5.0)
                total_score += rule.weight + bonus

        # Multi-tactic synergy bonus (e.g. Fake Police + Urgency/OTP together)
        if len(matched_categories) >= 2:
            total_score += 12.0 * (len(matched_categories) - 1)

        # Reduce false positives on standard bank safety disclaimers
        for safe_pat in SAFE_CONTEXT_PATTERNS:
            if re.search(safe_pat, lowered):
                total_score = max(0.0, total_score - 15.0)

        clamped = float(max(0.0, min(100.0, total_score)))
        return NlpAnalysis(
            nlp_risk_score=clamped,
            matched_categories=matched_categories,
            matched_phrases=matched_phrases[:12],
            red_flags=red_flags,
        )

    @property
    def full_transcript(self) -> str:
        return " ".join(self._transcript_chunks)
