#!/usr/bin/env python3
"""Generate emotional tournament darts caller voice packs for BBQQ Darts via OpenRouter.

Uses:
- OpenRouter `elevenlabs/eleven-v4` for expressive British announcer speech
- OpenRouter `elevenlabs/scribe-v2` for word-level alignment (batch slicing)
- Local FFmpeg for loudness normalization, silence trimming, and lightweight OGG/Opus export

Modes:
  --mode pilot   Generates 10 iconic signature calls + combined showcase MP3 for review
  --mode full    Generates all 172 valid dart scores (0..180) + match calls -> Android assets
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess as sp
import sys
import time
from pathlib import Path

import requests
from dotenv import dotenv_values

PROJECT_ROOT = Path(__file__).resolve().parents[1]
API = "https://openrouter.ai/api/v1/"
IMPOSSIBLE_SCORES = {163, 166, 169, 172, 173, 175, 176, 178, 179}

# Signature calls generated individually for peak dramatic delivery
SIGNATURE_CALLS: dict[str, dict] = {
    "000": {
        "text": "[sighs] No score...",
        "stability": 0.30,
        "similarity_boost": 0.70,
        "style": 0.55,
    },
    "bust": {
        "text": "[disappointed] Oh... bust!",
        "stability": 0.30,
        "similarity_boost": 0.70,
        "style": 0.60,
    },
    "011": {
        "text": "[sighs] Eleven...",
        "stability": 0.25,
        "similarity_boost": 0.70,
        "style": 0.65,
    },
    "026": {
        "text": "[sighs] Twenty-six...",
        "stability": 0.28,
        "similarity_boost": 0.70,
        "style": 0.60,
    },
    "060": {
        "text": "Sixty!",
        "stability": 0.45,
        "similarity_boost": 0.70,
        "style": 0.40,
    },
    "100": {
        "text": "[excited] One hundred!",
        "stability": 0.35,
        "similarity_boost": 0.70,
        "style": 0.65,
    },
    "140": {
        "text": "[excited] One hundred and forty!!",
        "stability": 0.30,
        "similarity_boost": 0.70,
        "style": 0.75,
    },
    "180": {
        "text": "[shouting] ONE HUNDRED AND EIIIIGHTY!!",
        "stability": 0.20,
        "similarity_boost": 0.70,
        "style": 0.90,
    },
    "game_on": {
        "text": "[excited] Game on!",
        "stability": 0.35,
        "similarity_boost": 0.70,
        "style": 0.70,
    },
    "leg_won": {
        "text": "[excited] Game shot, and the leg!",
        "stability": 0.35,
        "similarity_boost": 0.70,
        "style": 0.70,
    },
    "set_won": {
        "text": "[excited] Game shot, and the set!",
        "stability": 0.30,
        "similarity_boost": 0.70,
        "style": 0.80,
    },
    "match_won": {
        "text": "[shouting] Game shot, and the MATCH!!",
        "stability": 0.25,
        "similarity_boost": 0.70,
        "style": 0.85,
    },
}

PILOT_KEYS = ["000", "bust", "011", "026", "060", "100", "140", "180", "game_on", "match_won"]


def get_api_key() -> str:
    env = dotenv_values(PROJECT_ROOT / ".env")
    key = env.get("OPENROUTER_API_KEY")
    if not key:
        raise SystemExit("Missing OPENROUTER_API_KEY in .env")
    return key


def check_balance(key: str) -> tuple[float, float]:
    resp = requests.get(
        API + "key",
        headers={"Authorization": f"Bearer {key}"},
        timeout=30,
    )
    resp.raise_for_status()
    data = resp.json()["data"]
    rem = float(data.get("limit_remaining") or 0.0)
    usage = float(data.get("usage") or 0.0)
    return rem, usage


def synthesize_tts(
    key: str,
    text: str,
    voice: str,
    stability: float,
    similarity_boost: float,
    style: float,
    out_mp3: Path,
) -> None:
    payload = {
        "model": "elevenlabs/eleven-v4",
        "voice": voice,
        "input": text,
        "response_format": "mp3",
        "provider": {
            "options": {
                "elevenlabs": {
                    "voice_settings": {
                        "stability": stability,
                        "similarity_boost": similarity_boost,
                        "style": style,
                    },
                    "language_code": "en",
                }
            }
        },
    }
    resp = requests.post(
        API + "audio/speech",
        headers={"Authorization": f"Bearer {key}"},
        json=payload,
        timeout=120,
    )
    if not resp.ok:
        raise SystemExit(f"TTS failed ({resp.status_code}): {resp.text[:500]}")
    out_mp3.parent.mkdir(parents=True, exist_ok=True)
    out_mp3.write_bytes(resp.content)


def transcribe_check(key: str, mp3_path: Path) -> dict:
    with mp3_path.open("rb") as f:
        resp = requests.post(
            API + "audio/transcriptions",
            headers={"Authorization": f"Bearer {key}"},
            files={"file": (mp3_path.name, f, "audio/mpeg")},
            data={
                "model": "elevenlabs/scribe-v2",
                "language": "en",
                "response_format": "verbose_json",
                "timestamp_granularities[]": "word",
            },
            timeout=120,
        )
    if not resp.ok:
        raise SystemExit(f"Scribe failed ({resp.status_code}): {resp.text[:500]}")
    return resp.json()


def convert_to_clean_ogg(src_mp3: Path, dst_ogg: Path, start_sec: float | None = None, end_sec: float | None = None) -> None:
    dst_ogg.parent.mkdir(parents=True, exist_ok=True)
    cmd = ["ffmpeg", "-y", "-v", "error"]
    if start_sec is not None:
        cmd += ["-ss", f"{max(0.0, start_sec):.3f}"]
    cmd += ["-i", str(src_mp3)]
    if end_sec is not None and start_sec is not None:
        cmd += ["-t", f"{max(0.12, end_sec - start_sec):.3f}"]
    # Trim leading/trailing dead silence, normalize loudness to -14 LUFS for clear phone speaker playback
    af = (
        "silenceremove=start_periods=1:start_silence=0.02:start_threshold=-42dB,"
        "areverse,silenceremove=start_periods=1:start_silence=0.05:start_threshold=-42dB,areverse,"
        "loudnorm=I=-14:TP=-1.5:LRA=11"
    )
    cmd += [
        "-af", af,
        "-ac", "1",
        "-ar", "48000",
        "-c:a", "libopus",
        "-b:a", "48k",
        str(dst_ogg),
    ]
    sp.run(cmd, check=True)


def number_to_words(n: int) -> str:
    ones = [
        "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen",
    ]
    tens = ["", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"]
    if n < 20:
        return ones[n]
    if n < 100:
        t, r = divmod(n, 10)
        return tens[t] if r == 0 else f"{tens[t]}-{ones[r].lower()}"
    rem = n - 100
    if rem == 0:
        return "One hundred"
    return f"One hundred and {number_to_words(rem).lower()}"


def build_showcase(clips: list[Path], out_mp3: Path) -> None:
    """Concatenate pilot clips with 0.6s pauses into one easy-to-listen showcase MP3."""
    filter_parts = []
    inputs = []
    for i, clip in enumerate(clips):
        inputs += ["-i", str(clip)]
        filter_parts.append(f"[{i}:a]apad=pad_dur=0.65[a{i}]")
    concat_in = "".join(f"[a{i}]" for i in range(len(clips)))
    filter_parts.append(f"{concat_in}concat=n={len(clips)}:v=0:a=1[out]")
    cmd = [
        "ffmpeg", "-y", "-v", "error",
        *inputs,
        "-filter_complex", ";".join(filter_parts),
        "-map", "[out]",
        "-c:a", "libmp3lame",
        "-b:a", "192k",
        str(out_mp3),
    ]
    sp.run(cmd, check=True)


def run_pilot(voice: str, pack_id: str) -> None:
    key = get_api_key()
    rem_before, usage_before = check_balance(key)
    print(f"[OpenRouter] Before pilot: remaining=${rem_before:.4f} | usage=${usage_before:.4f}", flush=True)

    work_dir = PROJECT_ROOT / "voice_work" / pack_id
    raw_dir = work_dir / "raw_pilot"
    ogg_dir = work_dir / "pilot_ogg"
    raw_dir.mkdir(parents=True, exist_ok=True)
    ogg_dir.mkdir(parents=True, exist_ok=True)

    oggs: list[Path] = []
    for call_id in PILOT_KEYS:
        spec = SIGNATURE_CALLS[call_id]
        mp3_path = raw_dir / f"{call_id}.mp3"
        ogg_path = ogg_dir / f"{call_id}.ogg"
        if not mp3_path.exists():
            print(f"  Synthesizing {call_id}: {spec['text']}", flush=True)
            synthesize_tts(
                key=key,
                text=spec["text"],
                voice=voice,
                stability=spec["stability"],
                similarity_boost=spec["similarity_boost"],
                style=spec["style"],
                out_mp3=mp3_path,
            )
        convert_to_clean_ogg(mp3_path, ogg_path)
        oggs.append(ogg_path)

    # Build one combined showcase MP3 so the user can review all 10 clips back-to-back
    showcase = work_dir / f"pilot_showcase_{pack_id}.mp3"
    build_showcase(oggs, showcase)

    # Spot-check transcript of showcase via scribe-v2 to confirm bracket tags weren't spoken aloud
    transcript_json = transcribe_check(key, showcase)
    (work_dir / "pilot_transcript.json").write_text(
        json.dumps(transcript_json, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )

    rem_after, usage_after = check_balance(key)
    spent = usage_after - usage_before
    total_ogg_kb = sum(p.stat().st_size for p in oggs) / 1024.0
    print(f"\n[Pilot Complete]")
    print(f"  Transcript check: {transcript_json.get('text', '')}")
    print(f"  Pilot OGG total size: {total_ogg_kb:.1f} KB ({len(oggs)} files)")
    print(f"  Showcase MP3: {showcase}")
    print(f"  Spent: ${spent:.4f} USD | Remaining: ${rem_after:.4f} USD", flush=True)


def norm_word(w: str) -> str:
    return "".join(ch.lower() for ch in w if ch.isalnum())


def extract_words(text: str) -> list[str]:
    return [norm_word(t) for t in re.findall(r"[A-Za-z0-9]+", text) if norm_word(t)]


def run_full(voice: str, pack_id: str) -> None:
    key = get_api_key()
    rem_before, usage_before = check_balance(key)
    print(f"[OpenRouter] Before full generation: remaining=${rem_before:.4f} | usage=${usage_before:.4f}", flush=True)

    work_dir = PROJECT_ROOT / "voice_work" / pack_id
    raw_sig = work_dir / "raw_pilot"
    raw_batch = work_dir / "raw_batches"
    assets_dir = PROJECT_ROOT / "app/src/main/assets/voice_packs" / pack_id
    raw_sig.mkdir(parents=True, exist_ok=True)
    raw_batch.mkdir(parents=True, exist_ok=True)
    assets_dir.mkdir(parents=True, exist_ok=True)

    # 1. Generate all signature calls individually (reuse pilot MP3s if present!)
    for call_id, spec in SIGNATURE_CALLS.items():
        mp3_path = raw_sig / f"{call_id}.mp3"
        ogg_path = assets_dir / f"{call_id}.ogg"
        if not mp3_path.exists():
            print(f"  [Sig] Synthesizing {call_id}: {spec['text']}", flush=True)
            synthesize_tts(
                key=key,
                text=spec["text"],
                voice=voice,
                stability=spec["stability"],
                similarity_boost=spec["similarity_boost"],
                style=spec["style"],
                out_mp3=mp3_path,
            )
        convert_to_clean_ogg(mp3_path, ogg_path)

    # 2. Group remaining valid scores (1..177 minus signature & impossible) into emotional tiers
    sig_nums = {int(k) for k in SIGNATURE_CALLS if k.isdigit()}
    all_remaining = [n for n in range(1, 181) if n not in IMPOSSIBLE_SCORES and n not in sig_nums]

    tiers = [
        ("low_sad", [n for n in all_remaining if n <= 29], 0.30, 0.55, lambda w: f"{w}..."),
        ("mid_steady", [n for n in all_remaining if 30 <= n <= 59], 0.50, 0.30, lambda w: f"{w}."),
        ("good_upbeat", [n for n in all_remaining if 60 <= n <= 99], 0.42, 0.45, lambda w: f"{w}!"),
        ("ton_excited", [n for n in all_remaining if 100 <= n <= 139], 0.35, 0.65, lambda w: f"{w}!"),
        ("arena_hype", [n for n in all_remaining if n >= 140], 0.28, 0.80, lambda w: f"{w}!!"),
    ]

    chunk_size = 15
    for tier_name, nums, stability, style, fmt in tiers:
        for chunk_idx in range(0, len(nums), chunk_size):
            chunk = nums[chunk_idx : chunk_idx + chunk_size]
            batch_name = f"{tier_name}_{chunk_idx // chunk_size:02d}"
            mp3_path = raw_batch / f"{batch_name}.mp3"
            align_path = raw_batch / f"{batch_name}.json"

            # Check if all oggs in this chunk already exist
            if all((assets_dir / f"{n:03d}.ogg").exists() for n in chunk):
                continue

            phrase_lines = [fmt(number_to_words(n)) for n in chunk]
            # Clear separation so TTS pauses cleanly between each score
            batch_text = "\n\n".join(phrase_lines)

            if not mp3_path.exists():
                print(f"  [Batch {batch_name}] Generating {len(chunk)} numbers ({chunk[0]}..{chunk[-1]})...", flush=True)
                synthesize_tts(
                    key=key,
                    text=batch_text,
                    voice=voice,
                    stability=stability,
                    similarity_boost=0.70,
                    style=style,
                    out_mp3=mp3_path,
                )

            if not align_path.exists():
                print(f"  [Batch {batch_name}] Aligning via scribe-v2...", flush=True)
                align = transcribe_check(key, mp3_path)
                align_path.write_text(json.dumps(align, indent=2, ensure_ascii=False), encoding="utf-8")
            else:
                align = json.loads(align_path.read_text(encoding="utf-8"))

            slice_batch(mp3_path, align, chunk, assets_dir, key, voice, stability, style, fmt)

    # Write manifest
    manifest = {
        "id": pack_id,
        "displayName": "Tournament Caller (George)",
        "voice": voice,
        "filesCount": len(list(assets_dir.glob("*.ogg"))),
    }
    (assets_dir / "pack.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    rem_after, usage_after = check_balance(key)
    spent = usage_after - usage_before
    total_mb = sum(p.stat().st_size for p in assets_dir.glob("*.ogg")) / (1024.0 * 1024.0)
    print(f"\n[Full Pack Complete]")
    print(f"  Output: {assets_dir}")
    print(f"  Files: {manifest['filesCount']} OGG files ({total_mb:.2f} MB)")
    print(f"  Spent: ${spent:.4f} USD | Remaining: ${rem_after:.4f} USD", flush=True)


def slice_batch(
    mp3_path: Path,
    align: dict,
    chunk: list[int],
    assets_dir: Path,
    key: str,
    voice: str,
    stability: float,
    style: float,
    fmt,
) -> None:
    words_raw = align.get("words", [])
    aligned = [
        {
            "norm": norm_word(w.get("word", "")),
            "start": float(w["start"]),
            "end": float(w["end"]),
        }
        for w in words_raw
        if w.get("type") != "audio_event" and norm_word(w.get("word", "")) and "start" in w and "end" in w
    ]

    # Sequential matching supporting BOTH digit tokens ("140") and spoken words ("one", "hundred", "and", "forty")
    spans: list[tuple[int, float, float] | None] = []
    cursor = 0
    for n in chunk:
        digit_str = str(n)
        expected_words = extract_words(number_to_words(n))
        first_w = expected_words[0]
        last_w = expected_words[-1]
        found_start = None
        found_end = None

        search_hi = min(len(aligned), cursor + 8)
        for i in range(cursor, search_hi):
            tok = aligned[i]["norm"]
            # Case 1: Scribe transcribed the number directly as digits ("26", "140", etc.)
            if tok == digit_str:
                found_start = aligned[i]["start"]
                found_end = aligned[i]["end"]
                cursor = i + 1
                break
            # Case 2: Scribe split e.g. "100" + "and" + "40" (rare, handle cleanly)
            if n >= 100 and tok in ("100", "one"):
                rem_str = str(n - 100)
                rem_words = extract_words(number_to_words(n - 100))
                for k in range(i + 1, min(len(aligned), i + 5)):
                    if aligned[k]["norm"] == rem_str or aligned[k]["norm"] == rem_words[-1]:
                        found_start = aligned[i]["start"]
                        found_end = aligned[k]["end"]
                        cursor = k + 1
                        break
                if found_start is not None:
                    break
            # Case 3: Scribe transcribed as English words ("one", "two", "twenty", "six")
            if tok == first_w:
                if len(expected_words) == 1:
                    found_start = aligned[i]["start"]
                    found_end = aligned[i]["end"]
                    cursor = i + 1
                    break
                for k in range(i + 1, min(len(aligned), i + len(expected_words) + 2)):
                    if aligned[k]["norm"] == last_w:
                        found_start = aligned[i]["start"]
                        found_end = aligned[k]["end"]
                        cursor = k + 1
                        break
                if found_start is not None:
                    break

        if found_start is not None and found_end is not None:
            spans.append((n, found_start, found_end))
        else:
            spans.append(None)

    matched = sum(1 for s in spans if s is not None)
    print(f"    Aligned {matched}/{len(chunk)} numbers in {mp3_path.name}", flush=True)

    for idx, entry in enumerate(spans):
        n = chunk[idx]
        ogg_path = assets_dir / f"{n:03d}.ogg"
        if entry is None:
            print(f"    [Fallback single] Re-generating {n} directly...", flush=True)
            tmp_mp3 = mp3_path.parent / f"single_{n:03d}.mp3"
            if not tmp_mp3.exists():
                synthesize_tts(key, fmt(number_to_words(n)), voice, stability, 0.70, style, tmp_mp3)
            convert_to_clean_ogg(tmp_mp3, ogg_path)
            continue

        _, start_s, end_s = entry
        prev_end = spans[idx - 1][2] if idx > 0 and spans[idx - 1] is not None else 0.0
        next_start = spans[idx + 1][1] if idx + 1 < len(spans) and spans[idx + 1] is not None else end_s + 0.40

        pad_before = min(0.08, max(0.0, (start_s - prev_end) * 0.45))
        pad_after = min(0.20, max(0.03, (next_start - end_s) * 0.45))
        convert_to_clean_ogg(mp3_path, ogg_path, start_s - pad_before, end_s + pad_after)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=["pilot", "full"], default="pilot")
    parser.add_argument("--voice", default="george")
    parser.add_argument("--pack", default="tournament_george")
    args = parser.parse_args()

    if args.mode == "pilot":
        run_pilot(args.voice, args.pack)
    else:
        run_full(args.voice, args.pack)


if __name__ == "__main__":
    main()
