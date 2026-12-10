package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import io.wifi.starrailexpress.event.AllowShootRevolverDrop;
import io.wifi.starrailexpress.event.OnRevolverUsed;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.tag.TMMItemTags;
import io.wifi.starrailexpress.util.TrueFalseResult;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.game.roles.killer.executioner.ExecutionerPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Scoped executioner gun behavior; marked items never authorize a shot. */
@Mixin(targets = "io.wifi.starrailexpress.network.original.GunShootPayload$Receiver", remap = false)
public abstract class ExecutionerGunDropMixin {

    private static final String RECEIVE =
            "receive(Lio/wifi/starrailexpress/network/original/GunShootPayload;"
                    + "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V";

    private static final String ON_PLAYER_SHOOT =
            "Lio/wifi/starrailexpress/event/OnRevolverUsed;onPlayerShoot"
                    + "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/ServerPlayer;)V";

    private static final String KILL_PLAYER =
            "Lio/wifi/starrailexpress/game/GameUtils;killPlayer"
                    + "(Lnet/minecraft/world/entity/player/Player;Z"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/resources/ResourceLocation;)V";

    @Redirect(
            method = RECEIVE,
            at = @At(value = "INVOKE",
                    target = "Lio/wifi/starrailexpress/event/AllowShootRevolverDrop;allowDrop"
                            + "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/player/Player;)"
                            + "Lio/wifi/starrailexpress/util/TrueFalseResult;"),
            require = 0
    )
    private TrueFalseResult vanillaOverride$executionerGunDrop(
            AllowShootRevolverDrop invoker, Player shooter, Player victim) {
        TrueFalseResult base = invoker.allowDrop(shooter, victim);
        if (!(shooter instanceof ServerPlayer sp)) return base;
        if (!VanillaRoleService.isModifiedExecutioner(sp)) return base;

        // 疯魔：随便杀、绝不掉枪。手里握着疯魔左轮，或组件判定在疯魔（走
        // /tmm:game psycho 进入的也算），两条都认。
        if (FrenzyRevolver.isFrenzyActive(sp)) {
            return TrueFalseResult.FALSE;
        }

        ExecutionerPlayerComponent executioner = ExecutionerPlayerComponent.KEY.maybeGet(sp).orElse(null);
        boolean isTarget = executioner != null && executioner.target != null
                && victim != null && executioner.target.equals(victim.getUUID());
        // 打中目标：不掉枪；打中其他人：掉枪
        return isTarget ? TrueFalseResult.FALSE : TrueFalseResult.TRUE;
    }

    /** Scoped executioner gun behavior; marked items never authorize a shot. */
    @Redirect(
            method = RECEIVE,
            at = @At(value = "INVOKE", ordinal = 1, target = KILL_PLAYER),
            require = 0
    )
    private static void vanillaOverride$nonTargetNoKill(
            Player victim, boolean force, Player killer, ResourceLocation reason) {
        if (killer instanceof ServerPlayer shooter && victim instanceof ServerPlayer hit) {
            // 非疯魔打中非目标：不掉血、不死（连死亡判定都不产生）
            if (vanillaOverride$isExecutionerNonTargetShot(shooter, hit)) return;
            // Keep normal death protections; only native Executioner target confirmation is scoped.
            if (vanillaOverride$isFrenzyShot(shooter)) {
                vanillaOverride$frenzyKill(victim, force, killer, reason);
                return;
            }
        }
        GameUtils.killPlayer(victim, force, killer, reason);
    }

    /** Scoped executioner gun behavior; marked items never authorize a shot. */
    @Unique
    private static boolean vanillaOverride$isFrenzyShot(ServerPlayer shooter) {
        return FrenzyRevolver.isFrenzyActive(shooter);
    }

    /** Scoped executioner gun behavior; marked items never authorize a shot. */
    @Unique
    private static void vanillaOverride$frenzyKill(
            Player victim, boolean force, Player killer, ResourceLocation reason) {
        com.habitrain.vanillaoverride.event.ExecutionerTargetRuntime.kill(victim, force, killer, reason);
    }

    /** Scoped executioner gun behavior; marked items never authorize a shot. */
    @Unique
    private static boolean vanillaOverride$isExecutionerNonTargetShot(
            ServerPlayer shooter, ServerPlayer victim) {
        if (!VanillaRoleService.isModifiedExecutioner(shooter)) return false;
        if (FrenzyRevolver.isFrenzyActive(shooter)) return false;
        ExecutionerPlayerComponent executioner = ExecutionerPlayerComponent.KEY.maybeGet(shooter).orElse(null);
        if (executioner == null || executioner.target == null) return true;
        return !executioner.target.equals(victim.getUUID());
    }

    /** Scoped executioner gun behavior; marked items never authorize a shot. */
    @Redirect(
            method = RECEIVE,
            at = @At(value = "INVOKE", ordinal = 0,
                    target = ON_PLAYER_SHOOT),
            require = 0
    )
    private void vanillaOverride$frenzyRevolverCooldownHit(
            OnRevolverUsed invoker, ServerPlayer shooter, ServerPlayer victim) {
        vanillaOverride$applyFrenzyRevolverCooldown(invoker, shooter, victim);
    }

    @Redirect(
            method = RECEIVE,
            at = @At(value = "INVOKE", ordinal = 1,
                    target = ON_PLAYER_SHOOT),
            require = 0
    )
    private void vanillaOverride$frenzyRevolverCooldownMiss(
            OnRevolverUsed invoker, ServerPlayer shooter, ServerPlayer victim) {
        vanillaOverride$applyFrenzyRevolverCooldown(invoker, shooter, victim);
    }

    @Unique
    private static void vanillaOverride$applyFrenzyRevolverCooldown(
            OnRevolverUsed invoker, ServerPlayer shooter, ServerPlayer victim) {
        invoker.onPlayerShoot(shooter, victim);
        // 与掉枪/击杀同一口径：手里是疯魔左轮，或组件判定在疯魔。
        // isFrenzyActive 内部已经含“是被改造的刽子手”，这条不用再单独判职业。
        if (!FrenzyRevolver.isFrenzyActive(shooter)) {
            return;
        }
        ItemStack gun = shooter.getMainHandItem();
        if (!gun.is(TMMItemTags.GUNS)) return;
        // 覆盖残月的“狂暴冷却减半”（15 秒 / 2 = 7.5 秒），固定 3.75 秒。
        // 残月收尾那一段会因为“已在冷却中”而跳过，所以这里写入的值不会被覆盖。
        shooter.getCooldowns().addCooldown(gun.getItem(), 75);
    }
}
