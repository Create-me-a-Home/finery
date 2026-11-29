# Finery

[Accessories](https://modrinth.com/mod/accessories) slots in the vanilla inventory, made for the [Create Me a Home](https://modrinth.com/modpack/create-me-a-home) modpack (Fabric, Minecraft 1.20.1).

- A button next to the recipe book switches the inventory between Armor and Accessories, in place: no other screen to open, no wait for the server. In creative, the inventory tab has the same button.
- In the accessories mode, twelve cases take the place of the armour and sit beside your character, each at the height of its body part: hat, cape and back, belt, shoes; face, necklace, charm, anklet; hands, rings, wrists, and everything else. A case with several slots (two rings, cape and back) unfolds them in a strip when you hover it or drag an item over it. Other mods' slots join the case they stand for (the Aether's rings with the rings, its gloves with the hands; Trinkets slots by body part).
- Dropping an item on a case puts it in the only free slot that takes it. Shift-click fills accessories first in the accessories mode, armour first in the armour mode.
- A bubble on each item shows whether your character wears it visibly: green shown, grey hidden behind another item of the same place, red hidden. Cases that are a single place on the character (hat, cape and back, face, necklace, hands, shoes) show one item at a time, and the case shows that item: click a grey bubble to show another item instead.
- The Whispering Amulet, Finery's own charm, is a rare fishing treasure. It has a little secret.
- The crafting area adds up the effects of everything you wear, armour included ("+10 Armor"); hover a line to see which items give it.
- In the accessories mode, other mods' buttons over the cases are hidden (they come back with the armour).
- No text on screen: empty slots show what they take, and names are in the tooltips.
- It takes the look of your resource pack: slots and strips are cut from the inventory texture in use. A resource pack can also style Finery directly with `assets/finery/textures/gui/*.png`.

Accessories stays the engine and the storage: Finery adds Accessories' own slots to the inventory menu, so every mod that uses Accessories, Curios or Trinkets slots keeps working. Accessories' key opens the inventory in the accessories mode; the creative inventory keeps Accessories' own screen.

Finery is needed on both the client and the server. When one side does not have it, the inventory stays vanilla and Accessories works as before.

Requires Fabric API and Accessories 1.0.0-beta.49 or newer.

## Screenshots

Vanilla inventory textures:

![Finery with vanilla inventory textures](docs/screenshots/vanilla.png)

Create Style Interface resource pack:

![Finery with Create Style Interface](docs/screenshots/create-style.png)

## Credits

- Whispering Amulet texture: `artifact_amulet` from [unused-textures](https://github.com/malcolmriley/unused-textures) by malcolmriley, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), unchanged.

## Building

Requires Java 17.

```
./gradlew build
./gradlew test
```

The jar is written to `build/libs/`.

## AI notice

AI assistants help with the automation of this project: build, release, test and maintenance scripts, and the checks run before each release. They work under Peyrlac's direction: Peyrlac decides what is made, tests it and validates every change before it is released. The design and the artistic direction are Peyrlac's.

## License

GNU GPL v3, see [LICENSE](LICENSE), with additional terms in [NOTICE](NOTICE): forks must keep the credit and a link to the original, be marked as modified, and never be presented as someone else's work. Made by Peyrlac for the [Create Me a Home](https://modrinth.com/modpack/create-me-a-home) modpack.
