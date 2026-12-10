package com.oceanplanet.mod.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.oceanplanet.mod.LavaRodItem;
import com.oceanplanet.mod.ModAchievements;
import com.oceanplanet.mod.OceanPlanetMod;
import com.oceanplanet.mod.OceanPlanetWorldType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** HUD мода: панель слева вверху (мир, улов, дни, высота, текущая цель) и индикатор поклёвки лавовой удочки. */
@Mod.EventBusSubscriber(modid = OceanPlanetMod.MODID, value = Dist.CLIENT)
public final class ClientHud {
    private static final int WRAP_WIDTH = 150;

    private ClientHud() {}

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        MatrixStack ms = event.getMatrixStack();
        FontRenderer font = mc.font;

        // своё уведомление о достижении (показывается в любом мире с модом)
        AchievementPopups.render(ms, mc);

        if (mc.options.renderDebug || !ClientData.planet || !ClientData.hudVisible) {
            return;
        }

        boolean nether = mc.level.dimension() == World.NETHER;
        boolean end = mc.level.dimension() == World.END;
        int accent = nether ? 0xFFFF8A2B : (end ? 0xFFC77DFF : 0xFF55CCFF);
        String titleKey = nether ? "hud.oceanplanet.title.lava" : (end ? "hud.oceanplanet.title.end" : "hud.oceanplanet.title.water");

        List<String> text = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        add(text, colors, I18n.get(titleKey), accent);
        add(text, colors, I18n.get("hud.oceanplanet.catches", ClientData.water, ClientData.lava), 0xFFFFFFFF);
        add(text, colors, I18n.get("hud.oceanplanet.days", mc.level.getDayTime() / 24000L), 0xFFDDDDDD);
        int ref = nether ? OceanPlanetWorldType.LAVA_SEA_LEVEL : 63;
        add(text, colors, I18n.get("hud.oceanplanet.altitude", (int) Math.floor(mc.player.getY()) - ref), 0xFFDDDDDD);

        String goal = ModAchievements.nextGoal(ClientData.earned);
        if (goal == null) {
            add(text, colors, I18n.get("hud.oceanplanet.all_done"), 0xFF7CFC00);
        } else {
            add(text, colors, I18n.get("hud.oceanplanet.goal", I18n.get("advancements.oceanplanet." + goal + ".title")), 0xFFFFD84D);
            for (String line : wrap(font, I18n.get("advancements.oceanplanet." + goal + ".desc"), WRAP_WIDTH)) {
                add(text, colors, line, 0xFFAAAAAA);
            }
        }

        int doneCount = 0;
        for (String id : ModAchievements.IDS) {
            if (ClientData.earned.contains(id)) {
                doneCount++;
            }
        }
        int totalCount = ModAchievements.IDS.length;
        add(text, colors, I18n.get("hud.oceanplanet.progress", doneCount, totalCount), 0xFF9FB4C7);

        int width = 0;
        for (String s : text) {
            width = Math.max(width, font.width(s));
        }
        int x = 4;
        int y = 4;
        int height = text.size() * 10 + 12;
        AbstractGui.fill(ms, x, y, x + width + 10, y + height, 0x90000000);
        AbstractGui.fill(ms, x, y, x + 2, y + height, accent);
        for (int i = 0; i < text.size(); i++) {
            font.drawShadow(ms, text.get(i), x + 6, y + 4 + i * 10, colors.get(i));
        }
        // полоса прогресса достижений
        int barX = x + 6;
        int barY = y + height - 6;
        int barW = width - 2;
        AbstractGui.fill(ms, barX, barY, barX + barW, barY + 3, 0xFF0B2A47);
        AbstractGui.fill(ms, barX, barY, barX + barW * doneCount / Math.max(1, totalCount), barY + 3, accent);

        // индикатор лавовой удочки в центре экрана
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof LavaRodItem && LavaRodItem.isCast(held)) {
            int cx = mc.getWindow().getGuiScaledWidth() / 2;
            int cy = mc.getWindow().getGuiScaledHeight() / 2 + 24;
            if (LavaRodItem.isBiting(held)) {
                boolean blink = (mc.level.getGameTime() / 3L) % 2L == 0L;
                AbstractGui.drawCenteredString(ms, font, I18n.get("hud.oceanplanet.bite"), cx, cy, blink ? 0xFFFF3B30 : 0xFFFFD84D);
            } else {
                AbstractGui.drawCenteredString(ms, font, I18n.get("hud.oceanplanet.waiting"), cx, cy, 0xFFAAAAAA);
            }
        }
    }

    private static void add(List<String> text, List<Integer> colors, String line, int color) {
        text.add(line);
        colors.add(color);
    }

    /** Перенос по словам по ширине в пикселях. */
    static List<String> wrap(FontRenderer font, String s, int maxWidth) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : s.split(" ")) {
            String candidate = cur.length() == 0 ? word : cur + " " + word;
            if (font.width(candidate) > maxWidth && cur.length() > 0) {
                out.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(candidate);
            }
        }
        if (cur.length() > 0) {
            out.add(cur.toString());
        }
        return out;
    }
}
