package com.chinaex123.trial_of_beasts.data;

import com.chinaex123.trial_of_beasts.TrialofBeasts;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public final class TrialJson {
    private TrialJson() {
    }

    public static TrialModels.Board parseBoard(ResourceLocation id, JsonObject root, HolderLookup.Provider registries) {
        String title = string(root, "title", "万兽试炼 · 选择对手");
        String subtitle = string(root, "subtitle", "选择你的对手");
        int rerollCost = Math.max(0, integer(root, "reroll_cost", 2));
        int arenaRadius = Math.max(4, integer(root, "arena_radius", 12));
        List<TrialModels.Option> choices = new ArrayList<>();
        JsonArray array = array(root, "choices");
        for (int i = 0; i < array.size(); i++) {
            if (!array.get(i).isJsonObject()) {
                continue;
            }
            TrialModels.Option option = parseOption(array.get(i).getAsJsonObject(), i, registries);
            if (!option.mobs().isEmpty()) {
                choices.add(option);
            }
        }
        return new TrialModels.Board(id, title, subtitle, rerollCost, arenaRadius,
                List.copyOf(choices));
    }

    private static TrialModels.Option parseOption(JsonObject root, int index, HolderLookup.Provider registries) {
        String id = string(root, "id", "option_" + index);
        String name = string(root, "name", id);
        String tier = string(root, "tier", "common").toLowerCase(Locale.ROOT);
        String description = string(root, "description", "");
        String note = string(root, "note", "");
        int weight = Math.max(1, integer(root, "weight", 10));
        int minRound = Math.max(1, integer(root, "min_round", 1));

        List<TrialModels.Mob> mobs = new ArrayList<>();
        for (JsonElement element : array(root, "mobs")) {
            if (element.isJsonObject()) {
                TrialModels.Mob mob = parseMob(element.getAsJsonObject(), registries);
                if (mob != null) {
                    mobs.add(mob);
                }
            }
        }

        List<TrialModels.Reward> supplies = parseRewards(root.has("supplies") ? root.get("supplies")
                : root.get("supply"), registries);
        List<TrialModels.Reward> rewards = parseRewards(root.get("rewards"), registries);

        TrialModels.Portrait portrait = TrialModels.Portrait.EMPTY;
        if (root.has("portrait") && root.get("portrait").isJsonObject() && !mobs.isEmpty()) {
            JsonObject p = root.getAsJsonObject("portrait");
            String type = string(p, "type", "entity").toLowerCase(Locale.ROOT);
            String value = string(p, "entity", string(p, "texture", string(p, "item", "")));
            ResourceLocation location = value.isBlank() ? mobs.get(0).type() : ResourceLocation.tryParse(value);
            if (location != null) {
                portrait = new TrialModels.Portrait(type, location, floatValue(p, "scale", 1.0F));
            }
        } else if (!mobs.isEmpty()) {
            portrait = new TrialModels.Portrait("entity", mobs.get(0).type(), 1.0F);
        } else if (root.has("portrait")) {
            JsonObject p = root.getAsJsonObject("portrait");
            String value = string(p, "texture", string(p, "entity", ""));
            ResourceLocation location = ResourceLocation.tryParse(value);
            if (location != null) {
                portrait = new TrialModels.Portrait(string(p, "type", "texture"), location, floatValue(p, "scale", 1.0F));
            }
        }

        return new TrialModels.Option(id, name, tier, description, note, List.copyOf(mobs),
                supplies, rewards, weight, minRound, portrait);
    }

    private static TrialModels.Mob parseMob(JsonObject root, HolderLookup.Provider registries) {
        String rawType = string(root, "entity", string(root, "type", string(root, "id", "")));
        ResourceLocation type = ResourceLocation.tryParse(rawType);
        if (type == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(type)) {
            TrialofBeasts.LOGGER.warn("Unknown trial mob type '{}'", rawType);
            return null;
        }

        int count = Math.max(1, integer(root, "count", 1));
        String name = string(root, "name", "");
        Map<String, Double> attributes = new LinkedHashMap<>();
        if (root.has("attributes") && root.get("attributes").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("attributes").entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    attributes.put(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue().getAsDouble());
                }
            }
        }

        Map<EquipmentSlot, ItemStack> equipment = new LinkedHashMap<>();
        if (root.has("equipment") && root.get("equipment").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("equipment").entrySet()) {
                EquipmentSlot slot = slot(entry.getKey());
                ItemStack stack = parseItem(entry.getValue(), registries);
                if (slot != null && !stack.isEmpty()) {
                    equipment.put(slot, stack);
                }
            }
        }

        float dropChance = floatValue(root, "drop_chance", 0.0F);
        List<TrialModels.Effect> effects = new ArrayList<>();
        for (JsonElement element : array(root, "effects")) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject effect = element.getAsJsonObject();
            ResourceLocation effectId = ResourceLocation.tryParse(string(effect, "effect", string(effect, "id", "")));
            if (effectId == null || !BuiltInRegistries.MOB_EFFECT.containsKey(effectId)) {
                continue;
            }
            effects.add(new TrialModels.Effect(effectId,
                    Math.max(1, integer(effect, "duration", 200)),
                    Math.max(0, integer(effect, "amplifier", 0)),
                    bool(effect, "ambient", false),
                    bool(effect, "visible", true)));
        }

        return new TrialModels.Mob(type, count, name, Map.copyOf(attributes), Map.copyOf(equipment),
                dropChance, List.copyOf(effects), bool(root, "baby", false),
                bool(root, "no_ai", false), bool(root, "silent", false), bool(root, "glowing", false));
    }

    private static List<TrialModels.Reward> parseRewards(JsonElement element, HolderLookup.Provider registries) {
        if (element == null || !element.isJsonArray()) {
            return List.of();
        }
        List<TrialModels.Reward> rewards = new ArrayList<>();
        for (JsonElement entry : element.getAsJsonArray()) {
            if (entry.isJsonObject()) {
                JsonObject object = entry.getAsJsonObject();
                int coins = integer(object, "coins", 0);
                int xp = integer(object, "xp", integer(object, "experience", 0));
                ItemStack stack = object.has("item") || object.has("id")
                        ? parseItem(object, registries) : ItemStack.EMPTY;
                TrialModels.Reward reward = new TrialModels.Reward(stack, Math.max(0, coins), Math.max(0, xp));
                if (!reward.isEmpty()) {
                    rewards.add(reward);
                }
            } else if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
                ItemStack stack = parseItem(entry, registries);
                if (!stack.isEmpty()) {
                    rewards.add(new TrialModels.Reward(stack, 0, 0));
                }
            }
        }
        return List.copyOf(rewards);
    }

    public static ItemStack parseItem(JsonElement element, HolderLookup.Provider registries) {
        if (element == null) {
            return ItemStack.EMPTY;
        }
        JsonElement json = element;
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            JsonObject object = new JsonObject();
            object.addProperty("id", element.getAsString());
            json = object;
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject().deepCopy();
            if (!object.has("id") && object.has("item")) {
                JsonElement item = object.get("item");
                if (item.isJsonPrimitive()) {
                    object.add("id", item);
                    object.remove("item");
                }
            }
            json = object;
        }
        try {
            RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
            JsonElement input = json;
            return ItemStack.CODEC.parse(ops, input)
                    .resultOrPartial(message -> TrialofBeasts.LOGGER.warn("Invalid trial item {}: {}", input, message))
                    .orElse(ItemStack.EMPTY);
        } catch (RuntimeException exception) {
            TrialofBeasts.LOGGER.warn("Could not parse trial item {}", json, exception);
            return ItemStack.EMPTY;
        }
    }

    public static EquipmentSlot slot(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "mainhand", "main_hand", "hand" -> EquipmentSlot.MAINHAND;
            case "offhand", "off_hand" -> EquipmentSlot.OFFHAND;
            case "head", "helmet" -> EquipmentSlot.HEAD;
            case "chest", "chestplate" -> EquipmentSlot.CHEST;
            case "legs", "leggings" -> EquipmentSlot.LEGS;
            case "feet", "boots" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    private static JsonArray array(JsonObject root, String key) {
        return root.has(key) && root.get(key).isJsonArray() ? root.getAsJsonArray(key) : new JsonArray();
    }

    private static String string(JsonObject root, String key, String fallback) {
        return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject root, String key, int fallback) {
        try {
            return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsInt() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static float floatValue(JsonObject root, String key, float fallback) {
        try {
            return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsFloat() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static boolean bool(JsonObject root, String key, boolean fallback) {
        try {
            return root.has(key) && root.get(key).isJsonPrimitive() ? root.get(key).getAsBoolean() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
