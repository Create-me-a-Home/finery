package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.Element;
import dev.cmh.finery.gui.GuiTextures.TextureRegion;
import dev.cmh.finery.item.FineryItems;
import dev.cmh.finery.layout.CaseTable;
import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;
import dev.cmh.finery.layout.DropTarget;
import dev.cmh.finery.layout.Visibility;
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
import net.minecraft.entity.EquipmentSlot;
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
    /** In creative, the next inventory opened is for the accessories mode (set by the toggle and Accessories' key). */
    private static boolean creativeRequest;

    /** Opens the player's inventory in the accessories mode, in creative too. */
    public static void openAccessories(MinecraftClient client) {
        accessoriesMode = true;
        creativeRequest = true;
        client.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(client.player));
    }

    public static boolean takeCreativeRequest() {
        boolean request = creativeRequest;
        creativeRequest = false;
        return request;
    }

    static final int[] COLUMN_X = {8, 77, 95};
    /** Height of the top of the frame the accessories mode takes over: cases, character and summary. */
    public static final int TOP_HEIGHT = 80;
    static final int[] ROW_Y = {8, 26, 44, 62};
    static final int OFFSCREEN = -10000;
    /** The toggle: the size of the recipe book button, just right of it (vanilla puts that one at 104,61). */
    public static final int TOGGLE_X = 126, TOGGLE_Y = 61, TOGGLE_W = 20, TOGGLE_H = 18;
    /** The toggle's texture, in the recipe book button's style: normal at v 0, hovered at v 19. A pack can replace it. */
    public static final Identifier TOGGLE_TEXTURE = new Identifier("finery", "textures/gui/toggle_button.png");

    /** A button in the recipe book button's style, for the toggle. */
    public static ButtonWidget toggleButton(int x, int y, ButtonWidget.PressAction onPress) {
        return new net.minecraft.client.gui.widget.TexturedButtonWidget(x, y, TOGGLE_W, TOGGLE_H, 0, 0, TOGGLE_H + 1, TOGGLE_TEXTURE, TOGGLE_W, 2 * TOGGLE_H + 1, onPress);
    }
    /** The effects summary, over the crafting area and above the toggle. */
    /** The crafting area painted in the background, covered in the accessories mode (right of column 2, above the toggle). */
    static final int COVER_X = 112, COVER_Y = 4, COVER_W = 60, COVER_H = 55;
    /** The summary's text area: 6 px of margin around its tooltip-style box (whose border adds 3 px sideways, 4 up and down). */
    static final int EFFECTS_X = COVER_X + 6 + 3, EFFECTS_Y = COVER_Y + 6 + 4, EFFECTS_W = COVER_W - 2 * (6 + 3), EFFECTS_H = COVER_H - 2 * (6 + 4), EFFECT_LINE = 7;
    static final int HIGHLIGHT = 0xFFFFD84A, EMPTY_CELL_SHADE = 0x80000000;

    final PanelHost host;
    final PlayerScreenHandler handler;
    final MinecraftClient client = MinecraftClient.getInstance();
    final Map<Element, TextureRegion> textures = new EnumMap<>(Element.class);
    final Map<SlotRef, AccessoriesInternalSlot> byRef = new HashMap<>();
    List<Cell> cells = List.of();
    Cell openCell;
    Set<SlotRef> highlighted = Set.of();
    /** A line of the effects summary: an optional item icon, its text, and what its tooltip lists. */
    record EffectRow(ItemStack icon, Text text, List<Text> tooltip) {}

    List<EffectRow> effects = List.of();
    /** A drawn line of the summary: long effects wrap onto several lines; the icon goes on the first one. */
    record EffectLine(EffectRow row, net.minecraft.text.OrderedText text, boolean first) {}

    List<EffectLine> lines = List.of();
    final Map<SlotRef, Cell> cellOf = new HashMap<>();
    /** What each accessory slot held at the last rebuild, to spot newly equipped items (null before the first). */
    Map<SlotRef, String> previousItems;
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
            // The shown flag too: a case shows its active item.
            sb.append(',').append(Registries.ITEM.getId(slot.getStack().getItem())).append(slot.accessoriesContainer.shouldRender(slot.getIndex()) ? '+' : '-');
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
        cells = CaseTable.build(counts, typeOrder, ref -> byRef.get(ref).hasStack(), this::shown);
        cellOf.clear();
        for (Cell cell : cells) {
            if (cell.primary() != null) cellOf.put(cell.primary(), cell);
            cell.strip().forEach(ref -> cellOf.put(ref, cell));
        }
        openCell = openCell == null ? null : cells.stream().filter(c -> c.column() == openCell.column() && c.row() == openCell.row()).findFirst().orElse(null);
        hideNewlyEquipped();
        effects = collectEffects();
        lines = wrap(effects);
        effectScroll = Math.min(effectScroll, Math.max(0, lines.size() - EFFECTS_H / EFFECT_LINE));
    }

    boolean shown(SlotRef ref) {
        AccessoriesInternalSlot slot = byRef.get(ref);
        return slot != null && slot.accessoriesContainer.shouldRender(slot.getIndex());
    }

    boolean occupied(SlotRef ref) {
        AccessoriesInternalSlot slot = byRef.get(ref);
        return slot != null && slot.hasStack();
    }

    static SlotRef ref(AccessoriesInternalSlot slot) {
        return new SlotRef(slot.accessoriesContainer.getSlotName(), slot.getIndex());
    }

    /** An item equipped in a single-place case where another item is shown arrives hidden: the shown one keeps the place. */
    void hideNewlyEquipped() {
        Map<SlotRef, String> items = new HashMap<>();
        byRef.forEach((ref, slot) -> items.put(ref, slot.hasStack() ? Registries.ITEM.getId(slot.getStack().getItem()).toString() : ""));
        if (previousItems != null) {
            items.forEach((ref, item) -> {
                boolean newlyEquipped = !item.isEmpty() && !item.equals(previousItems.getOrDefault(ref, ""));
                if (newlyEquipped && cellOf.containsKey(ref) && Visibility.hideOnEquip(cellOf.get(ref), ref, this::shown, this::occupied)) {
                    toggleRender(ref);
                }
            });
        }
        previousItems = items;
    }

    void toggleRender(SlotRef ref) {
        AccessoriesInternalSlot slot = byRef.get(ref);
        AccessoriesInternals.getNetworkHandler().sendToServer(SyncCosmeticToggle.of(null, slot.accessoriesContainer.slotType(), slot.getIndex()));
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

    /** @return true if the panel handled the click (bubble, or a drop on a case that goes to one of its hidden slots) */
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!accessoriesMode) return false;
        double rx = mouseX - host.finery$x(), ry = mouseY - host.finery$y();
        ItemStack carried = handler.getCursorStack();
        AccessoriesInternalSlot bubble = carried.isEmpty() ? bubbleAt(rx, ry) : null;  // carrying an item, a click drops it
        if (button == 0 && bubble != null) {
            SlotRef ref = ref(bubble);
            Visibility.toggles(cellOf.get(ref), ref, this::shown, this::occupied).forEach(this::toggleRender);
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
        int max = Math.max(0, lines.size() - EFFECTS_H / EFFECT_LINE);
        effectScroll = Math.max(0, Math.min(max, effectScroll - (int) Math.signum(amount)));
        return true;
    }

    // --- visibility bubble --------------------------------------------------------------------------------------

    Visibility.State bubbleState(AccessoriesInternalSlot slot) {
        SlotRef ref = ref(slot);
        return Visibility.state(ref, cellOf.get(ref), this::shown, this::occupied);
    }

    /** The bubble sits on an item's top-right corner; green shows on hover, grey and red stay. */
    boolean bubbleVisible(AccessoriesInternalSlot slot) {
        return slot.x != OFFSCREEN && slot.hasStack() && cellOf.containsKey(ref(slot))
                && (slot == host.finery$focusedSlot() || bubbleState(slot) != Visibility.State.GREEN);
    }

    AccessoriesInternalSlot bubbleAt(double rx, double ry) {
        for (AccessoriesInternalSlot slot : slots()) {
            if (bubbleVisible(slot) && within(slot.x + 12, slot.y - 3, 7, 7, rx, ry)) return slot;  // a little wider than the bubble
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
        context.drawTexture(new Identifier(GuiTextures.INVENTORY), x + COVER_X, y + COVER_Y, COVER_W, COVER_H, 88, 10, 1, 1, 256, 256);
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
        // The toggle shows where it leads: Finery's amulet from the armour, a chestplate from the accessories.
        context.drawItem(new ItemStack(accessoriesMode ? Items.IRON_CHESTPLATE : FineryItems.WHISPERING_AMULET), TOGGLE_X + 2, TOGGLE_Y + 1);
        if (!accessoriesMode) return;
        for (SlotRef ref : highlighted) {
            Slot slot = byRef.get(ref);
            if (slot != null && slot.x != OFFSCREEN) context.drawBorder(slot.x - 1, slot.y - 1, 18, 18, HIGHLIGHT);
        }
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 300);  // above items
        for (AccessoriesInternalSlot slot : slots()) {
            if (bubbleVisible(slot)) {
                Element bubble = switch (bubbleState(slot)) {
                    case GREEN -> Element.BUBBLE_GREEN;
                    case GREY -> Element.BUBBLE_GREY;
                    case RED -> Element.BUBBLE_RED;
                };
                drawRegion(context, bubble, slot.x + 13, slot.y - 2, 5, 5);
            }
        }
        context.getMatrices().pop();
    }

    /** After everything (screen coordinates): the name of an empty accessory slot, or what makes up an effect. */
    public void drawTooltip(DrawContext context, int mouseX, int mouseY) {
        if (!accessoriesMode || !handler.getCursorStack().isEmpty()) return;
        if (host.finery$focusedSlot() instanceof AccessoriesInternalSlot s && !s.hasStack()) {
            context.drawTooltip(client.textRenderer, s.getTooltipData(), Optional.empty(), mouseX, mouseY);
            return;
        }
        double rx = mouseX - host.finery$x(), ry = mouseY - host.finery$y();
        if (host.finery$focusedSlot() == null && !overOpenStrip(rx, ry) && within(EFFECTS_X, EFFECTS_Y, EFFECTS_W, EFFECTS_H, rx, ry)) {
            int line = effectScroll + (int) ((ry - EFFECTS_Y) / EFFECT_LINE);
            if (line < lines.size()) context.drawTooltip(client.textRenderer, lines.get(line).row().tooltip(), Optional.empty(), mouseX, mouseY);
        }
    }

    /** The summary's rows as drawn lines, at half scale: text wraps to the panel's width instead of being cut. */
    List<EffectLine> wrap(List<EffectRow> rows) {
        List<EffectLine> wrapped = new ArrayList<>();
        for (EffectRow row : rows) {
            int indent = row.icon() != null ? 18 : 2;  // half-scale pixels: room for the item icon
            boolean first = true;
            for (var text : client.textRenderer.wrapLines(row.text(), EFFECTS_W * 2 - indent - 2)) {
                wrapped.add(new EffectLine(row, text, first));
                first = false;
            }
        }
        return wrapped;
    }

    void drawEffects(DrawContext context, int x, int y) {
        int visible = EFFECTS_H / EFFECT_LINE;
        for (int i = 0; i < visible && effectScroll + i < lines.size(); i++) {
            EffectLine line = lines.get(effectScroll + i);
            context.getMatrices().push();
            context.getMatrices().translate(x + EFFECTS_X, y + EFFECTS_Y + i * EFFECT_LINE, 0);
            context.getMatrices().scale(0.5f, 0.5f, 1);
            if (line.first() && line.row().icon() != null) context.drawItem(line.row().icon(), 0, 0);
            context.drawText(client.textRenderer, line.text(), line.row().icon() != null ? 18 : 2, 4, 0xFFE8E8E8, false);
            context.getMatrices().pop();
        }
    }

    static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /**
     * The effects of everything worn, armour included: one line per attribute with its total (its tooltip lists the
     * items behind it), then the effect text of accessories that give no attribute, one per item.
     */
    List<EffectRow> collectEffects() {
        List<EffectSummary.Contribution> contributions = new ArrayList<>();
        Map<String, ItemStack> icons = new HashMap<>();
        for (int i = 0; i < ARMOR.length; i++) {
            ItemStack stack = handler.slots.get(5 + i).getStack();  // PlayerScreenHandler: 5 head to 8 feet
            if (stack.isEmpty()) continue;
            EquipmentSlot equipment = ARMOR[i];
            stack.getAttributeModifiers(equipment).entries().forEach(e -> contributions.add(contribution(stack, e.getKey(), e.getValue())));
        }
        List<EffectLines.WornItem> texts = new ArrayList<>();
        for (AccessoriesInternalSlot slot : slots()) {
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) continue;
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            icons.putIfAbsent(id, stack);
            AccessoriesAPI.getAttributeModifiers(stack, client.player, slot.accessoriesContainer.getSlotName(), slot.getIndex())
                    .getAttributeModifiers(false).entries().forEach(e -> contributions.add(contribution(stack, e.getKey(), e.getValue())));
            List<Text> extra = new ArrayList<>();
            var accessory = AccessoriesAPI.getOrDefaultAccessory(stack);
            accessory.getAttributesTooltip(stack, slot.accessoriesContainer.slotType(), extra, TooltipContext.BASIC);
            accessory.getExtraTooltip(stack, extra, TooltipContext.BASIC);
            texts.add(new EffectLines.WornItem(id, List.of(), extra.stream().map(Text::getString).toList()));
        }
        List<EffectRow> rows = new ArrayList<>();
        for (EffectSummary.Total total : EffectSummary.sum(contributions)) {
            EntityAttribute attribute = Registries.ATTRIBUTE.get(new Identifier(total.attribute()));
            if (attribute == null) continue;
            EntityAttributeModifier.Operation operation = EntityAttributeModifier.Operation.fromId(total.operation());
            List<Text> tooltip = new ArrayList<>();
            tooltip.add(attributeLine(attribute, total.total(), operation));
            for (EffectSummary.Contribution c : total.from()) {
                tooltip.add(Text.literal(c.itemName() + "  ").formatted(Formatting.GRAY).append(attributeLine(attribute, c.value(), operation)));
            }
            rows.add(new EffectRow(null, attributeLine(attribute, total.total(), operation), tooltip));
        }
        for (EffectLines.EffectLine line : EffectLines.collect(texts)) {
            ItemStack icon = icons.get(line.itemId());
            rows.add(new EffectRow(icon, Text.literal(line.text()), List.of(icon == null ? Text.literal(line.text()) : icon.getName())));
        }
        return rows;
    }

    static EffectSummary.Contribution contribution(ItemStack stack, EntityAttribute attribute, EntityAttributeModifier modifier) {
        return new EffectSummary.Contribution(Registries.ITEM.getId(stack.getItem()).toString(), stack.getName().getString(),
                String.valueOf(Registries.ATTRIBUTE.getId(attribute)), modifier.getOperation().getId(), modifier.getValue());
    }

    /** Same wording as vanilla attribute tooltips ("+1 Armor"). */
    static Text attributeLine(EntityAttribute attribute, double value, EntityAttributeModifier.Operation operation) {
        double d = value;
        if (operation != EntityAttributeModifier.Operation.ADDITION) d *= 100.0;
        else if (attribute.equals(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE)) d *= 10.0;
        String key = (d >= 0 ? "attribute.modifier.plus." : "attribute.modifier.take.") + operation.getId();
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
