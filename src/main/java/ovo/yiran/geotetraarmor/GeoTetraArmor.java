package ovo.yiran.geotetraarmor;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.slf4j.Logger;
import ovo.yiran.geotetraarmor.items.ModularChestItem;
import ovo.yiran.geotetraarmor.items.ModularFeetItem;
import ovo.yiran.geotetraarmor.items.ModularHeadItem;
import ovo.yiran.geotetraarmor.items.ModularLegsItem;
import se.mickelus.tetra.TetraMod;
import se.mickelus.tetra.items.InitializableItem;
import se.mickelus.tetra.module.model.GridTextureModelData;
import se.mickelus.tetra.module.model.ModuleModelRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mod(GeoTetraArmor.MODID)
public class GeoTetraArmor {
    public static final String MODID = "geotetraarmor";
    private static final Logger LOGGER = LogUtils.getLogger();
    public static List<InitializableItem> ITEM = new ArrayList<>();
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ARMOR_MATERIAL = ARMOR_MATERIALS.register("modular", () ->
            new ArmorMaterial(Map.of(), 0, SoundEvents.ARMOR_EQUIP_GENERIC, () -> Ingredient.EMPTY,
                    List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("iron"))), 0, 0));
    public static final DeferredHolder<Item, Item> HEAD = ITEMS.register("head", ModularHeadItem::new);
    public static final DeferredHolder<Item, Item> FEET = ITEMS.register("feet", ModularFeetItem::new);
    public static final DeferredHolder<Item, Item> CHEST = ITEMS.register("chest", ModularChestItem::new);
    public static final DeferredHolder<Item, Item> LEGS = ITEMS.register("legs", ModularLegsItem::new);

    public GeoTetraArmor(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(
                ModConfig.Type.COMMON,
                Config.SPEC
        );
        ITEMS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener(this::onCommonSetup);
        modEventBus.addListener(this::onBuildCreativeModeTab);
    }

    public void onCommonSetup(final FMLCommonSetupEvent event) {
        ModuleModelRegistry.register("gecko", GridTextureModelData.class);
        for (InitializableItem item : ITEM) {
            item.commonInit(TetraMod.packetHandler);
        }
        ITEM.clear();
        ITEM = null;
    }

    public void onBuildCreativeModeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("tetra", "default"))) {
            event.accept(HEAD.get().getDefaultInstance());
            event.accept(CHEST.get().getDefaultInstance());
            event.accept(LEGS.get().getDefaultInstance());
            event.accept(FEET.get().getDefaultInstance());
        }
    }
}
