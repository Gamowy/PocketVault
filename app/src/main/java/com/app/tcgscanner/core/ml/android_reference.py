"""Wzorcowa implementacja rozpoznawania tak, jak ma działać na telefonie (do przeniesienia 1:1 do Kotlina).

Ścieżka rozpoznania używa tylko numpy i interpretera .tflite: nie korzysta z OpenCV ani z pakietu cardrec,
żeby było widać, co dokładnie trzeba zaimplementować. Opis słowny: docs/ANDROID.md.

  python android_reference.py eval   --export export --photos data/photos_labeled/val
  python android_reference.py golden --export export --photos data/photos_labeled/val
  python android_reference.py check  --export export
  python android_reference.py threshold-data --out <tmp>/thr.csv

check:  sprawdza implementację na <export>/golden z tolerancjami z ANDROID.md (wzór testu dla aplikacji).
eval:   trafność tego przepisu na zdjęciach (kandydaci z detekcji jak w evaluate.py oraz symulacja ramki).
golden: przypadki testowe dla aplikacji w <export>/golden + kopia specyfikacji i tego pliku do <export>.
Wymaga ai-edge-litert (Docker: Dockerfile.export). Tylko val: test jest zużyty dla obecnej wersji.
"""

from __future__ import annotations

import argparse
import json
import shutil
from functools import lru_cache
from pathlib import Path

import numpy as np

CARD_W, CARD_H = 400, 560  # karta po wyprostowaniu (proporcje 5:7)
EMB_SIZE = 224  # wejście modelu
ART_BOX = (32, 56, 368, 280)  # x0, y0, x1, y1 ilustracji na karcie 400x560
INSETS = (0.0, 0.02, 0.04, 0.06, 0.08)  # wcięcia wycinków z ramki (ułamek wymiaru ramki z każdej strony)
PHASH_WEIGHT = 0.5  # hybrid = emb_sim + PHASH_WEIGHT * phash_sim
FRAME_MARGIN = 0.05  # margines tła w symulowanej ramce (eval, golden)
# Pewność = hybrid top-1 + przewaga nad najlepszą kartą o innej nazwie. Progi z threshold-data: val (2026-11-28)
# + zdjęcia bez karty (2026-12-06, przy 1,06 plakat dostawał "recognized"; 1,10 = 0 fałszywych na 72 ramkach).
CONF_HIGH = 1.10  # od tego: "recognized"
CONF_LOW = 0.92  # poniżej: "not_recognized"; pomiędzy: "uncertain" (pokaż top-5 do wyboru)


# ---------------------------------------------------------------- zmiana rozmiaru


@lru_cache(maxsize=64)
def axis_weights(n_in: int, n_out: int) -> np.ndarray:
    """Macierz wag (n_out, n_in) dla jednej osi.

    Zmniejszanie: piksel wyjściowy i = średnia pikseli wejściowych z odcinka [i*s, (i+1)*s), s = n_in / n_out,
    piksele na brzegach odcinka wchodzą z wagą równą pokrytej części (tak liczy OpenCV INTER_AREA).
    Powiększanie (rzadkie, wycinek mniejszy niż 400x560): interpolacja dwuliniowa ze środkami pikseli.
    Zmniejszanie daje co do piksela to samo co cv2.resize(INTER_AREA); przy powiększaniu OpenCV liczy inaczej,
    ale to bez znaczenia: baza jest już policzona, a telefon zmniejsza wycinek z aparatu.
    """
    s = n_in / n_out
    w = np.zeros((n_out, n_in), np.float64)
    if s >= 1.0:
        for i in range(n_out):
            a, b = i * s, (i + 1) * s
            for j in range(int(np.floor(a)), min(n_in, int(np.ceil(b)))):
                w[i, j] = (min(b, j + 1.0) - max(a, float(j))) / s
    else:
        for i in range(n_out):
            x = (i + 0.5) * s - 0.5
            j = int(np.floor(x))
            f = x - j
            w[i, min(max(j, 0), n_in - 1)] += 1.0 - f
            w[i, min(max(j + 1, 0), n_in - 1)] += f
    return w


def resize(img: np.ndarray, w: int, h: int, round_u8: bool = True) -> np.ndarray:
    """img (H, W) albo (H, W, C) -> (h, w[, C]). Osobno w pionie i w poziomie (filtr separowalny)."""
    wy, wx = axis_weights(img.shape[0], h), axis_weights(img.shape[1], w)
    x = img.astype(np.float64)
    out = np.tensordot(wy, x, axes=(1, 0))  # (h, W, ...)
    out = np.moveaxis(np.tensordot(wx, out, axes=(1, 1)), 0, 1)  # (h, w, ...)
    if round_u8:
        return np.clip(np.floor(out + 0.5), 0, 255).astype(np.uint8)
    return out


def rotate180(img: np.ndarray) -> np.ndarray:
    return img[::-1, ::-1].copy()


# ---------------------------------------------------------------- cechy


_DCT = np.cos(np.pi * np.outer(np.arange(16), 2 * np.arange(64) + 1) / 128.0)  # (16, 64)


def phash_bits(rgb: np.ndarray) -> np.ndarray:
    """pHash 256 bitów: szarość -> 64x64 -> DCT (16x16 najniższych częstotliwości) -> bit = współczynnik > mediana."""
    r, g, b = (rgb[..., k].astype(np.float64) for k in range(3))
    gray = np.floor(0.299 * r + 0.587 * g + 0.114 * b + 0.5)  # zaokrąglona do całkowitej 0..255
    g64 = resize(gray, 64, 64, round_u8=False)  # bez zaokrąglania
    d = _DCT @ g64 @ _DCT.T  # d[u][v] = sum_y sum_x g64[y][x] cos(pi u (2y+1)/128) cos(pi v (2x+1)/128)
    return (d > np.median(d)).ravel()  # kolejność wierszami: indeks = u * 16 + v


def card_phash(card_rgb: np.ndarray) -> tuple[np.ndarray, np.ndarray]:
    x0, y0, x1, y1 = ART_BOX
    return phash_bits(card_rgb), phash_bits(card_rgb[y0:y1, x0:x1])


def model_input(card_rgb: np.ndarray) -> np.ndarray:
    """Karta 400x560 RGB uint8 -> tensor float32 [1, 224, 224, 3] w [0, 1] (ściśnięcie bez zachowania proporcji)."""
    return (resize(card_rgb, EMB_SIZE, EMB_SIZE).astype(np.float32) / 255.0)[None]


def frame_crops(frame_rgb: np.ndarray, insets=INSETS) -> list[np.ndarray]:
    """Wycinek z ramki (dowolny rozmiar) -> lista kart 400x560, każda z innym wcięciem."""
    H, W = frame_rgb.shape[:2]
    cards = []
    for t in insets:
        x0, x1 = int(t * W), int(W - t * W)
        y0, y1 = int(t * H), int(H - t * H)
        cards.append(resize(frame_rgb[y0:y1, x0:x1], CARD_W, CARD_H))
    return cards


# ---------------------------------------------------------------- baza i dopasowanie


def hex_bits(bits: np.ndarray) -> str:
    return np.packbits(bits).tobytes().hex()


class PhonePipeline:
    def __init__(self, export_dir: str | Path, num_threads: int = 4, model_file: str = "card_embedder.tflite"):
        from ai_edge_litert.interpreter import Interpreter

        d = Path(export_dir)
        self.meta = json.loads((d / "cards_meta.json").read_text(encoding="utf-8"))
        n = len(self.meta)
        self.emb = np.fromfile(d / "card_embeddings.f16", dtype="<f2").reshape(n, 960).astype(np.float32)
        ph = np.unpackbits(np.fromfile(d / "card_phash.bin", dtype=np.uint8).reshape(n, 64), axis=1).astype(bool)
        self.ph_full, self.ph_art = ph[:, :256], ph[:, 256:]
        self.interp = Interpreter(str(d / model_file), num_threads=num_threads)
        self.interp.allocate_tensors()
        self._in = self.interp.get_input_details()[0]["index"]
        self._out = self.interp.get_output_details()[0]["index"]

    def embed(self, x: np.ndarray) -> np.ndarray:
        self.interp.set_tensor(self._in, x)
        self.interp.invoke()
        return self.interp.get_tensor(self._out)[0].copy()

    def score_card(self, card_rgb: np.ndarray) -> dict:
        """Jedna karta 400x560 w jednej orientacji -> podobieństwa do wszystkich kart z bazy."""
        x = model_input(card_rgb)
        e = self.embed(x)
        f, a = card_phash(card_rgb)
        emb_sim = self.emb @ e
        ph_sim = 0.5 * (1.0 - (self.ph_full != f).sum(1) / 256.0) + 0.5 * (1.0 - (self.ph_art != a).sum(1) / 256.0)
        return {"input": x, "embedding": e, "phash_full": f, "phash_art": a,
                "emb_sim": emb_sim, "phash_sim": ph_sim, "hybrid": emb_sim + PHASH_WEIGHT * ph_sim}

    def recognize_cards(self, cards_rgb: list[np.ndarray], top_k: int = 5) -> dict:
        """Każda karta w orientacji 0° i 180°; wygrywa ta, której najlepszy wynik hybrid jest najwyższy."""
        best = None
        for ci, c in enumerate(cards_rgb):
            for rot in (0, 180):
                s = self.score_card(c if rot == 0 else rotate180(c))
                top = float(s["hybrid"].max())
                if best is None or top > best[0]:
                    best = (top, ci, rot, s)
        _, ci, rot, s = best
        order = np.argsort(-s["hybrid"], kind="stable")[:top_k]
        conf, margin = self.confidence(s["hybrid"])
        status = "recognized" if conf >= CONF_HIGH else "uncertain" if conf >= CONF_LOW else "not_recognized"
        return {"candidate": ci, "rotation": rot, "scores": s, "status": status,
                "confidence": conf, "margin": margin, "top": [
            {"id": self.meta[i]["id"], "row": int(i), "hybrid": float(s["hybrid"][i]),
             "emb_sim": float(s["emb_sim"][i]), "phash_sim": float(s["phash_sim"][i])} for i in order]}

    def confidence(self, hybrid: np.ndarray) -> tuple[float, float]:
        """(pewność, przewaga): przewaga = top-1 minus najlepsza karta o innej nazwie niż top-1.
        Reprinty tej samej karty (ta sama nazwa) nie obniżają pewności."""
        i = int(hybrid.argmax())
        name = self.meta[i]["name"]
        other = max(float(hybrid[j]) for j in range(len(self.meta)) if self.meta[j]["name"] != name)
        margin = float(hybrid[i]) - other
        return float(hybrid[i]) + margin, margin

    def recognize_frame(self, frame_rgb: np.ndarray, top_k: int = 5) -> dict:
        return self.recognize_cards(frame_crops(frame_rgb), top_k)


# ---------------------------------------------------------------- eval / golden (tu już wolno OpenCV i cardrec)


def _photos(photos: Path):
    from cardrec.index import IMG_EXT, read_image

    for f in sorted(p for p in photos.rglob("*") if p.suffix.lower() in IMG_EXT):
        cond = f.name.split("__")[0] if "__" in f.name else ""
        yield f, f.parent.name, cond, read_image(f)


def _locate(img_bgr):
    """Kandydaci jak w Recognizer.locate (RGB 400x560) + czworokąty."""
    import cv2

    from cardrec.detect import find_card_candidates, warp_card

    quads = find_card_candidates(img_bgr, 8)
    cards = [warp_card(img_bgr, q) for q in quads]
    cards.append(cv2.resize(img_bgr, (CARD_W, CARD_H), interpolation=cv2.INTER_AREA))
    return [*quads, None], [c[..., ::-1].copy() for c in cards]


def _sim_frame(img_bgr, quad, margin=FRAME_MARGIN):
    """Symulacja ramki: prostokąt otaczający wykrytą kartę + margines tła, bez prostowania perspektywy."""
    x0, y0 = quad.min(0)
    x1, y1 = quad.max(0)
    w, h = x1 - x0, y1 - y0
    H, W = img_bgr.shape[:2]
    x0, x1 = int(max(0, x0 - margin * w)), int(min(W, x1 + margin * w))
    y0, y1 = int(max(0, y0 - margin * h)), int(min(H, y1 + margin * h))
    return img_bgr[y0:y1, x0:x1, ::-1].copy()


def _center_frame(img_bgr, frac=0.7):
    """Ramka 5:7 na środku kadru, szeroka na frac szerokości zdjęcia (jak nakładka w aplikacji) -> RGB."""
    H, W = img_bgr.shape[:2]
    h = min(H, int(frac * W * 7 / 5))
    w = int(h * 5 / 7)
    x0, y0 = (W - w) // 2, (H - h) // 2
    return img_bgr[y0:y0 + h, x0:x0 + w, ::-1].copy()


def cmd_eval(a):
    pipe = PhonePipeline(a.export, model_file=a.model)
    print(f"Model: {a.model}")
    row = {c["id"]: i for i, c in enumerate(pipe.meta)}
    n = hit_full = hit_frame = n_frame = 0
    for f, label, _, img in _photos(Path(a.photos)):
        if label not in row:
            continue
        quads, cards = _locate(img)
        r = pipe.recognize_cards(cards)
        n += 1
        hit_full += r["top"][0]["row"] == row[label]
        q = quads[r["candidate"]]
        if q is not None:
            n_frame += 1
            hit_frame += pipe.recognize_frame(_sim_frame(img, q))["top"][0]["row"] == row[label]
    print(f"Kandydaci z detekcji (jak evaluate.py, hybrid): top-1 {hit_full / n * 100:.1f}% ({hit_full}/{n})")
    print(f"Symulowana ramka (margines {FRAME_MARGIN:.0%}, {len(INSETS)} wcięć): "
          f"top-1 {hit_frame / n_frame * 100:.1f}% ({hit_frame}/{n_frame}, bez zdjęć bez wykrytej karty)")


def _card_case(pipe, card_rgb):
    """Oczekiwane wartości dla jednej karty 400x560 (orientacja 0° i 180°) + wynik końcowy."""
    out = {}
    for rot in (0, 180):
        s = pipe.score_card(card_rgb if rot == 0 else rotate180(card_rgb))
        out[f"rot{rot}"] = {"phash_full": hex_bits(s["phash_full"]), "phash_art": hex_bits(s["phash_art"]),
                            "embedding": [round(float(v), 7) for v in s["embedding"]],
                            "best_hybrid": float(s["hybrid"].max())}
    r = pipe.recognize_cards([card_rgb])
    out["result"] = {"rotation": r["rotation"], "status": r["status"], "confidence": r["confidence"],
                     "margin": r["margin"], "top5": r["top"]}
    return out, s


def _frame_expect(png_name, frame, fr, save_png):
    return {"png": save_png(png_name, frame), "size": [frame.shape[1], frame.shape[0]],
            "best_inset": INSETS[fr["candidate"]], "rotation": fr["rotation"], "status": fr["status"],
            "confidence": fr["confidence"], "margin": fr["margin"], "top5": fr["top"]}


def cmd_golden(a):
    import cv2

    pipe = PhonePipeline(a.export)
    row = {c["id"]: i for i, c in enumerate(pipe.meta)}
    gold = Path(a.export) / "golden"
    if gold.exists():
        shutil.rmtree(gold)
    gold.mkdir(parents=True)

    def save_png(name, rgb):
        cv2.imwrite(str(gold / name), np.ascontiguousarray(rgb[..., ::-1]))
        return name

    # Wybór: po kilka zdjęć z każdego warunku (stabilnie, co k-te), w tym przynajmniej jedno odwrócone o 180°.
    by_cond: dict[str, list] = {}
    for f, label, cond, img in _photos(Path(a.photos)):
        if label in row:
            by_cond.setdefault(cond, []).append((f, label, img))
    picked = []
    for cond, items in sorted(by_cond.items()):
        step = max(1, len(items) // a.per_condition)
        picked += [(cond, *it) for it in items[::step][: a.per_condition]]

    cases, n_ok = [], 0
    for k, (cond, f, label, img) in enumerate(picked):
        quads, cards = _locate(img)
        r = pipe.recognize_cards(cards)
        card = cards[r["candidate"]]
        name = f"photo{k:02d}"
        case = {"name": name, "source": f"zdjęcie ({cond})", "label": label,
                "card_png": save_png(f"{name}_card.png", card)}
        cc, s0 = _card_case(pipe, card)
        case["input224_png"] = save_png(f"{name}_input224.png", np.round(model_input(card)[0] * 255).astype(np.uint8))
        case.update(cc)
        q = quads[r["candidate"]]
        if q is not None:
            frame = _sim_frame(img, q)
            if max(frame.shape[:2]) > 1000:  # mniejsze pliki; wycinki nadal większe niż 400x560
                sc = 1000 / max(frame.shape[:2])
                frame = resize(frame, int(frame.shape[1] * sc), int(frame.shape[0] * sc))
            fr = pipe.recognize_frame(frame)
            case["frame"] = _frame_expect(f"{name}_frame.png", frame, fr, save_png)
        cases.append(case)

    # Ten sam pierwszy przypadek odwrócony do góry nogami: oczekiwana orientacja 180°.
    first = cases[0]
    card = rotate180(cv2.imread(str(gold / first["card_png"]))[..., ::-1])
    case = {"name": "flip00", "source": f"{first['name']} obrócone o 180°", "label": first["label"],
            "card_png": save_png("flip00_card.png", card),
            "input224_png": save_png("flip00_input224.png", np.round(model_input(card)[0] * 255).astype(np.uint8))}
    case.update(_card_case(pipe, card)[0])
    if "frame" in first:
        frame = rotate180(cv2.imread(str(gold / first["frame"]["png"]))[..., ::-1])
        fr = pipe.recognize_frame(frame)
        case["frame"] = _frame_expect("flip00_frame.png", frame, fr, save_png)
    cases.append(case)

    # Karta spoza bazy (promka bez skanu w TCGdex): oczekiwany status not_recognized albo uncertain.
    outside = [(f, label, img) for f, label, _, img in _photos(Path(a.outside))] if Path(a.outside).exists() else []
    best_out = None
    for f, label, img in outside:
        quads, cards = _locate(img)
        r = pipe.recognize_cards(cards)
        if quads[r["candidate"]] is not None and (best_out is None or r["confidence"] < best_out[0]):
            best_out = (r["confidence"], label, cards[r["candidate"]], _sim_frame(img, quads[r["candidate"]]))
    if best_out is not None:
        _, label, card, frame = best_out
        if max(frame.shape[:2]) > 1000:
            sc = 1000 / max(frame.shape[:2])
            frame = resize(frame, int(frame.shape[1] * sc), int(frame.shape[0] * sc))
        case = {"name": "outside00", "source": "karta spoza bazy", "label": label,
                "card_png": save_png("outside00_card.png", card),
                "input224_png": save_png("outside00_input224.png", np.round(model_input(card)[0] * 255).astype(np.uint8))}
        case.update(_card_case(pipe, card)[0])
        case["frame"] = _frame_expect("outside00_frame.png", frame, pipe.recognize_frame(frame), save_png)
        cases.append(case)

    # Dwa czyste skany z bazy (top-1 = ta sama karta). Bierzemy takie bez reprintu o prawie równym wyniku,
    # żeby kolejność top-5 w teście nie zależała od drobnych różnic numerycznych.
    db = json.loads(Path(a.db, "cards.json").read_text(encoding="utf-8"))
    k, i = 0, len(db) // 3
    while k < 2 and i < len(db):
        c = db[i]
        i += 97
        scan = cv2.imread(str(Path(a.db) / c["file"]))
        card = resize(scan[..., ::-1].copy(), CARD_W, CARD_H)
        cc, _ = _card_case(pipe, card)
        t = cc["result"]["top5"]
        if t[0]["id"] != c["id"] or t[0]["hybrid"] - t[1]["hybrid"] < 0.05:
            continue
        name = f"scan{k:02d}"
        case = {"name": name, "source": "skan z bazy", "label": c["id"], "card_png": save_png(f"{name}_card.png", card),
                "input224_png": save_png(f"{name}_input224.png", np.round(model_input(card)[0] * 255).astype(np.uint8))}
        case.update(cc)
        cases.append(case)
        k += 1

    for c in cases:
        c["label_match"] = c["result"]["top5"][0]["id"] == c["label"]
    n_ok = sum(c["label_match"] for c in cases)

    info = json.loads((Path(a.export) / "model_info.json").read_text(encoding="utf-8"))
    (gold / "cases.json").write_text(json.dumps({
        "model_id": info["model_id"], "index_cards_json_sha": info.get("index_cards_json_sha"), "n_cards": len(pipe.meta), "insets": list(INSETS),
        "phash_weight": PHASH_WEIGHT, "art_box": list(ART_BOX), "conf_high": CONF_HIGH, "conf_low": CONF_LOW,
        "cases": cases}, ensure_ascii=False, indent=1),
        encoding="utf-8")
    for src in ("docs/ANDROID.md", "android_reference.py"):
        shutil.copy(src, Path(a.export) / Path(src).name)
    n180 = sum(c["result"]["rotation"] == 180 for c in cases)
    print(f"Zapisano {len(cases)} przypadków do {gold} (top-1 zgodne z etykietą: {n_ok}/{len(cases)}, "
          f"odwróconych o 180°: {n180}, z ramką: {sum('frame' in c for c in cases)})")


def cmd_threshold_data(a):
    """Dane do progu „nie rozpoznano” (ścieżka z ramką): dla każdego zdjęcia wynik z pełną bazą (pozytyw)
    i po usunięciu z bazy jego karty razem z reprintami o tej samej grafice (negatyw: karty nie ma w bazie).
    Zdjęcia kart spoza bazy (etykieta nieznana w cards_meta) dają tylko negatyw. Wynik: CSV do analizy."""
    import csv

    from cardrec.index import CardIndex, art_groups

    pipe = PhonePipeline(a.export)
    idx = CardIndex.load(a.index)
    assert [c["id"] for c in idx.meta] == [c["id"] for c in pipe.meta], "indeks i eksport mają inną kolejność kart"
    groups = art_groups(idx)
    row = {c["id"]: i for i, c in enumerate(pipe.meta)}
    names = np.array([c["name"] for c in pipe.meta])

    def features(hyb_list, excl):
        """Najlepsza z kart (wycinek × orientacja): top-1, przewaga nad najlepszą kartą o innej nazwie."""
        best = None
        for h in hyb_list:
            h = h.copy()
            if excl is not None:
                h[excl] = -np.inf
            i = int(h.argmax())
            if best is None or h[i] > best[0]:
                other = h[names != names[i]].max()
                best = (float(h[i]), i, float(h[i] - other))
        return best

    sources = [Path(p) for p in a.photos]
    rows = []
    for src in sources:
        for f, label, cond, img in _photos(src):
            quads, cards = _locate(img)
            known = label in row
            q = quads[pipe.recognize_cards(cards)["candidate"]]
            if q is None:
                continue  # bez wykrytej karty nie da się zasymulować ramki
            hyb = [pipe.score_card(c if r == 0 else rotate180(c))["hybrid"]
                   for c in frame_crops(_sim_frame(img, q)) for r in (0, 180)]
            base = {"image": str(f), "source": src.name if src.name not in ("val", "test") else str(src), "label": label}
            if known:
                s, i, m = features(hyb, None)
                rows.append({**base, "kind": "pos", "score": s, "margin": m, "pred": pipe.meta[i]["id"],
                             "correct": int(i == row[label]), "art_correct": int(groups[i] == groups[row[label]])})
                excl = np.flatnonzero(groups == groups[row[label]])
            else:
                excl = None
            s, i, m = features(hyb, excl)
            rows.append({**base, "kind": "neg_out" if known else "neg_real", "score": s, "margin": m,
                         "pred": pipe.meta[i]["id"], "correct": 0, "art_correct": 0})
            print(f"{rows[-1]['kind']:8s} {label:12s} {s:.3f} {m:.3f}", flush=True)
    # Zdjęcia bez żadnej karty: ramka 5:7 na środku kadru, jak w aplikacji.
    from cardrec.index import IMG_EXT, read_image

    nocard = Path(a.nocard)
    for f in sorted(p for p in nocard.rglob("*") if p.suffix.lower() in IMG_EXT) if nocard.exists() else []:
        hyb = [pipe.score_card(c if r == 0 else rotate180(c))["hybrid"]
               for c in frame_crops(_center_frame(read_image(f))) for r in (0, 180)]
        s, i, m = features(hyb, None)
        rows.append({"image": str(f), "source": nocard.name, "label": "", "kind": "neg_nocard", "score": s, "margin": m,
                     "pred": pipe.meta[i]["id"], "correct": 0, "art_correct": 0})
        print(f"neg_nocard {f.name:12s} {s:.3f} {m:.3f}", flush=True)
    with open(a.out, "w", newline="", encoding="utf-8") as fh:
        w = csv.DictWriter(fh, fieldnames=list(rows[0]))
        w.writeheader()
        w.writerows(rows)
    print(f"Zapisano {len(rows)} wierszy do {a.out}")


def cmd_check(a):
    """Tak samo powinien wyglądać test w aplikacji: wejście z PNG, porównanie każdego etapu z cases.json.

    --loose: tolerancje dla modelu float16 albo delegata GPU/NNAPI (liczą w float16): zgodne top-1, orientacja
    i status, wyniki ±0,005, cos embeddingu ≥ 0,999. Dalsze miejsca top-5 mają wyniki prawie równe i mogą się zamienić.
    """
    from PIL import Image

    pipe = PhonePipeline(a.export, model_file=a.model)
    cos_min, tol_score, tol_conf = (0.999, 5e-3, 5e-3) if a.loose else (0.9999, 1e-3, 2e-3)
    print(f"Model: {a.model}, tolerancje: {'luźne (float16)' if a.loose else 'ścisłe (float32)'}")
    gold = Path(a.export) / "golden"
    spec = json.loads((gold / "cases.json").read_text(encoding="utf-8"))
    png = lambda name: np.asarray(Image.open(gold / name).convert("RGB"))
    bits = lambda h: np.unpackbits(np.frombuffer(bytes.fromhex(h), np.uint8)).astype(bool)
    failed = 0
    for c in spec["cases"]:
        card, errs = png(c["card_png"]), []
        x = model_input(card)
        d224 = int(np.abs(np.round(x[0] * 255).astype(int) - png(c["input224_png"]).astype(int)).max())
        if d224 > 1:
            errs.append(f"input224 max|diff|={d224}")
        for rot in (0, 180):
            exp, s = c[f"rot{rot}"], pipe.score_card(card if rot == 0 else rotate180(card))
            nb = int((s["phash_full"] != bits(exp["phash_full"])).sum() + (s["phash_art"] != bits(exp["phash_art"])).sum())
            e = np.asarray(exp["embedding"], np.float32)
            cos = float(s["embedding"] @ e / np.linalg.norm(e))
            if nb > 8:
                errs.append(f"rot{rot}: pHash różni się o {nb} bitów")
            if cos < cos_min:
                errs.append(f"rot{rot}: cos embeddingu {cos:.6f}")
        for key, got in (("result", pipe.recognize_cards([card])), ("frame", None)):
            if key == "frame":
                if "frame" not in c:
                    continue
                got = pipe.recognize_frame(png(c["frame"]["png"]))
                if not a.loose and INSETS[got["candidate"]] != c["frame"]["best_inset"]:
                    errs.append(f"frame: wcięcie {INSETS[got['candidate']]} zamiast {c['frame']['best_inset']}")
            exp = c[key]
            if got["rotation"] != exp["rotation"]:
                errs.append(f"{key}: orientacja {got['rotation']} zamiast {exp['rotation']}")
            ids, exp_ids = [t["id"] for t in got["top"]], [t["id"] for t in exp["top5"]]
            if (ids[:1] if a.loose else ids) != (exp_ids[:1] if a.loose else exp_ids):
                errs.append(f"{key}: top-5 {ids} zamiast {exp_ids}")
            if got["status"] != exp["status"]:
                errs.append(f"{key}: status {got['status']} zamiast {exp['status']}")
            if abs(got["confidence"] - exp["confidence"]) > tol_conf:
                errs.append(f"{key}: pewność {got['confidence']:.4f} zamiast {exp['confidence']:.4f}")
            pairs = list(zip(got["top"], exp["top5"]))[: 1 if a.loose else 5]
            dh = max(abs(g["hybrid"] - e["hybrid"]) for g, e in pairs)
            if dh > tol_score:
                errs.append(f"{key}: wynik hybrid różni się o {dh:.4f}")
        failed += bool(errs)
        print(f"{c['name']:8s} {'OK' if not errs else 'BŁĄD: ' + '; '.join(errs)}")
    print(f"{len(spec['cases']) - failed}/{len(spec['cases'])} przypadków zgodnych")
    if failed:
        raise SystemExit(1)


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)
    for name in ("eval", "golden", "check"):
        s = sub.add_parser(name)
        s.add_argument("--export", default="export")
        s.add_argument("--photos", default="data/photos_labeled/val")
        s.add_argument("--db", default="data/db")
        s.add_argument("--per-condition", type=int, default=3, help="golden: ile zdjęć z każdego warunku")
        s.add_argument("--outside", default="data/photos_outside_db", help="golden: zdjęcia kart spoza bazy")
        s.add_argument("--loose", action="store_true", help="check: tolerancje dla float16 / delegata GPU")
        s.add_argument("--model", default="card_embedder.tflite",
                       help="eval/check: plik modelu w --export (golden zawsze liczy wzorcowym float32)")
    t = sub.add_parser("threshold-data")
    t.add_argument("--export", default="export")
    t.add_argument("--index", default="data/index_stage1", help="tylko do grup reprintów (art_groups)")
    t.add_argument("--photos", nargs="+", default=["data/photos_labeled/val", "data/photos_v2/val", "data/photos_outside_db"])
    t.add_argument("--nocard", default="data/zdjecia_bez_kart", help="zdjęcia bez żadnej karty (ramka na środku kadru)")
    t.add_argument("--out", default="threshold_data.csv")
    a = p.parse_args()
    {"eval": cmd_eval, "golden": cmd_golden, "check": cmd_check, "threshold-data": cmd_threshold_data}[a.cmd](a)


if __name__ == "__main__":
    main()
