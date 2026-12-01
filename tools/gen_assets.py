#!/usr/bin/env python3
"""Генерирует текстуры, фоны меню и звуки мода Hollow Beta (pillow + numpy + ffmpeg).
Запуск: python3 tools/gen_assets.py
Фоны меню — стилизованные иллюстрации в духе старой беты. Хочешь свои настоящие скриншоты —
положи PNG в папку  <игра>/config/hollowbeta/backgrounds/  (мод подхватит их сам).
"""
import os, random, subprocess, tempfile, wave, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "hollowbeta")
TEX = os.path.join(ROOT, "textures")
SND = os.path.join(ROOT, "sounds")
SR = 44100
rng = np.random.default_rng(1337)
random.seed(1337)
MAGENTA = (248, 0, 248)

# =============================================================== текстуры
def noisy(c, a=6):
    v = random.randint(-a, a)
    return tuple(max(0, min(255, x + v)) for x in c)

def entity_texture():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = img.load()
    skin, coat, pants = (150, 150, 146), (26, 26, 30), (18, 18, 21)
    def fill(x0, y0, x1, y1, c, a=6):
        for x in range(x0, x1):
            for y in range(y0, y1):
                px[x, y] = noisy(c, a) + (255,)
    fill(0, 0, 32, 16, skin)                    # голова
    for x in range(8, 16):                      # лицо = текстура-«пропуск» (розово-чёрная шахматка)
        for y in range(8, 16):
            px[x, y] = (MAGENTA if ((x - 8) // 4 + (y - 8) // 4) % 2 == 0 else (0, 0, 0)) + (255,)
    fill(16, 16, 40, 32, coat)                  # тело
    fill(40, 16, 56, 27, coat)                  # рукав
    fill(40, 27, 56, 32, skin)                  # кисть
    fill(0, 16, 16, 32, pants)                  # ноги
    for (x0, y0, x1, y1) in [(16, 16, 40, 32), (40, 16, 56, 32), (0, 16, 16, 32)]:
        for x in range(x0, x1):
            for y in range(29, y1):
                if random.random() < 0.2 * (y - 28):
                    px[x, y] = (0, 0, 0, 0)     # рваный низ
    img.save(os.path.join(TEX, "entity", "missing.png"))

def block_textures():
    top = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(top)
    for x in range(16):
        for y in range(16):
            top.putpixel((x, y), noisy((34, 34, 38), 8) + (255,))
    d.rectangle([7, 2, 8, 13], fill=(120, 10, 10, 255)); d.rectangle([4, 5, 11, 6], fill=(120, 10, 10, 255))
    top.save(os.path.join(TEX, "block", "altar_top.png"))
    side = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(side)
    for x in range(16):
        for y in range(16):
            side.putpixel((x, y), noisy((26, 26, 30), 8) + (255,))
    for x in range(1, 16, 3):
        h = random.randint(2, 7); d.line([x, 0, x, h], fill=(200, 195, 180, 255)); d.point((x, h + 1), fill=(200, 195, 180, 255))
    side.save(os.path.join(TEX, "block", "altar_side.png"))
    t = Image.new("RGBA", (16, 16), (12, 14, 12, 255)); d = ImageDraw.Draw(t)
    d.rectangle([0, 0, 15, 15], outline=(60, 62, 60, 255))
    d.rectangle([2, 2, 13, 11], fill=(4, 18, 6, 255), outline=(30, 90, 40, 255))
    for i, y in enumerate(range(4, 11, 2)):
        d.line([3, y, 3 + 4 + (i * 3) % 6, y], fill=(60, 220, 90, 255))
    d.rectangle([5, 13, 10, 14], fill=(40, 40, 42, 255))
    t.save(os.path.join(TEX, "block", "terminal.png"))

def item_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    d.rectangle([1, 3, 14, 12], fill=(18, 18, 20, 255), outline=(60, 60, 65, 255))
    d.rectangle([3, 5, 12, 9], fill=(215, 210, 195, 255)); d.rectangle([3, 6, 12, 6], fill=(150, 15, 15, 255))
    d.ellipse([4, 10, 6, 12], fill=(70, 70, 75, 255)); d.ellipse([9, 10, 11, 12], fill=(70, 70, 75, 255))
    img.save(os.path.join(TEX, "item", "vhs_tape.png"))

def checker_face(d, x0, y0, x1, y1, n=8, jitter=0):
    w = (x1 - x0) / n; h = (y1 - y0) / n
    for i in range(n):
        for j in range(n):
            c = MAGENTA if (i + j) % 2 == 0 else (0, 0, 0)
            jx = random.randint(-jitter, jitter)
            d.rectangle([x0 + i * w + jx, y0 + j * h, x0 + (i + 1) * w + jx, y0 + (j + 1) * h], fill=c)

def glitch(img, n=14, mx=30):
    S = img.size[0]; src = img.copy()
    for _ in range(n):
        y = random.randint(0, img.size[1] - 12); h = random.randint(3, 14); dx = random.randint(-mx, mx)
        img.paste(src.crop((0, y, S, y + h)), (dx, y))

def scanlines(img, a=70, step=3):
    d = ImageDraw.Draw(img, "RGBA")
    for y in range(0, img.size[1], step):
        d.line([0, y, img.size[0], y], fill=(0, 0, 0, a))

def scare_textures():
    S = 256
    # 1: вытянутая бледная голова с лицом-«пропуском»
    img = Image.new("RGBA", (S, S), (0, 0, 0, 255)); d = ImageDraw.Draw(img)
    d.ellipse([54, 6, 202, 250], fill=(150, 150, 146, 255))
    checker_face(d, 78, 70, 178, 170, 8, 2)
    d.rectangle([124, 70, 132, 170], fill=(0, 0, 0, 255))                  # вертикальный разрез
    d.polygon([(70, 250), (90, 190), (166, 190), (186, 250)], fill=(26, 26, 30, 255))
    glitch(img); scanlines(img)
    img.save(os.path.join(TEX, "gui", "scare_1.png"))
    # 2: коридор и фигура, голова крупно
    img = Image.new("RGBA", (S, S), (10, 10, 12, 255)); d = ImageDraw.Draw(img)
    for i in range(8):
        k = i * 14
        d.rectangle([k, k, S - k, S - k], outline=(40 + i * 6, 40 + i * 6, 44 + i * 6, 255))
    d.rectangle([118, 40, 138, 250], fill=(22, 22, 26, 255))
    d.ellipse([108, 24, 148, 74], fill=(150, 150, 146, 255))
    checker_face(d, 114, 36, 142, 64, 4)
    d.line([70, 70, 40, 240], fill=(26, 26, 30, 255), width=6); d.line([186, 70, 216, 240], fill=(26, 26, 30, 255), width=6)
    img = img.resize((S, S))
    glitch(img, 20, 40); scanlines(img, 90)
    img.save(os.path.join(TEX, "gui", "scare_2.png"))


def tester_texture():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); px = img.load()
    def fill(x0, y0, x1, y1, c, a=5):
        for x in range(x0, x1):
            for y in range(y0, y1):
                px[x, y] = noisy(c, a) + (255,)
    skin, hair, hood, jeans = (205, 196, 186), (30, 24, 20), (72, 72, 80), (30, 40, 70)
    fill(0, 0, 32, 16, skin)
    fill(8, 0, 16, 8, hair); fill(16, 0, 24, 8, hair)                 # волосы сверху/снизу
    for x in range(0, 32):                                            # волосы по бокам и сзади
        for y in range(8, 11):
            if x < 8 or x >= 16: px[x, y] = noisy(hair, 4) + (255,)
    for x in range(8, 16):                                            # лицо
        for y in range(8, 11): px[x, y] = noisy(hair, 4) + (255,)
    for ex in (9, 13):                                                # глаза без зрачков
        for x in range(ex, ex + 2):
            for y in range(11, 13): px[x, y] = (255, 255, 255, 255)
    for ex in (9, 14):                                                # чёрные дорожки под глазами
        for y in range(13, 16): px[ex, y] = (10, 10, 10, 255)
    for x in range(10, 14): px[x, 14] = (60, 20, 20, 255)             # рот-щель
    fill(16, 16, 40, 32, hood)
    for x in range(23, 26):                                           # бейдж на груди
        for y in range(23, 27): px[x, y] = (240, 240, 240, 255)
    px[24, 23] = (190, 30, 30, 255)
    fill(40, 16, 56, 28, hood); fill(40, 28, 56, 32, skin)
    fill(0, 16, 16, 32, jeans)
    for (x0, y0, x1, y1) in [(16, 16, 40, 32), (40, 16, 56, 32)]:
        for x in range(x0, x1):
            for y in range(30, y1):
                if random.random() < 0.3: px[x, y] = (0, 0, 0, 0)
    img.save(os.path.join(TEX, "entity", "tester.png"))

def lurker_texture():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 255)); px = img.load()
    for x in range(64):
        for y in range(32):
            base = (48, 32, 38) if random.random() > 0.15 else (176, 136, 146)
            px[x, y] = noisy(base, 8) + (255,)
    img.save(os.path.join(TEX, "entity", "lurker.png"))

# ---------- фоны меню (стилизованные «скриншоты» 480x270)
W, H = 480, 270
def gradient(top, bot):
    a = np.zeros((H, W, 3), dtype=np.float32)
    for y in range(H):
        t = y / (H - 1)
        a[y, :, :] = [top[i] * (1 - t) + bot[i] * t for i in range(3)]
    return Image.fromarray(a.astype("uint8"), "RGB")

def stars(img, n=140):
    px = img.load()
    for _ in range(n):
        x, y = random.randint(0, W - 1), random.randint(0, int(H * 0.55)); b = random.randint(120, 230)
        px[x, y] = (b, b, b)

def moon(d, x, y, r=14):
    d.rectangle([x - r, y - r, x + r, y + r], fill=(225, 225, 215))
    d.rectangle([x - r + 4, y - r + 4, x - r + 8, y - r + 8], fill=(190, 190, 180))

def tree(d, x, base, h, col, leaf=(8, 14, 10)):
    d.rectangle([x, base - h // 2, x + 3, base], fill=col)
    for i in range(4):
        w = 14 - i * 3
        d.rectangle([x + 2 - w // 2 - 1, base - h // 2 - 8 * (i + 1) - 2, x + 2 + w // 2 + 1, base - h // 2 - 8 * i], fill=leaf)

def figure(d, x, y, h=34, scale=1):
    w = max(2, h // 12)
    d.rectangle([x - w, y - h, x + w, y], fill=(8, 8, 10))                       # тело
    d.rectangle([x - w * 3, y - h + 4, x - w - 1, y - h // 3], fill=(8, 8, 10))  # руки
    d.rectangle([x + w + 1, y - h + 4, x + w * 3, y - h // 3], fill=(8, 8, 10))
    hs = max(3, h // 7)
    for i in range(2):
        for j in range(2):
            d.rectangle([x - hs + i * hs, y - h - hs * 2 + j * hs, x - 1 + i * hs, y - h - hs * 2 + (j + 1) * hs - 1],
                        fill=MAGENTA if (i + j) % 2 == 0 else (0, 0, 0))

def fog(img, y0, y1, col, amax=0.8):
    a = np.array(img).astype(np.float32)
    for y in range(max(0, y0), min(H, y1)):
        t = (y - y0) / max(1, (y1 - y0)); k = amax * math.sin(t * math.pi)
        a[y, :, :] = a[y, :, :] * (1 - k) + np.array(col) * k
    return Image.fromarray(a.clip(0, 255).astype("uint8"), "RGB")

def post(img, grain=14, vig=0.75, tint=(0.95, 1.0, 1.0)):
    a = np.array(img).astype(np.float32)
    a *= np.array(tint) * 1.45
    a += rng.normal(0, grain, a.shape[:2])[:, :, None]
    yy, xx = np.mgrid[0:H, 0:W]
    r = np.sqrt(((xx - W / 2) / (W / 2)) ** 2 + ((yy - H / 2) / (H / 2)) ** 2)
    a *= (1 - vig * np.clip(r - 0.35, 0, 1) ** 1.6)[:, :, None]
    for y in range(0, H, 3):
        a[y] *= 0.82
    # хроматический сдвиг
    a[:, 1:, 0] = a[:, :-1, 0] * 0.5 + a[:, 1:, 0] * 0.5
    out = Image.fromarray(a.clip(0, 255).astype("uint8"), "RGB")
    d = ImageDraw.Draw(out)
    for _ in range(2):                                   # короткие полосы потери трекинга
        y = random.randint(0, H - 8); x = random.randint(0, W // 2)
        d.rectangle([x, y, x + random.randint(40, 180), y + 1], fill=(34, 34, 38))
    return out

def hills(d, base, col, amp=14, seed=0):
    r = random.Random(seed)
    ph = [r.random() * 6 for _ in range(3)]
    for x in range(0, W, 4):
        y = base - int(amp * (math.sin(x / 40 + ph[0]) + 0.5 * math.sin(x / 17 + ph[1])))
        d.rectangle([x, y, x + 4, H], fill=col)

def bg_church():
    img = gradient((4, 6, 14), (22, 26, 38)); stars(img); d = ImageDraw.Draw(img); moon(d, 360, 52)
    hills(d, 190, (10, 14, 16), 10, 1)
    # часовня
    cx, gy = 300, 196
    d.rectangle([cx - 50, gy - 46, cx + 50, gy], fill=(8, 9, 12))
    for k in range(0, 36):
        d.rectangle([cx - 52 + k, gy - 46 - k, cx + 52 - k, gy - 46 - k + 1], fill=(6, 7, 10))
    d.rectangle([cx - 5, gy - 22, cx + 5, gy], fill=(2, 2, 3))
    d.rectangle([cx - 30, gy - 34, cx - 24, gy - 20], fill=(150, 110, 40)); d.rectangle([cx + 24, gy - 34, cx + 30, gy - 20], fill=(150, 110, 40))
    for x in (60, 100, 150, 400, 440): tree(d, x, gy + 6, 70, (6, 8, 8))
    d.rectangle([0, gy, W, H], fill=(8, 11, 10))
    figure(d, 200, gy + 30, 40)
    img = fog(img, 150, 235, (60, 66, 76), 0.55)
    post(img).save(os.path.join(TEX, "gui", "menu", "bg_1.png"))

def bg_treeline():
    img = gradient((6, 8, 12), (26, 30, 34)); d = ImageDraw.Draw(img)
    for x in range(-10, W, 22):
        tree(d, x, 175 + random.randint(-6, 6), random.randint(70, 110), (6, 8, 8))
    d.rectangle([0, 175, W, H], fill=(10, 14, 11))
    for x in range(-4, W, 17): tree(d, x, 205, 90, (4, 6, 6), (4, 8, 6))
    figure(d, 250, 215, 62)
    img = fog(img, 120, 250, (70, 78, 84), 0.5)
    # конус света фонаря
    a = np.array(img).astype(np.float32); yy, xx = np.mgrid[0:H, 0:W]
    a += (np.clip(1 - np.sqrt(((xx - 250) / 140) ** 2 + ((yy - 215) / 70) ** 2), 0, 1) * 40)[:, :, None]
    post(Image.fromarray(a.clip(0, 255).astype("uint8")), 16).save(os.path.join(TEX, "gui", "menu", "bg_2.png"))

def bg_corridor():
    img = Image.new("RGB", (W, H), (6, 6, 7)); d = ImageDraw.Draw(img)
    cx, cy = W // 2, H // 2 - 4
    for i in range(0, 14):
        t = i / 14
        x0 = int(cx - (cx + 20) * (1 - t) ** 1.2 - 14 * t); y0 = int(cy - (cy + 10) * (1 - t) ** 1.2 - 10 * t)
        x1 = W - x0; y1 = H - y0
        g = int(18 + 26 * t)
        d.rectangle([x0, y0, x1, y1], outline=(g, g, g + 2), fill=(g - 6, g - 6, g - 4))
    # пол и потолок линиями
    for k in range(-6, 7):
        d.line([cx + k * 8, cy + 14, cx + k * 90, H], fill=(24, 24, 26))
    for i in range(8):                                   # лампы потолка (одна горит)
        t = i / 8; y = int(cy - 14 - (cy - 14) * (1 - t) ** 1.7)
        w = int(4 + 30 * (1 - t) ** 1.6)
        d.rectangle([cx - w, y, cx + w, y + max(1, w // 6)], fill=(210, 205, 150) if i == 5 else (30, 30, 32))
    figure(d, cx, cy + 16, 22)
    post(img, 18, 0.9, (0.95, 1.0, 0.95)).save(os.path.join(TEX, "gui", "menu", "bg_3.png"))

def bg_checker_room():
    a = np.zeros((H, W, 3), dtype=np.float32); hor = 96; f = 260.0
    for y in range(H):
        for x in range(0, W):
            if y > hor:
                z = 38.0 / (y - hor); xw = (x - W / 2) * z / f * 30
                tile = (math.floor(xw / 6) + math.floor(z / 2.4)) % 2
                a[y, x] = (200, 0, 200) if tile == 0 else (6, 6, 6)
                a[y, x] *= max(0.0, 1.0 - z / 18)
            else:
                a[y, x] = (12, 12, 14)
    img = Image.fromarray(a.clip(0, 255).astype("uint8"), "RGB"); d = ImageDraw.Draw(img)
    d.rectangle([W // 2 - 16, hor - 18, W // 2 + 16, hor + 2], fill=(10, 40, 14), outline=(40, 160, 60))
    d.rectangle([W // 2 - 12, hor - 14, W // 2 + 12, hor - 4], fill=(30, 140, 50))
    figure(d, W // 2 + 60, hor + 8, 26)
    post(img, 12, 0.8).save(os.path.join(TEX, "gui", "menu", "bg_4.png"))

def bg_house():
    img = gradient((4, 5, 10), (18, 22, 30)); stars(img, 90); d = ImageDraw.Draw(img); moon(d, 90, 48, 12)
    hills(d, 200, (9, 12, 12), 8, 4)
    d.rectangle([0, 200, W, H], fill=(8, 11, 9))
    x0, y0 = 170, 120
    d.rectangle([x0, y0, x0 + 140, 215], fill=(30, 24, 20))
    d.polygon([(x0 - 8, y0), (x0 + 70, y0 - 44), (x0 + 148, y0)], fill=(16, 12, 10))
    d.rectangle([x0 + 100, y0 + 30, x0 + 124, y0 + 54], fill=(190, 130, 50)); d.rectangle([x0 + 110, y0 + 30, x0 + 114, y0 + 54], fill=(40, 24, 10))
    for x in (90, 380, 420, 40): tree(d, x, 214, 60, (14, 10, 8), (6, 10, 8))
    d.line([20, 214, 20, 150], fill=(12, 10, 8), width=3)   # мёртвое дерево
    img = fog(img, 170, 250, (50, 56, 62), 0.45)
    post(img).save(os.path.join(TEX, "gui", "menu", "bg_5.png"))

def bg_antenna():
    img = gradient((2, 3, 8), (20, 22, 30)); stars(img, 220); d = ImageDraw.Draw(img)
    hills(d, 205, (8, 9, 12), 6, 7); d.rectangle([0, 205, W, H], fill=(7, 8, 10))
    cx = 330
    d.line([cx - 14, 205, cx, 20], fill=(18, 18, 22), width=3); d.line([cx + 14, 205, cx, 20], fill=(18, 18, 22), width=3)
    for y in range(40, 205, 18):
        w = 14 * (y - 20) / 185
        d.line([cx - w, y, cx + w, y], fill=(18, 18, 22), width=2); d.line([cx - w, y, cx + w * 0.4, y + 18], fill=(14, 14, 18), width=1)
    d.rectangle([cx - 2, 14, cx + 2, 20], fill=(230, 20, 20))
    for k in range(1, 6):
        d.rectangle([cx - 2 - k * 3, 14 - k * 2, cx + 2 + k * 3, 20 + k * 2], outline=(120 - k * 18, 10, 10))
    figure(d, 150, 232, 34)
    img = fog(img, 170, 250, (46, 50, 58), 0.5)
    post(img, 12).save(os.path.join(TEX, "gui", "menu", "bg_6.png"))

# =============================================================== звуки
def norm(x, peak=0.89):
    m = np.max(np.abs(x)) or 1.0
    return x / m * peak

def bandpass(sig, lo, hi):
    f = np.fft.rfft(sig); fr = np.fft.rfftfreq(len(sig), 1 / SR)
    f[(fr < lo) | (fr > hi)] = 0
    return np.fft.irfft(f, len(sig))

def env_exp(n, tau):
    return np.exp(-(np.arange(n) / SR) / tau)

def write_ogg(name, sig, peak=0.89):
    sig = np.clip(norm(sig, peak), -1, 1)
    data = (sig * 32767).astype("<i2")
    with tempfile.TemporaryDirectory() as td:
        wav = os.path.join(td, "a.wav")
        with wave.open(wav, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", os.path.join(SND, name + ".ogg")], check=True)

def reverb(sig, taps=((0.07, 0.5), (0.13, 0.35), (0.23, 0.25), (0.37, 0.15))):
    out = sig.copy()
    for d, g in taps:
        k = int(d * SR); out[k:] += sig[:-k] * g
    return out

def snd_whisper():
    n = int(SR * 3.2); out = np.zeros(n); pos = 0
    while pos < n - SR // 2:
        L = int(SR * random.uniform(0.18, 0.5)); seg = rng.standard_normal(L); c = random.uniform(1200, 3200)
        seg = bandpass(seg, c * 0.6, c * 1.4); out[pos:pos + L] += seg * np.hanning(L) ** 1.5 * random.uniform(0.5, 1)
        pos += int(L * random.uniform(0.7, 1.3))
    write_ogg("whisper", out * (0.6 + 0.4 * np.sin(2 * np.pi * 7 * np.arange(n) / SR)))

def snd_knock():
    n = int(SR * 1.8); out = np.zeros(n)
    for t0 in [0.1, 0.55, 1.0]:
        s = int(t0 * SR); L = int(0.25 * SR); t = np.arange(L) / SR
        out[s:s + L] += np.sin(2 * np.pi * (95 - 80 * t) * t) * env_exp(L, 0.05) + 0.8 * bandpass(rng.standard_normal(L), 300, 2500) * env_exp(L, 0.008)
    write_ogg("knock", out)

def snd_bell():
    n = int(SR * 7); t = np.arange(n) / SR; out = np.zeros(n)
    for ratio, amp, tau in [(1.0, 1.0, 4.0), (2.0, 0.6, 3.0), (2.76, 0.5, 2.4), (4.07, 0.35, 1.8), (5.4, 0.25, 1.2), (8.9, 0.12, 0.8)]:
        out += amp * np.sin(2 * np.pi * 110 * ratio * t) * np.exp(-t / tau)
    write_ogg("bell", out * np.minimum(1, t / 0.004))

def snd_heartbeat():
    n = int(SR * 2.4); out = np.zeros(n)
    for beat in [0.0, 0.95]:
        for off, a in [(0.0, 1.0), (0.28, 0.7)]:
            s = int((beat + off) * SR); L = int(0.22 * SR); t = np.arange(L) / SR
            out[s:s + L] += a * np.sin(2 * np.pi * 52 * t) * env_exp(L, 0.06)
    write_ogg("heartbeat", out)

def snd_scream():
    n = int(SR * 2.0); t = np.arange(n) / SR
    f = 500 + 1500 * np.minimum(1, t / 0.5) + 80 * np.sin(2 * np.pi * 14 * t)
    ph = 2 * np.pi * np.cumsum(f) / SR; saw = 2 * ((ph / (2 * np.pi)) % 1) - 1
    sig = np.tanh(3.0 * (saw * 0.8 + bandpass(rng.standard_normal(n), 800, 7000) * 0.6))
    write_ogg("scream", sig * np.minimum(1, t / 0.02) * np.exp(-np.maximum(0, t - 1.2) / 0.3))

def snd_static():
    n = int(SR * 1.6); noise = rng.standard_normal(n); gate = (rng.random(n // 400 + 1) > 0.3).repeat(400)[:n]
    write_ogg("static", noise * (0.5 + 0.5 * gate) * np.hanning(n) ** 0.3)

def snd_drone():
    n = int(SR * 10); t = np.arange(n) / SR
    s = np.sin(2 * np.pi * 55 * t) + 0.8 * np.sin(2 * np.pi * 55.7 * t) + 0.4 * np.sin(2 * np.pi * 82.4 * t + 1.3) + 0.25 * np.sin(2 * np.pi * 116.5 * t)
    s *= 0.7 + 0.3 * np.sin(2 * np.pi * 0.2 * t); s += 0.15 * bandpass(rng.standard_normal(n), 60, 400)
    write_ogg("drone", s * np.minimum(1, np.minimum(t, n / SR - t) / 1.5))

def snd_breath():
    n = int(SR * 3.2); t = np.arange(n) / SR
    write_ogg("breath", bandpass(rng.standard_normal(n), 300, 2200) * np.clip(np.sin(np.pi * t / 1.6) ** 2, 0, 1))

def snd_stinger():
    n = int(SR * 2.2); t = np.arange(n) / SR; s = np.zeros(n)
    for f in [466.2, 493.9, 932.3, 987.8, 1396.9]:
        s += np.sin(2 * np.pi * f * t) * np.exp(-t / 0.9)
    s += 0.4 * bandpass(rng.standard_normal(n), 200, 5000) * np.exp(-t / 0.15)
    write_ogg("stinger", s * np.minimum(1, t / 0.003))

def snd_menu_select():
    n = int(SR * 0.16); t = np.arange(n) / SR
    s = np.sin(2 * np.pi * 520 * t) * np.exp(-t / 0.03) + 0.5 * np.sin(2 * np.pi * 1040 * t) * np.exp(-t / 0.015)
    s += 0.25 * bandpass(rng.standard_normal(n), 800, 4000) * np.exp(-t / 0.006)
    write_ogg("menu_select", s, 0.7)

def snd_menu_click():
    n = int(SR * 0.3); t = np.arange(n) / SR
    s = np.sin(2 * np.pi * (170 - 60 * t) * t) * np.exp(-t / 0.07) + 0.4 * bandpass(rng.standard_normal(n), 200, 1800) * np.exp(-t / 0.01)
    write_ogg("menu_click", s, 0.8)

def snd_musicbox():
    notes = [659.3, 587.3, 523.3, 587.3, 659.3, 659.3, 659.3, 587.3, 587.3, 587.3, 659.3, 783.99, 783.99]
    n = int(SR * 9); out = np.zeros(n); pos = 0.2
    for i, f in enumerate(notes):
        f *= 2 ** (random.uniform(-35, 35) / 1200)          # расстроена
        s = int(pos * SR); L = int(1.4 * SR); t = np.arange(L) / SR
        tone = (np.sin(2 * np.pi * f * t) + 0.4 * np.sin(2 * np.pi * f * 2.76 * t) + 0.2 * np.sin(2 * np.pi * f * 5.4 * t)) * np.exp(-t / 0.45)
        if s + L < n: out[s:s + L] += tone
        pos += random.choice([0.5, 0.5, 0.5, 0.75, 1.0]) * (1 + 0.02 * i)
    write_ogg("musicbox", reverb(out) * 0.9)

def snd_piano():
    notes = [220.0, 261.6, 329.6, 207.7, 246.9, 311.1, 196.0]
    n = int(SR * 10); out = np.zeros(n); pos = 0.3
    for f in notes:
        s = int(pos * SR); L = int(3.5 * SR); t = np.arange(L) / SR
        tone = (np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * 2 * f * t) + 0.25 * np.sin(2 * np.pi * 3 * f * t)) * np.exp(-t / 1.1) * np.minimum(1, t / 0.005)
        if s + L < n: out[s:s + L] += tone
        pos += random.uniform(1.0, 1.6)
    write_ogg("piano", reverb(out, ((0.11, 0.5), (0.27, 0.4), (0.5, 0.3))) * 0.8)

def snd_radio():
    n = int(SR * 5); t = np.arange(n) / SR
    noise = bandpass(rng.standard_normal(n), 400, 3000) * (0.4 + 0.6 * (rng.random(n // 800 + 1) > 0.5).repeat(800)[:n])
    beep = np.zeros(n)
    for st, dur in [(1.0, 0.1), (1.2, 0.3), (1.7, 0.1), (1.9, 0.1), (2.1, 0.3), (2.6, 0.3), (3.0, 0.1)]:
        a, b = int(st * SR), int((st + dur) * SR); beep[a:b] = np.sin(2 * np.pi * 1000 * t[a:b])
    write_ogg("radio", noise * 0.5 + beep * 0.7)

def snd_creak():
    n = int(SR * 2.2); t = np.arange(n) / SR
    f = 130 - 40 * t / 2.2 + 6 * np.sin(2 * np.pi * 23 * t); ph = 2 * np.pi * np.cumsum(f) / SR
    saw = 2 * ((ph / (2 * np.pi)) % 1) - 1
    s = bandpass(saw + 0.5 * rng.standard_normal(n), 120, 1800) * (0.6 + 0.4 * np.sin(2 * np.pi * 31 * t))
    write_ogg("creak", s * np.hanning(n) ** 0.7)

def snd_glitch():
    n = int(SR * 1.2); s = np.zeros(n); pos = 0
    while pos < n - 4000:
        L = min(random.randint(400, 3500), n - pos)
        seg = np.round(rng.standard_normal(L) * np.hanning(L) * 3) / 3
        s[pos:pos + L] += seg
        pos += L + random.randint(0, 3000)
    write_ogg("glitch", s)

def snd_tinnitus():
    n = int(SR * 4); t = np.arange(n) / SR
    write_ogg("tinnitus", np.sin(2 * np.pi * 4200 * t) * np.minimum(1, t / 0.3) * np.exp(-t / 1.6), 0.4)

def snd_wind():
    n = int(SR * 10); t = np.arange(n) / SR
    s = bandpass(rng.standard_normal(n), 80, 700) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.17 * t + 1) ** 2)
    write_ogg("wind", s * np.minimum(1, np.minimum(t, n / SR - t) / 2.0), 0.6)

if __name__ == "__main__":
    for d in ("entity", "block", "item", "gui", os.path.join("gui", "menu")):
        os.makedirs(os.path.join(TEX, d), exist_ok=True)
    os.makedirs(SND, exist_ok=True)
    entity_texture(); tester_texture(); lurker_texture(); block_textures(); item_texture(); scare_textures()
    for fn in (bg_church, bg_treeline, bg_corridor, bg_checker_room, bg_house, bg_antenna):
        fn()
    for fn in (snd_whisper, snd_knock, snd_bell, snd_heartbeat, snd_scream, snd_static, snd_drone, snd_breath, snd_stinger,
               snd_menu_select, snd_menu_click, snd_musicbox, snd_piano, snd_radio, snd_creak, snd_glitch, snd_tinnitus, snd_wind):
        fn()
    print("assets generated")
