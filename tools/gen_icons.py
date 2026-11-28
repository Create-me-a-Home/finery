"""Draws Finery's four 16x16 GUI icons (eye, eye off, hanger, generic slot) in the vanilla GUI palette.
Usage: python tools/gen_icons.py   (writes src/main/resources/assets/finery/textures/gui/*.png)
"""
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/finery/textures/gui'
DARK, LIGHT, WHITE, RED, GHOST = (55, 55, 55, 255), (198, 198, 198, 255), (255, 255, 255, 255), (170, 40, 40, 255), (0, 0, 0, 80)

# One character per pixel: '#' dark, 'w' white, 'l' light grey, 'r' red, 'g' ghost, '.' transparent.
ICONS = {
    'eye': [
        '................', '................', '................', '................',
        '.....######.....', '...##wwwwww##...', '..#wwww##wwww#..', '.#wwww####wwww#.',
        '.#wwww####wwww#.', '..#wwww##wwww#..', '...##wwwwww##...', '.....######.....',
        '................', '................', '................', '................'],
    'hanger': [
        '................', '.......##.......', '......#..#......', '..........#.....',
        '.........#......', '........#.......', '.......#l#......', '......#lll#.....',
        '.....#lllll#....', '....#lllllll#...', '...#lllllllll#..', '..#############.',
        '................', '................', '................', '................'],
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
    eye_off = draw(ICONS['eye'])  # the eye, struck through by a 2 px red diagonal
    for i in range(2, 14):
        for dx in (0, 1):
            eye_off.putpixel((15 - i - dx, i), RED)
    eye_off.save(OUT / 'eye_off.png')
    print(len(ICONS) + 1, 'icons ->', OUT)
