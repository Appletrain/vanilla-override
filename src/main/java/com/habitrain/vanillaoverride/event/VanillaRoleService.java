package com.habitrain.vanillaoverride.event;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import com.habitrain.vanillaoverride.component.BloodFeudistComponent;
import com.habitrain.vanillaoverride.component.CreeperComponent;
import com.habitrain.vanillaoverride.component.DelayerComponent;
import com.habitrain.vanillaoverride.component.InfectionComponent;
import com.habitrain.vanillaoverride.component.MercenaryComponent;
import com.habitrain.vanillaoverride.component.UndeadLordComponent;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.effect.VanillaEffects;
import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.item.ExecutionerPistolItem;
import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.item.MercenaryContractItem;
import com.habitrain.vanillaoverride.item.VanillaItems;
import com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions;
import com.habitrain.vanillaoverride.role.ReplacementRoleGuards;
import com.habitrain.vanillaoverride.role.VanillaRoleAccess;
import org.agmas.noellesroles.role.ModRoles;
import io.wifi.starrailexpress.api.role.RoleRuntime;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.content.item.RevolverItem;
import io.wifi.starrailexpress.event.AllowPlayerDeathWithKiller;
import io.wifi.starrailexpress.event.OnGameEnd;
import io.wifi.starrailexpress.event.OnGameTrueStarted;
import io.wifi.starrailexpress.event.OnPlayerDeath;
import io.wifi.starrailexpress.event.OnPlayerDeathWithKiller;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.contract.combat.PlayerEliminationEvents;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.rules.ArmorRules;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.agmas.noellesroles.init.ModItems;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Event integration for v3 replacements and upstream MODIFY roles. Stateful mark/camera
 * and entity ownership are delegated to their round-scoped domain runtimes.
 */
public final class VanillaRoleService {
    private static final int CREEPER_GUN_FUSE_TICKS = 3 * 20;
    private static final int CREEPER_MANUAL_FUSE_TICKS = 6 * 20;
    /** 刽子手疯魔期间左轮冷却：3.75 秒。 */
    private static final String PIG_SUMMONER_MARKER = "vanilla_override_pig_summoner";
    private static final String KILI_PIG_TAG = "vanilla_override.kili_pig";
    private static final Map<ServerLevel, Long> BLOOD_NEXT_CHECK = new HashMap<>();
    private static boolean registered;

    private VanillaRoleService() {}

    public static void register() {
        if (registered) return;
        registered = true;
        // This hook also sees forced voodoo and broken-heart kills, which skip ordinary vetoes.
        PlayerEliminationEvents.BEFORE_KILL.register(attempt -> {
            if (ArmorRules.bypassesPsychoArmor(attempt.reason())
                    && attempt.victim() instanceof ServerPlayer victim
                    && DelayerRuntime.blocksSpecial(victim)) return null;
            return attempt;
        });
        AllowPlayerDeathWithKiller.EVENT.register(VanillaRoleService::allowDeath);
        OnPlayerDeathWithKiller.EVENT.register(VanillaRoleService::onDeathWithKiller);
        OnPlayerDeath.EVENT.register(VanillaRoleService::onDeath);
        OldManMounts.register();
        UndeadRuntime.register();
        OnGameTrueStarted.EVENT.register(VanillaRoleService::onGameTrueStarted);
        OnGameEnd.EVENT.register((level, game) -> clearLevel(level));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerLevel level : server.getAllLevels()) clearLevel(level);
            PsychoRuntime.stop(server);
            DelayerRuntime.stop(server);
            FrenzyRevolver.clearApplied();

            BLOOD_NEXT_CHECK.clear();
            OwnedRoleEffects.clear();
            RedNavyMusicService.clearAll();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PsychoRuntime.stop(server);
            DelayerRuntime.stop(server);
            FrenzyRevolver.clearApplied();
            BLOOD_NEXT_CHECK.clear();
            OwnedRoleEffects.clear();
            RedNavyMusicService.clearAll();
        });
        ServerTickEvents.END_SERVER_TICK.register(VanillaRoleService::tickServer);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (handler.player instanceof ServerPlayer sp) RedNavyMusicService.syncToPlayer(sp);
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (handler.player instanceof ServerPlayer sp) clearPlayerState(sp);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> clearPlayerState(player));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.UNLOAD.register((server, level) -> clearLevel(level));
        // Note: Delayer no longer has time anchor. Mark + temp life only.

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer serverPlayer) || world.isClientSide) return InteractionResult.PASS;
            if (entity instanceof ServerPlayer target && useMercenaryContract(serverPlayer, hand, target)) {
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack used = player.getItemInHand(hand);
            if (used.is(Items.CARROT_ON_A_STICK)
                    && used.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                    .copyTag().getBoolean(PIG_SUMMONER_MARKER)) {
                if (world.isClientSide) {
                    return net.minecraft.world.InteractionResultHolder.sidedSuccess(used, true);
                }
                if (!(player instanceof ServerPlayer sp) || !canSummonOldMan(sp)) {
                    return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.FAIL, used);
                }
                var pig = EntityType.PIG.create((ServerLevel) world);
                if (pig == null) return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.FAIL, used);
                pig.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
                pig.setCustomName(Component.translatable("entity.vanilla_override.pig_summoner"));
                pig.setCustomNameVisible(true);
                pig.setPersistenceRequired();
                pig.addTag(KILI_PIG_TAG);
                pig.equipSaddle(Items.SADDLE.getDefaultInstance(), SoundSource.NEUTRAL);
                OldManMounts.prepare(pig);
                if (!((ServerLevel) world).addFreshEntity(pig)) return net.minecraft.world.InteractionResultHolder.fail(used);
                OldManMounts.track(pig);
                ItemStack controlRod = new ItemStack(Items.CARROT_ON_A_STICK);
                controlRod.set(DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(true));
                if (!player.getAbilities().instabuild) {
                    used.shrink(1);
                    if (used.isEmpty()) {
                        player.setItemInHand(hand, controlRod);
                        return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.SUCCESS, controlRod);
                    }
                }
                org.agmas.noellesroles.utils.RoleUtils.giveOrDropItem(player, controlRod);
                return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.SUCCESS, player.getItemInHand(hand));
            }
            if (!used.is(io.wifi.starrailexpress.index.TMMItems.BLACKOUT))
                return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.PASS, used);
            if (!(player instanceof ServerPlayer sp))
                return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.PASS, used);
            var game = SREGameWorldComponent.KEY.maybeGet(world).orElse(null);
            if (game == null || !game.isRunning()
                    || !VanillaRoleAccess.hasModifiedRole(sp, VanillaModifyDefinitions.NINJA)
                    || !game.isRole(sp, ModRoles.NINJA)) {
                return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.PASS, used);
            }
            if (!PlayerParticipation.isActive(sp) || sp.getCooldowns().isOnCooldown(used.getItem())) {
                return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.FAIL, used);
            }
            int duration = 10 * 20;
            for (var p : world.players()) {
                if (p instanceof ServerPlayer target && PlayerParticipation.isActive(target)) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, duration, 0, false, false, true));
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 0, false, false, true));
                }
            }
            sp.getCooldowns().addCooldown(used.getItem(), 45 * 20);
            if (!sp.getAbilities().instabuild) used.shrink(1);
            return new net.minecraft.world.InteractionResultHolder<>(net.minecraft.world.InteractionResult.SUCCESS, used);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide || !(player instanceof ServerPlayer attacker)
                    || !(entity instanceof ServerPlayer target)) return InteractionResult.PASS;
            if (!PlayerParticipation.isActive(attacker) || !PlayerParticipation.isActive(target))
                return InteractionResult.PASS;
            if (isMercenary(target)) VanillaComponents.MERCENARY.getOrCreate(target).addRetaliate(attacker.getUUID());
            if (isMercenary(attacker) && !canMercenaryAttack(attacker, target)) {
                attacker.displayClientMessage(Component.translatable("message.vanilla_override.mercenary.attack_locked")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            if (isUndeadLord(attacker) && attacker.getItemInHand(hand).is(VanillaItems.BONE_WAND)) {
                if (infectWithBoneWand(attacker, target, attacker.getItemInHand(hand)))
                    return InteractionResult.SUCCESS;
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    /**
     * 原生攻击入口在潜行者默认判定前调用双刀刺杀规则。
     * 支持三阶段突进模式保留二阶段左键刺杀、疯魔 2 秒冷却、普通 10 秒冷却以及主副手独立冷却自动择刀。
     */
    public static boolean handleStalkerLeftClickAttack(ServerPlayer attacker, Entity entity) {
        if (RoleRuntime.inLobby() || !(entity instanceof ServerPlayer victim)) return false;
        if (!isStalker(attacker) || !PlayerParticipation.isActive(victim)) return false;
        if (attacker.hasEffect(org.agmas.noellesroles.init.ModEffects.SAFE_TIME)
                || attacker.hasEffect(org.agmas.noellesroles.init.ModEffects.USED_BANED)) {
            return false;
        }
        if (stalkerPhase(attacker) < 2 && !isStalkerPsychoMode(attacker)) return false;
        ItemStack mainHand = attacker.getMainHandItem();
        ItemStack offHand = attacker.getOffhandItem();
        boolean mainDagger = isStalkerDagger(mainHand);
        boolean offDagger = isStalkerDagger(offHand);
        if (!mainDagger && !offDagger) return false;

        ItemStack chosen = null;
        if (mainDagger && !attacker.getCooldowns().isOnCooldown(mainHand.getItem())) {
            chosen = mainHand;
        } else if (offDagger && !attacker.getCooldowns().isOnCooldown(offHand.getItem())) {
            chosen = offHand;
        }
        if (chosen == null) {
            return true;
        }
        if (isMercenary(victim)) {
            VanillaComponents.MERCENARY.getOrCreate(victim).addRetaliate(attacker.getUUID());
        }
        int cooldownTicks = isStalkerPsychoMode(attacker) ? 40 : 200;
        org.agmas.noellesroles.content.item.StalkerKnifeItem.performDashOnHit(attacker.level(), attacker, victim);
        GameUtils.killPlayer(victim, true, attacker, GameConstants.DeathReasons.STALKER_EXECUTION);
        attacker.getCooldowns().addCooldown(chosen.getItem(), cooldownTicks);
        attacker.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false, false));
        return true;
    }

    public static boolean toggleDelayerMarkOnLook(ServerPlayer player) {
        if (!isDelayer(player)) return false;
        ServerPlayer target = findLookTarget(player);
        if (target != null) {
            return toggleDelayerMark(player, target.getUUID());
        }
        // Show current mark status when not looking at a player
        DelayerComponent component = VanillaComponents.DELAYER.getOrCreate(player);
        UUID current = component.getMarkedTarget();
        if (current != null) {
            ServerPlayer currentTarget = player.getServer().getPlayerList().getPlayer(current);
            if (currentTarget != null) {
                player.displayClientMessage(Component.translatable(
                        "message.vanilla_override.delayer.current_mark", currentTarget.getName().getString()), true);
            } else {
                component.setMarkedTarget(null);
                player.displayClientMessage(Component.translatable("message.vanilla_override.delayer.no_mark"), true);
            }
        } else {
            player.displayClientMessage(Component.translatable("message.vanilla_override.delayer.no_mark"), true);
        }
        return false;
    }

    /** Find the player the given player is looking at within 3 blocks (crosshair precision). */
    private static ServerPlayer findLookTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player || !PlayerParticipation.isActive(other)) continue;
            if (com.habitrain.core.api.role.v3.SkillTargetGuardApi.isServerTargetBlocked(player, other.getUUID())
                    || !io.wifi.starrailexpress.event.AllowPlayerMarked.EVENT.invoker().allowMarked(player, other)) {
                continue;
            }
            double dist = other.distanceToSqr(player);
            if (dist > 3.0D * 3.0D) continue;
            Vec3 toTarget = other.getEyePosition().subtract(eye).normalize();
            double dot = look.dot(toTarget);
            if (dot > 0.85D) return other; // ~32 degree cone — first match wins
        }
        return null;
    }

    public static boolean toggleDelayerMark(ServerPlayer player, UUID targetId) {
        return DelayerRuntime.mark(player, targetId);
    }

    public static boolean useCreeperIgnite(ServerPlayer player) {
        if (!isCreeper(player)) return false;
        CreeperComponent component = VanillaComponents.CREEPER.getOrCreate(player);
        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.maybeGet(player).orElse(null);
        if (!component.isPrimed()) {
            if (shop == null || shop.balance < 300) return false;
            shop.award(-300, LedgerCategory.MODIFIER_EFFECT);
            component.startPrime(CREEPER_MANUAL_FUSE_TICKS, 5.0F, false);
            return true;
        }
        if (shop == null || shop.balance < 75) return false;
        shop.award(-75, LedgerCategory.MODIFIER_EFFECT);
        component.setExplosionRadius(6.0F);
        component.setPrimeTime(1);
        return true;
    }

    public static boolean buyMercenaryShield(ServerPlayer player) {
        return isMercenary(player) && VanillaComponents.MERCENARY.getOrCreate(player).buyShieldLayer();
    }

    public static boolean showMercenaryContractStatus(ServerPlayer player) {
        if (!isMercenary(player)) return false;
        MercenaryComponent component = VanillaComponents.MERCENARY.getOrCreate(player);
        String state = component.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE
                ? "message.vanilla_override.mercenary.active"
                : component.getContractCooldownTicks() > 0
                ? "message.vanilla_override.mercenary.cooldown"
                : "message.vanilla_override.mercenary.idle";
        player.displayClientMessage(Component.translatable(state), true);
        return true;
    }

    public static boolean isActiveMercenaryContract(
            ServerPlayer mercenary, UUID targetId, UUID employerId, UUID pistolHolder) {
        if (!isMercenary(mercenary)) return false;
        MercenaryComponent component = VanillaComponents.MERCENARY.getOrCreate(mercenary);
        return component.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE
                && Objects.equals(component.getContractedTarget(), targetId)
                && Objects.equals(component.getEmployer(), employerId)
                && Objects.equals(targetId, pistolHolder);
    }

    public static int stalkerPhase(ServerPlayer player) {
        if (!isStalker(player)) return 0;
        var comp = org.agmas.noellesroles.component.ModComponents.STALKER.maybeGet(player).orElse(null);
        return comp != null ? comp.phase : 0;
    }

    public static boolean canChargeStalkerDagger(ServerPlayer player) {
        return isStalker(player) && (stalkerPhase(player) >= 2 || isStalkerPsychoMode(player));
    }

    public static void releaseStalkerCharge(ServerPlayer player, ItemStack stack, int usedTicks) {
        if (!isStalker(player) || !isStalkerDagger(stack) || (stalkerPhase(player) < 2 && !isStalkerPsychoMode(player))) return;
        int required = player.isShiftKeyDown() ? 2 : 12;
        if (usedTicks < required || player.getCooldowns().isOnCooldown(stack.getItem())) return;
        HitResult result = RevolverItem.getGunTarget(player);
        if (!(result instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer target)
                || target.distanceToSqr(player) > 5.0D * 5.0D) return;
        // 疯魔模式下刀的冷却减半（30 ticks -> 15 ticks）
        int cooldownTicks = isStalkerPsychoMode(player) ? 15 : 30;
        player.getCooldowns().addCooldown(stack.getItem(), cooldownTicks);
        GameUtils.killPlayer(target, true, player, GameConstants.DeathReasons.STALKER_EXECUTION);
    }

    public static boolean infectWithBoneWand(ServerPlayer owner, ServerPlayer target, ItemStack wand) {
        if (!isUndeadLord(owner) || owner == target
                || !PlayerParticipation.isActive(target)
                || com.habitrain.core.api.role.v3.SkillTargetGuardApi.isServerTargetBlocked(owner, target.getUUID())
                || !io.wifi.starrailexpress.event.AllowPlayerMarked.EVENT.invoker().allowMarked(owner, target)
                || !wand.is(VanillaItems.BONE_WAND)) return false;
        if (!addInfection(owner, target, VanillaModifyDefinitions.BONE_STAFF_INFECTION)) return false;
        wand.hurtAndBreak(1, owner, EquipmentSlot.MAINHAND);
        return true;
    }

    public static boolean placePlagueFog(ServerPlayer owner) {
        return isUndeadLord(owner) && UndeadRuntime.fog(owner);
    }

    public static boolean summonUndead(ServerPlayer owner) {
        return isUndeadLord(owner) && spawnUndead(owner, owner.position(), owner.getName().getString());
    }

    public static boolean activateInfectionAmplifier(ServerPlayer owner) {
        return isUndeadLord(owner) && UndeadRuntime.amplify(owner);
    }

    public static boolean gatherUndead(ServerPlayer owner) {
        return isUndeadLord(owner) && UndeadRuntime.gather(owner);
    }

    public static boolean disableCamera(ServerPlayer player, BlockPos position, ItemStack shears) {
        return DelayerRuntime.disableCamera(player, position, shears);
    }

    public static boolean canPickupFakeRevolver(Player player) {
        if (!(player instanceof ServerPlayer sp) || !PlayerParticipation.isActive(sp)) return false;
        var game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        return game != null && game.isRunning() && game.isKillerTeam(sp) && !game.isNeutralForKiller(sp);
    }

    public static boolean isPickupBlocked(Player player) {
        var game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        return game != null && game.isRunning()
                && player.hasEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(VanillaEffects.PICKUP_BLOCK));
    }

    public static void cleanseLightingArea(ServerPlayer attendant) {
        for (ServerPlayer target : attendant.serverLevel().players()) {
            if (PlayerParticipation.isActive(target) && target.distanceToSqr(attendant) <= 25.0D) {
                target.removeEffect(MobEffects.DARKNESS);
                target.removeEffect(MobEffects.BLINDNESS);
                target.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, false, true));
            }
        }
    }

    private static boolean allowDeath(Player victim, Player killer, ResourceLocation reason) {
        if (!(victim instanceof ServerPlayer dead)) return true;
        DelayerComponent delayer = VanillaComponents.DELAYER.peek(dead);
        if (delayer != null && delayer.isForceEndingTempLife()) return true;
        if (DelayerRuntime.hasDebt(dead) && !ArmorRules.bypassesPsychoArmor(reason)) return false;
        if (isGunReason(reason) && (isDelayer(dead) || isMarkedForDelayerTemporaryLife(dead))) {
            DelayerRuntime.startDebt(dead, isDelayer(dead));
            return false;
        }
        if (isCreeper(dead)) {
            CreeperComponent creeper = VanillaComponents.CREEPER.getOrCreate(dead);
            if (creeper.isPrimed()) return false;
            if (isGunReason(reason)) {
                creeper.startPrime(CREEPER_GUN_FUSE_TICKS, 5.0F, true);
                dead.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CREEPER_GUN_FUSE_TICKS, 1, false, false, true));
                return false;
            }
        }
        if (isMercenary(dead)) {
            MercenaryComponent mercenary = VanillaComponents.MERCENARY.getOrCreate(dead);
            if (mercenary.getShieldLayers() > 0
                    && (killer == null || !Objects.equals(killer.getUUID(), mercenary.getContractedTarget()))
                    && !ArmorRules.isShieldPiercingShot(dead, killer, reason)) {
                mercenary.consumeShieldLayer();
                return false;
            }
        }
        if (killer instanceof ServerPlayer mercenary && isMercenary(mercenary) && !canMercenaryAttack(mercenary, dead)) {
            return false;
        }
        return true;
    }

    private static void onDeathWithKiller(Player victim, Player killer, ResourceLocation reason) {
        if (!(victim instanceof ServerPlayer dead)) return;
        if (killer instanceof ServerPlayer serverKiller && isDelayer(serverKiller)) extendDelayerTime(serverKiller);
        // 原生击杀结算按命中时的目标身份发放奖励。
        if (killer instanceof ServerPlayer serverKiller && isMercenary(serverKiller)) {
            MercenaryComponent contract = VanillaComponents.MERCENARY.getOrCreate(serverKiller);
            if (contract.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE
                    && Objects.equals(contract.getContractedTarget(), dead.getUUID())) {
                org.agmas.noellesroles.game.roles.neutral.mercenary.MercenaryPlayerComponent.KEY.maybeGet(serverKiller)
                        .ifPresent(nativeState -> { nativeState.contractKillCount++; nativeState.sync(); });
                finishMercenaryContract(serverKiller, false, true);
            }
        }
        if (killer instanceof ServerPlayer serverKiller && isStalker(serverKiller)
                && GameConstants.DeathReasons.STALKER_EXECUTION.equals(reason)) {
            var stalker = org.agmas.noellesroles.component.ModComponents.STALKER.maybeGet(serverKiller).orElse(null);
            if (stalker != null) {
                stalker.phase2Kills++;
                if (stalker.phase == 2 && stalker.phase2Kills >= stalker.ph2_kill_need)
                    stalker.checkPhaseAdvance();
                stalker.sync();
            }
        }
        
        // 仇杀客进度触发：检查是否满足平民/警察互杀条件
        if (killer instanceof ServerPlayer serverKiller) {
            checkAndAwardBloodFeudistProgress(dead, serverKiller);
        }
    }
    
    private static void checkAndAwardBloodFeudistProgress(ServerPlayer victim, ServerPlayer killer) {
        if (victim == killer || victim.serverLevel() != killer.serverLevel()) return;
        var game = SREGameWorldComponent.KEY.maybeGet(victim.level()).orElse(null);
        if (game == null || !game.isRunning()) return;
        
        var victimRole = game.getRole(victim);
        var killerRole = game.getRole(killer);
        
        if (victimRole == null || killerRole == null) return;
        
        if (RoleRules.feudistProgress(game.isRunning(), victim.serverLevel() == killer.serverLevel(), victim == killer,
                game.isInnocent(victim) || game.isVigilanteTeam(victim),
                game.isInnocent(killer) || game.isVigilanteTeam(killer)))
            awardBloodFeudistProgress(victim.serverLevel());
    }

    private static void onDeath(Player victim, ResourceLocation reason) {
        if (!(victim instanceof ServerPlayer dead)) return;
        ServerLevel level = dead.serverLevel();
        DelayerRuntime.onDeath(dead);
        // 疯魔中阵亡：趁物品还没被收进尸体/掉在地上，先把疯魔左轮收回，
        // 免得一把带标记的枪留在尸体里。顺带清掉死前就已经丢在地上的那些。
        PsychoRuntime.detach(dead);
        if (FrenzyRevolver.isApplied(dead)) {
            FrenzyRevolver.strip(dead);
            discardDroppedFrenzyRevolvers(level, dead.position(), 8.0);
        }
        for (ServerPlayer player : level.players()) {
            MercenaryComponent contract = VanillaComponents.MERCENARY.peek(player);
            if (contract == null) continue;
            contract.removeRetaliate(dead.getUUID());
            if (player == dead && contract.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE) {
                finishMercenaryContract(player, false, false);
                continue;
            }
        }
        DelayerRuntime.detach(dead);
    }

    private static void onGameTrueStarted(ServerLevel level) {
        clearLevel(level);
        for (ServerPlayer player : level.players()) {
            if (isDelayer(player)) VanillaComponents.DELAYER.getOrCreate(player).init();
            if (isMercenary(player)) VanillaComponents.MERCENARY.getOrCreate(player).init();
            if (isCreeper(player)) VanillaComponents.CREEPER.getOrCreate(player).init();
            if (isStalker(player)) {
                var stalker = org.agmas.noellesroles.component.ModComponents.STALKER.maybeGet(player).orElse(null);
                if (stalker != null) stalker.init();
            }
            if (isMercenary(player) && !player.getInventory().contains(VanillaItems.MERCENARY_CONTRACT.getDefaultInstance())) {
                ItemStack contract = VanillaItems.MERCENARY_CONTRACT.getDefaultInstance();
                org.agmas.noellesroles.utils.RoleUtils.giveOrDropItem(player, contract);
            }
            if (isBloodFeudist(player)) VanillaComponents.BLOOD_FEUDIST.getOrCreate(player).init();
        }
    }

    private static void tickServer(net.minecraft.server.MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            tickLevel(level);
        }
        PsychoRuntime.tick(server);
        DelayerRuntime.tick(server);
        UndeadRuntime.tick(server);

    }

    private static void tickLevel(ServerLevel level) {
        long gameTime = level.getGameTime();

        for (ServerPlayer player : level.players()) {

            tickCreeper(player);
            tickMercenary(player);

            tickStalker(player);
            tickBloodFeudist(player, gameTime);

            tickGlitchRobotCleanse(player);
            tickFrenzyRevolver(player, gameTime);
        }
        tickBloodPickupCheck(level, gameTime);
        OldManMounts.tick(level);
        if (gameTime % 10L == 0L) {
            RedNavyMusicService.refresh(level);
        }
    }

    /**
     * 疯魔左轮的每 tick 不变量。
     *
     * <p>疯魔中：主手必须是疯魔左轮，缺了就补。{@code enforceMainHand} 在主手已经正确时是纯读，
     * 不会每 tick 写槽位或触发同步；判定走 {@link FrenzyRevolver#isFrenzyActive}，
     * 商店购买与 {@code /tmm:game psycho} 两条路径都认。
     *
     * <p>不在疯魔中：只对“被本模组接管过”的玩家做每秒一次的全背包兜底回收，
     * 免得每 tick 扫 36 格。清理挂在这个分支上而不是疯魔分支上——玩家在疯魔中被
     * {@code /forceRole} 换掉角色后疯魔已结束、但接管状态还在，必须靠这里收尾。
     */
    private static void tickFrenzyRevolver(ServerPlayer player, long gameTime) {
        if (!FrenzyRevolver.isApplied(player) && !isModifiedExecutioner(player)) {
            return;
        }
        if (FrenzyRevolver.isFrenzyActive(player)) {
            FrenzyRevolver.enforceMainHand(player);
            return;
        }
        if (gameTime % 20L != 0L) return;
        FrenzyRevolver.strip(player);
    }

    private static void tickCreeper(ServerPlayer player) {
        if (!isCreeper(player)) return;
        CreeperComponent component = VanillaComponents.CREEPER.getOrCreate(player);
        if (!component.isPrimed()) return;
        int left = component.getPrimeTime() - 1;
        component.tickPrime();
        if (left <= 0) detonateCreeper(player, component.getExplosionRadius());
    }

    private static void tickMercenary(ServerPlayer player) {
        boolean active = isMercenary(player);
        MercenaryComponent component = active ? VanillaComponents.MERCENARY.getOrCreate(player)
                : VanillaComponents.MERCENARY.peek(player);
        if (component == null) return;
        if (!active) {
            if (component.getFailStack() > 0) {
                component.resetFailures();
            }
            if (component.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE)
                finishMercenaryContract(player, false, false);
            OwnedRoleEffects.release(player, "mercenary_failure", MobEffects.MOVEMENT_SLOWDOWN);
            return;
        }
        component.tickContractCooldown();
        if (component.getFailStack() > 0)
            OwnedRoleEffects.refresh(player, "mercenary_failure", MobEffects.MOVEMENT_SLOWDOWN, 40, component.getFailStack() - 1);
        if (player.tickCount % 20 == 0) MercenaryNativeState.sync(player);
        if (component.getContractState() != MercenaryComponent.ContractState.TASK_ACTIVE) return;
        ServerPlayer target = component.getContractedTarget() == null ? null
                : player.getServer().getPlayerList().getPlayer(component.getContractedTarget());
        if (target == null || target.serverLevel() != player.serverLevel() || !PlayerParticipation.isActive(target)) {
            finishMercenaryContract(player, false, false);
            return;
        }
        ServerPlayer employer = component.getEmployer() == null ? null
                : player.getServer().getPlayerList().getPlayer(component.getEmployer());
        if (employer == null || employer.serverLevel() != player.serverLevel()) {
            finishMercenaryContract(player, false, false);
            return;
        }
        if (!PlayerParticipation.isActive(employer)) {
            finishMercenaryContract(player, true, false);
            return;
        }
        OwnedRoleEffects.refresh(target, "mercenary:" + player.getUUID(), MobEffects.GLOWING, 30, 0);
    }

    private static void tickStalker(ServerPlayer player) {
        if (!isStalker(player)) return;
        var component = org.agmas.noellesroles.component.ModComponents.STALKER.maybeGet(player).orElse(null);
        if (component == null) return;
        // Native psycho owns expiration, shields and visuals.
        if (component.phase == 1) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, false, false, true));
        } else if (component.phase == 2) {
            player.setSprinting(false);
        } else if (component.phase == 3) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
        }
    }

    private static void tickGlitchRobotCleanse(ServerPlayer player) {
        var game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        if (game == null || !game.isRunning() || !PlayerParticipation.isActive(player)
                || !VanillaRoleAccess.isModified(VanillaModifyDefinitions.GLITCH_ROBOT)) return;
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.NIGHT_VISION_GLASSES)) {
            player.removeEffect(MobEffects.DARKNESS);
            player.removeEffect(MobEffects.BLINDNESS);
        }
    }

    private static void tickBloodFeudist(ServerPlayer player, long gameTime) {
        BloodFeudistComponent component = isBloodFeudist(player)
                ? VanillaComponents.BLOOD_FEUDIST.getOrCreate(player) : null;
        if (component == null || !component.isBenefitsEnabled()) {
            OwnedRoleEffects.release(player, "blood_feudist", MobEffects.MOVEMENT_SPEED);
            OwnedRoleEffects.release(player, "blood_feudist", MobEffects.DIG_SPEED);
            return;
        }
        if (gameTime % 20 != 0) return;
        int progress = component.getProgress();
        if (progress >= 1) OwnedRoleEffects.refresh(player, "blood_feudist", MobEffects.MOVEMENT_SPEED, 30, progress >= 4 ? 1 : 0);
        if (progress >= 2) OwnedRoleEffects.refresh(player, "blood_feudist", MobEffects.DIG_SPEED, 30, 1);
        if (progress >= 5) {
            for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(effect.getEffect());
            }
        }
    }

    private static void tickBloodPickupCheck(ServerLevel level, long gameTime) {
        boolean active = level.players().stream().anyMatch(VanillaRoleService::isBloodFeudist);
        if (!active) { BLOOD_NEXT_CHECK.remove(level); return; }
        long next = BLOOD_NEXT_CHECK.computeIfAbsent(level, ignored -> gameTime + 60L * 20L);
        if (gameTime < next) return;
        BLOOD_NEXT_CHECK.put(level, gameTime + 60L * 20L);
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(level).orElse(null);
        if (game == null || !game.isRunning()) return;
        for (ServerPlayer target : level.players()) {
            if (!PlayerParticipation.isActive(target)) continue;
            if ((game.isInnocent(target) || game.isVigilanteTeam(target)) && level.random.nextBoolean()) {
                target.addEffect(VanillaEffects.pickupBlock(15 * 20));
            }
        }
    }

    private static boolean useMercenaryContract(ServerPlayer player, InteractionHand hand, ServerPlayer clicked) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(VanillaItems.MERCENARY_CONTRACT)) return false;
        if (!PlayerParticipation.isActive(player)
                || player.serverLevel() != clicked.serverLevel()) return false;
        if (isMercenary(clicked)) {
            if (isMercenary(player) || !MercenaryContractItem.isSigned(stack)
                    || !player.getUUID().equals(MercenaryContractItem.getUuid(stack, MercenaryContractItem.EMPLOYER))) return false;
            if (!acceptMercenaryContract(clicked, stack)) return false;
            stack.shrink(1);
            return true;
        }
        var game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        if (isMercenary(player) || game == null || !game.isRunning() || game.getRole(player) == null
                || MercenaryContractItem.isSigned(stack) || clicked == player
                || !PlayerParticipation.isActive(clicked)
                || com.habitrain.core.api.role.v3.SkillTargetGuardApi.isServerTargetBlocked(player, clicked.getUUID())
                || !io.wifi.starrailexpress.event.AllowPlayerMarked.EVENT.invoker().allowMarked(player, clicked)) return false;
        SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.maybeGet(player).orElse(null);
        if (shop == null || shop.balance < 50 || clicked.serverLevel() != player.serverLevel()
                || !PlayerParticipation.isActive(player)) return false;
        shop.award(-50, LedgerCategory.MODIFIER_EFFECT);
        MercenaryContractItem.sign(stack, player.getUUID(), player.getName().getString(),
                clicked.getUUID(), clicked.getName().getString());
        player.displayClientMessage(Component.translatable("message.vanilla_override.mercenary.contract_signed"), true);
        return true;
    }

    private static boolean acceptMercenaryContract(ServerPlayer mercenary, ItemStack contractStack) {
        if (!isMercenary(mercenary)) return false;
        MercenaryComponent component = VanillaComponents.MERCENARY.getOrCreate(mercenary);
        if (component.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE || component.getContractCooldownTicks() > 0) return false;
        UUID employerId = MercenaryContractItem.getUuid(contractStack, MercenaryContractItem.EMPLOYER);
        UUID targetId = MercenaryContractItem.getUuid(contractStack, MercenaryContractItem.TARGET);
        if (employerId == null || targetId == null || employerId.equals(targetId) || targetId.equals(mercenary.getUUID())
                || VanillaComponents.MERCENARY.getOrCreate(mercenary).getContractCooldownTicks() > 0) return false;
        ServerPlayer employer = mercenary.getServer().getPlayerList().getPlayer(employerId);
        ServerPlayer target = mercenary.getServer().getPlayerList().getPlayer(targetId);
        if (employer == null || target == null || !PlayerParticipation.isActive(employer)
                || !PlayerParticipation.isActive(target)
                || com.habitrain.core.api.role.v3.SkillTargetGuardApi.isServerTargetBlocked(mercenary, target.getUUID())
                || !io.wifi.starrailexpress.event.AllowPlayerMarked.EVENT.invoker().allowMarked(mercenary, target)
                || employer.serverLevel() != mercenary.serverLevel() || target.serverLevel() != mercenary.serverLevel()) return false;
        var shop = SREPlayerShopComponent.KEY.maybeGet(mercenary).orElse(null);
        if (shop == null || !io.wifi.starrailexpress.util.SREItemUtils.hasHotbarFreeSlot(target)) return false;
        component.setContractState(MercenaryComponent.ContractState.TASK_ACTIVE);
        component.setContractedTarget(targetId);
        component.setEmployer(employerId);
        component.setEmployed(true);
        component.clearShieldLayers();
        shop.award(50, LedgerCategory.MODIFIER_EFFECT);
        UUID token = UUID.randomUUID();
        component.setPistolToken(token);
        ItemStack pistol = ExecutionerPistolItem.create(mercenary.getUUID(), employerId, employer.getName().getString(), targetId);
        // Contracts have no fixed timeout. Every settlement path reclaims the marked pistol by contract token.
        com.habitrain.core.api.item.BoundItemApi.markTemporaryBound(pistol, Integer.MAX_VALUE);
        CustomData.update(DataComponents.CUSTOM_DATA, pistol, tag -> tag.putUUID(ExecutionerPistolItem.CONTRACT_TOKEN, token));
        org.agmas.noellesroles.utils.RoleUtils.giveOrDropItem(target, pistol); // hotbar capacity validated before any mutation
        MercenaryNativeState.sync(mercenary);
        target.displayClientMessage(Component.translatable("message.vanilla_override.mercenary.target_warning").withStyle(ChatFormatting.RED), true);
        return true;
    }

    public static boolean isContractAttack(Player killer, Player victim) {
        if (!(killer instanceof ServerPlayer mercenary) || !(victim instanceof ServerPlayer target)
                || killer == victim || mercenary.serverLevel() != target.serverLevel()
                || !isMercenary(mercenary)) return false;
        var contract = VanillaComponents.MERCENARY.peek(mercenary);
        return contract != null && contract.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE
                && Objects.equals(contract.getContractedTarget(), target.getUUID());
    }

    private static boolean canMercenaryAttack(ServerPlayer mercenary, ServerPlayer target) {
        MercenaryComponent component = VanillaComponents.MERCENARY.getOrCreate(mercenary);
        return Objects.equals(component.getContractedTarget(), target.getUUID()) || component.getCanRetaliate().contains(target.getUUID());
    }

    private static void finishMercenaryContract(ServerPlayer mercenary, boolean employerDied, boolean succeeded) {
        MercenaryComponent component = VanillaComponents.MERCENARY.getOrCreate(mercenary);
        UUID target = component.getContractedTarget();
        if (target != null) {
            ServerPlayer targetPlayer = mercenary.getServer().getPlayerList().getPlayer(target);
            if (targetPlayer != null) {
                OwnedRoleEffects.release(targetPlayer, "mercenary:" + mercenary.getUUID(), MobEffects.GLOWING);
                removeExecutionerPistols(targetPlayer, mercenary.getUUID());
            }
        }
        for (ServerPlayer holder : mercenary.getServer().getPlayerList().getPlayers())
            removeExecutionerPistols(holder, mercenary.getUUID());
        component.setPistolToken(null);
        component.setContractState(MercenaryComponent.ContractState.IDLE);
        component.setContractedTarget(null);
        component.setEmployer(null);
        component.setEmployed(false);
        component.setContractCooldownTicks(RoleRules.contractCooldown(succeeded));
        component.clearRetaliate();
        if (employerDied) {
            component.addFailStack();
            OwnedRoleEffects.refresh(mercenary, "mercenary_failure", MobEffects.MOVEMENT_SLOWDOWN,
                    40, component.getFailStack() - 1);
        }
        if (succeeded) component.clearShieldLayers();
        MercenaryNativeState.sync(mercenary);
    }

    private static void removeExecutionerPistols(ServerPlayer player, UUID mercenaryId) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(VanillaItems.EXECUTIONER_PISTOL)
                    && Objects.equals(ExecutionerPistolItem.getUuid(stack, ExecutionerPistolItem.MERCENARY_UUID), mercenaryId)) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    private static boolean spawnUndead(ServerPlayer owner, Vec3 position, String name) {
        return isUndeadLord(owner) && UndeadRuntime.spawn(owner, position);
    }

    private static boolean addInfection(ServerPlayer owner, ServerPlayer target, double amount) {
        return owner != target && isUndeadLord(owner) && PlayerParticipation.isActive(target)
                && !isKillerTeam(target) && UndeadRuntime.infect(owner, target, (float) amount);
    }

    private static void detonateCreeper(ServerPlayer creeper, float radius) {
        CreeperComponent component = VanillaComponents.CREEPER.getOrCreate(creeper);
        component.clearPrime();
        ServerLevel level = creeper.serverLevel();
        for (ServerPlayer target : List.copyOf(level.players())) {
            if (target == creeper) continue;
            if (PlayerParticipation.isActive(target) && target.distanceToSqr(creeper) <= radius * radius) {
                GameUtils.killPlayer(target, true, creeper, GameConstants.DeathReasons.SELF_EXPLOSION);
            }
        }
        level.explode(creeper, creeper.getX(), creeper.getY(), creeper.getZ(), radius, Level.ExplosionInteraction.NONE);
        GameUtils.killPlayer(creeper, true, creeper, GameConstants.DeathReasons.SELF_EXPLOSION);
    }

    private static boolean isMarkedForDelayerTemporaryLife(ServerPlayer player) {
        return DelayerRuntime.isMarked(player);
    }

    private static void extendDelayerTime(ServerPlayer player) {
        var time = io.wifi.starrailexpress.cca.SREGameTimeComponent.KEY.maybeGet(player.level()).orElse(null);
        if (time != null) time.addTime(20 * 20);
    }

    private static void awardBloodFeudistProgress(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (!isBloodFeudist(player)) continue;
            BloodFeudistComponent component = VanillaComponents.BLOOD_FEUDIST.getOrCreate(player);
            SREPlayerShopComponent shop = SREPlayerShopComponent.KEY.maybeGet(player).orElse(null);
            if (shop == null) continue;
            int previous = component.getProgress();
            component.addProgress();
            shop.award(100, LedgerCategory.MODIFIER_EFFECT);
            if (previous < 3 && component.getProgress() >= 3) shop.award(150, LedgerCategory.MODIFIER_EFFECT);
        }
    }

    public static boolean toggleBloodFeudistBenefits(ServerPlayer player) {
        if (!isBloodFeudist(player)) return false;
        VanillaComponents.BLOOD_FEUDIST.getOrCreate(player).toggleBenefits();
        return true;
    }

    private static boolean isGunReason(ResourceLocation reason) {
        if (reason == null) return false;
        return reason.equals(GameConstants.DeathReasons.GUN_SHOT)
                || reason.equals(GameConstants.DeathReasons.REVOLVER)
                || reason.equals(GameConstants.DeathReasons.DERRINGER)
                || reason.equals(GameConstants.DeathReasons.SNIPER_RIFLE)
                || reason.equals(GameConstants.DeathReasons.SHORT_SHOTGUN)
                || reason.equals(GameConstants.DeathReasons.PUPPETEER_GUN)
                || reason.equals(GameConstants.DeathReasons.ZERO_ONE_FIVE)
                || reason.equals(GameConstants.DeathReasons.EXECUTE);
    }

    private static boolean isStalkerDagger(ItemStack stack) {
        return stack.is(VanillaItems.STALKER_DAGGER) || stack.is(VanillaItems.STALKER_DAGGER_OFFHAND)
                || stack.is(ModItems.STALKER_KNIFE) || stack.is(ModItems.STALKER_KNIFE_OFFHAND);
    }
    // Creeper stays REPLACE — uses replacement role check
    private static boolean isCreeper(ServerPlayer player) { return ReplacementRoleGuards.isCreeper(player); }
    // Delayer and Creeper are REPLACE — use replacement role check
    private static boolean isDelayer(ServerPlayer player) { return ReplacementRoleGuards.isDelayer(player); }
    // Stalker/Mercenary/UndeadLord/BloodFeudist are MODIFY — check upstream role + isModified
    private static boolean isMercenary(ServerPlayer player) {
        return VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.MERCENARY)
                && PlayerParticipation.isActive(player);
    }
    private static boolean isUndeadLord(ServerPlayer player) {
        return VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.UNDEAD_LORD)
                && PlayerParticipation.isActive(player);
    }
    public static boolean isStalker(ServerPlayer player) {
        return VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.STALKER)
                && PlayerParticipation.isActive(player);
    }
    
    public static boolean isStalkerPsychoMode(ServerPlayer player) {
        if (!isStalker(player)) return false;
        var psycho = io.wifi.starrailexpress.cca.SREPlayerPsychoComponent.KEY.getNullable(player);
        return psycho != null && psycho.getPsychoTicks() > 0;
    }
    
    private static boolean isBloodFeudist(ServerPlayer player) {
        return VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.BLOOD_FEUDIST)
                && PlayerParticipation.isActive(player);
    }
    private static boolean isKillerTeam(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        return game != null && game.isKillerTeam(player);
    }

    /**
     * 玩家是否是“被本模组改造过的刽子手”。服务端事件与 tick 循环共用这一个口径。
     *
     * <p>刻意<b>不</b>检查存活与旁观：死亡、断线、游戏结束这些收尾路径也需要命中，
     * 否则疯魔左轮会留在一个已经不满足存活条件的人身上。需要“还活着”的调用方
     * （比如疯魔判定）自己再叠一层 {@code GameUtils.isPlayerAliveAndSurvival}。
     */
    public static boolean isModifiedExecutioner(Player player) {
        return VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.EXECUTIONER);
    }

    /**
     * 清掉指定位置附近的疯魔左轮掉落物（玩家自己丢的、或死亡时掉出来的）。
     *
     * <p>只扫半径内、且带本模组标记的物品实体，不会碰玩家自己的左轮。
     * 疯魔左轮每次都是 {@code create()} 出来的白板枪，所以万一漏掉一份也只是外观问题，
     * 它回到任何被接管玩家的背包时会被下一次扫描回收。
     */
    private static void discardDroppedFrenzyRevolvers(ServerLevel level, Vec3 center, double radius) {
        var box = new net.minecraft.world.phys.AABB(center, center).inflate(radius);
        for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
            if (FrenzyRevolver.isFrenzyRevolver(item.getItem())) {
                item.discard();
            }
        }
    }

    private static boolean isOldman(ServerPlayer player) {
        return VanillaRoleAccess.hasModifiedRole(player, VanillaModifyDefinitions.OLDMAN);
    }

    public static boolean canSummonOldMan(ServerPlayer player) {
        SREGameWorldComponent game = SREGameWorldComponent.KEY.maybeGet(player.level()).orElse(null);
        return game != null && game.isRunning() && isOldman(player)
                && PlayerParticipation.isActive(player);
    }

    private static void clearPlayerState(ServerPlayer player) {
        PsychoRuntime.detach(player);
        DelayerRuntime.detach(player);
        UndeadRuntime.detach(player);
        OwnedRoleEffects.clear(player);
        if (!DelayerRuntime.hasDebt(player)) VanillaComponents.DELAYER.remove(player);
        var contract = VanillaComponents.MERCENARY.peek(player);
        if (contract != null && contract.getContractState() == MercenaryComponent.ContractState.TASK_ACTIVE)
            finishMercenaryContract(player, false, false);
        VanillaComponents.MERCENARY.remove(player);
        VanillaComponents.CREEPER.remove(player);
        VanillaComponents.UNDEAD_LORD.remove(player);
        VanillaComponents.BLOOD_FEUDIST.remove(player);
        VanillaComponents.INFECTION.remove(player);
        player.removeEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(VanillaEffects.PICKUP_BLOCK));
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(VanillaItems.EXECUTIONER_PISTOL)) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
        // 疯魔中掉线：本事件早于 ServerPlayer#save，在这里收掉疯魔左轮就不会写进存档
        FrenzyRevolver.strip(player);
    }

    private static void clearLevel(ServerLevel level) {
        PsychoRuntime.clear(level);
        DelayerRuntime.clear(level);
        UndeadRuntime.clear(level);
        OldManMounts.clear(level);
        RedNavyMusicService.clearLevel(level);
        BLOOD_NEXT_CHECK.remove(level);

        for (ServerPlayer player : level.players()) {
            OwnedRoleEffects.clear(player);
            VanillaComponents.DELAYER.remove(player);
            VanillaComponents.MERCENARY.remove(player);
            VanillaComponents.CREEPER.remove(player);
            VanillaComponents.UNDEAD_LORD.remove(player);
            if (VanillaRoleAccess.hasAssignedModifiedRole(player, VanillaModifyDefinitions.STALKER)) {
                var stalker = org.agmas.noellesroles.component.ModComponents.STALKER.maybeGet(player).orElse(null);
                if (stalker != null) stalker.clear();
            }
            VanillaComponents.BLOOD_FEUDIST.remove(player);
            VanillaComponents.INFECTION.remove(player);
            player.removeEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(VanillaEffects.PICKUP_BLOCK));
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                if (player.getInventory().getItem(slot).is(VanillaItems.EXECUTIONER_PISTOL)) {
                    player.getInventory().setItem(slot, ItemStack.EMPTY);
                }
            }
            // 回收疯魔左轮并归还原主手物品。
            FrenzyRevolver.strip(player);
        }
    }

}
