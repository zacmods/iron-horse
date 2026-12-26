"""Converts the mod's generated resources to the formats Minecraft 1.20.1 reads.

The generators in this folder write files for newer Minecraft. On the 1.20.1 branch, run this
after them (or after merging regenerated files from main):

    python3 to_1_20_1.py ../..

It first makes the 1.21.1 changes (to_1_21_1.py), then the further ones 1.20.1 needs. It is safe to
run more than once. What it changes on top of 1.21.1:
- Data folders have their older, plural names: recipes, loot_tables, tags/blocks, tags/items...
- Recipe results name their item with "item" rather than "id".
- The Railway Guide recipe becomes the mod's own recipe type (zacs_ironhorse:railway_guide),
  because a 1.20.1 recipe can't put a book's pages in its result. The mod builds the book itself.
"""
import json
import os
import shutil
import sys

import to_1_21_1 as older

ROOT = sys.argv[1]
RES = os.path.join(ROOT, 'common/src/main/resources')

# Newer name -> 1.20.1 name, for folders under data/<namespace>/ and data/<namespace>/tags/.
FOLDERS = {
    'recipe': 'recipes',
    'loot_table': 'loot_tables',
    'advancement': 'advancements',
    'structure': 'structures',
    'predicate': 'predicates',
    'item_modifier': 'item_modifiers',
    'function': 'functions',
}
TAG_FOLDERS = {
    'block': 'blocks',
    'item': 'items',
    'entity_type': 'entity_types',
    'fluid': 'fluids',
    'game_event': 'game_events',
}


def move_folder(parent, new, old):
    src = os.path.join(parent, new)
    if not os.path.isdir(src):
        return 0
    dst = os.path.join(parent, old)
    os.makedirs(dst, exist_ok=True)
    for name in os.listdir(src):
        shutil.move(os.path.join(src, name), os.path.join(dst, name))
    os.rmdir(src)
    return 1


def folders():
    moved = 0
    data = os.path.join(RES, 'data')
    for namespace in sorted(os.listdir(data)):
        base = os.path.join(data, namespace)
        for new, old in FOLDERS.items():
            moved += move_folder(base, new, old)
        tags = os.path.join(base, 'tags')
        if os.path.isdir(tags):
            for new, old in TAG_FOLDERS.items():
                moved += move_folder(tags, new, old)
    return moved


def recipes():
    recipe_dir = os.path.join(older.DATA, 'recipes')
    changed = 0
    for name in sorted(os.listdir(recipe_dir)):
        path = os.path.join(recipe_dir, name)
        recipe = older.read(path)
        before = json.dumps(recipe, sort_keys=True)
        result = recipe.get('result')
        if name == 'railway_guide.json':
            recipe = {'type': 'zacs_ironhorse:railway_guide', 'category': recipe.get('category', 'misc')}
        elif isinstance(result, dict) and 'id' in result:
            result['item'] = result.pop('id')
            result.pop('components', None)
        if json.dumps(recipe, sort_keys=True) != before:
            older.write(path, recipe)
            changed += 1
    return changed


if __name__ == '__main__':
    print(f'item models written: {older.item_models()}')
    recipe_dir = os.path.join(older.DATA, 'recipe')
    if os.path.isdir(recipe_dir):
        print(f'recipes converted for 1.21.1: {older.recipes()}')
    print(f'folders renamed: {folders()}')
    print(f'recipes converted for 1.20.1: {recipes()}')
