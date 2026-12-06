#!/usr/bin/env python3
"""Writes the tiny hand-made Blockbench projects the asset tools are tested on (tools/assets/test_assets.py).

    python3 tools/assets/samples/make_samples.py [out_dir]

* ``tiny_panel.bbmodel``   — "Java Block/Item" format: a wall panel (static block), a display in a group named
  ``screen_emissive`` (render hint 9) and one cube turned 22.5° about Y; per-face UV on a 64x64 page.
* ``tiny_fan_box.bbmodel`` — "Generic Model" format (centred grid): an animated block, a static housing and a top-level
  ``fan`` group pivoted at the front, animation ``running`` (1 s loop, one turn about Z) and ``spin_up`` (once).
* ``tiny_critter.bbmodel`` — "Modded Entity" format, box UV, 64x32 sheet + ``_glow`` layer: body > head, tail, legs,
  a locator ``rider``; Blockbench convention: the animal faces north (-Z), its left side is -X; animations ``idle`` (2 s loop, Catmull-Rom) and ``walk`` (1 s loop, linear + a step key).
* ``broken_block.bbmodel`` — deliberately wrong (a 30° rotation, out-of-bounds cube, box UV on a block, a Molang
  keyframe, a missing texture) so the validator's failures are tested too.

The pixels follow the project's rules in miniature: flat material fills, 1 px lit top-left / shaded bottom-right edge,
no noise.
"""
import base64
import io
import json
import os
import uuid

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
NS = uuid.UUID('6f1c3a52-6b8e-4a35-9a8e-5d1d7c0f0a11')

WHITE = (227, 232, 235, 255)
GRAPHITE = (58, 63, 70, 255)
ORANGE = (232, 128, 40, 255)
CYAN = (90, 220, 235, 255)
TEAL = (60, 160, 150, 255)


def uid(*parts):
    return str(uuid.uuid5(NS, '/'.join(parts)))


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


def paint(img, x0, y0, x1, y1, col):
    for y in range(y0, y1):
        for x in range(x0, x1):
            k = 1.0
            if x1 - x0 >= 3 and y1 - y0 >= 3:
                if y == y0 or x == x0:
                    k = 1.12
                elif y == y1 - 1 or x == x1 - 1:
                    k = 0.8
            img.putpixel((x, y), shade(col, k))


def png_uri(img):
    buf = io.BytesIO()
    img.save(buf, 'PNG')
    return 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode('ascii')


def texture(name, img, key, particle=False):
    return {'path': '', 'name': name, 'folder': 'block', 'namespace': '', 'id': str(key), 'particle': particle,
            'render_mode': 'default', 'render_sides': 'auto', 'frame_time': 1, 'frame_order_type': 'loop',
            'frame_order': '', 'frame_interpolate': False, 'visible': True, 'internal': True, 'saved': True,
            'uuid': uid('tex', name), 'width': img.width, 'height': img.height, 'uv_width': img.width,
            'uv_height': img.height, 'relative_path': '', 'source': png_uri(img)}


class Packer:
    """Shelf-packs per-face UV islands (one texel per model pixel) and paints them."""

    def __init__(self, img):
        self.img, self.x, self.y, self.row = img, 0, 0, 0

    def island(self, w, h, col):
        w, h = max(1, int(round(w))), max(1, int(round(h)))
        if self.x + w > self.img.width:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        x, y = self.x, self.y
        paint(self.img, x, y, x + w, y + h, col)
        self.x += w
        self.row = max(self.row, h)
        return [x, y, x + w, y + h]


def face_cube(name, frm, to, packer, col, front=None, rotation=None, origin=None, tint=None):
    w, h, d = (to[i] - frm[i] for i in range(3))
    faces = {}
    for fn, (fw, fh) in (('north', (w, h)), ('south', (w, h)), ('east', (d, h)), ('west', (d, h)),
                         ('up', (w, d)), ('down', (w, d))):
        c = front if (fn == 'north' and front) else col
        faces[fn] = {'uv': packer.island(fw, fh, c), 'texture': 0}
        if tint is not None:
            faces[fn]['tint'] = tint
    el = {'name': name, 'box_uv': False, 'rescale': False, 'locked': False, 'render_order': 'default',
          'allow_mirror_modeling': True, 'from': frm, 'to': to, 'autouv': 0, 'color': 0,
          'origin': origin or [(frm[i] + to[i]) / 2 for i in range(3)], 'faces': faces, 'type': 'cube',
          'uuid': uid('cube', name)}
    if rotation:
        el['rotation'] = rotation
    return el


def box_cube(name, frm, to, uv, img, col, inflate=0, mirror=False):
    w, h, d = (int(to[i] - frm[i]) for i in range(3))
    u, v = uv
    paint(img, u + d, v, u + d + w, v + d, shade(col, 1.1))                 # top
    paint(img, u + d + w, v, u + d + 2 * w, v + d, shade(col, 0.75))        # bottom
    paint(img, u, v + d, u + d, v + d + h, col)                             # side
    paint(img, u + d, v + d, u + d + w, v + d + h, shade(col, 0.95))        # front
    paint(img, u + d + w, v + d, u + 2 * d + w, v + d + h, col)             # side
    paint(img, u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h, shade(col, 0.85))   # back
    el = {'name': name, 'box_uv': True, 'rescale': False, 'locked': False, 'render_order': 'default',
          'allow_mirror_modeling': True, 'from': frm, 'to': to, 'autouv': 0, 'color': 0, 'inflate': inflate,
          'origin': [0, 0, 0], 'uv_offset': list(uv), 'faces': {f: {'uv': [0, 0, 0, 0], 'texture': 0} for f in
                                                                ('north', 'east', 'south', 'west', 'up', 'down')},
          'type': 'cube', 'uuid': uid('cube', name)}
    if mirror:
        el['mirror_uv'] = True
    return el


def group(name, origin, children, rotation=None):
    g = {'name': name, 'origin': origin, 'color': 0, 'uuid': uid('group', name), 'export': True, 'mirror_uv': False,
         'isOpen': True, 'locked': False, 'visibility': True, 'autouv': 0, 'children': children}
    if rotation:
        g['rotation'] = rotation
    return g


def kf(channel, time, x, y, z, interp='linear', key=''):
    return {'channel': channel, 'data_points': [{'x': str(x), 'y': str(y), 'z': str(z)}],
            'uuid': uid('kf', key, channel, str(time)), 'time': time, 'color': -1, 'interpolation': interp}


def animation(name, length, loop, animators):
    return {'uuid': uid('anim', name), 'name': name, 'loop': loop, 'override': False, 'length': length,
            'snapping': 20, 'selected': False, 'anim_time_update': '', 'blend_weight': '', 'start_delay': '',
            'loop_delay': '', 'animators': animators}


def project(name, fmt, box_uv, res, elements, outliner, textures, animations=(), display=None):
    p = {'meta': {'format_version': '4.10', 'model_format': fmt, 'box_uv': box_uv}, 'name': name,
         'model_identifier': '', 'visible_box': [1, 1, 0], 'variable_placeholders': '',
         'variable_placeholder_buttons': [], 'timeline_setups': [], 'unhandled_root_fields': {},
         'resolution': {'width': res[0], 'height': res[1]}, 'elements': elements, 'outliner': outliner,
         'textures': textures, 'animations': list(animations)}
    if display:
        p['display'] = display
    return p


OUT = HERE


def save(name, data):
    with open(os.path.join(OUT, name), 'w', encoding='utf-8') as fh:
        json.dump(data, fh, indent=1)
        fh.write('\n')


def tiny_panel():
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    pk = Packer(img)
    plate = face_cube('plate', [1, 1, 14], [15, 15, 16], pk, WHITE)
    frame = face_cube('frame', [2, 2, 13], [14, 3, 14], pk, GRAPHITE)
    screen = face_cube('screen', [4, 6, 13.5], [12, 12, 14], pk, GRAPHITE, front=CYAN)
    knob = face_cube('knob', [7, 3.5, 12.5], [9, 5, 13.5], pk, ORANGE, rotation=[0, 22.5, 0], origin=[8, 4, 13])
    els = [plate, frame, screen, knob]
    out = [group('panel', [8, 8, 8], [plate['uuid'], frame['uuid'], knob['uuid']]),
           group('screen_emissive', [8, 8, 8], [screen['uuid']])]
    display = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}}
    return project('tiny_panel', 'java_block', False, (64, 64), els, out,
                   [texture('tiny_panel.png', img, 0, particle=True)], display=display)


def tiny_fan_box():
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    pk = Packer(img)
    plinth = face_cube('plinth', [-8, 0, -8], [8, 3, 8], pk, GRAPHITE)
    body = face_cube('housing', [-7, 3, -6], [7, 14, 7], pk, WHITE)
    guard = face_cube('guard', [-5, 4, -7], [5, 14, -6], pk, GRAPHITE)
    lamp = face_cube('lamp', [4, 14, 2], [6, 15, 4], pk, TEAL, tint=9)
    hub = face_cube('hub', [-1, 8, -7.5], [1, 10, -6.5], pk, ORANGE)
    blade_a = face_cube('blade_a', [-4, 8.5, -7.25], [4, 9.5, -6.75], pk, GRAPHITE)
    blade_b = face_cube('blade_b', [-0.5, 5, -7.25], [0.5, 13, -6.75], pk, GRAPHITE)
    els = [plinth, body, guard, lamp, hub, blade_a, blade_b]
    fan = group('fan', [0, 9, -7], [hub['uuid'], blade_a['uuid'], blade_b['uuid']])
    out = [group('housing', [0, 0, 0], [plinth['uuid'], body['uuid'], guard['uuid']]),
           group('lamp_emissive', [0, 0, 0], [lamp['uuid']]), fan]
    anims = [animation('running', 1.0, 'loop', {fan['uuid']: {'name': 'fan', 'type': 'bone', 'keyframes': [
                 kf('rotation', 0, 0, 0, 0, key='run'), kf('rotation', 0.5, 0, 0, 180, key='run'),
                 kf('rotation', 1.0, 0, 0, 360, key='run')]}}),
             animation('spin_up', 2.0, 'once', {fan['uuid']: {'name': 'fan', 'type': 'bone', 'keyframes': [
                 kf('rotation', 0, 0, 0, 0, 'catmullrom', key='up'), kf('rotation', 2.0, 0, 0, 360, 'catmullrom', key='up'),
                 kf('position', 0, 0, 0, 0, key='up'), kf('position', 1.0, 0, 0, 0.5, key='up'),
                 kf('position', 2.0, 0, 0, 0, key='up')]}})]
    return project('tiny_fan_box', 'free', False, (64, 64), els, out,
                   [texture('tiny_fan_box.png', img, 0, particle=True)], anims)


def tiny_critter():
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    torso = box_cube('torso', [-3, 3, -4], [3, 7, 4], (0, 0), img, WHITE)
    head = box_cube('head', [-2, 5, -8], [2, 9, -4], (28, 0), img, WHITE)
    snout = box_cube('snout', [-1, 5, -9], [1, 6, -8], (44, 0), img, ORANGE)
    tail = box_cube('tail', [-0.5, 5.5, 4], [0.5, 6.5, 9], (0, 12), img, GRAPHITE)
    leg_l = box_cube('leg_l', [-3, 0, -1], [-1, 3, 1], (20, 16), img, GRAPHITE)
    leg_r = box_cube('leg_r', [1, 0, -1], [3, 3, 1], (20, 16), img, GRAPHITE, mirror=True)
    crest = box_cube('crest', [-0.5, 9, -7], [0.5, 10, -5], (12, 12), img, TEAL, inflate=0.1)
    crest['rotation'] = [-22.5, 0, 0]
    crest['origin'] = [0, 9, -6]
    rider = {'name': 'rider', 'position': [0, 7, 0], 'rotation': [0, 0, 0], 'ignore_inherited_scale': False,
             'type': 'locator', 'uuid': uid('loc', 'rider')}
    els = [torso, head, snout, tail, leg_l, leg_r, crest, rider]
    g_head = group('head', [0, 6, -4], [head['uuid'], snout['uuid'], crest['uuid']])
    g_tail = group('tail', [0, 6, 4], [tail['uuid']], rotation=[10, 0, 0])
    g_leg_l = group('leg_l', [-2, 3, 0], [leg_l['uuid']])
    g_leg_r = group('leg_r', [2, 3, 0], [leg_r['uuid']])
    body = group('body', [0, 5, 0], [torso['uuid'], rider['uuid'], g_head, g_tail, g_leg_l, g_leg_r])
    glow = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    paint(glow, 12, 12, 16, 16, TEAL)
    gi = {g: uid('group', g) for g in ('head', 'tail', 'leg_l', 'leg_r', 'body')}
    anims = [
        animation('idle', 2.0, 'loop', {
            gi['head']: {'name': 'head', 'type': 'bone', 'keyframes': [
                kf('rotation', 0, 0, 0, 0, 'catmullrom', 'idle'), kf('rotation', 1.0, -5, 10, 0, 'catmullrom', 'idle'),
                kf('rotation', 2.0, 0, 0, 0, 'catmullrom', 'idle')]},
            gi['tail']: {'name': 'tail', 'type': 'bone', 'keyframes': [
                kf('rotation', 0, 0, -15, 0, 'catmullrom', 'idle_t'), kf('rotation', 1.0, 0, 15, 0, 'catmullrom', 'idle_t'),
                kf('rotation', 2.0, 0, -15, 0, 'catmullrom', 'idle_t')]}}),
        animation('walk', 1.0, 'loop', {
            gi['leg_l']: {'name': 'leg_l', 'type': 'bone', 'keyframes': [
                kf('rotation', 0, 30, 0, 0, key='wl'), kf('rotation', 0.5, -30, 0, 0, key='wl'),
                kf('rotation', 1.0, 30, 0, 0, key='wl')]},
            gi['leg_r']: {'name': 'leg_r', 'type': 'bone', 'keyframes': [
                kf('rotation', 0, -30, 0, 0, key='wr'), kf('rotation', 0.5, 30, 0, 0, key='wr'),
                kf('rotation', 1.0, -30, 0, 0, key='wr')]},
            gi['body']: {'name': 'body', 'type': 'bone', 'keyframes': [
                kf('position', 0, 0, 0, 0, 'step', 'wb'), kf('position', 0.5, 0, 0.5, 0, 'step', 'wb'),
                kf('position', 1.0, 0, 0, 0, key='wb'), kf('scale', 0, 1, 1, 1, key='ws'),
                kf('scale', 0.5, 1, 1.05, 1, key='ws'), kf('scale', 1.0, 1, 1, 1, key='ws')]}})]
    return project('tiny_critter', 'modded_entity', True, (64, 32), els, [body],
                   [texture('tiny_critter.png', img, 0), texture('tiny_critter_glow.png', glow, 1)], anims)


def broken_block():
    img = Image.new('RGBA', (48, 48), (0, 0, 0, 0))
    pk = Packer(img)
    a = face_cube('tilted', [2, 0, 2], [14, 8, 14], pk, WHITE, rotation=[0, 30, 0], origin=[8, 4, 8])
    b = face_cube('too_tall', [6, 8, 6], [10, 40, 10], pk, GRAPHITE)
    c = box_cube('boxy', [0, 0, 0], [4, 4, 4], (0, 40), img, ORANGE)
    c['faces']['north']['texture'] = 3
    a['faces']['up']['texture'] = 7
    g = group('Main Body', [8, 8, 8], [a['uuid'], b['uuid'], c['uuid']])
    anims = [animation('Spin', 1.0, 'forever', {g['uuid']: {'name': 'Main Body', 'type': 'bone', 'keyframes': [
        kf('rotation', 0, 0, 'math.sin(q.anim_time * 90)', 0, key='b')]}})]
    return project('broken_block', 'java_block', False, (48, 48), [a, b, c], [g],
                   [texture('Broken Block.png', img, 0)], anims)


def main(out=None):
    global OUT
    OUT = out or HERE
    save('tiny_panel.bbmodel', tiny_panel())
    save('tiny_fan_box.bbmodel', tiny_fan_box())
    save('tiny_critter.bbmodel', tiny_critter())
    save('broken_block.bbmodel', broken_block())
    print('wrote 4 sample projects to', os.path.relpath(OUT))


if __name__ == '__main__':
    import sys
    main(sys.argv[1] if len(sys.argv) > 1 else None)
