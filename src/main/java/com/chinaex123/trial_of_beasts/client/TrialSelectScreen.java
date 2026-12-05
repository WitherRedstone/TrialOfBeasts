package com.chinaex123.trial_of_beasts.client;

import com.chinaex123.trial_of_beasts.network.LeaveTrialPayload;
import com.chinaex123.trial_of_beasts.network.RerollTrialPayload;
import com.chinaex123.trial_of_beasts.network.StartTrialPayload;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

public class TrialSelectScreen extends Screen {

    private static final ResourceLocation COIN = ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "textures/gui/coin.png");
    private static final ResourceLocation SELECT_PANEL = gui("select_panel");
    private static final ResourceLocation PORTRAIT_BG = gui("select_portrait");
    private static final ResourceLocation CARD_HOVER = gui("select_card_hover");
    private static final ResourceLocation CARD_BUTTON_HOVER = gui("select_button_hover");
    private static final ResourceLocation BUTTON_LEAVE = gui("button_leave");
    private static final ResourceLocation BUTTON_LEAVE_HOVER = gui("button_leave_hover");
    private static final ResourceLocation BUTTON_REROLL = gui("button_reroll");
    private static final ResourceLocation BUTTON_REROLL_HOVER = gui("button_reroll_hover");
    private static final ResourceLocation BUTTON_START = gui("button_start");
    private static final ResourceLocation BUTTON_START_HOVER = gui("button_start_hover");
    private static final ResourceLocation XP_ICON = gui("xp_icon");
    private static final ResourceLocation SCROLL_TRACK = gui("select_scroll_track");
    private static final ResourceLocation SCROLL_THUMB = gui("select_scroll_thumb");

    private static final int BASE_W = 420;
    private static final int BASE_H = 280;
    private static final int CARD_W = 118;
    private static final int CARD_H = 190;
    private static final int CARD_GAP = 12;
    private static final int CARD_Y = 48;
    private static final int VIEW_LEFT = 20;
    private static final int VIEW_RIGHT = BASE_W - 20;
    private static final int SCROLL_Y = 242;
    private static final int SCROLL_H = 4;

    private static final Gson GSON = new Gson();

    private final String offerId;
    private final String title;
    private final String subtitle;
    private final int rerollCost;
    private final int coins;
    private final int round;
    private final int bestRound;
    private final List<Card> cards = new ArrayList<>();
    private final Map<String, LivingEntity> portraitCache = new HashMap<>();
    private String selectedId;
    private float uiLeft;
    private float uiTop;
    private float uiScale = 1.0F;
    private final List<Rect> buttons = new ArrayList<>();
    private int hoveredCard = -1;
    private int scroll;
    private boolean draggingScrollbar;
    private float scrollGrabOffset;
    private Scrollbar scrollbar = Scrollbar.NONE;

    public TrialSelectScreen(String json) {
        super(Component.translatable("screen.trial_of_beasts.select"));
        JsonObject root = GSON.fromJson(json, JsonObject.class);
        this.offerId = string(root, "offer_id", "");
        this.title = string(root, "title", "万兽试炼 · 选择对手");
        this.subtitle = string(root, "subtitle", "选择你的对手");
        this.rerollCost = integer(root, "reroll_cost", 2);
        this.coins = integer(root, "coins", 0);
        this.round = integer(root, "round", 1);
        this.bestRound = integer(root, "best_round", 0);
        if (root.has("cards")) {
            for (JsonElement element : root.getAsJsonArray("cards")) {
                if (element.isJsonObject()) {
                    Card card = Card.parse(element.getAsJsonObject());
                    cards.add(card);
                    if (selectedId == null) {
                        selectedId = card.id;
                    }
                }
            }
        }
    }

    @Override
    protected void init() {
        float scale = Math.min(width / (float) BASE_W, height / (float) BASE_H);
        uiScale = Math.min(1.65F, Math.max(0.72F, scale));
        uiLeft = (width - BASE_W * uiScale) / 2.0F;
        uiTop = (height - BASE_H * uiScale) / 2.0F;
        this.scroll = Mth.clamp(this.scroll, 0, maxScroll());
        this.scrollbar = Scrollbar.NONE;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        float mx = toUiX(mouseX);
        float my = toUiY(mouseY);
        this.scroll = Mth.clamp(this.scroll, 0, maxScroll());
        this.hoveredCard = cardAt(mx, my);
        buttons.clear();

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(uiLeft, uiTop, 0.0F);
        pose.scale(uiScale, uiScale, 1.0F);

        drawPanel(graphics);
        drawHeader(graphics);
        int scissorX1 = (int) Math.floor(uiLeft + VIEW_LEFT * uiScale);
        int scissorY1 = (int) Math.floor(uiTop + CARD_Y * uiScale);
        int scissorX2 = (int) Math.ceil(uiLeft + VIEW_RIGHT * uiScale);
        int scissorY2 = (int) Math.ceil(uiTop + (CARD_Y + CARD_H) * uiScale);
        graphics.enableScissor(scissorX1, scissorY1, scissorX2, scissorY2);
        try {
            for (int i = 0; i < cards.size(); i++) {
                drawCard(graphics, cards.get(i), cardX(i), CARD_Y, CARD_W, CARD_H, i, mx, my, partialTick);
            }
        } finally {
            // Always pop exactly the one scissor pushed above; an unbalanced
            // stack would clip every later frame, including the main menu.
            graphics.disableScissor();
        }
        drawScrollbar(graphics);
        drawBottomBar(graphics, mx, my);
        pose.popPose();
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.blit(SELECT_PANEL, 0, 0, BASE_W, BASE_H, 0, 0, BASE_W, BASE_H, BASE_W, BASE_H);
    }

    private void drawHeader(GuiGraphics graphics) {
        graphics.drawCenteredString(font, Component.literal(title), BASE_W / 2, 17, 0xFFE9D9A8);
        graphics.drawCenteredString(font, Component.literal(subtitle), BASE_W / 2, 32, 0xFF8FA0B8);
        String coinText = "金币 " + coins;
        int coinWidth = font.width(coinText);
        int coinX = BASE_W - 24 - coinWidth;
        graphics.blit(COIN, coinX - 14, 16, 12, 12, 0, 0, 16, 16, 16, 16);
        graphics.drawString(font, coinText, coinX, 18, 0xFFFFD166, false);
        graphics.drawString(font, "第 " + round + " 轮", 22, 18, 0xFF8FA0B8, false);
        if (bestRound > 0) {
            graphics.drawString(font, "最佳 " + bestRound, 22, 31, 0xFF5E6B80, false);
        }
    }

    private void drawCard(GuiGraphics graphics, Card card, int x, int y, int w, int h,
                          int index, float mouseX, float mouseY, float partialTick) {
        int tierColor = tierColor(card.tier);
        boolean selected = card.id.equals(selectedId);
        boolean hovered = hoveredCard == index;
        graphics.blit(cardTexture(card.tier, selected), x, y, w, h, 0, 0, w, h, w, h);
        if (hovered) {
            graphics.blit(CARD_HOVER, x, y, w, h, 0, 0, w, h, w, h);
            if (!selected) {
                graphics.blit(CARD_BUTTON_HOVER, x + 9, y + 177, 100, 12, 0, 0, 100, 12, 100, 12);
            }
        }

        drawPortrait(graphics, card, x + 5, y + 4, w - 10, 56, mouseX, mouseY, partialTick);

        String name = fit(card.name, w - 18);
        graphics.drawCenteredString(font, Component.literal(name), x + w / 2, y + 65, tierColor);
        String tierLabel = "[" + tierName(card.tier) + "]";
        graphics.drawString(font, tierLabel, x + w - font.width(tierLabel) - 5, y + 76, withAlpha(tierColor, 180), false);
        graphics.drawString(font, fit(card.mobSummary, w - 10), x + 5, y + 78, 0xFFB7C3D4, false);

        graphics.drawString(font, fit(card.description, w - 10), x + 5, y + 91, 0xFF8FA0B8, false);
        if (!card.note.isBlank()) {
            graphics.drawString(font, fit(card.note, w - 10), x + 5, y + 102, 0xFFE1B85C, false);
        }
        graphics.drawString(font, "战前补给", x + 6, y + 119, 0xFF7F8EA6, false);
        drawRewardRow(graphics, card.supplies, x + 6, y + 130, w - 12);
        graphics.drawString(font, "胜利奖励", x + 6, y + 150, 0xFF7F8EA6, false);
        drawRewardRow(graphics, card.rewards, x + 6, y + 161, w - 12);

        int buttonY = y + 176;
        String button = selected ? "已选定" : "选定";
        graphics.drawCenteredString(font, Component.literal(button), x + w / 2, buttonY + 3,
                selected ? 0xFF9BE7B0 : 0xFFD6E2F0);
    }

    private void drawPortrait(GuiGraphics graphics, Card card, int x, int y, int w, int h,
                              float mouseX, float mouseY, float partialTick) {
        graphics.blit(PORTRAIT_BG, x, y, w, h, 0, 0, w, h, w, h);
        // The vanilla entity preview opens its own scissor box, which would escape
        // the horizontal card viewport. Only render a full entity when its card is
        // fully visible; partially scrolled cards keep the (safely clipped) backing.
        if (x < VIEW_LEFT || x + w > VIEW_RIGHT) {
            return;
        }
        String type = card.portraitType;
        if ("item".equals(type)) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(card.portraitValue));
            if (item != null) {
                PoseStack pose = graphics.pose();
                pose.pushPose();
                pose.translate(x + w / 2.0F - 16, y + 8, 5);
                pose.scale(2.0F, 2.0F, 1.0F);
                graphics.renderItem(new ItemStack(item), 0, 0);
                pose.popPose();
            }
            return;
        }
        if ("texture".equals(type)) {
            ResourceLocation texture = portraitTexture(card.portraitValue);
            if (texture != null) {
                graphics.blit(texture, x + 4, y + 2, w - 8, h - 4, 0, 0, 64, 64, 64, 64);
            }
            return;
        }
        LivingEntity entity = portraitEntity(card.portraitValue);
        if (entity == null) {
            graphics.drawCenteredString(font, Component.literal("?"), x + w / 2, y + h / 2 - 4, 0xFF6B7A90);
            return;
        }
        float fit = Math.min((w - 18) / Math.max(0.55F, entity.getBbWidth()),
                (h - 10) / Math.max(0.8F, entity.getBbHeight()));
        float zoom = Mth.clamp(card.portraitScale, 0.6F, 1.35F);
        int size = Math.round(Mth.clamp(fit, 8.0F, 26.0F) * zoom);
        // Vanilla's inventory preview turns the entity 180 degrees and uses a camera
        // orientation rotated by 180 degrees as well. Setting only the camera (or only
        // the entity) leaves the mob facing away from the viewer.
        entity.setYRot(180.0F);
        entity.setYHeadRot(180.0F);
        entity.yHeadRotO = 180.0F;
        entity.setYBodyRot(180.0F);
        entity.setXRot(0.0F);
        entity.tickCount = (int) (net.minecraft.Util.getMillis() / 50L);
        InventoryScreen.renderEntityInInventory(graphics, x + w / 2.0F, y + h / 2.0F,
                size / Math.max(0.01F, entity.getScale()),
                new Vector3f(0.0F, entity.getBbHeight() / 2.0F, 0.0F),
                new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), entity);
    }

    private void drawRewardRow(GuiGraphics graphics, List<Icon> entries, int x, int y, int width) {
        if (entries.isEmpty()) {
            graphics.drawString(font, "—", x + 2, y + 4, 0xFF4E5C70, false);
            return;
        }
        int cursor = x;
        int shown = 0;
        for (Icon icon : entries) {
            if (shown >= 3) {
                graphics.drawString(font, "+" + (entries.size() - shown), x + width - 10, y + 4, 0xFF8FA0B8, false);
                break;
            }
            drawIcon(graphics, icon, cursor, y);
            String count = icon.count > 1 ? "×" + icon.count : "";
            int labelWidth = font.width(count);
            if (labelWidth > 0) {
                graphics.drawString(font, count, cursor + 14, y + 3, 0xFFD6E2F0, true);
            }
            cursor += 14 + Math.max(8, labelWidth) + 3;
            shown++;
        }
    }

    private void drawIcon(GuiGraphics graphics, Icon icon, int x, int y) {
        if ("coin".equals(icon.icon)) {
            graphics.blit(COIN, x, y, 13, 13, 0, 0, 16, 16, 16, 16);
            return;
        }
        if ("xp".equals(icon.icon)) {
            graphics.blit(XP_ICON, x, y, 13, 13, 0, 0, 13, 13, 13, 13);
            graphics.drawString(font, "XP", x + 3, y + 4, 0xFFE8FFD9, false);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(icon.item);
        if (id == null) {
            return;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item != null) {
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y - 1, 0);
            pose.scale(0.82F, 0.82F, 1.0F);
            graphics.renderItem(new ItemStack(item), 0, 0);
            pose.popPose();
        }
    }

    private void drawBottomBar(GuiGraphics graphics, float mouseX, float mouseY) {
        button(graphics, 20, 246, 86, 20, "离开试炼", BUTTON_LEAVE, BUTTON_LEAVE_HOVER,
                0xFFE08B96, mouseX, mouseY,
                () -> {
                    PacketDistributor.sendToServer(new LeaveTrialPayload());
                    onClose();
                });
        button(graphics, 114, 246, 124, 20, "重随 · " + rerollCost + " 金币",
                BUTTON_REROLL, BUTTON_REROLL_HOVER, 0xFFBFD4F2, mouseX, mouseY,
                () -> PacketDistributor.sendToServer(new RerollTrialPayload(offerId)));
        button(graphics, 250, 246, 150, 20, "开始试炼", BUTTON_START, BUTTON_START_HOVER,
                0xFFFFD166, mouseX, mouseY,
                () -> {
                    if (selectedId != null) {
                        PacketDistributor.sendToServer(new StartTrialPayload(offerId, selectedId));
                        onClose();
                    }
                });
    }

    private void button(GuiGraphics graphics, int x, int y, int w, int h, String label,
                        ResourceLocation normal, ResourceLocation hoveredTexture, int textColor,
                        float mouseX, float mouseY, Runnable action) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        graphics.blit(hovered ? hoveredTexture : normal, x, y, w, h, 0, 0, w, h, w, h);
        graphics.drawCenteredString(font, Component.literal(label), x + w / 2, y + (h - 8) / 2, textColor);
        buttons.add(new Rect(x, y, w, h, action));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float mx = toUiX(mouseX);
        float my = toUiY(mouseY);
        if (button == 0 && scrollbar != Scrollbar.NONE
                && inside(mx, my, scrollbar.x, scrollbar.y, scrollbar.w, scrollbar.h)) {
            draggingScrollbar = true;
            scrollGrabOffset = mx - scrollbar.x;
            setDragging(true);
            return true;
        }
        if (button == 0 && scrollbar != Scrollbar.NONE
                && inside(mx, my, VIEW_LEFT, SCROLL_Y, viewWidth(), SCROLL_H)) {
            scrollToThumb(mx - scrollbar.w / 2.0F);
            return true;
        }
        int index = cardAt(mx, my);
        if (index >= 0) {
            selectedId = cards.get(index).id;
            return true;
        }
        for (Rect rect : buttons) {
            if (inside(mx, my, rect.x, rect.y, rect.w, rect.h)) {
                rect.action.run();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar && button == 0) {
            scrollToThumb(toUiX(mouseX) - scrollGrabOffset);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScrollbar && button == 0) {
            draggingScrollbar = false;
            setDragging(false);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float mx = toUiX(mouseX);
        float my = toUiY(mouseY);
        if (maxScroll() > 0 && mx >= 0.0F && mx <= BASE_W && my >= 0.0F && my <= BASE_H) {
            double delta = Math.abs(scrollY) > 0.001D ? scrollY : scrollX;
            if (Math.abs(delta) > 0.001D) {
                scroll = Mth.clamp(scroll - (int) Math.round(delta * 24.0D), 0, maxScroll());
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void drawScrollbar(GuiGraphics graphics) {
        if (maxScroll() <= 0) {
            scrollbar = Scrollbar.NONE;
            return;
        }
        int trackWidth = viewWidth();
        graphics.blit(SCROLL_TRACK, VIEW_LEFT, SCROLL_Y, trackWidth, SCROLL_H,
                0, 0, trackWidth, SCROLL_H, trackWidth, SCROLL_H);
        int thumbWidth = Math.min(trackWidth,
                Math.max(24, Math.round(trackWidth * (float) viewWidth() / contentWidth())));
        int thumbX = VIEW_LEFT + Math.round((trackWidth - thumbWidth)
                * (float) scroll / (float) maxScroll());
        graphics.blit(SCROLL_THUMB, thumbX, SCROLL_Y, thumbWidth, SCROLL_H,
                0, 0, trackWidth, SCROLL_H, trackWidth, SCROLL_H);
        scrollbar = new Scrollbar(thumbX, SCROLL_Y, thumbWidth, SCROLL_H);
    }

    private void scrollToThumb(float thumbX) {
        int trackWidth = viewWidth();
        int thumbWidth = Math.max(24, Math.min(trackWidth,
                Math.round(trackWidth * (float) viewWidth() / contentWidth())));
        int travel = Math.max(1, trackWidth - thumbWidth);
        float ratio = Mth.clamp((thumbX - VIEW_LEFT) / (float) travel, 0.0F, 1.0F);
        scroll = Math.round(ratio * maxScroll());
    }

    private int contentWidth() {
        int count = cards.size();
        return count * CARD_W + Math.max(0, count - 1) * CARD_GAP;
    }

    private int viewWidth() {
        return VIEW_RIGHT - VIEW_LEFT;
    }

    private int maxScroll() {
        return Math.max(0, contentWidth() - viewWidth());
    }

    private int cardX(int index) {
        int content = contentWidth();
        int start = content <= viewWidth() ? (BASE_W - content) / 2 : VIEW_LEFT;
        return start - scroll + index * (CARD_W + CARD_GAP);
    }

    private int cardAt(float mouseX, float mouseY) {
        if (mouseX < VIEW_LEFT || mouseX >= VIEW_RIGHT
                || mouseY < CARD_Y || mouseY >= CARD_Y + CARD_H) {
            return -1;
        }
        for (int i = 0; i < cards.size(); i++) {
            int x = cardX(i);
            if (mouseX >= x && mouseX < x + CARD_W) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private LivingEntity portraitEntity(String id) {
        if (portraitCache.containsKey(id)) {
            return portraitCache.get(id);
        }
        LivingEntity entity = null;
        try {
            ResourceLocation location = ResourceLocation.tryParse(id);
            EntityType<?> type = location == null ? null : BuiltInRegistries.ENTITY_TYPE.get(location);
            if (type != null && Minecraft.getInstance().level != null) {
                Entity created = type.create(Minecraft.getInstance().level);
                if (created instanceof LivingEntity living) {
                    living.setNoGravity(true);
                    living.setInvulnerable(true);
                    entity = living;
                } else if (created != null) {
                    created.discard();
                }
            }
        } catch (RuntimeException ignored) {
        }
        portraitCache.put(id, entity);
        return entity;
    }

    private static ResourceLocation portraitTexture(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String path = value;
        if (!path.contains(":")) {
            path = "trial_of_beasts:" + path;
        }
        ResourceLocation location = ResourceLocation.tryParse(path);
        if (location == null) {
            return null;
        }
        String texturePath = location.getPath();
        if (!texturePath.startsWith("textures/")) {
            texturePath = "textures/gui/portraits/" + texturePath;
        }
        if (!texturePath.endsWith(".png")) {
            texturePath = texturePath + ".png";
        }
        return ResourceLocation.fromNamespaceAndPath(location.getNamespace(), texturePath);
    }

    private static int tierColor(String tier) {
        return switch (tier.toLowerCase(Locale.ROOT)) {
            case "uncommon" -> 0xFF61D98A;
            case "rare" -> 0xFF67B7FF;
            case "epic" -> 0xFFC98BFF;
            case "legendary" -> 0xFFFFC94A;
            default -> 0xFFC0CAD8;
        };
    }

    private static String tierName(String tier) {
        return switch (tier.toLowerCase(Locale.ROOT)) {
            case "uncommon" -> "优秀";
            case "rare" -> "稀有";
            case "epic" -> "史诗";
            case "legendary" -> "传说";
            default -> "普通";
        };
    }

    private String fit(String text, int width) {
        return font.width(text) <= width ? text : font.plainSubstrByWidth(text, width - 6) + "…";
    }

    private static boolean inside(float mx, float my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    private static ResourceLocation gui(String name) {
        return ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "textures/gui/" + name + ".png");
    }

    private static ResourceLocation cardTexture(String tier, boolean selected) {
        return gui("select_card_" + tierKey(tier) + (selected ? "_selected" : ""));
    }

    private static String tierKey(String tier) {
        return switch (tier.toLowerCase(Locale.ROOT)) {
            case "uncommon" -> "uncommon";
            case "rare" -> "rare";
            case "epic" -> "epic";
            case "legendary" -> "legendary";
            default -> "common";
        };
    }

    private float toUiX(double mouseX) {
        return (float) ((mouseX - uiLeft) / uiScale);
    }

    private float toUiY(double mouseY) {
        return (float) ((mouseY - uiTop) / uiScale);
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

    private record Rect(int x, int y, int w, int h, Runnable action) {
    }

    private record Scrollbar(int x, int y, int w, int h) {
        private static final Scrollbar NONE = new Scrollbar(0, 0, 0, 0);
    }

    private record Icon(String icon, String item, String label, int count) {
        static Icon parse(JsonObject json) {
            return new Icon(string(json, "icon", ""), string(json, "item", ""),
                    string(json, "label", ""), integer(json, "count", 1));
        }
    }

    private record Card(String id, String name, String tier, String description, String note,
                        String mobSummary, String portraitType, String portraitValue, float portraitScale,
                        List<Icon> supplies, List<Icon> rewards) {
        static Card parse(JsonObject json) {
            JsonObject portrait = json.has("portrait") && json.get("portrait").isJsonObject()
                    ? json.getAsJsonObject("portrait") : new JsonObject();
            return new Card(
                    string(json, "id", ""),
                    string(json, "name", "?"),
                    string(json, "tier", "common"),
                    string(json, "description", ""),
                    string(json, "note", ""),
                    string(json, "mob_summary", ""),
                    string(portrait, "type", "entity"),
                    string(portrait, "value", ""),
                    (float) portraitScale(portrait),
                    icons(json, "supplies"),
                    icons(json, "rewards")
            );
        }

        private static float portraitScale(JsonObject json) {
            try {
                return json.has("scale") ? json.get("scale").getAsFloat() : 1.0F;
            } catch (RuntimeException ignored) {
                return 1.0F;
            }
        }

        private static List<Icon> icons(JsonObject json, String key) {
            List<Icon> list = new ArrayList<>();
            if (json.has(key) && json.get(key).isJsonArray()) {
                for (JsonElement element : json.getAsJsonArray(key)) {
                    if (element.isJsonObject()) {
                        list.add(Icon.parse(element.getAsJsonObject()));
                    }
                }
            }
            return list;
        }
    }
}
