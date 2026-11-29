# -*- coding: utf-8 -*-
"""
Hazmny (حزمنى) — Figma design kit generator.

Produces one SVG per screen (390x844, Arabic RTL) plus a navigation-map SVG.
Every SVG is a plain vector file that Figma imports directly
(Drag & drop, or File > Place image).

Run:  python generate_screens.py
"""

import os

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)))
SCREENS_DIR = os.path.join(OUT_DIR, "screens")

W, H = 390, 844
NAVY = "#1B3F72"
BLUE = "#2A7BE4"
GREEN = "#27B87A"
AMBER = "#F0A500"
RED = "#E84040"
BG = "#F5F7FA"
WHITE = "#FFFFFF"
INK = "#1C1C1E"
MUTED = "#6B7280"
LINE = "#E6E9EF"
ONLINE_LIGHT = "#E8F0FD"
ENV_LIGHT = "#E6F9F1"
REM_LIGHT = "#FFF8E6"
UNPAID_LIGHT = "#FDEAEA"
INST_LIGHT = "#F0ECFF"

FONT = "'Cairo','Segoe UI',Tahoma,Arial,sans-serif"


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def txt(x, y, s, size=14, color=INK, weight=400, anchor="end", opacity=1.0):
    # The UI is Arabic, so the paragraph direction is RTL. In an RTL paragraph
    # "start" is the right edge, therefore the visual anchors are mirrored here
    # (callers keep thinking in "end = right aligned").
    svg_anchor = {"end": "start", "start": "end", "middle": "middle"}[anchor]
    return (
        f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" '
        f'font-weight="{weight}" fill="{color}" text-anchor="{svg_anchor}" '
        f'direction="rtl" opacity="{opacity}">{esc(s)}</text>'
    )


def rect(x, y, w, h, r=12, fill=WHITE, stroke=None, sw=1, opacity=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return (
        f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" ry="{r}" '
        f'fill="{fill}" opacity="{opacity}"{s}/>'
    )


def circle(cx, cy, r, fill, stroke=None, sw=2, opacity=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}" opacity="{opacity}"{s}/>'


def bar(x, y, w, pct, color, h=8, track=LINE):
    # RTL: progress grows from the right edge, mirrored to the English build.
    fill_w = max(0, min(100, pct)) * w / 100.0
    return (
        rect(x, y, w, h, h / 2, track)
        + rect(x + w - fill_w, y, fill_w, h, h / 2, color)
    )


def chip(x, y, w, h, label, value, color, tint):
    return "".join([
        rect(x, y, w, h, 14, WHITE),
        rect(x + 12, y + 14, 10, 10, 3, color),
        txt(x + w - 14, y + 26, label, 11, MUTED),
        txt(x + w - 14, y + 56, value, 17, color, 700),
    ])


def badge(x_left, y, label, color, tint, size=11):
    """Small status pill; the width follows the label so text never overflows."""
    w = len(label) * 6.9 + 22
    return (
        rect(x_left, y, w, 26, 13, tint)
        + txt(x_left + w - 11, y + 18, label, size, color, 700)
    )


def appbar(title, show_gear=True, show_back=False):
    out = [rect(0, 0, W, 24, 0, NAVY), rect(0, 24, W, 56, 0, NAVY)]
    out.append(txt(W / 2, 50, title, 18, WHITE, 700, "middle"))
    if show_back:
        # RTL back arrow points to the right and sits at the leading (left) edge.
        out.append(
            f'<path d="M24,44 L31,52 L24,60" stroke="{WHITE}" stroke-width="2.4" '
            f'fill="none" stroke-linecap="round" stroke-linejoin="round"/>'
        )
    elif show_gear:
        out.append(gear(30, 52, WHITE))
    return "".join(out)


def statusbar():
    return "".join([
        txt(W - 22, 17, "9:41", 12, WHITE, 700, "end"),
        circle(W - 60, 13, 3, WHITE, opacity=0.9),
        circle(W - 48, 13, 3, WHITE, opacity=0.9),
        rect(W - 40, 9, 22, 8, 2, "none", WHITE, 1.4),
    ])


def gear(cx, cy, color):
    out = [circle(cx, cy, 7, "none", color, 2)]
    import math
    for i in range(8):
        a = math.radians(i * 45)
        out.append(circle(cx + 11 * math.cos(a), cy + 11 * math.sin(a), 2.2, color))
    return "".join(out)


EMPTY_ICON = {}


def icon(kind, cx, cy, color, size=1.0):
    if kind == "home":
        return "".join([
            f'<path d="M{cx-11},{cy+1} L{cx},{cy-10} L{cx+11},{cy+1}" stroke="{color}" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>',
            rect(cx - 8, cy + 1, 16, 10, 2, color),
        ])
    if kind == "list":
        out = []
        for i in range(3):
            yy = cy - 7 + i * 7
            out.append(circle(cx - 10, yy, 1.8, color))
            out.append(rect(cx - 5, yy - 1.5, 15, 3, 1.5, color))
        return "".join(out)
    if kind == "cart":
        return "".join([
            f'<path d="M{cx-12},{cy-8} h4 l3,11 h13 l3,-8 h-16" stroke="{color}" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>',
            circle(cx - 2, cy + 8, 2.2, color),
            circle(cx + 9, cy + 8, 2.2, color),
        ])
    if kind == "calendar":
        return "".join([
            rect(cx - 10, cy - 8, 20, 17, 3, "none", color, 2),
            rect(cx - 10, cy - 8, 20, 5, 2, color),
            rect(cx - 4, cy + 1, 3, 3, 1, color),
            rect(cx + 2, cy + 1, 3, 3, 1, color),
        ])
    if kind == "plus":
        return "".join([
            rect(cx - 9, cy - 1.5, 18, 3, 1.5, color),
            rect(cx - 1.5, cy - 9, 3, 18, 1.5, color),
        ])
    if kind == "chevron":
        return f'<path d="M{cx+3},{cy-5} L{cx-3},{cy} L{cx+3},{cy+5}" stroke="{color}" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>'
    return ""


NAV_ITEMS = [
    ("الرئيسية", "home"),
    ("الأظرف", "list"),
    ("الأون لاين", "cart"),
    ("التاريخ", "calendar"),
]


def bottom_nav(active_index):
    y = 780
    out = [rect(0, y, W, 64, 0, WHITE), rect(0, y, W, 1, 0, LINE)]
    for i, (label, kind) in enumerate(NAV_ITEMS):
        cx = W - (W / 8) - i * (W / 4)
        selected = i == active_index
        color = NAVY if selected else MUTED
        if selected:
            out.append(rect(cx - 32, y + 6, 64, 32, 16, ONLINE_LIGHT))
        out.append(icon(kind, cx, y + 22, color))
        out.append(txt(cx, y + 56, label, 11, color, 700 if selected else 400, "middle"))
    return "".join(out)


def fab(label=None, y=700):
    # RTL: the floating action button sits on the left edge.
    if label:
        w = 150
        return "".join([
            rect(16, y, w, 52, 26, BLUE),
            icon("plus", 16 + 26, y + 26, WHITE),
            txt(16 + w - 22, y + 32, label, 13, WHITE, 700),
        ])
    cx = 50
    return "".join([circle(cx, y + 26, 28, BLUE), icon("plus", cx, y + 26, WHITE)])


def screen(title, body, nav_index=None, fab_svg="", note="", show_back=False):
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">']
    parts.append(rect(0, 0, W, H, 0, BG))
    parts.append(statusbar())
    parts.append(appbar("حزمنى", show_back=show_back))
    parts.append(body)
    if fab_svg:
        parts.append(fab_svg)
    if nav_index is not None:
        parts.append(bottom_nav(nav_index))
    parts.append("</svg>")
    return "".join(parts)


def field(y, label, value, hint=None):
    out = [
        rect(16, y, 358, 64, 14, WHITE),
        txt(W - 32, y + 24, label, 11, MUTED),
        txt(W - 32, y + 48, value, 16, INK, 700),
    ]
    if hint:
        out.append(txt(32, y + 48, hint, 11, MUTED, 400, "start"))
    return "".join(out)


def envelope_row(y, name, allocated, spent, remaining, pct, color):
    out = [
        rect(16, y, 358, 74, 14, WHITE),
        txt(W - 32, y + 26, name, 14, INK, 700),
        txt(32, y + 26, remaining, 13, color, 700, "start"),
        txt(W - 32, y + 46, allocated, 11, MUTED),
        txt(W - 32, y + 62, "", 11, MUTED),
        bar(32, y + 56, 200, pct, color, 6),
        txt(244, y + 62, spent, 11, MUTED, 400, "start"),
    ]
    return "".join(out)


# --------------------------------------------------------------------------
# 01 — Dashboard
# --------------------------------------------------------------------------
def screen_dashboard():
    body = []
    # salary card
    body.append(rect(16, 96, 358, 132, 18, NAVY))
    body.append(txt(W - 34, 122, "راتب نوفمبر 2026", 12, WHITE, 400, opacity=0.85))
    body.append(txt(W - 34, 164, "8,500", 32, WHITE, 700))
    body.append(txt(W - 130, 164, "ج.م", 14, WHITE, 400, opacity=0.85))
    body.append(txt(W - 34, 190, "يوم القبض 25 · صُرف 5,270 ج.م", 11, WHITE, 400, opacity=0.85))
    body.append(rect(34, 202, 322, 8, 4, WHITE, opacity=0.25))
    body.append(rect(34, 202, 322 * 0.62, 8, 4, WHITE))

    # three summary chips
    y = 244
    body.append(chip(264, y, 110, 78, "أون لاين", "1,190", BLUE, ONLINE_LIGHT))
    body.append(chip(140, y, 110, 78, "كاش", "5,850", GREEN, ENV_LIGHT))
    body.append(chip(16, y, 110, 78, "متبقي", "1,460", AMBER, REM_LIGHT))

    # envelopes section
    body.append(txt(W - 32, 356, "الأظرف", 16, INK, 700))
    body.append(txt(32, 356, "عرض الكل", 12, BLUE, 700, "start"))
    body.append(envelope_row(372, "مصروف البيت", "مخصص 3,000", "1,800", "1,200", 60, GREEN))
    body.append(envelope_row(456, "عليا", "مخصص 1,550", "1,240", "310", 80, AMBER))
    body.append(envelope_row(540, "يونس", "مخصص 500", "200", "300", 40, GREEN))
    body.append(envelope_row(624, "المرافق", "مخصص 300", "0", "300", 0, GREEN))
    return screen("حزمنى", "".join(body), nav_index=0, fab_svg=fab())


# --------------------------------------------------------------------------
# 02 — Month setup
# --------------------------------------------------------------------------
def screen_setup():
    body = []
    body.append(txt(W - 32, 116, "شهر جديد", 20, INK, 700))
    body.append(txt(W - 32, 140, "سجّل الراتب ووزّع المبالغ على الأظرف", 12, MUTED))
    body.append(field(156, "الراتب الشهري", "8,500 ج.م"))
    body.append(field(230, "يوم القبض", "25", "بين 21 و 28"))
    body.append(rect(16, 304, 358, 52, 14, WHITE, BLUE, 1.5))
    body.append(txt(W / 2, 336, "نسخ إعدادات الشهر السابق", 13, BLUE, 700, "middle"))

    body.append(txt(W - 32, 392, "توزيع الأظرف", 15, INK, 700))
    body.append(txt(32, 392, "الإجمالي 8,000", 11, MUTED, 400, "start"))

    rows = [("مصروف البيت", "3,000"), ("عليا", "1,550"), ("يونس", "500"), ("المرافق", "300")]
    y = 408
    for name, amount in rows:
        body.append(rect(16, y, 358, 52, 12, WHITE))
        body.append(txt(W - 32, y + 32, name, 14, INK, 500))
        body.append(rect(W - 170, y + 12, 88, 28, 10, BG))
        body.append(txt(W - 170 + 76, y + 31, amount, 13, NAVY, 700, "start"))
        y += 60

    body.append(rect(16, 700, 358, 52, 16, BLUE))
    body.append(txt(W / 2, 733, "ابدأ الشهر", 15, WHITE, 700, "middle"))
    return screen("إعداد الشهر", "".join(body), nav_index=None)


# --------------------------------------------------------------------------
# 03 — Envelopes list
# --------------------------------------------------------------------------
def screen_envelopes():
    body = []
    body.append(txt(W - 32, 116, "الأظرف", 20, INK, 700))
    body.append(txt(W - 32, 140, "نوفمبر 2026", 12, MUTED))
    rows = [
        ("مصروف البيت", "3,000", "1,800", "1,200", 60, GREEN),
        ("عليا", "1,550", "1,240", "310", 80, AMBER),
        ("يونس", "500", "200", "300", 40, GREEN),
        ("المرافق", "300", "0", "300", 0, GREEN),
        ("الأقساط", "700", "700", "0", 100, RED),
    ]
    y = 156
    for name, allocated, spent, remaining, pct, color in rows:
        body.append(envelope_row(y, name, f"مخصص {allocated}", spent, remaining, pct, color))
        y += 82

    body.append(rect(16, y + 4, 358, 74, 14, "#F0F2F5"))
    body.append(txt(W - 32, y + 34, "ظرف الطوارئ", 14, MUTED, 700))
    body.append(badge(28, y + 22, "غير مفعّل", MUTED, "#E4E7EC"))
    body.append(txt(W - 32, y + 56, "المبلغ صفر — يظهر بشارة رمادية", 11, MUTED))
    return screen("الأظرف", "".join(body), nav_index=1, fab_svg=fab())


# --------------------------------------------------------------------------
# 04 — Envelope detail
# --------------------------------------------------------------------------
def screen_envelope_detail():
    body = []
    body.append(txt(W - 32, 116, "مصروف البيت", 20, INK, 700))
    body.append(txt(W - 32, 140, "نوفمبر 2026", 12, MUTED))

    body.append(rect(16, 156, 358, 120, 18, NAVY))
    body.append(txt(W - 34, 184, "المتبقي", 12, WHITE, 400, opacity=0.85))
    body.append(txt(W - 34, 218, "1,200", 28, WHITE, 700))
    body.append(txt(W - 34, 244, "من 3,000 مخصص", 11, WHITE, 400, opacity=0.8))
    body.append(rect(34, 256, 322, 8, 4, WHITE, opacity=0.25))
    body.append(rect(34 + 322 - 322 * 0.6, 256, 322 * 0.6, 8, 4, WHITE))

    body.append(txt(W - 32, 304, "المصاريف", 15, INK, 700))
    body.append(txt(32, 304, "3 عمليات", 11, MUTED, 400, "start"))

    entries = [
        ("بقالة الأسبوع", "3 نوفمبر", "450", ONLINE_LIGHT),
        ("فاكهة وخضار", "7 نوفمبر", "320", ONLINE_LIGHT),
        ("منظفات", "12 نوفمبر", "180", ONLINE_LIGHT),
    ]
    y = 312
    for desc, date, amount, tint in entries:
        body.append(rect(16, y, 358, 64, 14, WHITE))
        body.append(rect(W - 60, y + 18, 28, 28, 8, tint))
        body.append(txt(W - 100, y + 30, desc, 14, INK, 700))
        body.append(txt(W - 100, y + 50, date, 11, MUTED))
        body.append(txt(32, y + 38, amount, 15, RED, 700, "start"))
        y += 72
    return screen("تفاصيل الظرف", "".join(body), nav_index=1, fab_svg=fab("إضافة مصروف", 690), show_back=True)


# --------------------------------------------------------------------------
# 05 — Online
# --------------------------------------------------------------------------
def screen_online():
    body = []
    body.append(txt(W - 32, 116, "الأون لاين", 20, INK, 700))
    body.append(txt(W - 32, 140, "نوفمبر 2026", 12, MUTED))

    body.append(rect(16, 156, 358, 116, 18, WHITE))
    body.append(txt(W - 34, 186, "المدفوع هذا الشهر", 12, MUTED))
    body.append(txt(W - 34, 220, "3 من 5", 24, BLUE, 700))
    body.append(txt(34, 220, "1,190 ج.م", 14, INK, 700, "start"))
    body.append(bar(34, 240, 322, 60, BLUE, 8))

    items = [
        ("باقة الموبايل", "185", "مدفوع", GREEN, ENV_LIGHT),
        ("خطوط محمول", "75", "مدفوع", GREEN, ENV_LIGHT),
        ("أسماء الشاطر", "200", "مدفوع", GREEN, ENV_LIGHT),
        ("إنترنت ADSL", "400", "غير مدفوع", RED, UNPAID_LIGHT),
        ("وثيقة التأمين", "240", "غير مدفوع", RED, UNPAID_LIGHT),
    ]
    y = 292
    for name, amount, status, color, tint in items:
        body.append(rect(16, y, 358, 64, 14, WHITE))
        body.append(txt(W - 32, y + 28, name, 14, INK, 700))
        body.append(txt(W - 32, y + 48, f"{amount} ج.م", 11, MUTED))
        body.append(badge(28, y + 19, status, color, tint))
        y += 72
    return screen("الأون لاين", "".join(body), nav_index=2)


# --------------------------------------------------------------------------
# 06 — Installments
# --------------------------------------------------------------------------
def screen_installments():
    body = []
    body.append(txt(W - 32, 116, "الأقساط", 20, INK, 700))
    body.append(txt(W - 32, 140, "إجمالي شهري 896 ج.م", 12, MUTED))

    cards = [
        ("قسط فوري كاوتش", "336", "5 أشهر متبقية", 70, BLUE),
        ("قسط التكييف كارت نغم", "560", "6 أشهر متبقية", 50, GREEN),
        ("شاشة بسام", "0", "منتهي", 100, MUTED),
    ]
    y = 160
    for name, amount, left, pct, color in cards:
        body.append(rect(16, y, 358, 118, 16, WHITE))
        body.append(txt(W - 32, y + 32, name, 15, INK, 700))
        body.append(txt(W - 32, y + 60, f"{amount} ج.م / شهر", 13, color, 700))
        body.append(txt(W - 32, y + 86, left, 11, MUTED))
        body.append(bar(32, y + 100, 322, pct, color, 6))
        y += 134
    return screen("الأقساط", "".join(body), nav_index=2)


# --------------------------------------------------------------------------
# 07 — Extra expenses
# --------------------------------------------------------------------------
def screen_extra():
    body = []
    body.append(txt(W - 32, 116, "مصاريف إضافية", 20, INK, 700))
    body.append(txt(W - 32, 140, "من المتبقي", 12, MUTED))

    body.append(rect(16, 156, 358, 120, 18, REM_LIGHT))
    body.append(txt(W - 34, 188, "المتبقي من الراتب", 12, "#A06B00"))
    body.append(txt(W - 34, 226, "1,460", 30, "#A06B00", 700))
    body.append(txt(W - 34, 252, "بعد خصم الأون لاين والكاش", 11, "#A06B00"))
    body.append(txt(34, 226, "من 8,500", 13, "#A06B00", 700, "start"))

    body.append(txt(W - 32, 312, "مصاريف مسجلة", 15, INK, 700))
    items = [("حلاق", "8 نوفمبر", "120"), ("صيانة غسالة", "15 نوفمبر", "350")]
    y = 328
    for desc, date, amount in items:
        body.append(rect(16, y, 358, 64, 14, WHITE))
        body.append(txt(W - 32, y + 30, desc, 14, INK, 700))
        body.append(txt(W - 32, y + 50, date, 11, MUTED))
        body.append(txt(32, y + 38, amount, 15, RED, 700, "start"))
        y += 72
    body.append(txt(W / 2, y + 28, "لا توجد مصاريف أخرى", 12, MUTED, 400, "middle"))
    return screen("مصاريف إضافية", "".join(body), nav_index=None, fab_svg=fab())


# --------------------------------------------------------------------------
# 08 — History
# --------------------------------------------------------------------------
def screen_history():
    body = []
    body.append(txt(W - 32, 116, "التاريخ", 20, INK, 700))
    body.append(txt(W - 32, 140, "كل الشهور السابقة", 12, MUTED))

    months = [
        ("نوفمبر 2026", "8,500", "متبقي 1,460", False),
        ("أكتوبر 2026", "8,500", "متبقي 780", True),
        ("سبتمبر 2026", "8,200", "متبقي 0", True),
        ("أغسطس 2026", "8,200", "متبقي 1,120", True),
    ]
    y = 160
    for name, salary, rem, closed in months:
        body.append(rect(16, y, 358, 76, 14, WHITE))
        body.append(txt(W - 32, y + 30, name, 15, INK, 700))
        body.append(txt(W - 32, y + 52, f"الراتب {salary} · {rem}", 11, MUTED))
        if closed:
            body.append(badge(54, y + 25, "مغلق", MUTED, BG))
        body.append(icon("chevron", 34, y + 38, MUTED))
        y += 86
    body.append(txt(W / 2, y + 28, "الشهور السابقة للقراءة فقط", 11, MUTED, 400, "middle"))
    return screen("التاريخ", "".join(body), nav_index=3)


# --------------------------------------------------------------------------
# 09 — Settings
# --------------------------------------------------------------------------
def screen_settings():
    body = []
    body.append(txt(W - 32, 116, "الإعدادات", 20, INK, 700))
    body.append(txt(W - 32, 140, "حزمنى 0.1.0", 12, MUTED))

    rows = [
        ("إدارة الأظرف", "8", "list", GREEN, ENV_LIGHT),
        ("الالتزامات أون لاين", "5", "cart", BLUE, ONLINE_LIGHT),
        ("اللغة", "العربية", "home", NAVY, ONLINE_LIGHT),
        ("النسخ الاحتياطي", "", "calendar", AMBER, REM_LIGHT),
        ("عن حزمنى", "", "list", MUTED, BG),
    ]
    y = 160
    for name, value, kind, color, tint in rows:
        body.append(rect(16, y, 358, 68, 14, WHITE))
        body.append(rect(W - 64, y + 18, 32, 32, 10, tint))
        body.append(icon(kind, W - 48, y + 34, color, 0.8))
        body.append(txt(W - 78, y + 32, name, 14, INK, 700))
        if value:
            body.append(txt(W - 78, y + 52, value, 11, MUTED))
        body.append(icon("chevron", 32, y + 34, MUTED))
        y += 78
    return screen("الإعدادات", "".join(body), nav_index=None)


# --------------------------------------------------------------------------
# 00 — Navigation map
# --------------------------------------------------------------------------
def flow_map():
    FW, FH = 1240, 760
    nodes = {
        "settings": (200, 130, "الإعدادات", NAVY, WHITE),
        "dashboard": (620, 300, "الرئيسية (Dashboard)", NAVY, WHITE),
        "setup": (1040, 130, "إعداد الشهر", BLUE, WHITE),
        "online": (200, 300, "الأون لاين", BLUE, WHITE),
        "envelopes": (1040, 300, "الأظرف", GREEN, WHITE),
        "installments": (200, 470, "الأقساط", BLUE, ONLINE_LIGHT),
        "envdetail": (1040, 470, "تفاصيل الظرف", GREEN, ENV_LIGHT),
        "extra": (200, 630, "مصاريف إضافية", AMBER, REM_LIGHT),
        "history": (620, 630, "التاريخ", NAVY, WHITE),
        "monthdetail": (1040, 630, "شهر سابق (قراءة فقط)", NAVY, BG),
    }
    NW, NH = 240, 78
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{FW}" height="{FH}" viewBox="0 0 {FW} {FH}">']
    out.append(rect(0, 0, FW, FH, 0, "#FAFBFC"))
    out.append(txt(FW - 40, 52, "خريطة التنقل — حزمنى", 24, INK, 700))
    out.append(txt(FW - 40, 80, "كل سهم = انتقال بين شاشتين. المتقطع = وصول ثانوي (بطاقة أو زر عائم).", 13, MUTED))

    def border_point(cx, cy, tx, ty):
        """Where the line centre->target leaves the node's rectangle."""
        dx, dy = tx - cx, ty - cy
        if dx == 0 and dy == 0:
            return cx, cy
        sx = (NW / 2) / abs(dx) if dx else float("inf")
        sy = (NH / 2) / abs(dy) if dy else float("inf")
        s = min(sx, sy)
        return cx + dx * s, cy + dy * s

    def edge(a, b, dashed=False, label="", color="#9AA3B2"):
        ax, ay = nodes[a][0], nodes[a][1]
        bx, by = nodes[b][0], nodes[b][1]
        x1, y1 = border_point(ax, ay, bx, by)
        x2, y2 = border_point(bx, by, ax, ay)
        dash = ' stroke-dasharray="7 6"' if dashed else ""
        out.append(
            f'<path d="M{x1:.1f},{y1:.1f} L{x2:.1f},{y2:.1f}" stroke="{color}" '
            f'stroke-width="2" fill="none" marker-end="url(#arrow)"{dash}/>'
        )
        if label:
            mx, my = (x1 + x2) / 2, (y1 + y2) / 2
            w = len(label) * 6.6 + 18
            out.append(rect(mx - w / 2, my - 26, w, 21, 7, "#FAFBFC", opacity=1.0))
            out.append(txt(mx + w / 2 - 9, my - 11, label, 11, MUTED, 700))

    out.append('<defs><marker id="arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#9AA3B2"/></marker></defs>')

    edge("dashboard", "setup", label="زر إضافة شهر")
    edge("setup", "dashboard", label="بعد الحفظ")
    edge("settings", "dashboard", label="أيقونة الإعدادات")
    edge("dashboard", "online", label="شريط سفلي")
    edge("dashboard", "envelopes", label="شريط سفلي")
    edge("dashboard", "history", label="شريط سفلي")
    edge("online", "installments", dashed=True, label="بطاقة الأون لاين *")
    edge("envelopes", "envdetail", label="ضغط على ظرف")
    edge("history", "monthdetail", label="ضغط على شهر")
    edge("dashboard", "extra", dashed=True, label="بطاقة المتبقي *")

    for key, (x, y, label, fill, fg) in nodes.items():
        out.append(rect(x - NW / 2, y - NH / 2, NW, NH, 16, fill))
        out.append(txt(x + NW / 2 - 16, y + 6, label, 15, fg, 700))
        out.append(txt(x + NW / 2 - 16, y + 26, key, 10, fg, 400, opacity=0.75))

    out.append(txt(FW - 40, FH - 40, "* وصول مقترح — يحتاج تأكيد المالك", 12, AMBER, 700))
    out.append(txt(40, FH - 40, "Hazmny · design/figma", 11, MUTED, 400, "start"))
    out.append("</svg>")
    return "".join(out)


def main():
    os.makedirs(SCREENS_DIR, exist_ok=True)
    files = {
        "screens/01-dashboard.svg": screen_dashboard(),
        "screens/02-month-setup.svg": screen_setup(),
        "screens/03-envelopes.svg": screen_envelopes(),
        "screens/04-envelope-detail.svg": screen_envelope_detail(),
        "screens/05-online.svg": screen_online(),
        "screens/06-installments.svg": screen_installments(),
        "screens/07-extra.svg": screen_extra(),
        "screens/08-history.svg": screen_history(),
        "screens/09-settings.svg": screen_settings(),
        "00-navigation-map.svg": flow_map(),
    }
    for name, content in files.items():
        path = os.path.join(OUT_DIR, name.replace("/", os.sep))
        with open(path, "w", encoding="utf-8") as f:
            f.write(content)
        print("wrote", path)


if __name__ == "__main__":
    main()
