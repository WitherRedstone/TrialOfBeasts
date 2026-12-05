package com.chinaex123.trial_of_beasts.server;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class TrialEvents {
    private TrialEvents() {
    }

    public static void registerGameEvents() {
        NeoForge.EVENT_BUS.addListener(TrialEvents::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(TrialEvents::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(TrialEvents::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(TrialEvents::onExperienceDrop);
        NeoForge.EVENT_BUS.addListener(TrialEvents::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(TrialEvents::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(TrialEvents::onServerTick);
    }

    private static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && TrialManager.hasActiveRun(player)) {
            if (event.getNewDamage() >= player.getHealth()) {
                event.setNewDamage(0.0F);
                TrialManager.fail(player, "message.trial_of_beasts.defeated");
            }
        }
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && TrialManager.hasActiveRun(player)) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
            TrialManager.fail(player, "message.trial_of_beasts.defeated");
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer)) {
            TrialManager.onMobDeath(event.getEntity());
        }
    }

    private static void onLivingDrops(LivingDropsEvent event) {
        if (TrialManager.isTrialMob(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    private static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (TrialManager.isTrialMob(event.getEntity().getUUID())) {
            event.setDroppedExperience(0);
        }
    }

    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TrialManager.disconnect(player);
        }
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TrialManager.dimensionChanged(player);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        TrialManager.tick(event.getServer());
    }
}
