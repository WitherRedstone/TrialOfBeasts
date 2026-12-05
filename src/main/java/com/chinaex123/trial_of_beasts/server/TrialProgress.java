package com.chinaex123.trial_of_beasts.server;

import com.chinaex123.trial_of_beasts.TrialofBeasts;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class TrialProgress {
    private static final String TAG = "TrialOfBeasts";
    private static final String COINS = "Coins";
    private static final String BESTIARY = "Bestiary";
    private static final String RUNS = "Runs";
    private static final String WINS = "Wins";
    private static final String BEST_ROUND = "BestRound";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private TrialProgress() {
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(TAG, CompoundTag.TAG_COMPOUND)) {
            root.put(TAG, new CompoundTag());
        }
        return root.getCompound(TAG);
    }

    private static void save(ServerPlayer player, CompoundTag data) {
        player.getPersistentData().put(TAG, data);
    }

    public static int getCoins(ServerPlayer player) {
        return Math.max(0, data(player).getInt(COINS));
    }

    public static void setCoins(ServerPlayer player, int coins) {
        CompoundTag data = data(player);
        data.putInt(COINS, Math.max(0, coins));
        save(player, data);
    }

    public static void addCoins(ServerPlayer player, int amount) {
        setCoins(player, getCoins(player) + amount);
    }

    public static int getRuns(ServerPlayer player) {
        return data(player).getInt(RUNS);
    }

    public static int getWins(ServerPlayer player) {
        return data(player).getInt(WINS);
    }

    public static int getBestRound(ServerPlayer player) {
        return data(player).getInt(BEST_ROUND);
    }

    public static void recordRun(ServerPlayer player, boolean win, int round) {
        CompoundTag data = data(player);
        data.putInt(RUNS, data.getInt(RUNS) + 1);
        if (win) {
            data.putInt(WINS, data.getInt(WINS) + 1);
            if (round > data.getInt(BEST_ROUND)) {
                data.putInt(BEST_ROUND, round);
            }
        }
        save(player, data);
    }

    public static void recordKill(ServerPlayer player, EntityType<?> type) {
        CompoundTag data = data(player);
        CompoundTag bestiary = data.contains(BESTIARY, CompoundTag.TAG_COMPOUND)
                ? data.getCompound(BESTIARY) : new CompoundTag();
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        String key = id.toString();
        CompoundTag entry = bestiary.contains(key, CompoundTag.TAG_COMPOUND)
                ? bestiary.getCompound(key) : new CompoundTag();
        entry.putInt("Kills", entry.getInt("Kills") + 1);
        entry.putString("Entity", key);
        entry.putString("Last", LocalDate.now().toString());
        if (!entry.contains("First")) {
            entry.putString("First", LocalDate.now().toString());
        }
        bestiary.put(key, entry);
        data.put(BESTIARY, bestiary);
        save(player, data);
    }

    public static int getKills(ServerPlayer player, EntityType<?> type) {
        CompoundTag bestiary = data(player).getCompound(BESTIARY);
        return bestiary.getCompound(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()).getInt("Kills");
    }

    public static int getTotalKills(ServerPlayer player) {
        CompoundTag bestiary = data(player).getCompound(BESTIARY);
        int total = 0;
        for (String key : bestiary.getAllKeys()) {
            total += bestiary.getCompound(key).getInt("Kills");
        }
        return total;
    }

    public static String buildLedgerJson(ServerPlayer player) {
        CompoundTag data = data(player);
        CompoundTag bestiary = data.getCompound(BESTIARY);
        JsonObject root = new JsonObject();
        root.addProperty("coins", getCoins(player));
        root.addProperty("runs", data.getInt(RUNS));
        root.addProperty("wins", data.getInt(WINS));
        root.addProperty("best_round", data.getInt(BEST_ROUND));
        root.addProperty("total_kills", getTotalKills(player));

        List<JsonObject> entries = new ArrayList<>();
        for (String key : bestiary.getAllKeys()) {
            CompoundTag entry = bestiary.getCompound(key);
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id == null) {
                continue;
            }
            JsonObject json = new JsonObject();
            json.addProperty("entity", key);
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
            json.addProperty("name", type == null ? key : type.getDescription().getString());
            json.addProperty("kills", entry.getInt("Kills"));
            json.addProperty("first", entry.getString("First"));
            json.addProperty("last", entry.getString("Last"));
            entries.add(json);
        }
        entries.sort(Comparator.comparingInt((JsonObject json) -> json.get("kills").getAsInt()).reversed());
        JsonArray array = new JsonArray();
        entries.forEach(array::add);
        root.add("entries", array);
        return GSON.toJson(root);
    }

    public static Component coinsLine(ServerPlayer player) {
        return Component.translatable("message.trial_of_beasts.coins", getCoins(player))
                .withStyle(ChatFormatting.GOLD);
    }

    public static void debugKill(ServerPlayer player, EntityType<?> type) {
        recordKill(player, type);
        TrialofBeasts.LOGGER.debug("Recorded trial kill {} for {}", type, player.getName().getString());
    }

    public static Map<String, Integer> snapshot(ServerPlayer player) {
        CompoundTag bestiary = data(player).getCompound(BESTIARY);
        Map<String, Integer> result = new java.util.LinkedHashMap<>();
        for (String key : bestiary.getAllKeys()) {
            result.put(key, bestiary.getCompound(key).getInt("Kills"));
        }
        return result;
    }
}
