package com.habitrain.vanillaoverride.item;

import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.VanillaOverrideMod;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.agmas.noellesroles.game.roles.killer.executioner.ShootingFrenzyPlayerComponent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 刽子手“疯魔左轮”：疯魔期间手持的那把独立左轮。
 *
 * <p>残月的 {@code startFrenzy()} 只是往主手塞一把普通 {@code TMMItems.REVOLVER}，
 * 和玩家自己的手枪完全同款——既看不出区别，主手已经有枪时还会被直接顶掉。
 * 本模组改成：把玩家原本主手的武器原样收进背包（不掉落、不复制），主手换成
 * 带自定义名称、且打了本模组标记的“疯魔左轮”。标记用于疯魔结束后精确回收，
 * 免得玩家用改名的方式把普通左轮混进来。
 *
 * <p>枪的物品本体仍然是 {@code TMMItems.REVOLVER}，所以开火、伤害、掉枪、
 * 目标限制等残月逻辑一视同仁；冷却由 {@code VanillaRoleService} 的
 * {@code OnRevolverUsed} 监听器在疯魔期间固定为 75 tick（3.75 秒）。
 *
 * <p>装备不是“购买时换一次”而是一条<b>每 tick 的不变量</b>：只要判定为疯魔中，
 * 主手就必须是疯魔左轮（见 {@link #enforceMainHand}）。这样即便玩家把它丢在地上、
 * 塞进箱子或按 F 换到副手，下一个 tick 也会自动回到手里。
 */
public final class FrenzyRevolver {

    /** 打在 {@code minecraft:custom_data} 上的标记，用于精确识别本模组发出的疯魔左轮。 */
    private static final String MARKER = "vanilla_override_frenzy_revolver";
    /** 上游 5.0.0 {@code ShootingFrenzyPlayerComponent} 为空手/非枪手发放的临时疯魔左轮标记。 */
    private static final String UPSTREAM_FRENZY_MARKER = "sre_frenzy_temp_gun";

    /**
     * 本次疯魔已被本模组接管的玩家。
     *
     * <p>两个用途：区分「首次装备」与「不变量修复」（首次要丢弃残月刚塞进来的东西，
     * 修复则必须保住主手那件），以及门控全背包扫描——没被接管过的玩家不必每秒扫一遍。
     */
    private static final Set<UUID> APPLIED = ConcurrentHashMap.newKeySet();

    private FrenzyRevolver() {}

    public static ItemStack create() {
        ItemStack stack = TMMItems.REVOLVER.getDefaultInstance();
        stack.set(DataComponents.CUSTOM_NAME,
                Component.translatable("item.vanilla_override.frenzy_revolver"));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(MARKER, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static boolean isFrenzyRevolver(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(TMMItems.REVOLVER)) return false;
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getBoolean(MARKER);
    }

    public static boolean isUpstreamFrenzyGun(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getBoolean(UPSTREAM_FRENZY_MARKER);
    }

    /**
     * 双向疯魔判定：残月的射击狂热组件，<b>或</b>通用的精神病状态（{@code psychoTicks > 0}），
     * 两条路径都认。
     *
     * <p>只看 {@code ShootingFrenzyPlayerComponent.inFrenzy} 是不够的：那个字段只有本模组
     * 商店购买那一条路径会置位，走 {@code /tmm:game psycho}、地图道具或别的模组进入疯魔时
     * 它一直是 false，于是换枪和免掉枪规则会整条漏掉——这正是“疯魔了打人还掉枪”的原因。
     */
    public static boolean isFrenzyActive(Player player) {
        if (!(player instanceof ServerPlayer sp)) return false;
        if (!VanillaRoleService.isModifiedExecutioner(sp)) return false;
        if (!GameUtils.isPlayerAliveAndSurvival(sp)) return false;
        var nativeFrenzy = ShootingFrenzyPlayerComponent.KEY.maybeGet(sp).orElse(null);
        if (nativeFrenzy == null) return false;
        if (nativeFrenzy.inFrenzy) return true;
        SREPlayerPsychoComponent psycho = SREPlayerPsychoComponent.KEY.maybeGet(sp).orElse(null);
        return psycho != null && psycho.getPsychoTicks() > 0;
    }

    /** Appearance/cleanup predicate only. A marker never authorizes firing or killing. */
    public static boolean holdsFrenzyRevolver(Player player) {
        return player != null && isFrenzyRevolver(player.getMainHandItem());
    }

    /** 这个玩家是否正处于（或刚结束）一次由本模组接管过的疯魔。 */
    public static boolean isApplied(Player player) {
        return APPLIED.contains(player.getUUID());
    }

    /** 忘掉接管状态。疯魔结束、死亡、断线、游戏结束时都要调。 */
    public static void clearApplied() { APPLIED.clear(); }

    public static void forget(Player player) {
        APPLIED.remove(player.getUUID());
    }

    /**
     * {@code stopPsycho()} 结束疯魔时会执行
     * {@code MCItemsUtils.clearItem(player, role.getPsychoItem())}，而刽子手的
     * {@code getPsychoItem()} 返回的正是 {@code TMMItems.REVOLVER}。
     *
     * <p>那个方法按背包索引从 0 往上删<b>第一把</b>匹配的物品——删掉的是玩家自己买的那把
     * （被我们收进背包、索引更低），而不是主手的疯魔左轮。所以对“改造过的刽子手 + 左轮”
     * 这个组合，必须把整个调用接管掉、改成按标记精确回收，并且<b>绝不回落到原逻辑</b>。
     *
     * <p>校验 {@code item} 不是多余的：结束时清哪个物品由 {@code role.getPsychoItem()} 决定，
     * 不校验就会把别的职业（无职业时是球棒）的清理一起接管。
     */
    public static boolean shouldHijackPsychoItemRemoval(Player player, Item item) {
        return item == TMMItems.REVOLVER && (isApplied(player)
                || com.habitrain.vanillaoverride.role.VanillaRoleAccess.hasAssignedModifiedRole(player,
                    com.habitrain.vanillaoverride.modify.VanillaModifyDefinitions.EXECUTIONER));
    }

    /** 商店购买路径的“立即首次装备”，免得要多等一个 tick 才换手。 */
    public static void equipNow(ServerPlayer player) {
        syncEquipment(player);
    }

    /**
     * 每 tick 的幂等不变量：主手必须是疯魔左轮。
     *
     * <p>判据是<b>可观测状态</b>（主手是不是疯魔左轮）而不是“我有没有执行过装备”，
     * 所以重复调用、tick 顺序、与残月自身的抢手逻辑冲突都不会造成重复装备；
     * 主手已经是疯魔左轮时这里是纯读，不写任何槽位、不触发同步。
     *
     * <p>背包里已经有疯魔左轮时走<b>非破坏性</b>路径：只改选中槽位，一个物品都不动。
     * 只有它真的不在快捷栏里（被丢掉、塞进箱子、按 F 换到副手）才退回
     * {@link #syncEquipment} 重建一把——那条路要腾空主手再收纳原物，是唯一有可能
     * 碰到玩家自己物品的分支，能不走就不走。
     */
    public static void enforceMainHand(ServerPlayer player) {
        if (isFrenzyRevolver(player.getMainHandItem())) return;
        int slot = findHotbarFrenzyRevolver(player);
        if (slot >= 0) {
            selectHotbarSlot(player, slot);
            return;
        }
        syncEquipment(player);
    }

    /** 在快捷栏（前 {@code getSelectionSize()} 格）里找疯魔左轮，返回槽位号；没有则 -1。 */
    private static int findHotbarFrenzyRevolver(ServerPlayer player) {
        var inventory = player.getInventory();
        int slots = Math.min(Inventory.getSelectionSize(), inventory.getContainerSize());
        for (int slot = 0; slot < slots; slot++) {
            if (isFrenzyRevolver(inventory.getItem(slot))) return slot;
        }
        return -1;
    }

    /**
     * 只改“选中槽位”，不搬运任何物品。
     *
     * <p>1.21.1 的 {@code ServerPlayer} 与 {@code Inventory} 都没有
     * {@code setSelectedSlot} 之类的 API，只能直接写 {@code Inventory#selected}。
     * 服务端改完还必须补一个 {@link ClientboundSetCarriedItemPacket}：选中槽是客户端
     * 本地状态，不发这个包的话玩家看到的手、以及随后发出的开火包里的目标，
     * 都还停在旧槽位上。
     */
    private static void selectHotbarSlot(ServerPlayer player, int slot) {
        player.getInventory().selected = slot;
        player.connection.send(new ClientboundSetCarriedItemPacket(slot));
    }

    /**
     * 疯魔结束后的回收：删掉所有带标记的疯魔左轮并忘掉接管状态，返回回收数量。
     *
     * <p>幂等——删的是“所有带标记的”，重复调用第二次返回 0。
     * <b>只能在“不在疯魔中”时调用</b>，否则会把正在用的那把也删掉（{@link #syncEquipment}
     * 是在疯魔中调的，它紧接着会补一把新的，所以不受这条限制）。
     */
    public static int strip(Player player) {
        int removed = removeLingering(player);
        forget(player);
        return removed;
    }

    /**
     * 回收背包与副手里的疯魔左轮，返回回收数量。
     *
     * <p><b>疯魔期间调用也会连带删掉主手那把</b>（主手槽位也属于
     * {@code Player#getInventory()}），调用方必须紧接着补一把新的；
     * 疯魔结束后调用则是纯清理。
     */
    public static int removeLingering(Player player) {
        int removed = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (isFrenzyRevolver(item) || isUpstreamFrenzyGun(item)) {
                inventory.setItem(slot, ItemStack.EMPTY);
                removed++;
            }
        }
        if (player.containerMenu != null) {
            ItemStack carried = player.containerMenu.getCarried();
            if (isFrenzyRevolver(carried) || isUpstreamFrenzyGun(carried)) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
                removed++;
            }
        }
        return removed;
    }

    /**
     * 把主手换成疯魔左轮，同时把“玩家自己的东西”安全收进背包。
     *
     * <p>要保管的可能是两件，来源不同：
     * <ul>
     *   <li>{@code stash} —— 进疯魔前手里的那件。商店路径下残月已经写过
     *       {@code savedMainhandItem}，以它为准；通用路径（{@code /tmm:game psycho} 等）
     *       从来不写这个字段，只能在首次应用时拿当前主手顶上。</li>
     *   <li>{@code rescue} —— 修复路径下主手那件。玩家按 F 换手会把副手物品换到主手
     *       （{@code swapItemWithOffhand} 不走 {@code setSelectedSlot}，残月的快捷栏锁拦不住），
     *       不救的话这里会直接覆盖式销毁它。只在 {@code !first} 时启用，
     *       免得变成通用路径白送枪的洗白通道。</li>
     * </ul>
     *
     * <p>两件都由 {@link #keep} 收进<b>背包</b>（9..35）而不是快捷栏：残月的
     * {@code SREPlayerPsychoComponent.clientTick()} 每 tick 都会把选中槽强制切到快捷栏里
     * 第一把 {@code TMMItems.REVOLVER}（只扫前 9 格），而玩家自己买的左轮物品本体与疯魔
     * 左轮相同——留在快捷栏里就会被当成“精神病道具”抢过去选中。
     */
    private static void syncEquipment(ServerPlayer player) {
        var frenzy = ShootingFrenzyPlayerComponent.KEY.maybeGet(player).orElse(null);
        if (!(frenzy instanceof com.habitrain.vanillaoverride.mixin.ShootingFrenzyAccessor saved)) return;

        boolean first = APPLIED.add(player.getUUID());
        if (first) {
            // 「买疯魔时刻的那一刻，手枪冷却立刻刷新一次」。
            // 残月的冷却记在 Item 上（TMMItems.REVOLVER），而疯魔左轮物品本体相同，
            // 上一枪残留的 15 秒冷却会原封不动压在它身上，表现就是“刚进疯魔却打不出枪”。
            // 只在首次装备时清：不然每次修复主手不变量都会顺手抹掉疯魔左轮自己的
            // 3.75 秒冷却，等于疯魔期间无冷却连射。
            player.getCooldowns().removeCooldown(TMMItems.REVOLVER);
        }
        ItemStack hand = player.getMainHandItem();

        ItemStack stash = saved.vanillaOverride$getSavedMainhand();
        // Transfer ownership before changing inventory; native stop cannot copy it a second time.
        saved.vanillaOverride$setSavedMainhand(ItemStack.EMPTY);
        saved.vanillaOverride$setSavedMainhandSlot(-1);
        if (FrenzyInventoryRules.preserveInitialHand(first,
                stash.isEmpty(), isFrenzyRevolver(hand), isUpstreamFrenzyGun(hand))) {
            stash = hand.copy();
        }
        ItemStack rescue = (!first && !hand.isEmpty() && !isFrenzyRevolver(hand) && !isUpstreamFrenzyGun(hand))
                ? hand.copy()
                : ItemStack.EMPTY;

        // 先把散落的疯魔左轮收干净（按 F 换手会留一把在副手）
        removeLingering(player);

        // 顺序关键：先腾空选中槽位，后面的 add() 才一定能塞进背包的最低空槽
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        keep(player, stash);
        keep(player, rescue);
        // 无条件清空：那件物品已经由我们保管了，不清的话 stopFrenzy() 会把它再复制回主手，
        // 凭空多出一把。
        player.setItemInHand(InteractionHand.MAIN_HAND, create());
    }

    /**
     * 收进背包，背包满则掉在脚下。
     *
     * <p><b>优先塞进背包（9..35），不碰快捷栏</b>：残月的
     * {@code SREPlayerPsychoComponent.clientTick()} 每 tick 都会把选中槽强制切到快捷栏里
     * 第一把 {@code TMMItems.REVOLVER}，而它只扫前 {@code getSelectionSize()} 格。
     * 疯魔左轮与玩家自己买的左轮物品本体相同，玩家的枪只要落进快捷栏就会在疯魔期间
     * 被那个锁抢过去选中——表现就是“疯魔中切成了普通左轮”。放进背包就绕开了扫描范围。
     *
     * <p>背包满时只掉落玩家原有物品，不占快捷栏，也不写护甲/副手槽。
     */
    private static void keep(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack kept = stack.copy();
        if (storeInBackpack(player, kept)) return;
        player.drop(kept, false);
    }

    /** 找背包（快捷栏之后的那些槽位）里的空位放进去；没有空位返回 false。 */
    private static boolean storeInBackpack(ServerPlayer player, ItemStack stack) {
        var inventory = player.getInventory();
        for (int slot = Inventory.getSelectionSize(); slot < FrenzyInventoryRules.backpackEnd(inventory.getContainerSize()); slot++) {
            if (!inventory.getItem(slot).isEmpty()) continue;
            inventory.setItem(slot, stack.copy());
            return true;
        }
        return false;
    }

}
