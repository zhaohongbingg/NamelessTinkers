package com.namelesstinkers.mixin;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.core.molang.LazyVariable;
import software.bernie.geckolib.core.molang.MolangParser;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Replaces GeckoLib's non-thread-safe Object2ObjectOpenHashMap in MolangParser.VARIABLES
 * with ConcurrentHashMap to prevent multithreaded animation loading/rendering race crashes.
 */
@Mixin(value = MolangParser.class, remap = false)
public class GeckoLibMolangParserMixin {

    @Shadow
    @Final
    @Mutable
    public static Map<String, LazyVariable> VARIABLES;

    @Inject(
            method = "<clinit>",
            at = @At(
                    value = "FIELD",
                    target = "Lsoftware/bernie/geckolib/core/molang/MolangParser;VARIABLES:Ljava/util/Map;",
                    opcode = Opcodes.PUTSTATIC,
                    shift = At.Shift.AFTER
            )
    )
    private static void namelessTinkers$useThreadSafeVariablesMap(CallbackInfo ci) {
        VARIABLES = new ConcurrentHashMap<>();
        LogUtils.getLogger().info("[nameless_tinkers] Patched GeckoLib MolangParser.VARIABLES to ConcurrentHashMap.");
    }
}
