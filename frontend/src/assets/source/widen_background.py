"""
Widens the store background from 320x192 to 384x192 (2:1, the shape of most screens under the
header) by repeating a 32-pixel-wide strip on each side of the room. Run once, from
frontend/src/assets:

    python source/widen_background.py

It changes shopfloor/store-background.png and every layer (and preview) of
source/store-background.pixil the same way, so the editable source and the PNG stay in step. It
does nothing if the background is already wider than 320.

Why these columns: copying columns [c, c+32) and inserting the copy right after them puts column
c next to column c+31. Where column c looks exactly like column c+32 (the column that followed
c+31 before), the join is invisible. Columns 57 and 248 are such places, between the side walls
and the windows, and 32 is a multiple of the wallpaper (16 px) and wainscot panels (32 px).
"""
import base64
import io
import json

from PIL import Image

OLD_WIDTH = 320
STRIP = 32
LEFT_CUT = 57
RIGHT_CUT = 248


def widen(img):
    """The image with columns [LEFT_CUT, +32) and [RIGHT_CUT, +32) each repeated once."""
    w, h = img.size
    pieces = [(0, LEFT_CUT + STRIP), (LEFT_CUT, RIGHT_CUT + STRIP), (RIGHT_CUT, w)]
    out = Image.new(img.mode, (w + 2 * STRIP, h))
    x = 0
    for left, right in pieces:
        out.paste(img.crop((left, 0, right, h)), (x, 0))
        x += right - left
    return out


def widen_data_url(url):
    header, data = url.split(',', 1)
    img = widen(Image.open(io.BytesIO(base64.b64decode(data))).convert('RGBA'))
    buf = io.BytesIO()
    img.save(buf, 'PNG')
    return header + ',' + base64.b64encode(buf.getvalue()).decode('ascii')


def main():
    png_path = 'shopfloor/store-background.png'
    png = Image.open(png_path)
    if png.width != OLD_WIDTH:
        print('Already widened:', png.size)
        return
    widen(png.convert('RGBA')).save(png_path)

    pixil_path = 'source/store-background.pixil'
    with open(pixil_path, encoding='utf-8') as f:
        doc = json.load(f)
    doc['width'] += 2 * STRIP
    doc['preview'] = widen_data_url(doc['preview'])
    for frame in doc['frames']:
        frame['width'] += 2 * STRIP
        frame['preview'] = widen_data_url(frame['preview'])
        for layer in frame['layers']:
            layer['src'] = widen_data_url(layer['src'])
    with open(pixil_path, 'w', encoding='utf-8') as f:
        json.dump(doc, f, separators=(',', ':'))
    print('Widened to', doc['width'], 'x', doc['height'])


if __name__ == '__main__':
    main()
