package com.oceanplanet.mod.client;

import java.util.Set;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.oceanplanet.mod.ModAchievements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Окно достижений мода. Открывается кнопкой в главном меню и клавишей K в игре.
 * В главном меню показаны достижения, полученные в любых мирах; в игре - в текущем мире.
 */
public class AchievementsScreen extends Screen {
    private static final int COLUMNS = 3;
    private static final int ROW_HEIGHT = 24;

    private final Screen parent;

    public AchievementsScreen(Screen parent) {
        super(new TranslationTextComponent("gui.oceanplanet.achievements_title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ClientData.ensureLoaded();
        this.addButton(new Button(this.width / 2 - 100, this.height - 28, 200, 20,
                new TranslationTextComponent("gui.oceanplanet.done"), b -> this.onClose()));
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    private static boolean inWorld() {
        return Minecraft.getInstance().level != null;
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        this.fillGradient(ms, 0, 0, this.width, this.height, 0xFF031E38, 0xFF01070F);

        Set<String> earned = inWorld() ? ClientData.earned : ClientData.ever;
        int total = ModAchievements.ALL.length;
        int done = 0;
        for (String[] a : ModAchievements.ALL) {
            if (earned.contains(a[0])) {
                done++;
            }
        }
        AbstractGui.drawCenteredString(ms, this.font, I18n.get("gui.oceanplanet.achievements_title") + "  " + done + " / " + total,
                this.width / 2, 12, 0x55CCFF);
        AbstractGui.drawCenteredString(ms, this.font,
                I18n.get(inWorld() ? "gui.oceanplanet.scope_world" : "gui.oceanplanet.scope_all"),
                this.width / 2, 25, 0x8899AA);

        int rows = (total + COLUMNS - 1) / COLUMNS;
        int colWidth = (this.width - 24) / COLUMNS;
        int top = 42;
        StringTextComponent hoverTip = null;

        for (int i = 0; i < total; i++) {
            String id = ModAchievements.ALL[i][0];
            int col = i / rows;
            int row = i % rows;
            int x = 12 + col * colWidth;
            int y = top + row * ROW_HEIGHT;
            boolean got = earned.contains(id);

            ItemStack icon = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ModAchievements.ALL[i][1])));
            this.itemRenderer.renderGuiItem(icon, x, y);
            if (!got) {
                AbstractGui.fill(ms, x, y, x + 16, y + 16, 0xB0000000);
            }

            String title = I18n.get("advancements.oceanplanet." + id + ".title");
            title = this.font.plainSubstrByWidth(title, colWidth - 28);
            this.font.drawShadow(ms, title, x + 22, y + 4, got ? 0xFF7CFC00 : 0xFF8899AA);

            if (mouseX >= x && mouseX < x + colWidth - 6 && mouseY >= y && mouseY < y + 20) {
                hoverTip = new StringTextComponent(I18n.get("advancements.oceanplanet." + id + ".title") + " - "
                        + I18n.get("advancements.oceanplanet." + id + ".desc"));
            }
        }

        super.render(ms, mouseX, mouseY, partialTicks);
        if (hoverTip != null) {
            this.renderTooltip(ms, hoverTip, mouseX, mouseY);
        }
    }
}
