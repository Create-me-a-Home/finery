# Finery

A modern screen for [Accessories](https://modrinth.com/mod/accessories), made for the [Create Me a Home](https://modrinth.com/modpack/create-me-a-home) modpack (Fabric, Minecraft 1.20.1, client side).

- Your character appears on the left, with one slot per body part on the right. A body part with several slots (hat and face on the head, rings and gloves on the hands) unfolds them in a strip when you hover it or drag an item over it.
- No text on screen: empty slots show what they take, and names are in the tooltips.
- An eye on each slot hides what you wear without unequipping it.
- Appearance mode: the same slots hold the cosmetic items, and your character shows the result.
- A summary of the active effects of what you wear.
- It takes the look of your resource pack: its frame, slots and tab are cut from the inventory textures in use. A resource pack can also style Finery directly with `assets/finery/textures/gui/*.png`.

Accessories stays the engine: Finery only replaces its screen, so every mod that uses Accessories, Curios or Trinkets slots keeps working.

Requires Fabric API and Accessories 1.0.0-beta.49 or newer.

## Screenshots

Vanilla inventory textures:

![Finery with vanilla inventory textures](docs/screenshots/vanilla.png)

Create Style Interface resource pack:

![Finery with Create Style Interface](docs/screenshots/create-style.png)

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
