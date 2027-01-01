package ovo.yiran.geotetraarmor.compat;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.yiran.extraholopage.ExtraHoloPage;
import ovo.yiran.geotetraarmor.GeoTetraArmor;
import ovo.yiran.geotetraarmor.compat.ehp.EHPCompat;

@EventBusSubscriber(modid = GeoTetraArmor.MODID, value = Dist.CLIENT)
public class CompatHandler {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if(ModList.get().isLoaded(ExtraHoloPage.MODID)){
            event.enqueueWork(EHPCompat::onClientCompat);
        }
    }
}
