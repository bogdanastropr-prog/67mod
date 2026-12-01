#!/usr/bin/env python3
"""Hollow Beta 1.2: текстуры существ, скримеры, портальные блоки, новые звуки, sounds.json, lang, модели блоков."""
import json, os, random, subprocess, tempfile, wave
import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "..", "src", "main", "resources", "assets", "hollowbeta")
TEX = os.path.join(A, "textures"); SND = os.path.join(A, "sounds")
SR = 44100
rng = np.random.default_rng(4242); random.seed(4242)
MAGENTA = (248, 0, 248)

def noisy(c, a=6):
    v = random.randint(-a, a)
    return tuple(max(0, min(255, x + v)) for x in c)

# ======================================================= текстуры существ (раскладка зомби 64x64)
def biped(name, skin, top, pants, face, tear=0.22, extra=None):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); px = img.load()
    def fill(x0, y0, x1, y1, c, a=6):
        for x in range(x0, x1):
            for y in range(y0, y1):
                px[x, y] = noisy(c, a) + (255,)
    fill(0, 0, 32, 16, skin); fill(16, 16, 40, 32, top); fill(40, 16, 56, 27, top); fill(40, 27, 56, 32, skin); fill(0, 16, 16, 32, pants)
    face(px)
    if extra: extra(px)
    for (x0, y0, x1, y1) in [(16, 16, 40, 32), (40, 16, 56, 32), (0, 16, 16, 32)]:
        for x in range(x0, x1):
            for y in range(29, y1):
                if random.random() < tear * (y - 28): px[x, y] = (0, 0, 0, 0)
    img.save(os.path.join(TEX, "entity", name + ".png"))

def rect(px, x0, y0, x1, y1, c):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1): px[x, y] = c + (255,)

def f_colossus(px):
    rect(px, 8, 8, 15, 15, (92, 72, 66))
    rect(px, 9, 12, 14, 15, (6, 0, 0))
    for x in range(9, 15, 2): px[x, 12] = (230, 225, 210, 255); px[x, 15] = (230, 225, 210, 255)
    rect(px, 9, 9, 10, 9, (255, 255, 255)); rect(px, 13, 9, 14, 9, (255, 255, 255))
def x_colossus(px):
    for _ in range(40):
        x, y = random.randint(16, 55), random.randint(16, 31)
        if px[x, y][3]: px[x, y] = (20, 12, 12, 255)
    for x in range(20, 36, 2): px[x, 24] = (10, 8, 8, 255)
def f_stretched(px):
    rect(px, 8, 8, 15, 15, (210, 210, 205)); px[11, 12] = (20, 20, 20, 255); px[12, 12] = (20, 20, 20, 255)
def f_screamer(px):
    rect(px, 8, 8, 15, 15, (192, 186, 180)); rect(px, 9, 10, 10, 11, (0, 0, 0)); rect(px, 13, 10, 14, 11, (0, 0, 0)); rect(px, 10, 12, 13, 15, (0, 0, 0))
def f_hanged(px):
    rect(px, 8, 8, 15, 15, (140, 110, 70))
    for (x, y) in [(9, 10), (10, 11), (10, 10), (9, 11), (13, 10), (14, 11), (14, 10), (13, 11)]: px[x, y] = (10, 8, 6, 255)
def f_shadow(px):
    rect(px, 8, 8, 15, 15, (6, 6, 8)); px[10, 11] = (255, 255, 255, 255); px[13, 11] = (255, 255, 255, 255)
def f_blind(px):
    rect(px, 8, 8, 15, 15, (200, 195, 190))
    for x in range(9, 12): px[x, 10] = (10, 10, 10, 255)
    for x in range(13, 16): px[x, 10] = (10, 10, 10, 255)
    for y in range(11, 16): px[10, y] = (120, 10, 10, 255); px[14, y] = (120, 10, 10, 255)
    rect(px, 11, 14, 12, 14, (40, 10, 10))
def f_mirror(px):
    rect(px, 8, 8, 15, 15, (200, 160, 130)); rect(px, 9, 11, 10, 11, (60, 70, 160)); rect(px, 13, 11, 14, 11, (60, 70, 160)); rect(px, 10, 14, 13, 14, (110, 50, 40))
    for y in range(8, 16): px[12, y] = MAGENTA + (255,)
def f_kid(px):
    rect(px, 8, 8, 15, 15, (225, 205, 195)); rect(px, 9, 10, 10, 11, (0, 0, 0)); rect(px, 13, 10, 14, 11, (0, 0, 0)); rect(px, 11, 14, 12, 14, (70, 20, 20))
def f_nameless(px):
    rect(px, 8, 8, 15, 15, (236, 236, 236))
    for y in range(11, 16): px[10, y] = (170, 10, 10, 255); px[13, y] = (170, 10, 10, 255)
def f_burned(px):
    rect(px, 8, 8, 15, 15, (26, 20, 18)); rect(px, 9, 10, 10, 10, (255, 255, 255)); rect(px, 13, 10, 14, 10, (255, 255, 255))
    for _ in range(14): px[random.randint(8, 15), random.randint(8, 15)] = (210, 90, 10, 255)
def x_burned(px):
    for _ in range(60):
        x, y = random.randint(16, 55), random.randint(16, 31)
        if px[x, y][3]: px[x, y] = (200, 80, 10, 255)
def f_stitched(px):
    rect(px, 8, 8, 15, 15, (192, 172, 156)); rect(px, 9, 10, 10, 11, (70, 70, 74)); rect(px, 13, 10, 14, 11, (70, 70, 74))
    for x in range(9, 15): px[x, 13] = (20, 10, 10, 255)
    for x in range(9, 15, 2): px[x, 12] = (20, 10, 10, 255); px[x, 14] = (20, 10, 10, 255)
def f_drowned(px):
    rect(px, 8, 8, 15, 15, (112, 132, 126)); rect(px, 9, 10, 10, 11, (240, 240, 240)); rect(px, 13, 10, 14, 11, (240, 240, 240)); rect(px, 11, 14, 12, 14, (30, 50, 50))
def x_drowned(px):
    for _ in range(80):
        x, y = random.randint(0, 55), random.randint(0, 31)
        if px[x, y][3]: px[x, y] = (50, 90, 40, 255)

def villager_sheet():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 255)); px = img.load()
    for x in range(64):
        for y in range(64):
            base = (150, 70, 70) if random.random() > 0.2 else (90, 30, 40)
            px[x, y] = noisy(base, 10) + (255,)
    for (x, y) in [(10, 13), (11, 13), (13, 13), (14, 13), (10, 12), (14, 12)]: px[x, y] = (255, 255, 255, 255)
    img.save(os.path.join(TEX, "entity", "fleshbag.png"))

def crawler_sheet():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 255)); px = img.load()
    for x in range(64):
        for y in range(32):
            base = (200, 190, 180) if (y % 6 > 1) else (30, 20, 22)
            px[x, y] = noisy(base, 8) + (255,)
    for x in range(34, 40): px[x, 8] = (200, 10, 10, 255)
    img.save(os.path.join(TEX, "entity", "crawler.png"))

def entity_textures():
    biped("colossus", (92, 72, 66), (52, 40, 38), (40, 34, 32), f_colossus, 0.3, x_colossus)
    biped("stretched", (210, 210, 205), (14, 14, 16), (10, 10, 12), f_stretched)
    biped("screamer", (192, 186, 180), (120, 20, 20), (30, 24, 24), f_screamer)
    biped("hanged", (130, 130, 126), (42, 38, 32), (36, 34, 30), f_hanged)
    biped("shadow", (6, 6, 8), (6, 6, 8), (6, 6, 8), f_shadow, 0.1)
    biped("blind", (200, 195, 190), (60, 60, 66), (40, 40, 44), f_blind)
    biped("mirror", (200, 160, 130), (40, 100, 160), (50, 50, 150), f_mirror, 0.0)
    biped("kid", (225, 205, 195), (220, 190, 30), (40, 40, 60), f_kid)
    biped("nameless", (236, 236, 236), (30, 30, 34), (24, 24, 28), f_nameless)
    biped("burned", (26, 20, 18), (30, 24, 20), (24, 20, 18), f_burned, 0.3, x_burned)
    biped("stitched", (192, 172, 156), (110, 90, 70), (60, 50, 44), f_stitched)
    biped("drowned", (112, 132, 126), (40, 60, 70), (30, 44, 50), f_drowned, 0.2, x_drowned)
    villager_sheet(); crawler_sheet()

# ======================================================= скримеры 3..6
def glitch(img, n=16, mx=34):
    S = img.size[0]; src = img.copy()
    for _ in range(n):
        y = random.randint(0, img.size[1] - 12); h = random.randint(3, 14); dx = random.randint(-mx, mx)
        img.paste(src.crop((0, y, S, y + h)), (dx, y))

def scan(img, a=80):
    d = ImageDraw.Draw(img, "RGBA")
    for y in range(0, img.size[1], 3): d.line([0, y, img.size[0], y], fill=(0, 0, 0, a))

def scares():
    S = 256
    # 3: дверной проём и бледная фигура
    img = Image.new("RGBA", (S, S), (6, 6, 8, 255)); d = ImageDraw.Draw(img)
    d.rectangle([70, 20, 186, 250], fill=(14, 12, 10, 255)); d.rectangle([86, 36, 170, 250], fill=(0, 0, 0, 255))
    d.rectangle([120, 50, 136, 250], fill=(200, 200, 196, 255)); d.ellipse([112, 30, 144, 76], fill=(214, 214, 210, 255))
    d.ellipse([118, 48, 124, 56], fill=(0, 0, 0, 255)); d.ellipse([132, 48, 138, 56], fill=(0, 0, 0, 255)); d.rectangle([124, 62, 134, 68], fill=(0, 0, 0, 255))
    d.line([96, 90, 60, 240], fill=(190, 190, 186, 255), width=5); d.line([160, 90, 196, 240], fill=(190, 190, 186, 255), width=5)
    glitch(img, 20, 40); scan(img, 90); img.save(os.path.join(TEX, "gui", "scare_3.png"))
    # 4: ползун
    img = Image.new("RGBA", (S, S), (4, 3, 4, 255)); d = ImageDraw.Draw(img)
    d.ellipse([40, 70, 216, 210], fill=(190, 178, 170, 255))
    for i in range(8):
        y = 80 + i * 16; d.line([40, y, 216, y], fill=(30, 20, 22, 255), width=3)
    for k in range(8):
        a = -70 + k * 20
        d.line([128, 140, 128 + a * 3, 20 + (k % 2) * 30], fill=(160, 150, 142, 255), width=5)
        d.line([128, 140, 128 + a * 3, 250 - (k % 2) * 30], fill=(160, 150, 142, 255), width=5)
    for (ex, ey) in [(104, 120), (128, 112), (152, 120), (116, 134), (140, 134)]: d.ellipse([ex - 6, ey - 6, ex + 6, ey + 6], fill=(220, 10, 10, 255))
    glitch(img, 18, 30); scan(img); img.save(os.path.join(TEX, "gui", "scare_4.png"))
    # 5: колосс
    img = Image.new("RGBA", (S, S), (10, 4, 4, 255)); d = ImageDraw.Draw(img)
    d.ellipse([-20, 10, 276, 300], fill=(88, 66, 60, 255))
    d.ellipse([50, 60, 100, 100], fill=(255, 255, 255, 255)); d.ellipse([156, 60, 206, 100], fill=(255, 255, 255, 255))
    d.ellipse([68, 72, 82, 90], fill=(0, 0, 0, 255)); d.ellipse([174, 72, 188, 90], fill=(0, 0, 0, 255))
    d.polygon([(30, 150), (226, 150), (240, 230), (16, 230)], fill=(8, 0, 0, 255))
    for x in range(36, 226, 18):
        d.polygon([(x, 150), (x + 9, 150), (x + 4, 178)], fill=(232, 226, 208, 255)); d.polygon([(x, 230), (x + 9, 230), (x + 4, 204)], fill=(232, 226, 208, 255))
    for _ in range(40): d.line([random.randint(0, S), random.randint(0, S), random.randint(0, S), random.randint(0, S)], fill=(30, 10, 10, 255), width=2)
    glitch(img, 22, 40); scan(img); img.save(os.path.join(TEX, "gui", "scare_5.png"))
    # 6: зашитое лицо
    img = Image.new("RGBA", (S, S), (6, 6, 6, 255)); d = ImageDraw.Draw(img)
    d.ellipse([44, 10, 212, 250], fill=(196, 176, 160, 255))
    d.ellipse([74, 78, 110, 114], fill=(66, 66, 70, 255)); d.ellipse([146, 78, 182, 114], fill=(66, 66, 70, 255))
    for (cx, cy) in [(92, 96), (164, 96)]:
        d.line([cx - 6, cy - 6, cx + 6, cy + 6], fill=(10, 10, 10, 255), width=2); d.line([cx - 6, cy + 6, cx + 6, cy - 6], fill=(10, 10, 10, 255), width=2)
    d.line([70, 170, 186, 170], fill=(24, 8, 8, 255), width=5)
    for x in range(72, 188, 12): d.line([x, 158, x, 182], fill=(24, 8, 8, 255), width=3)
    for y in range(120, 168, 4): d.point((128, y), fill=(140, 10, 10, 255))
    glitch(img, 20, 36); scan(img); img.save(os.path.join(TEX, "gui", "scare_6.png"))

# ======================================================= портальные блоки
def portal_blocks():
    im = Image.new("RGBA", (16, 16)); px = im.load()
    for x in range(16):
        for y in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            v = int(20 + 40 * (0.5 + 0.5 * np.sin(d * 1.1))) + random.randint(0, 10)
            px[x, y] = (v // 2 + 6, 4, v + 10, 255)
    im.save(os.path.join(TEX, "block", "entrance.png"))
    im = Image.new("RGBA", (16, 16)); px = im.load()
    for x in range(16):
        for y in range(16):
            v = 200 + random.randint(-25, 25) - int(abs(x - 7.5) * 4)
            px[x, y] = (v, v, min(255, v + 8), 255)
    im.save(os.path.join(TEX, "block", "exit.png"))

# ======================================================= звуки
def norm(x, peak=0.89):
    m = np.max(np.abs(x)) or 1.0
    return x / m * peak

def bandpass(sig, lo, hi):
    f = np.fft.rfft(sig); fr = np.fft.rfftfreq(len(sig), 1 / SR)
    f[(fr < lo) | (fr > hi)] = 0
    return np.fft.irfft(f, len(sig))

def lowpass(sig, hi): return bandpass(sig, 0, hi)

def reverb(sig, taps):
    out = sig.copy()
    for d, g in taps:
        k = int(d * SR)
        if k < len(out): out[k:] += sig[:-k] * g
    return out

def crush(x, factor=4, bits=8):
    y = np.repeat(x[::factor], factor)[:len(x)]
    q = 2 ** (bits - 1)
    return np.round(y * q) / q

def write_ogg(name, sig, peak=0.89):
    sig = np.clip(norm(sig, peak), -1, 1)
    data = (sig * 32767).astype("<i2")
    with tempfile.TemporaryDirectory() as td:
        wav = os.path.join(td, "a.wav")
        with wave.open(wav, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", os.path.join(SND, name + ".ogg")], check=True)

def pad(x, n):
    out = np.zeros(n); k = min(n, len(x)); out[:k] = x[:k]; return out

def step(name, pitch, bright):
    n = int(SR * 2.4); t = np.arange(n) / SR
    thud = np.sin(2 * np.pi * pitch * t) * np.exp(-t / 0.06)
    click = lowpass(rng.standard_normal(n), bright) * np.exp(-t / 0.015)
    dry = thud * 0.9 + click * 0.8
    wet = reverb(dry, [(0.11, 0.55), (0.23, 0.42), (0.38, 0.3), (0.58, 0.2), (0.85, 0.12)])
    write_ogg(name, crush(wet, 3, 9))

def snd_shelf():
    n = int(SR * 3.0); out = np.zeros(n)
    for t0 in [0.0, 0.18, 0.31, 0.5, 0.66, 0.9]:
        s = int(t0 * SR); L = int(0.35 * SR); t = np.arange(L) / SR
        seg = lowpass(rng.standard_normal(L), 900) * np.exp(-t / 0.07) + 0.5 * np.sin(2 * np.pi * (80 + 20 * random.random()) * t) * np.exp(-t / 0.1)
        out[s:s + L] += seg
    write_ogg("shelf", crush(reverb(out, [(0.15, 0.5), (0.4, 0.35), (0.8, 0.2)]), 3, 9))

def snd_laugh():
    n = int(SR * 2.4); out = np.zeros(n); pos = 0.1
    for i in range(6):
        s = int(pos * SR); L = int(0.13 * SR); t = np.arange(L) / SR
        f0 = (430 + 40 * (i % 3)) * (1 + 0.04 * np.sin(2 * np.pi * 9 * t))
        ph = 2 * np.pi * np.cumsum(f0) / SR
        v = np.sin(ph) + 0.5 * np.sin(2 * ph) + 0.3 * np.sin(3 * ph)
        v = bandpass(v, 600, 3200) * np.hanning(L)
        out[s:s + L] += v
        pos += 0.19
    write_ogg("laugh", reverb(out, [(0.12, 0.5), (0.3, 0.35), (0.6, 0.2)]) * 0.9)

def snd_door():
    n = int(SR * 2.0); t = np.arange(n) / SR
    s = np.sin(2 * np.pi * 70 * t) * np.exp(-t / 0.08) + lowpass(rng.standard_normal(n), 1500) * np.exp(-t / 0.03) * 1.2
    write_ogg("door_slam", crush(reverb(s, [(0.1, 0.6), (0.28, 0.4), (0.55, 0.25)]), 2, 9))

def snd_impact():
    n = int(SR * 2.6); t = np.arange(n) / SR
    f = 110 * np.exp(-t * 1.6) + 28
    ph = 2 * np.pi * np.cumsum(f) / SR
    s = np.sin(ph) * np.exp(-t / 0.7) + lowpass(rng.standard_normal(n), 400) * np.exp(-t / 0.12)
    write_ogg("impact", np.tanh(s * 2.2))

def snd_screech():
    n = int(SR * 1.9); t = np.arange(n) / SR
    f = 700 + 2600 * (t / 1.9) ** 1.5
    s = np.zeros(n)
    for det in (1.0, 1.013, 0.987, 1.5):
        ph = 2 * np.pi * np.cumsum(f * det) / SR
        s += 2 * ((ph / (2 * np.pi)) % 1) - 1
    s = np.tanh(s * 1.6) * np.minimum(1, t / 0.02) * np.exp(-np.maximum(0, t - 1.4) / 0.2)
    write_ogg("screech", s)

def snd_rumble():
    n = int(SR * 3.5); t = np.arange(n) / SR
    s = lowpass(rng.standard_normal(n), 90) * (0.6 + 0.4 * np.sin(2 * np.pi * 3 * t)) + np.sin(2 * np.pi * 38 * t) * 0.6
    write_ogg("rumble", s * np.minimum(1, np.minimum(t, 3.5 - t) / 0.4))

def snd_buzz():
    n = int(SR * 4); t = np.arange(n) / SR
    s = sum(np.sin(2 * np.pi * 100 * k * t) / k for k in range(1, 7)) * (0.8 + 0.2 * np.sin(2 * np.pi * 7.3 * t))
    s += 0.12 * lowpass(rng.standard_normal(n), 5000)
    write_ogg("buzz", crush(s * np.minimum(1, np.minimum(t, 4 - t) / 0.3), 2, 10), 0.5)

def snd_drip():
    n = int(SR * 3.2); t = np.arange(n) / SR
    s = np.zeros(n); L = int(0.06 * SR); tt = np.arange(L) / SR
    s[:L] = np.sin(2 * np.pi * (1500 - 9000 * tt) * tt) * np.exp(-tt / 0.02)
    write_ogg("drip", reverb(s, [(0.18, 0.6), (0.4, 0.45), (0.7, 0.3), (1.1, 0.2)]), 0.7)

def scream_like(name, f0a, f0b, dist, dur):
    n = int(SR * dur); t = np.arange(n) / SR
    f = f0a + (f0b - f0a) * np.minimum(1, t / (dur * 0.35)) + 90 * np.sin(2 * np.pi * 11 * t)
    ph = 2 * np.pi * np.cumsum(f) / SR
    saw = 2 * ((ph / (2 * np.pi)) % 1) - 1
    v = bandpass(saw, 300, 3800) + 0.5 * bandpass(rng.standard_normal(n), 1200, 7000)
    s = np.tanh(dist * v) * np.minimum(1, t / 0.03) * np.exp(-np.maximum(0, t - dur * 0.6) / (dur * 0.2))
    write_ogg(name, s)

def snd_mega_music():
    dur = 28; n = int(SR * dur); t = np.arange(n) / SR
    out = np.zeros(n)
    # 1) сабы-пульсы
    for k in range(int(dur / 0.5)):
        s = int(k * 0.5 * SR); L = int(0.45 * SR)
        if s + L > n: break
        tt = np.arange(L) / SR
        out[s:s + L] += np.tanh(3 * np.sin(2 * np.pi * (55 + 15 * np.exp(-tt * 12)) * tt) * np.exp(-tt / 0.22)) * (0.6 + 0.4 * min(1, k / 20))
    # 2) нарастающий визг
    f = 300 * 2 ** (t / dur * 4.5)
    ph = 2 * np.pi * np.cumsum(f) / SR
    scr = np.tanh(2.5 * (2 * ((ph / (2 * np.pi)) % 1) - 1)) * (t / dur) ** 2 * 0.55
    # 3) диссонансный кластер с тремоло
    clus = sum(np.sin(2 * np.pi * fr * t) for fr in (233.1, 246.9, 349.2, 370.0, 466.2)) * (0.5 + 0.5 * np.sin(2 * np.pi * 6 * t)) * 0.12
    # 4) шум-райзер и удары
    noise = bandpass(rng.standard_normal(n), 200, 9000) * (t / dur) ** 3 * 0.5
    hits = np.zeros(n)
    for hb in range(1, int(dur / 3.5)):
        s = int(hb * 3.5 * SR); L = int(1.5 * SR)
        if s + L > n: break
        tt = np.arange(L) / SR
        hits[s:s + L] += (np.sin(2 * np.pi * 40 * tt) + 0.6 * lowpass(rng.standard_normal(L), 600)) * np.exp(-tt / 0.35) * 1.4
    mix = np.tanh(1.8 * (out + scr + clus + noise + hits))
    mix *= np.minimum(1, t / 0.5) * np.minimum(1, (dur - t) / 1.5)
    write_ogg("mega_music", mix, 0.95)

def sounds():
    step("step_a", 62, 700); step("step_b", 74, 900); step("step_c", 55, 600)
    snd_shelf(); snd_laugh(); snd_door(); snd_impact(); snd_screech(); snd_rumble(); snd_buzz(); snd_drip()
    scream_like("scream2", 420, 1100, 3.2, 2.4); scream_like("scream3", 220, 700, 4.5, 2.8)
    snd_mega_music()

# ======================================================= sounds.json, lang, модели
SOUNDS = ["whisper", "knock", "bell", "heartbeat", "scream", "static", "drone", "breath", "stinger", "menu_select", "menu_click", "musicbox", "piano", "radio",
          "creak", "glitch", "tinnitus", "wind", "step_a", "step_b", "step_c", "shelf", "laugh", "door_slam", "impact", "screech", "rumble", "buzz", "drip",
          "scream2", "scream3", "mega_music"]
SUB = {"whisper": "Шёпот", "knock": "Стук", "bell": "Колокол", "heartbeat": "Сердцебиение", "scream": "Крик", "static": "Помехи", "drone": "Гул", "breath": "Дыхание",
       "stinger": "Что-то не так", "musicbox": "Музыкальная шкатулка", "piano": "Пианино", "radio": "Радио", "creak": "Скрип", "glitch": "Сбой", "tinnitus": "Звон в ушах",
       "wind": "Ветер", "step_a": "Шаги", "step_b": "Шаги", "step_c": "Шаги", "shelf": "Падает полка", "laugh": "Смех", "door_slam": "Хлопок двери", "impact": "Удар",
       "screech": "Визг", "rumble": "Гул земли", "buzz": "Гудение", "drip": "Капли", "scream2": "Крик", "scream3": "Крик", "mega_music": "Музыка ужаса"}

def meta():
    sj = {}
    for s in SOUNDS:
        e = {"sounds": [{"name": "hollowbeta:" + s, "stream": s in ("mega_music", "drone", "wind")}]}
        if s not in ("menu_select", "menu_click"): e["subtitle"] = "subtitles.hollowbeta." + s
        sj[s] = e
    json.dump(sj, open(os.path.join(A, "sounds.json"), "w", encoding="utf-8"), indent=2)
    names_ru = {"missing": "Отсутствующий", "tester": "Тестировщик", "lurker": "Притаившийся", "colossus": "Колосс", "stretched": "Долговязый", "screamer": "Кричащий",
                "hanged": "Висельник", "shadow": "Тень", "blind": "Слепой", "mirror": "Двойник", "kid": "Ребёнок", "fleshbag": "Мясной", "crawler": "Ползун",
                "nameless": "Безымянный", "burned": "Сожжённый", "stitched": "Зашитый", "drowned": "Утонувший"}
    names_en = {"missing": "The Missing", "tester": "Tester", "lurker": "Lurker", "colossus": "Colossus", "stretched": "Stretched", "screamer": "Screamer",
                "hanged": "Hanged", "shadow": "Shadow", "blind": "Blind One", "mirror": "Double", "kid": "Child", "fleshbag": "Fleshbag", "crawler": "Crawler",
                "nameless": "Nameless", "burned": "Burned", "stitched": "Stitched", "drowned": "Drowned"}
    ru = {"block.hollowbeta.altar": "Точка сохранения", "block.hollowbeta.terminal": "Терминал", "block.hollowbeta.entrance": "Вход", "block.hollowbeta.exit": "Выход",
          "item.hollowbeta.vhs_tape": "Кассета VHS", "item.hollowbeta.fuse": "Предохранитель",
          "item.hollowbeta.missing_spawn_egg": "Яйцо призыва: Отсутствующий", "item.hollowbeta.tester_spawn_egg": "Яйцо призыва: Тестировщик",
          "item.hollowbeta.lurker_spawn_egg": "Яйцо призыва: Притаившийся"}
    en = {"block.hollowbeta.altar": "Save Point", "block.hollowbeta.terminal": "Terminal", "block.hollowbeta.entrance": "Entrance", "block.hollowbeta.exit": "Exit",
          "item.hollowbeta.vhs_tape": "VHS Tape", "item.hollowbeta.fuse": "Fuse",
          "item.hollowbeta.missing_spawn_egg": "The Missing Spawn Egg", "item.hollowbeta.tester_spawn_egg": "Tester Spawn Egg",
          "item.hollowbeta.lurker_spawn_egg": "Lurker Spawn Egg"}
    for k, v in names_ru.items(): ru["entity.hollowbeta." + k] = v
    for k, v in names_en.items(): en["entity.hollowbeta." + k] = v
    for s in SOUNDS:
        if s in ("menu_select", "menu_click"): continue
        ru["subtitles.hollowbeta." + s] = SUB[s]; en["subtitles.hollowbeta." + s] = SUB[s]
    json.dump(ru, open(os.path.join(A, "lang", "ru_ru.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    json.dump(en, open(os.path.join(A, "lang", "en_us.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    def w(path, obj):
        os.makedirs(os.path.dirname(os.path.join(A, path)), exist_ok=True)
        json.dump(obj, open(os.path.join(A, path), "w", encoding="utf-8"), indent=2)
    w("blockstates/entrance.json", {"variants": {f"dim={i}": {"model": "hollowbeta:block/entrance"} for i in range(32)}})
    w("blockstates/exit.json", {"variants": {"": {"model": "hollowbeta:block/exit"}}})
    w("models/block/entrance.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "hollowbeta:block/entrance"}})
    w("models/block/exit.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "hollowbeta:block/exit"}})

if __name__ == "__main__":
    for d in ("entity", "gui", "block"): os.makedirs(os.path.join(TEX, d), exist_ok=True)
    entity_textures(); scares(); portal_blocks(); sounds(); meta()
    print("more assets generated")
