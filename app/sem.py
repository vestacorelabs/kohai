"""The language model on the server's processor ("something small, a model that runs on
the CPU", then "one model for everything, relatively strong but fast on the processor, like Discourse").

Two models, one in use: whichever install.sh put in <data>/models (it picks by the machine's memory).
  bge-m3       BAAI, MIT license, 568M parameters, 8-bit ONNX, about 570 MB on disk and 600 MB of memory. One of the
               three models Discourse offers for its related topics and AI search. On our Hebrew test set (28 support
               questions against 30 guides): the right guide first 21 times, in the first three all 28 times.
               About 0.12 s a search on two cores.
  minilm       paraphrase-multilingual-MiniLM-L12-v2, Apache-2.0, 118M parameters, 120 MB, for small servers (under
               3 GB of memory). The right guide first 18 times, in the first three 24 times. About 0.01 s a search.
Each turns a text into a vector, in Hebrew, English and about 100 more languages, so texts that say the same thing
in other words come out close. Nothing leaves the server. Without a model (no network at install, or
KOHAI_MODEL=off) everything works by words, as before.
"""
import os
import re
import tempfile
import threading
from pathlib import Path

from . import config

# name: (folder, pooling, whole answer in other words, key point found, related posts, maybe already written)
MODELS = {
    "bge-m3": ("bge-m3", "cls", 0.80, 0.70, 0.55, 0.62),
    "minilm": ("minilm", "mean", 0.82, 0.60, 0.45, 0.55),
}
_root = Path(os.environ.get("KOHAI_MODEL_DIR") or (config.DATA_DIR / "models"))


def _pick():
    """The model that is there: bge-m3 first. KOHAI_MODEL_DIR may also point straight at one model's folder."""
    if (_root / "model.onnx").is_file():
        return ("bge-m3" if "bge" in _root.name else "minilm"), _root
    for name, spec in MODELS.items():
        d = _root / spec[0]
        if (d / "model.onnx").is_file() and (d / "tokenizer.json").is_file():
            return name, d
    return None, None


NAME, MODEL_DIR = _pick()
_spec = MODELS.get(NAME or "minilm")
POOL, SAME, POINT, RELATED, SIMILAR = _spec[1], _spec[2], _spec[3], _spec[4], _spec[5]
_lock = threading.Lock()
_st = {"s": None, "tok": None, "tried": False, "err": ""}


def enabled():
    return os.environ.get("KOHAI_MODEL", "on") != "off" and NAME is not None


# What the last load in this container ended with. `kohai check` runs in a process of its own, and loading the model
# there a second time took hundreds of MB more beside the server's copy, and minutes on a small machine.
_NOTE = Path(tempfile.gettempdir()) / "kohai-model-state"


def _note(state):
    try:
        _NOTE.write_text(state, encoding="utf-8")
    except OSError:
        pass


def last_state():
    """For `kohai check`: what the running server found, without loading the model again. Loads it only when the
    server has not needed it yet."""
    if not enabled():
        return "off"
    try:
        s = _NOTE.read_text(encoding="utf-8")
    except OSError:
        s = ""
    return s if s in ("error", "ready " + NAME) else status()


def _load():
    with _lock:
        if _st["tried"]:
            return _st["s"] is not None
        _st["tried"] = True
        try:
            import onnxruntime as ort
            from tokenizers import Tokenizer
            tok = Tokenizer.from_file(str(MODEL_DIR / "tokenizer.json"))
            tok.enable_truncation(512 if NAME == "bge-m3" else 128)
            tok.enable_padding()
            so = ort.SessionOptions()
            so.intra_op_num_threads = 2
            so.inter_op_num_threads = 1
            _st["s"] = ort.InferenceSession(str(MODEL_DIR / "model.onnx"), so, providers=["CPUExecutionProvider"])
            _st["tok"] = tok
            _note("ready " + NAME)
            return True
        except Exception as e:  # a missing package or a broken file: the words decide alone
            _st["err"] = type(e).__name__
            _note("error")
            return False


def status():
    """For the settings page: off, ready (with the model's name) or error."""
    if not enabled():
        return "off"
    return ("ready " + NAME) if _load() else "error"


_run = threading.Lock()


def embed(texts):
    """Unit vectors for the texts, or None when the model is not there."""
    if not texts or not enabled() or not _load():
        return None
    import numpy as np
    s, tok = _st["s"], _st["tok"]
    out_all = []
    texts = [str(t)[:2000] for t in texts]
    for i in range(0, len(texts), 16):  # in small batches: a long post padded with short ones wastes time
        enc = tok.encode_batch(texts[i:i + 16])
        ids = np.array([e.ids for e in enc], dtype=np.int64)
        mask = np.array([e.attention_mask for e in enc], dtype=np.int64)
        feed = {"input_ids": ids, "attention_mask": mask}
        if any(x.name == "token_type_ids" for x in s.get_inputs()):
            feed["token_type_ids"] = np.zeros_like(ids)
        with _run:
            out = s.run(None, feed)[0]
        v = out[:, 0] if POOL == "cls" else (out * mask[..., None]).sum(1) / np.maximum(mask.sum(1, keepdims=True), 1)
        out_all.append(v / np.maximum(np.linalg.norm(v, axis=1, keepdims=True), 1e-9))
    return np.concatenate(out_all).astype("float32")


def _pieces(answer):
    """The whole answer and its sentences, so one point inside a long answer is found too."""
    parts = [p.strip() for p in re.split(r"[.\n;!?]+|,\s+", answer) if len(p.strip()) >= 3]
    return [answer.strip()] + parts[:30]


def same(answer, accepted):
    """True when the answer says one of the accepted answers in other words."""
    acc = [a for a in accepted if str(a).strip()]
    if not acc or not str(answer).strip():
        return False
    v = embed([answer] + acc)
    if v is None:
        return False
    return float((v[1:] @ v[0]).max()) >= SAME


def points_found(answer, points):
    """For each key point: was it found in the answer (by meaning). None when the model is not there."""
    if not points or not str(answer).strip():
        return None
    pieces = _pieces(str(answer))
    v = embed(pieces + list(points))
    if v is None:
        return None
    a, p = v[:len(pieces)], v[len(pieces):]
    # a point of one or two words is checked by its words only: the model is unreliable on bare words
    return [len(str(points[i]).split()) >= 3 and float((a @ p[i]).max()) >= POINT for i in range(len(points))]
