package com.ahmetakif.ambientcolony.client.gui;

import com.ahmetakif.ambientcolony.model.BuildingAcousticProfile;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import com.ahmetakif.ambientcolony.registry.ModSoundIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class MutedFiltersScreen extends Screen {
    public enum Mode {
        BUILDINGS,
        SOUNDS
    }

    private enum View {
        LIST,
        BROWSE
    }

    private record Candidate(String id, String detail) {
    }

    private final Screen parentScreen;
    private final Mode mode;
    private final Consumer<List<String>> apply;
    private final List<String> entries;
    private final List<Candidate> allCandidates = new ArrayList<>();
    private final Map<String, String> detailLookup = new HashMap<>();
    private final List<Candidate> filteredCandidates = new ArrayList<>();
    private final List<Button> candidateButtons = new ArrayList<>();

    private View view = View.LIST;
    private int left;
    private int top;
    private int bottom;
    private int contentWidth;
    private int panelHeight;
    private int page;
    private int listPage;
    private int pageSize;
    private String searchText = "";
    private EditBox searchBox;
    private Button addCustomButton;
    private Button previousButton;
    private Button nextButton;

    public MutedFiltersScreen(
            Screen parentScreen,
            Mode mode,
            List<String> initialEntries,
            BuildingProfileRegistry profileRegistry,
            Consumer<List<String>> apply
    ) {
        super(Component.translatable(mode == Mode.BUILDINGS ? "ambientcolony.gui.filters.buildings_title" : "ambientcolony.gui.filters.sounds_title"));
        this.parentScreen = parentScreen;
        this.mode = mode;
        this.apply = apply;
        this.entries = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String raw : initialEntries) {
            String normalized = normalizeEntry(raw);
            if (!normalized.isEmpty() && seen.add(normalized)) {
                entries.add(normalized);
            }
        }
        populateCandidates(profileRegistry);
    }

    private void populateCandidates(BuildingProfileRegistry profileRegistry) {
        if (mode == Mode.BUILDINGS) {
            for (BuildingAcousticProfile profile : profileRegistry.getAllProfiles()) {
                String id = profile.buildingRegistryId();
                String detail = profile.category().name().toLowerCase(Locale.ROOT);
                allCandidates.add(new Candidate(id, detail));
                detailLookup.put(id, detail);
            }
        } else {
            for (ResourceLocation rl : ModSoundIds.allIds()) {
                String path = rl.getPath();
                allCandidates.add(new Candidate(path, ""));
                detailLookup.put(path, "");
            }
        }
        allCandidates.sort(Comparator.comparing(Candidate::id));
    }

    private String normalizeEntry(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return BuildingProfileRegistry.normalizeKey(raw);
    }

    private Component text(String key, Object... args) {
        return Component.translatable("ambientcolony.gui." + key, args);
    }

    @Override
    protected void init() {
        if (view == View.BROWSE && searchBox != null) {
            searchText = searchBox.getValue();
        }
        left = Math.max(12, (width - 384) / 2);
        panelHeight = Math.min(height - 20, 290);
        top = (height - panelHeight) / 2;
        bottom = top + panelHeight;
        contentWidth = width - left * 2;
        candidateButtons.clear();
        if (view == View.LIST) {
            initList();
        } else {
            initBrowse();
        }
    }

    private void openScreen(Screen screen) {
        (minecraft != null ? minecraft : Minecraft.getInstance()).setScreen(screen);
    }

    private void rebuildView() {
        init(minecraft != null ? minecraft : Minecraft.getInstance(), width, height);
    }

    private void show(View nextView) {
        if (view == View.BROWSE && searchBox != null) {
            searchText = searchBox.getValue();
        }
        view = nextView;
        searchBox = null;
        addCustomButton = null;
        rebuildView();
    }

    private void initList() {
        pageSize = Math.max(1, (panelHeight - 110) / 26);
        int maxPage = Math.max(0, (entries.size() - 1) / pageSize);
        page = Math.clamp(listPage, 0, maxPage);
        listPage = page;

        for (int row = 0; row < pageSize && page * pageSize + row < entries.size(); row++) {
            int index = page * pageSize + row;
            String id = entries.get(index);
            String detail = detailLookup.getOrDefault(id, text("filters.custom_tag").getString());
            boolean unknown = !detailLookup.containsKey(id);
            var button = new ColonyWidgets.FilterEntryButton(
                    left,
                    top + 32 + row * 26,
                    contentWidth,
                    id,
                    detail,
                    text("filters.remove").getString(),
                    unknown,
                    b -> {
                        entries.remove(index);
                        rebuildView();
                    }
            );
            button.setTooltip(Tooltip.create(text("filters.remove_tooltip", id)));
            addRenderableWidget(button);
        }

        initPager(bottom - 76);

        int half = (contentWidth - 6) / 2;
        addRenderableWidget(Button.builder(text("filters.browse"), button -> {
            page = 0;
            show(View.BROWSE);
        }).bounds(left, bottom - 50, half, 20).build());

        addRenderableWidget(Button.builder(text("defaults"), button -> openScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                entries.clear();
                listPage = 0;
            }
            openScreen(this);
        }, text("filters.clear_title"), text("filters.clear_message"), text("restore_defaults.confirm"), CommonComponents.GUI_CANCEL)))
                .bounds(left + half + 6, bottom - 50, half, 20).build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
            apply.accept(List.copyOf(entries));
            openScreen(parentScreen);
        }).bounds(left, bottom - 26, half, 20).build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> openScreen(parentScreen))
                .bounds(left + half + 6, bottom - 26, half, 20).build());
    }

    private void initBrowse() {
        int customWidth = 88;
        searchBox = new EditBox(font, left, top + 30, contentWidth - customWidth - 6, 20, text("filters.search"));
        searchBox.setMaxLength(128);
        searchBox.setHint(text("filters.search_hint"));
        searchBox.setValue(searchText);
        addRenderableWidget(searchBox);

        addCustomButton = addRenderableWidget(Button.builder(text("filters.add_custom"), button -> {
            String normalized = normalizeEntry(searchBox.getValue());
            if (!normalized.isEmpty() && !entries.contains(normalized)) {
                entries.add(normalized);
                refreshBrowseRows();
            }
        }).bounds(left + contentWidth - customWidth, top + 30, customWidth, 20)
                .tooltip(Tooltip.create(text("filters.add_custom_tooltip"))).build());

        searchBox.setResponder(value -> {
            searchText = value;
            page = 0;
            refreshBrowseRows();
        });

        pageSize = Math.max(1, (panelHeight - 134) / 24);
        initPager(bottom - 52);
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> show(View.LIST))
                .bounds(left, bottom - 26, contentWidth, 20).build());
        refreshBrowseRows();
        setFocused(searchBox);
        searchBox.setFocused(true);
    }

    private void refreshBrowseRows() {
        for (Button button : candidateButtons) {
            removeWidget(button);
        }
        candidateButtons.clear();

        filterCandidates();
        int maxPage = Math.max(0, (filteredCandidates.size() - 1) / pageSize);
        page = Math.clamp(page, 0, maxPage);

        for (int row = 0; row < pageSize && page * pageSize + row < filteredCandidates.size(); row++) {
            candidateButtons.add(addCandidateRow(filteredCandidates.get(page * pageSize + row), row));
        }

        updatePager();
        updateAddCustomButton();
    }

    private void filterCandidates() {
        filteredCandidates.clear();
        String query = searchText.trim().toLowerCase(Locale.ROOT);
        for (Candidate candidate : allCandidates) {
            if (query.isEmpty() || candidate.id().contains(query) || candidate.detail().contains(query)) {
                filteredCandidates.add(candidate);
            }
        }
    }

    private void updateAddCustomButton() {
        if (addCustomButton == null || searchBox == null) {
            return;
        }
        String normalized = normalizeEntry(searchBox.getValue());
        addCustomButton.active = !normalized.isEmpty() && !entries.contains(normalized);
    }

    private void initPager(int y) {
        previousButton = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
                .bounds(left, y, 24, 20).build());
        nextButton = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(left + contentWidth - 24, y, 24, 20).build());
        updatePager();
    }

    private void updatePager() {
        int count = view == View.BROWSE ? filteredCandidates.size() : entries.size();
        int pages = Math.max(1, (count + pageSize - 1) / pageSize);
        if (previousButton != null) {
            previousButton.active = page > 0;
        }
        if (nextButton != null) {
            nextButton.active = page + 1 < pages;
        }
    }

    private Button addCandidateRow(Candidate candidate, int row) {
        var rowButton = new ColonyWidgets.CandidateToggleButton(
                left,
                top + 56 + row * 24,
                contentWidth,
                candidate.id(),
                candidate.detail(),
                entries.contains(candidate.id()),
                button -> {
                    if (entries.contains(candidate.id())) {
                        entries.remove(candidate.id());
                    } else {
                        entries.add(candidate.id());
                    }
                    ((ColonyWidgets.CandidateToggleButton) button).setMuted(entries.contains(candidate.id()));
                    updateAddCustomButton();
                }
        );
        return addRenderableWidget(rowButton);
    }

    private void changePage(int delta) {
        int count = view == View.BROWSE ? filteredCandidates.size() : entries.size();
        int pages = Math.max(1, (count + pageSize - 1) / pageSize);
        int next = Math.clamp(page + delta, 0, pages - 1);
        if (next == page) {
            return;
        }
        page = next;
        if (view == View.LIST) {
            listPage = page;
            rebuildView();
        } else {
            refreshBrowseRows();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount != 0) {
            changePage(verticalAmount > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void onClose() {
        if (view == View.BROWSE) {
            show(View.LIST);
        } else {
            openScreen(parentScreen);
        }
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        ColonyWidgets.panel(graphics, left - 10, top, contentWidth + 20, panelHeight);
        Component heading = view == View.BROWSE ? text(mode == Mode.BUILDINGS ? "filters.browse_buildings" : "filters.browse_sounds") : title;
        graphics.drawString(font, heading, width / 2 - font.width(heading) / 2, top + 10, 0x303030, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int count = view == View.BROWSE ? filteredCandidates.size() : entries.size();
        int pages = Math.max(1, (count + pageSize - 1) / pageSize);
        int y = view == View.BROWSE ? bottom - 46 : bottom - 70;
        Component pageLabel = text("filters.page", page + 1, pages);
        graphics.drawString(font, pageLabel, width / 2 - font.width(pageLabel) / 2, y, 0x404040, false);

        if (view == View.LIST && entries.isEmpty()) {
            graphics.drawString(font, text("filters.empty"), left, top + 36, 0x555555, false);
        }
        if (view == View.BROWSE && filteredCandidates.isEmpty()) {
            graphics.drawString(font, text("filters.no_matches"), left, top + 62, 0x555555, false);
        }
    }
}
