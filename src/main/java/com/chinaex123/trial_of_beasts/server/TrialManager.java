package com.chinaex123.trial_of_beasts.server;

import com.chinaex123.trial_of_beasts.TrialofBeasts;
import com.chinaex123.trial_of_beasts.config.TOBServerConfig;
import com.chinaex123.trial_of_beasts.data.TrialModels;
import com.chinaex123.trial_of_beasts.data.TrialReloadListener;
import com.chinaex123.trial_of_beasts.network.OpenTrialPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class TrialManager {
    private static final Map<UUID, TrialRun> RUNS = new HashMap<>();
    private static final Map<UUID, TrialOffer> OFFERS = new HashMap<>();
    private static final int SAFE_RADIUS_MARGIN = 16;

    private TrialManager() {
    }

    public static void openSelection(ServerPlayer player) {
        TrialModels.Board board = TrialReloadListener.first();
        if (board == null) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.no_boards")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        openBoard(player, board.id());
    }

    public static void openBoard(ServerPlayer player, ResourceLocation boardId) {
        TrialModels.Board board = TrialReloadListener.get(boardId);
        if (board == null) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.unknown_board", boardId.toString())
                    .withStyle(ChatFormatting.RED));
            return;
        }
        TrialRun run = RUNS.get(player.getUUID());
        if (run != null && !run.awaitingSelection && !run.resolved) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.already_running")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (run == null || run.resolved) {
            run = new TrialRun(player.getUUID());
            run.baselineCoins = TrialProgress.getCoins(player);
            run.baselineCaptured = true;
            RUNS.put(player.getUUID(), run);
        }
        run.boardId = board.id();
        run.board = board;
        run.awaitingSelection = true;
        run.resolved = false;
        run.center = player.blockPosition();
        run.dimension = player.level().dimension();
        run.radius = board.arenaRadius();
        run.lastOption = null;
        offer(player, run);
    }

    private static void offer(ServerPlayer player, TrialRun run) {
        TrialModels.Board board = run.board;
        if (board == null || board.choices().isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.no_boards")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        List<TrialModels.Option> pool = new ArrayList<>();
        for (TrialModels.Option option : board.choices()) {
            if (option.minRound() <= run.round) {
                pool.add(option);
            }
        }
        if (pool.isEmpty()) {
            pool.addAll(board.choices());
        }
        List<TrialModels.Option> chosen = new ArrayList<>();
        int minOffers = TOBServerConfig.minCardsPerRound();
        int maxOffers = TOBServerConfig.maxCardsPerRound();
        int wanted = minOffers + (maxOffers > minOffers
                ? ThreadLocalRandom.current().nextInt(maxOffers - minOffers + 1) : 0);
        wanted = Math.min(wanted, pool.size());
        for (int i = 0; i < wanted; i++) {
            TrialModels.Option option = pickWeighted(pool);
            chosen.add(option);
            pool.remove(option);
        }
        TrialOffer offer = new TrialOffer(UUID.randomUUID().toString(), board.id(), List.copyOf(chosen));
        OFFERS.put(player.getUUID(), offer);
        sendOffer(player, run, offer);
    }

    private static TrialModels.Option pickWeighted(List<TrialModels.Option> pool) {
        int total = 0;
        for (TrialModels.Option option : pool) {
            total += Math.max(1, option.weight());
        }
        int roll = ThreadLocalRandom.current().nextInt(total);
        for (TrialModels.Option option : pool) {
            roll -= Math.max(1, option.weight());
            if (roll < 0) {
                return option;
            }
        }
        return pool.get(pool.size() - 1);
    }

    private static void sendOffer(ServerPlayer player, TrialRun run, TrialOffer offer) {
        String json = TrialView.selection(run, run.board, offer.options, offer.id, player);
        PacketDistributor.sendToPlayer(player, new OpenTrialPayload(json));
    }

    public static void reroll(ServerPlayer player, String offerId) {
        TrialRun run = RUNS.get(player.getUUID());
        TrialOffer offer = OFFERS.get(player.getUUID());
        if (run == null || offer == null || !run.awaitingSelection || !offer.id.equals(offerId)) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.offer_expired")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        int cost = Math.max(0, run.board.rerollCost());
        if (TrialProgress.getCoins(player) < cost) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.not_enough_coins", cost)
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (cost > 0) {
            TrialProgress.addCoins(player, -cost);
        }
        offer(player, run);
    }

    public static void start(ServerPlayer player, String offerId, String optionId) {
        TrialRun run = RUNS.get(player.getUUID());
        TrialOffer offer = OFFERS.get(player.getUUID());
        if (run == null || offer == null || !run.awaitingSelection || !offer.id.equals(offerId)) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.offer_expired")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        TrialModels.Option option = offer.options.stream()
                .filter(candidate -> candidate.id().equals(optionId))
                .findFirst().orElse(null);
        if (option == null) {
            player.sendSystemMessage(Component.translatable("message.trial_of_beasts.invalid_option")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (!prepareRun(player, run, option)) {
            return;
        }
        OFFERS.remove(player.getUUID());
        int spawned = 0;
        for (TrialModels.Mob spec : option.mobs()) {
            for (int i = 0; i < Math.min(64, spec.count()); i++) {
                spawned += spawn(player, run, spec);
            }
        }
        run.totalMobs = spawned;
        if (spawned == 0) {
            fail(player, "message.trial_of_beasts.no_space");
            return;
        }
        player.sendSystemMessage(Component.translatable("message.trial_of_beasts.started", option.name(),
                spawned, option.mobs().size()).withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.translatable("message.trial_of_beasts.fail_warning")
                .withStyle(ChatFormatting.GRAY));
    }

    private static boolean prepareRun(ServerPlayer player, TrialRun run, TrialModels.Option option) {
        run.awaitingSelection = false;
        run.resolved = false;
        run.lastOption = option;
        run.center = player.blockPosition();
        run.dimension = player.level().dimension();
        run.radius = run.board.arenaRadius();
        if (!run.baselineCaptured) {
            run.baselineCoins = TrialProgress.getCoins(player);
            run.baselineCaptured = true;
        }
        run.mobs.clear();
        run.mobTypes.clear();
        run.totalMobs = 0;
        for (TrialModels.Reward reward : option.supplies()) {
            grant(player, run, reward);
        }
        return true;
    }

    private static void grant(ServerPlayer player, TrialRun run, TrialModels.Reward reward) {
        if (reward.coins() > 0) {
            TrialProgress.addCoins(player, reward.coins());
            run.grantedCoins += reward.coins();
        }
        if (reward.xp() > 0) {
            player.giveExperiencePoints(reward.xp());
            run.grantedXp += reward.xp();
        }
        if (!reward.stack().isEmpty()) {
            ItemStack stack = reward.stack().copy();
            ItemStack granted = stack.copy();
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false);
            }
            run.grantedItems.add(granted);
        }
    }

    private static int spawn(ServerPlayer player, TrialRun run, TrialModels.Mob spec) {
        if (!(player.level() instanceof ServerLevel level)) {
            return 0;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(spec.type());
        if (type == null) {
            return 0;
        }
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = ThreadLocalRandom.current().nextDouble() * Math.PI * 2.0D;
            double distance = 4.0D + ThreadLocalRandom.current().nextDouble() * Math.max(2.0D, run.radius - 4.0D);
            int x = (int) Math.floor(run.center.getX() + 0.5D + Math.cos(angle) * distance);
            int z = (int) Math.floor(run.center.getZ() + 0.5D + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isLoaded(pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) {
                continue;
            }
            Entity entity;
            try {
                entity = type.create(level);
            } catch (RuntimeException exception) {
                TrialofBeasts.LOGGER.warn("Could not create trial mob {}", spec.type(), exception);
                return 0;
            }
            if (!(entity instanceof LivingEntity living)) {
                if (entity != null) {
                    entity.discard();
                }
                continue;
            }
            living.moveTo(x + 0.5D, y, z + 0.5D,
                    ThreadLocalRandom.current().nextFloat() * 360.0F, 0.0F);
            configure(living, spec, player);
            if (!level.noCollision(living) || !level.addFreshEntity(living)) {
                living.discard();
                continue;
            }
            run.mobs.add(living.getUUID());
            run.mobTypes.put(living.getUUID(), spec.type());
            return 1;
        }
        return 0;
    }

    private static void configure(LivingEntity living, TrialModels.Mob spec, ServerPlayer player) {
        if (!spec.name().isBlank()) {
            living.setCustomName(Component.literal(spec.name()));
            living.setCustomNameVisible(true);
        }
        for (Map.Entry<String, Double> entry : spec.attributes().entrySet()) {
            Holder<Attribute> attribute = attribute(entry.getKey());
            if (attribute != null && living.getAttribute(attribute) != null) {
                living.getAttribute(attribute).setBaseValue(entry.getValue());
            }
        }
        if (living.getAttribute(Attributes.MAX_HEALTH) != null) {
            living.setHealth(living.getMaxHealth());
        }
        for (Map.Entry<EquipmentSlot, ItemStack> entry : spec.equipment().entrySet()) {
            living.setItemSlot(entry.getKey(), entry.getValue().copy());
            if (living instanceof Mob mob) {
                mob.setDropChance(entry.getKey(), Math.clamp(spec.dropChance(), 0.0F, 1.0F));
            }
        }
        for (TrialModels.Effect effect : spec.effects()) {
            BuiltInRegistries.MOB_EFFECT.getHolder(effect.effect()).ifPresent(holder ->
                    living.addEffect(new MobEffectInstance(holder, effect.duration(), effect.amplifier(),
                            effect.ambient(), effect.visible())));
        }
        if (living instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.setNoAi(spec.noAi());
            mob.setSilent(spec.silent());
            if (player != null) {
                mob.setTarget(player);
            }
        }
        if (living instanceof AgeableMob ageable) {
            ageable.setBaby(spec.baby());
        }
        living.setGlowingTag(spec.glowing());
    }

    private static Holder<Attribute> attribute(String raw) {
        String key = raw.toLowerCase(Locale.ROOT);
        if (key.contains(":")) {
            key = key.substring(key.indexOf(':') + 1);
        }
        key = key.replace("generic.", "").replace("player.", "");
        return switch (key) {
            case "max_health", "health" -> Attributes.MAX_HEALTH;
            case "movement_speed", "speed" -> Attributes.MOVEMENT_SPEED;
            case "attack_damage", "damage" -> Attributes.ATTACK_DAMAGE;
            case "attack_speed" -> Attributes.ATTACK_SPEED;
            case "armor", "armour" -> Attributes.ARMOR;
            case "armor_toughness", "armour_toughness" -> Attributes.ARMOR_TOUGHNESS;
            case "knockback_resistance" -> Attributes.KNOCKBACK_RESISTANCE;
            case "follow_range" -> Attributes.FOLLOW_RANGE;
            case "max_absorption" -> Attributes.MAX_ABSORPTION;
            case "step_height" -> Attributes.STEP_HEIGHT;
            case "gravity" -> Attributes.GRAVITY;
            case "flying_speed" -> Attributes.FLYING_SPEED;
            case "scale" -> Attributes.SCALE;
            default -> null;
        };
    }

    public static void tick(MinecraftServer server) {
        for (TrialRun run : List.copyOf(RUNS.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(run.playerId);
            if (player == null || player.hasDisconnected()) {
                continue;
            }
            if (run.awaitingSelection || run.resolved) {
                continue;
            }
            ServerLevel level = server.getLevel(run.dimension);
            if (level == null || player.level() != level) {
                fail(player, "message.trial_of_beasts.left_area");
                continue;
            }
            if (player.isDeadOrDying() || player.getHealth() <= 0.0F) {
                fail(player, "message.trial_of_beasts.defeated");
                continue;
            }
            double dx = player.getX() - (run.center.getX() + 0.5D);
            double dz = player.getZ() - (run.center.getZ() + 0.5D);
            double limit = run.radius + SAFE_RADIUS_MARGIN;
            if (dx * dx + dz * dz > limit * limit) {
                fail(player, "message.trial_of_beasts.left_area");
                continue;
            }
            boolean alive = false;
            for (UUID id : run.mobs) {
                Entity entity = level.getEntity(id);
                if (entity instanceof LivingEntity living && living.isAlive()) {
                    alive = true;
                    break;
                }
            }
            if (!alive && run.totalMobs > 0) {
                win(player, run);
            }
        }
    }

    private static void win(ServerPlayer player, TrialRun run) {
        if (run.resolved) {
            return;
        }
        run.resolved = true;
        run.awaitingSelection = true;
        clearMobs(player, run);
        TrialModels.Option option = run.lastOption;
        if (option != null) {
            for (TrialModels.Reward reward : option.rewards()) {
                grant(player, run, reward);
            }
        }
        TrialProgress.recordRun(player, true, run.round);
        player.sendSystemMessage(Component.translatable("message.trial_of_beasts.victory", run.round)
                .withStyle(ChatFormatting.GOLD));
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        run.round++;
        run.resolved = false;
        run.awaitingSelection = true;
        run.mobs.clear();
        run.totalMobs = 0;
        offer(player, run);
    }

    public static void fail(ServerPlayer player, String messageKey) {
        TrialRun run = RUNS.get(player.getUUID());
        if (run == null || run.resolved) {
            return;
        }
        run.resolved = true;
        if (run.lastOption != null) {
            TrialProgress.recordRun(player, false, run.round);
        }
        revoke(player, run);
        clearMobs(player, run);
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0F);
        player.clearFire();
        player.removeAllEffects();
        RUNS.remove(player.getUUID());
        OFFERS.remove(player.getUUID());
        player.sendSystemMessage(Component.translatable(messageKey).withStyle(ChatFormatting.RED));
        player.sendSystemMessage(Component.translatable("message.trial_of_beasts.lost_rewards")
                .withStyle(ChatFormatting.GRAY));
        openSelection(player);
    }

    private static void revoke(ServerPlayer player, TrialRun run) {
        for (ItemStack granted : run.grantedItems) {
            if (granted.isEmpty()) {
                continue;
            }
            int remaining = granted.getCount();
            remaining -= player.getInventory().clearOrCountMatchingItems(
                    stack -> ItemStack.isSameItemSameComponents(stack, granted),
                    remaining, player.getInventory());
            if (remaining > 0) {
                TrialofBeasts.LOGGER.debug("Could not revoke {} x{} from {} (already consumed/dropped)",
                        granted, remaining, player.getName().getString());
            }
        }
        run.grantedItems.clear();
        TrialProgress.setCoins(player, run.baselineCoins);
        if (run.grantedXp > 0) {
            int target = Math.max(0, player.totalExperience - run.grantedXp);
            player.totalExperience = target;
            player.experienceLevel = 0;
            player.experienceProgress = 0.0F;
            while (player.totalExperience >= player.getXpNeededForNextLevel()) {
                player.totalExperience -= player.getXpNeededForNextLevel();
                player.experienceLevel++;
            }
        }
        run.grantedXp = 0;
        run.grantedCoins = 0;
    }

    private static void clearMobs(ServerPlayer player, TrialRun run) {
        ServerLevel level = player.server.getLevel(run.dimension);
        if (level != null) {
            for (UUID id : run.mobs) {
                Entity entity = level.getEntity(id);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
        run.mobs.clear();
        run.mobTypes.clear();
    }

    public static void onMobDeath(LivingEntity mob) {
        for (TrialRun run : RUNS.values()) {
            if (!run.mobTypes.containsKey(mob.getUUID())) {
                continue;
            }
            run.mobs.remove(mob.getUUID());
            if (run.awaitingSelection || run.resolved) {
                return;
            }
            MinecraftServer server = mob.getServer();
            if (server == null) {
                return;
            }
            ServerPlayer owner = server.getPlayerList().getPlayer(run.playerId);
            if (owner != null) {
                TrialProgress.recordKill(owner, mob.getType());
            }
            return;
        }
    }

    public static boolean isTrialMob(UUID mobId) {
        for (TrialRun run : RUNS.values()) {
            if (run.mobTypes.containsKey(mobId)) {
                return true;
            }
        }
        return false;
    }

    public static void leave(ServerPlayer player) {
        TrialRun run = RUNS.get(player.getUUID());
        if (run == null) {
            return;
        }
        if (!run.awaitingSelection && !run.resolved) {
            fail(player, "message.trial_of_beasts.abandoned");
            return;
        }
        clearMobs(player, run);
        RUNS.remove(player.getUUID());
        OFFERS.remove(player.getUUID());
        player.sendSystemMessage(Component.translatable("message.trial_of_beasts.ended")
                .withStyle(ChatFormatting.GRAY));
    }

    public static void disconnect(ServerPlayer player) {
        TrialRun run = RUNS.get(player.getUUID());
        if (run == null) {
            return;
        }
        if (!run.awaitingSelection && !run.resolved) {
            revoke(player, run);
            clearMobs(player, run);
        }
        RUNS.remove(player.getUUID());
        OFFERS.remove(player.getUUID());
    }

    public static void dimensionChanged(ServerPlayer player) {
        TrialRun run = RUNS.get(player.getUUID());
        if (run != null && !run.awaitingSelection && !run.resolved) {
            fail(player, "message.trial_of_beasts.left_area");
        }
    }

    public static boolean hasActiveRun(ServerPlayer player) {
        TrialRun run = RUNS.get(player.getUUID());
        return run != null && !run.awaitingSelection && !run.resolved;
    }

    public static boolean hasRun(ServerPlayer player) {
        return RUNS.containsKey(player.getUUID());
    }

    public static final class TrialRun {
        final UUID playerId;
        TrialModels.Board board;
        ResourceLocation boardId;
        TrialModels.Option lastOption;
        ResourceKey<Level> dimension = Level.OVERWORLD;
        BlockPos center = BlockPos.ZERO;
        int radius = 12;
        int round = 1;
        int baselineCoins;
        boolean baselineCaptured;
        int grantedCoins;
        int grantedXp;
        final List<ItemStack> grantedItems = new ArrayList<>();
        final List<UUID> mobs = new ArrayList<>();
        final Map<UUID, ResourceLocation> mobTypes = new HashMap<>();
        int totalMobs;
        boolean awaitingSelection = true;
        boolean resolved;

        TrialRun(UUID playerId) {
            this.playerId = playerId;
        }
    }

    private static final class TrialOffer {
        final String id;
        final ResourceLocation boardId;
        final List<TrialModels.Option> options;

        TrialOffer(String id, ResourceLocation boardId, List<TrialModels.Option> options) {
            this.id = id;
            this.boardId = boardId;
            this.options = options;
        }
    }
}
