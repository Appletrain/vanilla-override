package com.habitrain.vanillaoverride.net;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.item.ExecutionerPistolItem;
import com.habitrain.vanillaoverride.item.VanillaItems;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMSounds;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Intent-only packets. All authoritative decisions and mutations run on the server thread. */
public final class VanillaPackets {
    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private VanillaPackets() {}

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ExecutionerPistolShootPayload.ID, ExecutionerPistolShootPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(StalkerDashPayload.ID, StalkerDashPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RedNavyMusicPayload.ID, RedNavyMusicPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ExecutionerPistolShootPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    if (acquire(context.player())) handleExecutionerPistol(context.player(), payload);
                }));
        ServerPlayNetworking.registerGlobalReceiver(StalkerDashPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    if (acquire(context.player()))
                        com.habitrain.vanillaoverride.event.StalkerDashService.dashStalkerWithQ(context.player());
                }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_REQUEST.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAST_REQUEST.clear());
    }

    private static boolean acquire(ServerPlayer player) {
        if (io.wifi.starrailexpress.game.ProductionBalance.preset() == null || !onlineSurvivor(player)) return false;
        long now = System.nanoTime();
        Long previous = LAST_REQUEST.get(player.getUUID());
        if (previous != null && now - previous < 50_000_000L) return false;
        LAST_REQUEST.put(player.getUUID(), now);
        return true;
    }

    private static boolean onlineSurvivor(ServerPlayer player) {
        return player != null && player.getServer() != null
                && player.getServer().getPlayerList().getPlayer(player.getUUID()) == player
                && SREGameWorldComponent.KEY.maybeGet(player.level())
                    .map(game -> game.isRunning() && game.getRole(player) != null).orElse(false)
                && PlayerParticipation.isActive(player);
    }

    private static void handleExecutionerPistol(ServerPlayer shooter, ExecutionerPistolShootPayload payload) {
        var game = SREGameWorldComponent.KEY.maybeGet(shooter.level()).orElse(null);
        if (game == null || !game.isRunning()) return;
        ItemStack stack = shooter.getMainHandItem();
        if (!stack.is(VanillaItems.EXECUTIONER_PISTOL) || shooter.getCooldowns().isOnCooldown(stack.getItem())) return;
        UUID mercenaryId = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.MERCENARY_UUID);
        UUID employerId = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.EMPLOYER_UUID);
        UUID holderId = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.TARGET_UUID);
        UUID token = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.CONTRACT_TOKEN);
        ServerPlayer mercenary = mercenaryId == null ? null : shooter.getServer().getPlayerList().getPlayer(mercenaryId);
        var contract = mercenary == null ? null : VanillaComponents.MERCENARY.peek(mercenary);
        if (contract == null || !onlineSurvivor(mercenary) || mercenary.serverLevel() != shooter.serverLevel()
                || token == null || !token.equals(contract.getPistolToken())
                || !VanillaRoleService.isActiveMercenaryContract(mercenary, holderId, employerId, shooter.getUUID())) return;
        var entity = shooter.serverLevel().getEntity(payload.targetEntityId());
        if (!(entity instanceof ServerPlayer victim) || victim == shooter || !onlineSurvivor(victim)
                || victim.serverLevel() != shooter.serverLevel() || victim.distanceToSqr(shooter) >= 900.0
                || (!victim.getUUID().equals(mercenaryId) && !victim.getUUID().equals(employerId))
                || !aimsAt(shooter, victim)) return;

        // Normal death events retain shields and other mods' protections. A call is not proof of death.
        var shot = new PistolAuthority.Shot(shooter.getUUID(), holderId, mercenaryId, employerId,
                victim.getUUID(), token, contract.getPistolToken(),
                onlineSurvivor(shooter), onlineSurvivor(mercenary), onlineSurvivor(victim),
                mercenary.serverLevel() == shooter.serverLevel() && victim.serverLevel() == shooter.serverLevel(),
                VanillaRoleService.isActiveMercenaryContract(mercenary, holderId, employerId, shooter.getUUID()),
                stack.is(VanillaItems.EXECUTIONER_PISTOL) && !shooter.getCooldowns().isOnCooldown(stack.getItem()),
                victim.distanceToSqr(shooter), aimsAt(shooter, victim));
        PistolAuthority.fire(shot,
                () -> GameUtils.killPlayer(victim, true, shooter, GameConstants.DeathReasons.EXECUTE),
                () -> PlayerParticipation.isActive(victim), () -> {
                    contract.setPistolToken(null);
                    stack.shrink(1); // exactly one successful use, including creative-forged stacks
                    shooter.getCooldowns().addCooldown(VanillaItems.EXECUTIONER_PISTOL, 75);
                    shooter.level().playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(),
                            TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F, 1.0F);
                });
    }

    private static boolean aimsAt(ServerPlayer shooter, ServerPlayer victim) {
        Vec3 start = shooter.getEyePosition();
        Vec3 end = start.add(shooter.getLookAngle().scale(30.0));
        var block = shooter.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, shooter));
        double limit = block.getType() == HitResult.Type.MISS ? 900.0 : start.distanceToSqr(block.getLocation());
        var hit = victim.getBoundingBox().inflate(0.1).clip(start, end);
        if (hit.isEmpty() || start.distanceToSqr(hit.get()) >= limit) return false;
        double distance = start.distanceToSqr(hit.get());
        // A packet cannot select a player behind another player on the same ray.
        for (ServerPlayer other : shooter.serverLevel().players()) {
            if (other == shooter || other == victim || !onlineSurvivor(other)) continue;
            var obstruction = other.getBoundingBox().inflate(0.1).clip(start, end);
            if (obstruction.isPresent() && start.distanceToSqr(obstruction.get()) < distance) return false;
        }
        return shooter.hasLineOfSight(victim);
    }
}
