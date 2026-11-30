package com.ahmetakif.ambientcolony.registry;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry of core realistic foley and colony-event {@link SoundEvent}s for AmbientColony.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, AmbientColonyMod.MOD_ID);

    private static final Map<ResourceLocation, DeferredHolder<SoundEvent, SoundEvent>> REGISTERED_SOUNDS =
            new LinkedHashMap<>();

    // Civic & Scholarly (10)
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_PARCHMENT_RUSTLE = registerVariableRange("civic/parchment_rustle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_QUILL_WRITE = registerVariableRange("civic/quill_write");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_WOOD_CREAK = registerVariableRange("civic/wood_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_PAGE_TURN = registerVariableRange("civic/page_turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_SCHOOL_MURMUR = registerVariableRange("civic/school_murmur");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_GLASS_VIAL = registerVariableRange("civic/glass_vial");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_MORTAR_PESTLE = registerVariableRange("civic/mortar_pestle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_GRAVE_SHOVEL = registerVariableRange("civic/grave_shovel");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_IRON_GATE_CREAK = registerVariableRange("civic/iron_gate_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIVIC_MYSTICAL_CHIME = registerVariableRange("civic/mystical_chime");

    // Social & Culinary (8)
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_HEARTH_CRACKLE = registerVariableRange("social/hearth_crackle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_MUG_CLINK = registerVariableRange("social/mug_clink");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_TAVERN_MURMUR_SOFT = registerVariableRange("social/tavern_murmur_soft");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_TAVERN_MURMUR_LIVELY = registerVariableRange("social/tavern_murmur_lively");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_LUTE_STRUM_DISTANT = registerVariableRange("social/lute_strum_distant");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_DISHES_CLATTER = registerVariableRange("social/dishes_clatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_KITCHEN_CHOP = registerVariableRange("social/kitchen_chop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOCIAL_POT_SIMMER = registerVariableRange("social/pot_simmer");

    // Craft & Magic (16)
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_ANVIL_HIT_LIGHT = registerVariableRange("craft/anvil_hit_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_ANVIL_HIT_HEAVY = registerVariableRange("craft/anvil_hit_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_BELLOWS_PUFF = registerVariableRange("craft/bellows_puff");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_METAL_QUENCH = registerVariableRange("craft/metal_quench");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_GRINDSTONE = registerVariableRange("craft/grindstone");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_FURNACE_ROAR = registerVariableRange("craft/furnace_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_HAND_SAW = registerVariableRange("craft/hand_saw");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_LARGE_SAW = registerVariableRange("craft/large_saw");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_WOOD_HAMMER = registerVariableRange("craft/wood_hammer");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_CHISEL_STONE = registerVariableRange("craft/chisel_stone");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_CRUSHER_POUND = registerVariableRange("craft/crusher_pound");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_SIFTER_SHAKE = registerVariableRange("craft/sifter_shake");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_GEARS_TICK = registerVariableRange("craft/gears_tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_DYE_STIR = registerVariableRange("craft/dye_stir");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_POTION_BUBBLE = registerVariableRange("craft/potion_bubble");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAFT_ENCHANT_HUM = registerVariableRange("craft/enchant_hum");

    // Gathering, Logistics & Agriculture (13)
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_PICKAXE_ECHO = registerVariableRange("gathering/pickaxe_echo");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_MINECART_CREAK = registerVariableRange("gathering/minecart_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_WINCH_CHAIN = registerVariableRange("gathering/winch_chain");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_AXE_CHOP = registerVariableRange("gathering/axe_chop");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_FISHING_CAST = registerVariableRange("gathering/fishing_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_SCYTHE_CUT = registerVariableRange("gathering/scythe_cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_SHEARS_SNIP = registerVariableRange("gathering/shears_snip");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_WATERING_CAN = registerVariableRange("gathering/watering_can");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_HOE_TILL = registerVariableRange("gathering/hoe_till");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_BUCKET_METAL = registerVariableRange("gathering/bucket_metal");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_GRAIN_SCATTER = registerVariableRange("gathering/grain_scatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_BEEHIVE_SMOKER = registerVariableRange("gathering/beehive_smoker");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATHERING_CRATE_DRAG = registerVariableRange("gathering/crate_drag");

    // Military (6)
    public static final DeferredHolder<SoundEvent, SoundEvent> MILITARY_LEATHER_ARMOR = registerVariableRange("military/leather_armor");
    public static final DeferredHolder<SoundEvent, SoundEvent> MILITARY_CHAINMAIL_CLINK = registerVariableRange("military/chainmail_clink");
    public static final DeferredHolder<SoundEvent, SoundEvent> MILITARY_PLATE_ARMOR = registerVariableRange("military/plate_armor");
    public static final DeferredHolder<SoundEvent, SoundEvent> MILITARY_SWORD_WOOD_CLASH = registerVariableRange("military/sword_wood_clash");
    public static final DeferredHolder<SoundEvent, SoundEvent> MILITARY_SWORD_STEEL_CLASH = registerVariableRange("military/sword_steel_clash");
    public static final DeferredHolder<SoundEvent, SoundEvent> MILITARY_BOW_RELEASE = registerVariableRange("military/bow_release");

    // Colony Events (2)
    public static final DeferredHolder<SoundEvent, SoundEvent> EVENT_COLONY_BELL = registerVariableRange("event/colony_bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVENT_RAID_HORN = registerVariableRange("event/raid_horn");

    // Seamless Ambient Beds (8)
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_TAVERN_CHATTER_BED = registerVariableRange("bed/tavern_chatter_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_STUDY_MURMUR_BED = registerVariableRange("bed/study_murmur_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_FORGE_ROAR_BED = registerVariableRange("bed/forge_roar_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_HEARTH_LOOP_BED = registerVariableRange("bed/hearth_loop_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_CAULDRON_SIMMER_BED = registerVariableRange("bed/cauldron_simmer_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_BEES_BUZZ_BED = registerVariableRange("bed/bees_buzz_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_ARCANE_HUM_BED = registerVariableRange("bed/arcane_hum_bed");
    public static final DeferredHolder<SoundEvent, SoundEvent> BED_TOWN_BUSTLE_BED = registerVariableRange("bed/town_bustle_bed");

    private ModSounds() {
    }

    /**
     * Registers a variable-range {@link SoundEvent} under the {@code ambientcolony} namespace.
     */
    public static DeferredHolder<SoundEvent, SoundEvent> registerVariableRange(String path) {
        Objects.requireNonNull(path, "path must not be null");
        String trimmed = path.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Sound path must not be blank");
        }

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AmbientColonyMod.MOD_ID, trimmed);
        DeferredHolder<SoundEvent, SoundEvent> existing = REGISTERED_SOUNDS.get(id);
        if (existing != null) {
            return existing;
        }

        DeferredHolder<SoundEvent, SoundEvent> holder = SOUND_EVENTS.register(
                trimmed,
                () -> SoundEvent.createVariableRangeEvent(id)
        );
        REGISTERED_SOUNDS.put(id, holder);
        return holder;
    }

    /**
     * Looks up a registered {@link DeferredHolder} by its {@link ResourceLocation}.
     */
    public static Optional<DeferredHolder<SoundEvent, SoundEvent>> getRegisteredHolder(ResourceLocation id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(REGISTERED_SOUNDS.get(id));
    }

    /**
     * Resolves a {@link SoundEvent} from our tracked holders or {@link BuiltInRegistries#SOUND_EVENT}.
     */
    public static Optional<SoundEvent> getSoundEvent(ResourceLocation id) {
        if (id == null) {
            return Optional.empty();
        }
        DeferredHolder<SoundEvent, SoundEvent> holder = REGISTERED_SOUNDS.get(id);
        if (holder != null && holder.isBound()) {
            return Optional.of(holder.get());
        }
        return BuiltInRegistries.SOUND_EVENT.getOptional(id);
    }

    /**
     * Returns an unmodifiable view of all sound event holders registered through {@link ModSounds}.
     */
    public static Collection<DeferredHolder<SoundEvent, SoundEvent>> getAllRegisteredSounds() {
        return Collections.unmodifiableCollection(REGISTERED_SOUNDS.values());
    }

    /**
     * Registers the {@link #SOUND_EVENTS} {@link DeferredRegister} onto the mod event bus.
     */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
