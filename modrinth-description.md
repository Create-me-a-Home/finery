# Finery

**Your accessories, right in the vanilla inventory. Trinkets mods included, no Trinkets needed.**

Finery is a modern home for [Accessories](https://modrinth.com/mod/accessories) slots, made for the [Create Me a Home](https://modrinth.com/modpack/create-me-a-home) modpack (Fabric, Minecraft 1.20.1). One button switches the inventory between your armour and your accessories, in place: no other screen, no wait for the server. And because Finery includes the Trinkets compatibility layer, mods made for Trinkets work with Accessories without installing Trinkets.

![The accessories mode: cases by body part beside the character, the effects summary in the crafting area](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/accessories.png)

## One button, two views

A button next to the recipe book switches Armor and Accessories. In the accessories mode, the armour column and the crafting area make room for twelve cases, each at the height of its body part. The rest of the inventory does not move.

| Armour | Accessories |
|---|---|
| ![The armour view with the Accessories button](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/armor.png) | ![The accessories view](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/accessories.png) |

- **Cases by body part:** hat, cape and back, belt, shoes; face, necklace, charm, anklet; hands, rings, wrists, and everything else.
- **Strips:** a case with several slots (two rings, cape and back) unfolds them when you hover it or drag an item over it. Drop an item on a case and it goes to the only free slot that takes it.
- **Shift-click** fills accessories first in the accessories mode, armour first in the armour mode.
- **Creative too:** the creative inventory tab has the same button.

![A strip of ring slots unfolded from its case](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/strip.png)

## Show what you want to show

A small bubble on each item tells whether your character wears it visibly: green shown, red hidden, grey hidden behind another item of the same place. Cases that are a single place on the character (hat, cape and back, face, necklace, hands, shoes) show one item at a time, like a radio button: click a grey bubble to show that item instead. The case shows the item you see on the character.

![Cape and backpack share the back: one is shown, the other waits behind it](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/single-place.png)

## Everything you wear, added up

The crafting area becomes a summary of the effects of everything you wear, armour included ("+10 Armor"). Hover a line to see which items give it.

![The summary's tooltip lists the items behind an effect](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/summary.png)

## Made to fit your pack

- **Your resource pack's look:** slots and strips are cut from the inventory texture in use. A resource pack can also style Finery directly with `assets/finery/textures/gui/*.png`.
- **No clutter:** no text on screen, empty slots show what they take, and names are in the tooltips. Other mods' buttons that would sit over the cases step aside in the accessories mode.
- **The Whispering Amulet:** Finery's own charm, a rare fishing treasure. It has a little secret.

| Vanilla textures | Create Style Interface |
|---|---|
| ![The accessories view with vanilla textures](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/accessories-vanilla.png) | ![The accessories view with Create Style Interface](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/accessories.png) |

![The creative inventory tab with the Accessories button](https://github.com/Create-me-a-Home/finery/raw/main/docs/images/1.0.0/creative.png)

## Supported mods

- **Accessories** provides the slots and storage used by Finery and is required.
- **Trinkets mods** work without Trinkets: Finery includes TCLayer, the Trinkets compatibility layer for Accessories, and provides `trinkets`. Do not install the standalone TCLayer or Trinkets alongside Finery.
- Mods using **Accessories**, **Trinkets**, or its Curios compatibility can use their compatible accessory slots. Other mods' slots join the case they stand for (the Aether's rings with the rings, its gloves with the hands; Trinkets slots by body part).
- Examples exercised in the modpack include **The Aether** (rings, gloves, and cape), **Create** (goggles, drawn by Finery so they follow the head; Extra Trinkets adds wrench and clipboard slots), and **Sophisticated Backpacks**.

These examples are not an exhaustive list; the available slots depend on the installed mods and their compatibility with Accessories.

Finery is needed on both the client and the server. When one side does not have it, the inventory stays vanilla and Accessories works as before. Requires Fabric API and Accessories 1.0.0-beta.49 or newer.

## Works well with

- **The Aether** ([Modrinth](https://modrinth.com/mod/aether), [GitHub](https://github.com/The-Aether-Team/The-Aether)): for its rings, gloves and cape, each in the case of its body part.
- **Create Fabric** ([Modrinth](https://modrinth.com/mod/create-fabric), [GitHub](https://github.com/Fabricators-of-Create/Create)): for the engineer's goggles, drawn by Finery so they follow the head.
- **Extra Trinkets** ([Modrinth](https://modrinth.com/mod/extra-trinkets), [GitHub](https://github.com/Teal-Wolf-25-v2/Extra-Trinkets)): for its wrench and clipboard slots.
- **Sophisticated Backpacks (Unoffical Fabric port)** ([Modrinth](https://modrinth.com/mod/sophisticated-backpacks-unoffical-fabric-port), [GitHub](https://github.com/Salandora/SophisticatedBackpacks)): for backpacks worn on the back.
- **Create Style Interface** ([Modrinth](https://modrinth.com/resourcepack/create-style-interface)): for a Create-styled inventory; Finery's cases follow it.

## Credits

- **TCLayer**, the Trinkets compatibility layer for Accessories, by Blodhgarm ([wisp-forest/accessories](https://github.com/wisp-forest/accessories), MIT): included in Finery as `finery_trinkets`, maintained here since it is no longer updated upstream. See [LICENSE-TCLayer](https://github.com/Create-me-a-Home/finery/blob/main/LICENSE-TCLayer).
- **Trinkets API**, by Emi ([emilyploszaj/trinkets](https://github.com/emilyploszaj/trinkets), MIT), implemented by TCLayer. See [LICENSE-Trinkets](https://github.com/Create-me-a-Home/finery/blob/main/LICENSE-Trinkets).
- **Whispering Amulet texture:** `artifact_amulet` from [unused-textures](https://github.com/malcolmriley/unused-textures) by malcolmriley, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), unchanged.
