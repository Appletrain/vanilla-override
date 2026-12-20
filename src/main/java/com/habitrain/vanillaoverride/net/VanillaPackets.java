package com.habitrain.vanillaoverride.net;

import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.item.ExecutionerPistolItem;
import com.habitrain.vanillaoverride.item.VanillaItems;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.network.ServerPacketPreconditions;
import io.wifi.starrailexpress.util.WeaponRaycastUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.agmas.noellesroles.gunfx.GunTracers;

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
        if (!ServerPacketPreconditions.canCombatAction(shooter, true) || payload.targetEntityId() < -1) return;
        ItemStack stack = shooter.getMainHandItem();
        if (!stack.is(VanillaItems.EXECUTIONER_PISTOL) || shooter.getCooldowns().isOnCooldown(stack.getItem())) return;
        UUID mercenaryId = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.MERCENARY_UUID);
        UUID employerId = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.EMPLOYER_UUID);
        UUID holderId = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.TARGET_UUID);
        UUID token = ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.CONTRACT_TOKEN);
        if (!PistolAuthority.canTrigger(shooter.getUUID(), holderId, mercenaryId, employerId, token)) return;
        var ray = WeaponRaycastUtils.tracePlayers(shooter, 30.0D);
        var victim = ray instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer player ? player : null;
        if (payload.targetEntityId() >= 0 && (victim == null || victim.getId() != payload.targetEntityId())) return;
        var mercenary = mercenaryId == null ? null : shooter.getServer().getPlayerList().getPlayer(mercenaryId);
        var contract = mercenary == null ? null : VanillaComponents.MERCENARY.peek(mercenary);
        boolean active = contract != null && onlineSurvivor(mercenary) && mercenary.serverLevel() == shooter.serverLevel()
                && PistolAuthority.activated(token, contract.getPistolToken(),
                        VanillaRoleService.isActiveMercenaryContract(mercenary, holderId, employerId, shooter.getUUID()));

        var candidate = payload.targetEntityId() == -1 ? null : victim;
        var context = new WeaponCombatEvents.GunFireContext(shooter, InteractionHand.MAIN_HAND, stack.copy(),
                BuiltInRegistries.ITEM.getKey(stack.getItem()), shooter.getEyePosition(), shooter.getLookAngle(),
                candidate, shooter.level().getGameTime(), WeaponCombatEvents.GunKind.EXECUTIONER, 0);
        var verdict = WeaponCombatEvents.BEFORE_GUN_FIRE.invoker().onBeforeGunFire(context,
                WeaponCombatEvents.FireVerdict.Proceed.defaults(candidate));
        if (!(verdict instanceof WeaponCombatEvents.FireVerdict.Proceed applied)) return;
        if (!applied.suppressSound()) {
            shooter.level().playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(),
                    TMMSounds.ITEM_REVOLVER_SHOOT, SoundSource.PLAYERS, 5.0F, 1.0F);
        }
        if (active && !applied.suppressTracer()) GunTracers.broadcastVisual(shooter, ray);

        // Apply a short trigger delay to blanks, misses, and shielded hits, without spending the contract.
        shooter.getCooldowns().addCooldown(VanillaItems.EXECUTIONER_PISTOL, 10);
        if (!active || candidate == null || applied.resolvedTarget() != candidate || victim == shooter) return;
        var shot = new PistolAuthority.Shot(shooter.getUUID(), holderId, mercenaryId, employerId,
                victim.getUUID(), token, contract.getPistolToken(),
                onlineSurvivor(shooter), onlineSurvivor(mercenary), onlineSurvivor(victim),
                mercenary.serverLevel() == shooter.serverLevel() && victim.serverLevel() == shooter.serverLevel(),
                VanillaRoleService.isActiveMercenaryContract(mercenary, holderId, employerId, shooter.getUUID()),
                shooter.getMainHandItem() == stack && stack.is(VanillaItems.EXECUTIONER_PISTOL),
                victim.distanceToSqr(shooter), shooter.hasLineOfSight(victim));
        PistolAuthority.fire(shot,
                () -> GameUtils.killPlayer(victim, true, shooter, GameConstants.DeathReasons.EXECUTE),
                () -> PlayerParticipation.isActive(victim), () -> {
                    contract.setPistolToken(null);
                    stack.shrink(1);
                    shooter.getCooldowns().addCooldown(VanillaItems.EXECUTIONER_PISTOL, 75);
                });
    }
}
