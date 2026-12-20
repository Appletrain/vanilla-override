package com.habitrain.vanillaoverride.event;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.role.ReplacementRoleGuards;
import io.wifi.starrailexpress.cca.SREGameTimeComponent;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.content.block_entity.CameraBlockEntity;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Marks and cameras are dimension scoped; started life debts belong to the round, not the mark. */
public final class DelayerRuntime {
    private record Mark(ServerLevel level, UUID owner) {}
    private record Camera(ServerLevel level, BlockPos pos) {}
    private static final Map<Mark, UUID> MARKS = new HashMap<>();
    private static final LifeDebtLedger<UUID, ServerLevel> DEBTS = new LifeDebtLedger<>();
    private static final Map<Camera, Long> CAMERAS = new HashMap<>();
    private static final Map<UUID, Integer> PREVIOUS_TIME = new HashMap<>();

    private DelayerRuntime() {}

    public static boolean mark(ServerPlayer owner, UUID id) {
        if (!ReplacementRoleGuards.isDelayer(owner) || !running(owner.serverLevel()) || id == null) return false;
        ServerPlayer target = owner.getServer().getPlayerList().getPlayer(id);
        if (target == null || target == owner || target.serverLevel() != owner.serverLevel()
                || !PlayerParticipation.isActive(target) || owner.distanceToSqr(target) > 9
                || !owner.hasLineOfSight(target)) return false;
        if (com.habitrain.core.api.role.v3.SkillTargetGuardApi.isServerTargetBlocked(owner, id)
                || !io.wifi.starrailexpress.event.AllowPlayerMarked.EVENT.invoker().allowMarked(owner, target)) return false;
        if (id.equals(MARKS.get(new Mark(owner.serverLevel(), owner.getUUID())))) return false;
        detachOwner(owner);
        MARKS.put(new Mark(owner.serverLevel(), owner.getUUID()), id);
        VanillaComponents.DELAYER.getOrCreate(owner).setMarkedTarget(id);
        OwnedRoleEffects.refresh(target, "delayer:" + owner.getUUID(), MobEffects.GLOWING, 40, 0);
        owner.displayClientMessage(Component.translatable("message.vanilla_override.delayer.mark_added", target.getName()), true);
        target.displayClientMessage(Component.translatable("message.vanilla_override.delayer.you_are_marked"), true);
        return true;
    }

    public static boolean isMarked(ServerPlayer player) {
        return MARKS.entrySet().stream().anyMatch(e -> e.getKey().level == player.serverLevel()
                && e.getValue().equals(player.getUUID()));
    }

    static void startDebt(ServerPlayer player, boolean ownShot) {
        DEBTS.start(player.getUUID(), player.serverLevel(), player.getServer().getTickCount(), ownShot);
        int ticks = LifeDebtLedger.DURATION;
        VanillaComponents.DELAYER.getOrCreate(player).startTempLife(ticks);
        if (ownShot) OwnedRoleEffects.boostSpeed(player, "delayer_debt", ticks);
        else OwnedRoleEffects.refresh(player, "delayer_debt", MobEffects.MOVEMENT_SPEED, ticks, 0);
        OwnedRoleEffects.refresh(player, "delayer_debt", MobEffects.DAMAGE_RESISTANCE, ticks, 4);
    }

    static boolean blocksSpecial(ServerPlayer player) {
        var debt = DEBTS.get(player.getUUID());
        if (debt == null) return false;
        var state = VanillaComponents.DELAYER.peek(player);
        if (state != null && state.isForceEndingTempLife()) return false;
        return debt.blocksSpecial(player.serverLevel(), player.getServer().getTickCount(),
                ReplacementRoleGuards.isDelayer(player),
                SREPlayerPsychoComponent.KEY.get(player).getPsychoTicks() > 0);
    }

    /** A real elimination before the deadline must not kill a revived player again. */
    static void onDeath(ServerPlayer player) {
        if (!hasDebt(player)) return;
        DEBTS.settled(player.getUUID());
        VanillaComponents.DELAYER.maybePeek(player).ifPresent(state -> state.stopTempLife());
        releaseBuffs(player);
    }

    private static void releaseBuffs(ServerPlayer player) {
        OwnedRoleEffects.release(player, "delayer_debt", MobEffects.MOVEMENT_SPEED);
        OwnedRoleEffects.release(player, "delayer_debt", MobEffects.DAMAGE_RESISTANCE);
    }

    public static boolean hasDebt(ServerPlayer player) { return DEBTS.contains(player.getUUID()); }

    public static void detachOwner(ServerPlayer owner) {
        MARKS.entrySet().removeIf(e -> {
            if (!e.getKey().owner.equals(owner.getUUID())) return false;
            ServerPlayer target = owner.getServer().getPlayerList().getPlayer(e.getValue());
            if (target != null) OwnedRoleEffects.release(target, "delayer:" + e.getKey().owner, MobEffects.GLOWING);
            return true;
        });
        VanillaComponents.DELAYER.maybePeek(owner).ifPresent(state -> state.setMarkedTarget(null));
    }

    /** Disconnect/role loss/transfer never forgive an already-started debt. */
    public static void detach(ServerPlayer player) {
        detachOwner(player);
        MARKS.entrySet().removeIf(e -> {
            if (!e.getValue().equals(player.getUUID())) return false;
            ServerPlayer owner = player.getServer().getPlayerList().getPlayer(e.getKey().owner);
            if (owner != null) VanillaComponents.DELAYER.maybePeek(owner).ifPresent(state -> state.setMarkedTarget(null));
            OwnedRoleEffects.release(player, "delayer:" + e.getKey().owner, MobEffects.GLOWING);
            return true;
        });
        PREVIOUS_TIME.remove(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        MARKS.entrySet().removeIf(e -> {
            ServerPlayer owner = server.getPlayerList().getPlayer(e.getKey().owner);
            ServerPlayer target = server.getPlayerList().getPlayer(e.getValue());
            boolean invalid = owner == null || target == null || !running(e.getKey().level)
                    || owner.serverLevel() != e.getKey().level || target.serverLevel() != e.getKey().level
                    || !ReplacementRoleGuards.isDelayer(owner) || !PlayerParticipation.isActive(target);
            if (invalid) {
                if (owner != null) VanillaComponents.DELAYER.maybePeek(owner).ifPresent(state -> state.setMarkedTarget(null));
                if (target != null) OwnedRoleEffects.release(target, "delayer:" + e.getKey().owner, MobEffects.GLOWING);
            } else if (server.getTickCount() % 20 == 0) {
                OwnedRoleEffects.refresh(target, "delayer:" + e.getKey().owner, MobEffects.GLOWING, 40, 0);
            }
            return invalid;
        });
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            var debt = DEBTS.get(player.getUUID());
            if (debt != null) {
                var component = VanillaComponents.DELAYER.getOrCreate(player);
                long remaining = debt.dueTick() - server.getTickCount();
                if (remaining <= 0) {
                    // Offline expiry is collected on reconnect. It cannot be escaped by changing roles/worlds.
                    component.stopTempLife();
                    releaseBuffs(player);
                    component.setForceEndingTempLife(true);
                    try {
                        GameUtils.forceKillPlayer(player, true, null, GameConstants.DeathReasons.VOODOO);
                    } finally {
                        component.setForceEndingTempLife(false);
                        DEBTS.settled(player.getUUID());
                    }
                } else if (!component.isTempLifeActive() || server.getTickCount() % 20 == 0) {
                    component.startTempLife((int) remaining);
                }
            }
            if (!running(player.serverLevel()) || !ReplacementRoleGuards.isDelayer(player)) {
                PREVIOUS_TIME.remove(player.getUUID());
                continue;
            }
            var timer = SREGameTimeComponent.KEY.maybeGet(player.level()).orElse(null);
            if (timer == null) continue;
            int time = timer.getTime();
            Integer previous = PREVIOUS_TIME.put(player.getUUID(), time);
            var component = VanillaComponents.DELAYER.getOrCreate(player);
            if (previous != null && LifeDebtLedger.crossesExtension(previous, time, component.hasUsedTimeExtend())) {
                component.setHasUsedTimeExtend(true);
                timer.addTime(30 * 20);
            }
        }
        CAMERAS.entrySet().removeIf(e -> {
            if (e.getValue() > e.getKey().level.getGameTime()) return false;
            restore(e.getKey());
            return true;
        });
    }

    public static boolean disableCamera(ServerPlayer player, BlockPos pos, ItemStack shears) {
        if (!ReplacementRoleGuards.isDelayer(player) || !running(player.serverLevel()) || player.distanceToSqr(pos.getCenter()) > 36) return false;
        if (!(player.level().getBlockEntity(pos) instanceof CameraBlockEntity cam) || cam.isBroken()) return false;
        Camera key = new Camera(player.serverLevel(), pos.immutable());
        cam.setBroken(90 * 20);
        CAMERAS.put(key, player.level().getGameTime() + 90 * 20L);
        shears.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        return true;
    }

    private static void restore(Camera key) {
        if (key.level.getBlockEntity(key.pos) instanceof CameraBlockEntity cam && cam.isBroken()) {
            cam.reset();
        }
    }

    public static void clear(ServerLevel level) {
        CAMERAS.entrySet().removeIf(e -> {
            if (e.getKey().level != level) return false;
            restore(e.getKey());
            return true;
        });
        MARKS.entrySet().removeIf(e -> {
            if (e.getKey().level != level) return false;
            ServerPlayer target = level.getServer().getPlayerList().getPlayer(e.getValue());
            if (target != null) OwnedRoleEffects.release(target, "delayer:" + e.getKey().owner, MobEffects.GLOWING);
            return true;
        });
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            var debt = DEBTS.get(player.getUUID());
            if (debt != null && debt.round() == level) {
                VanillaComponents.DELAYER.getOrCreate(player).stopTempLife();
                releaseBuffs(player);
            }
        }
        DEBTS.clear(level);
        for (ServerPlayer player : level.players()) PREVIOUS_TIME.remove(player.getUUID());
    }

    public static void stop(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) clear(level);
        MARKS.clear(); DEBTS.clear(); CAMERAS.clear(); PREVIOUS_TIME.clear();
    }

    private static boolean running(ServerLevel level) {
        var game = SREGameWorldComponent.KEY.maybeGet(level).orElse(null);
        return game != null && game.isRunning();
    }
}
