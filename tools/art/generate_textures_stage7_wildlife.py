#!/usr/bin/env python3
"""Starhaven Stage 7F art (wildlife, farming, cooking): the catch (meat, fillet, shellmeat, raw and cooked), the brewing
ingredients (buoyant gel, ember gland, shimmer scale, delver claw, predator fang), the Galley's meals and expedition
food, the six alien saplings, the Galley block (front off/on, side, top off/on) and the three status-effect icons -
textures, item/block models, blockstates and the review sheet docs/art/contact_sheet_stage7_wildlife.png. (Text, loot,
recipes: tools/data/generate_stage7_wildlife_data.py; hunter models: generate_creatures_stage7.py.)

Run:  python3 tools/art/generate_textures_stage7_wildlife.py

Every sprite is hand-drawn on a 16x16 row grid (18x18 for the effect icons) with deliberate palettes, light from the
top-left and a dark outline, like the earlier stages: no noise, no recolours of vanilla art.
  meat     alien grazer meat is violet-red with pale marbling; cooked it browns with a seared crust
  fish     a pale teal fillet with a coral stripe; seared it turns golden
  shell    lilac shellmeat with a curl of shell; steamed it goes coral-orange like a cooked crab
  meals    a turned wooden bowl seen from above, each meal's colours inside; the tart, the stuffed pod, the wrapped
           ration (white wrapper, teal band) and the kelp-tied jerky
  galley   the white machine panel: an oven window (glowing when cooking), dials, a dark ceramic hob with two rings
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import _panel  # noqa: E402
from generate_textures_stage2 import rows16, render_model, write_json  # noqa: E402
from generate_textures_stage5_worlds import _font  # noqa: E402

ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
W, G, T, O = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE


def ramp(*hs):
    return [hexc(h) for h in hs]


MEAT = ramp('3a0e22', '6a1c3a', '9a3054', 'c45a78', 'e896aa')      # raw grazer meat (violet-red)
FATP = ramp('8a7a90', 'b8a8bc', 'dccfe0', 'efe6f2', 'ffffff')      # marbling
SEAR = ramp('2e1608', '5a2e12', '87501e', 'b37a3a', 'dcac6a')      # cooked meat
FISH = ramp('2a4a58', '4a7a88', '7aaab2', 'a8d0d0', 'dcf2ee')      # raw fillet
CORAL = ramp('6a2414', 'a8442a', 'd8704a', 'f0a070', 'ffd0b0')     # stripe, steamed shell
GOLDF = ramp('5a3a10', '8a6020', 'b88a36', 'deb45a', 'f6dc94')     # seared fillet, pastry
SHELL = ramp('3a2e4a', '5e4e78', '8a7aa6', 'b8aacc', 'e4dcf0')     # raw shellmeat
GEL = ramp('2e2a6a', '4a46a0', '7470d0', 'aaa8f0', 'e2e0ff')       # buoyant gel
EMB = ramp('2a1008', '5a1e0c', 'a8380e', 'f07a1c', 'ffd070')       # ember gland
SCALE = ramp('1a4a4a', '2a7a78', '48b0a0', '9ae0c0', 'f4f8d0')     # shimmer scale
GOLD = ramp('6a4a10', 'a87a1e', 'd8a838', 'f2cf5a', 'fff0a8')      # sunpod gold, scale tip
CLAW = ramp('1e1c20', '38343c', '5a5460', '8a8494', 'c4c0cc')      # delver claw
BONE = ramp('5a5040', '8a7e64', 'b8ac8c', 'ddd4b8', 'f6f2e4')      # fang
WOOD = ramp('2e1a0c', '4e2e16', '74461f', '9a6630', 'c08a4a')      # bowls
STEW = ramp('2a140a', '4a2414', '6e3a1e', '925630', 'b87a48')
CREAM = ramp('8a8070', 'b8ae98', 'ddd4c0', 'efe8d8', 'fffaf0')
CHILI = ramp('3a0806', '6a120c', '9a2414', 'c84422', 'f07a3a')
BROTH = ramp('1e3a1e', '2e5a2a', '4a8040', '78ac5a', 'b0d888')
GLOWB = ramp('6a5208', 'a88a10', 'e0c428', 'fff070', 'fffcd0')     # sweetglow berries
LEAF = ramp('12301a', '1e4e2a', '2e7a3e', '4ea85a', '8ad890')
KELP = ramp('102a1a', '1a4426', '2a6634', '448a48', '76b46a')
TEALS = ramp('0e2e2c', '16514a', '1f7a6c', '35a38c', '6fd0b0')
PINK = ramp('5a1e3a', '8a3460', 'b85a8a', 'dc8ab0', 'f6c4dc')
CYAN = ramp('0e3a4a', '1a6a7e', '2ea6be', '6ad8ec', 'c8f8ff')
DARK = ramp('08060c', '120e18', '1e1828', '2e2640', '463a60')
PURP = ramp('2a0c3a', '46145e', '6a2a8a', '9a52b8', 'c890e0')
PALE = ramp('5a5a5a', '8a8a86', 'b8b6ae', 'dedcd4', 'f8f6f0')


def spr(rows, pal, outline=True):
    return rows16(rows, pal, outline=outline)


def five(r, keys='12345'):
    return {k: r[i] for i, k in enumerate(keys)}


# ============================================================================================ the catch
def raw_grazer_meat():
    return spr([
        '................', '................', '......1222......', '....12233332....',
        '...1233444332...', '..1233a4a4433...', '..12334aa44332..', '..123344a44332..',
        '...12334444332..', '...112334433322.', '....1122333222..', '.....11222221...',
        '......111111....', '................', '................', '................',
    ], {**five(MEAT), 'a': FATP[3]})


def grazer_steak():
    return spr([
        '................', '................', '......1222......', '....12233332....',
        '...1233444332...', '..1234445443....', '..12344554432...', '..12334454432...',
        '...12334444332..', '...112334433322.', '....1122333222..', '.....11222221...',
        '......111111....', '................', '................', '................',
    ], {**five(SEAR), 'a': FATP[2]})


def raw_alien_fillet():
    return spr([
        '................', '................', '................', '...........12...',
        '.........1234...', '.......12345a...', '.....1234455a...', '....12344aa5....',
        '...12344aa54....', '..1233aa544.....', '..123a5544......', '..12554432......',
        '...12332........', '....11..........', '................', '................',
    ], {**five(FISH), 'a': CORAL[3]})


def seared_fillet():
    return spr([
        '................', '................', '................', '...........12...',
        '.........1234...', '.......12345a...', '.....1234455a...', '....12344aa5....',
        '...12344aa54....', '..1233aa544.....', '..123a5544......', '..12554432......',
        '...12332........', '....11..........', '................', '................',
    ], {**five(GOLDF), 'a': SEAR[2]})


def raw_shellmeat():
    return spr([
        '................', '................', '.........aab....', '........abbbc...',
        '.......abbccc...', '....1222bccd....', '...123344cd.....', '..12334554......',
        '..12345554......', '..1234554432....', '...123443321....', '....1223321.....',
        '.....11111......', '................', '................', '................',
    ], {**five(SHELL), 'a': CORAL[2], 'b': CORAL[1], 'c': SHELL[1], 'd': SHELL[0]})


def steamed_shellmeat():
    return spr([
        '................', '................', '.........aab....', '........abbbc...',
        '.......abbccc...', '....1222bccd....', '...123344cd.....', '..12334554......',
        '..12345554......', '..1234554432....', '...123443321....', '....1223321.....',
        '.....11111......', '................', '................', '................',
    ], {**five(CORAL), 'a': CORAL[4], 'b': CORAL[3], 'c': CORAL[1], 'd': CORAL[0]})


# ============================================================================================ ingredients
def buoyant_gel():
    return spr([
        '................', '................', '................', '......1222......',
        '....12333332....', '...1234553332...', '..123455533332..', '..123455333332..',
        '..123333333332..', '..122333333322..', '...1223333221...', '....11222211....',
        '......1111......', '................', '................', '................',
    ], five(GEL))


def ember_gland():
    return spr([
        '................', '................', '.......aa.......', '......abba......',
        '....1122221.....', '...1233443221...', '..123445554321..', '..1234555543321.',
        '..123455554321..', '..123344443321..', '...12233332211..', '....112222111...',
        '......1111......', '................', '................', '................',
    ], {**five(EMB), 'a': DARK[2], 'b': DARK[3]})


def shimmer_scale():
    return spr([
        '................', '................', '.......a........', '......aba.......',
        '.....a5b4a......', '....a54b43a.....', '....5443432.....', '...5443343321...',
        '...44333332211..', '...4333332211...', '...333222211....', '....3222211.....',
        '.....22111......', '......11........', '................', '................',
    ], {**five(SCALE), 'a': GOLD[3], 'b': GOLD[4]})


def delver_claw():
    return spr([
        '................', '................', '..........5.....', '.........54.....',
        '........543.....', '.......5432.....', '......54321.....', '.....54321......',
        '....54321.......', '...5432.........', '..a5432.........', '..aa321.........',
        '..abba..........', '...aa...........', '................', '................',
    ], {**five(CLAW), 'a': EMB[1], 'b': EMB[2]})


def predator_fang():
    return spr([
        '................', '................', '.....aab........', '.....abbb.......',
        '......5443......', '......5443......', '.......5432.....', '.......5432.....',
        '........5432....', '........5432....', '.........543....', '.........543....',
        '..........42....', '..........3.....', '................', '................',
    ], {**five(BONE), 'a': DARK[2], 'b': DARK[3]})


# ============================================================================================ meals
def bowl(inside, extra):
    """A turned wooden bowl seen from above at a slant: rim, the dish inside (rows of '1'..'5' + extra keys)."""
    rows = [
        '................', '................', '................', '................',
        '....wwwwwwww....', '..ww' + inside[0] + 'ww..', '.w' + inside[1] + 'w.', '.w' + inside[2] + 'w.',
        '.v' + inside[3] + 'v.', '..vv' + inside[4] + 'vv..', '...vvvvvvvvvv...', '....uuuuuuuu....',
        '.....uuuuuu.....', '................', '................', '................',
    ]
    pal = {'w': WOOD[4], 'v': WOOD[3], 'u': WOOD[1]}
    pal.update(extra)
    return spr(rows, pal)


def grazer_stew():
    return bowl(['33a33333', '3342233g3333', '33a2333443g3', '3332ga33333a', '33333333'],
                {**five(STEW), 'a': SEAR[3], 'g': GOLD[3]})


def reef_chowder():
    return bowl(['44c44444', '444c4a44g444', '4a44443c44a4', '44g44a444c44', '44444444'],
                {**five(CREAM), 'a': FISH[2], 'c': CORAL[3], 'g': LEAF[3]})


def frontier_chili():
    return bowl(['34343434', '3a4333e33433', '4333a4433e33', '33e33333a334', '34333433'],
                {**five(CHILI), 'a': SEAR[3], 'e': EMB[4]})


def vitalis_broth():
    return bowl(['34343434', '3433r33a3433', '4333a4433r33', '33r33333a334', '34333433'],
                {**five(BROTH), 'a': SHELL[4], 'r': CORAL[2]})


def sweetglow_tart():
    return spr([
        '................', '................', '................', '................',
        '.....111111.....', '...1222222221...', '..12aabaab2221..', '.12abbaabbaa221.',
        '.12aabbaabba321.', '.123aaab2aa3321.', '..12333333332...', '...112222221....',
        '.....111111.....', '................', '................', '................',
    ], {**five(GOLDF), 'a': GLOWB[3], 'b': GLOWB[4]})


def stuffed_sunpod():
    """A sunpod split open lengthwise like a boat, heaped with coral shellmeat and pale grain, its leaf still on."""
    return spr([
        '................', '................', '................', '..ll............',
        '...l1...........', '....1...........', '.....s5ss54s....', '...ss45s4s45ss..',
        '..a4s3s55s3s4b..', '..abbbbbbbbbbbc.', '..abbbbbbbbbccd.', '...bcccccccccd..',
        '....ccccccccd...', '.....dddddddd...', '................', '................',
    ], {'a': GOLD[4], 'b': GOLD[3], 'c': GOLD[2], 'd': GOLD[1], 'l': LEAF[3], '1': LEAF[1],
        '5': CORAL[4], '4': CORAL[3], '3': CORAL[2], 's': CREAM[3]})


def trail_ration():
    return spr([
        '................', '................', '................', '................',
        '...........11...', '.........1554...', '.......15544t...', '.....15544ttt...',
        '...1544tttt43...', '..154tttt4432...', '..14ttt44432....', '..1tt444322.....',
        '..1t4432........', '...1322.........', '................', '................',
    ], {**five(W), 't': T[2]})


def diver_jerky():
    return spr([
        '................', '................', '................', '.........12.....',
        '........1232....', '.......12332....', '..12...123k2....', '..1232.12kk2....',
        '..12332kk32.....', '...1kkk332......', '...kk2332.......', '....12332.......',
        '.....122........', '................', '................', '................',
    ], {**five(SEAR), 'k': KELP[3]})


# ============================================================================================ saplings
def parasol_sprout():
    return spr([
        '................', '................', '................', '......aaaa......',
        '....abbbbbba....', '...abbccccbba...', '...g.g.ss.g.g...', '........s.......',
        '.......ss.......', '.......s........', '.......ss.......', '........s.......',
        '...l...ss...l...', '..lll..s...ll...', '.....lls.ll.....', '................',
    ], {'a': TEALS[4], 'b': TEALS[3], 'c': TEALS[2], 'g': GOLD[3], 's': WOOD[3], 'l': LEAF[3]})


def cloudwood_sapling():
    return spr([
        '................', '.....a..........', '...aaba...a.....', '..abbbaa.aba....',
        '...bccb.abbba...', '....c.s.bccb....', '.......s..c.....', '.......s........',
        '......s.........', '......s.........', '......ss........', '.......s........',
        '..l....s....l...', '..ll...s...ll...', '....lllsll......', '................',
    ], {'a': PINK[4], 'b': PINK[3], 'c': PINK[2], 's': PALE[3], 'l': LEAF[3]})


def glowwood_sapling():
    return spr([
        '................', '................', '......aa........', '....aabba.aa....',
        '...abbccbaabba..', '...bc..cbbccb...', '.....a.s..c.....', '....aba.s.......',
        '....bc..s..aa...', '........s.abba..', '........s.bc....', '.......ss.......',
        '..l....s....l...', '..ll...s...ll...', '....lllsll......', '................',
    ], {'a': CYAN[4], 'b': CYAN[3], 'c': CYAN[2], 's': DARK[3], 'l': LEAF[3]})


def spiralpalm_sprout():
    return spr([
        '................', '................', '....aa....aa....', '...abba..abba...',
        '..ab..bc.c..ba..', '..a....bcb....a.', '.......bs.......', '..aab..s..baa...',
        '.ab..bcs.cb..b..', '.......s........', '.......s........', '......ss........',
        '..l...s.....l...', '..ll..s....ll...', '....llsll.......', '................',
    ], {'a': LEAF[4], 'b': LEAF[3], 'c': LEAF[2], 's': WOOD[3], 'l': KELP[3]})


def gloomwood_sapling():
    return spr([
        '................', '................', '......aaa.......', '....aabbbaa.....',
        '...abbcccbba....', '...bcc.s.ccb....', '....y..s..y.....', '.......s........',
        '.....aas.aa.....', '....abbsbba.....', '.......s........', '.......s........',
        '..l....s....l...', '..ll...s...ll...', '....lllsll......', '................',
    ], {'a': PURP[3], 'b': PURP[2], 'c': PURP[1], 's': DARK[2], 'y': GLOWB[3], 'l': PURP[2]})


def lumicap_spore():
    return spr([
        '................', '................', '................', '................',
        '................', '......aaaa......', '....aabbbbaa....', '...abbccccbba...',
        '...bc.....cb....', '.......ss.......', '.......ss.......', '.......ss.......',
        '..d...ss....d...', '.ddd..ss...dd...', '...dddssddd.....', '................',
    ], {'a': CYAN[4], 'b': CYAN[3], 'c': CYAN[2], 's': PALE[4], 'd': DARK[3]})


# ============================================================================================ galley
def galley_front(lit):
    c = Canvas(fill=W[3])
    _panel(c)
    # the oven door: a dark window with a handle bar above it
    c.hline(3, 12, 5, G[3])
    c.rect(3, 6, 12, 12, G[0])
    c.hline(3, 12, 6, G[1])
    c.vline(3, 6, 12, G[1])
    for x in range(4, 12):
        for y in range(7, 12):
            if lit:
                c.px(x, y, O[3] if y >= 10 else (O[2] if (x + y) % 3 else O[1]))
            elif (x - y) % 4 == 0:
                c.px(x, y, G[2])
    if lit:
        c.hline(5, 10, 11, O[4])
    # dials
    for x in (3, 6, 9, 12):
        c.px(x, 2, G[1])
        c.px(x, 3, G[2])
    c.px(13, 3, T[3] if lit else G[3])
    c.hline(1, 14, 14, W[2])
    return c


def galley_side():
    c = Canvas(fill=W[3])
    _panel(c)
    for y in (4, 6, 8):
        c.hline(4, 11, y, G[2])
        c.hline(4, 11, y + 1, W[1])
    c.hline(1, 14, 12, W[2])
    c.vline(7, 12, 14, W[1])
    return c


def galley_top(lit):
    c = Canvas(fill=G[1])
    c.rect(0, 0, 15, 15, G[1])
    c.hline(0, 15, 0, W[2])
    c.hline(0, 15, 15, W[1])
    c.vline(0, 0, 15, W[2])
    c.vline(15, 0, 15, W[1])
    for cx, cy in ((5, 5), (10, 10)):
        for y in range(16):
            for x in range(16):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if 2.2 < d <= 3.3:
                    c.px(x, y, (O[3] if (x + y) % 2 else O[2]) if lit else G[3])
                elif d <= 1.2:
                    c.px(x, y, O[1] if lit else G[2])
    c.px(12, 3, T[3] if lit else G[3])
    c.px(3, 12, G[3])
    return c


# ============================================================================================ effect icons (18x18)
def effect(rows, pal):
    return rows16(rows, pal, outline=True, w=18, h=18)


def radiation_ward():
    """A green ward shield bearing the gold three-bladed radiation sign."""
    return effect([
        '..................', '...aaaaaaaaaaaa...', '..abbbbbbbbbbbba..', '..ab3333bb3333ba..',
        '..abb3333b333bba..', '..abbb333b33bbba..', '..abbbb33433bbba..', '..abbbbb444bbbba..',
        '..abbbbbb4bbbbba..', '..abbbbb333bbbba..', '...abbb33333bba...', '...abb3333333ba...',
        '....ab3333333a....', '.....abbbbbbba....', '......abbbba......', '.......abba.......',
        '........aa........', '..................',
    ], {'a': LEAF[1], 'b': LEAF[3], '3': GOLD[3], '4': GOLD[1]})


def hushed():
    """A soft violet footprint with a hush of three arcs beside it: wildlife does not hear you coming."""
    return effect([
        '..................', '....cc............', '...cddc.cc........', '...cddc.cddc......',
        '....cc..cddc.cc...', '...cc....cc.cddc..', '..cddc......cddc..', '..cddc.......cc...',
        '...cc.aaaaa.......', '.....abbbbba....e.', '....abbbbbbba..e..', '....abbbbbbba.e..e',
        '....abbbbbbba...e.', '.....abbbbba..e..e', '.....abbbbba....e.', '......abbba.......',
        '.......aaa........', '..................',
    ], {'a': PURP[1], 'b': PURP[3], 'c': PURP[2], 'd': PURP[4], 'e': PURP[2]})


def quillguard():
    return effect([
        '..................', '........a.........', '.......aba........', '..a....aba....a...',
        '..aba..aba...aba..', '...aba.aba..aba...', '....abaaba.aba....', '.....abbbbbba.....',
        '....abbcccccbba...', '...abccddddccba...', '...abcdddddddcb...', '...abcdddddddcb...',
        '....abcdddddcba...', '.....abcccccba....', '......abbbbba.....', '.......aaaaa......',
        '..................', '..................',
    ], {'a': SEAR[1], 'b': BONE[3], 'c': EMB[3], 'd': EMB[2]})


ITEM_TEX = [
    ('raw_grazer_meat', raw_grazer_meat), ('grazer_steak', grazer_steak), ('raw_alien_fillet', raw_alien_fillet),
    ('seared_fillet', seared_fillet), ('raw_shellmeat', raw_shellmeat), ('steamed_shellmeat', steamed_shellmeat),
    ('buoyant_gel', buoyant_gel), ('ember_gland', ember_gland), ('shimmer_scale', shimmer_scale),
    ('delver_claw', delver_claw), ('predator_fang', predator_fang), ('grazer_stew', grazer_stew),
    ('reef_chowder', reef_chowder), ('frontier_chili', frontier_chili), ('vitalis_broth', vitalis_broth),
    ('sweetglow_tart', sweetglow_tart), ('stuffed_sunpod', stuffed_sunpod), ('trail_ration', trail_ration),
    ('diver_jerky', diver_jerky),
]
SAPLING_TEX = [
    ('parasol_sprout', parasol_sprout), ('cloudwood_sapling', cloudwood_sapling), ('glowwood_sapling', glowwood_sapling),
    ('spiralpalm_sprout', spiralpalm_sprout), ('gloomwood_sapling', gloomwood_sapling), ('lumicap_spore', lumicap_spore),
]
EFFECT_TEX = [('radiation_ward', radiation_ward), ('hushed', hushed), ('quillguard', quillguard)]


def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    img.save(path)
    return img


def galley_models():
    models = {}
    for lit in (False, True):
        sfx = '_on' if lit else ''
        models['galley' + sfx] = {'parent': 'minecraft:block/orientable', 'textures': {
            'front': f'starhaven:block/galley_front{sfx}', 'side': 'starhaven:block/galley_side',
            'top': f'starhaven:block/galley_top{sfx}', 'particle': 'starhaven:block/galley_side'}}
    variants = {}
    for facing, rot in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for lit in ('false', 'true'):
            v = {'model': 'starhaven:block/galley' + ('_on' if lit == 'true' else '')}
            if rot:
                v['y'] = rot
            variants[f'facing={facing},lit={lit}'] = v
    return models, {'variants': variants}


def contact_sheet(tiles):
    font = _font()
    cols = 8
    cw, ch = 120, 120
    rows = (len(tiles) + cols - 1) // cols
    sheet = Image.new('RGB', (cols * cw, rows * ch), (40, 46, 54))
    for i, (name, img) in enumerate(tiles):
        x, y = (i % cols) * cw, (i // cols) * ch
        big = img.resize((img.width * 5, img.height * 5), Image.NEAREST)
        sheet.paste(big, (x + (cw - big.width) // 2, y + 6), big if big.mode == 'RGBA' else None)
        try:
            from PIL import ImageDraw
            ImageDraw.Draw(sheet).text((x + 4, y + ch - 14), name[:18], fill=(220, 226, 230), font=font)
        except Exception:
            pass
    return sheet


def main():
    tiles = []
    for n, fn in ITEM_TEX:
        tiles.append((n, save(fn(), 'item', n)))
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    for n, fn in SAPLING_TEX:
        tiles.append((n, save(fn(), 'block', n)))
        write_json(os.path.join(ASSETS, 'models/block', n + '.json'), {'parent': 'minecraft:block/cross', 'textures': {'cross': f'starhaven:block/{n}'}})
        write_json(os.path.join(ASSETS, 'blockstates', n + '.json'),
                   {'variants': {f'stage={s}': {'model': f'starhaven:block/{n}'} for s in (0, 1)}})
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:block/{n}'}})
    for n, fn in EFFECT_TEX:
        tiles.append((n, save(fn(), 'mob_effect', n)))
    blocks = {'galley_front': galley_front(False), 'galley_front_on': galley_front(True), 'galley_side': galley_side(),
              'galley_top': galley_top(False), 'galley_top_on': galley_top(True)}
    images = {}
    for n, c in blocks.items():
        images[n] = save(c, 'block', n)
    models, state = galley_models()
    for n, m in models.items():
        write_json(os.path.join(ASSETS, 'models/block', n + '.json'), m)
    write_json(os.path.join(ASSETS, 'blockstates', 'galley.json'), state)
    write_json(os.path.join(ASSETS, 'models/item', 'galley.json'), {'parent': 'starhaven:block/galley'})
    for n, img in images.items():
        tiles.append((n, img))
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(tiles)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage7_wildlife.png'))
    print(f'wrote {len(ITEM_TEX)} item, {len(SAPLING_TEX)} sapling, {len(EFFECT_TEX)} effect and {len(blocks)} galley textures; '
          f'contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
