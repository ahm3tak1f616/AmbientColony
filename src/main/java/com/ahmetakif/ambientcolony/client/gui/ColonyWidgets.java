package com.ahmetakif.ambientcolony.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class ColonyWidgets {
    private ColonyWidgets() {
    }

    static void panel(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF101010);
        g.fill(x, y, x + width, y + height, 0xFFC6C6C6);
        g.fill(x, y, x + width - 1, y + 2, 0xFFFFFFFF);
        g.fill(x, y, x + 2, y + height - 1, 0xFFFFFFFF);
        g.fill(x + 2, y + height - 2, x + width, y + height, 0xFF555555);
        g.fill(x + width - 2, y + 2, x + width, y + height, 0xFF555555);
    }

    static final class FilterEntryButton extends Button {
        private final String entryId;
        private final String detail;
        private final String badge;
        private final boolean warning;

        FilterEntryButton(int x, int y, int width, String entryId, String detail, String badge, boolean warning, OnPress action) {
            super(x, y, width, 24, Component.literal(entryId), action, DEFAULT_NARRATION);
            this.entryId = entryId;
            this.detail = detail;
            this.badge = badge;
            this.warning = warning;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            var font = Minecraft.getInstance().font;
            int x = getX();
            int y = getY();
            int w = getWidth();
            g.fill(x, y, x + w, y + 24, isHoveredOrFocused() ? 0xFFADBDCB : 0xFFB3B3B3);
            g.fill(x, y + 23, x + w, y + 24, 0xFF999999);

            int badgeWidth = font.width(badge);
            int rightReserve = badgeWidth + 12;
            int leftWidth = Math.max(40, w - rightReserve - 8);
            String title = entryId;
            if (!detail.isEmpty()) {
                title = entryId + " — " + detail;
            }
            g.drawString(font, font.plainSubstrByWidth(title, leftWidth), x + 6, y + 8, warning ? 0x884400 : 0x303030, false);
            g.drawString(font, badge, x + w - badgeWidth - 6, y + 8, isHoveredOrFocused() ? 0x882222 : 0x555555, false);
        }
    }

    static final class CandidateToggleButton extends Button {
        private final String entryId;
        private final String detail;
        private boolean muted;

        CandidateToggleButton(int x, int y, int width, String entryId, String detail, boolean muted, OnPress action) {
            super(x, y, width, 22, Component.literal(entryId), action, DEFAULT_NARRATION);
            this.entryId = entryId;
            this.detail = detail;
            this.muted = muted;
        }

        void setMuted(boolean muted) {
            this.muted = muted;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            var font = Minecraft.getInstance().font;
            int x = getX();
            int y = getY();
            int w = getWidth();
            int bg = muted ? 0xFFA3B2D9 : (isHoveredOrFocused() ? 0xFFADBDCB : 0xFFB3B3B3);
            g.fill(x, y, x + w, y + 22, bg);
            g.fill(x, y + 21, x + w, y + 22, 0xFF999999);

            String state = Component.translatable(muted ? "ambientcolony.gui.filters.muted_tag" : "ambientcolony.gui.filters.active_tag").getString();
            int stateWidth = font.width(state);
            int maxLeftWidth = Math.max(40, w - stateWidth - 18);
            String title = detail.isEmpty() ? entryId : entryId + " — " + detail;
            g.drawString(font, font.plainSubstrByWidth(title, maxLeftWidth), x + 6, y + 7, 0x303030, false);
            g.drawString(font, state, x + w - stateWidth - 6, y + 7, muted ? 0x223366 : 0x555555, false);
        }
    }
}
