package ovo.yiran.geotetraarmor.effects;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import ovo.yiran.geotetraarmor.GeoTetraArmor;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchStatsGui;
import se.mickelus.tetra.gui.stats.bar.GuiStatBar;
import se.mickelus.tetra.gui.stats.getter.LabelGetterBasic;
import se.mickelus.tetra.gui.stats.getter.StatGetterEffectLevel;
import se.mickelus.tetra.gui.stats.getter.TooltipGetterNone;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloStatsGui;

@EventBusSubscriber(modid = GeoTetraArmor.MODID, value = Dist.CLIENT)
public class ClientStatBar {
    private static final String FLY_STAT_KEY = "tetra.stats." + FlyEffect.FLY.getKey();

    @SubscribeEvent
    public static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(()->{
            addStatBar(
                    new GuiStatBar(
                            0, 0, 59,
                            FLY_STAT_KEY,
                            0, 1, false, false, false, new StatGetterEffectLevel(FlyEffect.FLY),
                            LabelGetterBasic.integerLabel, new TooltipGetterNone(FLY_STAT_KEY + ".tooltip")
                    )
            );
        });
    }

    public static void addStatBar(GuiStatBar bar) {
        WorkbenchStatsGui.addBar(bar);
        HoloStatsGui.addBar(bar);
    }
}
