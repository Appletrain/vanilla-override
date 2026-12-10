package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.ExecutionerTargetRuntime;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GameUtils.class)
abstract class ExecutionerTargetScopeMixin {
    @WrapMethod(method = "killPlayer(Lnet/minecraft/world/entity/player/Player;ZLnet/minecraft/world/entity/player/Player;Lnet/minecraft/resources/ResourceLocation;Z)V")
    private static void vanillaOverride$targetAttempt(Player victim, boolean body, Player killer,
            ResourceLocation reason, boolean force, Operation<Void> original) {
        if (force) { original.call(victim, body, killer, reason, true); return; }
        ExecutionerTargetRuntime.scoped(victim, killer,
                () -> original.call(victim, body, killer, reason, false));
    }
}
