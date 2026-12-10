#!/usr/bin/env python3
"""Gera o ícone da aplicação (PNG/ICO/ICNS) e imagens de exemplo. Requer Pillow.
Uso: python3 scripts/gerar_imagens.py   (executar na raiz do projeto)"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

RAIZ = Path(__file__).resolve().parent.parent
PRIMARIA = (37, 99, 235)      # azul
SECUNDARIA = (13, 148, 136)   # verde-azulado
DESTAQUE = (249, 115, 22)     # laranja


def gradiente(w, h, c1, c2):
    img = Image.new("RGBA", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x + y) / (w + h - 2)
            px[x, y] = tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3)) + (255,)
    return img


def icone(tamanho=512):
    s = tamanho
    base = gradiente(s, s, PRIMARIA, SECUNDARIA)
    mascara = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mascara).rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * 0.22), fill=255)
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    img.paste(base, (0, 0), mascara)
    d = ImageDraw.Draw(img)
    # calendário
    m = int(s * 0.2)
    topo = int(s * 0.26)
    d.rounded_rectangle([m, topo, s - m, s - m], radius=int(s * 0.06), fill=(255, 255, 255, 255))
    d.rounded_rectangle([m, topo, s - m, topo + int(s * 0.14)], radius=int(s * 0.06), fill=DESTAQUE + (255,))
    d.rectangle([m, topo + int(s * 0.08), s - m, topo + int(s * 0.14)], fill=DESTAQUE + (255,))
    for fx in (0.35, 0.65):
        x = int(s * fx)
        d.rounded_rectangle([x - s * 0.025, s * 0.18, x + s * 0.025, s * 0.32], radius=int(s * 0.02),
                            fill=(255, 255, 255, 255))
    # estrela (evento especial)
    import math
    cx, cy, r1, r2 = s / 2, s * 0.6, s * 0.15, s * 0.065
    pts = []
    for i in range(10):
        ang = -math.pi / 2 + i * math.pi / 5
        r = r1 if i % 2 == 0 else r2
        pts.append((cx + r * math.cos(ang), cy + r * math.sin(ang)))
    d.polygon(pts, fill=PRIMARIA + (255,))
    return img


def exemplo(nome, texto, c1, c2):
    img = gradiente(800, 500, c1, c2).convert("RGB")
    d = ImageDraw.Draw(img)
    for i in range(6):
        d.ellipse([60 + i * 110, 300 - i * 25, 160 + i * 110, 400 - i * 25], outline=(255, 255, 255), width=4)
    try:
        fonte = ImageFont.truetype("DejaVuSans-Bold.ttf", 54)
    except OSError:
        fonte = ImageFont.load_default()
    d.text((40, 40), texto, fill=(255, 255, 255), font=fonte)
    destino = RAIZ / "exemplos" / "midias" / nome
    img.save(destino, quality=88)


def main():
    pack = RAIZ / "src" / "main" / "packaging"
    imgs = RAIZ / "src" / "main" / "resources" / "images"
    pack.mkdir(parents=True, exist_ok=True)
    imgs.mkdir(parents=True, exist_ok=True)
    grande = icone(512)
    grande.save(pack / "icon.png")
    grande.save(pack / "icon.ico", sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    grande.save(pack / "icon.icns")
    for t in (16, 32, 48, 64, 128, 256):
        grande.resize((t, t), Image.LANCZOS).save(imgs / f"app-icon-{t}.png")
    (RAIZ / "exemplos" / "midias").mkdir(parents=True, exist_ok=True)
    exemplo("praia.jpg", "Viagem à praia", (14, 165, 233), (250, 204, 21))
    exemplo("formatura.png", "Formatura 2026", (79, 70, 229), (236, 72, 153))
    exemplo("trilha.jpg", "Passeio na trilha", (22, 163, 74), (101, 163, 13))


if __name__ == "__main__":
    main()
