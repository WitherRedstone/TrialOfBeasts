package com.chinaex123.trial_of_beasts.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class TOBServerConfig {
    public static final ModConfigSpec.IntValue MIN_CARDS_PER_ROUND;
    public static final ModConfigSpec.IntValue MAX_CARDS_PER_ROUND;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("每轮试炼对手卡数量设置").push("trial");
        MIN_CARDS_PER_ROUND = builder
                .comment("每轮最少出现多少张对手卡。")
                .defineInRange("minCardsPerRound", 3, 1, 12);
        MAX_CARDS_PER_ROUND = builder
                .comment("每轮最多出现多少张对手卡。")
                .defineInRange("maxCardsPerRound", 4, 1, 12);
        builder.pop();

        SPEC = builder.build();
    }

    public static int minCardsPerRound() {
        return Math.max(1, MIN_CARDS_PER_ROUND.get());
    }

    public static int maxCardsPerRound() {
        return Math.max(minCardsPerRound(), MAX_CARDS_PER_ROUND.get());
    }
}
