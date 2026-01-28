package me.samlara.gui;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class GiveGuiEventData {
    public static final String KEY_TYPE = "Type";
    public static final String KEY_ITEM_ID = "ItemId";
    public static final String KEY_PLAYER_ID = "PlayerId";
    public static final String KEY_SEARCH_QUERY = "@SearchQuery";
    public static final String KEY_QUANTITY = "@Quantity";
    public static final String KEY_MOD_FILTER = "@ModFilter";
    public static final String KEY_CATEGORY_FILTER = "@CategoryFilter";
    public static final String KEY_SORT_MODE = "@SortMode";
    public static final String KEY_CRAFTABLE_FILTER = "@CraftableFilter";
    public static final String KEY_SHOW_HIDDEN_ITEMS = "@ShowHiddenItems";

    public static final BuilderCodec<GiveGuiEventData> CODEC = BuilderCodec
            .builder(GiveGuiEventData.class, GiveGuiEventData::new)
            .append(new KeyedCodec<>(KEY_TYPE, Codec.STRING), (d, v) -> d.type = v, d -> d.type).add()
            .append(new KeyedCodec<>(KEY_ITEM_ID, Codec.STRING), (d, v) -> d.itemId = v, d -> d.itemId).add()
            .append(new KeyedCodec<>(KEY_PLAYER_ID, Codec.STRING), (d, v) -> d.playerId = v, d -> d.playerId).add()
            .append(new KeyedCodec<>(KEY_SEARCH_QUERY, Codec.STRING), (d, v) -> d.searchQuery = v, d -> d.searchQuery).add()
            .append(new KeyedCodec<>(KEY_QUANTITY, Codec.INTEGER), (d, v) -> d.quantity = v, d -> d.quantity).add()
            .append(new KeyedCodec<>(KEY_MOD_FILTER, Codec.STRING), (d, v) -> d.modFilter = v, d -> d.modFilter).add()
            .append(new KeyedCodec<>(KEY_CATEGORY_FILTER, Codec.STRING), (d, v) -> d.categoryFilter = v, d -> d.categoryFilter).add()
            .append(new KeyedCodec<>(KEY_SORT_MODE, Codec.STRING), (d, v) -> d.sortMode = v, d -> d.sortMode).add()
            .append(new KeyedCodec<>(KEY_CRAFTABLE_FILTER, Codec.STRING), (d, v) -> d.craftableFilter = v, d -> d.craftableFilter).add()
            .append(new KeyedCodec<>(KEY_SHOW_HIDDEN_ITEMS, Codec.BOOLEAN), (d, v) -> d.showHiddenItems = v, d -> d.showHiddenItems).add()
            .build();

    public String type;
    public String itemId;
    public String playerId;
    public String searchQuery;
    public Integer quantity;
    public String modFilter;
    public String categoryFilter;
    public String sortMode;
    public String craftableFilter;
    public Boolean showHiddenItems;
}
