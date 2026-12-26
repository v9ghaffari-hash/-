from PIL import Image, ImageDraw, ImageFont, ImageFilter
from pathlib import Path

W, H = 941, 1672
S = 2
OUT = Path('/mnt/data/asmaallah_project/artwork')
OUT.mkdir(parents=True, exist_ok=True)
# U+FDF2 is the Arabic presentation ligature for the word Allah.
WORD = '\ufdf2'

styles = [
    ('02-thuluth-inspired.png', '/usr/share/fonts/opentype/fonts-hosny-amiri/Amiri-Bold.ttf', 'thuluth'),
    ('03-diwan-inspired.png', '/usr/share/fonts/opentype/fonts-hosny-amiri/Amiri-BoldItalic.ttf', 'diwani'),
    ('04-kufi-geometric.png', '/usr/share/fonts/truetype/noto/NotoKufiArabic-Black.ttf', 'kufi'),
    ('05-naskh-classic.png', '/usr/share/fonts/truetype/noto/NotoNaskhArabic-Bold.ttf', 'naskh'),
    ('06-mono-kufic-inspired.png', '/usr/share/fonts/truetype/freefont/FreeMonoBold.ttf', 'mono'),
    ('07-modern-display.png', '/usr/share/fonts/truetype/noto/NotoSansArabic-Black.ttf', 'modern'),
    ('08-free-serif.png', '/usr/share/fonts/opentype/freefont/FreeSerifBold.ttf', 'serif'),
    ('09-amiri-elegant.png', '/usr/share/fonts/opentype/fonts-hosny-amiri/Amiri-Regular.ttf', 'amiri'),
]

def render(font_path: str, kind: str, dst: Path) -> None:
    font = ImageFont.truetype(font_path, 800*S)
    box = font.getbbox(WORD, direction='rtl', language='ar')
    glyph = Image.new('L', (box[2]-box[0]+40*S, box[3]-box[1]+40*S), 0)
    d = ImageDraw.Draw(glyph)
    d.text((20*S-box[0], 20*S-box[1]), WORD, fill=255, font=font, direction='rtl', language='ar')
    glyph = glyph.crop(glyph.getbbox())
    gw, gh = glyph.size

    # Typography-specific proportion and positioning, keeping the correct Arabic glyph intact.
    configs = {
        'thuluth': (0.90, 0.84, 'height', 0.08),
        'diwani': (0.91, 0.84, 'height', 0.08),
        'kufi': (0.91, 0.68, 'width', 0.16),
        'naskh': (0.92, 0.63, 'width', 0.185),
        'mono': (0.88, 0.84, 'height', 0.08),
        'modern': (0.92, 0.62, 'width', 0.19),
        'serif': (0.90, 0.68, 'width', 0.16),
        'amiri': (0.88, 0.84, 'height', 0.08),
    }
    max_w, max_h, fit, top = configs[kind]
    max_w = int(W*S*max_w)
    max_h = int(H*S*max_h)
    factor = min(max_w/gw, max_h/gh)
    nw, nh = round(gw*factor), round(gh*factor)
    glyph = glyph.resize((nw, nh), Image.Resampling.LANCZOS)

    if kind == 'diwani':
        # Distinct forward-rising movement; no new symbols or ornamental strokes.
        shear = 0.085
        pad = int(nh*shear)
        padded = Image.new('L', (nw+pad, nh), 0)
        padded.paste(glyph, (pad, 0))
        glyph = padded.transform((nw+pad, nh), Image.Transform.AFFINE,
                                 (1, -shear, pad, 0, 1, 0), Image.Resampling.BICUBIC)
        nw = glyph.width
    elif kind == 'kufi':
        # Restrained raster quantization gives the Kufic silhouette a more architectural edge.
        # The final 4x downsample keeps edges smooth on high-density screens.
        glyph = glyph.point(lambda p: 255 if p >= 140 else 0)
    elif kind == 'serif':
        # A mild rightward lean distinguishes the serif composition from the Naskh sample.
        shear = 0.045
        pad = int(nh*shear)
        padded = Image.new('L', (nw+pad, nh), 0)
        padded.paste(glyph, (pad, 0))
        glyph = padded.transform((nw+pad, nh), Image.Transform.AFFINE,
                                 (1, -shear, pad, 0, 1, 0), Image.Resampling.BICUBIC)
        nw = glyph.width

    x = (W*S-nw)//2
    y = int(H*S*top) + (int(H*S*(1-2*top))-nh)//2
    y = max(0, min(H*S-nh, y))
    mask = Image.new('L', (W*S, H*S), 0)
    mask.paste(glyph, (x, y), glyph)
    mask = mask.resize((W,H), Image.Resampling.LANCZOS)
    img = Image.new('RGB', (W,H), (0,0,0))
    img.paste((255,255,255), (0,0,W,H), mask)
    img.save(dst, 'PNG', optimize=True)

for filename, font, kind in styles:
    render(font, kind, OUT/filename)
    print(OUT/filename)
