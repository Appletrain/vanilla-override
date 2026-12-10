package com.habitrain.vanillaoverride.mixin;

import com.habi.roleport.modifier.PortModifiers;
import com.habitrain.vanillaoverride.event.PortModifierFixes;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Match the scheduling call shape, not compiler-assigned lambda ordinals. */
@Mixin(PortModifiers.class)
public abstract class PortModifierDelayMixin {
    @Redirect(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;tell(Ljava/lang/Runnable;)V"), require = 0)
    private static void vanillaOverride$delayModifier(MinecraftServer server, Runnable task,
                                                     @Local(argsOnly = true, ordinal = 0) Player victim) {
        if (victim instanceof ServerPlayer player) PortModifierFixes.schedule(player.serverLevel(), task);
        else server.tell(task instanceof TickTask tick ? tick : new TickTask(server.getTickCount(), task));
    }

    @Inject(method = "activateConcussionBody", at = @At("TAIL"))
    private static void vanillaOverride$immobilizeConcussionBody(ServerPlayer player, int ticks, CallbackInfo ci) {
        PortModifierFixes.claimMoveBan(player, ticks);
    }

    @Inject(method = "deactivateConcussionBody", at = @At("TAIL"))
    private static void vanillaOverride$releaseConcussionBody(ServerPlayer player, CallbackInfo ci) {
        PortModifierFixes.releaseMoveBan(player);
    }
}
