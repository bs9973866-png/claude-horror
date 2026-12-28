package com.claudehorror;

import com.claudehorror.director.Commands_;
import com.claudehorror.director.Director;
import com.claudehorror.entity.DoppelgangerEntity;
import com.claudehorror.item.FlashlightItem;
import com.claudehorror.item.NoteItem;
import com.claudehorror.item.SealItem;
import com.claudehorror.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

@Mod(HorrorMod.ID)
public class HorrorMod {
    public static final String ID = "claudehorror";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

    public static final RegistryObject<EntityType<DoppelgangerEntity>> DOPPELGANGER = ENTITIES.register("doppelganger",
            () -> EntityType.Builder.of(DoppelgangerEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("doppelganger"));

    public static final RegistryObject<SoundEvent> SCREAM = sound("scream");
    public static final RegistryObject<SoundEvent> HEARTBEAT = sound("heartbeat");
    public static final RegistryObject<SoundEvent> KNOCK = sound("knock");
    public static final RegistryObject<SoundEvent> WHISPER = sound("whisper");
    public static final RegistryObject<SoundEvent> BREATH = sound("breath");
    public static final RegistryObject<SoundEvent> DRONE = sound("drone");

    public static final RegistryObject<Item> FLASHLIGHT = ITEMS.register("flashlight",
            () -> new FlashlightItem(new Item.Properties().durability(300)));
    public static final RegistryObject<Item> BATTERY = ITEMS.register("battery", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SEAL = ITEMS.register("seal",
            () -> new SealItem(new Item.Properties().stacksTo(1)));
    public static final List<RegistryObject<Item>> NOTES = new ArrayList<>();
    static {
        for (int i = 1; i <= 5; i++) {
            final int n = i;
            NOTES.add(ITEMS.register("note_" + i, () -> new NoteItem(n, new Item.Properties().stacksTo(1))));
        }
    }
    public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register("doppelganger_spawn_egg",
            () -> new ForgeSpawnEggItem(DOPPELGANGER, 0x101010, 0xF0F0F0, new Item.Properties()));

    public static final ForgeConfigSpec CLIENT_CONFIG;
    public static final ForgeConfigSpec.BooleanValue JUMPSCARES;
    public static final ForgeConfigSpec.BooleanValue ARG;
    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        JUMPSCARES = b.comment("Show jumpscare screen").define("jumpscares", true);
        ARG = b.comment("Glitches, fake disconnect screen, window title, text files in the game folder")
                .define("arg", true);
        CLIENT_CONFIG = b.build();
    }

    public HorrorMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::creative);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_CONFIG);
        Net.register();
        MinecraftForge.EVENT_BUS.register(Director.class);
        MinecraftForge.EVENT_BUS.register(FlashlightItem.Lights.class);
        MinecraftForge.EVENT_BUS.register(Commands_.class);
        MinecraftForge.EVENT_BUS.register(com.claudehorror.director.Haunt.class);
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, name)));
    }

    private void attributes(EntityAttributeCreationEvent e) {
        e.put(DOPPELGANGER.get(), DoppelgangerEntity.attributes().build());
    }

    private void creative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(FLASHLIGHT.get());
            e.accept(BATTERY.get());
            e.accept(SEAL.get());
            NOTES.forEach(n -> e.accept(n.get()));
        }
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            e.accept(SPAWN_EGG.get());
        }
    }
}
