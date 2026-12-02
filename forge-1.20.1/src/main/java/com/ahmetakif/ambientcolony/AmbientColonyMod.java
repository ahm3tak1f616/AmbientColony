package com.ahmetakif.ambientcolony;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AmbientColonyMod.MOD_ID)
public class AmbientColonyMod {
    public static final String MOD_ID = "ambientcolony";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AmbientColonyMod() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                AmbientColonyClient.init(FMLJavaModLoadingContext.get().getModEventBus())
        );
    }
}
