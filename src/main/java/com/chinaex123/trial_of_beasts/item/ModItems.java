package com.chinaex123.trial_of_beasts.item;

import com.chinaex123.trial_of_beasts.TrialofBeasts;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TrialofBeasts.MODID);

    public static final DeferredItem<Item> TRIAL_TABLET = ITEMS.register("trial_tablet",
            () -> new TrialTabletItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> TRIAL_LEDGER = ITEMS.register("trial_ledger",
            () -> new TrialLedgerItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addCreative);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(TRIAL_TABLET.get());
            event.accept(TRIAL_LEDGER.get());
        }
    }
}
