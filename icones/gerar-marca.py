"""Gera a marca VegaJus "Estrela distante" (21/12/2026) para o app Android.

Fonte: handoffs/logo-estrela/gerar.py do workspace (mesmas coordenadas, viewBox de 120).
Rode da raiz do projeto: python3 -I icones/gerar-marca.py

Saídas:
- android/app/src/main/res/drawable/marca.xml: abertura e telas de falha/bloqueio (marca completa, seis raios).
- android/app/src/main/res/drawable/marca_icone.xml: frente do ícone adaptativo (versão do favicon:
  traço grosso, estrela maior e só os três raios de baixo).
- android/app/src/main/res/drawable/marca_monocromatica.xml: ícone com tema do Android 13.
- android/app/src/painel/res/drawable/marca_icone_painel.xml e marca_monocromatica_painel.xml: ícone do VegaJus Admin
  (o desenho do cliente sobre fundo musgo #627D01; o escudo fica só no ícone com tema), só se a pasta painel existir.
- icones/*.svg e os PNG (rsvg-convert), em fundo grafite #2A2D33.

Tudo cabe no círculo de 66 dp do quadro de 108 dp (zona segura do ícone adaptativo e da abertura).
"""
import math
import os
import shutil
import subprocess

G = "#A4DE02"
FUNDO_ICONE = "#2A2D33"
GRAD = [(0, "#F7F8FA"), (0.28, "#AAB2BC"), (0.5, "#EEF0F3"), (0.74, "#8D96A1"), (1, "#DFE3E8")]
GRAD_DE, GRAD_ATE = (14, 10), (106, 100)
V = [(30, 30), (60, 60), (98, 22)]
RAIOS = [(60, 32), (60, 88), (32, 60), (88, 60), (98, 98), (22, 98)]
RAIOS_ICONE = [RAIOS[4], RAIOS[5], RAIOS[1]]
RAIO_SEGURO = 32.0  # o círculo seguro tem raio 33; 1 dp de folga
# Selo do VegaJus Admin: escudo pequeno à direita, entre a ponta do V e o raio de baixo. Vai só no ícone com tema, em que o
# sistema pinta tudo de uma cor e o escudo é a única diferença para o app do cliente. No ícone colorido quem separa os dois
# é o fundo: musgo no Admin, exceção à regra do grafite (decisão do Elias de 22/12/2026).
ESCUDO = "M94,53L101,50L108,53L108,60C108,65 105,68.5 101,70C97,68.5 94,65 94,60Z"
ESCUDO_PONTOS = [(94, 53), (101, 50), (108, 53), (108, 60), (101, 70), (94, 60)]
PRATA = "#E6E9ED"


def estrela(x, y, r_ext, r_int):
    pts = []
    for i in range(8):
        q = r_ext if i % 2 == 0 else r_int
        a = math.radians(-90 + 45 * i)
        pts.append((x + q * math.cos(a), y + q * math.sin(a)))
    return pts


class Marca:
    def __init__(self, raios, traco_raio, alfa_raio, traco_v, estrela_ext, estrela_int, selo=False):
        self.selo = selo
        self.raios = raios
        self.traco_raio = traco_raio
        self.alfa_raio = alfa_raio
        self.traco_v = traco_v
        self.estrela = estrela(12, 12, estrela_ext, estrela_int)

    def pontos(self):
        """Pontos com o raio que ocupam (meia espessura do traço), para caber no círculo."""
        p = [(x, y, self.traco_v / 2) for x, y in V]
        p += [(x, y, self.traco_raio / 2) for x, y in self.raios]
        p += [(x, y, 0) for x, y in self.estrela]
        if self.selo:
            p += [(x, y, 0) for x, y in ESCUDO_PONTOS]
        return p

    def encaixe(self, cx=54.0, cy=54.0, raio=RAIO_SEGURO):
        """Centro que minimiza a maior distância (busca em grade) e escala para o raio pedido."""
        pts = self.pontos()

        def pior(ox, oy):
            return max(math.hypot(x - ox, y - oy) + r for x, y, r in pts)
        passo, ox, oy = 2.0, 55.0, 55.0
        lim = 30
        while passo > 0.01:
            candidatos = [(pior(ox + a * passo, oy + b * passo), ox + a * passo, oy + b * passo)
                          for a in range(-lim, lim + 1) for b in range(-lim, lim + 1)]
            d, ox, oy = min(candidatos)
            passo /= 4
            lim = 8
        escala = raio / d
        return escala, cx - ox * escala, cy - oy * escala

    # --- VectorDrawable ---
    def vetor(self, comentario, cor_raio, cor_estrela, v_gradiente=True, cor_v=None, cor_selo=PRATA):
        escala, tx, ty = self.encaixe()
        linhas = [
            '<?xml version="1.0" encoding="utf-8"?>',
            f"<!-- {comentario} Gerado por icones/gerar-marca.py; não edite à mão. -->",
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
            '    xmlns:aapt="http://schemas.android.com/aapt"' if v_gradiente else None,
            '    android:width="108dp"',
            '    android:height="108dp"',
            '    android:viewportWidth="108"',
            '    android:viewportHeight="108">',
            f'    <group android:scaleX="{escala:.4f}" android:scaleY="{escala:.4f}" android:translateX="{tx:.3f}" android:translateY="{ty:.3f}">',
        ]
        for x, y in self.raios:
            linhas.append(
                f'        <path android:pathData="M60,60L{x},{y}" android:strokeColor="{cor_raio}" android:strokeWidth="{self.traco_raio}"'
                f' android:strokeAlpha="{self.alfa_raio}" android:strokeLineCap="round" />')
        d_v = "M30,30L60,60L98,22"
        if v_gradiente:
            linhas += [
                f'        <path android:pathData="{d_v}" android:strokeWidth="{self.traco_v}" android:strokeLineCap="round" android:strokeLineJoin="round">',
                '            <aapt:attr name="android:strokeColor">',
                f'                <gradient android:type="linear" android:startX="{GRAD_DE[0]}" android:startY="{GRAD_DE[1]}" android:endX="{GRAD_ATE[0]}" android:endY="{GRAD_ATE[1]}">',
            ]
            linhas += [f'                    <item android:offset="{o}" android:color="{c}" />' for o, c in GRAD]
            linhas += ['                </gradient>', '            </aapt:attr>', '        </path>']
        else:
            linhas.append(
                f'        <path android:pathData="{d_v}" android:strokeColor="{cor_v}" android:strokeWidth="{self.traco_v}"'
                ' android:strokeLineCap="round" android:strokeLineJoin="round" />')
        d_e = "M" + "L".join(f"{x:.2f},{y:.2f}" for x, y in self.estrela) + "Z"
        linhas.append(f'        <path android:pathData="{d_e}" android:fillColor="{cor_estrela}" />')
        if self.selo:
            linhas.append(f'        <path android:pathData="{ESCUDO}" android:fillColor="{cor_selo}" />')
        linhas += ["    </group>", "</vector>", ""]
        return "\n".join(l for l in linhas if l is not None)

    # --- SVG (icones/) ---
    def svg(self, lado, fundo, raio_canto, raio_seguro):
        """Ícone quadrado de `lado` unidades com a marca no círculo `raio_seguro` (em unidades de 108)."""
        k = lado / 108
        escala, tx, ty = self.encaixe(raio=raio_seguro)
        corpo = [f'<rect width="{lado}" height="{lado}" rx="{raio_canto}" fill="{fundo}"/>',
                 f'<g transform="scale({k:.4f}) translate({tx:.3f} {ty:.3f}) scale({escala:.4f})">',
                 f'<g stroke="{G}" stroke-width="{self.traco_raio}" opacity="{self.alfa_raio}">']
        corpo += [f'<line x1="60" y1="60" x2="{x}" y2="{y}"/>' for x, y in self.raios]
        corpo += ['</g>', f'<path d="M30 30L60 60L98 22" stroke="url(#vjp)" stroke-width="{self.traco_v}" stroke-linejoin="round"/>',
                  '<polygon points="' + " ".join(f"{x:.2f},{y:.2f}" for x, y in self.estrela) + f'" fill="{G}"/>']
        if self.selo:
            corpo.append(f'<path d="{ESCUDO}" fill="{PRATA}"/>')
        corpo.append('</g>')
        stops = "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in GRAD)
        grad = (f'<linearGradient id="vjp" gradientUnits="userSpaceOnUse" x1="{GRAD_DE[0]}" y1="{GRAD_DE[1]}"'
                f' x2="{GRAD_ATE[0]}" y2="{GRAD_ATE[1]}">{stops}</linearGradient>')
        return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {lado} {lado}" fill="none" stroke-linecap="round">'
                f'<defs>{grad}</defs>' + "".join(corpo) + "</svg>\n")


# Abertura e telas de falha: mestre vegajus-mark-estrela.svg (seis raios finos).
COMPLETA = Marca(RAIOS, 1, 0.6, 5.5, 8, 1.9)
# Ícone: mestre vegajus-mark-estrela-favicon.svg (traço 9, estrela 13/3.2, três raios de 2.6).
ICONE = Marca(RAIOS_ICONE, 2.6, 0.8, 9, 13, 3.2)
ICONE_ADMIN_TEMA = Marca(RAIOS_ICONE, 2.6, 0.8, 9, 13, 3.2, selo=True)

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(RAIZ, "android/app/src/main/res/drawable")


def escrever(caminho, texto):
    with open(caminho, "w", encoding="utf-8") as f:
        f.write(texto)
    print("escrito", os.path.relpath(caminho, RAIZ))


escrever(os.path.join(RES, "marca.xml"), COMPLETA.vetor(
    "Marca da abertura e das telas de falha e bloqueio, dentro do círculo de 66 dp, sobre @color/grafite.", G, G))
escrever(os.path.join(RES, "marca_icone.xml"), ICONE.vetor(
    "Frente do ícone do app, sobre @color/fundo_icone: versão do favicon, com traço grosso, estrela maior e três raios.", G, G))
escrever(os.path.join(RES, "marca_monocromatica.xml"), ICONE.vetor(
    "Marca em uma cor só, para os ícones com tema do Android 13; o sistema pinta o desenho.", "#FFFFFF", "#FFFFFF",
    v_gradiente=False, cor_v="#FFFFFF"))

PAINEL = os.path.join(RAIZ, "android/app/src/painel/res/drawable")
if os.path.isdir(PAINEL):
    escrever(os.path.join(PAINEL, "marca_icone_painel.xml"), ICONE.vetor(
        "Frente do ícone do VegaJus Admin, sobre @color/musgo: V em prata, estrela e raios em verde-limão.", G, G))
    escrever(os.path.join(PAINEL, "marca_monocromatica_painel.xml"), ICONE_ADMIN_TEMA.vetor(
        "Ícone com tema do VegaJus Admin: a monocromática do app com o escudo.", "#FFFFFF", "#FFFFFF",
        v_gradiente=False, cor_v="#FFFFFF", cor_selo="#FFFFFF"))

ICONES = os.path.join(RAIZ, "icones")
escrever(os.path.join(ICONES, "icon.svg"), ICONE.svg(120, FUNDO_ICONE, 26, 40))
escrever(os.path.join(ICONES, "icon-maskable.svg"), ICONE.svg(512, FUNDO_ICONE, 0, RAIO_SEGURO))
escrever(os.path.join(ICONES, "apple-touch-icon.svg"), ICONE.svg(180, FUNDO_ICONE, 0, 38))

rsvg = shutil.which("rsvg-convert")
if rsvg:
    for svg, png, lado in [("icon.svg", "icon-192.png", 192), ("icon.svg", "icon-512.png", 512),
                           ("icon-maskable.svg", "icon-maskable-512.png", 512),
                           ("apple-touch-icon.svg", "apple-touch-icon.png", 180)]:
        subprocess.run([rsvg, "-w", str(lado), "-h", str(lado), "-o", os.path.join(ICONES, png), os.path.join(ICONES, svg)], check=True)
        print("escrito", "icones/" + png)
else:
    print("rsvg-convert ausente: PNG de icones/ não gerados")
