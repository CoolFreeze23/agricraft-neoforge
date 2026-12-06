"""Checks the generated AgriCraft data: every mutation names plants that exist, and every plant, seed and
product item that the data names exists in Minecraft, AgriCraft or the mod its pack is for.

usage: python tools/check_data.py [mod jar or folder ...]
Item ids are checked against the vanilla item list (a JSON list of item ids in the file named by VANILLA_ITEMS, if set; or an extracted client jar given as a folder) and the item models and lang
files inside the given mod jars. Ids of mods with no jar given are listed as unchecked, not as errors."""
import json, os, re, sys, zipfile, glob

ROOT = os.path.join(os.path.dirname(__file__), '..')
GEN = os.path.join(ROOT, 'src', 'generated', 'resources')
MAIN = os.path.join(ROOT, 'src', 'main', 'resources')


def load_scope(base):
    plants, mutations, other = {}, [], []
    for path in glob.glob(os.path.join(base, 'data', '*', 'agricraft', '*', '**', '*.json'), recursive=True):
        rel = os.path.relpath(path, os.path.join(base, 'data')).replace(os.sep, '/')
        ns, _, kind, rest = rel.split('/', 3)
        rid = ns + ':' + rest[:-5]
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        if kind == 'plant':
            plants[rid] = data
        elif kind == 'mutation':
            mutations.append((rid, data))
        else:
            other.append((kind, rid, data))
    return plants, mutations, other


def known_items(jars):
    items = set()
    for jar in jars:
        names = zipfile.ZipFile(jar).namelist() if jar.endswith('.jar') else [
            os.path.relpath(p, jar).replace(os.sep, '/') for p in glob.glob(os.path.join(jar, '**', '*'), recursive=True)]
        for n in names:
            m = re.match(r'assets/([^/]+)/models/item/(.+)\.json$', n)
            if m:
                items.add(m.group(1) + ':' + m.group(2))
        if jar.endswith('.jar'):
            z = zipfile.ZipFile(jar)
            for n in names:
                if re.match(r'assets/[^/]+/lang/en_us\.json$', n):
                    try:
                        for k in json.loads(z.read(n).decode('utf-8', 'replace')):
                            m = re.match(r'(?:item|block)\.([^.]+)\.(.+)$', k)
                            if m:
                                items.add(m.group(1) + ':' + m.group(2))
                    except ValueError:
                        pass
    return items


def item_refs(plant):
    for key in ('seeds', 'products', 'clip_products'):
        for e in plant.get(key, []):
            if 'item' in e and not e['item'].startswith('#'):
                yield key, e['item']


def main():
    jars = sys.argv[1:]
    vanilla = set()
    vfile = os.environ.get('VANILLA_ITEMS', '')
    if vfile and os.path.exists(vfile):
        with open(vfile, encoding='utf-8') as f:
            d = json.load(f)
        vanilla = set(d if isinstance(d, list) else d.get('items', []))
    items = known_items(jars) | vanilla | known_items([MAIN, GEN])
    checked_ns = {i.split(':')[0] for i in items}
    base_plants, base_muts, _ = load_scope(GEN)
    errors, unchecked = [], set()
    scopes = [('base', GEN, base_plants, base_muts)]
    for pack in sorted(glob.glob(os.path.join(GEN, 'datapacks', '*'))):
        p, m, _ = load_scope(pack)
        scopes.append((os.path.basename(pack), pack, p, m))
    total_p = total_m = 0
    for name, _, plants, muts in scopes:
        visible = dict(base_plants)
        visible.update(plants)
        total_p += len(plants)
        total_m += len(muts)
        for rid, mut in muts:
            for k in ('child', 'parent1', 'parent2'):
                if mut[k] not in visible:
                    errors.append(f'{name}: mutation {rid} {k} {mut[k]} is not a plant')
        for rid, plant in plants.items():
            for key, item in item_refs(plant):
                ns = item.split(':')[0]
                if ns not in checked_ns:
                    unchecked.add(ns)
                elif item not in items:
                    errors.append(f'{name}: plant {rid} {key} item {item} does not exist')
    print(f'{total_p} plants, {total_m} mutations in {len(scopes)} scopes')
    if unchecked:
        print('unchecked item namespaces (no jar given):', ', '.join(sorted(unchecked)))
    for e in errors:
        print('ERROR', e)
    print(f'{len(errors)} errors')
    return 1 if errors else 0


if __name__ == '__main__':
    sys.exit(main())
