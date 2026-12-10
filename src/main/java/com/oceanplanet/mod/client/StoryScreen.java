package com.oceanplanet.mod.client;

import java.util.List;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TranslationTextComponent;

/** Предыстория ("Вы очнулись в лодке...") и обучение. Открывается при первом входе, по клавише J и ПКМ журналом. */
public class StoryScreen extends Screen {
    /** Страницы 0..STORY_PAGES-1 - предыстория, остальные - обучение. */
    private static final int STORY_PAGES = 4;
    private static final int PAGES = 8;

    private final Screen parent;
    private int page;
    private Button prev;
    private Button next;

    public StoryScreen(Screen parent) {
        super(new TranslationTextComponent("gui.oceanplanet.story.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height - 30;
        prev = this.addButton(new Button(cx - 154, y, 98, 20, new TranslationTextComponent("gui.oceanplanet.prev"), b -> go(-1)));
        this.addButton(new Button(cx - 50, y, 100, 20, new TranslationTextComponent("gui.oceanplanet.skip"), b -> this.onClose()));
        next = this.addButton(new Button(cx + 56, y, 98, 20, new TranslationTextComponent("gui.oceanplanet.next"), b -> {
            if (page >= PAGES - 1) {
                this.onClose();
            } else {
                go(1);
            }
        }));
        refresh();
    }

    private void go(int delta) {
        page = Math.max(0, Math.min(PAGES - 1, page + delta));
        refresh();
    }

    private void refresh() {
        prev.active = page > 0;
        next.setMessage(new TranslationTextComponent(page >= PAGES - 1 ? "gui.oceanplanet.done" : "gui.oceanplanet.next"));
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        this.fillGradient(ms, 0, 0, this.width, this.height, 0xFF031E38, 0xFF01070F);

        String chapter = I18n.get(page < STORY_PAGES ? "gui.oceanplanet.chapter.story" : "gui.oceanplanet.chapter.tutorial");
        AbstractGui.drawCenteredString(ms, this.font, chapter, this.width / 2, 22, 0x55CCFF);

        int textWidth = Math.min(this.width - 60, 340);
        int x = (this.width - textWidth) / 2;
        int y = 54;
        List<String> lines = ClientHud.wrap(this.font, I18n.get("story.oceanplanet.p" + (page + 1)), textWidth);
        for (String line : lines) {
            this.font.drawShadow(ms, line, x, y, 0xFFFFFF);
            y += 12;
        }

        AbstractGui.drawCenteredString(ms, this.font, (page + 1) + " / " + PAGES, this.width / 2, this.height - 46, 0x8899AA);
        super.render(ms, mouseX, mouseY, partialTicks);
    }
}
