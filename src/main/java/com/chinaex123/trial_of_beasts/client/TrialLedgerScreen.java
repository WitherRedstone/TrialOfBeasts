package com.chinaex123.trial_of_beasts.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public class TrialLedgerScreen extends Screen {

    private static final ResourceLocation PANEL = gui("ledger_panel");
    private static final ResourceLocation ROW_EVEN = gui("ledger_row_even");
    private static final ResourceLocation ROW_ODD = gui("ledger_row_odd");
    private static final ResourceLocation ROW_EVEN_HOVER = gui("ledger_row_even_hover");
    private static final ResourceLocation ROW_ODD_HOVER = gui("ledger_row_odd_hover");
    private static final ResourceLocation SCROLL_TRACK = gui("ledger_scroll_track");
    private static final ResourceLocation SCROLL_THUMB = gui("ledger_scroll_thumb");
    private static final ResourceLocation CLOSE = gui("button_close");
    private static final ResourceLocation CLOSE_HOVER = gui("button_close_hover");

    private static final int BASE_W = 360;
    private static final int BASE_H = 240;
    private static final int ROW_H = 23;
    private static final int VISIBLE_ROWS = 5;

    private static final Gson GSON = new Gson();

    private final List<Entry> entries = new ArrayList<>();
    private final int coins;
    private final int runs;
    private final int wins;
    private final int bestRound;
    private final int totalKills;
    private int scroll;
    private float uiLeft;
    private float uiTop;
    private float uiScale = 1.0F;
    private int closeX;
    private int closeY;

    public TrialLedgerScreen(String json) {
        super(Component.translatable("screen.trial_of_beasts.ledger"));
        JsonObject root = GSON.fromJson(json, JsonObject.class);
        this.coins = integer(root, "coins", 0);
        this.runs = integer(root, "runs", 0);
        this.wins = integer(root, "wins", 0);
        this.bestRound = integer(root, "best_round", 0);
        this.totalKills = integer(root, "total_kills", 0);
        if (root.has("entries")) {
            for (JsonElement element : root.getAsJsonArray("entries")) {
                if (element.isJsonObject()) {
                    JsonObject entry = element.getAsJsonObject();
                    entries.add(new Entry(string(entry, "name", "?"), string(entry, "entity", ""),
                            integer(entry, "kills", 0), string(entry, "first", ""), string(entry, "last", "")));
                }
            }
        }
    }

    @Override
    protected void init() {
        float scale = Math.min(width / (float) BASE_W, height / (float) BASE_H);
        uiScale = Math.clamp(scale, 0.72F, 1.7F);
        uiLeft = (width - BASE_W * uiScale) / 2.0F;
        uiTop = (height - BASE_H * uiScale) / 2.0F;
        closeX = BASE_W / 2 - 45;
        closeY = BASE_H - 28;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        float mx = (float) ((mouseX - uiLeft) / uiScale);
        float my = (float) ((mouseY - uiTop) / uiScale);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(uiLeft, uiTop, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);

        graphics.blit(PANEL, 0, 0, BASE_W, BASE_H, 0, 0, BASE_W, BASE_H, BASE_W, BASE_H);

        graphics.drawCenteredString(font, "试炼记录", BASE_W / 2, 14, 0xFFE9D9A8);
        graphics.drawCenteredString(font, "每一次失败都会被这本书记住", BASE_W / 2, 27, 0xFF6D7C92);

        drawStat(graphics, 18, 47, "金币", String.valueOf(coins), 0xFFFFD166);
        drawStat(graphics, 102, 47, "挑战", String.valueOf(runs), 0xFFB7C3D4);
        drawStat(graphics, 186, 47, "胜利", String.valueOf(wins), 0xFF61D98A);
        drawStat(graphics, 270, 47, "最佳轮次", bestRound == 0 ? "—" : String.valueOf(bestRound), 0xFF67B7FF);
        graphics.drawString(font, "累计击败 " + totalKills + " 只试炼生物", 18, 72, 0xFF6D7C92, false);

        int listTop = 88;
        if (entries.isEmpty()) {
            graphics.drawCenteredString(font, "还没有记录。去打赢第一场试炼吧。", BASE_W / 2, 112, 0xFF6D7C92);
        } else {
            int maxScroll = Math.max(0, entries.size() - VISIBLE_ROWS);
            scroll = Mth.clamp(scroll, 0, maxScroll);
            for (int row = 0; row < VISIBLE_ROWS; row++) {
                int index = scroll + row;
                if (index >= entries.size()) {
                    break;
                }
                drawEntry(graphics, entries.get(index), index, 16, listTop + row * ROW_H, BASE_W - 32,
                        mx, my);
            }
            if (maxScroll > 0) {
                int barX = BASE_W - 12;
                int barTop = listTop;
                int barHeight = VISIBLE_ROWS * ROW_H - 2;
                graphics.blit(SCROLL_TRACK, barX, barTop, 3, barHeight, 0, 0, 3, 113, 3, 113);
                float ratio = (float) scroll / maxScroll;
                int thumb = Math.max(14, barHeight * VISIBLE_ROWS / entries.size());
                int thumbY = barTop + (int) ((barHeight - thumb) * ratio);
                graphics.blit(SCROLL_THUMB, barX, thumbY, 3, thumb, 0, 0, 3, 14, 3, 14);
            }
        }

        boolean closeHovered = inside(mx, my, closeX, closeY, 90, 18);
        graphics.blit(closeHovered ? CLOSE_HOVER : CLOSE, closeX, closeY, 90, 18, 0, 0, 90, 18, 90, 18);
        graphics.drawCenteredString(font, "关闭", closeX + 45, closeY + 5, 0xFFD6E2F0);

        pose.popPose();
    }

    private void drawStat(GuiGraphics graphics, int x, int y, String label, String value, int color) {
        graphics.drawString(font, label, x, y, 0xFF6D7C92, false);
        graphics.drawString(font, value, x, y + 10, color, false);
    }

    private void drawEntry(GuiGraphics graphics, Entry entry, int index, int x, int y, int w,
                           float mouseX, float mouseY) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, ROW_H - 2);
        ResourceLocation row = index % 2 == 0
                ? (hovered ? ROW_EVEN_HOVER : ROW_EVEN)
                : (hovered ? ROW_ODD_HOVER : ROW_ODD);
        graphics.blit(row, x, y, w, ROW_H - 2, 0, 0, w, ROW_H - 2, w, ROW_H - 2);
        graphics.drawString(font, entry.name, x + 8, y + 4, 0xFFD6E2F0, false);
        String kills = "×" + entry.kills;
        graphics.drawString(font, kills, x + w - font.width(kills) - 8, y + 4, 0xFFFFD166, false);
        String last = entry.last.isBlank() ? "" : "最近 " + entry.last;
        graphics.drawString(font, last, x + 8, y + 13, 0xFF5E6B80, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (entries.size() > VISIBLE_ROWS) {
            scroll -= (int) Math.signum(scrollY);
            scroll = Mth.clamp(scroll, 0, entries.size() - VISIBLE_ROWS);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float mx = (float) ((mouseX - uiLeft) / uiScale);
        float my = (float) ((mouseY - uiTop) / uiScale);
        if (inside(mx, my, closeX, closeY, 90, 18)) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private static ResourceLocation gui(String name) {
        return ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "textures/gui/" + name + ".png");
    }

    private static boolean inside(float mx, float my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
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

    private record Entry(String name, String entity, int kills, String first, String last) {
    }
}
