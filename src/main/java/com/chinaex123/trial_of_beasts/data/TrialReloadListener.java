package com.chinaex123.trial_of_beasts.data;

import com.chinaex123.trial_of_beasts.TrialofBeasts;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.*;

public class TrialReloadListener extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static volatile Map<ResourceLocation, TrialModels.Board> boards = Map.of();
    private final HolderLookup.Provider registries;

    public TrialReloadListener(HolderLookup.Provider registries) {
        super(GSON, "trial_of_beasts/boards");
        this.registries = registries;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, TrialModels.Board> loaded = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : resources.entrySet()) {
            try {
                if (!entry.getValue().isJsonObject()) {
                    TrialofBeasts.LOGGER.warn("Trial board {} is not a JSON object", entry.getKey());
                    continue;
                }
                TrialModels.Board board = TrialJson.parseBoard(entry.getKey(), entry.getValue().getAsJsonObject(), registries);
                if (board.choices().isEmpty()) {
                    TrialofBeasts.LOGGER.warn("Trial board {} has no usable choices", entry.getKey());
                    continue;
                }
                loaded.put(entry.getKey(), board);
            } catch (JsonParseException | IllegalArgumentException exception) {
                TrialofBeasts.LOGGER.error("Could not load trial board {}", entry.getKey(), exception);
            }
        }
        boards = Map.copyOf(loaded);
        TrialofBeasts.LOGGER.info("Loaded {} trial board(s): {}", boards.size(), boards.keySet());
    }

    public static TrialModels.Board get(ResourceLocation id) {
        return boards.get(id);
    }

    public static TrialModels.Board first() {
        ResourceLocation preferred = ResourceLocation.fromNamespaceAndPath(TrialofBeasts.MODID, "rookie_trials");
        TrialModels.Board starter = boards.get(preferred);
        if (starter != null) {
            return starter;
        }
        return boards.values().stream().findFirst().orElse(null);
    }

    public static List<TrialModels.Board> all() {
        List<TrialModels.Board> list = new ArrayList<>(boards.values());
        list.sort(Comparator.comparing(board -> board.id().toString()));
        return list;
    }
}
