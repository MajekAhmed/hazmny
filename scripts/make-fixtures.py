#!/usr/bin/env python3
"""Writes the two import fixtures the walkthrough uses.

They are invented, on purpose. The import screen has to be driven through the real system
picker with a real file, and that is all these need to be: the counts and the total are
printed on the preview, so they are checked, but the rows are nobody's money.
"""
import json
import os
import sys

OUT = sys.argv[1] if len(sys.argv) > 1 else "fixtures"


def write(name, rows, cat_cycle, day_of, amount_of):
    txs = []
    for i in range(rows):
        txs.append({
            "id": "fixture-%03d" % (i + 1),
            "amount": float(amount_of(i)),
            "cat": cat_cycle[i % len(cat_cycle)],
            "note": "بند وهمي %d" % (i + 1),
            "date": day_of(i),
            "ts": 0,
            "demo": False,
        })
    doc = {
        "app": "hazmny",
        "kind": "backup",
        "version": 1,
        "at": "2026-12-01T00:00:00+02:00",
        "settings": {"currency": "EGP", "monthStart": 21, "demo": False},
        "txs": txs,
    }
    path = os.path.join(OUT, name)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(doc, handle, ensure_ascii=False, indent=2)
    print(path, len(txs), sum(t["amount"] for t in txs))


def amount_of(i):
    # 100, 200, ... 2,000 and back to 100: twenty rows, 21,000 in all.
    return (i % 20 + 1) * 100


def day_same(_i):
    return "2026-12-01"


def day_spread(i):
    months = [(2025, 10), (2025, 11), (2025, 12), (2026, 1), (2026, 2), (2026, 3),
              (2026, 4), (2026, 5), (2026, 6), (2026, 7), (2026, 8), (2026, 9),
              (2026, 10), (2026, 11)]
    year, month = months[(i // 28) % len(months)]
    return "%04d-%02d-%02d" % (year, month, (i % 28) + 1)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    # 20 rows, 21,000 in all.
    write("hazmny-import-2026-12.json", 20,
          ["house", "bills", "home", "personal", "kids"], day_same, amount_of)
    # 380 rows of 50 each, 19,000 in all, spread over fourteen months.
    write("hazmny-import-replies.json", 380,
          ["house", "extra", "personal", "card"], day_spread, lambda i: 50)
