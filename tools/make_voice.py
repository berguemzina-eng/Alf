#!/usr/bin/env python3
"""
يولّد ملفات الصوت البشري (mp3) لكل ما ينطقه التطبيق، ويضعها في app/src/main/assets/voice/
  f = صوت البنت (ar-SA-ZariyahNeural)   m = صوت الولد (ar-SA-HamedNeural)

التشغيل (على حاسوبك، يحتاج إنترنت مرة واحدة فقط):
    pip install edge-tts
    python tools/make_voice.py

إذا انقطع الإنترنت أعد التشغيل: يتخطى الملفات الموجودة.
بعدها ابنِ التطبيق (Gradle أو GitHub Actions) وستجد الأصوات داخل الـ APK.
"""
import asyncio, hashlib, re, sys
from pathlib import Path

edge_tts = None  # يُستورد عند التوليد فقط (حتى يعمل --list بدونه)

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/com/ninas/alifba"
OUT = ROOT / "app/src/main/assets/voice"
VOICES = {"f": "ar-SA-ZariyahNeural", "m": "ar-SA-HamedNeural"}
# كل ملفات الكود: أي نص مشكول يُنطق في أي شاشة يحصل على صوت بشري
FILES = sorted(p.name for p in SRC.glob("*.kt"))
# نصوص تُنطق وتُركَّب في الكود ولا تظهر كنص حرفي واحد
EXTRA = ["بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ، هَٰذَا صَوْتِي", "زَائِد", "نَاقِص"]

# نفس قاعدة التقسيم في VoiceBank.kt
SPLIT = re.compile(r"\s*(?:\.\.\.|\.|:|؟|\?)\s*")
HARAKAT = re.compile("[\u064B-\u0652]")
LIT = re.compile(r'"((?:[^"\\\n]|\\.)*)"')
KEY = re.compile(r'"(?:[^"\\\n]|\\.)*"\s+to\s+')  # مفاتيح القواميس غير المشكولة


def unescape(s):
    return re.sub(r"\\(.)", lambda m: {"n": "\n", "t": "\t"}.get(m.group(1), m.group(1)), s)


def collect():
    segs = set(EXTRA)
    for fn in FILES:
        code = (SRC / fn).read_text(encoding="utf-8")
        code = KEY.sub("", code)
        for m in LIT.finditer(code):
            lit = m.group(1)
            # الأجزاء المتغيرة ${...} أو $name تعمل كفاصل بين مقاطع صوتية
            lit = re.sub(r"\$\{[^}]*\}?|\$\w+", ".", lit)
            if not HARAKAT.search(lit):
                continue
            for part in SPLIT.split(unescape(lit)):
                part = part.strip()
                if part and HARAKAT.search(part) and re.search("[\u0621-\u064A]", part):
                    segs.add(part)
    # درس الحركات: كل حرف مع الفتحة والكسرة والضمة
    hk = (SRC / "Harakat.kt").read_text(encoding="utf-8")
    m = re.search(r'const val HLETTERS = "([^"]+)"', hk)
    if m:
        for ch in m.group(1):
            for mark in ("\u064E", "\u0650", "\u064F"):
                segs.add(ch + mark)
    return sorted(segs)


def name(seg):
    return hashlib.sha1(seg.encode("utf-8")).hexdigest() + ".mp3"


async def one(sem, seg, kind, voice):
    out = OUT / kind / name(seg)
    if out.exists() and out.stat().st_size > 500:
        return True
    async with sem:
        for _ in range(4):
            try:
                out.parent.mkdir(parents=True, exist_ok=True)
                await edge_tts.Communicate(seg, voice).save(str(out))
                if out.stat().st_size > 500:
                    return True
            except Exception:
                await asyncio.sleep(2)
    print("فشل:", seg)
    return False


async def main():
    segs = collect()
    print(f"عدد الجمل والكلمات: {len(segs)}  ×  صوتان")
    if "--list" in sys.argv:
        for s in segs:
            print(s)
        return
    global edge_tts
    try:
        import edge_tts as _e
        edge_tts = _e
    except ImportError:
        sys.exit("ثبّت المكتبة أولًا:  pip install edge-tts")
    sem = asyncio.Semaphore(6)
    jobs = [one(sem, s, k, v) for k, v in VOICES.items() for s in segs]
    done = 0
    bad = 0
    for fut in asyncio.as_completed(jobs):
        ok = await fut
        done += 1
        bad += 0 if ok else 1
        if done % 50 == 0:
            print(f"{done}/{len(jobs)}")
    print("تم." if not bad else f"تم مع {bad} ملف فاشل — أعد التشغيل.")


asyncio.run(main())
