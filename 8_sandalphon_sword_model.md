# Date A Live: the new Sandalphon broadsword model

Your cyan-inlay greatsword model is now the look of **Broadsword - Sandalphon** (`datealive:sandalphon_sword`): the sword you get
with "Summon Sword", the one a Sandalphon spirit holds, and the one Energy Slash and Halvanhelev need.

## Install

Copy `src/` over your project. No Java changes and no new item, so nothing else to do.

| File | What it is |
|---|---|
| `models/item/greatsword.json` | Your model, unchanged (40 parts, glowing inlay and orb) |
| `textures/item/greatsword.png`, `greatsword_inlay.png` | Its textures, unchanged |
| `models/item/sandalphon_sword.json` | **Replaces** the old Sandalphon sword model. It's one line: "use the greatsword model" |

Your old `textures/item/sandalphon_sword.png` (if you have one) is no longer used. You can keep it or delete it.

If you edit the sword in Blockbench later, open and save `greatsword.json`. Sandalphon picks up the changes by itself.

## Checked

- Valid for 1.21.1: every part within the allowed size (-16 to 32), only allowed rotations (45°), all textures found.
- The glow uses NeoForge's `neoforge_data` light, the right key for 1.21.1, so the inlay and orb glow in the dark.
- In the inventory it points up-right like other swords and fills the slot (the tip and pommel touch the slot's edge).

## Check in game

1. How Sandalphon sits in your hand in third person (F5) and first person. Those angles come from the model's `display` settings;
   if the angle is off, change them in Blockbench (Display tab) on `greatsword.json`.
2. A Sandalphon spirit holding it: it's a big sword (about 1.8 blocks), as Sandalphon should be.
