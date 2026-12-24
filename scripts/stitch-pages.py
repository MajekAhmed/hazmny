#!/usr/bin/env python3
"""لحام صفحات الرئيسية في صورة واحدة.

الاختبار على الجهاز بيحفظ كل شاشة كـRGB خام (dashboard-page-NN.bin) مع المقاس في
dashboard-size.txt، والسكربت ده بيلاقي التداخل بين كل صفحة واللي بعدها بمطابقة الصفوف
بالبكسل، بيقص المكرر، وبيطلع PNG واحد.

مفيش مكتبات خارجية: PNG بيتكتب هنا بالـzlib اللي في المكتبة القياسية، لأن رانر
الإموليتور ماعندهوش ImageMagick ولا PIL.
"""
import glob
import os
import struct
import sys
import zlib


def read_raw(path, width):
    data = open(path, 'rb').read()
    rows = len(data) // (width * 3)
    return data, rows


def crop_rows(data, width, top, bottom):
    """قصّ شريط الحالة من فوق وشريط التنقل من تحت، قبل اللحام مش بعده."""
    keep = data[top * width * 3:len(data) - bottom * width * 3]
    return keep


def row_bytes(data, width, y):
    start = y * width * 3
    return data[start:start + width * 3]


def find_overlap(previous, previous_rows, current, current_rows, width, limit=600):
    """أول صف في الصفحة الجديدة بيساوي صف في الصورة الملحومة: هو ده التداخل."""
    index = {}
    for y in range(max(0, previous_rows - 1400), previous_rows):
        index.setdefault(row_bytes(previous, width, y), y)
    # الصف لوحده مش دليل: بنتأكد إن اللي بعده كمان بيطابق، عشان ما نلحمش على صدفة.
    probe = 40
    for y in range(0, min(limit, current_rows)):
        match = index.get(row_bytes(current, width, y))
        if match is None:
            continue
        rows_to_check = min(probe, previous_rows - match, current_rows - y)
        if rows_to_check <= 0:
            continue
        if all(
            row_bytes(previous, width, match + i) == row_bytes(current, width, y + i)
            for i in range(rows_to_check)
        ):
            return match, y
    return None, None


def write_png(path, width, height, rows):
    raw = b''.join(b'\x00' + row for row in rows)

    def chunk(tag, payload):
        return (
            struct.pack('>I', len(payload))
            + tag
            + payload
            + struct.pack('>I', zlib.crc32(tag + payload) & 0xFFFFFFFF)
        )

    header = struct.pack('>IIBBBBB', width, height, 8, 2, 0, 0, 0)
    body = (
        b'\x89PNG\r\n\x1a\n'
        + chunk(b'IHDR', header)
        + chunk(b'IDAT', zlib.compress(raw, 6))
        + chunk(b'IEND', b'')
    )
    with open(path, 'wb') as out:
        out.write(body)


def main():
    shots = sys.argv[1] if len(sys.argv) > 1 else 'shots'
    size_file = os.path.join(shots, 'dashboard-size.txt')
    pages = sorted(glob.glob(os.path.join(shots, 'dashboard-page-*.bin')))
    if len(pages) < 2 or not os.path.exists(size_file):
        print('مفيش صفحات كفاية للحام (%d)' % len(pages))
        return 0

    width, height = (int(x) for x in open(size_file).read().split())
    # الحواف: شريط الحالة فوق وشريط التنقل تحت. بياخدو من متغيرات البيئة عشان
    # يتظبطو من غير ما نلمس السكربت لو المقاس اتغير.
    top_crop = int(os.environ.get('STITCH_TOP', '96'))
    bottom_crop = int(os.environ.get('STITCH_BOTTOM', '230'))
    merged = b''
    merged_rows = 0
    for index, page in enumerate(pages):
        data, rows = read_raw(page, width)
        rows = min(rows, height)
        data = crop_rows(data, width, top_crop, bottom_crop)
        rows = rows - top_crop - bottom_crop
        if index == 0:
            merged = data[:rows * width * 3]
            merged_rows = rows
            continue
        match, current_y = find_overlap(merged, merged_rows, data, rows, width)
        if match is None:
            print('لحام %d: مفيش تطابق، الصفحة اتضافت كاملة' % index)
            merged += data[:rows * width * 3]
            merged_rows += rows
            continue
        print('لحام %d: التداخل %d صف (صف الصفحة الجديدة %d)' % (index, match, current_y))
        extra = data[current_y * width * 3:rows * width * 3]
        merged += extra
        merged_rows += rows - current_y

    rows_list = [row_bytes(merged, width, y) for y in range(merged_rows)]
    out = os.path.join(shots, 'dashboard-full-page.png')
    write_png(out, width, merged_rows, rows_list)
    print('خرجت %s (%dx%d)' % (out, width, merged_rows))
    return 0


if __name__ == '__main__':
    sys.exit(main())
