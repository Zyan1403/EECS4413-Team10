"""
Draws shopfloor/frame-side.png: a 128x192 strip of the store's wooden frame, built from the
background's own frame pixels. The shop floor places one on each side of the room, so on a screen
wider than the room the frame carries on to the edges with its lines in exactly the right rows.

Run from frontend/src/assets:   python source/frame_side.py

Rows 0-175 repeat the inside of the side frame (column 3 of the background: plain wood with a thin
dark line every 16 pixels). Rows 176-191 repeat the bottom frame (a 16-pixel-wide piece of it), so
the base of the room carries on as well.
"""
from PIL import Image

WIDTH = 128
SIDE_COLUMN = 3  # inside the left frame, clear of its outline and highlight
BOTTOM = 176  # where the bottom frame starts
BOTTOM_PIECE = (16, 32)  # one 16-pixel repeat of the bottom frame


def main():
    bg = Image.open('shopfloor/store-background.png').convert('RGBA')
    strip = Image.new('RGBA', (WIDTH, bg.height))
    side = bg.crop((SIDE_COLUMN, 0, SIDE_COLUMN + 1, BOTTOM))
    for x in range(WIDTH):
        strip.paste(side, (x, 0))
    piece = bg.crop((BOTTOM_PIECE[0], BOTTOM, BOTTOM_PIECE[1], bg.height))
    for x in range(0, WIDTH, piece.width):
        strip.paste(piece, (x, BOTTOM))
    strip.save('shopfloor/frame-side.png')


if __name__ == '__main__':
    main()
