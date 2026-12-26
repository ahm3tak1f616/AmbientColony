package com.ahmetakif.ambientcolony.client.gui;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AmbientColonyConfigScreen extends Screen {
    private static final int MAX_PANEL_HEIGHT = 296;
    private static final int ROW_STRIDE = 22;
    private static final int AMBIENCE_GROUP_GAP = 6;
    private static final String[] CATEGORIES = {"general", "categories", "realism", "debug"};

    private final Screen parentScreen;
    private final BuildingProfileRegistry profileRegistry;
    private final Map<String, String> numbers = new LinkedHashMap<>();
    private final Map<String, Boolean> toggles = new LinkedHashMap<>();
    private final Map<String, EditBox> boxes = new LinkedHashMap<>();
    private final List<String> disabledBuildings = new ArrayList<>();
    private final List<String> disabledSounds = new ArrayList<>();

    private AmbientColonyConfig.SoundChannel soundChannel;
    private int category;
    private int scrollOffset;
    private int visibleRows;
    private int totalRows;
    private int maxScroll;
    private int left;
    private int top;
    private int bottom;
    private int contentWidth;
    private Button done;
    private String invalidKey;

    public AmbientColonyConfigScreen(Screen parentScreen, BuildingProfileRegistry profileRegistry) {
        super(Component.translatable("ambientcolony.configuration.title"));
        this.parentScreen = parentScreen;
        this.profileRegistry = profileRegistry;

        toggles.put("enabled", AmbientColonyConfig.GENERAL.enabled.get());
        numbers.put("masterVolume", toPercentString(AmbientColonyConfig.GENERAL.masterVolume.get()));
        numbers.put("ambientBedVolume", toPercentString(AmbientColonyConfig.GENERAL.ambientBedVolume.get()));
        numbers.put("townAmbienceVolume", toPercentString(AmbientColonyConfig.GENERAL.townAmbienceVolume.get()));
        numbers.put("cooldownMultiplier", BigDecimal.valueOf(AmbientColonyConfig.GENERAL.cooldownMultiplier.get()).stripTrailingZeros().toPlainString());
        soundChannel = AmbientColonyConfig.GENERAL.soundChannel.get();
        numbers.put("maxConcurrentSounds", String.valueOf(AmbientColonyConfig.GENERAL.maxConcurrentSounds.get()));
        numbers.put("maxConcurrentBeds", String.valueOf(AmbientColonyConfig.GENERAL.maxConcurrentBeds.get()));
        numbers.put("scanIntervalTicks", String.valueOf(AmbientColonyConfig.GENERAL.scanIntervalTicks.get()));
        numbers.put("maxScanRadius", String.valueOf(AmbientColonyConfig.GENERAL.maxScanRadius.get()));

        numbers.put("craft", toPercentString(AmbientColonyConfig.CATEGORIES.craft.get()));
        numbers.put("military", toPercentString(AmbientColonyConfig.CATEGORIES.military.get()));
        numbers.put("social", toPercentString(AmbientColonyConfig.CATEGORIES.social.get()));
        numbers.put("agriculture", toPercentString(AmbientColonyConfig.CATEGORIES.agriculture.get()));
        numbers.put("gathering", toPercentString(AmbientColonyConfig.CATEGORIES.gathering.get()));
        numbers.put("civic", toPercentString(AmbientColonyConfig.CATEGORIES.civic.get()));
        numbers.put("event", toPercentString(AmbientColonyConfig.CATEGORIES.event.get()));

        toggles.put("requireActiveCitizen", AmbientColonyConfig.REALISM.requireActiveCitizen.get());
        toggles.put("scaleWithBuildingLevel", AmbientColonyConfig.REALISM.scaleWithBuildingLevel.get());
        toggles.put("enableColonyBells", AmbientColonyConfig.REALISM.enableColonyBells.get());
        toggles.put("enableRaidHorn", AmbientColonyConfig.REALISM.enableRaidHorn.get());
        disabledBuildings.addAll(AmbientColonyConfig.REALISM.disabledBuildings.get());
        disabledSounds.addAll(AmbientColonyConfig.REALISM.disabledSounds.get());

        toggles.put("showDebugHud", AmbientColonyConfig.DEBUG.showDebugHud.get());
        toggles.put("debugLogging", AmbientColonyConfig.DEBUG.debugLogging.get());
    }

    private static String toPercentString(double scalar) {
        return BigDecimal.valueOf(scalar).movePointRight(2).stripTrailingZeros().toPlainString();
    }

    private Component label(String key) {
        return Component.translatable("ambientcolony.configuration." + key);
    }

    private Component tooltip(String key) {
        return Component.translatable("ambientcolony.configuration." + key + ".tooltip");
    }

    private void captureInputs() {
        boxes.forEach((key, box) -> numbers.put(key, box.getValue()));
    }

    private void openScreen(Screen screen) {
        (minecraft != null ? minecraft : Minecraft.getInstance()).setScreen(screen);
    }

    private void rebuild() {
        captureInputs();
        boxes.clear();
        init(minecraft != null ? minecraft : Minecraft.getInstance(), width, height);
    }

    @Override
    protected void init() {
        captureInputs();
        boxes.clear();

        left = Math.max(12, (width - 384) / 2);
        contentWidth = width - left * 2;
        int preferredHeight = switch (category) {
            case 0 -> 268;
            case 2 -> 214;
            case 3 -> 140;
            default -> MAX_PANEL_HEIGHT;
        };
        int panelHeight = Math.min(preferredHeight, Math.max(136, height - 16));
        top = Math.max(8, (height - panelHeight) / 2);
        bottom = top + panelHeight;

        String[] keys = currentRowKeys();
        totalRows = keys.length;
        int footerTop = category == 2 ? bottom - 56 : bottom - 32;
        int availableHeight = Math.max(ROW_STRIDE, footerTop - (top + 58));
        int naturalHeight = totalRows * ROW_STRIDE + (category == 1 ? AMBIENCE_GROUP_GAP : 0);
        if (naturalHeight <= availableHeight) {
            visibleRows = totalRows;
            maxScroll = 0;
            scrollOffset = 0;
        } else {
            visibleRows = Math.max(1, availableHeight / ROW_STRIDE);
            maxScroll = Math.max(0, totalRows - visibleRows);
            scrollOffset = Math.clamp(scrollOffset, 0, maxScroll);
        }

        int tabWidth = (contentWidth - (CATEGORIES.length - 1) * 6) / CATEGORIES.length;
        for (int index = 0; index < CATEGORIES.length; index++) {
            int selected = index;
            Button tab = addRenderableWidget(Button.builder(
                    Component.translatable("ambientcolony.gui.settings." + CATEGORIES[index]),
                    button -> {
                        category = selected;
                        scrollOffset = 0;
                        rebuild();
                    }
            ).bounds(left + index * (tabWidth + 6), top + 28, tabWidth, 20).build());
            tab.active = index != category;
        }

        int endRow = Math.min(totalRows, scrollOffset + visibleRows);
        for (int rowIndex = scrollOffset; rowIndex < endRow; rowIndex++) {
            String key = keys[rowIndex];
            int slot = rowIndex - scrollOffset;
            if (key.equals("soundChannel")) {
                channelCycle(slot);
            } else if (toggles.containsKey(key)) {
                toggle(key, slot);
            } else {
                number(key, slot);
            }
        }

        if (category == 2) {
            int half = (contentWidth - 6) / 2;
            addRenderableWidget(Button.builder(
                    Component.translatable("ambientcolony.gui.filters.buildings_button", disabledBuildings.size()),
                    button -> {
                        captureInputs();
                        openScreen(new MutedFiltersScreen(
                                this,
                                MutedFiltersScreen.Mode.BUILDINGS,
                                disabledBuildings,
                                profileRegistry,
                                updated -> {
                                    disabledBuildings.clear();
                                    disabledBuildings.addAll(updated);
                                }
                        ));
                    }
            ).bounds(left, bottom - 52, half, 20).tooltip(Tooltip.create(tooltip("disabledBuildings"))).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("ambientcolony.gui.filters.sounds_button", disabledSounds.size()),
                    button -> {
                        captureInputs();
                        openScreen(new MutedFiltersScreen(
                                this,
                                MutedFiltersScreen.Mode.SOUNDS,
                                disabledSounds,
                                profileRegistry,
                                updated -> {
                                    disabledSounds.clear();
                                    disabledSounds.addAll(updated);
                                }
                        ));
                    }
            ).bounds(left + half + 6, bottom - 52, half, 20).tooltip(Tooltip.create(tooltip("disabledSounds"))).build());
        }

        int third = (contentWidth - 12) / 3;
        addRenderableWidget(Button.builder(Component.translatable("ambientcolony.gui.defaults"), button -> {
            captureInputs();
            openScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    restoreDefaults();
                }
                openScreen(this);
            }, Component.translatable("ambientcolony.gui.settings.reset_title"),
                    Component.translatable("ambientcolony.gui.settings.reset_message"),
                    Component.translatable("ambientcolony.gui.restore_defaults.confirm"),
                    CommonComponents.GUI_CANCEL));
        }).bounds(left, bottom - 26, third, 20).build());

        done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> saveAndClose())
                .bounds(left + third + 6, bottom - 26, third, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(left + (third + 6) * 2, bottom - 26, third, 20).build());

        validate();
    }

    private void restoreDefaults() {
        toggles.put("enabled", AmbientColonyConfig.GENERAL.enabled.getDefault());
        numbers.put("masterVolume", toPercentString(AmbientColonyConfig.GENERAL.masterVolume.getDefault()));
        numbers.put("ambientBedVolume", toPercentString(AmbientColonyConfig.GENERAL.ambientBedVolume.getDefault()));
        numbers.put("townAmbienceVolume", toPercentString(AmbientColonyConfig.GENERAL.townAmbienceVolume.getDefault()));
        numbers.put("cooldownMultiplier", BigDecimal.valueOf(AmbientColonyConfig.GENERAL.cooldownMultiplier.getDefault()).stripTrailingZeros().toPlainString());
        soundChannel = AmbientColonyConfig.GENERAL.soundChannel.getDefault();
        numbers.put("maxConcurrentSounds", String.valueOf(AmbientColonyConfig.GENERAL.maxConcurrentSounds.getDefault()));
        numbers.put("maxConcurrentBeds", String.valueOf(AmbientColonyConfig.GENERAL.maxConcurrentBeds.getDefault()));
        numbers.put("scanIntervalTicks", String.valueOf(AmbientColonyConfig.GENERAL.scanIntervalTicks.getDefault()));
        numbers.put("maxScanRadius", String.valueOf(AmbientColonyConfig.GENERAL.maxScanRadius.getDefault()));

        numbers.put("craft", toPercentString(AmbientColonyConfig.CATEGORIES.craft.getDefault()));
        numbers.put("military", toPercentString(AmbientColonyConfig.CATEGORIES.military.getDefault()));
        numbers.put("social", toPercentString(AmbientColonyConfig.CATEGORIES.social.getDefault()));
        numbers.put("agriculture", toPercentString(AmbientColonyConfig.CATEGORIES.agriculture.getDefault()));
        numbers.put("gathering", toPercentString(AmbientColonyConfig.CATEGORIES.gathering.getDefault()));
        numbers.put("civic", toPercentString(AmbientColonyConfig.CATEGORIES.civic.getDefault()));
        numbers.put("event", toPercentString(AmbientColonyConfig.CATEGORIES.event.getDefault()));

        toggles.put("requireActiveCitizen", AmbientColonyConfig.REALISM.requireActiveCitizen.getDefault());
        toggles.put("scaleWithBuildingLevel", AmbientColonyConfig.REALISM.scaleWithBuildingLevel.getDefault());
        toggles.put("enableColonyBells", AmbientColonyConfig.REALISM.enableColonyBells.getDefault());
        toggles.put("enableRaidHorn", AmbientColonyConfig.REALISM.enableRaidHorn.getDefault());
        disabledBuildings.clear();
        disabledBuildings.addAll(AmbientColonyConfig.REALISM.disabledBuildings.getDefault());
        disabledSounds.clear();
        disabledSounds.addAll(AmbientColonyConfig.REALISM.disabledSounds.getDefault());

        toggles.put("showDebugHud", AmbientColonyConfig.DEBUG.showDebugHud.getDefault());
        toggles.put("debugLogging", AmbientColonyConfig.DEBUG.debugLogging.getDefault());
        boxes.clear();
    }

    private int rowY(int slot) {
        int extraGap = (maxScroll == 0 && category == 1 && slot >= 7) ? AMBIENCE_GROUP_GAP : 0;
        return top + 58 + slot * ROW_STRIDE + extraGap;
    }

    private void number(String key, int row) {
        EditBox box = new EditBox(font, left + contentWidth - 98, rowY(row), 64, 20, label(key));
        box.setMaxLength(16);
        box.setValue(numbers.get(key));
        box.setTooltip(Tooltip.create(tooltip(key)));
        boxes.put(key, box);
        addRenderableWidget(box);
        box.setResponder(value -> {
            numbers.put(key, value);
            validate();
        });
    }

    private Component toggleLabel(String key) {
        return Component.translatable(toggles.get(key) ? "options.on" : "options.off");
    }

    private void toggle(String key, int row) {
        addRenderableWidget(Button.builder(toggleLabel(key), button -> {
            toggles.put(key, !toggles.get(key));
            button.setMessage(toggleLabel(key));
        }).bounds(left + contentWidth - 98, rowY(row), 64, 20)
                .tooltip(Tooltip.create(tooltip(key))).build());
    }

    private void channelCycle(int slot) {
        addRenderableWidget(Button.builder(Component.literal(soundChannel.name()), button -> {
            AmbientColonyConfig.SoundChannel[] values = AmbientColonyConfig.SoundChannel.values();
            soundChannel = values[(soundChannel.ordinal() + 1) % values.length];
            button.setMessage(Component.literal(soundChannel.name()));
        }).bounds(left + contentWidth - 98, rowY(slot), 64, 20)
                .tooltip(Tooltip.create(tooltip("soundChannel"))).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (maxScroll > 0 && verticalAmount != 0) {
            int next = Math.clamp(scrollOffset + (verticalAmount > 0 ? -1 : 1), 0, maxScroll);
            if (next != scrollOffset) {
                scrollOffset = next;
                rebuild();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private double value(String key) {
        return new BigDecimal(numbers.get(key).trim().replace(',', '.')).doubleValue();
    }

    private double percentValue(String key) {
        return new BigDecimal(numbers.get(key).trim().replace(',', '.')).movePointLeft(2).doubleValue();
    }

    private boolean valid(String key) {
        try {
            double v = value(key);
            if (!Double.isFinite(v)) {
                return false;
            }
            return switch (key) {
                case "masterVolume", "ambientBedVolume", "townAmbienceVolume",
                     "craft", "military", "social", "agriculture", "gathering", "civic", "event" ->
                        v >= 0.0 && v <= 200.0;
                case "cooldownMultiplier" -> v >= 0.25 && v <= 4.0;
                case "maxConcurrentSounds" -> v == Math.rint(v) && v >= 1 && v <= 16;
                case "maxConcurrentBeds" -> v == Math.rint(v) && v >= 0 && v <= 8;
                case "scanIntervalTicks" -> v == Math.rint(v) && v >= 10 && v <= 100;
                case "maxScanRadius" -> v == Math.rint(v) && v >= 16 && v <= 96;
                default -> false;
            };
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private void validate() {
        invalidKey = null;
        for (String key : numbers.keySet()) {
            if (!valid(key)) {
                invalidKey = key;
                break;
            }
        }
        boxes.forEach((key, box) -> box.setTextColor(valid(key) ? 0xE0E0E0 : 0xFF7777));
        if (done != null) {
            done.active = invalidKey == null;
            done.setTooltip(invalidKey == null
                    ? null
                    : Tooltip.create(Component.translatable("ambientcolony.gui.settings.invalid", label(invalidKey))));
        }
    }

    private void saveAndClose() {
        captureInputs();
        validate();
        if (invalidKey != null) {
            return;
        }

        AmbientColonyConfig.GENERAL.enabled.set(toggles.get("enabled"));
        AmbientColonyConfig.GENERAL.masterVolume.set(percentValue("masterVolume"));
        AmbientColonyConfig.GENERAL.ambientBedVolume.set(percentValue("ambientBedVolume"));
        AmbientColonyConfig.GENERAL.townAmbienceVolume.set(percentValue("townAmbienceVolume"));
        AmbientColonyConfig.GENERAL.cooldownMultiplier.set(value("cooldownMultiplier"));
        AmbientColonyConfig.GENERAL.soundChannel.set(soundChannel);
        AmbientColonyConfig.GENERAL.maxConcurrentSounds.set((int) value("maxConcurrentSounds"));
        AmbientColonyConfig.GENERAL.maxConcurrentBeds.set((int) value("maxConcurrentBeds"));
        AmbientColonyConfig.GENERAL.scanIntervalTicks.set((int) value("scanIntervalTicks"));
        AmbientColonyConfig.GENERAL.maxScanRadius.set((int) value("maxScanRadius"));

        AmbientColonyConfig.CATEGORIES.craft.set(percentValue("craft"));
        AmbientColonyConfig.CATEGORIES.military.set(percentValue("military"));
        AmbientColonyConfig.CATEGORIES.social.set(percentValue("social"));
        AmbientColonyConfig.CATEGORIES.agriculture.set(percentValue("agriculture"));
        AmbientColonyConfig.CATEGORIES.gathering.set(percentValue("gathering"));
        AmbientColonyConfig.CATEGORIES.civic.set(percentValue("civic"));
        AmbientColonyConfig.CATEGORIES.event.set(percentValue("event"));

        AmbientColonyConfig.REALISM.requireActiveCitizen.set(toggles.get("requireActiveCitizen"));
        AmbientColonyConfig.REALISM.scaleWithBuildingLevel.set(toggles.get("scaleWithBuildingLevel"));
        AmbientColonyConfig.REALISM.enableColonyBells.set(toggles.get("enableColonyBells"));
        AmbientColonyConfig.REALISM.enableRaidHorn.set(toggles.get("enableRaidHorn"));
        AmbientColonyConfig.REALISM.disabledBuildings.set(List.copyOf(disabledBuildings));
        AmbientColonyConfig.REALISM.disabledSounds.set(List.copyOf(disabledSounds));

        AmbientColonyConfig.DEBUG.showDebugHud.set(toggles.get("showDebugHud"));
        AmbientColonyConfig.DEBUG.debugLogging.set(toggles.get("debugLogging"));
        AmbientColonyConfig.SPEC.save();

        if (AmbientColonyMod.getAudioDirector() != null) {
            AmbientColonyMod.getAudioDirector().onConfigChanged();
        }
        onClose();
    }

    @Override
    public void onClose() {
        openScreen(parentScreen);
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        renderPanel(graphics);
    }

    private String[] currentRowKeys() {
        return switch (category) {
            case 0 -> new String[]{
                    "enabled", "masterVolume", "cooldownMultiplier", "soundChannel",
                    "maxConcurrentSounds", "maxConcurrentBeds", "scanIntervalTicks", "maxScanRadius"
            };
            case 1 -> new String[]{
                    "craft", "military", "social", "agriculture", "gathering", "civic", "event",
                    "ambientBedVolume", "townAmbienceVolume"
            };
            case 2 -> new String[]{"requireActiveCitizen", "scaleWithBuildingLevel", "enableColonyBells", "enableRaidHorn"};
            default -> new String[]{"showDebugHud", "debugLogging"};
        };
    }

    private void renderPanel(GuiGraphics graphics) {
        ColonyWidgets.panel(graphics, left - 10, top, contentWidth + 20, bottom - top);
        graphics.drawString(font, title, width / 2 - font.width(title) / 2, top + 10, 0x303030, false);
        String[] keys = currentRowKeys();
        int endRow = Math.min(keys.length, scrollOffset + visibleRows);
        for (int rowIndex = scrollOffset; rowIndex < endRow; rowIndex++) {
            int slot = rowIndex - scrollOffset;
            int y = rowY(slot);
            if (category == 1 && rowIndex == 7 && slot > 0) {
                graphics.fill(left - 3, y - 4, left + contentWidth + 3, y - 3, 0xFF707070);
            }
            graphics.fill(left - 3, y - 1, left + contentWidth + 3, y + 21, rowIndex % 2 == 0 ? 0xFFB5B5B5 : 0xFFBCBCBC);
            if (!boxes.containsKey(keys[rowIndex])) {
                String name = font.plainSubstrByWidth(label(keys[rowIndex]).getString(), contentWidth - 110);
                graphics.drawString(font, name, left + 3, y + 6, 0x303030, false);
            }
        }
        if (maxScroll > 0) {
            int trackX = left + contentWidth + 4;
            int trackTop = top + 58;
            int trackHeight = visibleRows * ROW_STRIDE;
            graphics.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight, 0xFF909090);
            int thumbHeight = Math.max(12, trackHeight * visibleRows / Math.max(1, totalRows));
            int thumbY = trackTop + (trackHeight - thumbHeight) * scrollOffset / maxScroll;
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, 0xFF404040);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        boxes.forEach((key, box) -> {
            String name = label(key).getString();
            graphics.drawString(font, font.plainSubstrByWidth(name, box.getX() - left - 10), left + 3, box.getY() + 6, 0x303030, false);
            Component unit = switch (key) {
                case "masterVolume", "ambientBedVolume", "townAmbienceVolume",
                     "craft", "military", "social", "agriculture", "gathering", "civic", "event" ->
                        Component.literal("%");
                case "cooldownMultiplier" -> Component.literal("x");
                case "scanIntervalTicks" -> Component.translatable("ambientcolony.gui.unit.ticks");
                case "maxScanRadius" -> Component.translatable("ambientcolony.gui.unit.blocks");
                default -> Component.empty();
            };
            graphics.drawString(font, unit, box.getX() + box.getWidth() + 5, box.getY() + 6, 0x555555, false);
        });
    }
}
