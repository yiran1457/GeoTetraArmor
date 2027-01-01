package ovo.yiran.geotetraarmor.core.mixins;

import ovo.yiran.geotetraarmor.items.ModularArmorItem;
import ovo.yiran.geotetraarmor.model.ModularGeoArmorRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<T extends LivingEntity, M extends HumanoidModel<T>, A extends HumanoidModel<T>> extends RenderLayer<T, M> {
    @Shadow
    protected abstract void setPartVisibility(A model, EquipmentSlot slot);

    public HumanoidArmorLayerMixin(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Unique
    private void geotetra$renderModel(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ModularGeoArmorRenderer model, float partialTicks) {
        // 沿用当前渲染层的缓冲区，避免离屏渲染时最后一个模块留在世界缓冲区
        ModularArmorItem armoritem = model.getAnimatable();
        RenderType renderType = model.getRenderType(armoritem, model.getTextureLocation(armoritem), buffer, partialTicks);
        VertexConsumer vertexconsumer = ItemRenderer.getArmorFoilBuffer(buffer, renderType, model.getCurrentStack().hasFoil());
        model.defaultRender(poseStack, armoritem, buffer, renderType, vertexconsumer, 0, partialTicks, packedLight);
    }

    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V", at = @At("HEAD"))
    private void test$renderArmorPiece(PoseStack poseStack, MultiBufferSource buffer, T livingEntity, EquipmentSlot slot, int packedLight, A p_model, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        ItemStack itemstack = livingEntity.getItemBySlot(slot);
        Item $$9 = itemstack.getItem();
        if ($$9 instanceof ModularArmorItem armoritem) {
            if (armoritem.getEquipmentSlot() == slot) {
                var renderers = armoritem.geoArmorRenderers(itemstack, livingEntity);
                if (!renderers.isEmpty()) {
                    this.getParentModel().copyPropertiesTo(p_model);
                    this.setPartVisibility(p_model, slot);
                    renderers.forEach(renderer -> {
                        renderer.prepForRender(livingEntity, itemstack, slot, p_model, buffer, partialTicks, limbSwing, limbSwingAmount, netHeadYaw, headPitch);
                        this.geotetra$renderModel(poseStack, buffer, packedLight, renderer, partialTicks);
                    });
                }
            }
        }
    }
}
