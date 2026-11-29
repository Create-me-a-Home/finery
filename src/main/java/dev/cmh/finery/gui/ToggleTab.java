package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.Element;
import dev.cmh.finery.gui.GuiTextures.TextureRegion;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

/**
 * The tab above the top-left of the inventory frame that switches Armor <-> Finery. It shows where it leads: an
 * accessory icon from the inventory, a chestplate from Finery. Drawn like a selected creative tab, from the textures
 * of the resource pack in use.
 */
public final class ToggleTab {
    static final int WIDTH = 26, HEIGHT = 32, LEFT = 4, RISE = 28;  // the tab overlaps the frame by HEIGHT - RISE px
    static final Identifier BLOCK_ATLAS = new Identifier("textures/atlas/blocks.png");
    // A slot icon: Accessories stitches its slot icons (not its group icons) into the block atlas.
    static final Identifier ACCESSORY_ICON = new Identifier("accessories", "gui/slot/ring");

    private static int left = LEFT;

    private ToggleTab() {}

    public static int left() { return left; }

    public static void setLeft(int value) { left = value; }

    public static boolean contains(int frameX, int frameY, double mouseX, double mouseY) {
        int x = frameX + left, y = frameY - RISE;
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < frameY;
    }

    /** @param toFinery true in the inventory (the tab leads to Finery), false in Finery (it leads back to the armour). */
    public static void draw(DrawContext context, int frameX, int frameY, boolean toFinery) {
        MinecraftClient client = MinecraftClient.getInstance();
        TextureRegion tab = GuiTextures.resolve(Element.TAB_ACTIVE, id -> client.getResourceManager().getResource(new Identifier(id)).isPresent());
        int x = frameX + left, y = frameY - RISE;
        int w = tab.textureWidth() == 0 ? WIDTH : tab.width(), h = tab.textureHeight() == 0 ? HEIGHT : tab.height();
        context.drawTexture(new Identifier(tab.texture()), x, y, WIDTH, HEIGHT, tab.u(), tab.v(), w, h,
                tab.textureWidth() == 0 ? WIDTH : tab.textureWidth(), tab.textureHeight() == 0 ? HEIGHT : tab.textureHeight());
        if (toFinery) {
            context.drawSprite(x + 5, y + 8, 0, 16, 16, client.getSpriteAtlas(BLOCK_ATLAS).apply(ACCESSORY_ICON));
        } else {
            context.drawItem(new ItemStack(Items.IRON_CHESTPLATE), x + 5, y + 8);
        }
    }
}
