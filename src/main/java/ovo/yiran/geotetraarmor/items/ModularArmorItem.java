package ovo.yiran.geotetraarmor.items;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multimaps;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.slf4j.Logger;
import ovo.yiran.geotetraarmor.GeoTetraArmor;
import ovo.yiran.geotetraarmor.model.ModularGeoArmorRenderer;
import se.mickelus.tetra.effect.ItemEffect;
import se.mickelus.tetra.items.modular.ItemModularHandheld;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.SchematicRegistry;
import se.mickelus.tetra.module.model.AbstractTextureModelData;
import se.mickelus.tetra.module.model.IModuleModel;
import se.mickelus.tetra.module.schematic.RepairSchematic;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public abstract class ModularArmorItem extends ItemModularHandheld implements GeoItem, Equipable {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Predicate<IModuleModel> IS_GECKO_MODEL = moduleModel -> moduleModel instanceof AbstractTextureModelData && moduleModel.getType().getPath().startsWith("gecko");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final EquipmentSlot slot;
    private final Cache<String, ImmutableList<IModuleModel>> modelCache;
    private final Cache<String, List<ModularGeoArmorRenderer>> rendererCache;

    public ModularArmorItem(EquipmentSlot slot, String repairName) {
        super(new Properties().stacksTo(1));
        GeoTetraArmor.ITEM.add(this);
        this.slot = slot;
        this.modelCache = CacheBuilder.newBuilder().maximumSize(1000L).expireAfterWrite(5L, TimeUnit.MINUTES).build();
        this.rendererCache = CacheBuilder.newBuilder().maximumSize(1000L).expireAfterWrite(5L, TimeUnit.MINUTES).build();
        SchematicRegistry.instance.registerSchematic(new RepairSchematic(this, repairName));
    }

    @Override
    public boolean hurtEnemy(ItemStack itemStack, LivingEntity target, LivingEntity attacker) {
        return false;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<Item> onBroken) {
        // NeoForge 还会为非原版护甲调用一次零损耗，避免重复触发模块损耗事件
        return amount == 0 ? 0 : super.damageItem(stack, amount, entity, onBroken);
    }

    public void applyDamage(int amount, ItemStack itemStack, LivingEntity responsibleEntity, EquipmentSlot slot) {
        int damage = itemStack.getDamageValue();
        int maxDamage = itemStack.getMaxDamage();
        if (!this.isBroken(damage, maxDamage)) {
            int reducedAmount = amount;
            int level = getEffectLevel(itemStack, ItemEffect.unbreaking);
            if (level > 0) {
                for (int i = 0; i < amount; i++) {
                    if (responsibleEntity.level().random.nextInt(level + 1) > 0) reducedAmount--;
                }
            }
            itemStack.hurtAndBreak(reducedAmount, responsibleEntity, slot);
            // Tetra 在扣耐久时触发损耗事件，按实际损耗推进打磨
            tickProgression(responsibleEntity, itemStack, itemStack.getDamageValue() - damage);
            if (this.isBroken(itemStack) && !responsibleEntity.level().isClientSide) {
                responsibleEntity.playSound(SoundEvents.SHIELD_BREAK, 1.0F, 1.0F);
            }
        }
    }

    @Override
    public void clearCaches() {
        rendererCache.invalidateAll();
        modelCache.invalidateAll();
        super.clearCaches();
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack itemStack) {
        if (isBroken(itemStack)) {
            return ItemAttributeModifiers.EMPTY;
        }
        var builder = ItemAttributeModifiers.builder();
        getAttributeModifiersCached(itemStack).forEach((attribute, modifier) ->
                builder.add(attribute, modifier, EquipmentSlotGroup.bySlot(slot)));
        return builder.build().withTooltip(false);
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiersCached(ItemStack itemStack) {
        try {
            return this.getAttributeModifierCache().get(this.getDataCacheKey(itemStack), () ->
                    fixSlotIdentifiers(slot,
                            Optional.ofNullable(this.getAttributeModifiersCollapsed(itemStack))
                                    .orElseGet(ImmutableMultimap::of))
            );
        } catch (ExecutionException e) {
            LOGGER.error("Failed to get cached attribute modifiers for {}", itemStack, e);
            return this.getAttributeModifiersCollapsed(itemStack);
        }
    }

    private Multimap<Holder<Attribute>, AttributeModifier> fixSlotIdentifiers(EquipmentSlot slot, Multimap<Holder<Attribute>, AttributeModifier> modifiers) {
        return modifiers.entries()
                .stream()
                .collect(Multimaps.toMultimap(
                        Map.Entry::getKey,
                        (entry) -> {
                            AttributeModifier modifier = entry.getValue();
                            return new AttributeModifier(
                                    modifier.id().withSuffix("_" + slot.getName()),
                                    modifier.amount(),
                                    modifier.operation()
                            );
                        },
                        ArrayListMultimap::create));
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> fixIdentifiers(Multimap<Holder<Attribute>, AttributeModifier> modifiers) {
        return modifiers;
    }

    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController(this, "Fly/Idle", 0, (state) -> {
            for (Object value : state.getExtraData().values()) {
                if (value instanceof Player player) {
                    if (player.getAbilities().flying) {
                        return state.setAndContinue(DefaultAnimations.FLY);
                    }
                }
            }
            return state.setAndContinue(DefaultAnimations.IDLE);
        }));
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ImmutableList<IModuleModel> getModels(ItemStack itemStack, @Nullable LivingEntity entity) {
        return filterModels(getModelsCached(itemStack, entity), IS_GECKO_MODEL.negate());
    }

    public ImmutableList<IModuleModel> getGeckoModels(ItemStack itemStack, @Nullable LivingEntity entity) {
        return filterModels(getModelsCached(itemStack, entity), IS_GECKO_MODEL);
    }

    private ImmutableList<IModuleModel> getModelsCached(ItemStack itemStack, @Nullable LivingEntity entity) {
        try {
            return modelCache.get(this.getModelCacheKey(itemStack, entity), () -> computeModels(itemStack));
        } catch (ExecutionException e) {
            LOGGER.error("Failed to get cached models for {}", itemStack, e);
            return computeModels(itemStack);
        }
    }

    private ImmutableList<IModuleModel> computeModels(ItemStack itemStack) {
        return this.getAllModules(itemStack)
                .stream()
                .sorted(Comparator.comparing(ItemModule::getRenderLayer))
                .flatMap((itemModule) -> Arrays.stream(itemModule.getModels(itemStack)))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(IModuleModel::getRenderLayer))
                .collect(Collectors.collectingAndThen(Collectors.toList(), ImmutableList::copyOf));
    }

    private static ImmutableList<IModuleModel> filterModels(ImmutableList<IModuleModel> models, Predicate<IModuleModel> filter) {
        return models.stream()
                .filter(filter)
                .collect(Collectors.collectingAndThen(Collectors.toList(), ImmutableList::copyOf));
    }

    public List<ModularGeoArmorRenderer> geoArmorRenderers(ItemStack itemStack, @Nullable LivingEntity entity) {
        try {
            return rendererCache.get(this.getModelCacheKey(itemStack, entity), () -> this.getGeckoModels(itemStack, entity).stream().map(AbstractTextureModelData.class::cast).map(ModularGeoArmorRenderer::new).collect(Collectors.toList()));
        } catch (ExecutionException e) {
            LOGGER.error("Failed to create geo armor renderers for {}", itemStack, e);
            return ImmutableList.of();
        }
    }

    public Holder<ArmorMaterial> getMaterial() {
        return GeoTetraArmor.ARMOR_MATERIAL;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return slot;
    }
}
