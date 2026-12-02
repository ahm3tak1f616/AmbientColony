#!/usr/bin/env python3
"""
Automated Freesound CC0 + FFmpeg sound pipeline for AmbientColony.

Uses Python 3 standard library modules only. Reads sounds.json dynamically,
runs a progressive multi-query cascade against Freesound API v2 for Creative
Commons 0 foley recordings, filters out non-medieval/mismatched clips via a
title/tag blacklist, applies two-tier loudness normalization (-16 LUFS foley
vs. -22 LUFS ambience) into mono 44.1 kHz OGG Vorbis assets, and generates
SOUNDS_LICENSE.md + tools/sound_pipeline/preview.html.
"""

from __future__ import annotations

import argparse
import array
import base64
import html
import json
import math
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
import wave
from dataclasses import dataclass
from typing import Any


FREESOUND_SEARCH_URL = "https://freesound.org/apiv2/search/text/"
API_REQUEST_DELAY_SEC = 0.55
MAX_RETRIES = 4
TARGET_SAMPLE_RATE = 44100
TARGET_CHANNELS = 1
VORBIS_QUALITY = "5"
FADE_IN_SEC = 0.025
FADE_OUT_SEC = 0.120
MIN_TRIMMED_DURATION_SEC = 0.12

FOLEY_LUFS = -16.0
FOLEY_TRUE_PEAK = -1.5
AMBIENCE_LUFS = -22.0
AMBIENCE_TRUE_PEAK = -2.0
BED_LUFS = -22.0
BED_TRUE_PEAK = -2.0
BED_CROSSFADE_SEC = 2.0
BED_MIN_LOOP_SEC = 10.0
BED_MAX_LOOP_SEC = 14.0
BED_TARGET_LOOP_SEC = 12.0

BLACKLIST_TERMS: tuple[str, ...] = (
    "porcupine",
    "cello",
    "sci-fi",
    "scifi",
    "chainsaw",
    "underwater",
    "table tennis",
    "lettuce",
    "creepy",
    "laugh",
    "beer can",
    "dove",
    "pigeon",
    "suitcase",
    "bike",
    "vending",
    "space ship",
    "spaceship",
    "water heater",
    "guitar",
    "synth",
    "station",
    "train",
    "car",
    "traffic",
    "drinking",
    "swallow",
)

BLACKLIST_PATTERNS: dict[str, re.Pattern[str]] = {
    term: re.compile(rf"(?<![a-z0-9]){re.escape(term)}s?(?![a-z0-9])", re.IGNORECASE)
    for term in BLACKLIST_TERMS
}


@dataclass(frozen=True)
class QuerySpec:
    queries: tuple[str, ...]
    min_duration: float
    max_duration: float
    slice_max_duration: float
    target_lufs: float
    target_tp: float
    is_ambience: bool
    blacklist_exempt: tuple[str, ...] = ()
    is_bed: bool = False
    crossfade_sec: float = 0.0
    slice_min_duration: float = 0.0
    pinned_id: int | None = None


def foley(*queries: str, blacklist_exempt: tuple[str, ...] = ()) -> QuerySpec:
    return QuerySpec(
        queries=queries,
        min_duration=0.2,
        max_duration=45.0,
        slice_max_duration=2.5,
        target_lufs=FOLEY_LUFS,
        target_tp=FOLEY_TRUE_PEAK,
        is_ambience=False,
        blacklist_exempt=blacklist_exempt,
    )


def ambience(*queries: str, blacklist_exempt: tuple[str, ...] = ()) -> QuerySpec:
    return QuerySpec(
        queries=queries,
        min_duration=0.3,
        max_duration=60.0,
        slice_max_duration=4.5,
        target_lufs=AMBIENCE_LUFS,
        target_tp=AMBIENCE_TRUE_PEAK,
        is_ambience=True,
        blacklist_exempt=blacklist_exempt,
    )


def bed(*queries: str, blacklist_exempt: tuple[str, ...] = (), pinned_id: int | None = None) -> QuerySpec:
    return QuerySpec(
        queries=queries,
        min_duration=15.0,
        max_duration=180.0,
        slice_max_duration=BED_TARGET_LOOP_SEC + BED_CROSSFADE_SEC,
        target_lufs=BED_LUFS,
        target_tp=BED_TRUE_PEAK,
        is_ambience=True,
        blacklist_exempt=blacklist_exempt,
        is_bed=True,
        crossfade_sec=BED_CROSSFADE_SEC,
        slice_min_duration=BED_MIN_LOOP_SEC + BED_CROSSFADE_SEC,
        pinned_id=pinned_id,
    )


# Progressive 1-to-2-word query cascades for all 55 ModSounds events.
# Ordered from most specific to broadest; strictly CC0 filtered at query time.
CURATED_QUERIES: dict[str, QuerySpec] = {
    # Civic & Scholarly (10)
    "civic/parchment_rustle": foley("parchment", "paper rustle", "paper crumple"),
    "civic/quill_write": foley("pen writing", "pencil writing", "writing paper"),
    "civic/wood_creak": foley("wood creak", "floorboard creak", "door creak"),
    "civic/page_turn": foley("page turn", "book page", "paper flip"),
    "civic/school_murmur": ambience("classroom ambience", "children talking", "room murmur"),
    "civic/glass_vial": foley("glass clink", "glass bottle", "glass jar"),
    "civic/mortar_pestle": foley("mortar pestle", "grinding stone", "crush herbs"),
    "civic/grave_shovel": foley("shovel digging", "digging dirt", "spade"),
    "civic/iron_gate_creak": foley("iron gate", "metal creak", "hinge creak"),
    "civic/mystical_chime": ambience("wind chime", "bell chime", "chimes"),

    # Social & Culinary (8)
    "social/hearth_crackle": ambience("fireplace crackle", "campfire crackle", "burning wood"),
    "social/mug_clink": foley("mug clink", "glass clink", "cups"),
    "social/tavern_murmur_soft": ambience("crowd murmur", "restaurant ambience", "people talking"),
    "social/tavern_murmur_lively": ambience("pub crowd", "bar chatter", "restaurant crowd"),
    "social/lute_strum_distant": ambience("lute", "acoustic guitar", "harp strum", blacklist_exempt=("guitar",)),
    "social/dishes_clatter": foley("dishes", "plates clatter", "cutlery"),
    "social/kitchen_chop": foley("knife chop", "chopping board", "vegetable chop"),
    "social/pot_simmer": ambience("boiling water", "simmering", "pot boiling"),

    # Craft & Magic (16)
    "craft/anvil_hit_light": foley("anvil", "blacksmith", "hammer metal"),
    "craft/anvil_hit_heavy": foley("blacksmith hammer", "anvil clang", "metal clang"),
    "craft/bellows_puff": foley("air puff", "forge bellows", "air blow"),
    "craft/metal_quench": foley("steam hiss", "hot sizzle", "water sizzle"),
    "craft/grindstone": foley("grindstone", "knife sharpen", "metal grind"),
    "craft/furnace_roar": ambience("furnace", "fire roar", "fire draft"),
    "craft/hand_saw": foley("hand saw", "sawing wood", "wood saw"),
    "craft/large_saw": foley("handsaw wood", "sawing wood", "wood saw"),
    "craft/wood_hammer": foley("hammer nail", "carpenter hammer", "wood knock"),
    "craft/chisel_stone": foley("chisel", "stone hammer", "carving stone"),
    "craft/crusher_pound": foley("rock smash", "stone break", "heavy thud"),
    "craft/sifter_shake": foley("gravel shake", "sand pour", "sieve"),
    "craft/gears_tick": foley("clockwork", "gears ticking", "mechanical tick"),
    "craft/dye_stir": foley("water stir", "liquid stir", "wooden spoon"),
    "craft/potion_bubble": ambience("bubbling", "cauldron", "water bubbles"),
    "craft/enchant_hum": ambience("magic hum", "energy hum", "resonant drone"),

    # Gathering, Logistics & Agriculture (13)
    "gathering/pickaxe_echo": foley("pickaxe", "mining stone", "metal rock"),
    "gathering/minecart_creak": foley("wooden cart", "wheel creak", "cart squeak"),
    "gathering/winch_chain": foley("metal chain", "chain rattle", "pulley"),
    "gathering/axe_chop": foley("axe wood", "chopping wood", "wood chop"),
    "gathering/fishing_cast": foley("fishing cast", "fishing reel", "line splash"),
    "gathering/scythe_cut": foley("grass cut", "blade swish", "bush rustle"),
    "gathering/shears_snip": foley("shears", "scissors snip", "clippers"),
    "gathering/watering_can": foley("pouring water", "water pour", "sprinkle water"),
    "gathering/hoe_till": foley("digging soil", "garden tool", "dirt scrape"),
    "gathering/bucket_metal": foley("metal bucket", "bucket clank", "metal handle"),
    "gathering/grain_scatter": foley("seeds pour", "grain pour", "rice pour"),
    "gathering/beehive_smoker": foley("air puff", "smoke puff", "bellows"),
    "gathering/crate_drag": foley("wood scrape", "wooden box", "dragging wood"),

    # Military (6)
    "military/leather_armor": foley("leather creak", "leather rustle", "leather"),
    "military/chainmail_clink": foley("chainmail", "metal links", "chains clink"),
    "military/plate_armor": foley("metal armor", "armor clank", "metal clatter"),
    "military/sword_wood_clash": foley("wooden stick", "wood hit", "stick clack"),
    "military/sword_steel_clash": foley("sword clash", "blade clash", "metal sword"),
    "military/bow_release": foley("bow arrow", "bowstring", "arrow shoot"),

    # Colony Events (2)
    "event/colony_bell": ambience("church bell", "town bell", "bell toll"),
    "event/raid_horn": ambience("war horn", "brass horn", "hunting horn"),

    # Seamless Ambient Beds (7)
    "bed/tavern_chatter_bed": bed("crowd murmur", "restaurant ambience", "cafe chatter", pinned_id=766658),
    "bed/study_murmur_bed": bed("library ambience", "classroom ambience", "room tone", pinned_id=258094),
    "bed/forge_roar_bed": bed("furnace", "fire roar", "coal fire", pinned_id=395873),
    "bed/hearth_loop_bed": bed("fireplace crackle", "fireplace", "campfire crackle", pinned_id=770108),
    "bed/cauldron_simmer_bed": bed("simmering", "boiling water", "bubbling", pinned_id=124584),
    "bed/bees_buzz_bed": bed("beehive", "bees buzzing", "honeybee", pinned_id=792372),
    "bed/arcane_hum_bed": bed("crystal hum", "magic hum", "ambient drone", pinned_id=670641),
    "bed/town_bustle_bed": bed("plaza crowd", "market crowd", "town square", pinned_id=249760),
}


@dataclass(frozen=True)
class SoundVariantTarget:
    event_key: str
    variant_index: int
    asset_name: str
    output_ogg_path: pathlib.Path
    attenuation_distance: int
    subtitle: str


def resolve_repo_root() -> pathlib.Path:
    return pathlib.Path(__file__).resolve().parents[2]


def load_api_key(pipeline_dir: pathlib.Path) -> str:
    env_key = os.environ.get("FREESOUND_API_KEY", "").strip()
    if env_key:
        return env_key

    dotenv_path = pipeline_dir / ".env"
    if dotenv_path.is_file():
        for raw_line in dotenv_path.read_text(encoding="utf-8").splitlines():
            line = raw_line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            if key.strip() == "FREESOUND_API_KEY":
                cleaned = value.strip().strip('"').strip("'")
                if cleaned and cleaned != "your_api_key_here":
                    return cleaned
    return ""


def parse_sounds_json(repo_root: pathlib.Path) -> tuple[dict[str, list[SoundVariantTarget]], int]:
    sounds_json_path = repo_root / "common/src/main/resources/assets/ambientcolony/sounds.json"
    sounds_dir = repo_root / "common/src/main/resources/assets/ambientcolony/sounds"
    data = json.loads(sounds_json_path.read_text(encoding="utf-8"))

    targets_by_event: dict[str, list[SoundVariantTarget]] = {}
    total_variants = 0

    for event_key, entry in data.items():
        subtitle = str(entry.get("subtitle", ""))
        variant_list: list[SoundVariantTarget] = []
        for idx, sound_obj in enumerate(entry.get("sounds", []), start=1):
            if isinstance(sound_obj, str):
                asset_name = sound_obj
                attenuation = 16
            else:
                asset_name = str(sound_obj["name"])
                attenuation = int(sound_obj.get("attenuation_distance", 16))

            if ":" in asset_name:
                namespace, rel_path = asset_name.split(":", 1)
            else:
                namespace, rel_path = "ambientcolony", asset_name

            if namespace != "ambientcolony":
                continue

            out_path = sounds_dir / f"{rel_path}.ogg"
            variant_list.append(
                SoundVariantTarget(
                    event_key=event_key,
                    variant_index=idx,
                    asset_name=asset_name,
                    output_ogg_path=out_path,
                    attenuation_distance=attenuation,
                    subtitle=subtitle,
                )
            )
            total_variants += 1

        targets_by_event[event_key] = variant_list

    return targets_by_event, total_variants


def validate_queries(targets_by_event: dict[str, list[SoundVariantTarget]]) -> None:
    missing = sorted(set(targets_by_event.keys()) - set(CURATED_QUERIES.keys()))
    extra = sorted(set(CURATED_QUERIES.keys()) - set(targets_by_event.keys()))
    if missing:
        raise RuntimeError(f"Missing curated Freesound queries for sounds.json events: {missing}")
    if extra:
        raise RuntimeError(f"Curated queries contain unknown events not in sounds.json: {extra}")
    for key, spec in CURATED_QUERIES.items():
        if len(spec.queries) < 2 or len(spec.queries) > 3:
            raise RuntimeError(f"Event '{key}' must define 2-3 cascade queries, got {len(spec.queries)}")
        for q in spec.queries:
            word_count = len(q.split())
            if word_count < 1 or word_count > 2:
                raise RuntimeError(f"Cascade query '{q}' for '{key}' must be 1-2 words, got {word_count}")


def is_blacklisted(item: dict[str, Any], exempt_terms: tuple[str, ...]) -> str | None:
    name = str(item.get("name", ""))
    tags = " ".join(str(t) for t in (item.get("tags") or []))
    haystack = f"{name} {tags}"
    for term, pattern in BLACKLIST_PATTERNS.items():
        if term in exempt_terms:
            continue
        if pattern.search(haystack):
            return term
    return None


def http_get_bytes(url: str, headers: dict[str, str] | None = None) -> bytes:
    req_headers = {"User-Agent": "AmbientColonySoundPipeline/1.2"}
    if headers:
        req_headers.update(headers)

    backoff = 1.5
    for attempt in range(MAX_RETRIES):
        request = urllib.request.Request(url, headers=req_headers)
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                return response.read()
        except urllib.error.HTTPError as exc:
            if exc.code == 429 and attempt < MAX_RETRIES - 1:
                retry_after = exc.headers.get("Retry-After")
                sleep_sec = float(retry_after) if retry_after and retry_after.isdigit() else backoff
                print(f"    [rate-limit 429] Sleeping {sleep_sec:.1f}s before retry...")
                time.sleep(sleep_sec)
                backoff *= 2.0
                continue
            raise
    raise RuntimeError(f"Failed to fetch {url} after {MAX_RETRIES} retries")


def query_freesound_single(api_key: str, query_text: str, spec: QuerySpec, sort_mode: str, page_size: int) -> list[dict[str, Any]]:
    filter_expr = f'license:"Creative Commons 0" duration:[{spec.min_duration} TO {spec.max_duration}]'
    fields = "id,name,tags,username,url,license,duration,previews,avg_rating,num_downloads"
    params = urllib.parse.urlencode(
        {
            "query": query_text,
            "filter": filter_expr,
            "sort": sort_mode,
            "fields": fields,
            "page_size": str(page_size),
            "token": api_key,
        }
    )
    url = f"{FREESOUND_SEARCH_URL}?{params}"
    time.sleep(API_REQUEST_DELAY_SEC)
    payload = json.loads(http_get_bytes(url).decode("utf-8"))
    return payload.get("results", [])


def search_freesound_cascade(
    api_key: str,
    spec: QuerySpec,
    needed: int,
    offset: int,
) -> tuple[list[dict[str, Any]], list[str]]:
    """
    Runs progressive multi-query cascade (1-2 word queries) collecting distinct CC0 sounds
    filtered against the title/tag blacklist.
    """
    target_pool_size = offset + needed
    page_size = min(150, max(35, target_pool_size + 20))
    pool: list[dict[str, Any]] = []
    seen_ids: set[int] = set()
    trace_notes: list[str] = []

    for query_text in spec.queries:
        added_here = 0
        rejected_here = 0
        for sort_mode in ("rating_desc", "downloads_desc"):
            raw_results = query_freesound_single(api_key, query_text, spec, sort_mode, page_size)
            for item in raw_results:
                sound_id = int(item["id"])
                previews = item.get("previews") or {}
                if sound_id in seen_ids or "preview-hq-ogg" not in previews:
                    continue
                seen_ids.add(sound_id)
                if is_blacklisted(item, spec.blacklist_exempt) is not None:
                    rejected_here += 1
                    continue
                pool.append(item)
                added_here += 1
            if len(pool) >= target_pool_size or raw_results:
                if raw_results:
                    break

        note = f'"{query_text}" (+{added_here}' + (f", -{rejected_here} filtered)" if rejected_here else ")")
        trace_notes.append(note)
        if len(pool) >= target_pool_size:
            break

    return pool[offset : offset + needed], trace_notes


def fetch_freesound_by_id(api_key: str, sound_id: int) -> dict[str, Any]:
    fields = "id,name,tags,username,url,license,duration,previews,avg_rating,num_downloads"
    params = urllib.parse.urlencode({"fields": fields, "token": api_key})
    url = f"https://freesound.org/apiv2/sounds/{sound_id}/?{params}"
    time.sleep(API_REQUEST_DELAY_SEC)
    item = json.loads(http_get_bytes(url).decode("utf-8"))
    license_url = str(item.get("license", ""))
    if "creativecommons.org/publicdomain/zero/1.0" not in license_url and "CC0" not in license_url:
        raise RuntimeError(f"Pinned Freesound #{sound_id} is not CC0 1.0 (license={license_url})")
    return item


def read_wav_duration_seconds(wav_path: pathlib.Path) -> float:
    with wave.open(str(wav_path), "rb") as wf:
        frames = wf.getnframes()
        rate = wf.getframerate()
        return frames / float(rate) if rate > 0 else 0.0


def run_ffmpeg_checked(cmd: list[str]) -> subprocess.CompletedProcess[str]:
    proc = subprocess.run(cmd, capture_output=True, text=True)
    if proc.returncode != 0:
        err_msg = proc.stderr.strip().splitlines()[-1] if proc.stderr.strip() else f"exit code {proc.returncode}"
        raise RuntimeError(err_msg)
    return proc


def find_steadiest_window_start(wav_path: pathlib.Path, window_sec: float) -> float:
    """Finds the start offset (seconds) of the steadiest window in a mono 16-bit PCM WAV."""
    with wave.open(str(wav_path), "rb") as wf:
        rate = wf.getframerate()
        nframes = wf.getnframes()
        channels = wf.getnchannels()
        sampwidth = wf.getsampwidth()
        total_sec = nframes / float(rate) if rate > 0 else 0.0
        if total_sec <= window_sec + 0.25 or channels != 1 or sampwidth != 2 or rate <= 0:
            return 0.0
        raw_bytes = wf.readframes(nframes)

    samples = array.array("h")
    samples.frombytes(raw_bytes)
    if sys.byteorder != "little":
        samples.byteswap()

    # Compute per-second RMS dB across the clip (subsampled 4x for speed).
    total_whole_secs = int(len(samples) // rate)
    window_whole_secs = max(1, int(round(window_sec)))
    if total_whole_secs <= window_whole_secs:
        return 0.0

    sec_db: list[float] = []
    for sec_idx in range(total_whole_secs):
        chunk = samples[sec_idx * rate : (sec_idx + 1) * rate : 4]
        if not chunk:
            sec_db.append(-90.0)
            continue
        mean_sq = sum(float(s) * float(s) for s in chunk) / len(chunk)
        rms = math.sqrt(mean_sq) / 32768.0
        db = 20.0 * math.log10(max(rms, 1e-5))
        sec_db.append(db)

    # Avoid very first/last 1 second when enough slack exists to skip fades/bumps.
    min_start_sec = 1 if total_whole_secs >= window_whole_secs + 3 else 0
    max_start_sec = total_whole_secs - window_whole_secs
    if max_start_sec > min_start_sec + 1:
        max_start_sec -= 1

    overall_sorted = sorted(sec_db[min_start_sec : max_start_sec + window_whole_secs])
    median_db = overall_sorted[len(overall_sorted) // 2] if overall_sorted else -40.0

    best_start = min_start_sec
    best_score = float("inf")
    for start_s in range(min_start_sec, max_start_sec + 1):
        win = sec_db[start_s : start_s + window_whole_secs]
        mean_db = sum(win) / len(win)
        if mean_db < median_db - 6.0 or mean_db < -60.0:
            continue
        variance = sum((x - mean_db) ** 2 for x in win) / len(win)
        peak_jump = max(abs(win[i] - win[i - 1]) for i in range(1, len(win))) if len(win) > 1 else 0.0
        score = math.sqrt(variance) + 0.35 * peak_jump
        if score < best_score:
            best_score = score
            best_start = start_s

    return float(best_start)


def parse_loudnorm_json(stderr_text: str) -> dict[str, str]:
    match = re.search(r"\{[^{}]*\"input_i\"[^{}]*\}", stderr_text, re.DOTALL)
    if not match:
        raise RuntimeError("Could not parse loudnorm measurement JSON from FFmpeg output")
    return json.loads(match.group(0))


def process_bed_loop(
    ffmpeg_bin: str,
    safe_input: pathlib.Path,
    output_ogg: pathlib.Path,
    spec: QuerySpec,
    tmp_dir: pathlib.Path,
) -> float:
    """Extracts a steady 10-14s bed segment, applies a 2s equal-power tail->head crossfade, and normalizes to -22 LUFS."""
    full_wav = tmp_dir / "bed_full.wav"
    lead_trim_filter = "silenceremove=start_periods=1:start_silence=0.05:start_threshold=-45dB"
    try:
        run_ffmpeg_checked(
            [
                ffmpeg_bin,
                "-y",
                "-loglevel",
                "error",
                "-i",
                str(safe_input),
                "-af",
                lead_trim_filter,
                "-ac",
                str(TARGET_CHANNELS),
                "-ar",
                str(TARGET_SAMPLE_RATE),
                str(full_wav),
            ]
        )
        full_dur = read_wav_duration_seconds(full_wav)
    except Exception:
        full_dur = 0.0

    if full_dur < spec.slice_min_duration:
        run_ffmpeg_checked(
            [
                ffmpeg_bin,
                "-y",
                "-loglevel",
                "error",
                "-i",
                str(safe_input),
                "-ac",
                str(TARGET_CHANNELS),
                "-ar",
                str(TARGET_SAMPLE_RATE),
                str(full_wav),
            ]
        )
        full_dur = read_wav_duration_seconds(full_wav)

    if full_dur < spec.slice_min_duration:
        raise RuntimeError(
            f"Source audio too short for seamless bed loop ({full_dur:.2f}s < {spec.slice_min_duration:.2f}s)"
        )

    crossfade_sec = spec.crossfade_sec if spec.crossfade_sec > 0.0 else BED_CROSSFADE_SEC
    max_segment_sec = min(spec.slice_max_duration, BED_MAX_LOOP_SEC + crossfade_sec)
    segment_sec = min(full_dur, max_segment_sec)
    start_sec = find_steadiest_window_start(full_wav, segment_sec)

    segment_wav = tmp_dir / "bed_segment.wav"
    run_ffmpeg_checked(
        [
            ffmpeg_bin,
            "-y",
            "-loglevel",
            "error",
            "-ss",
            f"{start_sec:.3f}",
            "-t",
            f"{segment_sec:.3f}",
            "-i",
            str(full_wav),
            "-ac",
            str(TARGET_CHANNELS),
            "-ar",
            str(TARGET_SAMPLE_RATE),
            str(segment_wav),
        ]
    )

    with wave.open(str(segment_wav), "rb") as wf:
        seg_samples = wf.getnframes()

    crossfade_samples = int(round(crossfade_sec * TARGET_SAMPLE_RATE))
    min_loop_samples = int(round(BED_MIN_LOOP_SEC * TARGET_SAMPLE_RATE))
    if seg_samples < min_loop_samples + crossfade_samples:
        raise RuntimeError(
            f"Extracted bed segment too short ({seg_samples / TARGET_SAMPLE_RATE:.2f}s)"
        )

    # Split [Head: 0..X][Body+Tail: X..N] and crossfade Tail into Head with equal-power qsin curves.
    looped_wav = tmp_dir / "bed_looped.wav"
    filter_complex = (
        f"[0:a]atrim=start_sample={crossfade_samples}:end_sample={seg_samples},asetpts=PTS-STARTPTS[body_tail];"
        f"[0:a]atrim=start_sample=0:end_sample={crossfade_samples},asetpts=PTS-STARTPTS[head];"
        f"[body_tail][head]acrossfade=ns={crossfade_samples}:c1=qsin:c2=qsin[looped]"
    )
    run_ffmpeg_checked(
        [
            ffmpeg_bin,
            "-y",
            "-loglevel",
            "error",
            "-i",
            str(segment_wav),
            "-filter_complex",
            filter_complex,
            "-map",
            "[looped]",
            "-ac",
            str(TARGET_CHANNELS),
            "-ar",
            str(TARGET_SAMPLE_RATE),
            str(looped_wav),
        ]
    )
    loop_duration = read_wav_duration_seconds(looped_wav)

    # Two-pass linear loudnorm keeps loop start and end at identical constant gain.
    measure_proc = run_ffmpeg_checked(
        [
            ffmpeg_bin,
            "-y",
            "-hide_banner",
            "-i",
            str(looped_wav),
            "-af",
            f"loudnorm=I={spec.target_lufs:.1f}:TP={spec.target_tp:.1f}:LRA=11:print_format=json",
            "-f",
            "null",
            "-",
        ]
    )
    stats = parse_loudnorm_json(measure_proc.stderr)
    apply_filter = (
        f"loudnorm=I={spec.target_lufs:.1f}:TP={spec.target_tp:.1f}:LRA=11:"
        f"measured_I={stats['input_i']}:measured_LRA={stats['input_lra']}:"
        f"measured_TP={stats['input_tp']}:measured_thresh={stats['input_thresh']}:"
        f"offset={stats['target_offset']}:linear=true"
    )
    run_ffmpeg_checked(
        [
            ffmpeg_bin,
            "-y",
            "-loglevel",
            "error",
            "-i",
            str(looped_wav),
            "-af",
            apply_filter,
            "-ac",
            str(TARGET_CHANNELS),
            "-ar",
            str(TARGET_SAMPLE_RATE),
            "-c:a",
            "libvorbis",
            "-q:a",
            VORBIS_QUALITY,
            str(output_ogg),
        ]
    )
    if not output_ogg.is_file() or output_ogg.stat().st_size == 0:
        raise RuntimeError("Bed loudnorm produced empty OGG output")
    return loop_duration


def process_with_ffmpeg(
    ffmpeg_bin: str,
    raw_input: pathlib.Path,
    output_ogg: pathlib.Path,
    spec: QuerySpec,
) -> float:
    output_ogg.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp_dir_str:
        tmp_dir = pathlib.Path(tmp_dir_str)
        # Copy source to temp if we are overwriting the same path in-place
        safe_input = raw_input
        if raw_input.resolve() == output_ogg.resolve():
            safe_input = tmp_dir / "source_copy.ogg"
            shutil.copy2(raw_input, safe_input)

        if spec.is_bed:
            return process_bed_loop(ffmpeg_bin, safe_input, output_ogg, spec, tmp_dir)

        tmp_wav = tmp_dir / "trimmed.wav"

        # Pass 1: trim leading silence only, slice to target max duration, force mono 44.1 kHz
        lead_trim_filter = "silenceremove=start_periods=1:start_silence=0.05:start_threshold=-45dB"
        try:
            run_ffmpeg_checked(
                [
                    ffmpeg_bin,
                    "-y",
                    "-loglevel",
                    "error",
                    "-i",
                    str(safe_input),
                    "-af",
                    lead_trim_filter,
                    "-t",
                    f"{spec.slice_max_duration:.3f}",
                    "-ac",
                    str(TARGET_CHANNELS),
                    "-ar",
                    str(TARGET_SAMPLE_RATE),
                    str(tmp_wav),
                ]
            )
            duration = read_wav_duration_seconds(tmp_wav)
        except Exception:
            duration = 0.0

        if duration < MIN_TRIMMED_DURATION_SEC:
            run_ffmpeg_checked(
                [
                    ffmpeg_bin,
                    "-y",
                    "-loglevel",
                    "error",
                    "-i",
                    str(safe_input),
                    "-t",
                    f"{spec.slice_max_duration:.3f}",
                    "-ac",
                    str(TARGET_CHANNELS),
                    "-ar",
                    str(TARGET_SAMPLE_RATE),
                    str(tmp_wav),
                ]
            )
            duration = read_wav_duration_seconds(tmp_wav)

        if duration <= 0.02:
            raise RuntimeError("Decoded audio duration is empty after slicing")

        # Pass 2: two-tier loudness normalization + smooth 25ms fade-in + 120ms fade-out
        fade_in = min(FADE_IN_SEC, duration * 0.20)
        fade_out = min(FADE_OUT_SEC, duration * 0.40)
        fade_out_start = max(0.0, duration - fade_out)
        primary_filter = (
            f"loudnorm=I={spec.target_lufs:.1f}:TP={spec.target_tp:.1f}:LRA=11,"
            f"afade=t=in:st=0:d={fade_in:.4f},"
            f"afade=t=out:st={fade_out_start:.4f}:d={fade_out:.4f}"
        )

        try:
            run_ffmpeg_checked(
                [
                    ffmpeg_bin,
                    "-y",
                    "-loglevel",
                    "error",
                    "-i",
                    str(tmp_wav),
                    "-af",
                    primary_filter,
                    "-ac",
                    str(TARGET_CHANNELS),
                    "-ar",
                    str(TARGET_SAMPLE_RATE),
                    "-c:a",
                    "libvorbis",
                    "-q:a",
                    VORBIS_QUALITY,
                    str(output_ogg),
                ]
            )
            if not output_ogg.is_file() or output_ogg.stat().st_size == 0:
                raise RuntimeError("Primary loudnorm produced empty output")
        except Exception:
            # Resilient fallback for ultra-short or edge-case clips where loudnorm fails
            try:
                fallback_filter = f"dynaudnorm,afade=t=in:d=0.015,afade=t=out:st={fade_out_start:.4f}:d={fade_out:.4f}"
                run_ffmpeg_checked(
                    [
                        ffmpeg_bin,
                        "-y",
                        "-loglevel",
                        "error",
                        "-i",
                        str(tmp_wav),
                        "-af",
                        fallback_filter,
                        "-ac",
                        str(TARGET_CHANNELS),
                        "-ar",
                        str(TARGET_SAMPLE_RATE),
                        "-c:a",
                        "libvorbis",
                        "-q:a",
                        VORBIS_QUALITY,
                        str(output_ogg),
                    ]
                )
            except Exception:
                run_ffmpeg_checked(
                    [
                        ffmpeg_bin,
                        "-y",
                        "-loglevel",
                        "error",
                        "-i",
                        str(tmp_wav),
                        "-af",
                        "dynaudnorm,afade=t=in:d=0.015",
                        "-ac",
                        str(TARGET_CHANNELS),
                        "-ar",
                        str(TARGET_SAMPLE_RATE),
                        "-c:a",
                        "libvorbis",
                        "-q:a",
                        VORBIS_QUALITY,
                        str(output_ogg),
                    ]
                )
            if not output_ogg.is_file() or output_ogg.stat().st_size == 0:
                raise RuntimeError("FFmpeg produced empty OGG file even on fallback filter")

        return duration


def load_metadata(metadata_path: pathlib.Path) -> dict[str, dict[str, Any]]:
    if not metadata_path.is_file():
        return {}
    return json.loads(metadata_path.read_text(encoding="utf-8"))


def save_metadata(metadata_path: pathlib.Path, metadata: dict[str, dict[str, Any]]) -> None:
    metadata_path.parent.mkdir(parents=True, exist_ok=True)
    metadata_path.write_text(json.dumps(metadata, indent=2, sort_keys=True) + "\n", encoding="utf-8")


def generate_license_markdown(
    repo_root: pathlib.Path,
    targets_by_event: dict[str, list[SoundVariantTarget]],
    metadata: dict[str, dict[str, Any]],
) -> None:
    lines = [
        "# AmbientColony Sound Attributions & Licenses",
        "",
        "All custom `.ogg` sound assets used by AmbientColony are sourced from [Freesound](https://freesound.org/) under the **Creative Commons 0 (CC0 1.0 Universal)** public domain dedication and post-processed (mono 44.1 kHz, two-tier normalized, silence-trimmed) via `tools/sound_pipeline/fetch_sounds.py`.",
        "",
        "| Mod Asset Path | Event Key | Freesound ID | Title | Author | License | Source URL |",
        "| :--- | :--- | :---: | :--- | :--- | :---: | :--- |",
    ]

    for event_key in sorted(targets_by_event.keys()):
        for target in targets_by_event[event_key]:
            meta = metadata.get(target.asset_name)
            if not meta:
                continue
            title = str(meta.get("name", "")).replace("|", "\\|")
            author = str(meta.get("username", "")).replace("|", "\\|")
            fs_id = meta.get("id", "")
            fs_url = str(meta.get("url", ""))
            lines.append(
                f"| `{target.asset_name}` | `{target.event_key}` | {fs_id} | {title} | {author} | CC0 1.0 | {fs_url} |"
            )

    lines.append("")
    (repo_root / "SOUNDS_LICENSE.md").write_text("\n".join(lines), encoding="utf-8")


def generate_preview_html(
    pipeline_dir: pathlib.Path,
    targets_by_event: dict[str, list[SoundVariantTarget]],
    metadata: dict[str, dict[str, Any]],
) -> None:
    grouped: dict[str, list[SoundVariantTarget]] = {}
    for event_key in sorted(targets_by_event.keys()):
        category = event_key.split("/", 1)[0]
        grouped.setdefault(category, []).extend(targets_by_event[event_key])

    bed_b64_map: dict[str, str] = {}
    sections: list[str] = []
    for category, targets in grouped.items():
        cards: list[str] = []
        for target in targets:
            rel_audio = os.path.relpath(target.output_ogg_path, pipeline_dir).replace("\\", "/")
            exists = target.output_ogg_path.is_file()
            spec = CURATED_QUERIES[target.event_key]
            meta = metadata.get(target.asset_name, {})
            duration = meta.get("processed_duration") or meta.get("duration")
            duration_label = f"{float(duration):.2f}s" if duration is not None else "missing"
            fs_url = str(meta.get("url", ""))
            fs_name = str(meta.get("name", "Not downloaded yet"))
            next_offset = int(meta.get("offset_used", 0)) + len(targets_by_event[target.event_key])
            replace_cmd = f"python tools/sound_pipeline/fetch_sounds.py --only {target.event_key} --offset {next_offset}"
            tier_lufs = f"{int(spec.target_lufs)} LUFS"

            if not exists:
                audio_html = '<div class="missing">File not generated yet</div>'
            elif spec.is_bed:
                bed_b64_map[target.asset_name] = base64.b64encode(
                    target.output_ogg_path.read_bytes()
                ).decode("ascii")
                audio_html = (
                    f'<div class="gapless-player" data-asset="{html.escape(target.asset_name)}" '
                    f'data-src="{html.escape(rel_audio)}">'
                    f'<div class="gapless-row">'
                    f'<button type="button" class="gapless-btn" onclick="toggleBedLoop(this)">&#9654; Play Gapless Loop</button>'
                    f'<span class="gapless-status">Web Audio PCM loop ready</span>'
                    f'</div>'
                    f'<div class="gapless-bar"><div class="gapless-fill"></div></div>'
                    f'</div>'
                )
            else:
                audio_html = f'<audio controls preload="none" src="{html.escape(rel_audio)}"></audio>'
            link_html = (
                f'<a href="{html.escape(fs_url)}" target="_blank" rel="noopener">{html.escape(fs_name)}</a>'
                if fs_url
                else html.escape(fs_name)
            )
            cards.append(
                f"""
                <div class="card">
                  <div class="card-head">
                    <code>{html.escape(target.asset_name)}</code>
                    <span class="badge">{target.attenuation_distance}m | {html.escape(tier_lufs)} | {html.escape(duration_label)}</span>
                  </div>
                  <div class="meta">{link_html}</div>
                  {audio_html}
                  <div class="cmd-row">
                    <input type="text" readonly value="{html.escape(replace_cmd)}" />
                    <button type="button" onclick="copyCmd(this)">Copy Replace Cmd</button>
                  </div>
                </div>
                """
            )
        sections.append(f'<section><h2>{html.escape(category.upper())} ({len(targets)})</h2><div class="grid">{"".join(cards)}</div></section>')

    bed_b64_json = json.dumps(bed_b64_map)
    page = f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <title>AmbientColony Sound Preview</title>
  <style>
    :root {{ color-scheme: dark; --bg: #0d1117; --card: #161b22; --border: #30363d; --text: #e6edf3; --muted: #8b949e; --accent: #58a6ff; --ok: #3fb950; }}
    body {{ font-family: system-ui, -apple-system, sans-serif; background: var(--bg); color: var(--text); margin: 0; padding: 24px; }}
    h1 {{ margin-top: 0; }}
    h2 {{ border-bottom: 1px solid var(--border); padding-bottom: 6px; margin-top: 28px; }}
    .grid {{ display: grid; grid-template-columns: repeat(auto-fill, minmax(360px, 1fr)); gap: 14px; }}
    .card {{ background: var(--card); border: 1px solid var(--border); border-radius: 8px; padding: 12px; display: flex; flex-direction: column; gap: 8px; }}
    .card-head {{ display: flex; justify-content: space-between; align-items: center; gap: 8px; }}
    .badge {{ font-size: 12px; color: var(--muted); background: #21262d; padding: 2px 8px; border-radius: 999px; }}
    .meta {{ font-size: 13px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }}
    .meta a {{ color: var(--accent); text-decoration: none; }}
    audio {{ width: 100%; height: 34px; }}
    .gapless-player {{ display: flex; flex-direction: column; gap: 6px; background: #0d1117; border: 1px solid var(--border); border-radius: 6px; padding: 8px; }}
    .gapless-row {{ display: flex; align-items: center; justify-content: space-between; gap: 8px; }}
    .gapless-btn {{ background: #21262d; color: var(--text); border: 1px solid var(--border); border-radius: 4px; padding: 5px 10px; font-size: 12px; font-weight: 600; cursor: pointer; }}
    .gapless-btn:hover {{ border-color: var(--accent); }}
    .gapless-btn.playing {{ background: #1f6feb; border-color: var(--accent); color: #ffffff; }}
    .gapless-status {{ font-size: 12px; color: var(--muted); font-variant-numeric: tabular-nums; }}
    .gapless-bar {{ width: 100%; height: 4px; background: #21262d; border-radius: 999px; overflow: hidden; }}
    .gapless-fill {{ width: 0%; height: 100%; background: var(--ok); transition: none; }}
    .missing {{ font-size: 12px; color: #f85149; padding: 6px 0; }}
    .cmd-row {{ display: flex; gap: 6px; }}
    .cmd-row input {{ flex: 1; background: #0d1117; border: 1px solid var(--border); color: var(--muted); border-radius: 4px; padding: 4px 8px; font-size: 11px; }}
    .cmd-row button {{ background: #21262d; color: var(--text); border: 1px solid var(--border); border-radius: 4px; padding: 4px 8px; font-size: 11px; cursor: pointer; }}
    .cmd-row button:hover {{ border-color: var(--accent); }}
  </style>
</head>
<body>
  <h1>AmbientColony CC0 Sound Preview</h1>
  <p style="color: var(--muted);">Generated from <code>sounds.json</code>. Foley normalized at -16 LUFS; sustained ambience &amp; gapless Web Audio beds normalized at -22 LUFS.</p>
  {"".join(sections)}
  <script>
    const BED_AUDIO_B64 = {bed_b64_json};
    let audioCtx = null;
    const bufferCache = new Map();
    let activePlayback = null;

    function getAudioContext() {{
      if (!audioCtx) {{
        const Ctx = window.AudioContext || window.webkitAudioContext;
        audioCtx = new Ctx();
      }}
      if (audioCtx.state === "suspended") {{
        return audioCtx.resume().then(() => audioCtx);
      }}
      return Promise.resolve(audioCtx);
    }}

    function decodeBase64ToArrayBuffer(b64) {{
      const bin = atob(b64);
      const bytes = new Uint8Array(bin.length);
      for (let i = 0; i < bin.length; i++) {{
        bytes[i] = bin.charCodeAt(i);
      }}
      return bytes.buffer;
    }}

    async function loadBedBuffer(ctx, asset, src) {{
      if (bufferCache.has(asset)) {{
        return bufferCache.get(asset);
      }}
      const rawBuf = BED_AUDIO_B64[asset]
        ? decodeBase64ToArrayBuffer(BED_AUDIO_B64[asset])
        : await fetch(src).then((r) => r.arrayBuffer());
      const decoded = await ctx.decodeAudioData(rawBuf);
      bufferCache.set(asset, decoded);
      return decoded;
    }}

    function stopActivePlayback() {{
      if (!activePlayback) return;
      const prev = activePlayback;
      activePlayback = null;
      if (prev.rafId) cancelAnimationFrame(prev.rafId);
      try {{ prev.source.stop(); }} catch (_) {{}}
      try {{ prev.source.disconnect(); }} catch (_) {{}}
      prev.btn.classList.remove("playing");
      prev.btn.innerHTML = "&#9654; Play Gapless Loop";
      prev.statusEl.textContent = "Web Audio PCM loop ready";
      prev.fillEl.style.width = "0%";
    }}

    async function toggleBedLoop(btn) {{
      const player = btn.closest(".gapless-player");
      const asset = player.dataset.asset;
      const src = player.dataset.src;
      const statusEl = player.querySelector(".gapless-status");
      const fillEl = player.querySelector(".gapless-fill");

      if (activePlayback && activePlayback.player === player) {{
        stopActivePlayback();
        return;
      }}

      stopActivePlayback();
      btn.disabled = true;
      statusEl.textContent = "Decoding PCM...";

      try {{
        const ctx = await getAudioContext();
        const audioBuffer = await loadBedBuffer(ctx, asset, src);
        const source = ctx.createBufferSource();
        source.buffer = audioBuffer;
        source.loop = true;
        source.loopStart = 0;
        source.loopEnd = audioBuffer.duration;
        source.connect(ctx.destination);

        const startTime = ctx.currentTime;
        source.start(startTime);

        btn.disabled = false;
        btn.classList.add("playing");
        btn.innerHTML = "&#9632; Stop Loop";

        const state = {{ player, btn, statusEl, fillEl, source, startTime, duration: audioBuffer.duration, rafId: 0 }};
        activePlayback = state;

        const tick = () => {{
          if (activePlayback !== state) return;
          const elapsed = Math.max(0, ctx.currentTime - state.startTime);
          const loopIdx = Math.floor(elapsed / state.duration) + 1;
          const pos = elapsed % state.duration;
          const pct = (pos / state.duration) * 100;
          fillEl.style.width = pct.toFixed(1) + "%";
          statusEl.textContent = `Loop #${{loopIdx}} · ${{pos.toFixed(2)}}s / ${{state.duration.toFixed(2)}}s`;
          state.rafId = requestAnimationFrame(tick);
        }};
        state.rafId = requestAnimationFrame(tick);
      }} catch (err) {{
        btn.disabled = false;
        statusEl.textContent = "Error: " + (err && err.message ? err.message : err);
      }}
    }}

    function copyCmd(btn) {{
      const input = btn.previousElementSibling;
      navigator.clipboard.writeText(input.value);
      const prev = btn.textContent;
      btn.textContent = "Copied!";
      setTimeout(() => btn.textContent = prev, 1200);
    }}
  </script>
</body>
</html>
"""
    (pipeline_dir / "preview.html").write_text(page, encoding="utf-8")


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Fetch and normalize CC0 Freesound foley assets for AmbientColony.")
    parser.add_argument("--dry-run", action="store_true", help="Validate sounds.json, query cascades, and ffmpeg without network calls.")
    parser.add_argument(
        "--skip-existing",
        action=argparse.BooleanOptionalAction,
        default=True,
        help="Skip .ogg files that already exist on disk (default: enabled).",
    )
    parser.add_argument(
        "--only",
        nargs="+",
        default=None,
        help="One or more event keys to fetch/re-process (e.g. --only craft/anvil_hit_light civic/quill_write).",
    )
    parser.add_argument("--offset", type=int, default=0, help="Skip the top N Freesound search results for the selected query cascade.")
    parser.add_argument(
        "--rebalance-ambience",
        action="store_true",
        help="Re-normalize existing sustained ambience .ogg files to -22 LUFS locally without network calls.",
    )
    parser.add_argument(
        "--beds",
        action="store_true",
        help="Select only seamless ambient bed events (bed/*).",
    )
    return parser.parse_args()


def rebalance_existing_ambience(
    ffmpeg_bin: str,
    targets_by_event: dict[str, list[SoundVariantTarget]],
    skip_events: set[str],
    raw_cache_dir: pathlib.Path,
    metadata: dict[str, dict[str, Any]],
    metadata_path: pathlib.Path,
) -> tuple[int, list[str]]:
    rebalanced = 0
    errors: list[str] = []

    ambience_events = [
        k for k in sorted(targets_by_event.keys())
        if CURATED_QUERIES[k].is_ambience and k not in skip_events
    ]
    if not ambience_events:
        return 0, []

    print("")
    print(f"=== Rebalancing {len(ambience_events)} sustained ambience events to {AMBIENCE_LUFS:.0f} LUFS ===")
    for event_key in ambience_events:
        spec = CURATED_QUERIES[event_key]
        event_ok = 0
        for target in targets_by_event[event_key]:
            meta = metadata.get(target.asset_name, {})
            sound_id = meta.get("id")
            raw_file = raw_cache_dir / f"{sound_id}.ogg" if sound_id else None
            source_file = raw_file if (raw_file and raw_file.is_file()) else target.output_ogg_path
            if not source_file.is_file():
                continue
            try:
                dur = process_with_ffmpeg(ffmpeg_bin, source_file, target.output_ogg_path, spec)
                if target.asset_name in metadata:
                    metadata[target.asset_name]["processed_duration"] = round(dur, 3)
                    metadata[target.asset_name]["target_lufs"] = spec.target_lufs
                    save_metadata(metadata_path, metadata)
                event_ok += 1
                rebalanced += 1
            except Exception as exc:
                msg = f"{target.asset_name} (rebalance): FFmpeg error ({exc})"
                errors.append(msg)
                print(f"  [ERROR] {msg}")
        print(f"  [rebalance] {event_key} -> {event_ok}/{len(targets_by_event[event_key])} @ {spec.target_lufs:.0f} LUFS")

    return rebalanced, errors


def main() -> int:
    args = parse_args()
    pipeline_dir = pathlib.Path(__file__).resolve().parent
    repo_root = resolve_repo_root()
    raw_cache_dir = pipeline_dir / "raw_cache"
    metadata_path = raw_cache_dir / "metadata.json"

    targets_by_event, total_variants = parse_sounds_json(repo_root)
    validate_queries(targets_by_event)

    if args.only:
        unknown = [k for k in args.only if k not in targets_by_event]
        if unknown:
            print(f"Error: unknown event key(s) {unknown}. Check sounds.json.", file=sys.stderr)
            return 1
        selected_events = list(dict.fromkeys(args.only))
    elif args.beds:
        selected_events = sorted(k for k in targets_by_event if CURATED_QUERIES[k].is_bed)
    elif args.rebalance_ambience:
        selected_events = []
    else:
        selected_events = sorted(targets_by_event.keys())

    ffmpeg_bin = shutil.which("ffmpeg")
    api_key = load_api_key(pipeline_dir)

    if args.dry_run:
        inspect_events = selected_events if selected_events else sorted(targets_by_event.keys())
        existing_count = sum(
            1
            for event_key in inspect_events
            for target in targets_by_event[event_key]
            if target.output_ogg_path.is_file()
        )
        selected_variants = sum(len(targets_by_event[k]) for k in inspect_events)
        ambience_count = sum(1 for k in CURATED_QUERIES if CURATED_QUERIES[k].is_ambience)
        foley_count = len(CURATED_QUERIES) - ambience_count
        print("=== AmbientColony Sound Pipeline Dry Run ===")
        print(f"sounds.json events : {len(targets_by_event)} ({foley_count} foley @ -16 LUFS, {ambience_count} ambience @ -22 LUFS)")
        print(f"Query cascades     : {len(CURATED_QUERIES)} (all valid 1-2 word cascades)")
        print(f"Blacklist terms    : {len(BLACKLIST_TERMS)}")
        print(f"Total .ogg targets : {total_variants}")
        print(f"Selected events    : {len(inspect_events)} ({selected_variants} variants)")
        print(f"Existing .ogg files: {existing_count}")
        print(f"ffmpeg on PATH     : {ffmpeg_bin if ffmpeg_bin else 'NOT FOUND'}")
        print(f"FREESOUND_API_KEY  : {'configured' if api_key else 'not configured (.env or env var)'}")
        return 0

    if not ffmpeg_bin:
        print("Error: ffmpeg was not found on PATH. Install ffmpeg before running without --dry-run.", file=sys.stderr)
        return 1
    if selected_events and not api_key:
        print("Error: FREESOUND_API_KEY is not set in environment or tools/sound_pipeline/.env.", file=sys.stderr)
        return 1

    raw_cache_dir.mkdir(parents=True, exist_ok=True)
    metadata = load_metadata(metadata_path)
    force_overwrite = bool(args.only) or not args.skip_existing

    total_events = len(selected_events)
    downloaded_count = 0
    skipped_count = 0
    failure_reasons: list[str] = []
    processed_events: set[str] = set()

    for idx, event_key in enumerate(selected_events, start=1):
        targets = targets_by_event[event_key]
        pending = [t for t in targets if force_overwrite or not t.output_ogg_path.is_file()]
        already_present = len(targets) - len(pending)
        skipped_count += already_present

        if not pending:
            print(f"[{idx}/{total_events}] {event_key} -> {len(targets)}/{len(targets)} already present (skipped)")
            continue

        spec = CURATED_QUERIES[event_key]
        try:
            if spec.pinned_id is not None and len(pending) == 1 and args.offset == 0:
                pinned_item = fetch_freesound_by_id(api_key, spec.pinned_id)
                candidates = [pinned_item]
                trace_notes = [f"pinned #{spec.pinned_id}"]
            else:
                candidates, trace_notes = search_freesound_cascade(api_key, spec, needed=len(pending), offset=args.offset)
        except urllib.error.HTTPError as exc:
            reason = f"{event_key}: HTTP {exc.code} during Freesound search ({exc.reason})"
            failure_reasons.append(reason)
            print(f"[{idx}/{total_events}] {event_key} -> 0/{len(pending)} downloaded (HTTP error {exc.code}: {exc.reason})")
            continue
        except Exception as exc:
            reason = f"{event_key}: search error ({exc})"
            failure_reasons.append(reason)
            print(f"[{idx}/{total_events}] {event_key} -> 0/{len(pending)} downloaded (search error: {exc})")
            continue

        cascade_summary = " -> ".join(trace_notes)
        if not candidates:
            reason = f"{event_key}: 0 API results across cascade [{cascade_summary}]"
            failure_reasons.append(reason)
            print(f"[{idx}/{total_events}] {event_key} -> 0/{len(pending)} downloaded (0 API results: {cascade_summary})")
            continue

        event_ok = 0
        for target, item in zip(pending, candidates):
            sound_id = int(item["id"])
            preview_url = item["previews"]["preview-hq-ogg"]
            raw_file = raw_cache_dir / f"{sound_id}.ogg"

            if not raw_file.is_file():
                try:
                    raw_bytes = http_get_bytes(preview_url)
                    raw_file.write_bytes(raw_bytes)
                    time.sleep(0.2)
                except urllib.error.HTTPError as exc:
                    reason = f"{target.asset_name} (#{sound_id}): HTTP {exc.code} downloading preview ({exc.reason})"
                    failure_reasons.append(reason)
                    print(f"  [ERROR] {reason}")
                    continue
                except Exception as exc:
                    reason = f"{target.asset_name} (#{sound_id}): download error ({exc})"
                    failure_reasons.append(reason)
                    print(f"  [ERROR] {reason}")
                    continue

            try:
                processed_dur = process_with_ffmpeg(ffmpeg_bin, raw_file, target.output_ogg_path, spec)
            except Exception as exc:
                reason = f"{target.asset_name} (#{sound_id}): FFmpeg error ({exc})"
                failure_reasons.append(reason)
                print(f"  [ERROR] {reason}")
                continue

            metadata[target.asset_name] = {
                "id": sound_id,
                "name": item.get("name", ""),
                "username": item.get("username", ""),
                "url": item.get("url", f"https://freesound.org/s/{sound_id}/"),
                "license": item.get("license", "CC0 1.0"),
                "duration": item.get("duration"),
                "processed_duration": round(processed_dur, 3),
                "target_lufs": spec.target_lufs,
                "offset_used": args.offset,
            }
            save_metadata(metadata_path, metadata)
            event_ok += 1
            downloaded_count += 1

        processed_events.add(event_key)
        if len(candidates) < len(pending):
            shortfall = len(pending) - len(candidates)
            reason = f"{event_key}: only {len(candidates)}/{len(pending)} CC0 API results across [{cascade_summary}]"
            failure_reasons.append(reason)
            print(f"[{idx}/{total_events}] {event_key} -> {event_ok}/{len(pending)} downloaded ({shortfall} missing: insufficient API results; {cascade_summary})")
        else:
            print(f"[{idx}/{total_events}] {event_key} -> {event_ok}/{len(pending)} downloaded @{spec.target_lufs:.0f} LUFS ({cascade_summary})")

    rebalanced_count = 0
    if args.rebalance_ambience:
        rebalanced_count, rebalance_errors = rebalance_existing_ambience(
            ffmpeg_bin,
            targets_by_event,
            processed_events,
            raw_cache_dir,
            metadata,
            metadata_path,
        )
        failure_reasons.extend(rebalance_errors)

    generate_license_markdown(repo_root, targets_by_event, metadata)
    generate_preview_html(pipeline_dir, targets_by_event, metadata)

    present_total = sum(
        1
        for k in targets_by_event
        for t in targets_by_event[k]
        if t.output_ogg_path.is_file()
    )
    missing_total = total_variants - present_total
    print("")
    print("=== Summary ===")
    print(f"Downloaded {downloaded_count}/{total_variants} | Rebalanced ambience {rebalanced_count} | Existing skipped {skipped_count}/{total_variants}")
    print(f"Total ready {present_total}/{total_variants}, Missing {missing_total}/{total_variants}")
    if failure_reasons:
        print("Issues encountered:")
        for r in failure_reasons:
            print(f"  - {r}")
    print("Generated SOUNDS_LICENSE.md and tools/sound_pipeline/preview.html.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
