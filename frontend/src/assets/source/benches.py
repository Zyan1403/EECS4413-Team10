"""
Draws the pedal bench of the shop floor as a pixel-art PNG, in the same palette and outline style
as the instrument sprites (it stands at the same 1x pixel size as everything else in the scene).

Run from frontend/src/assets:   python source/benches.py
Writes shopfloor/bench-short.png (84 x 20).

A bench, top to bottom: a dark outline, a light top edge, the table top, a dark front edge, the
front board, the bottom outline, then two short legs 2 pixels in from each end.
"""
from PIL import Image

OUTLINE = (0x28, 0x1C, 0x14)
TOP_EDGE = (0xD4, 0xA0, 0x68)
TOP = (0xB8, 0x84, 0x50)
FRONT_EDGE = (0x5A, 0x38, 0x20)
FRONT = (0x8A, 0x5A, 0x34)
LEG = (0x5A, 0x38, 0x20)

LEG_LENGTH = 5  # rows of leg below the bench, before the leg's own outline


def bench(width, top_rows):
    """A bench `width` pixels wide whose table top is `top_rows` pixels deep."""
    body = 1 + 1 + top_rows + 1 + 2 + 1  # outline, top edge, top, front edge, front, outline
    img = Image.new('RGBA', (width, body + LEG_LENGTH + 1), (0, 0, 0, 0))
    px = img.load()

    rows = [TOP_EDGE] + [TOP] * top_rows + [FRONT_EDGE, FRONT, FRONT]
    for x in range(width):
        px[x, 0] = OUTLINE
    for y, colour in enumerate(rows, start=1):
        for x in range(1, width - 1):
            px[x, y] = colour
    bottom = len(rows) + 1
    for x in range(width):
        px[x, bottom] = OUTLINE
    for y in range(bottom):  # the sides
        px[0, y] = OUTLINE
        px[width - 1, y] = OUTLINE

    # Legs: outline, two pixels of wood, outline; they start at the bench's bottom outline.
    for left in (2, width - 6):
        for y in range(bottom, bottom + LEG_LENGTH + 1):
            last = y == bottom + LEG_LENGTH
            px[left, y] = OUTLINE
            px[left + 1, y] = OUTLINE if last else LEG
            px[left + 2, y] = OUTLINE if last else LEG
            px[left + 3, y] = OUTLINE
    return img


if __name__ == '__main__':
    bench(84, 8).save('shopfloor/bench-short.png')
