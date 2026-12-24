"""Converts the mod's generated resources to the formats Minecraft 1.21.1 reads.

The generators in this folder write files for newer Minecraft. On the 1.21.1 branch, run this
after them (or after merging regenerated files from main):

    python3 to_1_21_1.py ../..

It is safe to run more than once. What it changes:
- Item models: 1.21.1 has no assets/<mod>/items/ definitions. Each item instead needs
  models/item/<item>.json, so one is written pointing at the model the definition used.
- Recipes: ingredients become {"item": ...} / {"tag": ...} objects instead of plain strings, and
  items renamed since 1.21.1 get their old names (iron_chain was chain).
- The Railway Guide recipe: book pages become JSON strings, as 1.21.1 stores them.
"""
import json
import os
import shutil
import sys

ROOT = sys.argv[1]
NS = 'zacs_ironhorse'
RES = os.path.join(ROOT, 'common/src/main/resources')
ASSETS = os.path.join(RES, 'assets', NS)
DATA = os.path.join(RES, 'data', NS)

# Vanilla items renamed after 1.21.1: new name -> 1.21.1 name.
RENAMED = {
    'minecraft:iron_chain': 'minecraft:chain',
}


def read(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def item_models():
    items_dir = os.path.join(ASSETS, 'items')
    if not os.path.isdir(items_dir):
        return 0
    written = 0
    for name in sorted(os.listdir(items_dir)):
        if not name.endswith('.json'):
            continue
        definition = read(os.path.join(items_dir, name))
        model = definition.get('model', {})
        if model.get('type') != 'minecraft:model':
            raise SystemExit(f'{name}: only plain model item definitions can be converted, not {model.get("type")}')
        target = os.path.join(ASSETS, 'models/item', name)
        own = f'{NS}:item/{name[:-5]}'
        if model['model'] != own:
            # A block item drawn with its block model.
            write(target, {'parent': model['model']})
            written += 1
        elif not os.path.exists(target):
            raise SystemExit(f'{name}: points at {own}, which does not exist')
    shutil.rmtree(items_dir)
    return written


def ingredient(value):
    if isinstance(value, list):
        return [ingredient(v) for v in value]
    if isinstance(value, dict):
        return value
    if value.startswith('#'):
        return {'tag': value[1:]}
    return {'item': RENAMED.get(value, value)}


def recipes():
    recipe_dir = os.path.join(DATA, 'recipe')
    changed = 0
    for name in sorted(os.listdir(recipe_dir)):
        path = os.path.join(recipe_dir, name)
        recipe = read(path)
        before = json.dumps(recipe, sort_keys=True)
        if 'key' in recipe:
            recipe['key'] = {k: ingredient(v) for k, v in recipe['key'].items()}
        if 'ingredients' in recipe:
            recipe['ingredients'] = [ingredient(v) for v in recipe['ingredients']]
        if 'ingredient' in recipe:
            recipe['ingredient'] = ingredient(recipe['ingredient'])
        book = recipe.get('result', {}).get('components', {}).get('minecraft:written_book_content')
        if book is not None:
            book['pages'] = [p if isinstance(p, str) else json.dumps(p, ensure_ascii=False) for p in book['pages']]
        if json.dumps(recipe, sort_keys=True) != before:
            write(path, recipe)
            changed += 1
    return changed


if __name__ == '__main__':
    print(f'item models written: {item_models()}')
    print(f'recipes converted: {recipes()}')
