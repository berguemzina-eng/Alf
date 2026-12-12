#!/usr/bin/env python3
"""يولّد عيّنة قصيرة بكل الأصوات العربية المجانية (edge-tts) لتسمعها وتختار.
الناتج: voice_samples/NN_female_ar-XX-NameNeural.mp3
ثم اكتب اسم الصوت الذي أعجبك في tools/voices.txt
"""
import asyncio
import sys
from pathlib import Path

import edge_tts

TEXT = ("السَّلَامُ عَلَيْكُمْ يَا صَدِيقِي. هَٰذَا حَرْفُ البَاء، بَطَّة. "
        "مَا شَاءَ اللَّه، أَحْسَنْتَ! بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيم.")
RATE = sys.argv[1] if len(sys.argv) > 1 else "-8%"
OUT = Path("voice_samples")


async def main():
    OUT.mkdir(exist_ok=True)
    voices = [v for v in await edge_tts.list_voices() if v["Locale"].startswith("ar-")]
    voices.sort(key=lambda v: (v["Gender"], v["Locale"]))
    lines = []
    for i, v in enumerate(voices, 1):
        g = "female" if v["Gender"] == "Female" else "male"
        name = v["ShortName"]
        f = OUT / f"{i:02d}_{g}_{name}.mp3"
        for _ in range(3):
            try:
                await edge_tts.Communicate(TEXT, name, rate=RATE).save(str(f))
                break
            except Exception:
                await asyncio.sleep(2)
        lines.append(f"{i:02d}  {g:6}  {name}")
        print(lines[-1])
    (OUT / "00_list.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")


asyncio.run(main())
