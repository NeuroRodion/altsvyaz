# -*- coding: utf-8 -*-
"""Генератор фирменного логотипа «АльтСвязь».

Глубокий королевско-синий фон с мягким переливом #1A6DFF -> #0099FF,
по центру — объёмный белый пузырь диалога с динамической волной-импульсом
связи (никакой плоской буквы «А»).

Скрипт сохраняет:
  * C:\\Users\\admin\\Documents\\altsvyaz\\dist\\icon_1024.png   (1024x1024)
  * C:\\Users\\admin\\Documents\\altsvyaz\\icon_1024.png         (1024x1024)
  * C:\\Users\\admin\\Documents\\altsvyaz\\site\\icon_1024.png и favicon
  * mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher[_round].png
    в altsvyaz-compose
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SIZE = 1024
SS = 4
CANV = SIZE * SS

def hexrgb(h):
    return (int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16))

TOP = hexrgb("#1A6DFF")      # королевский синий (свет)
BOT = hexrgb("#0099FF")      # яркий голубой перелив


def make_background():
    """Мягкий диагональный перелив #1A6DFF -> #0099FF + глубина и блик."""
    yy, xx = np.mgrid[0:CANV, 0:CANV].astype(np.float32)
    t = (xx + yy) / (2.0 * (CANV - 1))
    # Плавное S-сглаживание для «мягкого перелива»
    t = t * t * (3.0 - 2.0 * t)
    arr = np.zeros((CANV, CANV, 3), dtype=np.float32)
    for i in range(3):
        arr[:, :, i] = TOP[i] + (BOT[i] - TOP[i]) * t

    # Лёгкое углубление к нижнему/правому краю (королевская глубина)
    vig = np.clip((t - 0.45) / 0.55, 0.0, 1.0)
    deep = np.array([6, 58, 170], dtype=np.float32)
    k = (vig ** 1.6) * 0.34
    for i in range(3):
        arr[:, :, i] = arr[:, :, i] * (1.0 - k) + deep[i] * k

    # Мягкий световой блик сверху-слева
    cx, cy = CANV * 0.30, CANV * 0.22
    r = np.sqrt(((xx - cx) ** 2 + (yy - cy) ** 2)) / (CANV * 0.62)
    glow = np.clip(1.0 - r, 0.0, 1.0) ** 2.2 * 0.22
    for i in range(3):
        arr[:, :, i] = arr[:, :, i] + (255.0 - arr[:, :, i]) * glow

    arr = np.clip(arr, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, "RGB").convert("RGBA")


def bubble_mask():
    """Маска пузыря диалога: скруглённый прямоугольник + хвостик слева снизу."""
    m = Image.new("L", (CANV, CANV), 0)
    d = ImageDraw.Draw(m)
    S = CANV / 1024.0
    # Основное тело пузыря
    body = [int(218 * S), int(236 * S), int(806 * S), int(660 * S)]
    radius = int(140 * S)
    d.rounded_rectangle(body, radius=radius, fill=255)
    # Хвостик: треугольник (основание внутри тела пузыря)
    tail = [(int(330 * S), int(600 * S)), (int(292 * S), int(794 * S)), (int(516 * S), int(640 * S))]
    d.polygon(tail, fill=255)
    return m


def bubble_fill(mask):
    """Объёмная заливка пузыря: белый сверху -> нежно-голубой снизу + глянец."""
    yy = np.linspace(0.0, 1.0, CANV, dtype=np.float32)[:, None]
    top = np.array([1.0, 1.0, 1.0], dtype=np.float32)
    bot = np.array([0.886, 0.945, 1.0], dtype=np.float32)  # #E2F1FF
    grad = top[None, None, :] + (bot - top)[None, None, :] * yy[:, :, None]
    arr = np.broadcast_to(grad, (CANV, CANV, 3)).copy()
    arr = np.clip(arr * 255.0, 0, 255).astype(np.uint8)
    fill = Image.fromarray(arr, "RGB").convert("RGBA")

    # Мягкий глянцевый блик сверху внутри пузыря (через L-маску, без серой каймы)
    S = CANV / 1024.0
    gloss_mask = Image.new("L", (CANV, CANV), 0)
    gd = ImageDraw.Draw(gloss_mask)
    gd.ellipse([int(276 * S), int(252 * S), int(748 * S), int(392 * S)], fill=130)
    gloss_mask = gloss_mask.filter(ImageFilter.GaussianBlur(int(40 * S)))
    white = Image.new("RGBA", (CANV, CANV), (255, 255, 255, 255))
    fill = Image.composite(white, fill, gloss_mask)

    out = Image.new("RGBA", (CANV, CANV), (0, 0, 0, 0))
    out.paste(fill, (0, 0), mask)
    return out


def wave_mask():
    """Маска динамической волны-импульса связи внутри пузыря."""
    m = Image.new("L", (CANV, CANV), 0)
    d = ImageDraw.Draw(m)
    S = CANV / 1024.0
    x0, x1 = 326 * S, 698 * S
    cy = 452 * S
    amp = 74 * S
    n = 240
    pts = []
    for i in range(n + 1):
        t = i / n
        x = x0 + (x1 - x0) * t
        # Плавная «живая» волна с затуханием к краям
        envelope = 0.42 + 0.58 * math.sin(math.pi * t)
        y = cy - amp * envelope * math.sin(t * math.pi * 3.0) * math.cos((t - 0.5) * 0.9)
        pts.append((x, y))
    width = int(40 * S)
    r = width / 2.0
    # Каждый сегмент + круглая точка в вершине: монолитная волна без швов
    for i in range(len(pts) - 1):
        d.line([pts[i], pts[i + 1]], fill=255, width=width)
    for (x, y) in pts:
        d.ellipse([x - r, y - r, x + r, y + r], fill=255)
    # Точка-импульс справа
    dx, dy, dr = x1 + 8 * S, cy, 26 * S
    d.ellipse([dx - dr, dy - dr, dx + dr, dy + dr], fill=255)
    return m, pts


def wave_fill(mask, pts):
    """Заливка волны градиентом #1A6DFF -> #0099FF + мягкое свечение."""
    arr = np.zeros((CANV, CANV, 4), dtype=np.uint8)
    xx = np.linspace(0.0, 1.0, CANV, dtype=np.float32)[None, :]
    left = np.array(TOP, dtype=np.float32)
    right = np.array(BOT, dtype=np.float32)
    for i in range(3):
        col = left[i] + (right[i] - left[i]) * xx
        arr[:, :, i] = np.broadcast_to(col, (CANV, CANV)).astype(np.uint8)
    arr[:, :, 3] = 255
    fill = Image.fromarray(arr, "RGBA")
    out = Image.new("RGBA", (CANV, CANV), (0, 0, 0, 0))
    out.paste(fill, (0, 0), mask)

    # Мягкое голубое свечение под волной (L-маска, без тёмной каймы)
    S = CANV / 1024.0
    glow_mask = mask.filter(ImageFilter.GaussianBlur(int(20 * S))).point(lambda a: int(a * 0.30))
    glow_color = Image.new("RGBA", (CANV, CANV), (26, 109, 255, 255))
    glow = Image.new("RGBA", (CANV, CANV), (0, 0, 0, 0))
    glow = Image.composite(glow_color, glow, glow_mask)
    out = Image.alpha_composite(glow, out)
    return out


def build_icon():
    canvas = make_background()

    mask = bubble_mask()

    # Мягкая объёмная тень под пузырём
    S = CANV / 1024.0
    shadow_mask = mask.filter(ImageFilter.GaussianBlur(int(30 * S)))
    shadow = Image.new("RGBA", (CANV, CANV), (4, 24, 96, 135))
    shadow_layer = Image.new("RGBA", (CANV, CANV), (0, 0, 0, 0))
    shadow_layer.paste(shadow, (int(0), int(30 * S)), shadow_mask)

    # Лёгкое светлое свечение вокруг пузыря
    halo_mask = mask.filter(ImageFilter.GaussianBlur(int(46 * S)))
    halo = Image.new("RGBA", (CANV, CANV), (255, 255, 255, 70))
    halo_layer = Image.new("RGBA", (CANV, CANV), (0, 0, 0, 0))
    halo_layer.paste(halo, (0, 0), halo_mask)

    canvas = Image.alpha_composite(canvas, halo_layer)
    canvas = Image.alpha_composite(canvas, shadow_layer)

    # Объёмный белый пузырь
    bubble = bubble_fill(mask)
    canvas = Image.alpha_composite(canvas, bubble)

    # Внутренняя тонкая светлая кромка по контуру пузыря (объём)
    edge_mask = Image.new("L", (CANV, CANV), 0)
    ed = ImageDraw.Draw(edge_mask)
    ed.rounded_rectangle(
        [int(218 * S), int(236 * S), int(806 * S), int(660 * S)],
        radius=int(140 * S), outline=255, width=int(10 * S),
    )
    edge_mask = edge_mask.filter(ImageFilter.GaussianBlur(int(4 * S)))

    # Динамическая волна-импульс
    wmask, wpts = wave_mask()
    wave = wave_fill(wmask, wpts)
    canvas = Image.alpha_composite(canvas, wave)

    return canvas.convert("RGB")


img = build_icon()
img = img.resize((SIZE, SIZE), Image.LANCZOS)

# Круглая версия для ic_launcher_round
round_base = Image.new("L", (SIZE, SIZE), 0)
rd = ImageDraw.Draw(round_base)
rd.ellipse([0, 0, SIZE - 1, SIZE - 1], fill=255)
round_img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
round_img.paste(img.convert("RGBA"), (0, 0), round_base)

OUT = r"C:\Users\admin\Documents\altsvyaz"
COMPOSE = r"C:\Users\admin\Documents\altsvyaz-compose\app\src\main\res"

img.save(f"{OUT}\\dist\\icon_1024.png", "PNG")
img.save(f"{OUT}\\icon_1024.png", "PNG")
img.save(f"{OUT}\\site\\icon_1024.png", "PNG")
img.resize((32, 32), Image.LANCZOS).save(f"{OUT}\\site\\favicon.png", "PNG")
img.resize((512, 512), Image.LANCZOS).save(f"{OUT}\\dist\\icon.png", "PNG")
img.resize((64, 64), Image.LANCZOS).save(f"{OUT}\\dist\\favicon.png", "PNG")

mipmap = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for name, px in mipmap.items():
    img.resize((px, px), Image.LANCZOS).save(f"{COMPOSE}\\mipmap-{name}\\ic_launcher.png", "PNG")
    round_img.resize((px, px), Image.LANCZOS).save(f"{COMPOSE}\\mipmap-{name}\\ic_launcher_round.png", "PNG")
    print(f"saved mipmap-{name} ({px}x{px})")

print("DONE")
