package com.chinaex123.trial_of_beasts.data;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

public final class TrialModels {
    private TrialModels() {
    }

    public record Board(
            ResourceLocation id,
            String title,
            String subtitle,
            int rerollCost,
            int arenaRadius,
            List<Option> choices
    ) {
    }

    public record Option(
            String id,
            String name,
            String tier,
            String description,
            String note,
            List<Mob> mobs,
            List<Reward> supplies,
            List<Reward> rewards,
            int weight,
            int minRound,
            Portrait portrait
    ) {
    }

    public record Mob(
            ResourceLocation type,
            int count,
            String name,
            Map<String, Double> attributes,
            Map<EquipmentSlot, ItemStack> equipment,
            float dropChance,
            List<Effect> effects,
            boolean baby,
            boolean noAi,
            boolean silent,
            boolean glowing
    ) {
    }

    public record Reward(ItemStack stack, int coins, int xp) {
        public boolean isEmpty() {
            return stack.isEmpty() && coins <= 0 && xp <= 0;
        }

        public String icon() {
            if (coins > 0) {
                return "coin";
            }
            if (xp > 0) {
                return "xp";
            }
            return "item:" + BuiltInRegistries.ITEM.getKey(stack.getItem());
        }

        public String label() {
            if (coins > 0) {
                return "金币 ×" + coins;
            }
            if (xp > 0) {
                return "经验 ×" + xp;
            }
            return stack.getHoverName().getString() + " ×" + stack.getCount();
        }
    }

    public record Portrait(String type, ResourceLocation value, float scale) {
        public static final Portrait EMPTY = new Portrait("", null, 1.0F);
    }

    public record Effect(ResourceLocation effect, int duration, int amplifier, boolean ambient, boolean visible) {
    }
}
