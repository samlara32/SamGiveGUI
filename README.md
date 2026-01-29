# SamGiveGUI

SamGiveGUI is a lightweight in-game item viewer and give menu for Hytale. It is
designed for admins, creators, and quick testing workflows. Browse items, apply
filters, and give items to yourself or other players without digging through
commands or config files.

## Features

### Version

- Current release: 1.0.2

### Item details

- Item name and ID

### Item list and search

- Search by name or ID
- Tag search by prefixing with "#"
- Sort by category, name, weapon damage, or quality
- Hide or show hidden/developer items

### Filters

- Mods: show only items registered by a selected mod
- Categories: filter by main category and subcategory

### Giving items

If you are in creative mode or are a server operator, you can give items directly
from the list. Select quantity and target player, then confirm to add items to the
target inventory.

## Usage

- Run `/givegui` to open the GUI.
- Alias: `/ggui`

## Configuration

Access control is handled by server permissions/roles. If you need a dedicated
config for command gating, open an issue or submit a PR.

## License

MIT License. See `LICENSE`.

## Credits

UI elements inspired by and adapted from "JEI - Better Item Viewer"
by [drexhd](https://www.curseforge.com/members/drexhd/projects).
