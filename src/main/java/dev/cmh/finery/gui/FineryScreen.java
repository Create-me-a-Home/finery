package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.Element;
import dev.cmh.finery.gui.GuiTextures.TextureRegion;
import dev.cmh.finery.layout.DropTarget;
import dev.cmh.finery.layout.SlotLayout;
import dev.cmh.finery.layout.SlotLayout.Case;
import dev.cmh.finery.layout.SlotLayout.GroupInfo;
import dev.cmh.finery.layout.SlotLayout.Layout;
import dev.cmh.finery.layout.SlotLayout.SlotRef;
import dev.cmh.finery.mixin.AccessoriesMenuAccessor;
import dev.cmh.finery.mixin.SlotPositionAccessor;
import io.wispforest.accessories.AccessoriesInternals;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.client.AccessoriesMenu;
import io.wispforest.accessories.client.gui.AccessoriesInternalSlot;
import io.wispforest.accessories.data.SlotGroupLoader;
import io.wispforest.accessories.networking.holder.HolderProperty;
import io.wispforest.accessories.networking.holder.SyncHolderChange;
import io.wispforest.accessories.networking.server.SyncCosmeticToggle;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.Registries;
import net.minecraft.util.Formatting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finery's screen for the Accessories menu: the character on the left and body-part cases on the right, whose other
 * slots unfold in a strip, followed by charms and the player's inventory. It only moves the menu's slots; every
 * click still goes through the Accessories menu, which the server validates.
 */
public class FineryScreen extends HandledScreen<AccessoriesMenu> {
    static final int WIDTH = 176, HEIGHT = 206;
    static final int LEFT_X = 92, RIGHT_X = 146, CASE_Y = 9, CASE_STEP = 19;
    static final int CHARMS_Y = 76, INVENTORY_Y = 124, HOTBAR_Y = 182;
    static final int DOLL_X = 25, DOLL_Y = 8, DOLL_W = 50, DOLL_H = 64;
    static final int OFFSCREEN = -10000;
    static final int HIGHLIGHT = 0xFFFFD84A;
    /** Depth of strips and slot frames: above the character (drawn at z 50) and below the slot silhouettes (100). */
    static final int SLOT_Z = 90;
    static final int EFFECTS_X = -70, EFFECTS_Y = 8, EFFECTS_W = 62, EFFECTS_H = 64, EFFECT_LINE = 9;
    static final int HANGER_X = DOLL_X + DOLL_W - 10, HANGER_Y = DOLL_Y, HANGER_SIZE = 10;
    static final int APPEARANCE_TINT = 0xFFB07CFF;

    final Map<SlotRef, AccessoriesInternalSlot> baseSlots = new HashMap<>();
    final Map<SlotRef, AccessoriesInternalSlot> cosmeticSlots = new HashMap<>();
    final Map<Element, TextureRegion> textures = new EnumMap<>(Element.class);
    Layout layout = new Layout(List.of(), List.of(), List.of());
    Case openCase;
    boolean openOnLeft;
    Set<SlotRef> highlighted = Set.of();
    int charmScroll;
    String occupancy = "";
    boolean appearance;
    List<EffectLines.EffectLine> effects = List.of();
    final Map<String, ItemStack> effectIcons = new HashMap<>();
    int effectScroll;

    public FineryScreen(AccessoriesMenu menu, PlayerInventory inventory, Text title) {
        super(menu, inventory, title);
        this.backgroundWidth = WIDTH;
        this.backgroundHeight = HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        loadTextures();
        indexSlots();
        rebuild();
    }

    // --- slots ------------------------------------------------------------------------------------------------

    void indexSlots() {
        baseSlots.clear();
        cosmeticSlots.clear();
        Map<Integer, Boolean> visible = ((AccessoriesMenuAccessor) (Object) handler).finery$getSlotToView();
        for (Slot slot : handler.slots) {
            if (slot instanceof AccessoriesInternalSlot s) {
                SlotRef ref = new SlotRef(s.accessoriesContainer.getSlotName(), s.getIndex());
                (s.isCosmetic ? cosmeticSlots : baseSlots).put(ref, s);
                visible.put(s.id, true);  // Finery places every slot itself
            }
        }
    }

    /** The slots shown in the current mode: the ones that act, or in Appearance mode the cosmetic ones. */
    Map<SlotRef, AccessoriesInternalSlot> shownSlots() {
        return appearance ? cosmeticSlots : baseSlots;
    }

    void rebuild() {
        appearance = handler.isCosmeticsOpen();
        effects = collectEffects();
        Map<String, Integer> counts = new HashMap<>();
        for (SlotRef ref : baseSlots.keySet()) {
            counts.merge(ref.slotType(), ref.index() + 1, Math::max);
        }
        List<GroupInfo> groups = new ArrayList<>();
        SlotGroupLoader.getGroups(client.player.getWorld(), !handler.areUniqueSlotsShown()).forEach(g ->
                groups.add(new GroupInfo(g.name(), g.order(), List.copyOf(g.slots()), g.icon().toString())));
        Map<SlotRef, AccessoriesInternalSlot> shown = shownSlots();
        layout = SlotLayout.build(groups, counts, ref -> shown.containsKey(ref) && shown.get(ref).hasStack());
        charmScroll = Math.min(charmScroll, SlotLayout.maxCharmScroll(layout.charms()));
        occupancy = occupancySignature();
        place();
    }

    String occupancySignature() {
        StringBuilder sb = new StringBuilder(handler.isCosmeticsOpen() ? "A" : "N");
        baseSlots.forEach((ref, slot) -> sb.append(slot.getStack().getItem()));  // effects follow the acting slots
        shownSlots().forEach((ref, slot) -> sb.append(ref).append(slot.hasStack() ? '1' : '0'));
        return sb.toString();
    }

    static void move(Slot slot, int x, int y) {
        ((SlotPositionAccessor) slot).finery$setX(x);
        ((SlotPositionAccessor) slot).finery$setY(y);
    }

    /** Puts every slot of the menu at its place on Finery's screen; slots not shown go off screen. */
    void place() {
        for (Slot slot : handler.slots) {
            move(slot, OFFSCREEN, OFFSCREEN);
        }
        // Player inventory: slots 4..30 main, 31..39 hotbar (see AccessoriesMenu); armour and offhand stay hidden.
        for (int i = 0; i < 27; i++) {
            move(handler.slots.get(4 + i), 8 + (i % 9) * 18, INVENTORY_Y + (i / 9) * 18);
        }
        for (int i = 0; i < 9; i++) {
            move(handler.slots.get(31 + i), 8 + i * 18, HOTBAR_Y);
        }
        Map<SlotRef, AccessoriesInternalSlot> shown = shownSlots();
        for (int i = 0; i < layout.left().size(); i++) {
            placeCase(shown, layout.left().get(i), LEFT_X, CASE_Y + i * CASE_STEP, true);
        }
        for (int i = 0; i < layout.right().size(); i++) {
            placeCase(shown, layout.right().get(i), RIGHT_X, CASE_Y + i * CASE_STEP, false);
        }
        List<List<SlotRef>> rows = SlotLayout.charmRows(layout.charms(), charmScroll);
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < rows.get(r).size(); c++) {
                Slot slot = shown.get(rows.get(r).get(c));
                if (slot != null) {
                    move(slot, 8 + c * 18, CHARMS_Y + r * 18);
                }
            }
        }
        // Vanilla hit-tests slots in menu order. Hide a case covered by the open strip so its slot cannot steal
        // clicks from a strip slot drawn above it.
        if (openCase != null) {
            List<Case> cases = new ArrayList<>(layout.left());
            cases.addAll(layout.right());
            for (Case c : cases) {
                if (c.equals(openCase)) continue;
                Slot other = shown.get(c.primary());
                if (other == null) continue;
                for (SlotRef ref : openCase.strip()) {
                    Slot strip = shown.get(ref);
                    if (strip != null && Math.abs(other.x - strip.x) < 16 && Math.abs(other.y - strip.y) < 16) {
                        move(other, OFFSCREEN, OFFSCREEN);
                        break;
                    }
                }
            }
        }
    }

    void placeCase(Map<SlotRef, AccessoriesInternalSlot> shown, Case c, int x, int y, boolean left) {
        Slot primary = shown.get(c.primary());
        if (primary != null) {
            move(primary, x, y);
        }
        if (c.equals(openCase)) {
            for (int i = 0; i < c.strip().size(); i++) {
                Slot slot = shown.get(c.strip().get(i));
                if (slot != null) {
                    move(slot, left ? x + 20 + i * 18 : x - 20 - i * 18, y);
                }
            }
        }
    }

    // --- strips and drops ------------------------------------------------------------------------------------

    Case caseAt(double mouseX, double mouseY) {
        for (int i = 0; i < layout.left().size(); i++) {
            if (isPointWithinBounds(LEFT_X - 1, CASE_Y + i * CASE_STEP - 1, 18, 18, mouseX, mouseY)) return layout.left().get(i);
        }
        for (int i = 0; i < layout.right().size(); i++) {
            if (isPointWithinBounds(RIGHT_X - 1, CASE_Y + i * CASE_STEP - 1, 18, 18, mouseX, mouseY)) return layout.right().get(i);
        }
        return null;
    }

    boolean overOpenStrip(double mouseX, double mouseY) {
        if (openCase == null || openCase.strip().isEmpty()) return false;
        int[] r = stripRect();
        return isPointWithinBounds(r[0], r[1], r[2], r[3], mouseX, mouseY);
    }

    /** x, y, width, height of the open strip, relative to the screen origin, frame included. */
    int[] stripRect() {
        boolean left = layout.left().contains(openCase);
        int index = (left ? layout.left() : layout.right()).indexOf(openCase);
        int y = CASE_Y + index * CASE_STEP - 4;
        int width = openCase.strip().size() * 18 + 6;
        int x = left ? LEFT_X + 17 : RIGHT_X - width + 1;
        return new int[]{x, y, width, 26};
    }

    void updateStrip(double mouseX, double mouseY) {
        // A strip can cover the other column; keep it open while the pointer crosses its slots.
        Case hovered = overOpenStrip(mouseX, mouseY) ? null : caseAt(mouseX, mouseY);
        Case next = hovered != null ? hovered : (overOpenStrip(mouseX, mouseY) ? openCase : null);
        if (next != null && next.strip().isEmpty()) next = null;
        ItemStack carried = handler.getCursorStack();
        Set<SlotRef> highlight = Set.of();
        if (hovered != null && !carried.isEmpty()) {
            if (DropTarget.of(hovered, ref -> accepts(ref, carried), this::occupied) instanceof DropTarget.OpenStrip open) {
                highlight = open.highlight();
            }
        } else if (next != null && next == openCase) {
            highlight = highlighted;
        }
        highlighted = highlight;
        if (next != openCase) {
            openCase = next;
            place();
        }
    }

    boolean accepts(SlotRef ref, ItemStack stack) {
        Slot slot = shownSlots().get(ref);
        return slot != null && slot.canInsert(stack);
    }

    boolean occupied(SlotRef ref) {
        Slot slot = shownSlots().get(ref);
        return slot != null && slot.hasStack();
    }

    @Override
    protected boolean isClickOutsideBounds(double mouseX, double mouseY, int left, int top, int button) {
        return !overOpenStrip(mouseX, mouseY) && super.isClickOutsideBounds(mouseX, mouseY, left, top, button);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && ToggleTab.contains(x, y, mouseX, mouseY)) {
            client.player.closeHandledScreen();  // closes the menu on the server too; the cursor item goes back
            client.setScreen(new InventoryScreen(client.player));
            return true;
        }
        if (button == 0 && isPointWithinBounds(HANGER_X, HANGER_Y, HANGER_SIZE, HANGER_SIZE, mouseX, mouseY)) {
            AccessoriesInternals.getNetworkHandler().sendToServer(SyncHolderChange.of(HolderProperty.COSMETIC_PROP, client.player, shown -> !shown));
            return true;
        }
        AccessoriesInternalSlot eye = eyeAt(mouseX, mouseY);
        if (button == 0 && eye != null) {
            AccessoriesInternals.getNetworkHandler().sendToServer(SyncCosmeticToggle.of(null, eye.accessoriesContainer.slotType(), eye.getIndex()));
            return true;
        }
        Case hovered = overOpenStrip(mouseX, mouseY) ? null : caseAt(mouseX, mouseY);
        ItemStack carried = handler.getCursorStack();
        if (hovered != null && !carried.isEmpty()
                && DropTarget.of(hovered, ref -> accepts(ref, carried), this::occupied) instanceof DropTarget.Direct direct
                && !direct.slot().equals(hovered.primary())) {
            Slot target = shownSlots().get(direct.slot());
            onMouseClick(target, target.id, button, SlotActionType.PICKUP);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (isPointWithinBounds(EFFECTS_X, EFFECTS_Y, EFFECTS_W, EFFECTS_H, mouseX, mouseY)) {
            int max = Math.max(0, effects.size() - EFFECTS_H / EFFECT_LINE);
            effectScroll = Math.max(0, Math.min(max, effectScroll - (int) Math.signum(amount)));
            return true;
        }
        if (isPointWithinBounds(7, CHARMS_Y - 1, 162, 36, mouseX, mouseY)) {
            int max = SlotLayout.maxCharmScroll(layout.charms());
            int next = Math.max(0, Math.min(max, charmScroll - (int) Math.signum(amount)));
            if (next != charmScroll) {
                charmScroll = next;
                place();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, amount);
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        if (!occupancySignature().equals(occupancy)) {
            rebuild();  // the first occupied slot shown in a case may have changed
        }
    }

    // --- drawing -----------------------------------------------------------------------------------------------

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateStrip(mouseX, mouseY);
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        drawRegion(context, Element.FRAME, x, y, WIDTH, HEIGHT);
        ToggleTab.draw(context, x, y, false);
        InventoryScreen.drawEntity(context, x + DOLL_X + DOLL_W / 2, y + DOLL_Y + DOLL_H - 4, 28,
                (float) (x + DOLL_X + DOLL_W / 2) - mouseX, (float) (y + DOLL_Y + 14) - mouseY, client.player);
        if (openCase != null && !openCase.strip().isEmpty()) {
            int[] r = stripRect();
            context.getMatrices().push();
            context.getMatrices().translate(0, 0, SLOT_Z);  // above the character
            drawRegion(context, Element.STRIP, x + r[0], y + r[1], r[2], r[3]);
            context.getMatrices().pop();
        }
        for (Slot slot : handler.slots) {
            if (slot.x != OFFSCREEN) {
                context.getMatrices().push();
                context.getMatrices().translate(0, 0, SLOT_Z);
                drawRegion(context, Element.SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
                context.getMatrices().pop();
            }
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        // No text on Finery's screen: no title, no "Inventory" label.
        drawEffects(context);
        drawRegion(context, Element.HANGER, HANGER_X, HANGER_Y, HANGER_SIZE, HANGER_SIZE);
        if (appearance) {
            context.drawBorder(HANGER_X - 1, HANGER_Y - 1, HANGER_SIZE + 2, HANGER_SIZE + 2, APPEARANCE_TINT);
        }
        for (Map.Entry<SlotRef, AccessoriesInternalSlot> e : shownSlots().entrySet()) {
            Slot slot = e.getValue();
            if (highlighted.contains(e.getKey()) && slot.x != OFFSCREEN) {
                context.drawBorder(slot.x - 1, slot.y - 1, 18, 18, HIGHLIGHT);
            } else if (appearance && slot.x != OFFSCREEN) {
                context.drawBorder(slot.x - 1, slot.y - 1, 18, 18, APPEARANCE_TINT);
            }
        }
        drawEyes(context);
    }

    // --- eye, effects ------------------------------------------------------------------------------------------

    /** The eye of a slot sits on its top-right corner; it shows on hover, and stays (crossed) while the slot is hidden. */
    boolean eyeVisible(AccessoriesInternalSlot slot) {
        return slot.x != OFFSCREEN && (slot == focusedSlot || !slot.accessoriesContainer.shouldRender(slot.getIndex()));
    }

    AccessoriesInternalSlot eyeAt(double mouseX, double mouseY) {
        for (AccessoriesInternalSlot slot : shownSlots().values()) {
            if (eyeVisible(slot) && isPointWithinBounds(slot.x + 11, slot.y - 3, 7, 7, mouseX, mouseY)) return slot;
        }
        return null;
    }

    void drawEyes(DrawContext context) {
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 300);  // above items
        for (AccessoriesInternalSlot slot : shownSlots().values()) {
            if (eyeVisible(slot)) {
                boolean shown = slot.accessoriesContainer.shouldRender(slot.getIndex());
                drawRegion(context, shown ? Element.EYE : Element.EYE_OFF, slot.x + 11, slot.y - 3, 7, 7);
            }
        }
        context.getMatrices().pop();
    }

    List<EffectLines.EffectLine> collectEffects() {
        List<EffectLines.WornItem> worn = new ArrayList<>();
        effectIcons.clear();
        for (AccessoriesInternalSlot slot : baseSlots.values()) {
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

    void drawEffects(DrawContext context) {
        if (effects.isEmpty()) return;
        context.fill(EFFECTS_X, EFFECTS_Y, EFFECTS_X + EFFECTS_W, EFFECTS_Y + EFFECTS_H, appearance ? 0x40000000 : 0x80000000);
        int color = appearance ? 0x80E8E8E8 : 0xFFE8E8E8;
        int visible = EFFECTS_H / EFFECT_LINE;
        for (int i = 0; i < visible && effectScroll + i < effects.size(); i++) {
            EffectLines.EffectLine line = effects.get(effectScroll + i);
            context.getMatrices().push();
            context.getMatrices().translate(EFFECTS_X + 1, EFFECTS_Y + 1 + i * EFFECT_LINE, 0);
            context.getMatrices().scale(0.5f, 0.5f, 1);
            ItemStack icon = effectIcons.get(line.itemId());
            if (icon != null) context.drawItem(icon, 0, 0);
            context.drawText(textRenderer, textRenderer.trimToWidth(line.text(), (EFFECTS_W - 10) * 2), 18, 4, color, false);
            context.getMatrices().pop();
        }
    }


    @Override
    protected void drawMouseoverTooltip(DrawContext context, int mouseX, int mouseY) {
        if (openCase != null && (caseAt(mouseX, mouseY) != null || overOpenStrip(mouseX, mouseY))) {
            mouseY += 22;  // below the open strip, which the tooltip would otherwise hide
        }
        if (handler.getCursorStack().isEmpty() && focusedSlot instanceof AccessoriesInternalSlot s && !s.hasStack()) {
            context.drawTooltip(textRenderer, s.getTooltipData(), java.util.Optional.empty(), mouseX, mouseY);
            return;
        }
        super.drawMouseoverTooltip(context, mouseX, mouseY);
    }

    // --- textures ----------------------------------------------------------------------------------------------

    void loadTextures() {
        textures.clear();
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
