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
import asyncio, hashlib, json, os, re, shutil, sys
import urllib.error, urllib.request
from pathlib import Path

edge_tts = None  # يُستورد عند التوليد فقط (حتى يعمل --list بدونه)

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/com/ninas/alifba"
OUT = ROOT / "app/src/main/assets/voice"
CONF = ROOT / "tools/voices.txt"


def load_conf():
    """يقرأ tools/voices.txt: الصوتان والسرعة والنبرة. غيّرها هناك ثم أعد البناء."""
    c = {"f": "ar-SA-ZariyahNeural", "m": "ar-SA-HamedNeural", "rate": "+0%", "pitch": "+0Hz",
         "engine": "edge", "eleven_f": "", "eleven_m": "same", "eleven_model": "eleven_multilingual_v2"}
    if CONF.exists():
        for line in CONF.read_text(encoding="utf-8").splitlines():
            line = line.split("#", 1)[0].strip()
            if "=" in line:
                k, v = (x.strip() for x in line.split("=", 1))
                if k in c and v:
                    c[k] = v
    return c


CFG = load_conf()
ELEVEN_KEY = os.environ.get("ELEVENLABS_API_KEY", "").strip()
USE_ELEVEN = CFG["engine"].lower() == "elevenlabs" and ELEVEN_KEY and CFG["eleven_f"]
if CFG["engine"].lower() == "elevenlabs" and not USE_ELEVEN:
    print("تنبيه: engine = elevenlabs لكن المفتاح ELEVENLABS_API_KEY أو eleven_f غير موجود، نستعمل edge-tts")
if USE_ELEVEN:
    VOICES = {"f": "eleven:" + CFG["eleven_f"],
              "m": "eleven:" + (CFG["eleven_f"] if CFG["eleven_m"] in ("", "same") else CFG["eleven_m"])}
else:
    VOICES = {"f": CFG["f"], "m": CFG["m"]}
# كل ملفات الكود: أي نص مشكول يُنطق في أي شاشة يحصل على صوت بشري
FILES = sorted(p.name for p in SRC.glob("*.kt") if p.name != "ParentVoice.kt")  # شاشة التسجيل للوالدين لا تُنطق
# نصوص تُنطق وتُركَّب في الكود ولا تظهر كنص حرفي واحد
EXTRA = ["بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ، هَٰذَا صَوْتِي", "زَائِد", "نَاقِص"]

# نفس قاعدة التقسيم في VoiceBank.kt
SPLIT = re.compile(r"\s*(?:\.\.\.|\.|:|؟|\?)\s*")
HARAKAT = re.compile("[\u064B-\u0652]")
LIT = re.compile(r'"((?:[^"\\\n]|\\.)*)"')
KEY = re.compile(r'"(?:[^"\\\n]|\\.)*"\s+to\s+')  # مفاتيح القواميس غير المشكولة


def unescape(s):
    return re.sub(r"\\(.)", lambda m: {"n": "\n", "t": "\t"}.get(m.group(1), m.group(1)), s)


# ترتيب ومجموعات قائمة التسجيل بصوت الوالدين (الأهم أولًا)
GROUPS = [
    ("التَّشْجِيعُ وَالوَاجِهَة", ["Ui.kt", "MainActivity.kt", "Home.kt", "Screen.kt", "Design.kt"]),
    ("الحُرُوفُ وَالأَرْقَام", ["Basics.kt"]),
    ("رِحْلَتِي", ["Journey.kt", "Tracks.kt"]),
    ("الحَرَكَات", ["Harakat.kt"]),
    ("الكَلِمَات", ["Words.kt"]),
    ("الأَلْعَاب", ["Games.kt", "Games2.kt", "FamilyPlay.kt", "MyFamily.kt", "Mistakes.kt", "Coloring.kt", "Tasbih.kt", "Steps.kt", "Mastery.kt", "DeckQuiz.kt", "Choices.kt", "Puzzles.kt", "Nasheed.kt", "ColoringLetters.kt", "Writing.kt", "Exam.kt"]),
    ("دِينِي وَالقَصَص", ["Content.kt", "ContentKids.kt", "ContentMore.kt", "ContentWhy.kt", "ContentNames.kt", "ContentDaily.kt", "ContentFiqh.kt", "ContentOccasions.kt", "ContentQuran.kt", "Stories.kt", "Sahaba.kt", "Cards.kt"]),
    ("القُرْآن", ["Quran.kt"]),
]


def group_of(fn):
    for g, files in GROUPS:
        if fn in files:
            return g
    return "أُخْرَى"


def collect_grouped():
    """قائمة مرتبة (المجموعة، الجملة) بلا تكرار."""
    seen = {}
    order = [f for _, fs in GROUPS for f in fs if f in FILES] + [f for f in FILES if group_of(f) == "أُخْرَى"]
    for e in EXTRA:
        seen.setdefault(e, "التَّشْجِيعُ وَالوَاجِهَة")
    for fn in order:
        g = group_of(fn)
        code = (SRC / fn).read_text(encoding="utf-8")
        code = KEY.sub("", code)
        for m in LIT.finditer(code):
            lit = re.sub(r"\$\{[^}]*\}?|\$\w+", ".", m.group(1))
            if not HARAKAT.search(lit):
                continue
            for part in SPLIT.split(unescape(lit)):
                part = part.strip()
                if part and HARAKAT.search(part) and re.search("[\u0621-\u064A]", part):
                    seen.setdefault(part, g)
    hk = (SRC / "Harakat.kt").read_text(encoding="utf-8")
    m = re.search(r'const val HLETTERS = "([^"]+)"', hk)
    if m:
        for ch in m.group(1):
            for mark in ("\u064E", "\u0650", "\u064F"):
                seen.setdefault(ch + mark, "الحَرَكَات")
    gi = {g: i for i, (g, _) in enumerate(GROUPS)}
    return sorted(seen.items(), key=lambda kv: gi.get(kv[1], 99))


def write_phrases():
    """assets/phrases.txt: قائمة الجمل لشاشة «سَجِّلْ صَوْتَك» داخل التطبيق."""
    items = collect_grouped()
    out = ROOT / "app/src/main/assets/phrases.txt"
    out.write_text("".join(f"{g}\t{t}\n" for t, g in items), encoding="utf-8")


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


def eleven_tts(seg, voice_id, out):
    """ElevenLabs: صوت قريب جدًا من الإنسان (مدفوع، يستهلك رصيد الحروف)."""
    url = f"https://api.elevenlabs.io/v1/text-to-speech/{voice_id}?output_format=mp3_44100_128"
    body = json.dumps({"text": seg, "model_id": CFG["eleven_model"]}).encode("utf-8")
    req = urllib.request.Request(url, data=body, method="POST", headers={
        "xi-api-key": ELEVEN_KEY, "Content-Type": "application/json", "Accept": "audio/mpeg"})
    with urllib.request.urlopen(req, timeout=60) as r:
        data = r.read()
    out.write_bytes(data)


async def one(sem, seg, kind, voice):
    out = OUT / kind / name(seg)
    if out.exists() and out.stat().st_size > 500:
        return True
    if voice.startswith("eleven:"):
        async with sem:
            for k in range(5):
                try:
                    out.parent.mkdir(parents=True, exist_ok=True)
                    await asyncio.to_thread(eleven_tts, seg, voice[7:], out)
                    if out.stat().st_size > 500:
                        return True
                except urllib.error.HTTPError as e:
                    if e.code in (401, 402, 403):
                        print("ElevenLabs رفض الطلب (المفتاح أو الرصيد):", e.code, e.read()[:200])
                        return False
                    await asyncio.sleep(3 * (k + 1))
                except Exception:
                    await asyncio.sleep(3 * (k + 1))
        print("فشل:", seg)
        return False
    async with sem:
        for _ in range(4):
            try:
                out.parent.mkdir(parents=True, exist_ok=True)
                await edge_tts.Communicate(seg, voice, rate=CFG["rate"], pitch=CFG["pitch"]).save(str(out))
                if out.stat().st_size > 500:
                    return True
            except Exception:
                await asyncio.sleep(2)
    print("فشل:", seg)
    return False


async def main():
    write_phrases()
    segs = collect()
    print(f"عدد الجمل والكلمات: {len(segs)}  ×  صوتان")
    if "--list" in sys.argv:
        for s in segs:
            print(s)
        return
    global edge_tts
    if not USE_ELEVEN:
        try:
            import edge_tts as _e
            edge_tts = _e
        except ImportError:
            sys.exit("ثبّت المكتبة أولًا:  pip install edge-tts")
    else:
        print(f"ElevenLabs: {VOICES}  — حوالي {sum(len(x) for x in segs)} حرفًا")
    # إذا تغيّر الصوت أو السرعة أو النبرة نحذف الملفات القديمة ليُعاد توليدها بالصوت الجديد
    for kind, voice in VOICES.items():
        d = OUT / kind
        stamp = f"{voice}|{CFG['eleven_model']}" if USE_ELEVEN else f"{voice}|{CFG['rate']}|{CFG['pitch']}"
        marker = d / ".voice"
        old = marker.read_text(encoding="utf-8").strip() if marker.exists() else ""
        if old != stamp:
            if d.exists():
                for f in d.glob("*.mp3"):
                    f.unlink()
            d.mkdir(parents=True, exist_ok=True)
            marker.write_text(stamp, encoding="utf-8")
            print(f"{kind}: الصوت الجديد {stamp}")
    sem = asyncio.Semaphore(2 if USE_ELEVEN else 6)
    # نفس صوت ElevenLabs للبنت والولد: نولّد مرة واحدة ثم ننسخ (لا ندفع مرتين)
    same = USE_ELEVEN and VOICES["f"] == VOICES["m"]
    kinds = {"f": VOICES["f"]} if same else VOICES
    jobs = [one(sem, s, k, v) for k, v in kinds.items() for s in segs]
    done = 0
    bad = 0
    for fut in asyncio.as_completed(jobs):
        ok = await fut
        done += 1
        bad += 0 if ok else 1
        if done % 50 == 0:
            print(f"{done}/{len(jobs)}")
    if same:
        (OUT / "m").mkdir(parents=True, exist_ok=True)
        for s in segs:
            src = OUT / "f" / name(s)
            dst = OUT / "m" / name(s)
            if src.exists() and not dst.exists():
                shutil.copyfile(src, dst)
    print("تم." if not bad else f"تم مع {bad} ملف فاشل — أعد التشغيل.")


asyncio.run(main())
