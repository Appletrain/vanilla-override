package com.habitrain.vanillaoverride.modify;

import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.contract.economy.EconomyEvents.LedgerCategory;

import com.habitrain.core.api.role.v3.RoleBindings;
import com.habitrain.core.api.role.v3.RoleKey;
import com.habitrain.core.api.role.v3.book.RoleBookPatch;
import com.habitrain.core.api.role.v3.definition.RolePatch;
import com.habitrain.core.api.role.v3.skill.RoleSkillPatch;
import com.habitrain.core.api.role.v3.skill.RoleSkillSpec;
import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.book.VanillaRoleBooks;
import com.habitrain.vanillaoverride.event.VanillaEvents;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import com.habitrain.vanillaoverride.item.VanillaItems;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.SREItemUtils;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.PotionContents;
import org.agmas.noellesroles.game.roles.innocence.attendant.AttendantHandler;
import org.agmas.noellesroles.game.roles.killer.executioner.ExecutionerPlayerComponent;
import org.agmas.noellesroles.init.ModItems;
import org.agmas.noellesroles.utils.RoleUtils;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VanillaModifyDefinitions {
    public static final ResourceLocation OLDMAN = VanillaOverrideIds.noellesRole("oldman");
    public static final ResourceLocation EXAMPLER = VanillaOverrideIds.noellesRole("exampler");
    public static final ResourceLocation EXECUTIONER = VanillaOverrideIds.noellesRole("executioner");
    public static final ResourceLocation ATTENDANT = VanillaOverrideIds.noellesRole("attendant");
    public static final ResourceLocation GLITCH_ROBOT = VanillaOverrideIds.noellesRole("glitch_robot");
    public static final ResourceLocation SHADOW_GUARD = VanillaOverrideIds.portRole("shadow_guard");
    public static final ResourceLocation BETTER_VIGILANTE = VanillaOverrideIds.noellesRole("better_vigilante");
    public static final ResourceLocation NINJA = VanillaOverrideIds.noellesRole("ninja");
    public static final ResourceLocation WIND_YAOSE = VanillaOverrideIds.noellesRole("wind_yaose");
    public static final ResourceLocation GAMBLER = VanillaOverrideIds.noellesRole("gambler");
    public static final ResourceLocation PATROLLER = VanillaOverrideIds.noellesRole("patroller");
    public static final ResourceLocation STALKER = VanillaOverrideIds.noellesRole("stalker");
    public static final ResourceLocation DELAYER = VanillaOverrideIds.id("delayer");
    public static final ResourceLocation MERCENARY = VanillaOverrideIds.noellesRole("mercenary");
    public static final int BONE_STAFF_INFECTION = 35;
    public static final ResourceLocation UNDEAD_LORD = VanillaOverrideIds.noellesRole("undead_lord");
    public static final ResourceLocation BLOOD_FEUDIST = VanillaOverrideIds.noellesRole("blood_feudist");

    private static final ResourceLocation ATTENDANT_LIGHT =
            ResourceLocation.fromNamespaceAndPath("starrailexpress", "attendant_light");

    private VanillaModifyDefinitions() {
    }

    public static void register(RoleBindings registrar) {
        registerOldMan(registrar);
        registerExampler(registrar);
        registerExecutioner(registrar);
        registerAttendant(registrar);
        registerGlitchRobot(registrar);
        registerShadowGuard(registrar);
        registerBetterVigilante(registrar);
        registerNinja(registrar);
        registerWindYaose(registrar);
        registerGambler(registrar);
        registerPatroller(registrar);
        registerStalkerModify(registrar); // 重新启用潜行者修改
        registerDelayerModify(registrar); // 添加滞时鬼修改
        registerMercenaryModify(registrar);
        registerUndeadLordModify(registrar);
        registerBloodFeudistModify(registrar);
    }

    private static RolePatch.Builder base(
            String key,
            String displayName,
            String summary,
            ResourceLocation target,
            String bookKey
    ) {
        return RolePatch.builder(RoleKey.of(target))
                .entryKey(key)
                .descriptionPatch((original, baseline) ->
                        Component.translatable("rolebook.vanilla_override." + bookKey + ".full"))
                .simpleDescriptionPatch((original, baseline) ->
                        Component.translatable("rolebook.vanilla_override." + bookKey + ".simple"))
                .book(RoleBookPatch.append(VanillaRoleBooks.translatableAppendix(
                        "rolebook.vanilla_override." + bookKey + ".appendix")));
    }

    private static RoleSkillSpec skill(RoleSkill.Definition definition) {
        return RoleSkillSpec.of(definition);
    }

    private static void registerOldMan(RoleBindings registrar) {
        registrar.modify(base(
                "oldman_complete",
                "老人调整",
                "轮椅: 0.1%千里驹, 10%十三小猪召唤器",
                OLDMAN,
                "oldman"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>(resolvedEntries);
            for (int i = 0; i < out.size(); i++) {
                ShopEntry entry = out.get(i);
                if (!entry.stack().is(ModItems.WHEELCHAIR)) continue;
                ShopEntry plainWheelchair = new ShopEntry(entry.stack().copy(), entry.price(), entry.type());
                out.set(i, new com.habitrain.vanillaoverride.event.PricedShopEntry(entry, entry.price()) {
                    @Override
                    public boolean onBuy(@NotNull Player player) {
                        // Bypass upstream RoleShopHandler's 20% unnamed carrot-on-a-stick replacement
                        // easter egg so wheelchair purchase always grants the wheelchair before rolling
                        // vanilla-override's 0.1% Kili / 10% Thirteen Pig summoners.
                        if (!plainWheelchair.onBuy(player)) return false;
                        float roll = player.getRandom().nextFloat();
                        if (roll < 0.001f) {
                            org.agmas.noellesroles.utils.RoleUtils.giveOrDropItem(
                                    player, VanillaItems.KILI_SUMMONER.getDefaultInstance());
                        } else if (roll < 0.101f) {
                            ItemStack pigStick = new ItemStack(Items.CARROT_ON_A_STICK);
                            pigStick.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                                    Component.translatable("item.vanilla_override.pig_summoner"));
                            net.minecraft.nbt.CompoundTag marker = new net.minecraft.nbt.CompoundTag();
                            marker.putBoolean("vanilla_override_pig_summoner", true);
                            pigStick.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                                    net.minecraft.world.item.component.CustomData.of(marker));
                            org.agmas.noellesroles.utils.RoleUtils.giveOrDropItem(player, pigStick);
                        }
                        return true;
                    }
                });
            }
            return out;
        }).build());
    }

    private static void registerExampler(RoleBindings registrar) {
        registrar.modify(base(
                "exampler_complete",
                "小镇做题家调整",
                "3点能量换1张狂暴体验券并清零能量；凭券购买疯魔；做题失败免死费：杀手与杀手中立50金币，其余阵营200金币",
                EXAMPLER,
                "exampler"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            for (ShopEntry entry : resolvedEntries) {
                if (!entry.stack().is(TMMItems.PSYCHO_MODE)) {
                    out.add(entry);
                    continue;
                }
                // 狂暴体验券就是带自定义名称/描述的 PSYCHO_MODE 物品：
                // 必须持有体验券才能购买一次疯魔，购买时消耗一张
                out.add(new ShopEntry(entry.stack().copy(), entry.price(), entry.type()) {
                    @Override
                    public boolean canBuy(@NotNull Player player) {
                        if (!super.canBuy(player)) return false;
                        if (SREItemUtils.countItem(player, TMMItems.PSYCHO_MODE) <= 0) {
                            setFailedMessage(Component.translatable(
                                    "itemstack.exampler.shop.psychoitem.item_lore.1"));
                            return false;
                        }
                        return true;
                    }

                    @Override
                    public boolean onBuy(@NotNull Player player) {
                        if (SREItemUtils.countItem(player, TMMItems.PSYCHO_MODE) <= 0) return false;
                        boolean activated = io.wifi.starrailexpress.cca.SREPlayerShopComponent
                                .usePsychoMode(player);
                        if (activated) SREItemUtils.clearItem(player, TMMItems.PSYCHO_MODE, 1);
                        return activated;
                    }
                });
            }
            return out;
        }).build());
    }

    private static void registerExecutioner(RoleBindings registrar) {
        registrar.modify(base(
                "executioner_complete",
                "刽子手调整",
                "5金币重选目标；疯魔325金币且枪械3.75秒冷却、随意击杀不掉枪；打中目标不掉枪、打中他人掉枪；击杀目标至少150金币；商店含100金币熄灯",
                EXECUTIONER,
                "executioner"
        ).skills(RoleSkillPatch.replaceAll(skill(RoleSkill.skill(
                        VanillaOverrideIds.id("executioner_retarget"),
                        "skill.vanilla_override.executioner.retarget",
                        ctx -> retargetExecutioner(ctx.player())
                ).cooldownSeconds(0).showOnHud(true).build()))).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            out.add(new ShopEntry(TMMItems.PSYCHO_MODE.getDefaultInstance(), 325, ShopEntry.Type.WEAPON) {
                @Override
                public boolean onBuy(@NotNull Player player) {
                    // 必须走残月自己的“射击狂热”：只有它会置位精神病状态
                    if (!canBuy(player) || !(player instanceof ServerPlayer sp)) return false;
                    var frenzy = org.agmas.noellesroles.game.roles.killer.executioner
                            .ShootingFrenzyPlayerComponent.KEY.maybeGet(sp).orElse(null);
                    if (frenzy == null) return false;
                    if (!frenzy.startFrenzy()) return false;
                    sp.getCooldowns().addCooldown(TMMItems.PSYCHO_MODE,
                            GameConstants.ITEM_COOLDOWNS.getOrDefault(TMMItems.PSYCHO_MODE, 0));

                    return true;
                }
                @Override
                public boolean canBuy(@NotNull Player player) {
                    if (!super.canBuy(player)) return false;
                    // 双向判定：走 /tmm:game psycho 等通用路径进入疯魔时也不能重复购买
                    return com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasModifiedRole(player, EXECUTIONER)
                            && PlayerParticipation.isActive(player)
                            && !player.getCooldowns().isOnCooldown(TMMItems.PSYCHO_MODE)
                            && !FrenzyRevolver.isFrenzyActive(player);
                }
            });
            out.add(new io.wifi.starrailexpress.game.KillerKnifeShopEntry(150));
            out.add(new ShopEntry(TMMItems.REVOLVER.getDefaultInstance(), 150, ShopEntry.Type.WEAPON));
            // 100 金币熄灯：全场 20 秒黑暗，个人冷却 90 秒
            out.add(new ShopEntry(TMMItems.BLACKOUT.getDefaultInstance(), 100, ShopEntry.Type.TOOL) {
                @Override
                public boolean onBuy(@NotNull Player player) {
                    boolean ok = io.wifi.starrailexpress.cca.SREPlayerShopComponent.useBlackout(player);
                    if (ok) player.getCooldowns().addCooldown(TMMItems.BLACKOUT, 90 * 20);
                    return ok;
                }
            });
            out.add(new ShopEntry(TMMItems.LOCKPICK.getDefaultInstance(), 50, ShopEntry.Type.TOOL));
            return out;
        }).build());
    }

    private static void registerAttendant(RoleBindings registrar) {
        registrar.modify(base(
                "attendant_complete",
                "乘务员调整",
                "保留60秒冷却和开灯；同时净化周围5格并给予夜视",
                ATTENDANT,
                "attendant"
        ).skills(RoleSkillPatch.replaceMatchingIds(skill(RoleSkill.skill(
                        ATTENDANT_LIGHT,
                        "skill.noellesroles.attendant.light",
                        ctx -> {
                            AttendantHandler.openLight(ctx.player());
                            VanillaEvents.cleanseLightingArea(ctx.player());
                            return true;
                        }
                ).cooldownSeconds(60).showOnHud(true).build()))).build());
    }

    private static void registerGlitchRobot(RoleBindings registrar) {
        registrar.modify(base(
                "glitch_robot_complete",
                "故障机器人调整",
                "任何玩家佩戴可转移夜视眼镜时持续净化黑暗和失明",
                GLITCH_ROBOT,
                "glitch_robot"
        ).build());
    }

    private static void registerShadowGuard(RoleBindings registrar) {
        registrar.modify(base(
                "shadow_guard_complete",
                "暗卫说明补全",
                "补全黑暗或失明触发、20秒窗口、夜视与击退木锄机制",
                SHADOW_GUARD,
                "shadow_guard"
        ).build());
    }

    private static boolean retargetExecutioner(ServerPlayer player) {
        var shop = io.wifi.starrailexpress.cca.SREPlayerShopComponent.KEY.maybeGet(player).orElse(null);
        if (shop == null || !VanillaRoleService.isModifiedExecutioner(player) || shop.balance < 5) {
            player.displayClientMessage(
                    Component.translatable("message.vanilla_override.executioner.insufficient")
                            .withStyle(ChatFormatting.RED),
                    true
            );
            return false;
        }

        ExecutionerPlayerComponent component = ExecutionerPlayerComponent.KEY.maybeGet(player).orElse(null);
        if (component == null || !component.assignRandomTarget(true)) {
            player.displayClientMessage(
                    Component.translatable("message.vanilla_override.executioner.no_target")
                            .withStyle(ChatFormatting.RED),
                    true
            );
            return false;
        }

        shop.award(-5, LedgerCategory.MODIFIER_EFFECT);
        player.displayClientMessage(
                Component.translatable("message.vanilla_override.executioner.retargeted")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return true;
    }

    private static void registerBetterVigilante(RoleBindings registrar) {
        registrar.modify(base(
                "better_vigilante_music",
                "红海军调整",
                "最后防线激活时播放红海军专属音乐",
                BETTER_VIGILANTE,
                "better_vigilante"
        ).build());
    }

    private static void registerNinja(RoleBindings registrar) {
        registrar.modify(base(
                "ninja_discount",
                "忍者调整",
                "苦无100金币，手里剑225金币，撬锁器50金币，熄灯10秒/冷却45秒独立计时",
                NINJA,
                "ninja"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            for (ShopEntry entry : resolvedEntries) {
                if (entry.stack().is(ModItems.NINJA_KNIFE)) {
                    out.add(new ShopEntry(entry.stack().copy(), 100, entry.type()));
                } else if (entry.stack().is(ModItems.NINJA_SHURIKEN)) {
                    out.add(new ShopEntry(entry.stack().copy(), 225, entry.type()));
                } else if (entry.stack().is(TMMItems.BLACKOUT)) {
                    // 保留上游商品行为；实际技能时间由本模组的运行时钩子调整。
                    out.add(entry);
                } else if (entry.stack().is(TMMItems.LOCKPICK)) {
                    out.add(new ShopEntry(entry.stack().copy(), 50, entry.type()));
                } else {
                    out.add(entry);
                }
            }
            return out;
        }).build());
    }

    private static void registerWindYaose(RoleBindings registrar) {
        registrar.modify(base(
                "wind_yaose_potion",
                "风精灵调整",
                "商店新增喷溅型隐身药水(45秒, 250金币)",
                WIND_YAOSE,
                "wind_yaose"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>(resolvedEntries);
            ItemStack invisPotion = new ItemStack(Items.SPLASH_POTION);
            // 只保留自定义效果：若带 Potions.INVISIBILITY 基底，喝下会叠上原版 3:00 隐身
            invisPotion.set(DataComponents.POTION_CONTENTS,
                    new PotionContents(Optional.empty(), Optional.empty(),
                            List.of(new MobEffectInstance(MobEffects.INVISIBILITY, 45 * 20, 0, false, false, true))));
            out.add(new ShopEntry(invisPotion, 250, ShopEntry.Type.TOOL));
            return out;
        }).build());
    }

    private static void registerGambler(RoleBindings registrar) {
        registrar.modify(base(
                "gambler_price",
                "赌徒调整",
                "一次性手枪价格从500降至400金币",
                GAMBLER,
                "gambler"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            for (ShopEntry entry : resolvedEntries) {
                if (entry.stack().is(ModItems.ONCE_REVOLVER)) {
                    out.add(new ShopEntry(entry.stack().copy(), 400, entry.type()));
                } else {
                    out.add(entry);
                }
            }
            return out;
        }).build());
    }

    private static void registerStalkerModify(RoleBindings registrar) {
        registrar.modify(base(
                "stalker_mechanics",
                "潜行者调整",
                "一阶段观察人群，二阶段主副手刀与疯魔商店；普通/疯魔冲刺冷却40/35刻，默认小键盘0；左键刀冷却10秒/2秒；三阶段永久保留",
                STALKER,
                "stalker"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            for (ShopEntry entry : resolvedEntries) {
                if (entry.stack().is(TMMItems.PSYCHO_MODE)) continue;
                if (entry.stack().getItem() instanceof org.agmas.noellesroles.content.item.StalkerKnifeItem) {
                    out.add(new ShopEntry(entry.stack().copy(), 325, ShopEntry.Type.WEAPON) {
                        @Override public boolean canDisplay(Player player) { return stalkerShopPhase(player) >= 2; }
                        @Override public boolean canBuy(Player player) {
                            return player instanceof ServerPlayer sp && VanillaRoleService.isStalker(sp)
                                    && hasMoney(player, this) && canDisplay(player) && super.canBuy(player)
                                    && !(player.getOffhandItem().getItem() instanceof io.wifi.starrailexpress.content.item.KnifeItem);
                        }
                        @Override public boolean onBuy(Player player) {
                            if (!canBuy(player)) return false;
                            player.setItemInHand(InteractionHand.OFF_HAND, ModItems.STALKER_KNIFE_OFFHAND.getDefaultInstance());
                            return true;
                        }
                    });
                } else out.add(entry);
            }
            out.add(new ShopEntry(TMMItems.PSYCHO_MODE.getDefaultInstance(), 375, ShopEntry.Type.WEAPON) {
                @Override public boolean canDisplay(Player player) { return stalkerShopPhase(player) >= 2; }
                @Override public boolean canBuy(Player player) {
                    if (!(player instanceof ServerPlayer sp) || !VanillaRoleService.isStalker(sp)
                            || !hasMoney(player, this) || !canDisplay(player) || !super.canBuy(player)
                            || player.getCooldowns().isOnCooldown(TMMItems.PSYCHO_MODE)) return false;
                    var psycho = io.wifi.starrailexpress.cca.SREPlayerPsychoComponent.KEY.maybeGet(player).orElse(null);
                    return psycho != null && psycho.getPsychoTicks() <= 0;
                }
                @Override public boolean onBuy(Player player) {
                    if (!canBuy(player)) return false;
                    var psycho = io.wifi.starrailexpress.cca.SREPlayerPsychoComponent.KEY.maybeGet(player).orElse(null);
                    if (psycho == null || !io.wifi.starrailexpress.cca.SREPlayerShopComponent.usePsychoMode(player)) return false;
                    psycho.sync();
                    player.getCooldowns().addCooldown(TMMItems.PSYCHO_MODE, 240 * 20);
                    player.displayClientMessage(Component.translatable("message.vanilla_override.stalker.psycho_mode_activated"), true);
                    return true;
                }
            });
            return out;
        }).build());
    }

    private static boolean hasMoney(Player player, ShopEntry entry) {
        var shop = io.wifi.starrailexpress.cca.SREPlayerShopComponent.KEY.maybeGet(player).orElse(null);
        return shop != null && shop.balance >= io.wifi.starrailexpress.cca.DynamicShopComponent.KEY
                .maybeGet(player).map(dynamic -> dynamic.effectivePrice(entry)).orElse(entry.price());
    }

    private static int stalkerShopPhase(Player player) {
        var component = org.agmas.noellesroles.component.ModComponents.STALKER.maybeGet(player).orElse(null);
        return component == null ? 0 : component.phase;
    }

    private static void registerDelayerModify(RoleBindings registrar) {
        registrar.modify(RolePatch.builder(RoleKey.of(DELAYER))
                .entryKey("delayer_mechanics")
                .shopTransform((original, server, resolvedEntries) -> {
                    List<ShopEntry> out = new ArrayList<>();
                    boolean hasShears = false;
                    for (ShopEntry entry : resolvedEntries) {
                        if (entry.stack().is(VanillaItems.CAMERA_SHEARS)) {
                            hasShears = true;
                        }
                        if (entry.stack().is(TMMItems.KNIFE)
                                && !(entry instanceof io.wifi.starrailexpress.game.KillerKnifeShopEntry)) {
                            out.add(new io.wifi.starrailexpress.game.KillerKnifeShopEntry(entry.price()));
                        } else {
                            out.add(entry);
                        }
                    }
                    if (!hasShears) {
                        out.add(new ShopEntry(VanillaItems.CAMERA_SHEARS.getDefaultInstance(), 60, ShopEntry.Type.TOOL));
                    }
                    return out;
                })
                .build());
    }

    private static void registerMercenaryModify(RoleBindings registrar) {
        registrar.modify(base(
                "mercenary_mechanics",
                "雇佣兵调整",
                "中立杀手：契约、护盾、处刑手枪，旧版刀",
                MERCENARY,
                "mercenary"
        ).flagsPatch((role, server, out) -> {
            out.isNeutrals = true;
            out.isNeutralForKiller = true;
            out.isInnocent = false;
            out.canUseKiller = true;
        }).defaultItemsPatch((role, original) -> List.of(VanillaItems.HARMLESS_REVOLVER.getDefaultInstance(),
                VanillaItems.MERCENARY_CONTRACT.getDefaultInstance()))
        .skills(RoleSkillPatch.replaceAll(skill(RoleSkill.skill(
                VanillaOverrideIds.id("mercenary_contract"), "skill.vanilla_override.mercenary.contract",
                ctx -> VanillaRoleService.showMercenaryContractStatus(ctx.player())).showOnHud(true).build())))
        .shopTransform((original, server, resolvedEntries) -> List.of(
            new io.wifi.starrailexpress.game.KillerKnifeShopEntry(150),
            new ShopEntry(VanillaItems.MERCENARY_CONTRACT.getDefaultInstance(), 0, ShopEntry.Type.TOOL),
            new ShopEntry(VanillaItems.MERCENARY_SHIELD.getDefaultInstance(), 100, ShopEntry.Type.TOOL) {
                @Override public boolean canBuy(Player player) {
                    return super.canBuy(player) && player instanceof ServerPlayer sp
                            && com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasModifiedRole(sp, MERCENARY)
                            && com.habitrain.vanillaoverride.component.VanillaComponents.MERCENARY.getOrCreate(sp).getShieldLayers() == 0
                            && com.habitrain.vanillaoverride.component.VanillaComponents.MERCENARY.getOrCreate(sp).getContractState()
                                != com.habitrain.vanillaoverride.component.MercenaryComponent.ContractState.TASK_ACTIVE;
                }
                @Override public boolean onBuy(Player player) {
                    return canBuy(player) && VanillaRoleService.buyMercenaryShield((ServerPlayer) player);
                }
            }
        )).build());
    }

    private static void registerUndeadLordModify(RoleBindings registrar) {
        registrar.modify(base(
                "undead_lord_mechanics",
                "亡灵之主调整",
                "半价商店，骨杖感染，亡灵召唤，召集技能，旧版刀",
                UNDEAD_LORD,
                "undead_lord"
        ).skills(RoleSkillPatch.append(skill(RoleSkill.skill(
                VanillaOverrideIds.id("undead_gather"), "skill.vanilla_override.undead_lord.gather",
                ctx -> VanillaRoleService.gatherUndead(ctx.player())).showOnHud(true).build())))
        .shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            for (ShopEntry entry : resolvedEntries) {
                if (entry.stack().is(VanillaItems.FAKE_REVOLVER) || entry.stack().is(ModItems.FAKE_REVOLVER)) {
                    continue;
                }
                out.add(new com.habitrain.vanillaoverride.event.PricedShopEntry(entry, com.habitrain.vanillaoverride.event.RoleRules.halfPrice(entry.price())));
            }
            return out;
        }).build());
    }

    private static void registerBloodFeudistModify(RoleBindings registrar) {
        registrar.modify(base(
                "blood_feudist_mechanics",
                "仇杀客调整",
                "进度系统，效果开关，假左轮，拾取障碍药水(末影之眼)100金币/30秒效果/60秒冷却，疯魔模式275金币/90秒冷却",
                BLOOD_FEUDIST,
                "blood_feudist"
        ).skills(RoleSkillPatch.replaceAll(skill(RoleSkill.skill(
                VanillaOverrideIds.id("blood_feudist_toggle"), "skill.vanilla_override.blood_feudist.toggle",
                ctx -> VanillaRoleService.toggleBloodFeudistBenefits(ctx.player())).showOnHud(true).build())))
        .shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            out.add(new ShopEntry(VanillaItems.FAKE_REVOLVER.getDefaultInstance(), 50, ShopEntry.Type.WEAPON));
            for (ShopEntry entry : resolvedEntries) {
                if (entry.stack().is(TMMItems.PSYCHO_MODE)) {
                    out.add(new ShopEntry(entry.stack().copy(), 275, entry.type()) {
                        @Override
                        public boolean onBuy(@NotNull Player player) {
                            return canBuy(player) && entry.onBuy(player);
                        }
                        @Override
                        public boolean canBuy(@NotNull Player player) {
                            if (!com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasModifiedRole(player, BLOOD_FEUDIST)
                                    || !PlayerParticipation.isActive(player)
                                    || !super.canBuy(player) || !entry.canBuy(player)) return false;
                            var pc = io.wifi.starrailexpress.cca.SREPlayerPsychoComponent.KEY.maybeGet(player).orElse(null);
                            return pc != null && pc.psychoTicks <= 0;
                        }
                    });
                } else {
                    out.add(entry);
                }
            }
            // 添加拾取障碍物品到商店
            out.add(new ShopEntry(new ItemStack(VanillaItems.PICKUP_BLOCK), 100, ShopEntry.Type.TOOL) {
                @Override
                public boolean onBuy(@NotNull Player player) {
                    return com.habitrain.vanillaoverride.item.PickupBlockItem.activate(player);
                }
            });
            return out;
        }).build());
    }

    private static void registerPatroller(RoleBindings registrar) {
        registrar.modify(base(
                "patroller_price",
                "巡警调整",
                "左轮手枪价格从325降至275金币",
                PATROLLER,
                "patroller"
        ).shopTransform((original, server, resolvedEntries) -> {
            List<ShopEntry> out = new ArrayList<>();
            for (ShopEntry entry : resolvedEntries) {
                if (entry.stack().is(TMMItems.REVOLVER)) {
                    out.add(new ShopEntry(entry.stack().copy(), 275, entry.type()));
                } else {
                    out.add(entry);
                }
            }
            return out;
        }).build());
    }

}
