package ovo.yiran.geotetraarmor.model;

import net.minecraft.resources.ResourceLocation;
import ovo.yiran.geotetraarmor.items.ModularArmorItem;
import se.mickelus.tetra.module.model.AbstractTextureModelData;
import software.bernie.geckolib.model.GeoModel;

public class ModularArmorModel<T extends ModularArmorItem> extends GeoModel<T> {
    private final ResourceLocation modelPath;
    private final ResourceLocation texturePath;
    private final ResourceLocation animationsPath;

    public ModularArmorModel(AbstractTextureModelData moduleModel) {
        modelPath = buildFormattedModelPath(moduleModel.getLocation());
        texturePath = buildFormattedTexturePath(moduleModel.getLocation());
        animationsPath = buildFormattedAnimationPath(moduleModel.getLocation());
    }

    @Override
    public ResourceLocation getModelResource(T t) {
        return modelPath;
    }

    @Override
    public ResourceLocation getTextureResource(T t) {
        return texturePath;
    }

    @Override
    public ResourceLocation getAnimationResource(T t) {
        return animationsPath;
    }

    public static ResourceLocation buildFormattedModelPath(ResourceLocation basePath) {
        return ResourceLocation.fromNamespaceAndPath(basePath.getNamespace(), "geo/" + basePath.getPath() + ".geo.json");
    }

    public static ResourceLocation buildFormattedAnimationPath(ResourceLocation basePath) {
        return ResourceLocation.fromNamespaceAndPath(basePath.getNamespace(), "animations/" + basePath.getPath() + ".animation.json");
    }

    public static ResourceLocation buildFormattedTexturePath(ResourceLocation basePath) {
        return ResourceLocation.fromNamespaceAndPath(basePath.getNamespace(), "textures/" + basePath.getPath() + ".png");
    }

}
