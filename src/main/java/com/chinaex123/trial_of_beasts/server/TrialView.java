package com.chinaex123.trial_of_beasts.server;

import com.chinaex123.trial_of_beasts.data.TrialModels;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.util.List;

public final class TrialView {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private TrialView() {
    }

    public static String selection(TrialManager.TrialRun run, TrialModels.Board board,
                                   List<TrialModels.Option> options, String offerId, ServerPlayer player) {
        JsonObject root = new JsonObject();
        root.addProperty("title", board.title());
        root.addProperty("subtitle", board.subtitle());
        root.addProperty("offer_id", offerId);
        root.addProperty("reroll_cost", board.rerollCost());
        root.addProperty("coins", TrialProgress.getCoins(player));
        root.addProperty("round", run.round);
        root.addProperty("best_round", TrialProgress.getBestRound(player));

        JsonArray cards = new JsonArray();
        for (TrialModels.Option option : options) {
            cards.add(card(option));
        }
        root.add("cards", cards);
        return GSON.toJson(root);
    }

    private static JsonObject card(TrialModels.Option option) {
        JsonObject card = new JsonObject();
        card.addProperty("id", option.id());
        card.addProperty("name", option.name());
        card.addProperty("tier", option.tier());
        card.addProperty("description", option.description());
        card.addProperty("note", option.note());
        card.addProperty("mob_count", option.mobs().stream().mapToInt(TrialModels.Mob::count).sum());
        card.addProperty("mob_summary", mobSummary(option.mobs()));
        card.add("supplies", rewards(option.supplies()));
        card.add("rewards", rewards(option.rewards()));

        JsonObject portrait = new JsonObject();
        portrait.addProperty("type", option.portrait().type());
        portrait.addProperty("value", option.portrait().value() == null ? "" : option.portrait().value().toString());
        portrait.addProperty("scale", option.portrait().scale());
        card.add("portrait", portrait);
        return card;
    }

    private static String mobSummary(List<TrialModels.Mob> mobs) {
        StringBuilder builder = new StringBuilder();
        for (TrialModels.Mob mob : mobs) {
            if (!builder.isEmpty()) {
                builder.append(" · ");
            }
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(mob.type());
            String name = type.getDescription().getString();
            builder.append(name).append(" ×").append(mob.count());
        }
        return builder.toString();
    }

    private static JsonArray rewards(List<TrialModels.Reward> rewards) {
        JsonArray array = new JsonArray();
        for (TrialModels.Reward reward : rewards) {
            JsonObject json = new JsonObject();
            json.addProperty("icon", reward.icon());
            json.addProperty("label", reward.label());
            json.addProperty("count", reward.stack().isEmpty() ? Math.max(reward.coins(), reward.xp()) : reward.stack().getCount());
            if (!reward.stack().isEmpty()) {
                json.addProperty("item", BuiltInRegistries.ITEM.getKey(reward.stack().getItem()).toString());
            }
            array.add(json);
        }
        return array;
    }
}
