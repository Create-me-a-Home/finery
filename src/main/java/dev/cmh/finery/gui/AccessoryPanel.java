package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.Element;
import dev.cmh.finery.gui.GuiTextures.TextureRegion;
import dev.cmh.finery.layout.CaseTable;
import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;
import dev.cmh.finery.layout.DropTarget;
import dev.cmh.finery.mixin.SlotPositionAccessor;
import dev.cmh.finery.slots.FineryPlayerHandler;
import io.wispforest.accessories.AccessoriesInternals;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.client.gui.AccessoriesInternalSlot;
import io.wispforest.accessories.networking.server.SyncCosmeticToggle;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The accessories mode of the player's inventory. In this mode the armour, offhand and crafting slots leave the
 * screen; Finery's accessory slots (Accessories' own slots, added to the inventory menu) fill 12 cases, and a case
 * with several slots unfolds them in a strip. The crafting area shows a summary of the effects of what is worn.
 * Only slot positions change: every click still goes through the inventory menu, which the server validates.
 */
public final class AccessoryPanel {
    /** The mode the inventory opens in; kept until the game closes. */
    public static boolean accessoriesMode;

    static final int[] COLUMN_X = {8, 77, 95};
    static final int[] ROW_Y = {8, 26, 44, 62};
    static final int OFFSCREEN = -10000;
    /** The toggle: the size of the recipe book button, just right of it (vanilla puts that one at 104,61). */
    public static final int TOGGLE_X = 126, TOGGLE_Y = 61, TOGGLE_W = 20, TOGGLE_H = 18;
    /** The effects summary, over the crafting area and above the toggle. */
    static final int EFFECTS_X = 116, EFFECTS_Y = 8, EFFECTS_W = 52, EFFECTS_H = 46, EFFECT_LINE = 9;
    static final int HIGHLIGHT = 0xFFFFD84A, EMPTY_CELL_SHADE = 0x80000000;
    static final Identifier BLOCK_ATLAS = new Identifier("textures/atlas/blocks.png");
    // Accessories stitches its slot icons into the block atlas.
    static final Identifier ACCESSORY_ICON = new Identifier("accessories", "gui/slot/ring");

    final PanelHost host;
    final PlayerScreenHandler handler;
    final MinecraftClient client = MinecraftClient.getInstance();
    final Map<Element, TextureRegion> textures = new EnumMap<>(Element.class);
    final Map<SlotRef, AccessoriesInternalSlot> byRef = new HashMap<>();
    List<Cell> cells = List.of();
    Cell openCell;
    Set<SlotRef> highlighted = Set.of();
    List<EffectLines.EffectLine> effects = List.of();
    final Map<String, ItemStack> effectIcons = new HashMap<>();
    int effectScroll;
    String signature = "";
    boolean placedAccessories;

    public AccessoryPanel(PanelHost host, PlayerScreenHandler handler) {
        this.host = host;
        this.handler = handler;
        loadTextures();
    }

    public boolean on() {
        return accessoriesMode;
    }

    /** Switches Armor <-> Accessories; closes the recipe book first, its button is hidden in the accessories mode. */
    public void toggle(boolean recipeBookOpen, ButtonWidget recipeButton) {
        accessoriesMode = !accessoriesMode;
        if (accessoriesMode && recipeBookOpen && recipeButton != null) recipeButton.onPress();
    }

    List<AccessoriesInternalSlot> slots() {
        return ((FineryPlayerHandler) handler).finery$accessorySlots();
    }

    // --- layout -----------------------------------------------------------------------------------------------

    /** Called before each frame: follows changes of slots and items, opens or closes the strip, places the slots. */
    public void beforeRender(int mouseX, int mouseY) {
        String next = signature();
        if (!next.equals(signature)) {
            signature = next;
            rebuild();
        }
        if (accessoriesMode) updateStrip(mouseX - host.finery$x(), mouseY - host.finery$y());
        place();
    }

    String signature() {
        StringBuilder sb = new StringBuilder().append(slots().size());
        for (AccessoriesInternalSlot slot : slots()) {
            sb.append(',').append(Registries.ITEM.getId(slot.getStack().getItem()));
        }
        return sb.toString();
    }

    void rebuild() {
        byRef.clear();
        Map<String, Integer> counts = new HashMap<>();
        Map<String, Integer> order = new HashMap<>();
        for (AccessoriesInternalSlot slot : slots()) {
            SlotRef ref = new SlotRef(slot.accessoriesContainer.getSlotName(), slot.getIndex());
            byRef.put(ref, slot);
            counts.merge(ref.slotType(), ref.index() + 1, Math::max);
            var type = slot.accessoriesContainer.slotType();
            order.putIfAbsent(ref.slotType(), type == null ? 0 : type.order());
        }
        // Accessories lists slot types by decreasing order.
        List<String> typeOrder = counts.keySet().stream()
                .sorted((a, b) -> order.get(a).equals(order.get(b)) ? a.compareTo(b) : Integer.compare(order.get(b), order.get(a)))
                .toList();
        cells = CaseTable.build(counts, typeOrder, ref -> byRef.get(ref).hasStack());
        openCell = openCell == null ? null : cells.stream().filter(c -> c.column() == openCell.column() && c.row() == openCell.row()).findFirst().orElse(null);
        effects = collectEffects();
        effectScroll = Math.min(effectScroll, Math.max(0, effects.size() - EFFECTS_H / EFFECT_LINE));
    }

    static void move(Slot slot, int x, int y) {
        ((SlotPositionAccessor) slot).finery$setX(x);
        ((SlotPositionAccessor) slot).finery$setY(y);
    }

    void place() {
        if (!accessoriesMode) {
            if (placedAccessories) {
                restoreVanilla();
                slots().forEach(slot -> move(slot, OFFSCREEN, OFFSCREEN));
                placedAccessories = false;
            }
            return;
        }
        placedAccessories = true;
        for (int i = 0; i <= 8; i++) move(handler.slots.get(i), OFFSCREEN, OFFSCREEN);
        move(handler.slots.get(PlayerScreenHandler.OFFHAND_ID), OFFSCREEN, OFFSCREEN);
        slots().forEach(slot -> move(slot, OFFSCREEN, OFFSCREEN));
        for (Cell cell : cells) {
            if (cell.primary() != null) move(byRef.get(cell.primary()), COLUMN_X[cell.column()], ROW_Y[cell.row()]);
        }
        if (openCell == null) return;
        int cx = COLUMN_X[openCell.column()], cy = ROW_Y[openCell.row()];
        List<SlotRef> strip = openCell.strip();
        for (int i = 0; i < strip.size(); i++) {
            move(byRef.get(strip.get(i)), openCell.column() == 0 ? cx - 20 - i * 18 : cx + 20 + i * 18, cy);
        }
        // Slots are hit-tested in menu order: a case under the open strip would steal its clicks, so it hides.
        for (Cell cell : cells) {
            if (cell == openCell || cell.primary() == null) continue;
            Slot other = byRef.get(cell.primary());
            for (SlotRef ref : strip) {
                Slot s = byRef.get(ref);
                if (Math.abs(other.x - s.x) < 16 && Math.abs(other.y - s.y) < 16) {
                    move(other, OFFSCREEN, OFFSCREEN);
                    break;
                }
            }
        }
    }

    /** Vanilla positions of the crafting, armour and offhand slots (PlayerScreenHandler). */
    void restoreVanilla() {
        move(handler.slots.get(0), 154, 28);
        for (int i = 0; i < 4; i++) {
            move(handler.slots.get(1 + i), 98 + (i % 2) * 18, 18 + (i / 2) * 18);
            move(handler.slots.get(5 + i), 8, 8 + i * 18);
        }
        move(handler.slots.get(PlayerScreenHandler.OFFHAND_ID), 77, 62);
    }

    // --- strips and drops -------------------------------------------------------------------------------------

    static boolean within(int x, int y, int w, int h, double px, double py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    /** The case under a point relative to the frame, among the cases on screen. */
    Cell cellAt(double rx, double ry) {
        for (Cell cell : cells) {
            if (cell.primary() == null) continue;
            Slot slot = byRef.get(cell.primary());
            if (slot.x != OFFSCREEN && within(slot.x - 1, slot.y - 1, 18, 18, rx, ry)) return cell;
        }
        return null;
    }

    /** x, y, width, height of the open strip with its case, relative to the frame. */
    int[] stripRect() {
        int cx = COLUMN_X[openCell.column()], cy = ROW_Y[openCell.row()];
        int n = openCell.strip().size();
        int left = openCell.column() == 0 ? cx - 20 - (n - 1) * 18 : cx;
        int right = openCell.column() == 0 ? cx + 16 : cx + 20 + (n - 1) * 18 + 16;
        return new int[]{left - 4, cy - 4, right - left + 8, 24};
    }

    boolean overOpenStrip(double rx, double ry) {
        if (openCell == null || openCell.strip().isEmpty()) return false;
        int[] r = stripRect();
        return within(r[0], r[1], r[2], r[3], rx, ry);
    }

    /** Screen coordinates: whether a click there is on the open strip (not outside the inventory). */
    public boolean overOpenStripScreen(double mouseX, double mouseY) {
        return accessoriesMode && overOpenStrip(mouseX - host.finery$x(), mouseY - host.finery$y());
    }

    /** The case under the pointer; the open strip covers the cases under it, but not its own case. */
    Cell hoveredCell(double rx, double ry) {
        Cell cell = cellAt(rx, ry);
        return cell != openCell && overOpenStrip(rx, ry) ? null : cell;
    }

    void updateStrip(double rx, double ry) {
        Cell hovered = hoveredCell(rx, ry);
        Cell next = hovered != null ? hovered : (overOpenStrip(rx, ry) ? openCell : null);
        if (next != null && next.strip().isEmpty()) next = null;
        ItemStack carried = handler.getCursorStack();
        Set<SlotRef> highlight = Set.of();
        if (hovered != null && !carried.isEmpty()) {
            if (DropTarget.of(hovered, ref -> byRef.get(ref).canInsert(carried), ref -> byRef.get(ref).hasStack()) instanceof DropTarget.OpenStrip open) {
                highlight = open.highlight();
            }
        } else if (next != null && next == openCell) {
            highlight = highlighted;
        }
        highlighted = highlight;
        openCell = next;
    }

    /** @return true if the panel handled the click (eye, or a drop on a case that goes to one of its hidden slots) */
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!accessoriesMode) return false;
        double rx = mouseX - host.finery$x(), ry = mouseY - host.finery$y();
        ItemStack carried = handler.getCursorStack();
        AccessoriesInternalSlot eye = carried.isEmpty() ? eyeAt(rx, ry) : null;  // carrying an item, a click drops it
        if (button == 0 && eye != null) {
            AccessoriesInternals.getNetworkHandler().sendToServer(SyncCosmeticToggle.of(null, eye.accessoriesContainer.slotType(), eye.getIndex()));
            return true;
        }
        Cell hovered = hoveredCell(rx, ry);
        if (hovered != null && !carried.isEmpty()
                && DropTarget.of(hovered, ref -> byRef.get(ref).canInsert(carried), ref -> byRef.get(ref).hasStack()) instanceof DropTarget.Direct direct
                && !direct.slot().equals(hovered.primary())) {
            host.finery$click(byRef.get(direct.slot()), button);
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!accessoriesMode || !within(EFFECTS_X, EFFECTS_Y, EFFECTS_W, EFFECTS_H, mouseX - host.finery$x(), mouseY - host.finery$y())) return false;
        int max = Math.max(0, effects.size() - EFFECTS_H / EFFECT_LINE);
        effectScroll = Math.max(0, Math.min(max, effectScroll - (int) Math.signum(amount)));
        return true;
    }

    // --- eye ----------------------------------------------------------------------------------------------------

    /** The eye sits on a slot's top-right corner; it shows on hover, and stays (crossed) while the slot is hidden. */
    boolean eyeVisible(AccessoriesInternalSlot slot) {
        return slot.x != OFFSCREEN && (slot == host.finery$focusedSlot() || !slot.accessoriesContainer.shouldRender(slot.getIndex()));
    }

    AccessoriesInternalSlot eyeAt(double rx, double ry) {
        for (AccessoriesInternalSlot slot : slots()) {
            if (eyeVisible(slot) && within(slot.x + 11, slot.y - 3, 7, 7, rx, ry)) return slot;
        }
        return null;
    }

    // --- drawing ------------------------------------------------------------------------------------------------

    /** After the inventory background (screen coordinates): effects, empty cases, strip, slot frames. */
    public void drawBackground(DrawContext context) {
        if (!accessoriesMode) return;
        int x = host.finery$x(), y = host.finery$y();
        // Covers the crafting area painted in the background, even with no effect to list: first with the pack's
        // plain background pixel (the tooltip background is slightly see-through), then the tooltip look.
        context.drawTexture(new Identifier(GuiTextures.INVENTORY), x + EFFECTS_X - 3, y + EFFECTS_Y - 4, EFFECTS_W + 6, EFFECTS_H + 8, 88, 10, 1, 1, 256, 256);
        TooltipBackgroundRenderer.render(context, x + EFFECTS_X, y + EFFECTS_Y, EFFECTS_W, EFFECTS_H, 0);
        drawEffects(context, x, y);
        for (Cell cell : cells) {
            if (cell.primary() == null) {
                int cx = x + COLUMN_X[cell.column()], cy = y + ROW_Y[cell.row()];
                drawRegion(context, Element.SLOT, cx - 1, cy - 1, 18, 18);
                context.fill(cx, cy, cx + 16, cy + 16, EMPTY_CELL_SHADE);
            }
        }
        if (openCell != null && !openCell.strip().isEmpty()) {
            int[] r = stripRect();
            drawRegion(context, Element.STRIP, x + r[0], y + r[1], r[2], r[3]);
        }
        for (AccessoriesInternalSlot slot : slots()) {
            if (slot.x != OFFSCREEN) drawRegion(context, Element.SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
    }

    /** After the inventory foreground (coordinates relative to the frame): highlights, eyes, toggle icon. */
    public void drawForeground(DrawContext context) {
        // The toggle shows where it leads: an accessory from the armour, a chestplate from the accessories.
        if (accessoriesMode) {
            context.drawItem(new ItemStack(Items.IRON_CHESTPLATE), TOGGLE_X + 2, TOGGLE_Y + 1);
        } else {
            context.drawSprite(TOGGLE_X + 2, TOGGLE_Y + 1, 0, 16, 16, client.getSpriteAtlas(BLOCK_ATLAS).apply(ACCESSORY_ICON));
        }
        if (!accessoriesMode) return;
        for (SlotRef ref : highlighted) {
            Slot slot = byRef.get(ref);
            if (slot != null && slot.x != OFFSCREEN) context.drawBorder(slot.x - 1, slot.y - 1, 18, 18, HIGHLIGHT);
        }
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 300);  // above items
        for (AccessoriesInternalSlot slot : slots()) {
            if (eyeVisible(slot)) {
                boolean shown = slot.accessoriesContainer.shouldRender(slot.getIndex());
                drawRegion(context, shown ? Element.EYE : Element.EYE_OFF, slot.x + 11, slot.y - 3, 7, 7);
            }
        }
        context.getMatrices().pop();
    }

    /** After everything (screen coordinates): the name of an empty accessory slot under the pointer. */
    public void drawTooltip(DrawContext context, int mouseX, int mouseY) {
        if (accessoriesMode && handler.getCursorStack().isEmpty()
                && host.finery$focusedSlot() instanceof AccessoriesInternalSlot s && !s.hasStack()) {
            context.drawTooltip(client.textRenderer, s.getTooltipData(), Optional.empty(), mouseX, mouseY);
        }
    }

    void drawEffects(DrawContext context, int x, int y) {
        int visible = EFFECTS_H / EFFECT_LINE;
        for (int i = 0; i < visible && effectScroll + i < effects.size(); i++) {
            EffectLines.EffectLine line = effects.get(effectScroll + i);
            context.getMatrices().push();
            context.getMatrices().translate(x + EFFECTS_X, y + EFFECTS_Y + i * EFFECT_LINE, 0);
            context.getMatrices().scale(0.5f, 0.5f, 1);
            ItemStack icon = effectIcons.get(line.itemId());
            if (icon != null) context.drawItem(icon, 0, 0);
            context.drawText(client.textRenderer, client.textRenderer.trimToWidth(line.text(), (EFFECTS_W - 10) * 2), 18, 4, 0xFFE8E8E8, false);
            context.getMatrices().pop();
        }
    }

    List<EffectLines.EffectLine> collectEffects() {
        List<EffectLines.WornItem> worn = new ArrayList<>();
        effectIcons.clear();
        for (AccessoriesInternalSlot slot : slots()) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) continue;
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            effectIcons.putIfAbsent(id, stack);
            List<String> attributes = new ArrayList<>();
            AccessoriesAPI.getAttributeModifiers(stack, client.player, slot.accessoriesContainer.getSlotName(), slot.getIndex())
                    .getAttributeModifiers(false).entries().forEach(e -> attributes.add(attributeLine(e.getKey(), e.getValue()).getString()));
            List<Text> extra = new ArrayList<>();
            var accessory = AccessoriesAPI.getOrDefaultAccessory(stack);
            accessory.getAttributesTooltip(stack, slot.accessoriesContainer.slotType(), extra, TooltipContext.BASIC);
            accessory.getExtraTooltip(stack, extra, TooltipContext.BASIC);
            worn.add(new EffectLines.WornItem(id, attributes, extra.stream().map(Text::getString).toList()));
        }
        return EffectLines.collect(worn);
    }

    /** Same wording as vanilla attribute tooltips ("+1 Armor"). */
    static Text attributeLine(EntityAttribute attribute, EntityAttributeModifier modifier) {
        double d = modifier.getValue();
        if (modifier.getOperation() != EntityAttributeModifier.Operation.ADDITION) d *= 100.0;
        else if (attribute.equals(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE)) d *= 10.0;
        String key = (d >= 0 ? "attribute.modifier.plus." : "attribute.modifier.take.") + modifier.getOperation().getId();
        return Text.translatable(key, ItemStack.MODIFIER_FORMAT.format(Math.abs(d)), Text.translatable(attribute.getTranslationKey()))
                .formatted(d >= 0 ? Formatting.BLUE : Formatting.RED);
    }

    // --- textures -----------------------------------------------------------------------------------------------

    void loadTextures() {
        for (Element element : Element.values()) {
            TextureRegion region = GuiTextures.resolve(element, id -> client.getResourceManager().getResource(new Identifier(id)).isPresent());
            if (region.textureWidth() == 0) {  // a pack's own finery texture: use the whole file
                int[] size = imageSize(region.texture());
                region = new TextureRegion(region.texture(), 0, 0, size[0], size[1], region.border(), size[0], size[1], -1, -1);
            }
            textures.put(element, region);
        }
    }

    int[] imageSize(String id) {
        try (InputStream in = client.getResourceManager().getResource(new Identifier(id)).orElseThrow().getInputStream();
             NativeImage image = NativeImage.read(in)) {
            return new int[]{image.getWidth(), image.getHeight()};
        } catch (Exception e) {
            return new int[]{16, 16};
        }
    }

    void drawRegion(DrawContext context, Element element, int x, int y, int width, int height) {
        TextureRegion region = textures.get(element);
        Identifier texture = new Identifier(region.texture());
        for (NineSlice.Blit b : NineSlice.split(region, x, y, width, height)) {
            context.drawTexture(texture, b.x(), b.y(), b.w(), b.h(), b.u(), b.v(), b.uw(), b.vh(),
                    region.textureWidth(), region.textureHeight());
        }
    }
}
