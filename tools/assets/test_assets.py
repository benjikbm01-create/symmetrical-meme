#!/usr/bin/env python3
"""Self-tests of the external-asset tools (docs/assets/INTEGRATION_GUIDE.md, "Tools reference").

    python3 tools/assets/test_assets.py [-v]

Runs on the hand-made samples in tools/assets/samples/ and on temporary fixtures; never touches the project's assets.
The Java test compiles the generated sources and runs them against the mapped Minecraft 1.21.1 jar from the Gradle
cache (skipped when no JDK or jar is found).
"""
import contextlib
import glob
import io
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import assetlib as A  # noqa: E402
import build_manifest  # noqa: E402
import import_bbmodel as I  # noqa: E402
import make_batch  # noqa: E402
import validate_delivery as V  # noqa: E402

SAMPLES = os.path.join(HERE, 'samples')
sys.path.insert(0, SAMPLES)
import make_samples  # noqa: E402


def quiet(fn, *args):
    buf = io.StringIO()
    with contextlib.redirect_stdout(buf):
        code = fn(*args)
    return code, buf.getvalue()


def entry(aid, **kw):
    e = {'id': aid, 'name': aid.split(':')[1], 'kind': 'block', 'category': 'industrial', 'priority': 'high',
         'status': 'needs_new', 'spoiler': False, 'purpose': 'test', 'spec_doc': f'docs/assets/X.md#{aid}',
         'current': {'models': [], 'textures': [], 'renderer': 'baked_json'},
         'deliver': {'format': 'java_block_model', 'files': [f'{aid.split(":")[1]}/{aid.split(":")[1]}.bbmodel']}}
    e.update(kw)
    return e


class Tmp(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.mkdtemp(prefix='starhaven_assets_')

    def tearDown(self):
        shutil.rmtree(self.tmp, ignore_errors=True)


class Samples(Tmp):
    def test_samples_are_reproducible(self):
        with contextlib.redirect_stdout(io.StringIO()):
            make_samples.main(self.tmp)
        for f in ('tiny_panel', 'tiny_fan_box', 'tiny_critter', 'broken_block'):
            with open(os.path.join(SAMPLES, f + '.bbmodel'), 'rb') as a, open(os.path.join(self.tmp, f + '.bbmodel'), 'rb') as b:
                self.assertEqual(a.read(), b.read(), f)

    def test_bbmodel_parsing(self):
        bb = A.BBModel(os.path.join(SAMPLES, 'tiny_critter.bbmodel'))
        self.assertTrue(bb.centered)
        self.assertEqual([g.name for g in bb.groups()], ['body', 'head', 'tail', 'leg_l', 'leg_r'])
        self.assertEqual(bb.group_by_uuid(make_samples.uid('group', 'head')).path(), ['body', 'head'])
        self.assertEqual([t.stem for t in bb.textures], ['tiny_critter', 'tiny_critter_glow'])
        self.assertEqual(bb.textures[0].image.size, (64, 32))
        bb = A.BBModel(os.path.join(SAMPLES, 'tiny_panel.bbmodel'))
        self.assertFalse(bb.centered)
        self.assertEqual(bb.block_offset(), (0.0, 0.0, 0.0))

    def test_bbmodel_groups_layout_of_newer_blockbench(self):
        # Blockbench 4.12+/5 keeps group data in a top-level "groups" list and only uuid+children in the outliner
        with open(os.path.join(SAMPLES, 'tiny_critter.bbmodel')) as fh:
            d = json.load(fh)
        groups = []

        def strip(node):
            if isinstance(node, dict):
                groups.append({k: v for k, v in node.items() if k != 'children'})
                return {'uuid': node['uuid'], 'children': [strip(c) for c in node['children']]}
            return node
        d['outliner'] = [strip(n) for n in d['outliner']]
        d['groups'] = groups
        p = os.path.join(self.tmp, 'new_layout.bbmodel')
        with open(p, 'w') as fh:
            json.dump(d, fh)
        bb = A.BBModel(p)
        head = [g for g in bb.groups() if g.name == 'head'][0]
        self.assertEqual(head.origin, [0.0, 6.0, -4.0])
        self.assertEqual(len(head.cubes), 3)


class Validate(Tmp):
    def batch(self, *names, manifest=None):
        d = os.path.join(self.tmp, 'b01')
        os.makedirs(d, exist_ok=True)
        for n in names:
            shutil.copy(os.path.join(SAMPLES, n), d)
        if manifest is not None:
            with open(os.path.join(d, 'manifest.json'), 'w') as fh:
                json.dump({'assets': manifest}, fh)
        return d

    def test_good_samples_pass(self):
        d = self.batch('tiny_panel.bbmodel', 'tiny_fan_box.bbmodel', 'tiny_critter.bbmodel', manifest=[])
        code, out = quiet(V.main, [d])
        self.assertEqual(code, 0, out)
        self.assertTrue(os.path.exists(os.path.join(d, 'VALIDATION_REPORT.md')))
        rep = json.load(open(os.path.join(d, 'validation.json')))
        self.assertTrue(rep['ok'])

    def test_broken_sample_reports_each_planted_error(self):
        d = self.batch('broken_block.bbmodel', manifest=[])
        code, out = quiet(V.main, [d])
        self.assertEqual(code, 1)
        errs = ' | '.join(json.load(open(os.path.join(d, 'validation.json')))['files'][0]['errors'])
        for needle in ('48x48', 'rotation [0.0, 30.0, 0.0]', 'texture reference 7', 'leaves -16..32', 'box UV',
                       'snake_case', 'loop mode "forever"', 'Molang'):
            self.assertIn(needle, errs)

    def test_manifest_requirements(self):
        fan = entry('starhaven:tiny_fan_box', deliver={'format': 'bbmodel_block_animated', 'files': []},
                    animation={'classes': ['powered'], 'states': [
                        {'name': 'running', 'groups': ['fan'], 'type': 'rotate', 'loop': True, 'duration_ticks': 20},
                        {'name': 'jammed', 'groups': ['fan', 'missing_group'], 'type': 'rotate', 'loop': False},
                        {'name': 'lamp', 'groups': ['lamp_emissive'], 'type': 'emissive'}]})
        critter = entry('starhaven:tiny_critter', kind='creature', deliver={'format': 'bbmodel_entity', 'files': []},
                        texture={'max_sheet': [32, 32]})
        d = self.batch('tiny_fan_box.bbmodel', 'tiny_critter.bbmodel', manifest=[fan, critter])
        code, _ = quiet(V.main, [d])
        self.assertEqual(code, 1)
        files = {f['asset']: f for f in json.load(open(os.path.join(d, 'validation.json')))['files']}
        fe = ' | '.join(files['starhaven:tiny_fan_box']['errors'])
        self.assertIn('needs group "missing_group"', fe)
        self.assertIn('needs an animation named "jammed"', fe)
        self.assertNotIn('"running"', fe)
        self.assertIn('spin_up', ' | '.join(files['starhaven:tiny_fan_box']['warnings']))   # not a spec state
        self.assertIn('exceeds the 32x32 maximum', ' | '.join(files['starhaven:tiny_critter']['errors']))

    def test_block_vs_entity_uv_rules(self):
        d = self.batch('tiny_critter.bbmodel', manifest=[])
        code, out = quiet(V.main, [d, '--format', 'java_block_model'])
        self.assertEqual(code, 1)
        self.assertIn('box UV', out)
        d2 = os.path.join(self.tmp, 'b02')
        os.makedirs(d2)
        shutil.copy(os.path.join(SAMPLES, 'tiny_fan_box.bbmodel'), d2)
        code, out = quiet(V.main, [d2, '--format', 'bbmodel_entity'])
        self.assertEqual(code, 1)
        self.assertIn('per-face UV', out)

    def test_plain_json_model(self):
        d = self.batch(manifest=[])
        good = {'parent': 'minecraft:block/block', 'textures': {'p0': 'starhaven:block/missing_tex', 'particle': '#p0'},
                'elements': [{'from': [0, 0, 0], 'to': [16, 8, 16], 'rotation': {'angle': 30, 'axis': 'y', 'origin': [8, 8, 8]},
                              'faces': {'up': {'uv': [0, 0, 17, 16], 'texture': '#p1', 'tintindex': 3}}}],
                'display': {'gui': {'scale': [5, 5, 5]}}}
        with open(os.path.join(d, 'thing.json'), 'w') as fh:
            json.dump(good, fh)
        code, out = quiet(V.main, [d])
        rep = json.load(open(os.path.join(d, 'validation.json')))['files'][0]
        e, w = ' | '.join(rep['errors']), ' | '.join(rep['warnings'])
        self.assertIn('missing_tex', e)
        self.assertIn('angle 30', e)
        self.assertIn('within 0..16', e)
        self.assertIn('"#p1" does not resolve', e)
        self.assertIn('tintindex 3', w)
        self.assertIn('clamped to 4', w)

    def test_png_rules(self):
        from PIL import Image
        d = self.batch(manifest=[entry('starhaven:thing', deliver={'format': 'item_flat', 'files': []})])
        Image.new('RGBA', (32, 16), (10, 10, 10, 128)).save(os.path.join(d, 'thing.png'))
        Image.new('RGBA', (64, 64), (10, 10, 10, 255)).save(os.path.join(d, 'suit_layer_1.png'))
        code, out = quiet(V.main, [d])
        files = {os.path.basename(f['file']): f for f in json.load(open(os.path.join(d, 'validation.json')))['files']}
        self.assertIn('16x16', ' '.join(files['thing.png']['errors']))
        self.assertIn('semi-transparent', ' '.join(files['thing.png']['warnings']))
        self.assertIn('64x32', ' '.join(files['suit_layer_1.png']['errors']))

    def test_revision_names_match_their_asset(self):
        m = {'starhaven:tiny_fan_box': entry('starhaven:tiny_fan_box'), 'starhaven:tiny': entry('starhaven:tiny')}
        p = os.path.join(self.tmp, 'tiny_fan_box_r2.bbmodel')
        self.assertEqual(V.match_entry(p, self.tmp, m)['id'], 'starhaven:tiny_fan_box')
        p = os.path.join(self.tmp, 'tiny_fan_box', 'screen_on.png')
        self.assertEqual(V.match_entry(p, self.tmp, m)['id'], 'starhaven:tiny_fan_box')


class Import(Tmp):
    def run_import(self, name, target, *extra):
        out = os.path.join(self.tmp, name)
        code, log = quiet(I.main, [os.path.join(SAMPLES, name + '.bbmodel'), '--id', 'starhaven:' + name, '--target',
                                   target, '--out', out, '--manifest', os.path.join(self.tmp, 'none.json'), *extra])
        self.assertEqual(code, 0, log)
        return out, json.load(open(os.path.join(out, 'import_summary.json')))

    def setUp(self):
        super().setUp()
        with open(os.path.join(self.tmp, 'none.json'), 'w') as fh:
            json.dump({'assets': []}, fh)

    def model(self, out, rel):
        with open(os.path.join(out, 'resources', 'assets', 'starhaven', 'models', rel + '.json')) as fh:
            return json.load(fh)

    def test_static_block_split_groups(self):
        out, s = self.run_import('tiny_panel', 'block', '--split-groups')
        self.assertEqual(sorted(s['model_ids']), ['starhaven:block/tiny_panel/panel', 'starhaven:block/tiny_panel/screen_emissive'])
        screen = self.model(out, 'block/tiny_panel/screen_emissive')
        self.assertEqual({f['tintindex'] for f in screen['elements'][0]['faces'].values()}, {9})
        panel = self.model(out, 'block/tiny_panel/panel')
        knob = [e for e in panel['elements'] if e['name'] == 'knob'][0]
        self.assertEqual(knob['rotation'], {'angle': 22.5, 'axis': 'y', 'origin': [8, 4, 13]})
        plate = [e for e in panel['elements'] if e['name'] == 'plate'][0]
        u0, v0, u1, v1 = plate['faces']['north']['uv']
        self.assertAlmostEqual((u1 - u0) * 4, 14)    # 14 px wide face = 14 texels of the 64 px page (0.25 per texel)
        self.assertEqual(panel['textures']['p0'], 'starhaven:block/tiny_panel')
        self.assertEqual(panel['display']['gui']['rotation'], [30, 225, 0])
        for m in (screen, panel):
            self.assertEqual(A.check_json_model(m, 'm')[0], [])
        self.assertTrue(os.path.exists(os.path.join(out, 'resources', 'assets', 'starhaven', 'textures', 'block', 'tiny_panel.png')))

    def test_animated_block(self):
        out, s = self.run_import('tiny_fan_box', 'animated_block')
        body = self.model(out, 'block/tiny_fan_box/body')
        fan = self.model(out, 'block/tiny_fan_box/ber_fan')
        self.assertEqual(len(body['elements']), 4)
        self.assertEqual(len(fan['elements']), 3)
        plinth = [e for e in body['elements'] if e['name'] == 'plinth'][0]
        self.assertEqual((plinth['from'], plinth['to']), ([0, 0, 0], [16, 3, 16]))   # centred grid shifted by +8
        lamp = [e for e in body['elements'] if e['name'] == 'lamp'][0]
        self.assertEqual({f['tintindex'] for f in lamp['faces'].values()}, {9})
        self.assertEqual(s['ber_parts'][0]['pivot_px'], [8, 9, 1])
        java = open(os.path.join(out, 'java', 'com', 'starhaven', 'client', 'imported', 'TinyFanBoxParts.java')).read()
        self.assertIn('PIVOTS = {{8.0F, 9.0F, 1.0F}}', java)
        self.assertIn('RUNNING = new BerKeyframes.Clip(1.0F, true', java)

    def test_collision_group_emissive_glass_and_part_prefix(self):
        data = make_samples.tiny_fan_box()
        box = {'name': 'box', 'type': 'cube', 'uuid': make_samples.uid('cube', 'collision_box'),
               'from': [-8, 0, -8], 'to': [8, 14, 8], 'faces': {}, 'origin': [0, 0, 0], 'rotation': [0, 0, 0]}
        data['elements'].append(box)
        for el in data['elements']:
            if el['name'] == 'lamp':
                for fc in el['faces'].values():
                    fc.pop('tint', None)                     # the group name alone sets the tint
        for g in data['outliner']:
            if g['name'] == 'lamp_emissive':
                g['name'] = 'lamp_emissive_glass'
            if g['name'] == 'fan':
                g['name'] = 'ber_fan'
        data['outliner'].append(make_samples.group('collision', [0, 0, 0], [box['uuid']]))
        for an in data['animations']:
            for b in an['animators'].values():
                b['name'] = 'ber_fan'
        src = os.path.join(self.tmp, 'tiny_fan_box.bbmodel')
        with open(src, 'w') as fh:
            json.dump(data, fh)
        out = os.path.join(self.tmp, 'imp')
        code, log = quiet(I.main, [src, '--id', 'starhaven:tiny_fan_box', '--target', 'animated_block', '--out', out,
                                   '--manifest', os.path.join(self.tmp, 'none.json')])
        self.assertEqual(code, 0, log)
        s = json.load(open(os.path.join(out, 'import_summary.json')))
        self.assertEqual(s['collision_boxes'], [[0, 0, 0, 16, 14, 16]])          # block px (centred grid + 8)
        self.assertTrue(os.path.exists(os.path.join(out, 'collision.json')))
        body = self.model(out, 'block/tiny_fan_box/body')
        self.assertNotIn('box', [e['name'] for e in body['elements']])          # never rendered
        lamp = [e for e in body['elements'] if e['name'] == 'lamp'][0]
        self.assertEqual({f['tintindex'] for f in lamp['faces'].values()}, {10})  # emissive + translucent
        self.assertTrue(os.path.exists(os.path.join(out, 'resources', 'assets', 'starhaven', 'models', 'block',
                                                    'tiny_fan_box', 'ber_fan.json')))   # not ber_ber_fan
        self.assertEqual(I.hint_for(['x_glass']), 8)
        self.assertEqual(I.hint_for(['x_emissive']), 9)
        self.assertEqual(I.hint_for(['x_emissive_glass']), 10)
        self.assertEqual([I.part_name(n) for n in ('fan', 'ber_fan', 'anim_ring_lower')], ['fan', 'fan', 'ring_lower'])

    def test_block_space_keyframe_conversion(self):
        bb = A.BBModel(os.path.join(SAMPLES, 'tiny_fan_box.bbmodel'))
        anim = [a for a in bb.animations if a['name'] == 'running'][0]
        rot = I.tracks(bb, anim, True)['fan']['rotation']
        self.assertEqual(rot[-1][1], (0.0, 0.0, 360.0))     # z kept; x and y would be negated
        fake = {'animators': {'x': {'name': 'fan', 'type': 'bone', 'keyframes': [
            {'channel': 'rotation', 'time': 0, 'data_points': [{'x': '10', 'y': '20', 'z': '30'}]},
            {'channel': 'position', 'time': 0, 'data_points': [{'x': '1', 'y': '2', 'z': '3'}]}]}}}
        t = I.tracks(bb, fake, True)['fan']
        self.assertEqual(t['rotation'][0][1], (-10.0, -20.0, 30.0))
        self.assertEqual(t['position'][0][1], (-1.0, 2.0, 3.0))
        t = I.tracks(bb, fake, False)['fan']
        self.assertEqual(t['rotation'][0][1], (10.0, 20.0, 30.0))   # entities: raw (vanilla degreeVec/posVec convert)

    def test_entity(self):
        out, s = self.run_import('tiny_critter', 'entity')
        self.assertEqual(s['boxes'], 7)
        self.assertEqual(s['locators_model_px'], {'rider': [0, -7, 0]})
        jdir = os.path.join(out, 'java', 'com', 'starhaven', 'client', 'imported')
        geo = open(os.path.join(jdir, 'TinyCritterGeometry.java')).read()
        # Blockbench (x, y, z) -> model (-x, -y, z): body pivot 5 px up; head forward (-z); left leg at +x (its left)
        self.assertIn('"body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 4.0F, 8.0F), '
                      'PartPose.offset(0.0F, -5.0F, 0.0F)', geo)
        self.assertIn('PartPose.offset(0.0F, -1.0F, -4.0F)', geo)
        self.assertIn('"leg_l", CubeListBuilder.create().texOffs(20, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F), '
                      'PartPose.offset(2.0F, 2.0F, 0.0F)', geo)
        self.assertIn('.mirror().addBox(', geo)
        self.assertIn('PartPose.offsetAndRotation(0.0F, -1.0F, 4.0F, -0.174533F, 0.0F, 0.0F)', geo)   # tail tilt
        self.assertIn('"head_r1"', geo)                                                               # rotated cube
        self.assertIn('new CubeDeformation(0.1F)', geo)
        self.assertIn('LayerDefinition.create(mesh, 64, 32)', geo)
        anim = open(os.path.join(jdir, 'TinyCritterAnimations.java')).read()
        self.assertIn('WALK = AnimationDefinition.Builder.withLength(1.0F).looping()', anim)
        self.assertIn('KeyframeAnimations.posVec(0.0F, 0.5F, 0.0F)', anim)
        self.assertIn('AnimationChannel.Interpolations.CATMULLROM', anim)
        tex = os.path.join(out, 'resources', 'assets', 'starhaven', 'textures', 'entity')
        self.assertEqual(sorted(os.listdir(tex)), ['tiny_critter.png', 'tiny_critter_glow.png'])

    def test_step_keys_become_holds(self):
        bb = A.BBModel(os.path.join(SAMPLES, 'tiny_critter.bbmodel'))
        walk = [a for a in bb.animations if a['name'] == 'walk'][0]
        pos = I.tracks(bb, walk, False)['body']['position']
        self.assertEqual([k[0] for k in pos], [0.0, 0.499, 0.5, 0.999, 1.0])
        self.assertEqual(I.sample(pos, 0.25, 1.0, True), (0.0, 0.0, 0.0))
        self.assertEqual(I.sample(pos, 0.75, 1.0, True), (0.0, 0.5, 0.0))

    def test_sampler_matches_vanilla_catmull(self):
        bb = A.BBModel(os.path.join(SAMPLES, 'tiny_critter.bbmodel'))
        idle = [a for a in bb.animations if a['name'] == 'idle'][0]
        head = I.tracks(bb, idle, False)['head']['rotation']
        x, y, _ = I.sample(head, 0.5, 2.0, True)
        self.assertAlmostEqual(x, -2.8125)          # hand-computed Catmull-Rom (vanilla Mth.catmullrom)
        self.assertAlmostEqual(y, 5.625)

    def test_validation_errors_stop_import(self):
        code, log = quiet(I.main, [os.path.join(SAMPLES, 'broken_block.bbmodel'), '--id', 'starhaven:broken_block',
                                   '--out', os.path.join(self.tmp, 'x'), '--manifest', os.path.join(self.tmp, 'none.json')])
        self.assertEqual(code, 1)
        self.assertIn('not imported', log)

    def test_install_refuses_overwrite_and_registers(self):
        # install into a throwaway copy of the resource root by pointing assetlib at temp folders
        res, root = os.path.join(self.tmp, 'res'), os.path.join(self.tmp, 'root')
        os.makedirs(res)
        os.makedirs(root)
        reg = os.path.join(self.tmp, 'registry.json')
        old = (A.RES, A.ROOT, os.environ.get('STARHAVEN_EXTERNAL_ASSETS'))
        A.RES, A.ROOT = res, root
        os.environ['STARHAVEN_EXTERNAL_ASSETS'] = reg
        try:
            args = [os.path.join(SAMPLES, 'tiny_panel.bbmodel'), '--id', 'starhaven:tiny_panel', '--target', 'block',
                    '--out', os.path.join(self.tmp, 'stage'), '--manifest', os.path.join(self.tmp, 'none.json'), '--install']
            code, log = quiet(I.main, args)
            self.assertEqual(code, 0, log)
            r = json.load(open(reg))
            self.assertEqual(r['assets'][0]['id'], 'starhaven:tiny_panel')
            self.assertIn('../res/assets/starhaven/models/block/tiny_panel.json', r['assets'][0]['paths'])
            self.assertTrue(os.path.exists(os.path.join(root, 'art_src', 'tiny_panel', 'tiny_panel.bbmodel')))
            code, log = quiet(I.main, args)
            self.assertEqual(code, 1)
            self.assertIn('--replace', log)
            code, log = quiet(I.main, args + ['--replace'])
            self.assertEqual(code, 0, log)
        finally:
            A.RES, A.ROOT = old[0], old[1]
            if old[2] is None:
                os.environ.pop('STARHAVEN_EXTERNAL_ASSETS', None)
            else:
                os.environ['STARHAVEN_EXTERNAL_ASSETS'] = old[2]


class Cells(Tmp):
    """Multi-block machines: a whole-machine project sliced per cell (batch b01: Wind Turbine 1x3x1, Fusion Reactor
    2x2x2), cut faces dropped and UVs cut proportionally (face rotation respected), rotated cubes kept whole, compact
    forms, per-cell collision, a moving part that leaves -16..32 modelled around its pivot."""

    def test_clip_keeps_each_face_texel_for_texel(self):
        el = {'from': [0, 8, 0], 'to': [16, 24, 16], 'faces': {
            'north': {'uv': [0, 0, 16, 16], 'texture': 0}, 'up': {'uv': [0, 0, 16, 16], 'texture': 0},
            'east': {'uv': [0, 0, 16, 16], 'texture': 0}}}
        cells = A.slice_cells([el], (0, 0, 0), [1, 2, 1])
        low, high = cells[0][0], cells[1][0]
        self.assertEqual((low['from'], low['to']), ([0, 8, 0], [16, 16, 16]))
        self.assertEqual(low['faces']['north']['uv'], [0, 8, 16, 16])     # north: v1 at the top, so the lower half
        self.assertEqual(high['faces']['north']['uv'], [0, 0, 16, 8])
        self.assertNotIn('up', low['faces'])                               # the cut face inside the cube is dropped
        self.assertIn('up', high['faces'])
        el['faces']['north']['rotation'] = 90                              # vertex i takes UV corner (i + 1) % 4
        cells = A.slice_cells([el], (0, 0, 0), [1, 2, 1])
        self.assertEqual(cells[0][0]['faces']['north']['uv'], [8, 0, 16, 16])
        self.assertEqual(cells[1][0]['faces']['north']['uv'], [0, 0, 8, 16])
        # a rotated cube is never cut: it goes whole to the cell holding its centre
        rot = {'from': [6, 14, 6], 'to': [10, 19, 10], 'rotation': [0, 45, 0], 'origin': [8, 16, 8],
               'faces': {'north': {'uv': [0, 0, 4, 5], 'texture': 0}}}
        cells = A.slice_cells([rot], (0, 0, 0), [1, 2, 1])
        self.assertEqual(list(cells), [1])
        self.assertEqual(cells[1][0]['from'], [6, 14, 6])
        # a 2 x 2 x 2 machine: cell index x + 2z + 4y (MachineForms.FUSION)
        big = {'from': [10, 10, 10], 'to': [22, 22, 22], 'faces': {'south': {'uv': [0, 0, 12, 12], 'texture': 0}}}
        cells = A.slice_cells([big], (0, 0, 0), [2, 2, 2])
        self.assertEqual(sorted(cells), list(range(8)))
        self.assertEqual(cells[7][0]['faces']['south']['uv'], [6, 0, 12, 6])   # far half on x, upper half on y
        self.assertEqual(cells[0][0]['faces'], {})                             # its south face lies in cells 2/3/6/7

    def tower(self):
        img = make_samples.Image.new('RGBA', (64, 64), (0, 0, 0, 0))
        pk = make_samples.Packer(img)
        c = make_samples.face_cube
        mast = c('mast', [-2, 0, -2], [2, 24, 2], pk, make_samples.WHITE)
        brace = c('brace', [-3, 14, 3], [3, 18, 4], pk, make_samples.GRAPHITE, rotation=[0, 22.5, 0], origin=[0, 16, 3.5])
        screen = c('screen', [-3, 4, -3], [3, 6, -2.5], pk, make_samples.CYAN, tint=9)
        blade = c('blade', [-1, 26, -3.5], [1, 40, -2.5], pk, make_samples.GRAPHITE)
        box = {'name': 'b', 'type': 'cube', 'uuid': make_samples.uid('cube', 'tower_box'), 'from': [-3, 0, -3],
               'to': [3, 24, 3], 'faces': {}, 'origin': [0, 0, 0], 'rotation': [0, 0, 0]}
        # a cube whose faces all have no texture (as delivered in b01's fusion reactor): invisible, must be left out
        ghost = {'name': 'ghost', 'type': 'cube', 'uuid': make_samples.uid('cube', 'tower_ghost'), 'from': [-1, 2, -1],
                 'to': [1, 4, 1], 'origin': [0, 0, 0], 'rotation': [0, 0, 0],
                 'faces': {f: {'uv': [0, 0, 1, 1], 'texture': None} for f in ('north', 'east', 'south', 'west', 'up', 'down')}}
        g = make_samples.group
        rotor = g('rotor', [0, 26, -3], [blade['uuid']])
        out = [g('body', [0, 0, 0], [mast['uuid'], brace['uuid'], ghost['uuid']]), g('lit', [0, 0, 0], [screen['uuid']]), rotor,
               g('collision', [0, 0, 0], [box['uuid']])]
        anims = [make_samples.animation('spin', 1.0, 'loop', {rotor['uuid']: {'name': 'rotor', 'type': 'bone', 'keyframes': [
            make_samples.kf('rotation', 0, 0, 0, 0, key='t'), make_samples.kf('rotation', 1.0, 0, 0, 360, key='t')]}})]
        data = make_samples.project('tower', 'free', False, (64, 64), [mast, brace, screen, blade, box, ghost], out,
                                    [make_samples.texture('tower_0.png', img, 0, particle=True)], anims)
        src = os.path.join(self.tmp, 'tower.bbmodel')
        with open(src, 'w') as fh:
            json.dump(data, fh)
        with open(os.path.join(self.tmp, 'none.json'), 'w') as fh:
            json.dump({'assets': []}, fh)
        return src

    def test_import_cells_compact_item(self):
        src = self.tower()
        out = os.path.join(self.tmp, 'imp')
        code, log = quiet(I.main, [src, '--id', 'starhaven:tower', '--target', 'animated_block', '--split-groups',
                                   '--cells', '1,2,1', '--whole-groups', 'lit', '--compact', '--item', 'body', 'lit', 'rotor',
                                   '--out', out, '--manifest', os.path.join(self.tmp, 'none.json')])
        self.assertEqual(code, 0, log)
        m = lambda rel: json.load(open(os.path.join(out, 'resources', 'assets', 'starhaven', 'models', 'block', 'tower',
                                                    rel + '.json')))
        c0, c1 = m('body_c0'), m('body_c1')
        for rel in ('body_c0', 'body_c1', 'compact_body', 'item'):
            names = [e['name'] for e in m(rel)['elements']]
            self.assertNotIn('ghost', names, rel)
            self.assertTrue(all(e['faces'] for e in m(rel)['elements']), rel)
        mast0 = [e for e in c0['elements'] if e['name'] == 'mast'][0]
        mast1 = [e for e in c1['elements'] if e['name'] == 'mast'][0]
        self.assertEqual((mast0['from'], mast0['to']), ([6, 0, 6], [10, 16, 10]))
        self.assertEqual((mast1['from'], mast1['to']), ([6, 0, 6], [10, 8, 10]))   # cell-local px
        h0 = mast0['faces']['north']['uv'][3] - mast0['faces']['north']['uv'][1]
        h1 = mast1['faces']['north']['uv'][3] - mast1['faces']['north']['uv'][1]
        self.assertAlmostEqual((h0 + h1) * 4, 24)                    # 24 texels of the 64 px page in all, none lost
        self.assertAlmostEqual(h0 / h1, 2)
        brace = [e for e in c1['elements'] if e['name'] == 'brace'][0]
        self.assertEqual(brace['rotation']['origin'], [8, 0, 11.5])   # whole, moved with its cell
        self.assertNotIn('brace', [e['name'] for e in c0['elements']])
        self.assertEqual(m('lit_c0')['elements'][0]['from'], [5, 4, 5])
        self.assertFalse(os.path.exists(os.path.join(out, 'resources', 'assets', 'starhaven', 'models', 'block', 'tower',
                                                     'lit_c1.json')))
        comp = [e for e in m('compact_body')['elements'] if e['name'] == 'mast'][0]
        self.assertEqual((comp['from'], comp['to']), ([7, 0, 7], [9, 12, 9]))   # x 1/2 about (8, 0, 8)
        rotor = m('ber_rotor')['elements'][0]
        self.assertEqual((rotor['from'], rotor['to']), ([7, 8, 7.5], [9, 22, 8.5]))   # pivot (8, 26, 5) -> (8, 8, 8)
        self.assertIn('ber_rotor_compact', [os.path.basename(p)[:-5] for p in
                                            glob.glob(os.path.join(out, 'resources', '**', '*.json'), recursive=True)])
        self.assertEqual(len(m('item')['elements']), 4)
        s = json.load(open(os.path.join(out, 'import_summary.json')))
        self.assertEqual(s['collision_cells'], {'0': [[5, 0, 5, 11, 16, 11]], '1': [[5, 0, 5, 11, 8, 11]]})
        self.assertEqual(s['collision_compact'], [[6.5, 0, 6.5, 9.5, 12, 9.5]])
        self.assertEqual(s['ber_parts'][0]['model_centred_on_pivot'], True)
        for f in glob.glob(os.path.join(out, 'resources', '**', '*.json'), recursive=True):
            self.assertEqual(A.check_json_model(json.load(open(f)), f)[0], [])

    def test_validator_counts_per_cell(self):
        src = self.tower()
        e = entry('starhaven:tower', kind='block_multiblock', size={'blocks': [1, 2, 1]},
                  deliver={'format': 'bbmodel_block_animated', 'files': []})
        r = V.check_bbmodel(src, e, None)
        self.assertEqual(r.errors, [])                              # the mast leaves -16..32 of one cell: fine whole
        self.assertTrue(any('sliced into cells {0: 2, 1: 2}' in i for i in r.info), r.info)
        r = V.check_bbmodel(src, dict(e, size={'blocks': [1, 1, 1]}), None)
        self.assertTrue(any('leaves -16..32' in x for x in r.errors))   # a single block may not


class FaceOverlaps(Tmp):
    """Coplanar overlapping faces (z-fighting): found among layers drawn together, fixed by the smallest change
    (face_overlaps.py; batch b03, applied by integrate_batch.py to every machine before import)."""

    @staticmethod
    def cube(name, frm, to, uuid):
        faces = {f: {'uv': [0, 0, 1, 1], 'texture': 0} for f in ('north', 'east', 'south', 'west', 'up', 'down')}
        return {'name': name, 'type': 'cube', 'uuid': uuid, 'from': frm, 'to': to, 'origin': [0, 0, 0],
                'rotation': [0, 0, 0], 'faces': faces}

    def project(self, groups):
        els, outliner, n = [], [], 0
        for g, cubes in groups:
            kids = []
            for name, frm, to in cubes:
                n += 1
                els.append(self.cube(name, frm, to, f'u{n}'))
                kids.append(f'u{n}')
            outliner.append({'name': g, 'uuid': f'g-{g}', 'origin': [0, 0, 0], 'children': kids})
        path = os.path.join(self.tmp, 'm.bbmodel')
        with open(path, 'w') as fh:
            json.dump({'meta': {'format_version': '4.10', 'model_format': 'free', 'box_uv': False},
                       'resolution': {'width': 16, 'height': 16}, 'elements': els, 'outliner': outliner,
                       'textures': []}, fh)
        return path

    def test_scan_and_fix(self):
        import face_overlaps as F
        path = self.project([
            ('body', [('plate', [-4, 1, -6], [4, 8, -4]), ('stud', [-1, 2, -6], [1, 4, -5]),     # flush fronts
                      ('foot', [-8, 0, -8], [8, 1, 8]), ('plug', [-2, 0, -2], [2, 0.5, 2])]),          # flush bottoms
            ('lit', [('screen', [-3, 5, -6], [3, 7, -5.5])]),
            ('unlit', [('screen', [-3, 5, -6], [3, 7, -5.5])])])                                     # never together
        quiet_hits = quiet(F.report, path, True)[0]
        self.assertEqual(len(quiet_hits), 4, [F.describe(h) for h in quiet_hits])  # stud, 2 screens on the plate, plug
        out = os.path.join(self.tmp, 'fixed.bbmodel')
        changes, left = quiet(F.fix_bbmodel, path, out)[0]
        self.assertEqual(left, [])
        self.assertEqual(len(changes), 4)
        fixed = {(e['name'], tuple(e['to'])): e for e in json.load(open(out))['elements']}
        stud = next(e for (n, _), e in fixed.items() if n == 'stud')
        self.assertAlmostEqual(stud['from'][2], -6.05)            # the smaller face wins: 0.05 px in front
        self.assertEqual(stud['to'], [1, 4, -5])
        plate = next(e for (n, _), e in fixed.items() if n == 'plate')
        self.assertEqual(plate['from'], [-4, 1, -6])                # the larger one does not move
        plug = next(e for (n, _), e in fixed.items() if n == 'plug')
        self.assertAlmostEqual(plug['from'][1], -0.05)             # out of the bottom of a single block
        self.assertEqual(quiet(F.report, out, True)[0], [])

    def test_between_two_cells_the_inner_face_goes(self):
        import face_overlaps as F
        path = self.project([('body', [('tower', [-4, 0, -4], [4, 16, 4]), ('collar', [-2, 12, -2], [2, 16, 2])])])
        out = os.path.join(self.tmp, 'fixed.bbmodel')
        changes, left = quiet(F.fix_bbmodel, path, out, (), (), (1, 2, 1))[0]   # y = 16 is the border of two cells
        self.assertEqual((len(changes), left), (1, []))
        collar = next(e for e in json.load(open(out))['elements'] if e['name'] == 'collar')
        self.assertEqual(collar['to'], [2, 16, 2])                  # nothing grows into the next cell ...
        self.assertIsNone(collar['faces']['up']['texture'])         # ... the collar's top (inside the tower's) goes
        self.assertIsNotNone(collar['faces']['north']['texture'])

    def test_moving_and_exclusive_groups(self):
        import face_overlaps as F
        path = self.project([('idle', [('head', [0, 0, 0], [2, 2, 2])]), ('head', [('head', [0, 0, 0], [2, 2, 2])]),
                             ('body', [('base', [-8, -4, -8], [8, 0, 8])])])
        self.assertEqual(len(quiet(F.report, path, True)[0]), 6)    # the parked head and the moving one coincide
        self.assertEqual(quiet(F.report, path, True, [('idle', ['head'])])[0], [])


class Manifest(Tmp):
    def write(self, d, name, assets):
        os.makedirs(d, exist_ok=True)
        with open(os.path.join(d, name), 'w') as fh:
            json.dump({'assets': assets}, fh)

    def test_merge_and_checks(self):
        pub, spo = os.path.join(self.tmp, 'pub'), os.path.join(self.tmp, 'spo')
        ids = os.path.join(self.tmp, 'ids.txt')
        with open(ids, 'w') as fh:
            fh.write('block fabricator\nblock battery_bank\nentity frostglint\nitem secret_thing\n')
        self.write(pub, 'a.json', [entry('starhaven:fabricator'), entry('starhaven:battery_bank', priority='urgent'),
                                   entry('starhaven:not_real')])
        self.write(pub, 'b.json', [entry('starhaven:fabricator'), entry('starhaven:frostglint', spoiler=True)])
        self.write(spo, 's.json', [entry('starhaven:secret_thing', spoiler=True)])
        out, sout = os.path.join(self.tmp, 'm.json'), os.path.join(self.tmp, 's.json')
        code, log = quiet(build_manifest.main, ['--ids', ids, '--public-dir', pub, '--spoiler-dir', spo, '--out', out,
                                                '--spoiler-out', sout, '--quiet-warnings'])
        self.assertEqual(code, 1)
        for needle in ('duplicate id', 'priority "urgent"', 'starhaven:not_real: not a registry id',
                       '"spoiler": true in a PUBLIC fragment'):
            self.assertIn(needle, log)
        m = json.load(open(out))
        self.assertEqual(m['count'], 4)
        self.assertIn('ids.txt', m['registry_ids_from'])
        self.assertEqual(json.load(open(sout))['assets'][0]['id'], 'starhaven:secret_thing')

    def test_clean_manifest_passes(self):
        pub = os.path.join(self.tmp, 'pub')
        self.write(pub, 'a.json', [entry('starhaven:fabricator')])
        code, log = quiet(build_manifest.main, ['--no-id-check', '--public-dir', pub, '--spoiler-dir',
                                                os.path.join(self.tmp, 'none'), '--check'])
        self.assertEqual(code, 0, log)

    def test_state_lists_sync_and_deliver_paths(self):
        st = {'name': 'spin', 'type': ['rotate', 'translate'], 'axis': ['y', 'z'], 'pivot': [[8, 4, 8], [8, 12, 8]],
              'groups': ['ring_lower', 'ring_upper'], 'synced': 'no', 'sync_gap': 'send `load` to clients'}
        good = entry('starhaven:fabricator', animation={'classes': ['powered'], 'states': [st]})
        self.assertEqual(A.state_types(st), ['rotate', 'translate'])
        self.assertTrue(A.is_point([8, 4, 8]) and not A.is_point([[8, 4, 8]]))
        errs, _ = A.validate_entry(good, 'x')
        self.assertEqual([e for e in errs if 'spin' in e or 'synced' in e], [])
        bad_sync = entry('starhaven:fabricator', animation={'classes': ['powered'], 'states': [dict(st, synced='maybe')]})
        self.assertTrue(any('synced' in e for e in A.validate_entry(bad_sync, 'x')[0]))
        old_path = entry('starhaven:fabricator', deliver={'format': 'item_flat', 'files': ['incoming/fabricator/x.png'],
                                                          'optional': ['fabricator/y.png (optional)']})
        errs = A.validate_entry(old_path, 'x')[0]
        self.assertEqual(sum('must be a plain path' in e for e in errs), 2)
        part = entry('starhaven:fabricator_part', deliver={'format': 'java_block_model', 'files': [],
                                                           'with': 'starhaven:fabricator'})
        self.assertFalse(any('deliver.files' in w for w in A.validate_entry(part, 'x')[1]))

    def test_shared_headings_and_scoped_blocks(self):
        text = ('# T\n<!-- batch:shared:start -->\nall of them\n<!-- batch:shared:end -->\n'
                '<!-- batch:shared:start scope=creature,starhaven:jetpack -->\ncreatures only\n'
                '<!-- batch:shared:end -->\n<a id="starhaven:a"></a>\n\n### starhaven:a · starhaven:b\nshared\n'
                '<a id="starhaven:c"></a>\n\n### starhaven:c\nc\n')
        self.assertEqual(A.heading_ids('### starhaven:a · starhaven:b'), ['starhaven:a', 'starhaven:b'])
        self.assertEqual(A.spec_section(text, 'starhaven:b'), '### starhaven:a · starhaven:b\nshared\n')
        path = os.path.join(self.tmp, 'D.md')
        with open(path, 'w') as fh:
            fh.write(text)
        self.assertEqual(A.shared_block(path), 'all of them\n\ncreatures only')
        self.assertEqual(A.shared_block(path, [{'id': 'starhaven:x', 'kind': 'block', 'category': 'industrial'}]),
                         'all of them')
        self.assertEqual(A.shared_block(path, [{'id': 'starhaven:x', 'kind': 'creature', 'category': 'wildlife'}]),
                         'all of them\n\ncreatures only')
        self.assertEqual(A.shared_block(path, [{'id': 'starhaven:jetpack', 'kind': 'armor', 'category': 'x'}]),
                         'all of them\n\ncreatures only')

    def test_armor_materials_are_registry_ids(self):
        ids = A.armor_material_ids()
        self.assertIn('starhaven:spacesuit', ids)

    def test_spec_section_cut(self):
        text = '# T\n## Power\n### starhaven:fan\nfan text\n#### detail\nmore\n### starhaven:fan_box\nbox\n## Next\n'
        self.assertEqual(A.spec_section(text, 'starhaven:fan'), '### starhaven:fan\nfan text\n#### detail\nmore\n')
        self.assertEqual(A.spec_section(text, 'starhaven:fan_box'), '### starhaven:fan_box\nbox\n')
        self.assertIsNone(A.spec_section(text, 'starhaven:fa'))

    def test_registry_ids_source(self):
        ids, src = A.registry_ids()
        self.assertIn('starhaven:fabricator', ids)
        self.assertTrue(src)


class Batch(Tmp):
    def test_bundle(self):
        spec = os.path.join(self.tmp, 'SPEC.md')
        with open(spec, 'w') as fh:
            fh.write('# Spec\n## Power\n### starhaven:fabricator\nA bench with a gantry.\n### starhaven:other\nx\n')
        fab = entry('starhaven:fabricator', spec_doc=spec + '#starhaven:fabricator',
                    current={'models': ['assets/starhaven/models/block/machine/fabricator/ber_head.json'],
                             'textures': ['assets/starhaven/textures/block/machine/fabricator_0.png'],
                             'java': ['com/starhaven/client/machine/FabricatorRenderer.java']})
        sec = entry('starhaven:hidden_boss', kind='boss', category='bosses', spoiler=True, spec_doc=spec)
        man = os.path.join(self.tmp, 'manifest.json')
        with open(man, 'w') as fh:
            json.dump({'assets': [fab, sec]}, fh)
        out = os.path.join(self.tmp, 'out')
        code, log = quiet(make_batch.main, ['industrial', 'bosses', '--name', 'b01', '--manifest', man, '--out', out, '--zip'])
        self.assertEqual(code, 0, log)
        brief = open(os.path.join(out, 'b01', 'BRIEF.md')).read()
        self.assertIn('A bench with a gantry.', brief)
        self.assertNotIn('hidden_boss', brief)
        self.assertIn('1 spoiler asset(s)', brief)
        self.assertIn('## 1. Platform', brief)               # technical essentials cut from TECHNICAL_STANDARDS
        self.assertNotIn('## 13. Notes for integration', brief)
        for ref in ('assets/starhaven/models/block/machine/fabricator/ber_head.json',
                    'assets/starhaven/textures/block/machine/fabricator_0.png',
                    'assets/starhaven/blockstates/fabricator.json',
                    'com/starhaven/client/machine/FabricatorRenderer.java'):
            self.assertTrue(os.path.exists(os.path.join(out, 'b01', 'reference', ref)), ref)
        self.assertTrue(os.path.exists(os.path.join(out, 'b01.zip')))
        self.assertEqual([e['id'] for e in json.load(open(os.path.join(out, 'b01', 'manifest.json')))['assets']],
                         ['starhaven:fabricator'])
        notes = os.path.join(self.tmp, 'notes.md')
        with open(notes, 'w') as fh:
            fh.write('The player said: more pipes.')
        shot = os.path.join(self.tmp, 'shot.png')
        from PIL import Image
        Image.new('RGBA', (8, 8)).save(shot)
        with open(spec, 'a') as fh:
            fh.write('<!-- batch:shared:start scope=industrial -->\n## Rules\nmachine rule\n<!-- batch:shared:end -->\n'
                     '<!-- batch:shared:start scope=wildlife -->\ncreature rule\n<!-- batch:shared:end -->\n')
        code, log = quiet(make_batch.main, ['starhaven:fabricator', '--name', 'b02', '--manifest', man, '--out', out,
                                            '--notes', notes, '--attach', shot])
        self.assertEqual(code, 0, log)
        brief = open(os.path.join(out, 'b02', 'BRIEF.md')).read()
        self.assertIn('## Notes for this batch', brief)
        self.assertIn('more pipes', brief)
        self.assertIn('### Rules', brief)                         # shared block, headings one level down
        self.assertIn('machine rule', brief)
        self.assertNotIn('creature rule', brief)                  # scoped to another category
        self.assertIn('regenerate: python3 tools/assets/make_batch.py starhaven:fabricator', brief)
        self.assertTrue(os.path.exists(os.path.join(out, 'b02', 'reference', 'attached', 'shot.png')))
        self.assertIn('`fabricator/fabricator.bbmodel`', brief)    # delivery paths <id>/<file>
        code, log = quiet(make_batch.main, ['bosses', '--name', 's01', '--manifest', man, '--out', out, '--spoilers'])
        self.assertEqual(code, 0, log)
        brief = open(os.path.join(out, 's01', 'BRIEF.md')).read()
        self.assertTrue(brief.startswith('# SPOILERS'))
        self.assertIn('hidden_boss', brief)


class MasterList(Tmp):
    def test_master_list_and_progress(self):
        import master_list as ML
        spec = os.path.join(self.tmp, 'SPEC.md')
        with open(spec, 'w') as fh:
            fh.write('### starhaven:fabricator\nx\n### starhaven:battery_bank\nx\n### starhaven:crab\nx\n')
        st = {'name': 'pulse', 'type': 'translate', 'groups': ['pulse'], 'synced': 'no', 'sync_gap': 'add `flow`'}
        pub = [entry('starhaven:fabricator', spec_doc=spec + '#starhaven:fabricator', category='manufacturing'),
               entry('starhaven:battery_bank', spec_doc=spec + '#starhaven:battery_bank', category='energy_storage',
                     animation={'classes': ['level'], 'states': [st]}),
               entry('starhaven:crab', kind='creature', category='wildlife', priority='medium',
                     spec_doc=spec + '#starhaven:crab', deliver={'format': 'bbmodel_entity', 'files': []}),
               entry('starhaven:old_lamp', status='ok_reference', priority='low', spec_doc=spec)]
        spo = [entry('starhaven:secret_blade', kind='item', category='tools_weapons', spoiler=True, spec_doc=spec)]
        for name, assets in (('pub.json', pub), ('spo.json', spo)):
            with open(os.path.join(self.tmp, name), 'w') as fh:
                json.dump({'assets': assets}, fh)
        out = os.path.join(self.tmp, 'docs')
        args = ['--manifest', os.path.join(self.tmp, 'pub.json'), '--spoiler-manifest', os.path.join(self.tmp, 'spo.json'),
                '--out-dir', out]
        code, log = quiet(ML.main, args)
        self.assertEqual(code, 0, log)
        master = open(os.path.join(out, 'ASSET_MASTER_LIST.md')).read()
        prog = open(os.path.join(out, 'ASSET_PROGRESS.md')).read()
        for text in (master, prog):
            self.assertNotIn('secret_blade', text)                 # spoilers as counts only
        self.assertIn('**4 public assets**, plus **1 spoiler assets**', master)
        self.assertIn('| `starhaven:battery_bank` | `pulse` | add `flow` |', master)   # code gap
        self.assertIn('`b01_pilot_machines`', prog)
        self.assertIn('| `starhaven:crab` | `b02_wildlife` | ✅ |', prog)
        self.assertIn('Not batched (1', prog)
        self.assertIn('secret_blade', open(os.path.join(out, 'SPOILER_BATCHES.md')).read())
        # filled tracker cells and the log survive a rewrite
        prog = prog.replace('| `starhaven:crab` | `b02_wildlife` | ✅ | — |', '| `starhaven:crab` | `b02_wildlife` | ✅ | 2026-12-07 |')
        prog = prog.replace('- YYYY-MM-DD: …', '- 2026-12-07: crab delivered')
        with open(os.path.join(out, 'ASSET_PROGRESS.md'), 'w') as fh:
            fh.write(prog)
        self.assertEqual(quiet(ML.main, args + ['--check'])[0], 0)
        quiet(ML.main, args)
        again = open(os.path.join(out, 'ASSET_PROGRESS.md')).read()
        self.assertIn('| `starhaven:crab` | `b02_wildlife` | ✅ | 2026-12-07 |', again)
        self.assertIn('- 2026-12-07: crab delivered', again)
        code, log = quiet(ML.main, args + ['--ids', 'b01_pilot_machines'])
        self.assertEqual(log.split(), ['starhaven:battery_bank', 'starhaven:fabricator'])


class Guard(Tmp):
    SCRIPT = r'''
import os, sys
sys.path.insert(0, sys.argv[1])
import external_guard
from PIL import Image
d = sys.argv[2]
open(os.path.join(d, 'prot.json'), 'w').write('generated')
with open(os.path.join(d, 'sub', 'x.json'), 'a') as fh: fh.write('generated')
Image.new('RGBA', (2, 2)).save(os.path.join(d, 'prot.png'))
os.remove(os.path.join(d, 'keep.txt'))
os.replace(os.path.join(d, 'tmp.txt'), os.path.join(d, 'prot.json'))
import pathlib
pathlib.Path(d, 'prot.json').write_text('generated')
open(os.path.join(d, 'free.json'), 'w').write('generated')
print('reads', open(os.path.join(d, 'prot.json')).read())
'''

    def test_guard_skips_only_protected_paths(self):
        d = os.path.join(self.tmp, 'w')
        os.makedirs(os.path.join(d, 'sub'))
        for f, c in (('prot.json', 'external'), ('sub/x.json', 'external'), ('keep.txt', 'external'), ('tmp.txt', 't')):
            with open(os.path.join(d, f), 'w') as fh:
                fh.write(c)
        from PIL import Image
        Image.new('RGBA', (2, 2), (1, 2, 3, 255)).save(os.path.join(d, 'prot.png'))
        before = open(os.path.join(d, 'prot.png'), 'rb').read()
        reg = os.path.join(self.tmp, 'reg.json')
        with open(reg, 'w') as fh:
            json.dump({'assets': [{'id': 'starhaven:t', 'paths': [os.path.join(d, 'prot.json'), os.path.join(d, 'prot.png'),
                                                                  os.path.join(d, 'keep.txt'), os.path.join(d, 'sub') + '/']}]}, fh)
        script = os.path.join(self.tmp, 'gen.py')
        with open(script, 'w') as fh:
            fh.write(self.SCRIPT)
        art = os.path.join(A.ROOT, 'tools', 'art')
        env = dict(os.environ, STARHAVEN_EXTERNAL_ASSETS=reg)
        env.pop('STARHAVEN_ALLOW_EXTERNAL_OVERWRITE', None)
        r = subprocess.run([sys.executable, script, art, d], env=env, capture_output=True, text=True)
        self.assertEqual(r.returncode, 0, r.stderr)
        self.assertEqual(open(os.path.join(d, 'prot.json')).read(), 'external')
        self.assertEqual(open(os.path.join(d, 'sub', 'x.json')).read(), 'external')
        self.assertEqual(open(os.path.join(d, 'prot.png'), 'rb').read(), before)
        self.assertTrue(os.path.exists(os.path.join(d, 'keep.txt')))
        self.assertEqual(open(os.path.join(d, 'free.json')).read(), 'generated')
        self.assertIn('reads external', r.stdout)
        self.assertEqual(r.stdout.count('[external] skipped'), 6)
        self.assertIn('6 write(s) to externally owned files skipped', r.stdout)
        env['STARHAVEN_ALLOW_EXTERNAL_OVERWRITE'] = '1'
        r = subprocess.run([sys.executable, script, art, d], env=env, capture_output=True, text=True)
        self.assertEqual(open(os.path.join(d, 'prot.json')).read(), 'generated')

    def test_every_generator_imports_the_guard(self):
        missing = []
        for f in sorted(glob.glob(os.path.join(A.ROOT, 'tools', 'data', 'generate_*.py'))):
            if 'import external_guard' not in open(f).read():
                missing.append(os.path.relpath(f, A.ROOT))
        for f in sorted(glob.glob(os.path.join(A.ROOT, 'tools', 'art', '*.py'))):
            src = open(f).read()
            writes = '.save(' in src or "'w')" in src or "'wb')" in src
            if writes and not any(k in src for k in ('import external_guard', 'from pixelkit', 'import pixelkit',
                                                     'import machinekit', 'from machinekit', 'import generate_',
                                                     'from generate_')) and not f.endswith('external_guard.py'):
                missing.append(os.path.relpath(f, A.ROOT))
        self.assertEqual(missing, [])


def find_mc():
    jars = glob.glob(os.path.expanduser('~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/'
                                        '1.21.1-*/minecraft-merged-1.21.1-*.jar'))
    jars += glob.glob(os.path.join(A.ROOT, '.gradle', 'loom-cache', 'minecraftMaven', 'net', 'minecraft',
                                   'minecraft-merged-*', '1.21.1-*', '*.jar'))
    jars = [j for j in jars if 'sources' not in j]
    return jars[0] if jars else None


PROBE = r'''
import com.starhaven.client.imported.*;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

public class Probe {
    public static void main(String[] a) {
        ModelPart root = TinyCritterGeometry.tinyCritter().bakeRoot();
        HierarchicalModel<Entity> m = new HierarchicalModel<>() {
            public ModelPart root() { return root; }
            public void setupAnim(Entity e, float a1, float a2, float a3, float a4, float a5) {}
        };
        ModelPart body = root.getChild("body"), head = body.getChild("head"), leg = body.getChild("leg_l");
        System.out.println("parts " + root.getAllParts().count() + " head " + head.x + " " + head.y + " " + head.z);
        for (long ms : new long[]{0, 250, 750}) {
            root.getAllParts().forEach(ModelPart::resetPose);
            KeyframeAnimations.animate(m, TinyCritterAnimations.WALK, ms, 1f, new Vector3f());
            System.out.println("walk " + ms + " " + leg.xRot + " " + body.y + " " + body.yScale);
        }
        root.getAllParts().forEach(ModelPart::resetPose);
        KeyframeAnimations.animate(m, TinyCritterAnimations.IDLE, 500, 1f, new Vector3f());
        System.out.println("idle 500 " + head.xRot + " " + head.yRot);
        float[] out = new float[3];
        BerKeyframes.sample(TinyFanBoxParts.SPIN_UP, TinyFanBoxParts.FAN, BerKeyframes.ROTATION, 0.5f, out);
        System.out.println("ber 0.5 " + out[2]);
        BerKeyframes.sample(TinyFanBoxParts.RUNNING, TinyFanBoxParts.FAN, BerKeyframes.ROTATION, 1.25f, out);
        System.out.println("ber 1.25 " + out[2]);
    }
}
'''


class Java(Tmp):
    def test_generated_java_compiles_and_runs_against_minecraft(self):
        mc = find_mc()
        if not (shutil.which('javac') and mc):
            self.skipTest('no JDK or mapped Minecraft 1.21.1 jar in the Gradle cache')
        g = os.path.expanduser('~/.gradle/caches/modules-2/files-2.1')
        libs = []
        for grp in ('org.joml', 'com.google.guava', 'com.mojang', 'org.slf4j', 'org.apache.logging.log4j',
                    'com.google.code.gson', 'it.unimi.dsi', 'org.apache.commons', 'io.netty'):
            libs += [j for j in glob.glob(os.path.join(g, grp, '**', '*.jar'), recursive=True) if 'sources' not in j]
        if not any('joml' in j for j in libs):
            self.skipTest('joml not in the Gradle cache')
        null = os.path.join(self.tmp, 'none.json')
        with open(null, 'w') as fh:
            json.dump({'assets': []}, fh)
        src = []
        for name, target in (('tiny_critter', 'entity'), ('tiny_fan_box', 'animated_block')):
            out = os.path.join(self.tmp, name)
            code, log = quiet(I.main, [os.path.join(SAMPLES, name + '.bbmodel'), '--id', 'starhaven:' + name,
                                       '--target', target, '--out', out, '--manifest', null])
            self.assertEqual(code, 0, log)
            src += glob.glob(os.path.join(out, 'java', '**', '*.java'), recursive=True)
        probe = os.path.join(self.tmp, 'Probe.java')
        with open(probe, 'w') as fh:
            fh.write(PROBE)
        cls = os.path.join(self.tmp, 'classes')
        cp = os.pathsep.join([mc] + libs)
        r = subprocess.run(['javac', '-nowarn', '-d', cls, '-cp', cp] + src + [probe], capture_output=True, text=True)
        self.assertEqual(r.returncode, 0, r.stderr[-3000:])
        r = subprocess.run(['java', '-cp', os.pathsep.join([cls, cp]), 'Probe'], capture_output=True, text=True)
        self.assertEqual(r.returncode, 0, r.stderr[-3000:])
        lines = dict((ln.split(' ', 1)[0] + (' ' + ln.split()[1] if ln.startswith(('walk', 'idle', 'ber')) else ''), ln.split())
                     for ln in r.stdout.splitlines() if ln.strip())
        self.assertEqual(lines['parts'][1], '7')
        self.assertEqual([float(x) for x in lines['parts'][3:6]], [0.0, -1.0, -4.0])
        bb = A.BBModel(os.path.join(SAMPLES, 'tiny_critter.bbmodel'))
        walk = I.tracks(bb, [x for x in bb.animations if x['name'] == 'walk'][0], False)
        idle = I.tracks(bb, [x for x in bb.animations if x['name'] == 'idle'][0], False)
        import math
        for ms in (0, 250, 750):
            v = [float(x) for x in lines[f'walk {ms}'][2:]]
            self.assertAlmostEqual(v[0], math.radians(I.sample(walk['leg_l']['rotation'], ms / 1000, 1, True)[0]), 4)
            self.assertAlmostEqual(v[1], -5 - I.sample(walk['body']['position'], ms / 1000, 1, True)[1], 4)
            self.assertAlmostEqual(v[2], I.sample(walk['body']['scale'], ms / 1000, 1, True)[1], 4)
        hx, hy = (float(x) for x in lines['idle 500'][2:])
        sx, sy, _ = I.sample(idle['head']['rotation'], 0.5, 2, True)
        self.assertAlmostEqual(hx, math.radians(sx), 4)
        self.assertAlmostEqual(hy, math.radians(sy), 4)
        fb = A.BBModel(os.path.join(SAMPLES, 'tiny_fan_box.bbmodel'))
        up = I.tracks(fb, [x for x in fb.animations if x['name'] == 'spin_up'][0], True)['fan']['rotation']
        run = I.tracks(fb, [x for x in fb.animations if x['name'] == 'running'][0], True)['fan']['rotation']
        self.assertAlmostEqual(float(lines['ber 0.5'][2]), I.sample(up, 0.5, 2, False)[2], 3)
        self.assertAlmostEqual(float(lines['ber 1.25'][2]), I.sample(run, 1.25, 1, True)[2], 3)


# ------------------------------------------------------------------------------------------------ block textures

import import_textures as IT  # noqa: E402
import master_list as ML  # noqa: E402
import texture_assets as TA  # noqa: E402


def tex_entry(name, specs, batch='t01_moon', spoiler=False, **kw):
    """A minimal valid texture_block entry: ``specs`` = {file name: spec}."""
    files = []
    for fn, s in specs.items():
        files.append(f'{name}/{fn}')
        if s.get('frames', 1) > 1:
            files.append(f'{name}/{fn}.mcmeta')
    e = {'id': f'starhaven:{name}', 'name': name, 'kind': 'texture_block', 'category': 'terrain', 'priority': 'high',
         'status': 'needs_improvement', 'spoiler': spoiler, 'purpose': 'test', 'world': 'moon', 'batch': batch,
         'spec_doc': f'docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:{name}',
         'current': {'models': [], 'textures': [s['path'] for s in specs.values()], 'renderer': 'baked_json'},
         'deliver': {'format': 'png_texture', 'files': files}, 'orientation': 'none', 'transparent': ['none'],
         'emissive': ['none'], 'texture': {'px_per_block': 16, 'files': specs}, 'limitations': [], 'direction': 'x'}
    e.update(kw)
    return e


def spec(path, **kw):
    s = {'path': path, 'size': [16, 16], 'alpha': 'opaque', 'tiling': 'seamless', 'faces': ['all'], 'frames': 1}
    s.update(kw)
    return s


def drawn(w=16, h=16, alpha=255):
    """A deliberate texture: soft waves of four greys with a period of 16 (runs of texels, no speckle, wraps
    seamlessly; an animation strip repeats it per frame)."""
    import math
    from PIL import Image
    im = Image.new('RGBA', (w, h))
    for y in range(h):
        for x in range(w):
            v = 120 + 8 * round(1.5 * (math.sin(2 * math.pi * x / 16) + math.cos(2 * math.pi * y / 16)))
            im.putpixel((x, y), (v, v, v + 4, alpha))
    return im


class Textures(Tmp):
    def test_texture_entry_schema(self):
        good = tex_entry('lunar_rock', {'lunar_rock.png': spec('assets/starhaven/textures/block/lunar_rock.png')})
        errs, warns = A.validate_entry(good, 'x: ')
        self.assertEqual(errs, [])
        self.assertEqual(warns, [])
        bad = tex_entry('lunar_rock', {'lunar_rock.png': spec('p', size=[15, 16], alpha='glassy', tiling='wobbly'),
                                       'anim.png': spec('q', frames=4)}, batch='moon')
        bad['deliver']['files'] = ['lunar_rock/lunar_rock.png', 'elsewhere/x.png', 'lunar_rock/anim.png']
        errs = A.validate_entry(bad, 'x: ')[0]
        for needle in ('"batch"', 'size [15, 16]', "alpha 'glassy'", "tiling 'wobbly'", 'must sit in the asset folder',
                       'needs frametime', 'anim.png.mcmeta'):
            self.assertTrue(any(needle in e for e in errs), (needle, errs))
        leak = tex_entry('lunar_rock', {'lunar_rock.png': spec('p')}, spoiler=True)
        self.assertTrue(any('st<NN>' in e for e in A.validate_entry(leak, 'x: ')[0]))
        public_st = tex_entry('lunar_rock', {'lunar_rock.png': spec('p')}, batch='st01_secret')
        self.assertTrue(any('spoiler batches' in e for e in A.validate_entry(public_st, 'x: ')[0]))
        wrong = tex_entry('lunar_rock', {'lunar_rock.png': spec('p')}, category='industrial')
        self.assertTrue(any('category of a block texture' in e for e in A.validate_entry(wrong, 'x: ')[0]))
        self.assertTrue(A.BATCH_RE.match('t12a_ores_sol') and A.BATCH_RE.match('st02_x')
                        and not A.BATCH_RE.match('b01_pilot'))

    def test_metrics(self):
        from PIL import Image
        flat = Image.new('RGBA', (16, 16), (100, 100, 100, 255))
        m = A.texture_metrics(flat)
        self.assertEqual((m['colours'], m['clear'], m['semi'], m['isolated']), (1, 0, 0, 0.0))
        checker = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                checker.putpixel((x, y), (0, 0, 0, 255) if (x + y) % 2 else (255, 255, 255, 255))
        self.assertEqual(A.texture_metrics(checker)['isolated'], 1.0)
        band = Image.new('RGBA', (16, 16))
        for y in range(16):                                  # a ramp top to bottom: the wrap is one big step
            for x in range(16):
                band.putpixel((x, y), (60 + 10 * y, 60, 60, 255))
        m = A.texture_metrics(band)
        self.assertGreater(m['seam_y'], 2)
        self.assertLess(m['seam_x'], 0.5)
        sprite = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for y in range(16):
            sprite.putpixel((8, y), (40, 160, 40, 255))          # a one-texel stem is an outline, not speckle
        m = A.texture_metrics(sprite)
        self.assertEqual((m['isolated'], m['seam_x']), (0.0, None))
        strip = Image.new('RGBA', (16, 64), (10, 10, 10, 255))
        self.assertEqual(A.texture_metrics(strip)['size'], [16, 64])
        self.assertAlmostEqual(A.luminance_correlation(band, band), 1.0)

    def delivery(self, name, files, specs, extra_manifest=()):
        d = os.path.join(self.tmp, 't01_test')
        os.makedirs(os.path.join(d, name), exist_ok=True)
        for fn, img in files.items():
            if isinstance(img, str):
                with open(os.path.join(d, name, fn), 'w') as fh:
                    fh.write(img)
            else:
                img.save(os.path.join(d, name, fn))
        with open(os.path.join(d, 'manifest.json'), 'w') as fh:
            json.dump({'assets': [tex_entry(name, specs)] + list(extra_manifest)}, fh)
        return d

    def test_validate_png_texture(self):
        specs = {'tiny_rock.png': spec('assets/starhaven/textures/block/tiny_rock_nonexistent.png'),
                 'tiny_rock_top.png': spec('assets/starhaven/textures/block/tiny_rock_top_nonexistent.png',
                                           faces=['up'])}
        d = self.delivery('tiny_rock', {'tiny_rock.png': drawn(), 'tiny_rock_top.png': drawn()}, specs)
        code, out = quiet(V.main, [d])
        self.assertEqual(code, 0, out)
        rep = json.load(open(os.path.join(d, 'validation.json')))
        self.assertEqual((rep['errors'], rep['warnings']), (0, 0), rep)
        # wrong size, holes in an opaque face, an unknown name, a missing file
        from PIL import Image
        holed = drawn()
        holed.putpixel((2, 2), (0, 0, 0, 0))
        d = self.delivery('tiny_rock', {'tiny_rock.png': holed, 'tiny_rock_extra.png': drawn()}, specs)
        os.remove(os.path.join(d, 'tiny_rock', 'tiny_rock_top.png')) if os.path.exists(
            os.path.join(d, 'tiny_rock', 'tiny_rock_top.png')) else None
        code, out = quiet(V.main, [d])
        self.assertEqual(code, 1)
        self.assertIn('holes would show the void', out)
        self.assertIn('not a texture of starhaven:tiny_rock', out)
        self.assertIn('files not delivered for starhaven:tiny_rock: tiny_rock/tiny_rock_top.png', out)
        shutil.rmtree(d)
        d = self.delivery('tiny_rock', {'tiny_rock.png': drawn(32, 32), 'tiny_rock_top.png': drawn()}, specs)
        code, out = quiet(V.main, [d])
        self.assertIn('32x32 — this texture is 16x16', out)
        shutil.rmtree(d)
        # cut-out: semi-transparent edges are errors; animation strips need a valid .mcmeta
        cs = {'tiny_rock.png': spec('x.png', alpha='cutout', tiling='single'),
              'tiny_rock_top.png': spec('y.png', frames=4, frametime=5)}
        soft = drawn()
        soft.putpixel((0, 0), (10, 10, 10, 128))
        d = self.delivery('tiny_rock', {'tiny_rock.png': soft, 'tiny_rock_top.png': drawn(16, 64)}, cs)
        code, out = quiet(V.main, [d])
        self.assertIn('semi-transparent texels — cut-out textures', out)
        self.assertIn('tiny_rock_top.png.mcmeta is missing', out)
        shutil.rmtree(d)
        d = self.delivery('tiny_rock', {'tiny_rock.png': drawn(16, 16, 0), 'tiny_rock_top.png': drawn(16, 64),
                                        'tiny_rock_top.png.mcmeta': '{"animation": {"frametime": 0}}'}, cs)
        code, out = quiet(V.main, [d])
        self.assertIn('integer "frametime" >= 1', out)
        # noise and seams are warnings
        import random
        rnd = random.Random(4)
        noisy = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                v = rnd.randrange(256)
                noisy.putpixel((x, y), (v, v, v, 255))
        shutil.rmtree(d)
        d = self.delivery('tiny_rock', {'tiny_rock.png': noisy, 'tiny_rock_top.png': drawn()}, specs)
        code, out = quiet(V.main, [d])
        self.assertEqual(code, 0, out)
        rep = json.load(open(os.path.join(d, 'validation.json')))
        warns = [w for f in rep['files'] for w in f['warnings']]
        self.assertTrue(any('noise/speckle' in w for w in warns), warns)
        self.assertTrue(any('distinct colours' in w for w in warns), warns)

    def test_identical_to_current_warns(self):
        cur = 'assets/starhaven/textures/block/lunar_rock.png'
        from PIL import Image
        img = Image.open(os.path.join(A.RES, cur))
        d = self.delivery('lunar_rock', {'lunar_rock.png': img}, {'lunar_rock.png': spec(cur)})
        code, out = quiet(V.main, [d])
        rep = json.load(open(os.path.join(d, 'validation.json')))
        self.assertTrue(any('identical to the current texture' in w for f in rep['files'] for w in f['warnings']))

    def test_batch_bundle_has_contact_sheet_and_world_block(self):
        doc = os.path.join(self.tmp, 'TEX.md')
        with open(doc, 'w') as fh:
            fh.write('# T\n<!-- batch:shared:start scope=texture_block -->\nevery texture\n<!-- batch:shared:end -->\n'
                     '<!-- batch:shared:start scope=world_moon -->\nmoon palette\n<!-- batch:shared:end -->\n'
                     '<!-- batch:shared:start scope=world_mars -->\nmars palette\n<!-- batch:shared:end -->\n'
                     '<a id="starhaven:lunar_rock"></a>\n### starhaven:lunar_rock\nrock\n')
        e = tex_entry('lunar_rock', {'lunar_rock.png': spec('assets/starhaven/textures/block/lunar_rock.png')},
                      spec_doc=doc + '#starhaven:lunar_rock')
        man = os.path.join(self.tmp, 'manifest.json')
        with open(man, 'w') as fh:
            json.dump({'assets': [e]}, fh)
        code, log = quiet(make_batch.main, ['t01_moon', '--name', 't01_moon', '--out', self.tmp, '--manifest', man])
        self.assertEqual(code, 0, log)
        out = os.path.join(self.tmp, 't01_moon')
        self.assertTrue(os.path.exists(os.path.join(out, 'reference', 'contact_sheet_t01_moon.png')))
        self.assertTrue(os.path.exists(os.path.join(out, 'reference', 'assets/starhaven/textures/block/lunar_rock.png')))
        brief = open(os.path.join(out, 'BRIEF.md')).read()
        self.assertIn('moon palette', brief)
        self.assertNotIn('mars palette', brief)
        self.assertIn('every texture', brief)
        self.assertIn('Block textures (`png_texture`)', brief)
        self.assertNotIn('Always include the editable', brief)
        ore = dict(e, world='ores', host_world='mars')
        self.assertIn('mars palette', A.shared_block(doc, [ore]))

    def test_master_list_texture_batches(self):
        def mk(name, batch, spoiler=False):
            return tex_entry(name, {name + '.png': spec(f'assets/starhaven/textures/block/{name}.png')}, batch=batch,
                             spoiler=spoiler)
        pub = {e['id']: e for e in (mk('mars_rock', 't02_mars'), mk('lunar_rock', 't01_moon'),
                                    mk('lunar_ice', 't01_moon'), entry('starhaven:fabricator'))}
        batches, keep = ML.plan(pub)
        names = [n for n, _ in batches]
        self.assertEqual(names[-2:], ['t01_moon', 't02_mars'])
        self.assertEqual(sorted(e['id'] for e in dict(batches)['t01_moon']), ['starhaven:lunar_ice',
                                                                               'starhaven:lunar_rock'])
        self.assertFalse(any(n.endswith('_other') for n in names))
        spo = {e['id']: e for e in (mk('secret_stone', 'st01_secret', True),
                                    entry('starhaven:secret_boss', kind='boss', category='bosses', spoiler=True))}
        sp = ML.spoiler_plan(spo)
        self.assertEqual([n for n, _ in sp], ['s01', 'st01_secret'])
        path = os.path.join(self.tmp, 'P.md')
        with open(path, 'w') as fh:
            fh.write('| `st01_secret` | 1 | 2026-12-07 | ✅ | — |\n| `starhaven:lunar_rock` | `t01_moon` | ✅ | '
                     '2026-12-07 | ✅ | — | — |  |\n')
        rows, srows, _ = ML.read_existing(path)
        self.assertEqual(srows['st01_secret'][0], '2026-12-07')
        self.assertEqual(rows['starhaven:lunar_rock'][0], '2026-12-07')

    def test_every_block_texture_accounted_for_once(self):
        files, res, entries, errors, cat, spo = TA.outputs()
        self.assertEqual(errors, [])
        textures = TA.all_textures()
        owned = [t for ts in list(res['assets'].values()) + list(res['spoiler_assets'].values()) for t in ts]
        self.assertEqual(len(owned), len(set(owned)))
        self.assertEqual(set(owned) & set(res['covered']), set())
        self.assertEqual(set(owned) | set(res['covered']), set(textures))
        for bt in list(cat.BATCHES) + list(spo['BATCHES']):
            n = sum(len(e['texture']['files']) for e in entries.values() if e['batch'] == bt['name'])
            self.assertTrue(0 < n <= 40, (bt['name'], n))
        self.assertEqual([b['name'] for b in cat.BATCHES][:2], ['t01_moon', 't02_mars'])
        public_text = ''.join(t for p, t in files.items() if not p.startswith(A.SPOILER_ASSETS))
        for b in res['spoiler_assets']:
            self.assertNotIn(f'starhaven:{b}', public_text)
        self.assertEqual(TA.write_outputs(files, check=True), [], 'texture_assets.py outputs are stale: rerun it')

    def test_import_textures_stage_and_install(self):
        res, root = os.path.join(self.tmp, 'res'), os.path.join(self.tmp, 'root')
        cur = 'assets/starhaven/textures/block/tiny_rock.png'
        os.makedirs(os.path.dirname(os.path.join(res, cur)))
        os.makedirs(root)
        from PIL import Image
        Image.new('RGBA', (16, 16), (90, 90, 90, 255)).save(os.path.join(res, cur))
        d = self.delivery('tiny_rock', {'tiny_rock.png': drawn(), 'CHANGES_r2.md': 'brighter'},
                          {'tiny_rock.png': spec(cur)})
        reg = os.path.join(self.tmp, 'registry.json')
        old = (A.RES, A.ROOT, os.environ.get('STARHAVEN_EXTERNAL_ASSETS'))
        A.RES, A.ROOT = res, root
        os.environ['STARHAVEN_EXTERNAL_ASSETS'] = reg
        stage = os.path.join(self.tmp, 'stage')
        try:
            code, log = quiet(IT.main, [d, '--out', stage])
            self.assertEqual(code, 0, log)
            self.assertTrue(os.path.exists(os.path.join(stage, 'resources', cur)))
            self.assertTrue(os.path.exists(os.path.join(stage, 'compare_t01_test.png')))
            code, log = quiet(IT.main, [d, '--out', stage, '--install'])
            self.assertEqual(code, 1)
            self.assertIn('--replace', log)
            code, log = quiet(IT.main, [d, '--out', stage, '--install', '--replace'])
            self.assertEqual(code, 0, log)
            with Image.open(os.path.join(res, cur)) as now:
                self.assertEqual(A._rgba(now), A._rgba(drawn()))
            r = json.load(open(reg))
            self.assertEqual(r['assets'][0]['id'], 'starhaven:tiny_rock')
            self.assertEqual(r['assets'][0]['paths'], ['../res/' + cur])
            self.assertEqual(r['assets'][0]['revision'], 'r2')
            self.assertTrue(os.path.exists(os.path.join(root, 'art_src', 'tiny_rock', 'tiny_rock.png')))
            # a delivery with errors is refused, and --force never installs
            holed = drawn()
            holed.putpixel((1, 1), (0, 0, 0, 0))
            holed.save(os.path.join(d, 'tiny_rock', 'tiny_rock.png'))
            code, log = quiet(IT.main, [d, '--out', stage])
            self.assertEqual(code, 1)
            self.assertIn('not imported', log)
            self.assertEqual(quiet(IT.main, [d, '--out', stage, '--force', '--install'])[0], 2)
        finally:
            A.RES, A.ROOT = old[0], old[1]
            if old[2] is None:
                os.environ.pop('STARHAVEN_EXTERNAL_ASSETS', None)
            else:
                os.environ['STARHAVEN_EXTERNAL_ASSETS'] = old[2]


if __name__ == '__main__':
    unittest.main()
