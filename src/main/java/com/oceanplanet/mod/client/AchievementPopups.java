package com.oceanplanet.mod.client;

import java.util.ArrayDeque;
import java.util.Deque;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.oceanplanet.mod.ModAchievements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Уникальное уведомление о достижении: тёмная "морская" плашка выезжает сверху по центру,
 * цвет рамки зависит от типа (достижение / цель / испытание), по низу бежит анимированная волна.
 * Вместо ванильного тоста (он отключён в JSON достижений).
 */
public final class AchievementPopups {
    private static final long TOTAL_MS = 5200L;
    private static final long SLIDE_MS = 450L;
    private static final int W = 232;
    private static final int H = 46;

    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static String current;
    private static long start;

    private AchievementPopups() {}

    public static void push(String id) {
        if (!"root".equals(id)) {
            QUEUE.add(id);
        }
    }

    public static void clear() {
        QUEUE.clear();
        current = null;
    }

    private static String[] info(String id) {
        for (String[] a : ModAchievements.ALL) {
            if (a[0].equals(id)) {
                return a;
            }
        }
        return null;
    }

    private static double ease(double x) {
        double k = 1.0D - Math.max(0.0D, Math.min(1.0D, x));
        return 1.0D - k * k * k;
    }

    public static void render(MatrixStack ms, Minecraft mc) {
        long now = System.currentTimeMillis();
        if (current == null) {
            current = QUEUE.poll();
            if (current == null) {
                return;
            }
            start = now;
            String[] a = info(current);
            boolean challenge = a != null && "challenge".equals(a[2]);
            mc.getSoundManager().play(SimpleSound.forUI(
                    challenge ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, challenge ? 1.0F : 1.2F));
        }
        long t = now - start;
        if (t > TOTAL_MS) {
            current = null;
            return;
        }
        String[] a = info(current);
        if (a == null) {
            current = null;
            return;
        }

        double p;
        if (t < SLIDE_MS) {
            p = ease(t / (double) SLIDE_MS);
        } else if (t > TOTAL_MS - SLIDE_MS) {
            p = ease((TOTAL_MS - t) / (double) SLIDE_MS);
        } else {
            p = 1.0D;
        }

        String frame = a[2];
        int accent = "challenge".equals(frame) ? 0xFFC77DFF : ("goal".equals(frame) ? 0xFFFFD84D : 0xFF55CCFF);
        FontRenderer font = mc.font;
        int x = (mc.getWindow().getGuiScaledWidth() - W) / 2;
        int y = (int) (-H + (H + 8) * p);

        // рамка, фон, окошко иконки
        AbstractGui.fill(ms, x - 1, y - 1, x + W + 1, y + H + 1, accent);
        AbstractGui.fill(ms, x, y, x + W, y + H, 0xF006182B);
        AbstractGui.fill(ms, x + 6, y + 7, x + 38, y + 39, 0xFF0B2A47);
        ItemStack icon = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(a[1])));
        mc.getItemRenderer().renderGuiItem(icon, x + 14, y + 15);

        // анимированная волна по нижнему краю
        int waveColor = (accent & 0x00FFFFFF) | 0x99000000;
        for (int i = 0; i < W; i++) {
            int off = (int) Math.round(Math.sin((i + now / 45.0D) / 5.0D) * 1.5D);
            AbstractGui.fill(ms, x + i, y + H - 3 + off, x + i + 1, y + H, waveColor);
        }

        // тексты
        String label = I18n.get("hud.oceanplanet.popup." + frame);
        String title = I18n.get("advancements.oceanplanet." + a[0] + ".title");
        String desc = font.plainSubstrByWidth(I18n.get("advancements.oceanplanet." + a[0] + ".desc"), W - 52);
        font.drawShadow(ms, label, x + 46, y + 7, accent);
        font.drawShadow(ms, title, x + 46, y + 19, 0xFFFFFFFF);
        font.drawShadow(ms, desc, x + 46, y + 31, 0xFFAAB8C8);

        // счётчик справа сверху
        int done = 0;
        for (String id : ModAchievements.IDS) {
            if (ClientData.earned.contains(id)) {
                done++;
            }
        }
        String counter = done + "/" + ModAchievements.IDS.length;
        font.drawShadow(ms, counter, x + W - 6 - font.width(counter), y + 7, 0xFF8899AA);
    }
}
