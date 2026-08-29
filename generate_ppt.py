"""Generate InputSpeak PPT — accessibility-focused, no-code, corrected examples."""

from pptx import Presentation
from pptx.util import Inches, Pt, Emu
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)

# ── Colors ──
BG_DARK   = RGBColor(0x0F, 0x17, 0x23)
BG_CARD   = RGBColor(0x1A, 0x27, 0x38)
WHITE     = RGBColor(0xFF, 0xFF, 0xFF)
LIGHT     = RGBColor(0xCC, 0xD6, 0xE0)
MUTED     = RGBColor(0x88, 0x95, 0xA5)
ORANGE    = RGBColor(0xFF, 0x9F, 0x43)
CYAN      = RGBColor(0x54, 0xA0, 0xFF)
GREEN     = RGBColor(0x2E, 0xCC, 0x71)
PINK      = RGBColor(0xFF, 0x6B, 0x8A)
PURPLE    = RGBColor(0xA2, 0x5B, 0xFB)
YELLOW    = RGBColor(0xFF, 0xD9, 0x3D)
TEAL      = RGBColor(0x1D, 0xBC, 0x9C)

# key colors
KC_A = RGBColor(0x2E, 0xCC, 0x71)  # green
KC_B = RGBColor(0x54, 0xA0, 0xFF)  # blue
KC_C = RGBColor(0xFF, 0x9F, 0x43)  # orange
KC_D = RGBColor(0xFF, 0x6B, 0x8A)  # pink
KC_E = RGBColor(0xA2, 0x5B, 0xFB)  # purple

KEY_COLORS = {"A": KC_A, "B": KC_B, "C": KC_C, "D": KC_D, "E": KC_E}
KEY_NAMES  = {"A": "拇指", "B": "食指", "C": "中指", "D": "无名指", "E": "小指"}

# ── Helpers ──

def add_bg(slide):
    bg = slide.background
    fill = bg.fill
    fill.solid()
    fill.fore_color.rgb = BG_DARK

def add_rect(slide, left, top, w, h, color, radius=None):
    shape = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE if radius else MSO_SHAPE.RECTANGLE, left, top, w, h)
    shape.fill.solid()
    shape.fill.fore_color.rgb = color
    shape.line.fill.background()
    if radius:
        shape.adjustments[0] = radius
    return shape

def add_textbox(slide, left, top, w, h, text, font_size=14, color=WHITE, bold=False, alignment=PP_ALIGN.LEFT, font_name="Microsoft YaHei"):
    txBox = slide.shapes.add_textbox(left, top, w, h)
    tf = txBox.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = text
    p.font.size = Pt(font_size)
    p.font.color.rgb = color
    p.font.bold = bold
    p.font.name = font_name
    p.alignment = alignment
    return txBox

def add_para(tf, text, font_size=14, color=WHITE, bold=False, alignment=PP_ALIGN.LEFT, space_before=Pt(4)):
    p = tf.add_paragraph()
    p.text = text
    p.font.size = Pt(font_size)
    p.font.color.rgb = color
    p.font.bold = bold
    p.font.name = "Microsoft YaHei"
    p.alignment = alignment
    p.space_before = space_before
    return p

def add_title_bar(slide, icon, title, subtitle=""):
    add_rect(slide, Inches(0), Inches(0), Inches(13.333), Inches(1.1), RGBColor(0x15, 0x21, 0x33))
    add_textbox(slide, Inches(0.8), Inches(0.15), Inches(11), Inches(0.55),
                f"{icon}  {title}", font_size=28, color=WHITE, bold=True)
    if subtitle:
        add_textbox(slide, Inches(0.8), Inches(0.65), Inches(11), Inches(0.35),
                    subtitle, font_size=13, color=MUTED)

def add_card(slide, left, top, w, h, color, title, lines, title_size=15, body_size=12):
    add_rect(slide, left, top, w, h, BG_CARD)
    add_rect(slide, left, top, w, Inches(0.06), color)  # top accent strip
    add_textbox(slide, left + Inches(0.2), top + Inches(0.15), w - Inches(0.4), Inches(0.35),
                title, font_size=title_size, color=color, bold=True)
    y = top + Inches(0.5)
    for line in lines:
        add_textbox(slide, left + Inches(0.2), y, w - Inches(0.4), Inches(0.25),
                    line, font_size=body_size, color=LIGHT)
        y += Inches(0.22)

def add_key_visual(slide, left, top, keys_pressed, label_text="", scale=1.0):
    """Draw a 5-key vertical strip, highlighting pressed keys."""
    kw, kh = Inches(0.55 * scale), Inches(0.55 * scale)
    gap = Inches(0.08 * scale)
    for i, k in enumerate(["A","B","C","D","E"]):
        y = top + i * (kh + gap)
        is_pressed = k in keys_pressed
        color = KEY_COLORS[k] if is_pressed else RGBColor(0x25, 0x35, 0x4A)
        border = KEY_COLORS[k] if is_pressed else RGBColor(0x35, 0x48, 0x60)
        shape = add_rect(slide, left, y, kw, kh, color, radius=0.08)
        shape.line.color.rgb = border
        shape.line.width = Pt(2)
        add_textbox(slide, left + Inches(0.02), y + Inches(0.02), kw - Inches(0.04), kh - Inches(0.04),
                    k, font_size=14, color=WHITE if is_pressed else MUTED, bold=True, alignment=PP_ALIGN.CENTER)
    if label_text:
        add_textbox(slide, left + kw + Inches(0.12), top + Inches(0.1), Inches(2.5), Inches(0.5),
                    label_text, font_size=11, color=WHITE, bold=True)

def make_table(slide, left, top, w, col_widths, headers, rows, header_color=ORANGE):
    """Create a styled table."""
    n_rows = len(rows) + 1
    n_cols = len(headers)
    table_shape = slide.shapes.add_table(n_rows, n_cols, left, top, w, Inches(0.38) * n_rows)
    table = table_shape.table
    for ci, cw in enumerate(col_widths):
        table.columns[ci].width = cw
    for ci, h in enumerate(headers):
        cell = table.cell(0, ci)
        cell.text = h
        for p in cell.text_frame.paragraphs:
            p.font.size = Pt(11)
            p.font.bold = True
            p.font.color.rgb = WHITE
            p.font.name = "Microsoft YaHei"
            p.alignment = PP_ALIGN.CENTER
        cell.fill.solid()
        cell.fill.fore_color.rgb = header_color
    for ri, row in enumerate(rows):
        for ci, val in enumerate(row):
            cell = table.cell(ri + 1, ci)
            cell.text = val
            for p in cell.text_frame.paragraphs:
                p.font.size = Pt(11)
                p.font.color.rgb = LIGHT
                p.font.name = "Microsoft YaHei"
                p.alignment = PP_ALIGN.CENTER
            cell.fill.solid()
            cell.fill.fore_color.rgb = BG_CARD if ri % 2 == 0 else RGBColor(0x1E, 0x2E, 0x40)
    return table_shape

def make_flow_arrow(slide, left, top, color=ORANGE):
    add_textbox(slide, left, top, Inches(0.5), Inches(0.4),
                "→", font_size=20, color=color, bold=True, alignment=PP_ALIGN.CENTER)

# ═══════════════════════════════════════════════════════════════
# SLIDE 1 — 封面
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)

# decorative gradient-like bands
add_rect(slide, Inches(0), Inches(2.8), Inches(13.333), Inches(0.08), ORANGE)
add_rect(slide, Inches(0), Inches(2.95), Inches(13.333), Inches(0.04), CYAN)

add_textbox(slide, Inches(1.5), Inches(0.6), Inches(10), Inches(0.7),
            "🗣️  让不能说话的人「说」出来", font_size=22, color=MUTED, alignment=PP_ALIGN.CENTER)
add_textbox(slide, Inches(1.5), Inches(1.4), Inches(10), Inches(1.2),
            "五键和弦拼音输入法", font_size=48, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
add_textbox(slide, Inches(1.5), Inches(3.2), Inches(10), Inches(0.7),
            "InputSpeak — 只需 5 个按键，就能打出所有汉字，让手机替你说出来", font_size=18, color=LIGHT, alignment=PP_ALIGN.CENTER)

tags = ["♿ 语言障碍辅助", "🎵 五键和弦输入", "🗣️ TTS 语音朗读", "📱 Android 应用"]
for i, t in enumerate(tags):
    x = Inches(2.5 + i * 2.2)
    add_rect(slide, x, Inches(4.3), Inches(1.9), Inches(0.45), BG_CARD, radius=0.06)
    add_textbox(slide, x, Inches(4.33), Inches(1.9), Inches(0.4),
                t, font_size=13, color=CYAN, alignment=PP_ALIGN.CENTER)

# 5-key strip visual
for i, (k, c) in enumerate([("A",KC_A),("B",KC_B),("C",KC_C),("D",KC_D),("E",KC_E)]):
    x = Inches(5.8)
    y = Inches(5.2) + i * Inches(0.38)
    add_rect(slide, x, y, Inches(0.4), Inches(0.32), c, radius=0.06)
    add_textbox(slide, x, y, Inches(0.4), Inches(0.32),
                k, font_size=13, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x + Inches(0.5), y, Inches(2), Inches(0.32),
                KEY_NAMES[k], font_size=11, color=MUTED)

add_textbox(slide, Inches(1.5), Inches(7.0), Inches(10), Inches(0.3),
            "适用于失语症、渐冻症、脑瘫、喉切除术后等语言障碍人群", font_size=12, color=MUTED, alignment=PP_ALIGN.CENTER)


# ═══════════════════════════════════════════════════════════════
# SLIDE 2 — 目录
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "📖", "内容导航", "CONTENTS")

items = [
    ("01", "为什么要做这个？", "语言障碍人群的沟通困境与解决思路"),
    ("02", "拼音可以拆开吗？", "声母 · 介音 · 韵母 · 声调 —— 一个音节的四个零件"),
    ("03", "五个键怎么打出所有字？", "31 种按键组合（和弦）的由来"),
    ("04", "第一步：声母怎么按？", "22 个声母 × 按键组合，按发音部位分组记忆"),
    ("05", "第二步~第四步：介音→韵母→声调", "四步拼出一个完整音节"),
    ("06", "手把手实操：从单字到句子", "含/不含介音、零声母、轻声……各种情况全覆盖"),
    ("07", "跟其他输入法比一比", "5 键 vs 26 键 vs 9 键，为什么 5 键更适合特殊人群"),
    ("08", "未来还能更厉害吗？", "按键简化 · 物理键盘 · 无障碍调用 · AI 智能输入"),
    ("09", "总结", "核心优势与适用场景"),
]
for i, (num, title, desc) in enumerate(items):
    col = i % 3
    row = i // 3
    x = Inches(0.8) + col * Inches(4.0)
    y = Inches(1.6) + row * Inches(1.85)
    add_rect(slide, x, y, Inches(3.6), Inches(1.55), BG_CARD, radius=0.06)
    add_textbox(slide, x + Inches(0.2), y + Inches(0.15), Inches(0.5), Inches(0.4),
                num, font_size=22, color=ORANGE, bold=True)
    add_textbox(slide, x + Inches(0.7), y + Inches(0.18), Inches(2.6), Inches(0.4),
                title, font_size=17, color=WHITE, bold=True)
    add_textbox(slide, x + Inches(0.7), y + Inches(0.65), Inches(2.6), Inches(0.7),
                desc, font_size=12, color=MUTED)


# ═══════════════════════════════════════════════════════════════
# SLIDE 3 — 为什么要做这个？
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "💡", "为什么要做这个？", "为语言障碍人群打开一扇「说话」的窗")

# problem
add_card(slide, Inches(0.8), Inches(1.5), Inches(5.5), Inches(2.3), PINK,
         "❌ 他们面临的困境", [
             "失语症、渐冻症(ALS)、脑瘫、喉切除……",
             "无法用声音表达自己",
             "现有的沟通方式：写字板太慢，眼动仪太贵",
             "普通键盘 26 键太小，手指不灵活按不准",
         ], title_size=16, body_size=12)

# solution
add_card(slide, Inches(6.8), Inches(1.5), Inches(5.5), Inches(2.3), GREEN,
         "✅ 我们的解决方案", [
             "把 26 键缩小到 5 个大大的按键",
             "单手就能操作，手指不需要精确移动",
             "像弹钢琴一样，同时按多个键 = 一个音",
             "打完自动朗读 —— 手机替你「说」出来",
         ], title_size=16, body_size=12)

# how it works simple
add_rect(slide, Inches(0.8), Inches(4.3), Inches(11.7), Inches(2.6), BG_CARD, radius=0.06)
add_textbox(slide, Inches(1.2), Inches(4.5), Inches(10), Inches(0.4),
            "🔄  从「想说的话」到「听到声音」—— 只需四步", font_size=18, color=WHITE, bold=True)

steps = [
    ("💭", "脑子里\n想说的话", "想到要说的词\n比如「你好」"),
    ("👆", "手指按键\n5 键组合", "按 4 次和弦\n分别打出 ni / hao"),
    ("🔤", "自动转换\n成汉字", "拼音→汉字\nni3→你, hao3→好"),
    ("🔊", "手机朗读\n出声", "TTS 引擎\n大声朗读「你好」"),
]
for i, (icon, title, desc) in enumerate(steps):
    x = Inches(1.2) + i * Inches(2.85)
    add_textbox(slide, x, Inches(5.05), Inches(2.5), Inches(0.4),
                f"{icon}  {title}", font_size=15, color=ORANGE, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x, Inches(5.75), Inches(2.5), Inches(0.6),
                desc, font_size=12, color=LIGHT, alignment=PP_ALIGN.CENTER)
    if i < 3:
        make_flow_arrow(slide, x + Inches(2.55), Inches(5.15), CYAN)


# ═══════════════════════════════════════════════════════════════
# SLIDE 4 — 拼音可以拆开吗？
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🧩", "拼音可以拆开吗？", "每个汉字的拼音 = 声母 + 介音 + 韵母 + 声调（四个零件拼出一个字）")

add_textbox(slide, Inches(0.8), Inches(1.4), Inches(11), Inches(0.4),
            "就像搭乐高积木 🧱 —— 把拼音拆成 4 个小零件，每个零件用一个按键组合来表示，然后拼起来！", font_size=14, color=MUTED)

# 4 components
comps = [
    (ORANGE, "① 声母", "开头的辅音", "b p m f  d t n l\ng k h  j q x\nzh ch sh r  z c s\n（共 22 个，含零声母）"),
    (CYAN, "② 介音", "过渡音\n（可有可无）", "i 介音\nu 介音\nü 介音\n无介音（开口呼）\n（共 4 种情况）"),
    (GREEN, "③ 韵母", "核心元音\n+ 韵尾", "a o e i u\nai ei ao ou\nan en in un ün\nang eng ong ing\ner 等（约 20 种）"),
    (PURPLE, "④ 声调", "音高的\n高低变化", "一声 ˉ（阴平）\n二声 ˊ（阳平）\n三声 ˇ（上声）\n四声 ˋ（去声）\n轻声 ˙\n（共 5 种）"),
]
for i, (color, title, subtitle, desc) in enumerate(comps):
    x = Inches(0.5) + i * Inches(3.15)
    add_rect(slide, x, Inches(2.1), Inches(2.9), Inches(3.2), BG_CARD, radius=0.06)
    add_rect(slide, x, Inches(2.1), Inches(2.9), Inches(0.06), color)
    add_textbox(slide, x + Inches(0.15), Inches(2.3), Inches(2.6), Inches(0.35),
                title, font_size=17, color=color, bold=True)
    add_textbox(slide, x + Inches(0.15), Inches(2.7), Inches(2.6), Inches(0.3),
                subtitle, font_size=11, color=MUTED)
    add_textbox(slide, x + Inches(0.15), Inches(3.2), Inches(2.6), Inches(1.8),
                desc, font_size=12, color=LIGHT)

# example: zhuang
add_rect(slide, Inches(0.8), Inches(5.6), Inches(11.7), Inches(1.5), BG_CARD, radius=0.06)
add_textbox(slide, Inches(1.2), Inches(5.7), Inches(10), Inches(0.35),
            "📝  举个例子：「庄」= zhuang", font_size=17, color=WHITE, bold=True)

ex_steps = [
    ("声母", "zh", "CD", ORANGE),
    ("介音", "u", "C 键", CYAN),
    ("韵母", "ang", "CD", GREEN),
    ("声调", "一声 ˉ", "A 键", PURPLE),
]
for i, (part, val, chord, color) in enumerate(ex_steps):
    x = Inches(1.2) + i * Inches(2.9)
    add_rect(slide, x, Inches(6.2), Inches(2.6), Inches(0.7), color, radius=0.06)
    add_textbox(slide, x + Inches(0.1), Inches(6.22), Inches(2.4), Inches(0.22),
                f"{part}：{val}", font_size=14, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x + Inches(0.1), Inches(6.48), Inches(2.4), Inches(0.22),
                f"按键：{chord}", font_size=12, color=RGBColor(0xFF, 0xFF, 0xFF), alignment=PP_ALIGN.CENTER)
    if i < 3:
        make_flow_arrow(slide, x + Inches(2.7), Inches(6.3), WHITE)


# ═══════════════════════════════════════════════════════════════
# SLIDE 5 — 五个键怎么打出所有字？
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🎯", "五个键怎么打出所有字？", "同时按下多个键 = 一个「和弦」— 就像弹钢琴 🎹")

# left: key visual + explain
add_textbox(slide, Inches(0.8), Inches(1.4), Inches(5), Inches(0.35),
            "👆  五个按键的布局", font_size=17, color=WHITE, bold=True)

for i, (k, c, name) in enumerate([("A",KC_A,"拇指"),("B",KC_B,"食指"),("C",KC_C,"中指"),("D",KC_D,"无名指"),("E",KC_E,"小指")]):
    y = Inches(1.95) + i * Inches(0.65)
    add_rect(slide, Inches(1.2), y, Inches(0.65), Inches(0.52), c, radius=0.08)
    add_textbox(slide, Inches(1.2), y, Inches(0.65), Inches(0.52),
                k, font_size=18, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, Inches(2.1), y + Inches(0.06), Inches(3.5), Inches(0.4),
                f"{name}负责  —  按 {k} 键", font_size=14, color=LIGHT)

add_textbox(slide, Inches(0.8), Inches(5.4), Inches(5), Inches(0.35),
            "💡  什么是「和弦」？", font_size=17, color=WHITE, bold=True)
add_textbox(slide, Inches(0.8), Inches(5.8), Inches(5.5), Inches(0.8),
            "就像弹钢琴同时按下 do+mi+sol 三个键发出和弦音。\n在这里，同时按 C 键和 D 键 = 一个和弦，代表声母「zh」。\n先后按不算哦！必须手指同时按下。", font_size=13, color=MUTED)

# right: 31 chords table
add_rect(slide, Inches(6.5), Inches(1.4), Inches(6.2), Inches(5.5), BG_CARD, radius=0.06)
add_textbox(slide, Inches(6.8), Inches(1.55), Inches(5), Inches(0.35),
            "📊  31 种按键组合（和弦）", font_size=16, color=ORANGE, bold=True)

make_table(slide, Inches(6.8), Inches(2.05), Inches(5.6),
           [Inches(1.8), Inches(1.4), Inches(2.4)],
           ["同时按下几个键", "有多少种", "举例"],
           [
               ("按 1 个键", "5 种", "A   B   C   D   E"),
               ("按 2 个键", "10 种", "AB  AC  AD  AE  BC  BD\nBE  CD  CE  DE"),
               ("按 3 个键", "10 种", "ABC ABD ABE ACD ACE\nADE BCD BCE BDE CDE"),
               ("按 4 个键", "5 种", "ABCD  ABCE  ABDE\nACDE  BCDE"),
               ("按 5 个键", "1 种", "ABCDE（全按）"),
               ("合计", "31 种", "足够覆盖所有拼音组件！"),
           ], CYAN)

add_textbox(slide, Inches(6.8), Inches(5.95), Inches(5.6), Inches(0.7),
            "31 种组合 ＞ 22 声母 + 4 介音 + 20 韵母 + 5 声调 = 51 个组件\n解决思路：分步输入！同一个和弦在不同步骤代表不同东西。\n就像键盘上的同一个键，在拼音模式打字母，在游戏模式开火。", font_size=12, color=MUTED)


# ═══════════════════════════════════════════════════════════════
# SLIDE 6 — 声母编码
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🗣️", "第一步：声母怎么按？", "22 个声母分 6 组，按发音部位记忆")

groups = [
    (GREEN,  "👄 唇音组", "用嘴唇发音", [
        ("A", "b (玻)"), ("B", "p (坡)"), ("AB", "m (摸)"), ("C", "f (佛)"),
    ], "嘴唇碰一下 = 单键\n鼻子出气 = 双键 (m)"),
    (CYAN,   "👅 舌尖组", "舌尖抵住上颚", [
        ("D", "d (得)"), ("E", "t (特)"), ("AD", "n (呢)"), ("AE", "l (了)"),
    ], "舌尖弹一下 = 单键\n鼻音/边音 = 双键"),
    (ORANGE, "🔊 舌根组", "舌根抬起", [
        ("BD", "g (哥)"), ("BE", "k (科)"), ("DE", "h (喝)"),
    ], "舌根音都是双键"),
    (PINK,   "🎯 舌面组", "舌面接近上颚\n（三键组）", [
        ("ABC", "j (基)"), ("ABD", "q (七)"), ("ABE", "x (西)"),
    ], "舌面音全用三键\nA+B 固定 + 第三个键区分"),
    (PURPLE, "🌀 翘舌组", "舌尖翘起", [
        ("CD", "zh (知)"), ("CE", "ch (吃)"), ("CDE", "sh (师)"), ("BCD", "r (日)"),
    ], "翘舌音核心是 C 和 D\nsh = C+D+E 三键"),
    (YELLOW, "🍃 平舌组", "舌尖平放", [
        ("AC", "z (资)"), ("BC", "c (雌)"), ("ACE", "s (思)"),
    ], "平舌音核心是 C\ns = A+C+E 三键"),
]

for i, (color, title, subtitle, mappings, tip) in enumerate(groups):
    col = i % 3
    row = i // 3
    x = Inches(0.5) + col * Inches(4.2)
    y = Inches(1.45) + row * Inches(2.85)
    add_rect(slide, x, y, Inches(3.9), Inches(2.55), BG_CARD, radius=0.06)
    add_rect(slide, x, y, Inches(3.9), Inches(0.05), color)
    add_textbox(slide, x + Inches(0.15), y + Inches(0.12), Inches(2.5), Inches(0.3),
                title, font_size=14, color=color, bold=True)
    add_textbox(slide, x + Inches(2.7), y + Inches(0.12), Inches(1.1), Inches(0.3),
                subtitle, font_size=10, color=MUTED, alignment=PP_ALIGN.RIGHT)

    for j, (chord, shengmu) in enumerate(mappings):
        cx = x + Inches(0.15) + (j % 2) * Inches(1.85)
        cy = y + Inches(0.55) + (j // 2) * Inches(0.42)
        # key visual mini
        for ki, k in enumerate("ABCDE"):
            kx = cx + ki * Inches(0.24) + Inches(0.1)
            ky = cy + Inches(0.02)
            is_p = k in chord
            add_rect(slide, kx, ky, Inches(0.2), Inches(0.2),
                     KEY_COLORS[k] if is_p else RGBColor(0x25, 0x35, 0x4A), radius=0.03)
            add_textbox(slide, kx, ky, Inches(0.2), Inches(0.2),
                        k, font_size=7, color=WHITE if is_p else RGBColor(0x40,0x55,0x70),
                        bold=True, alignment=PP_ALIGN.CENTER)
        add_textbox(slide, cx + Inches(1.3), cy, Inches(1.5), Inches(0.2),
                    shengmu, font_size=12, color=LIGHT)

    add_textbox(slide, x + Inches(0.15), y + Inches(1.65), Inches(3.6), Inches(0.7),
                f"💡 {tip}", font_size=10, color=MUTED)

# zero initial callout
add_rect(slide, Inches(0.5), Inches(7.0), Inches(12.3), Inches(0.35), RGBColor(0x1E, 0x2E, 0x40), radius=0.04)
add_textbox(slide, Inches(0.7), Inches(7.0), Inches(11.5), Inches(0.35),
            "⭐ 零声母（如「啊」「一」「五」等没有辅音开头的字）：同时按 A+D+E 三个键", font_size=12, color=YELLOW, bold=True)


# ═══════════════════════════════════════════════════════════════
# SLIDE 7 — 介音 + 韵母 + 声调
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🎶", "第二步~第四步：介音 → 韵母 → 声调", "每一步都很简单，三个步骤拼完一个字的发音")

# ---- 介音 ----
add_textbox(slide, Inches(0.8), Inches(1.4), Inches(4), Inches(0.35),
            "第二步：选介音（四选一）", font_size=17, color=CYAN, bold=True)

medial_info = [
    (KC_A, "按 A", "开口呼\n（无介音）", "大多数音节\n如 ba、ge、zhi、hao"),
    (KC_B, "按 B", "i 介音\n（齐齿呼）", "如 jia、xie、tian\nqiang、bing"),
    (KC_C, "按 C", "u 介音\n（合口呼）", "如 gua、hui、duan\nzhuang、chun"),
    (KC_D, "按 D", "ü 介音\n（撮口呼）", "如 lüe、juan、xun\nnüe、yue"),
]
for i, (kc, key, mname, examples) in enumerate(medial_info):
    x = Inches(0.5) + i * Inches(3.2)
    add_rect(slide, x, Inches(1.9), Inches(2.95), Inches(1.6), BG_CARD, radius=0.06)
    add_rect(slide, x + Inches(1.0), Inches(1.95), Inches(0.55), Inches(0.55), kc, radius=0.06)
    add_textbox(slide, x + Inches(1.0), Inches(1.95), Inches(0.55), Inches(0.55),
                key, font_size=16, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x + Inches(0.1), Inches(2.6), Inches(2.7), Inches(0.3),
                mname, font_size=13, color=kc, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x + Inches(0.15), Inches(2.9), Inches(2.6), Inches(0.5),
                examples, font_size=11, color=MUTED, alignment=PP_ALIGN.CENTER)

# ---- 韵母 ----
add_textbox(slide, Inches(0.8), Inches(3.75), Inches(4), Inches(0.35),
            "第三步：选韵母（常用约 20 种）", font_size=17, color=GREEN, bold=True)

rhyme_groups = [
    ("单韵母", [("A=a",KC_A),("B=o",KC_B),("C=e",KC_C),("D=i",KC_D),("E=u",KC_E)]),
    ("复韵母", [("BD=ai",CYAN),("BE=ei",CYAN),("DE=ao",CYAN),("CDE=ou",CYAN)]),
    ("鼻韵母", [("AB=an",PINK),("AC=en",PINK),("BC=in",PINK),("CD=ang",PINK),("CE=eng",PINK),("BCD=ong",PINK)]),
    ("特殊", [("ABCD=er",PURPLE),("ABCE=-i",PURPLE)]),
]
for gi, (gname, items) in enumerate(rhyme_groups):
    y = Inches(4.25) + gi * Inches(0.48)
    add_textbox(slide, Inches(0.8), y, Inches(1.1), Inches(0.3),
                gname, font_size=12, color=GREEN, bold=True)
    for ji, (label, color) in enumerate(items):
        x = Inches(1.9) + ji * Inches(2.2)
        add_rect(slide, x, y, Inches(2.0), Inches(0.3), BG_CARD, radius=0.04)
        add_textbox(slide, x + Inches(0.05), y, Inches(1.9), Inches(0.3),
                    label, font_size=11, color=color, alignment=PP_ALIGN.CENTER)

# ---- 声调 ----
add_textbox(slide, Inches(0.8), Inches(6.3), Inches(4), Inches(0.35),
            "第四步：选声调（五选一）", font_size=17, color=PURPLE, bold=True)

tones = [
    (KC_A, "A → 一声 ˉ", "阴平（高而平）"),
    (KC_B, "B → 二声 ˊ", "阳平（往上升）"),
    (KC_C, "C → 三声 ˇ", "上声（先降后升）"),
    (KC_D, "D → 四声 ˋ", "去声（往下降）"),
    (KC_E, "E → 轻声 ˙", "轻声（又轻又短）"),
]
for i, (kc, tlabel, tdesc) in enumerate(tones):
    x = Inches(0.5) + i * Inches(2.5)
    add_rect(slide, x, Inches(6.8), Inches(2.3), Inches(0.55), kc, radius=0.06)
    add_textbox(slide, x, Inches(6.82), Inches(2.3), Inches(0.25),
                tlabel, font_size=14, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x, Inches(7.08), Inches(2.3), Inches(0.2),
                tdesc, font_size=10, color=RGBColor(0xFF,0xFF,0xFF), alignment=PP_ALIGN.CENTER)


# ═══════════════════════════════════════════════════════════════
# SLIDE 8 — 手把手实操 (1)
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🤲", "手把手实操（一）：各种类型的字怎么打", "无介音 · 有介音 · 零声母 · 轻声 — 全覆盖")

# We'll do 4 examples in 2x2 grid
examples = [
    # (title, emoji, steps: [(stage, chord, meaning, screen)], summary, color)
    ("「中」zhōng（无介音）", "🏠", [
        ("① 声母", "C + D", "→ zh", "zh"),
        ("② 介音", "A（开口呼）", "→ 无介音", "zh"),
        ("③ 韵母", "B + C + D", "→ ong", "zhong"),
        ("④ 声调", "A", "→ 一声 ˉ", "zhong1 ✅"),
    ], "CD → A → BCD → A", ORANGE),
    ("「国」guó（有 u 介音）", "🇨🇳", [
        ("① 声母", "B + D", "→ g", "g"),
        ("② 介音", "C（合口呼）", "→ u", "g"),
        ("③ 韵母", "B", "→ uo", "guo"),
        ("④ 声调", "B", "→ 二声 ˊ", "guo2 ✅"),
    ], "BD → C → B → B", CYAN),
    ("「啊」ā（零声母）", "😮", [
        ("① 声母", "A + D + E", "→ 零声母", "(空)"),
        ("② 介音", "A（开口呼）", "→ 无介音", "(空)"),
        ("③ 韵母", "A", "→ a", "a"),
        ("④ 声调", "A", "→ 一声 ˉ", "a1 ✅"),
    ], "ADE → A → A → A", GREEN),
    ("「的」de（轻声）", "💬", [
        ("① 声母", "D", "→ d", "d"),
        ("② 介音", "A（开口呼）", "→ 无介音", "d"),
        ("③ 韵母", "C", "→ e", "de"),
        ("④ 声调", "E", "→ 轻声 ˙", "de5 ✅"),
    ], "D → A → C → E", PINK),
]
for i, (title, emoji, steps, summary, color) in enumerate(examples):
    col = i % 2
    row = i // 2
    x = Inches(0.5) + col * Inches(6.3)
    y = Inches(1.4) + row * Inches(2.95)
    add_rect(slide, x, y, Inches(6.0), Inches(2.7), BG_CARD, radius=0.06)
    add_rect(slide, x, y, Inches(6.0), Inches(0.05), color)
    add_textbox(slide, x + Inches(0.2), y + Inches(0.1), Inches(5.5), Inches(0.35),
                f"{emoji}  {title}", font_size=16, color=color, bold=True)

    for j, (stage, chord, meaning, screen) in enumerate(steps):
        sx = x + Inches(0.2) + j * Inches(1.4)
        sy = y + Inches(0.55)
        add_textbox(slide, sx, sy, Inches(1.3), Inches(0.2),
                    stage, font_size=10, color=color, bold=True, alignment=PP_ALIGN.CENTER)
        add_textbox(slide, sx, sy + Inches(0.22), Inches(1.3), Inches(0.22),
                    chord, font_size=10, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
        add_textbox(slide, sx, sy + Inches(0.44), Inches(1.3), Inches(0.2),
                    meaning, font_size=9, color=MUTED, alignment=PP_ALIGN.CENTER)
        add_textbox(slide, sx, sy + Inches(0.62), Inches(1.3), Inches(0.2),
                    f"屏幕：{screen}", font_size=9, color=LIGHT, alignment=PP_ALIGN.CENTER)

    # summary
    add_rect(slide, x + Inches(0.2), y + Inches(1.85), Inches(5.5), Inches(0.55), RGBColor(0x15, 0x23, 0x35), radius=0.04)
    add_textbox(slide, x + Inches(0.4), y + Inches(1.9), Inches(5), Inches(0.45),
                f"按键流程：{summary}    四步完成，屏幕即显示拼音！", font_size=12, color=YELLOW)


# ═══════════════════════════════════════════════════════════════
# SLIDE 9 — 手把手实操 (2) — more examples
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🤲", "手把手实操（二）：更多练习", "多练几个字就熟了！")

more_examples = [
    ("「雪」xuě\n（ü 介音）", PINK,
     [("① 声母", "A+B+E → x"), ("② 介音", "D → ü"), ("③ 韵母", "C → üe"), ("④ 声调", "C → 三声")],
     "ABE → D → C → C"),
    ("「天」tiān\n（i 介音）", CYAN,
     [("① 声母", "E → t"), ("② 介音", "B → i"), ("③ 韵母", "A+B → ian"), ("④ 声调", "A → 一声")],
     "E → B → AB → A"),
    ("「庄」zhuāng\n（u 介音）", GREEN,
     [("① 声母", "C+D → zh"), ("② 介音", "C → u"), ("③ 韵母", "C+D → uang"), ("④ 声调", "A → 一声")],
     "CD → C → CD → A"),
    ("「云」yún\n（零声母+ü）", PURPLE,
     [("① 声母", "A+D+E → 零声母"), ("② 介音", "D → ü"), ("③ 韵母", "A+E → ün"), ("④ 声调", "B → 二声")],
     "ADE → D → AE → B"),
    ("「晚」wǎn\n（零声母+u）", ORANGE,
     [("① 声母", "A+D+E → 零声母"), ("② 介音", "C → u"), ("③ 韵母", "A+B → uan"), ("④ 声调", "C → 三声")],
     "ADE → C → AB → C"),
    ("「二」èr\n（特殊韵母）", TEAL,
     [("① 声母", "A+D+E → 零声母"), ("② 介音", "A → 开口呼"), ("③ 韵母", "A+B+C+D → er"), ("④ 声调", "D → 四声")],
     "ADE → A → ABCD → D"),
]
for i, (title, color, steps, summary) in enumerate(more_examples):
    col = i % 3
    row = i // 3
    x = Inches(0.4) + col * Inches(4.2)
    y = Inches(1.4) + row * Inches(2.85)
    add_rect(slide, x, y, Inches(3.95), Inches(2.6), BG_CARD, radius=0.06)
    add_rect(slide, x, y, Inches(3.95), Inches(0.05), color)
    add_textbox(slide, x + Inches(0.15), y + Inches(0.1), Inches(3.6), Inches(0.6),
                title, font_size=14, color=color, bold=True, alignment=PP_ALIGN.CENTER)

    for j, (stage, detail) in enumerate(steps):
        add_textbox(slide, x + Inches(0.2), y + Inches(0.8) + j * Inches(0.32),
                    Inches(3.5), Inches(0.28),
                    f"{stage}  {detail}", font_size=12, color=LIGHT if j == 0 else MUTED)

    add_rect(slide, x + Inches(0.15), y + Inches(2.08), Inches(3.65), Inches(0.38), RGBColor(0x15, 0x23, 0x35), radius=0.04)
    add_textbox(slide, x + Inches(0.3), y + Inches(2.1), Inches(3.3), Inches(0.35),
                f"流程：{summary}", font_size=12, color=YELLOW, alignment=PP_ALIGN.CENTER)


# ═══════════════════════════════════════════════════════════════
# SLIDE 10 — "你好世界" 完整流程
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "📝", "完整句子实操：「你好世界」", "NI HAO SHI JIE — 四个字，十六步，完整演示")

add_textbox(slide, Inches(0.8), Inches(1.3), Inches(11), Inches(0.3),
            "下面是「你好世界」四个字每一步的按键方式。跟着做一遍，你就完全掌握了！", font_size=13, color=MUTED)

# big table
make_table(slide, Inches(0.8), Inches(1.8), Inches(11.7),
           [Inches(1.3), Inches(2.5), Inches(2.5), Inches(2.5), Inches(2.9)],
           ["步骤", "你 (nǐ)", "好 (hǎo)", "世 (shì)", "界 (jiè)"],
           [
               ("① 声母", "n = A + D", "h = D + E", "sh = C + D + E", "j = A + B + C"),
               ("② 介音", "开口呼 → 按 A", "开口呼 → 按 A", "开口呼 → 按 A", "i 介音 → 按 B"),
               ("③ 韵母", "i = D", "ao = D + E", "-i = A+B+C+E", "ie = C（i+C → ie）"),
               ("④ 声调", "三声 ˇ → 按 C", "三声 ˇ → 按 C", "四声 ˋ → 按 D", "四声 ˋ → 按 D"),
           ], ORANGE)

# visual flow per character
add_textbox(slide, Inches(0.8), Inches(4.2), Inches(12), Inches(0.35),
            "👆  每个字的完整按键流程（一行就是一整套按键顺序）", font_size=15, color=WHITE, bold=True)

chars = [
    ("你", [("A","D"),("A",),("D",),("C",)], KC_A),
    ("好", [("D","E"),("A",),("D","E"),("C",)], KC_B),
    ("世", [("C","D","E"),("A",),("A","B","C","E"),("D",)], KC_C),
    ("界", [("A","B","C"),("B",),("C",),("D",)], KC_D),
]
for ci, (ch, chords, color) in enumerate(chars):
    x = Inches(0.8) + ci * Inches(3.0)
    add_textbox(slide, x, Inches(4.65), Inches(2.6), Inches(0.3),
                f"「{ch}」", font_size=18, color=color, bold=True, alignment=PP_ALIGN.CENTER)

    stage_names = ["声母", "介音", "韵母", "声调"]
    for si, chord_set in enumerate(chords):
        sx = x + si * Inches(0.65)
        sy = Inches(5.05)
        chord_str = "+".join(chord_set)
        # tiny key visual
        for ki, k in enumerate("ABCDE"):
            kx = sx + ki * Inches(0.1) + Inches(0.02)
            ky = sy + Inches(0.0)
            is_p = k in chord_set
            add_rect(slide, kx, ky, Inches(0.09), Inches(0.09),
                     KEY_COLORS[k] if is_p else RGBColor(0x20, 0x30, 0x45), radius=0.02)
        add_textbox(slide, sx, sy + Inches(0.12), Inches(0.6), Inches(0.18),
                    chord_str, font_size=8, color=WHITE, alignment=PP_ALIGN.CENTER)
        add_textbox(slide, sx, sy + Inches(0.28), Inches(0.6), Inches(0.15),
                    stage_names[si], font_size=7, color=MUTED, alignment=PP_ALIGN.CENTER)

add_rect(slide, Inches(0.8), Inches(5.9), Inches(11.7), Inches(1.3), BG_CARD, radius=0.06)
add_textbox(slide, Inches(1.2), Inches(6.0), Inches(10), Inches(0.3),
            "🎯  最终效果", font_size=16, color=YELLOW, bold=True)

result_steps = [
    "手指按键 16 次（4 字 × 4 步），屏幕显示：ni3 hao3 shi4 jie4",
    "系统自动查表：ni3→你，hao3→好，shi4→世，jie4→界",
    "TTS 语音引擎朗读：「你好世界」— 手机替你大声说出来！🗣️",
]
for i, rs in enumerate(result_steps):
    add_textbox(slide, Inches(1.2), Inches(6.35) + i * Inches(0.28), Inches(10), Inches(0.28),
                f"  {i+1}. {rs}", font_size=13, color=LIGHT)


# ═══════════════════════════════════════════════════════════════
# SLIDE 11 — 对比
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "📊", "跟其他输入法比一比", "为什么 5 键更适合语言障碍人群？")

make_table(slide, Inches(0.8), Inches(1.6), Inches(11.7),
           [Inches(2.0), Inches(1.8), Inches(2.5), Inches(2.2), Inches(3.2)],
           ["输入法", "按键数量", "每字平均操作", "上手难度", "为什么不适合 / 适合障碍人群"],
           [
               ("QWERTY 全拼", "26 键", "3.5~4.5 次按键", "⭐ 简单", "按键太小太密，手指不灵活的人\n按不准；需要双手精确操作"),
               ("九宫格 T9", "9 键", "3~5 次 + 选字", "⭐ 简单", "键虽少了但仍有 9 个，且需要\n在候选框中滑动选字，操作复杂"),
               ("双拼", "26 键", "2 次 + 选字", "⭐⭐⭐ 中等", "仍需全键盘，且需记忆韵母映射\n对认知有要求，不适合所有人群"),
               ("五笔", "25 键", "1~3 次 + 选字", "⭐⭐⭐⭐⭐ 很难", "需要拆字+背字根，学习成本极高\n对语言障碍人群完全不友好"),
               ("本方案 ✅", "5 键", "3~4 次按键", "⭐⭐⭐ 中等", "按键大、数量少、单手操作\n打完后自动朗读，无需看屏幕"),
           ], ORANGE)

# highlight boxes
highlights = [
    ("5 键 vs 26 键", "按键面积扩大 5 倍\n手指不需要精确移动", GREEN),
    ("无需选字", "自动匹配最常用汉字\n减少一步操作", CYAN),
    ("自动朗读", "打完即说\n不需要额外操作", PINK),
    ("单手操作", "手机平放桌面\n一只手就能完成", PURPLE),
]
for i, (title, desc, color) in enumerate(highlights):
    x = Inches(0.8) + i * Inches(3.1)
    add_rect(slide, x, Inches(5.5), Inches(2.8), Inches(1.6), BG_CARD, radius=0.06)
    add_rect(slide, x, Inches(5.5), Inches(2.8), Inches(0.05), color)
    add_textbox(slide, x + Inches(0.15), Inches(5.65), Inches(2.5), Inches(0.35),
                f"✅ {title}", font_size=15, color=color, bold=True)
    add_textbox(slide, x + Inches(0.15), Inches(6.1), Inches(2.5), Inches(0.7),
                desc, font_size=13, color=LIGHT)


# ═══════════════════════════════════════════════════════════════
# SLIDE 12 — 未来优化 (上)
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🚀", "未来还能更厉害吗？（上）", "按键简化 · 5 键物理键盘 · 无障碍权限随时调用")

# 1: key simplification
add_rect(slide, Inches(0.8), Inches(1.5), Inches(11.7), Inches(1.7), BG_CARD, radius=0.06)
add_rect(slide, Inches(0.8), Inches(1.5), Inches(0.08), Inches(1.7), ORANGE)
add_textbox(slide, Inches(1.2), Inches(1.6), Inches(5), Inches(0.35),
            "🔑  优化一：按键简化 —— 让常用字只需一步", font_size=17, color=ORANGE, bold=True)

simp_items = [
    ("高频字一键直达", "把最常用的 30 个字（的、是、了、不、有……）直接映射到空闲和弦上，\n按一次和弦就出一个字，比全拼还快！"),
    ("声调智能默认", "大部分情况下声调可以从上下文猜出来，\n就不用每次都多按一次声调键，省掉 1/4 的按键。"),
    ("词组快捷键", "常用词组（你好、谢谢、吃饭……）一个和弦直接打出，\n比逐字输入再快 50%。"),
]
for i, (title, desc) in enumerate(simp_items):
    add_textbox(slide, Inches(1.2), Inches(2.1) + i * Inches(0.38), Inches(0.3), Inches(0.3),
                f"{i+1}.", font_size=13, color=ORANGE, bold=True)
    add_textbox(slide, Inches(1.45), Inches(2.1) + i * Inches(0.38), Inches(3.5), Inches(0.3),
                title, font_size=13, color=WHITE, bold=True)
    add_textbox(slide, Inches(4.6), Inches(2.1) + i * Inches(0.38), Inches(7.5), Inches(0.3),
                desc, font_size=11, color=MUTED)

# 2: physical keyboard
add_rect(slide, Inches(0.8), Inches(3.5), Inches(5.5), Inches(1.9), BG_CARD, radius=0.06)
add_rect(slide, Inches(0.8), Inches(3.5), Inches(0.08), Inches(1.9), CYAN)
add_textbox(slide, Inches(1.2), Inches(3.6), Inches(4.5), Inches(0.35),
            "⌨️  优化二：5 键物理键盘", font_size=17, color=CYAN, bold=True)
add_textbox(slide, Inches(1.2), Inches(4.05), Inches(4.8), Inches(1.2),
            "• 通过蓝牙/USB 连接手机的 5 键小键盘\n"
            "• 按键比屏幕更大，有凹凸触感，盲操作无压力\n"
            "• 握在手里像遥控器，按压力度可调\n"
            "• 适合手部控制力差但有残余握力的用户\n"
            "• 成本低廉（比眼动仪便宜 100 倍以上）", font_size=12, color=LIGHT)

# 3: accessibility
add_rect(slide, Inches(6.8), Inches(3.5), Inches(5.7), Inches(1.9), BG_CARD, radius=0.06)
add_rect(slide, Inches(6.8), Inches(3.5), Inches(0.08), Inches(1.9), GREEN)
add_textbox(slide, Inches(7.2), Inches(3.6), Inches(5), Inches(0.35),
            "♿  优化三：基于无障碍权限的随时调用", font_size=17, color=GREEN, bold=True)
add_textbox(slide, Inches(7.2), Inches(4.05), Inches(5), Inches(1.2),
            "• 注册为 Android「无障碍服务」\n"
            "• 在任何界面（微信、短信、笔记……）都能弹出 5 键面板\n"
            "• 打字结果直接输入到当前应用的光标位置\n"
            "• 配合 TTS，在任何 App 里都能「说话」\n"
            "• 一键切换输入/朗读模式", font_size=12, color=LIGHT)

# 5-key physical keyboard concept visual — L-shaped ergonomic layout
add_textbox(slide, Inches(0.8), Inches(5.45), Inches(6), Inches(0.3),
            "🎨  物理键盘概念示意（L 型人体工学布局）", font_size=14, color=MUTED)

# Draw L-shaped keyboard: B/C/D/E in a row (fingers), A below (thumb)
kb_bg_x, kb_bg_y = Inches(1.2), Inches(5.8)

# Upper row: B C D E — four fingers
finger_keys = [("B", KC_B, "食指"), ("C", KC_C, "中指"), ("D", KC_D, "无名指"), ("E", KC_E, "小指")]
for i, (k, c, label) in enumerate(finger_keys):
    kx = kb_bg_x + i * Inches(0.62)
    ky = kb_bg_y
    # key cap
    add_rect(slide, kx, ky, Inches(0.52), Inches(0.52), c, radius=0.06)
    add_textbox(slide, kx, ky, Inches(0.52), Inches(0.52),
                k, font_size=14, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    # finger label under key
    add_textbox(slide, kx, ky + Inches(0.55), Inches(0.52), Inches(0.22),
                label, font_size=9, color=MUTED, alignment=PP_ALIGN.CENTER)

# Thumb key A — offset to the left and below, forming L shape
# Position: below and centered under B/C area
thumb_x = kb_bg_x + Inches(0.9)  # under the gap between B and C
thumb_y = kb_bg_y + Inches(0.85)
add_rect(slide, thumb_x, thumb_y, Inches(0.65), Inches(0.55), KC_A, radius=0.08)
add_textbox(slide, thumb_x, thumb_y, Inches(0.65), Inches(0.55),
            "A", font_size=16, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
add_textbox(slide, thumb_x, thumb_y + Inches(0.58), Inches(0.65), Inches(0.22),
            "拇指", font_size=9, color=MUTED, alignment=PP_ALIGN.CENTER)

# Connecting line to show L-shape
# Horizontal line above B-E
add_rect(slide, kb_bg_x - Inches(0.05), kb_bg_y - Inches(0.1), Inches(2.6), Inches(0.03), RGBColor(0x40, 0x50, 0x65))
# Vertical line from B-E row down to thumb area
add_rect(slide, thumb_x + Inches(0.3), kb_bg_y + Inches(0.55), Inches(0.03), Inches(0.3), RGBColor(0x40, 0x50, 0x65))

# Annotation
add_textbox(slide, Inches(4.6), Inches(6.0), Inches(3.5), Inches(1.2),
            "← L 型布局：\n"
            "四指管上方 4 键\n"
            "拇指自然落在 A 键\n"
            "握持舒适，盲打友好", font_size=11, color=MUTED)


# ═══════════════════════════════════════════════════════════════
# SLIDE 13 — 未来优化 (下) AI
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🤖", "未来还能更厉害吗？（下）", "AI 加持 —— 让 5 键输入更智能、更自然")

# ── Feature 1: AI voice — make speech natural ──
f1_x, f1_y = Inches(0.5), Inches(1.4)
add_rect(slide, f1_x, f1_y, Inches(12.3), Inches(1.7), BG_CARD, radius=0.06)
add_rect(slide, f1_x, f1_y, Inches(12.3), Inches(0.05), ORANGE)

add_textbox(slide, f1_x + Inches(0.25), f1_y + Inches(0.1), Inches(9), Inches(0.3),
            "🎙️  AI 改变音色，让「说话」更流畅、更仿真", font_size=16, color=ORANGE, bold=True)

f1_bullets = [
    "AI 语音克隆：录制少量语音样本 → 学习音色 → 用「本人的声音」朗读，告别机器人音",
    "情感注入：AI 分析语义（开心/难过/疑问）→ 自动调整语调、语速、停顿，像真人一样有感情",
    "自然连读 + 长句流畅输出：不再逐字蹦，整句话连贯自然地「说」出来",
]
for j, b in enumerate(f1_bullets):
    add_textbox(slide, f1_x + Inches(0.25), f1_y + Inches(0.5) + j * Inches(0.35),
                Inches(11.8), Inches(0.32),
                f"• {b}", font_size=11, color=LIGHT)

# ── Feature 2: AI word disambiguation ──
f2_x, f2_y = Inches(0.5), Inches(3.3)
add_rect(slide, f2_x, f2_y, Inches(12.3), Inches(1.7), BG_CARD, radius=0.06)
add_rect(slide, f2_x, f2_y, Inches(12.3), Inches(0.05), CYAN)

add_textbox(slide, f2_x + Inches(0.25), f2_y + Inches(0.1), Inches(9), Inches(0.3),
            "📝  AI 自动匹配正确文字（解决同音字问题）", font_size=16, color=CYAN, bold=True)

f2_bullets = [
    "语义选字：输入「wo3 shi4 xue2 sheng1」→ AI 根据上下文知道是「我是学生」不是「我事穴生」",
    "场景建模 + 个人词库：预训练日常对话搭配 + 学习你的常用词（名字/术语/地点）→ 越用越准",
    "效果：同音字正确率从「只选最常用字」提升到接近 100%",
]
for j, b in enumerate(f2_bullets):
    add_textbox(slide, f2_x + Inches(0.25), f2_y + Inches(0.5) + j * Inches(0.35),
                Inches(11.8), Inches(0.32),
                f"• {b}", font_size=11, color=LIGHT)

# ── Feature 3: Sentence-level abbreviation ──
f3_x, f3_y = Inches(0.5), Inches(5.2)
add_rect(slide, f3_x, f3_y, Inches(12.3), Inches(1.7), BG_CARD, radius=0.06)
add_rect(slide, f3_x, f3_y, Inches(12.3), Inches(0.05), PINK)

add_textbox(slide, f3_x + Inches(0.25), f3_y + Inches(0.1), Inches(9), Inches(0.3),
            "⚡  高频精简 —— 只打声母，AI 自动补全整句话", font_size=16, color=PINK, bold=True)

f3_bullets = [
    "核心思路：每字只打声母首键 → AI 根据上下文和习惯一键还原整句",
    "举例：「我今天很开心」只需按 j、t、h、k、x（5 步 = 1 句话！），日常效率提升 5~10 倍",
    "常用句缓存：「你好」「谢谢」「帮帮我」等高频句 → 1~2 个和弦直接出整句",
]
for j, b in enumerate(f3_bullets):
    add_textbox(slide, f3_x + Inches(0.25), f3_y + Inches(0.5) + j * Inches(0.35),
                Inches(11.8), Inches(0.32),
                f"• {b}", font_size=11, color=LIGHT)


# ═══════════════════════════════════════════════════════════════
# SLIDE 14 — 总结
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_title_bar(slide, "🎉", "总结", "5 键和弦拼音输入法 — 为语言障碍人群打开一扇窗")

add_textbox(slide, Inches(0.8), Inches(1.4), Inches(11.5), Inches(0.4),
            "核心思想很简单：把复杂的 26 键全键盘，压缩成 5 个大大的按键，通过分步组合的方式打出所有汉字。", font_size=15, color=MUTED)

# summary cards
summaries = [
    (GREEN,  "只  用  5  个  键", "31 种和弦组合\n覆盖所有拼音组件"),
    (CYAN,   "拆  分  拼  音", "声母 → 介音 → 韵母 → 声调\n四步组装一个音节"),
    (ORANGE, "记  忆  量  低", "约 47 个映射\n按发音规律分组\n有逻辑可循"),
    (PINK,   "效  率  可  观", "平均 3~4 步/字\n优化后 2~3 步/字\n与全拼键盘相当"),
    (PURPLE, "自  动  朗  读", "打完即说\n手机 TTS 引擎\n替用户「发声」"),
    (TEAL,   "适  用  广  泛", "智能手表 / 手柄\n无障碍辅助\n单手 / 盲操作"),
]
for i, (color, title, desc) in enumerate(summaries):
    col = i % 3
    row = i // 3
    x = Inches(0.5) + col * Inches(4.2)
    y = Inches(2.0) + row * Inches(1.65)
    add_rect(slide, x, y, Inches(3.9), Inches(1.4), BG_CARD, radius=0.06)
    add_rect(slide, x, y, Inches(3.9), Inches(0.05), color)
    add_textbox(slide, x + Inches(0.2), y + Inches(0.15), Inches(3.5), Inches(0.35),
                f"✅ {title}", font_size=16, color=color, bold=True)
    add_textbox(slide, x + Inches(0.2), y + Inches(0.6), Inches(3.5), Inches(0.6),
                desc, font_size=13, color=LIGHT)

# rating
add_rect(slide, Inches(0.8), Inches(5.5), Inches(11.7), Inches(1.6), BG_CARD, radius=0.06)
add_textbox(slide, Inches(1.2), Inches(5.6), Inches(5), Inches(0.3),
            "⭐  综合评分", font_size=17, color=WHITE, bold=True)
ratings = [
    ("键数极简", "⭐⭐⭐⭐⭐", GREEN),
    ("按键效率", "⭐⭐⭐⭐", CYAN),
    ("记忆友好", "⭐⭐⭐⭐", PINK),
    ("覆盖完整", "⭐⭐⭐⭐⭐", PURPLE),
    ("上手速度", "⭐⭐⭐", ORANGE),
    ("极限速度", "⭐⭐⭐", YELLOW),
]
for i, (dim, stars, color) in enumerate(ratings):
    x = Inches(1.2) + i * Inches(1.9)
    add_textbox(slide, x, Inches(6.0), Inches(1.7), Inches(0.25),
                dim, font_size=13, color=color, bold=True, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x, Inches(6.25), Inches(1.7), Inches(0.3),
                stars, font_size=16, color=WHITE, alignment=PP_ALIGN.CENTER)
    add_textbox(slide, x, Inches(6.55), Inches(1.7), Inches(0.3),
                f"{'5' if '5' in stars else '4' if '4' in stars else '3'}/5", font_size=11, color=MUTED, alignment=PP_ALIGN.CENTER)


# ═══════════════════════════════════════════════════════════════
# SLIDE 15 — 感谢页
# ═══════════════════════════════════════════════════════════════
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide)
add_rect(slide, Inches(0), Inches(2.8), Inches(13.333), Inches(0.08), ORANGE)

add_textbox(slide, Inches(1.5), Inches(1.2), Inches(10), Inches(1.0),
            "感谢观看", font_size=48, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
add_textbox(slide, Inches(1.5), Inches(3.2), Inches(10), Inches(0.8),
            "InputSpeak — 五键和弦拼音输入法\n让不能说话的人，也能被世界听见", font_size=20, color=LIGHT, alignment=PP_ALIGN.CENTER)

add_rect(slide, Inches(4.3), Inches(4.5), Inches(4.7), Inches(2.3), BG_CARD, radius=0.08)
info_lines = [
    "📱 平台：Android 7.0+",
    "🛠️ 技术：Kotlin + Jetpack Compose",
    "🗣️ 朗读：Android TTS 引擎",
    "📝 协议：MIT 开源",
    "👥 目标用户：语言障碍人群",
    "🔗 github.com/sonicepro/InputSpeak",
]
for i, line in enumerate(info_lines):
    c = YELLOW if "github" in line else LIGHT
    add_textbox(slide, Inches(4.6), Inches(4.7) + i * Inches(0.32), Inches(4.2), Inches(0.3),
                line, font_size=14 if "github" not in line else 13, color=c)

add_textbox(slide, Inches(1.5), Inches(6.8), Inches(10), Inches(0.3),
            "每一个声音都值得被听见 ❤️", font_size=16, color=YELLOW, alignment=PP_ALIGN.CENTER)

# ── Save ──
output_path = "InputSpeak_项目介绍_v5.pptx"
prs.save(output_path)
print(f"✅ PPT 已生成: {output_path}")
print(f"   共 {len(prs.slides)} 页幻灯片")
