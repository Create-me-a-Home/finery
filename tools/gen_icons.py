"""Draws Finery's GUI icons in the vanilla GUI palette: the 16x16 generic slot, and the 5x5 visibility bubbles
(green: shown, grey: hidden behind another item of its case, red: hidden).
Usage: python tools/gen_icons.py   (writes src/main/resources/assets/finery/textures/gui/*.png)
"""
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/finery/textures/gui'
DARK, LIGHT, WHITE, RED, GHOST = (55, 55, 55, 255), (198, 198, 198, 255), (255, 255, 255, 255), (170, 40, 40, 255), (0, 0, 0, 80)

# One character per pixel: '#' dark, 'w' white, 'l' light grey, 'r' red, 'g' ghost, '.' transparent.
ICONS = {
    'generic_slot': [
        '................', '................', '.......gg.......', '......g..g......',
        '......g..g......', '.......gg.......', '......g..g......', '.....g....g.....',
        '....g......g....', '....g......g....', '.....g....g.....', '......gggg......',
        '................', '................', '................', '................'],
}
COLOURS = {'#': DARK, 'w': WHITE, 'l': LIGHT, 'r': RED, 'g': GHOST, '.': (0, 0, 0, 0)}


def draw(rows):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), 'icons are 16x16'
    img = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            img.putpixel((x, y), COLOURS[ch])
    return img


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    for name, rows in ICONS.items():
        draw(rows).save(OUT / f'{name}.png')
    # A 5x5 bubble: dark outline, coloured fill, one light pixel for the shine.
    bubble = ['.###.', '#lff#', '#fff#', '#fff#', '.###.']
    for name, fill in (('bubble_green', (70, 190, 70, 255)), ('bubble_grey', (150, 150, 150, 255)), ('bubble_red', (200, 50, 50, 255))):
        img = Image.new('RGBA', (5, 5))
        for y, row in enumerate(bubble):
            for x, ch in enumerate(row):
                img.putpixel((x, y), {'#': DARK, 'f': fill, 'l': WHITE, '.': (0, 0, 0, 0)}[ch])
        img.save(OUT / f'{name}.png')
    print(len(ICONS) + 3, 'icons ->', OUT)


def toggle_button():
    """The toggle button, 20x18, in the recipe book button's style; normal at v 0, hovered at v 19 (20x37 file)."""
    img = Image.new('RGBA', (20, 37))
    for top, fill in ((0, (198, 198, 198, 255)), (19, (128, 140, 196, 255))):
        for y in range(18):
            for x in range(20):
                corner = (x < 2 or x > 17) and (y < 2 or y > 15) and not ((x in (1, 18)) and (y in (1, 16)))
                if corner:
                    continue
                edge = x in (0, 19) or y in (0, 17) or (x in (1, 18) and y in (1, 16))
                if edge:
                    colour = (0, 0, 0, 255)
                elif x == 1 or y == 1:
                    colour = WHITE
                elif x == 18 or y == 16:
                    colour = (85, 85, 85, 255)
                else:
                    colour = fill
                img.putpixel((x, top + y), colour)
    img.save(OUT / 'toggle_button.png')


if __name__ == '__main__':
    toggle_button()
