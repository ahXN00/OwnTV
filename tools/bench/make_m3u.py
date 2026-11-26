#!/usr/bin/env python3
"""Synthetic M3U fixture for :benchmark. No real streams: every URL points at a dead local address.

    python3 tools/bench/make_m3u.py 10000 > /tmp/bench-10k.m3u
    python3 tools/bench/make_m3u.py 100000 > /tmp/bench-100k.m3u

Names are chosen for the default benchmark queries: "kanal" matches every live row (broad),
"bench unique 4242" exactly one, "zzqxv" none. A third of the rows carry Turkish letters and
accents so the folded search path is exercised too.
"""
import sys

GROUPS = ["Ulusal", "Haber", "Spor", "Belgesel", "Çocuk", "Müzik", "Sinema", "Dizi"]
WORDS = ["Kanal", "Güneş", "Işık", "Şahin", "Öğretmen", "Çiçek", "Atlas", "Deniz", "Nova", "Yıldız"]


def main() -> None:
    n = int(sys.argv[1]) if len(sys.argv) > 1 else 10000
    out = sys.stdout
    out.write("#EXTM3U\n")
    for i in range(n):
        group = GROUPS[i % len(GROUPS)]
        if i == 4242:
            name = "Bench Unique 4242"
        else:
            name = f"Kanal {WORDS[i % len(WORDS)]} {WORDS[(i // 7) % len(WORDS)]} {i}"
        out.write(f'#EXTINF:-1 tvg-id="bench.{i}" group-title="{group}",{name}\n')
        out.write(f"http://127.0.0.1:9/bench/{i}.ts\n")


if __name__ == "__main__":
    main()
