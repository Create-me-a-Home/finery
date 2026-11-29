package dev.emi.trinkets.data;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.gson.*;
import dev.emi.trinkets.api.SlotGroup;
import dev.emi.trinkets.api.TrinketConstants;
import dev.emi.trinkets.compat.WrappingTrinketsUtils;
import io.wispforest.tclayer.ImmutableDelegatingMap;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceReloadListenerKeys;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.SinglePreparationResourceReloader;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;
import net.minecraft.util.profiler.Profiler;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.*;
import java.util.stream.Collectors;

public class EntitySlotLoader extends SinglePreparationResourceReloader<Map<String, Map<String, Set<String>>>> implements IdentifiableResourceReloadListener {

    public static final EntitySlotLoader CLIENT = new EntitySlotLoader(true);
    public static final EntitySlotLoader SERVER = new EntitySlotLoader(false);

    private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().disableHtmlEscaping().create();
    private static final Identifier ID = new Identifier(TrinketConstants.MOD_ID, "entities");

    private final Map<EntityType<?>, Map<String, SlotGroup>> slots = new HashMap<>();

    private boolean isClient = false;

    public EntitySlotLoader(boolean isClient) {
        this();

        this.isClient = isClient;
    }

    public EntitySlotLoader() {
        super();
    }

    @Override
    protected Map<String, Map<String, Set<String>>> prepare(ResourceManager resourceManager, Profiler profiler) {
        Map<String, Map<String, Set<String>>> map = new HashMap<>();
        String dataType = "entities";

        for (Map.Entry<Identifier, List<Resource>> entry : resourceManager.findAllResources(dataType, id -> id.getPath().endsWith(".json")).entrySet()) {
            Identifier identifier = entry.getKey();

            if (identifier.getNamespace().equals(TrinketConstants.MOD_ID)) {

                try {
                    for (Resource resource : entry.getValue()) {
                        InputStreamReader reader = new InputStreamReader(resource.getInputStream());
                        JsonObject jsonObject = JsonHelper.deserialize(GSON, reader, JsonObject.class);

                        if (jsonObject != null) {

                            try {
                                boolean replace = JsonHelper.getBoolean(jsonObject, "replace", false);
                                JsonArray assignedSlots = JsonHelper.getArray(jsonObject, "slots", new JsonArray());
                                Map<String, Set<String>> groups = new HashMap<>();

                                if (assignedSlots != null) {

                                    for (JsonElement assignedSlot : assignedSlots) {
                                        String slot = assignedSlot.getAsString();
                                        String[] parsedSlot = slot.split("/");

                                        if (parsedSlot.length != 2) {
                                            TrinketConstants.LOGGER.error("Detected malformed slot assignment " + slot
                                                    + "! Slots should be in the format 'group/slot'.");
                                            continue;
                                        }
                                        String group = parsedSlot[0];
                                        String name = parsedSlot[1];
                                        groups.computeIfAbsent(group, (k) -> new HashSet<>()).add(name);
                                    }
                                }
                                JsonArray entities = JsonHelper.getArray(jsonObject, "entities", new JsonArray());

                                if (!groups.isEmpty() && entities != null) {

                                    for (JsonElement entity : entities) {
                                        String name = entity.getAsString();
                                        String id;

                                        if (name.startsWith("#")) {
                                            id = "#" + Identifier.tryParse(name.substring(1));
                                        } else {
                                            id = Identifier.tryParse(name).toString();
                                        }
                                        Map<String, Set<String>> slots = map.computeIfAbsent(id, (k) -> new HashMap<>());

                                        if (replace) {
                                            slots.clear();
                                        }
                                        groups.forEach((groupName, slotNames) -> slots.computeIfAbsent(groupName, (k) -> new HashSet<>())
                                                .addAll(slotNames));
                                    }
                                }
                            } catch (JsonSyntaxException e) {
                                TrinketConstants.LOGGER.error("[trinkets] Syntax error while reading data for " + identifier.getPath());
                                e.printStackTrace();
                            }
                        }

                    }
                } catch (IOException e) {
                    TrinketConstants.LOGGER.error("[trinkets] Unknown IO error while reading slot data!");
                    e.printStackTrace();
                }
            }
        }
        return map;
    }

    public final Map<EntityType<?>, Map<String, SlotGroup.Builder>> groupBuilders = new HashMap<>();
    public final Map<EntityType<?>, Map<String, Set<String>>> slotInfo = new HashMap<>();

    @Override
    protected void apply(Map<String, Map<String, Set<String>>> loader, ResourceManager resourceManager, Profiler profiler) {
        Map<String, SlotLoader.GroupData> slots = SlotLoader.INSTANCE.getSlots();
        slotInfo.clear();

        loader.forEach((entityName, groups) -> {
            Set<EntityType<?>> types = new HashSet<>();

            try {
                if (entityName.startsWith("#")) {
                    // TODO rewrite this to work with the new tag system
                    TrinketConstants.LOGGER.error("[trinkets] Attempted to assign entity entry to tag");
					/*
					TagKey<EntityType<?>> tag = TagKey.of(Registry.ENTITY_TYPE_KEY, new ResourceLocation(entityName.substring(1)));
					List<? extends EntityType<?>> entityTypes = Registry.ENTITY_TYPE.getEntryList(tag)
							.orElseThrow(() -> new IllegalArgumentException("Unknown entity tag '" + entityName + "'"))
							.stream()
							.map(RegistryEntry::value)
							.toList();

					types.addAll(entityTypes);*/
                } else {
                    types.add(Registries.ENTITY_TYPE.getOrEmpty(Identifier.tryParse(entityName))
                            .orElseThrow(() -> new IllegalArgumentException("Unknown entity '" + entityName + "'")));
                }
            } catch (IllegalArgumentException e) {
                TrinketConstants.LOGGER.error("[trinkets] Attempted to assign unknown entity entry " + entityName);
            }

            for (EntityType<?> type : types) {
                slotInfo.put(type, ImmutableMap.copyOf(groups));

                //Map<String, SlotGroup.Builder> builders = groupBuilders.computeIfAbsent(type, (k) -> new HashMap<>());
//                groups.forEach((groupName, slotNames) -> {
//                    SlotLoader.GroupData group = slots.get("");
//
//                    if (group != null) {
//                        SlotGroup.Builder builder = builders.computeIfAbsent(groupName,
//                                (k) -> new SlotGroup.Builder(groupName, group.getSlotId(), group.getOrder()));
//                        slotNames.forEach(slotName -> {
//                            SlotLoader.SlotData slotData = group.getSlot(slotName);
//
//                            if (slotData != null) {
//                                builder.addSlot(slotName, slotData.create(groupName, slotName));
//                            } else {
//                                TrinketConstants.LOGGER.error("[trinkets] Attempted to assign unknown slot " + slotName);
//                            }
//                        });
//                    } else {
//                        TrinketConstants.LOGGER.error("[trinkets] Attempted to assign slot from unknown group " + groupName);
//                    }
//                });
            }
        });
        this.slots.clear();

//        groupBuilders.forEach((entity, groups) -> {
//            Map<String, SlotGroup> entitySlots = this.slots.computeIfAbsent(entity, (k) -> new HashMap<>());
//            groups.forEach((groupName, groupBuilder) -> entitySlots.putIfAbsent(groupName, groupBuilder.build()));
//        });
    }

    public Map<String, SlotGroup> getEntitySlots(EntityType<?> entityType) {
        return ImmutableDelegatingMap.slotGroups(WrappingTrinketsUtils.getGroupedSlots(this.isClient, entityType), this.isClient);
    }

    public void setSlots(Map<EntityType<?>, Map<String, SlotGroup>> slots) {
        this.slots.clear();
        this.slots.putAll(slots);
    }

    @Override
    public Identifier getFabricId() {
        return ID;
    }

    @Override
    public Collection<Identifier> getFabricDependencies() {
        return Lists.newArrayList(SlotLoader.ID, ResourceReloadListenerKeys.TAGS);
    }
}
