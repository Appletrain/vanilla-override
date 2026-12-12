package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 在上游 5.0.0 {@code StalkerLeftClickKillMixin} 拦截 {@link ServerPlayer#attack} 之前
 * 先执行本模组的潜行者双刀左键刺杀逻辑，确保三阶段突进模式、疯魔模式与主副手独立冷却全部按 1.0.1 定版生效。
 */
@Mixin(ServerPlayer.class)
public abstract class StalkerAttackMixin {
    @WrapMethod(method = "attack")
    private void vanillaOverride$stalkerLeftClickAttack(Entity target, Operation<Void> original) {
        if (VanillaRoleService.handleStalkerLeftClickAttack((ServerPlayer) (Object) this, target)) {
            return;
        }
        original.call(target);
    }
}
