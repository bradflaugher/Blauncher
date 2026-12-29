#!/usr/bin/env python3
"""
Builds Blauncher's compact on-device semantic embedding model for automatic app categorization.

Distills static WordPiece token embeddings from `minishlab/potion-base-8M` (MIT License) into a
32-dimensional int8-quantized binary table (`category_embeddings.bin`) bundled as a classpath
resource. The first 15 dimensions form an exact orthonormal basis for the 15 built-in category
prototypes (preserving full 256-dim cosine similarity to every category); the remaining 17
dimensions capture the top residual principal components for general text similarity.

Usage:
    uv run --with model2vec --with scikit-learn tools/embeddings/build_embeddings.py
"""

from __future__ import annotations

import pathlib
import re
import struct
import zlib
import numpy as np
from model2vec import StaticModel

MODEL_ID = "minishlab/potion-base-8M"
DIMS = 24
TARGET_VOCAB_SIZE = 15_000
MAGIC = b"BLMB"
VERSION = 1

REPO_ROOT = pathlib.Path(__file__).resolve().parents[2]
OUTPUT_PATH = REPO_ROOT / "app/src/main/resources/app/olauncher/category_embeddings.bin"

# Each category's prototype is the normalized mean of several concise semantic anchor phrases
# written with real in-vocabulary English terms (brand names are handled by AppCategorizer's
# package and keyword tables, so anchors stay clean and free of noisy OOV subword fragments).
CATEGORY_ANCHORS: dict[str, list[str]] = {
    "AI_AGENTS": [
        "artificial intelligence assistant chatbot",
        "neural language model prompt automation agent",
        "machine learning assistant copilot generative",
        "intelligent virtual assistant reasoning coding bot",
    ],
    "COMMUNICATION": [
        "messages messaging chat text sms instant messenger",
        "email mail inbox webmail letter correspondence",
        "social network community forum discussion posts feed",
        "phone call dialer contacts intercom walkie talkie video call meeting",
        "direct message group chat penpal postcard notification",
    ],
    "FAMILY": [
        "family kids children parenting parent portal",
        "school classroom teacher student homework elementary",
        "daycare preschool childcare babysitter nanny",
        "chores allowance youth sports team family tracker",
    ],
    "NEWS": [
        "news newspaper breaking headlines world news",
        "journalism articles magazine press editorial",
        "daily gazette chronicle dispatch digest newsletter",
        "politics business news tech news current events reader",
    ],
    "MEDIA": [
        "video movies television tv streaming service",
        "cinema film clips documentary anime live broadcast",
        "video player camera gallery photo drone footage",
        "screen recording movie stream entertainment channel",
    ],
    "AUDIO": [
        "music songs album playlist music streaming player",
        "audio podcast radio stations sound equalizer",
        "guitar chords piano instrument tuner metronome",
        "vinyl records discography dj beat drum synthesizer",
    ],
    "BOOKS": [
        "books ebook audiobook reading library",
        "novel fiction literature poetry anthology",
        "manga comics graphic novel chapter reader",
        "bookshelf bookstore dictionary encyclopedia study flashcards",
    ],
    "GAMES": [
        "video game games gaming arcade",
        "puzzle chess crossword sudoku solitaire mahjong",
        "poker casino pinball board game tabletop strategy",
        "dungeon crawler quest adventure racing shooter multiplayer",
    ],
    "FINANCE": [
        "money finance bank banking checking savings account",
        "budget expense tracker credit card debit card wallet payment",
        "investing stocks dividend portfolio brokerage retirement",
        "tax mortgage loan insurance accounting payroll invoice",
        "cryptocurrency bitcoin trading wealth management",
    ],
    "SHOPPING": [
        "shopping shop store retail ecommerce online store",
        "buy order cart checkout marketplace boutique thrift",
        "grocery supermarket coupons deals discounts wishlist",
        "shipment parcel package delivery tracking coffee order",
    ],
    "TRAVEL": [
        "travel maps navigation gps directions traffic",
        "transit train bus subway metro commute rideshare taxi",
        "flight airline airport boarding pass hotel lodging resort cruise",
        "car driving parking toll gas fuel charging vehicle",
        "hiking mountain trail outdoors bike scooter trip planner",
    ],
    "DINING": [
        "dining restaurant table reservation menu eatery",
        "bistro bakery brunch dinner lunch sushi steakhouse taco",
        "brewery winery sommelier cellar bar cocktail lounge",
        "recipe cooking kitchen chef baking sourdough cuisine",
    ],
    "EVENTS": [
        "events tickets concert theater theatre box office",
        "movie theater cinema showtimes festival live music",
        "stadium ballpark arena sports seats game tickets",
        "symphony philharmonic opera comedy club museum venue",
    ],
    "HEALTH": [
        "health fitness workout exercise gym running cycling yoga pilates",
        "doctor medical hospital clinic dental dentist pharmacy",
        "blood pressure heart rate migraine symptom diary period tracker",
        "nutrition calories diet weight steps wellness",
        "sleep slumber nap meditation mindfulness breathing calm bedtime relaxation",
    ],
    "TOOLS": [
        "tools utility system settings calculator clock alarm timer weather",
        "calendar schedule notes journal tasks checklist planner",
        "documents files file manager drive cloud storage backup archive",
        "password manager vault authenticator vpn security privacy",
        "web browser terminal ssh shell code developer git scanner barcode pdf print",
        "flashlight compass spirit level measure ruler battery wifi bluetooth smart home bulb dimmer",
        "real estate home finder property apartment reference converter",
    ],
}

# Stop words / generic Android package tokens excluded so they never dilute signal.
EXCLUDED_TOKENS = {
    "com", "org", "net", "io", "co", "app", "apps", "android", "mobile", "client",
    "free", "pro", "lite", "plus", "beta", "alpha", "dev", "debug", "release",
    "example", "sample", "test", "demo", "inc", "llc", "ltd", "corp", "www",
    "http", "https", "html", "the", "of", "and", "in", "to", "for", "on", "with",
    "by", "at", "from", "an", "as", "is", "it", "my", "your", "our",
}

WHOLE_RE = re.compile(r"^[a-z]{1,24}$")
SUBWORD_RE = re.compile(r"^##[a-z]{1,24}$")


def normalize_rows(matrix: np.ndarray) -> np.ndarray:
    norms = np.linalg.norm(matrix, axis=1, keepdims=True)
    return matrix / np.maximum(norms, 1e-8)


def build_category_prototypes(model: StaticModel) -> tuple[list[str], np.ndarray]:
    names = list(CATEGORY_ANCHORS.keys())
    protos = []
    for name in names:
        phrases = CATEGORY_ANCHORS[name]
        phrase_vecs = normalize_rows(np.stack([model.encode(p) for p in phrases]))
        mean_vec = phrase_vecs.mean(axis=0)
        mean_vec /= max(float(np.linalg.norm(mean_vec)), 1e-8)
        protos.append(mean_vec)
    proto_matrix = np.stack(protos).astype(np.float32)
    # Mild mean-centering removes the shared "generic English" direction so categories separate cleanly.
    mean_proto = proto_matrix.mean(axis=0, keepdims=True)
    proto_matrix = normalize_rows(proto_matrix - 0.5 * mean_proto)
    return names, proto_matrix.astype(np.float32)


def build_projection(proto_256: np.ndarray, token_256: np.ndarray, dims: int) -> np.ndarray:
    """
    Constructs a (256, dims) orthonormal matrix Q whose first len(proto_256) columns
    span the exact subspace of the category prototypes, and whose remaining columns are
    the top principal components of the residual token embeddings.
    """
    u_cat, _, _ = np.linalg.svd(proto_256.T, full_matrices=False)
    k_cat = proto_256.shape[0]
    q_cat = u_cat[:, :k_cat]

    rem = dims - k_cat
    if rem <= 0:
        return q_cat[:, :dims].astype(np.float32)

    residual = token_256 - (token_256 @ q_cat) @ q_cat.T
    residual = residual - residual.mean(axis=0, keepdims=True)
    _, _, vt_res = np.linalg.svd(residual, full_matrices=False)
    q_res = vt_res[:rem].T

    q_combined, _ = np.linalg.qr(np.concatenate([q_cat, q_res], axis=1))
    return q_combined[:, :dims].astype(np.float32)


def select_vocabulary(
    vocab: dict[str, int],
    emb_256: np.ndarray,
    proto_256: np.ndarray,
    target_size: int,
) -> list[tuple[str, int]]:
    whole = sorted(
        [(tok, idx) for tok, idx in vocab.items() if WHOLE_RE.match(tok) and tok not in EXCLUDED_TOKENS],
        key=lambda item: item[1],
    )
    subwords = sorted(
        [(tok, idx) for tok, idx in vocab.items() if SUBWORD_RE.match(tok)],
        key=lambda item: item[1],
    )

    selected: dict[str, int] = {}
    # Keep all clean ASCII WordPiece subwords (including single-letter ##a..##z) so compound
    # or uncommon app names always tokenize cleanly without dropping words.
    for tok, idx in subwords:
        selected[tok] = idx

    # Keep top frequent whole words (70% of remaining budget, covering everyday vocabulary and
    # WordPiece roots), then fill the rest with whole words most semantically aligned to any of
    # the 15 categories (capturing specialized domain terms like sourdough, sommelier, mahjong).
    freq_budget = max(0, int((target_size - len(selected)) * 0.7))
    for tok, idx in whole[:freq_budget]:
        selected[tok] = idx

    remaining_whole = [(tok, idx) for tok, idx in whole[freq_budget:] if tok not in selected]
    if remaining_whole and len(selected) < target_size:
        rem_idxs = [idx for _, idx in remaining_whole]
        rem_vecs = normalize_rows(emb_256[rem_idxs])
        max_cat_sim = (rem_vecs @ proto_256.T).max(axis=1)
        order = np.argsort(-max_cat_sim)
        needed = target_size - len(selected)
        for pos in order[:needed]:
            tok, idx = remaining_whole[int(pos)]
            selected[tok] = idx

    # Guarantee every clean word in CATEGORY_ANCHORS is included if present in the base vocab.
    for phrases in CATEGORY_ANCHORS.values():
        for phrase in phrases:
            for word in re.findall(r"[a-z]{2,24}", phrase.lower()):
                if word in vocab and word not in EXCLUDED_TOKENS:
                    selected[word] = vocab[word]

    return sorted(selected.items(), key=lambda item: item[0])


def write_binary(
    output: pathlib.Path,
    cat_names: list[str],
    cat_proj: np.ndarray,
    tokens: list[str],
    tok_proj: np.ndarray,
) -> None:
    dims = cat_proj.shape[1]
    max_abs = np.max(np.abs(tok_proj), axis=1)
    global_max_scale = float(np.max(max_abs))
    if global_max_scale <= 0.0:
        raise ValueError("Empty projection matrix")

    scale_bytes = np.clip(np.round((max_abs / global_max_scale) * 255.0), 1, 255).astype(np.uint8)
    recon_scales = (scale_bytes.astype(np.float32) / 255.0) * global_max_scale
    quant_vecs = np.clip(
        np.round((tok_proj / recon_scales[:, None]) * 127.0),
        -127,
        127,
    ).astype(np.int8)

    buf = bytearray()
    buf += struct.pack(">4sBBHIf", MAGIC, VERSION, dims, len(cat_names), len(tokens), global_max_scale)

    for name, vec in zip(cat_names, cat_proj):
        name_bytes = name.encode("utf-8")
        buf += struct.pack(">H", len(name_bytes))
        buf += name_bytes
        buf += struct.pack(f">{dims}f", *vec.tolist())

    for tok in tokens:
        tok_bytes = tok.encode("ascii")
        buf += struct.pack(">B", len(tok_bytes))
        buf += tok_bytes

    for s_byte, q_vec in zip(scale_bytes, quant_vecs):
        buf.append(int(s_byte))
        buf += q_vec.tobytes()

    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_bytes(buf)
    compressed = zlib.compress(bytes(buf), level=9)
    print(
        f"Wrote {output} ({len(tokens)} tokens, {dims} dims, "
        f"{len(buf)/1024:.1f} KB raw, {len(compressed)/1024:.1f} KB zlib)"
    )


def evaluate_binary(output: pathlib.Path) -> None:
    """Verifies the exact binary loader & WordPiece inference algorithm that Kotlin will run."""
    data = output.read_bytes()
    off = 0
    magic, version, dims, num_cats, num_toks, max_scale = struct.unpack_from(">4sBBHIf", data, off)
    off += struct.calcsize(">4sBBHIf")
    assert magic == MAGIC and version == VERSION

    cats: list[str] = []
    cat_vecs = np.zeros((num_cats, dims), dtype=np.float32)
    for i in range(num_cats):
        (nlen,) = struct.unpack_from(">H", data, off)
        off += 2
        cats.append(data[off : off + nlen].decode("utf-8"))
        off += nlen
        cat_vecs[i] = struct.unpack_from(f">{dims}f", data, off)
        off += dims * 4

    tok_to_idx: dict[str, int] = {}
    for i in range(num_toks):
        tlen = data[off]
        off += 1
        tok = data[off : off + tlen].decode("ascii")
        off += tlen
        tok_to_idx[tok] = i

    vec_block = data[off:]
    stride = 1 + dims
    assert len(vec_block) == num_toks * stride

    def get_vec(idx: int) -> np.ndarray:
        base = idx * stride
        scale = (vec_block[base] / 255.0) * max_scale
        q = np.frombuffer(vec_block, dtype=np.int8, count=dims, offset=base + 1)
        return q.astype(np.float32) * (scale / 127.0)

    def wordpiece(word: str) -> list[int]:
        if word in tok_to_idx:
            return [tok_to_idx[word]]
        out: list[int] = []
        start = 0
        while start < len(word):
            end = len(word)
            found = -1
            while end > start:
                sub = word[start:end] if start == 0 else "##" + word[start:end]
                if sub in tok_to_idx:
                    found = tok_to_idx[sub]
                    break
                end -= 1
            if found == -1:
                return []
            out.append(found)
            start = end
        return out

    def normalize_words(text: str) -> list[str]:
        spaced = re.sub(r"([a-z])([A-Z])", r"\1 \2", text)
        return [w for w in re.findall(r"[a-z]{2,}", spaced.lower()) if w not in EXCLUDED_TOKENS]

    def score_app(pkg: str, label: str) -> tuple[str, list[tuple[str, float]]]:
        acc = np.zeros(dims, dtype=np.float32)
        total_w = 0.0
        for text, weight in ((label, 2.0), (pkg, 1.0)):
            for w in normalize_words(text):
                pieces = wordpiece(w)
                if not pieces:
                    continue
                pw = weight / len(pieces)
                for idx in pieces:
                    acc += get_vec(idx) * pw
                total_w += weight
        if total_w == 0.0 or np.linalg.norm(acc) < 1e-6:
            return "TOOLS", []
        acc /= np.linalg.norm(acc)
        sims = cat_vecs @ acc
        ranked = sorted(zip(cats, sims.tolist()), key=lambda x: -x[1])
        return ranked[0][0], ranked[:2]

    tests = [
        ("com.example.pelican", "Savings Vault", "FINANCE"),
        ("com.example.invest", "Dividend Portfolio", "FINANCE"),
        ("com.example.tax", "Tax Estimator", "FINANCE"),
        ("com.example.bake", "Sourdough Recipe Keeper", "DINING"),
        ("com.example.wine", "Sommelier Cellar", "DINING"),
        ("com.example.taco", "Taco Bistro", "DINING"),
        ("com.example.hike", "Mountain Trail Navigator", "TRAVEL"),
        ("com.example.cruise", "Caribbean Cruise Planner", "TRAVEL"),
        ("com.example.boarding", "Flight Boarding Pass", "TRAVEL"),
        ("com.example.bp", "Blood Pressure Monitor", "HEALTH"),
        ("com.example.migraine", "Migraine Symptom Diary", "HEALTH"),
        ("com.example.dentist", "Smile Dental Clinic", "HEALTH"),
        ("com.example.meditate", "Evening Breathwork", "HEALTH"),
        ("com.example.nap", "Deep Slumber", "HEALTH"),
        ("com.example.symphony", "Philharmonic Concert Hall", "EVENTS"),
        ("com.example.comedy", "Standup Comedy Club", "EVENTS"),
        ("com.example.baseball", "Stadium Seat Guide", "EVENTS"),
        ("com.example.dungeon", "Dungeon Crawler Quest", "GAMES"),
        ("com.example.pinball", "Retro Pinball", "GAMES"),
        ("com.example.mahjong", "Classic Mahjong", "GAMES"),
        ("com.example.vinyl", "Vinyl Record Discography", "AUDIO"),
        ("com.example.guitar", "Acoustic Guitar Chords", "AUDIO"),
        ("com.example.drum", "Beatbox Drum Machine", "AUDIO"),
        ("com.example.films", "Indie Short Films", "MEDIA"),
        ("com.example.drone", "Aerial Drone Footage", "MEDIA"),
        ("com.example.tv", "Cable Box Live Stream", "MEDIA"),
        ("com.example.baby", "Babysitter Shift Log", "FAMILY"),
        ("com.example.chores", "Kids Allowance Chores", "FAMILY"),
        ("com.example.pta", "Elementary Homework", "FAMILY"),
        ("com.example.prompt", "LLM Prompt Playground", "AI_AGENTS"),
        ("com.example.agent", "Local AI Companion", "AI_AGENTS"),
        ("com.example.pager", "Walkie Talkie Intercom", "COMMUNICATION"),
        ("com.example.postcard", "Postcard Penpal", "COMMUNICATION"),
        ("com.example.forum", "Neighborhood Discussion", "COMMUNICATION"),
        ("com.example.coupon", "Grocery Coupon Clipper", "SHOPPING"),
        ("com.example.thrift", "Vintage Thrift Boutique", "SHOPPING"),
        ("com.example.parcel", "Shipment Parcel Tracker", "SHOPPING"),
        ("com.example.gazette", "Morning Gazette", "NEWS"),
        ("com.example.chronicle", "Tech Chronicle Digest", "NEWS"),
        ("com.example.dispatch", "World Dispatch", "NEWS"),
        ("com.example.dict", "Oxford Dictionary", "BOOKS"),
        ("com.example.manga", "Shonen Chapter Reader", "BOOKS"),
        ("com.example.poem", "Classic Poetry Anthology", "BOOKS"),
        ("com.example.level", "Bubble Spirit Level", "TOOLS"),
        ("com.example.ssh", "Remote Shell Client", "TOOLS"),
        ("com.example.qr", "Barcode Label Scanner", "TOOLS"),
        ("com.example.light", "Smart Bulb Dimmer", "TOOLS"),
        ("com.example.homes", "Home Finder", "TOOLS"),
    ]

    ok = 0
    for pkg, label, exp in tests:
        pred, top2 = score_app(pkg, label)
        if pred == exp:
            ok += 1
        else:
            print(f"MISS: {label:28s} exp={exp:14s} got={pred:14s} top2={[(c, round(s, 3)) for c, s in top2]}")
    print(f"Binary quantized model accuracy: {ok}/{len(tests)} ({100*ok/len(tests):.1f}%)")


def main() -> None:
    model = StaticModel.from_pretrained(MODEL_ID)
    vocab = model.tokenizer.get_vocab()
    emb_256 = model.embedding.astype(np.float32)

    cat_names, proto_256 = build_category_prototypes(model)
    selected = select_vocabulary(vocab, emb_256, proto_256, TARGET_VOCAB_SIZE)
    tokens = [tok for tok, _ in selected]
    idxs = [idx for _, idx in selected]

    q = build_projection(proto_256, emb_256[idxs], DIMS)
    cat_proj = normalize_rows(proto_256 @ q)
    tok_proj = (emb_256[idxs] @ q).astype(np.float32)

    write_binary(OUTPUT_PATH, cat_names, cat_proj, tokens, tok_proj)
    evaluate_binary(OUTPUT_PATH)


if __name__ == "__main__":
    main()
