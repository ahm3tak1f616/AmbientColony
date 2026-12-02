package com.ahmetakif.ambientcolony.registry;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class ModSoundIds {
    public static final String MOD_ID = "ambientcolony";

    private static final List<ResourceLocation> ALL_LIST = new ArrayList<>(64);
    private static final Set<ResourceLocation> ALL_SET = new LinkedHashSet<>(64);

    // Civic & Scholarly (10)
    public static final ResourceLocation CIVIC_PARCHMENT_RUSTLE = register("civic/parchment_rustle");
    public static final ResourceLocation CIVIC_QUILL_WRITE = register("civic/quill_write");
    public static final ResourceLocation CIVIC_WOOD_CREAK = register("civic/wood_creak");
    public static final ResourceLocation CIVIC_PAGE_TURN = register("civic/page_turn");
    public static final ResourceLocation CIVIC_SCHOOL_MURMUR = register("civic/school_murmur");
    public static final ResourceLocation CIVIC_GLASS_VIAL = register("civic/glass_vial");
    public static final ResourceLocation CIVIC_MORTAR_PESTLE = register("civic/mortar_pestle");
    public static final ResourceLocation CIVIC_GRAVE_SHOVEL = register("civic/grave_shovel");
    public static final ResourceLocation CIVIC_IRON_GATE_CREAK = register("civic/iron_gate_creak");
    public static final ResourceLocation CIVIC_MYSTICAL_CHIME = register("civic/mystical_chime");

    // Social & Culinary (8)
    public static final ResourceLocation SOCIAL_HEARTH_CRACKLE = register("social/hearth_crackle");
    public static final ResourceLocation SOCIAL_MUG_CLINK = register("social/mug_clink");
    public static final ResourceLocation SOCIAL_TAVERN_MURMUR_SOFT = register("social/tavern_murmur_soft");
    public static final ResourceLocation SOCIAL_TAVERN_MURMUR_LIVELY = register("social/tavern_murmur_lively");
    public static final ResourceLocation SOCIAL_LUTE_STRUM_DISTANT = register("social/lute_strum_distant");
    public static final ResourceLocation SOCIAL_DISHES_CLATTER = register("social/dishes_clatter");
    public static final ResourceLocation SOCIAL_KITCHEN_CHOP = register("social/kitchen_chop");
    public static final ResourceLocation SOCIAL_POT_SIMMER = register("social/pot_simmer");

    // Craft & Magic (16)
    public static final ResourceLocation CRAFT_ANVIL_HIT_LIGHT = register("craft/anvil_hit_light");
    public static final ResourceLocation CRAFT_ANVIL_HIT_HEAVY = register("craft/anvil_hit_heavy");
    public static final ResourceLocation CRAFT_BELLOWS_PUFF = register("craft/bellows_puff");
    public static final ResourceLocation CRAFT_METAL_QUENCH = register("craft/metal_quench");
    public static final ResourceLocation CRAFT_GRINDSTONE = register("craft/grindstone");
    public static final ResourceLocation CRAFT_FURNACE_ROAR = register("craft/furnace_roar");
    public static final ResourceLocation CRAFT_HAND_SAW = register("craft/hand_saw");
    public static final ResourceLocation CRAFT_LARGE_SAW = register("craft/large_saw");
    public static final ResourceLocation CRAFT_WOOD_HAMMER = register("craft/wood_hammer");
    public static final ResourceLocation CRAFT_CHISEL_STONE = register("craft/chisel_stone");
    public static final ResourceLocation CRAFT_CRUSHER_POUND = register("craft/crusher_pound");
    public static final ResourceLocation CRAFT_SIFTER_SHAKE = register("craft/sifter_shake");
    public static final ResourceLocation CRAFT_GEARS_TICK = register("craft/gears_tick");
    public static final ResourceLocation CRAFT_DYE_STIR = register("craft/dye_stir");
    public static final ResourceLocation CRAFT_POTION_BUBBLE = register("craft/potion_bubble");
    public static final ResourceLocation CRAFT_ENCHANT_HUM = register("craft/enchant_hum");

    // Gathering, Logistics & Agriculture (13)
    public static final ResourceLocation GATHERING_PICKAXE_ECHO = register("gathering/pickaxe_echo");
    public static final ResourceLocation GATHERING_MINECART_CREAK = register("gathering/minecart_creak");
    public static final ResourceLocation GATHERING_WINCH_CHAIN = register("gathering/winch_chain");
    public static final ResourceLocation GATHERING_AXE_CHOP = register("gathering/axe_chop");
    public static final ResourceLocation GATHERING_FISHING_CAST = register("gathering/fishing_cast");
    public static final ResourceLocation GATHERING_SCYTHE_CUT = register("gathering/scythe_cut");
    public static final ResourceLocation GATHERING_SHEARS_SNIP = register("gathering/shears_snip");
    public static final ResourceLocation GATHERING_WATERING_CAN = register("gathering/watering_can");
    public static final ResourceLocation GATHERING_HOE_TILL = register("gathering/hoe_till");
    public static final ResourceLocation GATHERING_BUCKET_METAL = register("gathering/bucket_metal");
    public static final ResourceLocation GATHERING_GRAIN_SCATTER = register("gathering/grain_scatter");
    public static final ResourceLocation GATHERING_BEEHIVE_SMOKER = register("gathering/beehive_smoker");
    public static final ResourceLocation GATHERING_CRATE_DRAG = register("gathering/crate_drag");

    // Military (6)
    public static final ResourceLocation MILITARY_LEATHER_ARMOR = register("military/leather_armor");
    public static final ResourceLocation MILITARY_CHAINMAIL_CLINK = register("military/chainmail_clink");
    public static final ResourceLocation MILITARY_PLATE_ARMOR = register("military/plate_armor");
    public static final ResourceLocation MILITARY_SWORD_WOOD_CLASH = register("military/sword_wood_clash");
    public static final ResourceLocation MILITARY_SWORD_STEEL_CLASH = register("military/sword_steel_clash");
    public static final ResourceLocation MILITARY_BOW_RELEASE = register("military/bow_release");

    // Colony Events (2)
    public static final ResourceLocation EVENT_COLONY_BELL = register("event/colony_bell");
    public static final ResourceLocation EVENT_RAID_HORN = register("event/raid_horn");

    // Seamless Ambient Beds (8)
    public static final ResourceLocation BED_TAVERN_CHATTER_BED = register("bed/tavern_chatter_bed");
    public static final ResourceLocation BED_STUDY_MURMUR_BED = register("bed/study_murmur_bed");
    public static final ResourceLocation BED_FORGE_ROAR_BED = register("bed/forge_roar_bed");
    public static final ResourceLocation BED_HEARTH_LOOP_BED = register("bed/hearth_loop_bed");
    public static final ResourceLocation BED_CAULDRON_SIMMER_BED = register("bed/cauldron_simmer_bed");
    public static final ResourceLocation BED_BEES_BUZZ_BED = register("bed/bees_buzz_bed");
    public static final ResourceLocation BED_ARCANE_HUM_BED = register("bed/arcane_hum_bed");
    public static final ResourceLocation BED_TOWN_BUSTLE_BED = register("bed/town_bustle_bed");

    private static final List<ResourceLocation> ALL_IDS = Collections.unmodifiableList(ALL_LIST);

    private ModSoundIds() {
    }

    private static ResourceLocation register(String path) {
        ResourceLocation id = Objects.requireNonNull(ResourceLocation.tryBuild(MOD_ID, path), () -> "Invalid sound path: " + path);
        if (ALL_SET.add(id)) {
            ALL_LIST.add(id);
        }
        return id;
    }

    public static List<ResourceLocation> allIds() {
        return ALL_IDS;
    }

    public static boolean contains(ResourceLocation id) {
        return id != null && ALL_SET.contains(id);
    }
}
