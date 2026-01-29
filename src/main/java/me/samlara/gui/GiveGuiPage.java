package me.samlara.gui;

import com.hypixel.hytale.assetstore.AssetPack;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.AssetModule;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemCategory;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemWeapon;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.StaticModifier;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.*;
import java.util.function.Function;

public class GiveGuiPage extends InteractiveCustomUIPage<GiveGuiEventData> {
    private static final String PAGE_LAYOUT = "Pages/GiveGuiPage.ui";
    private static final String ELEMENT_LAYOUT = "Pages/GiveGuiElement.ui";
    private static final String PLAYER_ELEMENT_LAYOUT = "Pages/GiveGuiPlayerElement.ui";
    private static final String ROW_LAYOUT = "Pages/GiveGuiRow.ui";
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final String DEFAULT_SORT_MODE = "Category";
    private static final int DEFAULT_GRID_COLUMNS = 5;
    private static final int DEFAULT_GRID_ROWS = 5;

    private static final Function<PlayerRef, Comparator<Item>> NAME_COMPARATOR =
            player -> Comparator.comparing(item -> getLocalizedItemName(player, item), String.CASE_INSENSITIVE_ORDER);
    private static final Function<PlayerRef, Comparator<Item>> CATEGORY_COMPARATOR =
            player -> Comparator.comparing(GiveGuiPage::getCategoryKey)
                    .thenComparing(NAME_COMPARATOR.apply(player));
    private static final Function<PlayerRef, Comparator<Item>> WEAPON_DAMAGE_COMPARATOR =
            player -> Comparator.comparingInt(GiveGuiPage::getWeaponDamageScore).reversed()
                    .thenComparing(CATEGORY_COMPARATOR.apply(player));
    private static final Function<PlayerRef, Comparator<Item>> QUALITY_COMPARATOR =
            player -> Comparator.comparingInt(GiveGuiPage::getQualityValue).reversed()
                    .thenComparing(NAME_COMPARATOR.apply(player));
    private static final Map<String, Function<PlayerRef, Comparator<Item>>> COMPARATORS = new LinkedHashMap<>();

    static {
        COMPARATORS.put("Category", CATEGORY_COMPARATOR);
        COMPARATORS.put("Name (A-Z)", NAME_COMPARATOR);
        COMPARATORS.put("Name (Z-A)", player -> NAME_COMPARATOR.apply(player).reversed());
        COMPARATORS.put("Weapon Damage", WEAPON_DAMAGE_COMPARATOR);
        COMPARATORS.put("Quality", QUALITY_COMPARATOR);
    }

    private final PlayerRef owningPlayerRef;
    private final int itemListRows = DEFAULT_GRID_ROWS;
    private final int itemListColumns = DEFAULT_GRID_COLUMNS;
    private String searchInput = "";
    private String searchQuery = "";
    private List<String> searchTerms = Collections.emptyList();
    private int page = 0;
    private String selectedItemId;
    private String selectedPlayerId;
    private String selectedPlayerName;
    private int quantity = 1;
    private String modFilter = "";
    private String categoryFilter = "";
    private String sortMode = DEFAULT_SORT_MODE;
    private boolean showHiddenItems = false;

    public GiveGuiPage(@NonNullDecl PlayerRef playerRef) {
        super(playerRef, CustomPageLifetime.CanDismiss, GiveGuiEventData.CODEC);
        this.owningPlayerRef = playerRef;
    }

    private static String getLocalizedItemName(PlayerRef playerRef, Item item) {
        String key = item.getTranslationKey();
        if (key.isBlank()) {
            return item.getId();
        }
        String lang = playerRef == null ? I18nModule.DEFAULT_LANGUAGE : playerRef.getLanguage();
        String localized = I18nModule.get().getMessage(lang, key);
        return localized == null ? key : localized;
    }

    private static String getCategoryKey(Item item) {
        String[] categories = item.getCategories();
        if (categories == null || categories.length == 0) {
            return "!";
        }
        return categories[0] == null ? "!" : categories[0];
    }

    private static int getQualityValue(Item item) {
        int index = item.getQualityIndex();
        ItemQuality quality = ItemQuality.getAssetMap().getAsset(index);
        if (quality == null) {
            quality = ItemQuality.DEFAULT_ITEM_QUALITY;
        }
        return quality.getQualityValue();
    }

    private static int getWeaponDamageScore(Item item) {
        ItemWeapon weapon = item.getWeapon();
        if (weapon == null) {
            return 0;
        }
        Int2ObjectMap<StaticModifier[]> modifiers = weapon.getStatModifiers();
        if (modifiers == null || modifiers.isEmpty()) {
            return 0;
        }
        int best = 0;
        for (StaticModifier[] values : modifiers.values()) {
            if (values == null) {
                continue;
            }
            for (StaticModifier modifier : values) {
                if (modifier == null) {
                    continue;
                }
                best = Math.max(best, Math.round(modifier.getAmount()));
            }
        }
        return best;
    }

    private static ItemQuality getItemQuality(Item item) {
        int index = item.getQualityIndex();
        return ItemQuality.getAssetMap().getAsset(index);
    }

    @Override
    @SuppressWarnings("unused")
    public void build(@NonNullDecl Ref<EntityStore> ref,
                      @NonNullDecl UICommandBuilder ui,
                      @NonNullDecl UIEventBuilder events,
                      @NonNullDecl Store<EntityStore> store) {
        logUiResourceStatus();
        ui.append(PAGE_LAYOUT);

        addEventBindings(events);
        setFilterEntries(ui);
        setInputValues(ui);

        buildPlayerList(ui, events);
        buildItemList(ui, events);
    }

    @Override
    public void handleDataEvent(@NonNullDecl Ref<EntityStore> ref,
                                @NonNullDecl Store<EntityStore> store,
                                @NonNullDecl GiveGuiEventData eventData) {
        boolean needsRefresh = false;
        if (eventData.searchQuery != null) {
            searchInput = eventData.searchQuery;
            searchQuery = sanitizeQuery(searchInput);
            searchTerms = buildSearchTerms(stripSearchPrefix(searchQuery));
            page = 0;
            needsRefresh = true;
        }
        if (eventData.categoryFilter != null) {
            categoryFilter = eventData.categoryFilter;
            page = 0;
            needsRefresh = true;
        }
        if (eventData.modFilter != null) {
            modFilter = eventData.modFilter;
            page = 0;
            needsRefresh = true;
        }
        if (eventData.sortMode != null) {
            sortMode = eventData.sortMode;
            page = 0;
            needsRefresh = true;
        }
        if (eventData.showHiddenItems != null) {
            showHiddenItems = eventData.showHiddenItems;
            page = 0;
            needsRefresh = true;
        }
        if (eventData.quantity != null) {
            quantity = clampQuantity(eventData.quantity);
            needsRefresh = true;
        }
        if (needsRefresh) {
            refreshUI(store);
            return;
        }

        if (eventData.type == null) {
            return;
        }

        switch (eventData.type) {
            case "Select" -> {
                if (eventData.itemId != null) {
                    selectedItemId = eventData.itemId;
                    refreshUI(store);
                }
            }
            case "SelectPlayer" -> {
                if (eventData.playerId != null) {
                    selectedPlayerId = eventData.playerId;
                    selectedPlayerName = resolvePlayerName(selectedPlayerId);
                    refreshUI(store);
                }
            }
            case "PrevPage" -> {
                if (page > 0) {
                    page--;
                    refreshUI(store);
                }
            }
            case "NextPage" -> {
                int totalPages = getTotalPages();
                if (page + 1 < totalPages) {
                    page++;
                    refreshUI(store);
                }
            }
            case "Confirm" -> giveItem(ref, store);
            case "ResetFilters" -> {
                resetFilters();
                refreshUI(store);
            }
            case "Close" -> close();
            default -> {
                // Ignore unknown events.
            }
        }
    }

    private void giveItem(Ref<EntityStore> ref, Store<EntityStore> store) {
        Player sender = store.getComponent(ref, Player.getComponentType());
        if (sender == null) {
            return;
        }

        if (selectedItemId == null || selectedItemId.isBlank()) {
            sender.sendMessage(Message.raw("Select an item first."));
            return;
        }

        Item item = Item.getAssetMap().getAsset(selectedItemId);
        if (item == null) {
            sender.sendMessage(Message.raw("Item not found: " + selectedItemId));
            return;
        }

        ItemStack stack = new ItemStack(selectedItemId, quantity);
        Ref<EntityStore> targetRef = resolveTargetRef(ref);
        Player targetPlayer = store.getComponent(targetRef, Player.getComponentType());
        if (targetPlayer == null) {
            sender.sendMessage(Message.raw("Target player is offline."));
            return;
        }
        ItemContainer container = targetPlayer.getInventory().getCombinedBackpackStorageHotbar();
        ItemStackTransaction transaction = container.addItemStack(stack);
        if (transaction.succeeded()) {
            sender.sendMessage(Message.raw("Added " + quantity + " x " + selectedItemId + " to " + targetPlayer.getDisplayName() + "."));
        } else {
            sender.sendMessage(Message.raw("Inventory is full."));
        }
    }

    private void refreshUI(Store<EntityStore> store) {
        UICommandBuilder ui = new UICommandBuilder();
        UIEventBuilder events = new UIEventBuilder();

        addEventBindings(events);
        setFilterEntries(ui);
        setInputValues(ui);
        buildPlayerList(ui, events);
        buildItemList(ui, events);
        sendUpdate(ui, events, false);
    }

    private void logUiResourceStatus() {
        ClassLoader loader = GiveGuiPage.class.getClassLoader();
        String pageResource = "Common/UI/Custom/Pages/GiveGuiPage.ui";
        String elementResource = "Common/UI/Custom/Pages/GiveGuiElement.ui";
        String rowResource = "Common/UI/Custom/Pages/GiveGuiRow.ui";
        boolean pageFound = loader.getResource(pageResource) != null;
        boolean elementFound = loader.getResource(elementResource) != null;
        boolean rowFound = loader.getResource(rowResource) != null;
        LOGGER.at(java.util.logging.Level.INFO).log(
                "GiveGui UI append: page=%s element=%s row=%s pageResourceFound=%s elementResourceFound=%s rowResourceFound=%s",
                PAGE_LAYOUT, ELEMENT_LAYOUT, ROW_LAYOUT, pageFound, elementFound, rowFound);
    }

    private void addEventBindings(UIEventBuilder events) {
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#SearchInput",
                EventData.of(GiveGuiEventData.KEY_SEARCH_QUERY, "#SearchInput.Value"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ModFilter",
                EventData.of(GiveGuiEventData.KEY_MOD_FILTER, "#ModFilter.Value"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#CategoryFilter",
                EventData.of(GiveGuiEventData.KEY_CATEGORY_FILTER, "#CategoryFilter.Value"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#SortMode",
                EventData.of(GiveGuiEventData.KEY_SORT_MODE, "#SortMode.Value"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#QuantityInput",
                EventData.of(GiveGuiEventData.KEY_QUANTITY, "#QuantityInput.Value"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.ValueChanged,
                "#ShowHiddenItems #CheckBox",
                EventData.of(GiveGuiEventData.KEY_SHOW_HIDDEN_ITEMS, "#ShowHiddenItems #CheckBox.Value"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#PrevPageButton",
                new EventData().append(GiveGuiEventData.KEY_TYPE, "PrevPage"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#NextPageButton",
                new EventData().append(GiveGuiEventData.KEY_TYPE, "NextPage"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#ResetFiltersButton",
                new EventData().append(GiveGuiEventData.KEY_TYPE, "ResetFilters"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#ConfirmButton",
                new EventData().append(GiveGuiEventData.KEY_TYPE, "Confirm"),
                false
        );
        events.addEventBinding(
                CustomUIEventBindingType.Activating,
                "#CloseButton",
                new EventData().append(GiveGuiEventData.KEY_TYPE, "Close"),
                false
        );
    }

    private void setInputValues(UICommandBuilder ui) {
        ensureSelectedItem();
        ui.set("#SearchInput.Value", searchInput);
        ui.set("#QuantityInput.Value", quantity);
        ui.set("#SelectedPlayer.TextSpans", buildSelectedPlayer());
        ui.set("#SelectedName.TextSpans", buildSelectedName());
        ui.set("#SelectedId.TextSpans", buildSelectedId());
        ui.set("#ModFilter.Value", modFilter);
        ui.set("#CategoryFilter.Value", categoryFilter);
        ui.set("#SortMode.Value", sortMode);
        ui.set("#ShowHiddenItems #CheckBox.Value", showHiddenItems);
        ui.set("#SelectedIcon.ItemId", selectedItemId == null ? "" : selectedItemId);
    }

    private void setFilterEntries(UICommandBuilder ui) {
        ui.set("#ModFilter.Entries", buildModEntries());
        ui.set("#CategoryFilter.Entries", buildCategoryEntries());
        ui.set("#SortMode.Entries", buildSortEntries());
    }

    private List<DropdownEntryInfo> buildModEntries() {
        List<DropdownEntryInfo> entries = new ArrayList<>();
        entries.add(new DropdownEntryInfo(
                LocalizableString.fromString("All Mods"),
                ""
        ));
        for (AssetPack pack : AssetModule.get().getAssetPacks()) {
            Set<String> keys = Item.getAssetMap().getKeysForPack(pack.getName());
            if (keys == null || keys.isEmpty()) {
                continue;
            }
            String name = pack.getManifest() == null ? pack.getName() : pack.getManifest().getName();
            entries.add(new DropdownEntryInfo(
                    LocalizableString.fromString(name),
                    pack.getName()
            ));
        }
        return entries;
    }

    private List<DropdownEntryInfo> buildCategoryEntries() {
        List<DropdownEntryInfo> entries = new ArrayList<>();
        entries.add(new DropdownEntryInfo(
                LocalizableString.fromString("All Categories"),
                ""
        ));
        for (ItemCategory category : ItemCategory.getAssetMap().getAssetMap().values()) {
            String label = category.getName() == null ? category.getId() : category.getName();
            entries.add(new DropdownEntryInfo(
                    LocalizableString.fromString(label),
                    category.getId()
            ));
        }
        return entries;
    }

    private List<DropdownEntryInfo> buildSortEntries() {
        List<DropdownEntryInfo> entries = new ArrayList<>();
        for (String mode : COMPARATORS.keySet()) {
            entries.add(new DropdownEntryInfo(
                    LocalizableString.fromString(mode),
                    mode
            ));
        }
        return entries;
    }

    private void buildPlayerList(UICommandBuilder ui, UIEventBuilder events) {
        ui.clear("#PlayerList");
        PlayerDirectory.ensurePresent(owningPlayerRef);
        List<PlayerDirectory.PlayerEntry> players = PlayerDirectory.snapshot();
        int uiIndex = 0;
        for (PlayerDirectory.PlayerEntry player : players) {
            ui.append("#PlayerList", PLAYER_ELEMENT_LAYOUT);
            String elementId = "#PlayerList[" + uiIndex + "]";
            ui.set(elementId + " #PlayerName.TextSpans", Message.raw(player.name));
            events.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    elementId,
                    new EventData()
                            .append(GiveGuiEventData.KEY_TYPE, "SelectPlayer")
                            .append(GiveGuiEventData.KEY_PLAYER_ID, player.id),
                    false
            );
            uiIndex++;
        }
    }

    private void buildItemList(UICommandBuilder ui, UIEventBuilder events) {
        List<Item> items = getFilteredItems();
        int pageSize = Math.max(1, itemListRows * itemListColumns);
        int totalPages = Math.max(1, (items.size() + pageSize - 1) / pageSize);
        if (page >= totalPages) {
            page = 0;
        } else if (page < 0) {
            page = Math.max(0, totalPages - 1);
        }
        ui.set("#PaginationInfo.Text", buildPaginationLabel(totalPages));
        int start = page * pageSize;
        int end = Math.min(items.size(), start + pageSize);

        ui.clear("#ElementList");

        int rowIndex = -1;
        int colIndex = 0;
        for (int i = start; i < end; i++) {
            Item item = items.get(i);
            String itemId = item.getId();

            if (colIndex == 0) {
                ui.append("#ElementList", ROW_LAYOUT);
                rowIndex++;
            }
            String rowId = "#ElementList[" + rowIndex + "]";
            ui.append(rowId, ELEMENT_LAYOUT);
            String elementId = rowId + "[" + colIndex + "]";

            ui.set(elementId + " #Name.TextSpans", buildItemName(itemId, item));
            ui.set(elementId + " #Id.TextSpans", Message.raw(itemId));
            ui.set(elementId + " #Icon.ItemId", itemId);

            events.addEventBinding(
                    CustomUIEventBindingType.Activating,
                    elementId,
                    new EventData()
                            .append(GiveGuiEventData.KEY_TYPE, "Select")
                            .append(GiveGuiEventData.KEY_ITEM_ID, itemId),
                    false
            );
            colIndex++;
            if (colIndex >= itemListColumns) {
                colIndex = 0;
            }
        }
    }

    private List<Item> getFilteredItems() {
        List<Item> items = new ArrayList<>(Item.getAssetMap().getAssetMap().values());
        Set<String> modItemIds = modFilter == null || modFilter.isBlank()
                ? null
                : Item.getAssetMap().getKeysForPack(modFilter);
        items.removeIf(item -> shouldFilterOut(item, modItemIds));
        Comparator<Item> comparator = COMPARATORS
                .getOrDefault(sortMode, CATEGORY_COMPARATOR)
                .apply(owningPlayerRef);
        items.sort(comparator);
        if (selectedItemId == null && !items.isEmpty()) {
            selectedItemId = items.getFirst().getId();
        }
        return items;
    }

    private void ensureSelectedItem() {
        if (selectedItemId != null) {
            return;
        }
        List<Item> items = getFilteredItems();
        if (!items.isEmpty()) {
            selectedItemId = items.getFirst().getId();
        }
    }

    private boolean shouldFilterOut(Item item, Set<String> modItemIds) {
        if ("Unknown".equals(item.getId())) {
            return true;
        }

        ItemQuality quality = getItemQuality(item);
        if (quality != null) {
            boolean hidden = quality.isHiddenFromSearch();
            boolean developer = "Developer".equals(quality.getId());
            if ((hidden || developer) && !showHiddenItems) {
                return true;
            }
        }

        if (categoryFilter != null && !categoryFilter.isEmpty()) {
            String[] categories = item.getCategories();
            if (categories == null) {
                return true;
            }
            boolean match = false;
            for (String category : categories) {
                if (category != null && category.startsWith(categoryFilter)) {
                    match = true;
                    break;
                }
            }
            if (!match) {
                return true;
            }
        }

        if (modItemIds != null && !modItemIds.contains(item.getId())) {
            return true;
        }

        return !matchesQuery(item);
    }

    private boolean matchesQuery(Item item) {
        if (searchQuery == null || searchQuery.isEmpty()) {
            return true;
        }
        String query = searchQuery;
        if (query.startsWith("#")) {
            String token = stripSearchPrefix(query);
            return matchesResourceType(item, token);
        }

        String localizedName = getLocalizedItemName(owningPlayerRef, item);
        String normalizedId = normalizeSearchText(item.getId());
        if (containsAllTerms(normalizedId, searchTerms)) {
            return true;
        }
        if (containsAllTerms(normalizeSearchText(localizedName), searchTerms)) {
            return true;
        }

        String translationKey = item.getTranslationKey();
        if (containsAllTerms(normalizeSearchText(translationKey), searchTerms)) {
            return true;
        }

        String descKey = item.getDescriptionTranslationKey();
        return containsAllTerms(normalizeSearchText(descKey), searchTerms);
    }

    private Message buildItemName(String itemId, Item item) {
        String translationKey = item.getTranslationKey();
        if (translationKey.isBlank()) {
            return Message.raw(itemId);
        }
        return Message.translation(translationKey);
    }

    private Message buildSelectedName() {
        if (selectedItemId == null || selectedItemId.isBlank()) {
            return Message.raw("No item selected");
        }
        Item item = Item.getAssetMap().getAsset(selectedItemId);
        if (item == null) {
            return Message.raw(selectedItemId);
        }
        String translationKey = item.getTranslationKey();
        if (translationKey.isBlank()) {
            return Message.raw(selectedItemId);
        }
        return Message.translation(translationKey);
    }

    private Message buildSelectedPlayer() {
        if (selectedPlayerName == null || selectedPlayerName.isBlank()) {
            return Message.raw("Self");
        }
        return Message.raw(selectedPlayerName);
    }

    private Message buildSelectedId() {
        if (selectedItemId == null || selectedItemId.isBlank()) {
            return Message.raw("");
        }
        return Message.raw(selectedItemId);
    }

    private String buildPaginationLabel(int totalPages) {
        int displayPage = totalPages == 0 ? 0 : page + 1;
        return displayPage + " / " + Math.max(1, totalPages);
    }

    private int getTotalPages() {
        int count = getFilteredItems().size();
        int pageSize = Math.max(1, itemListRows * itemListColumns);
        return Math.max(1, (count + pageSize - 1) / pageSize);
    }

    private int clampQuantity(int value) {
        return Math.min(Math.max(value, 1), 999);
    }

    private Ref<EntityStore> resolveTargetRef(Ref<EntityStore> ref) {
        if (selectedPlayerId == null || selectedPlayerId.isBlank()) {
            return ref;
        }
        PlayerRef targetPlayerRef = findPlayerRefById(selectedPlayerId);
        if (targetPlayerRef == null || !targetPlayerRef.isValid()) {
            return ref;
        }
        return targetPlayerRef.getReference();
    }

    private String resolvePlayerName(String id) {
        PlayerDirectory.PlayerEntry player = PlayerDirectory.getById(id);
        if (player == null) {
            return "Unknown";
        }
        return player.name;
    }

    private PlayerRef findPlayerRefById(String id) {
        PlayerDirectory.PlayerEntry player = PlayerDirectory.getById(id);
        return player == null ? null : player.playerRef;
    }

    private void resetFilters() {
        searchInput = "";
        searchQuery = "";
        searchTerms = Collections.emptyList();
        modFilter = "";
        categoryFilter = "";
        sortMode = DEFAULT_SORT_MODE;
        showHiddenItems = false;
        page = 0;
    }

    private boolean matchesResourceType(Item item, String token) {
        if (token == null || token.isBlank()) {
            return true;
        }
        if (item.getResourceTypes() == null) {
            return false;
        }
        String needle = token.toLowerCase(Locale.ROOT);
        for (com.hypixel.hytale.protocol.ItemResourceType type : item.getResourceTypes()) {
            if (type == null || type.id == null) {
                continue;
            }
            if (type.id.toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String sanitizeQuery(String query) {
        if (query == null) {
            return "";
        }
        return query.trim().toLowerCase(Locale.ROOT);
    }

    private String stripSearchPrefix(String query) {
        if (query == null) {
            return "";
        }
        return query.startsWith("#") ? query.substring(1) : query;
    }

    private String normalizeSearchText(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }
        StringBuilder normalized = new StringBuilder(trimmed.length());
        boolean lastWasSpace = false;
        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
            if (Character.isLetterOrDigit(ch)) {
                normalized.append(ch);
                lastWasSpace = false;
            } else if (!lastWasSpace) {
                normalized.append(' ');
                lastWasSpace = true;
            }
        }
        if (!normalized.isEmpty() && normalized.charAt(normalized.length() - 1) == ' ') {
            normalized.deleteCharAt(normalized.length() - 1);
        }
        return normalized.toString();
    }

    private List<String> buildSearchTerms(String query) {
        String normalized = normalizeSearchText(query);
        if (normalized.isBlank()) {
            return Collections.emptyList();
        }
        String[] parts = normalized.split("\\s+");
        List<String> terms = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (!part.isBlank()) {
                terms.add(part);
            }
        }
        return terms;
    }

    private boolean containsAllTerms(String candidate, List<String> terms) {
        if (terms.isEmpty()) {
            return true;
        }
        for (String term : terms) {
            if (!candidate.contains(term)) {
                return false;
            }
        }
        return true;
    }

}
