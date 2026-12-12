package com.habitrain.vanillaoverride.mixin;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.game.roles.killer.executioner.ShootingFrenzyPlayerComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 适配上游 5.0.0 {@code ShootingFrenzyPlayerComponent#cleanupFrenzyItems()}：
 * 一旦本次疯魔由 {@link FrenzyRevolver} 接管，结束/清理时统一按标记精确回收临时枪并清空槽位快照，
 * 防止上游还原逻辑覆盖玩家自有左轮或重复发放旧主手物品。
 */
@Mixin(ShootingFrenzyPlayerComponent.class)
public abstract class FrenzyStopRestoreMixin {

    @Shadow
    @Final
    private Player player;

    @Shadow
    private ItemStack savedMainhandItem;

    @Shadow
    private int savedMainhandSlot;

    @Inject(method = "cleanupFrenzyItems", at = @At("HEAD"), cancellable = true)
    private void vanillaOverride$cleanupManagedFrenzyItems(CallbackInfo ci) {
        if (this.player == null || this.player.level().isClientSide()) return;
        if (!FrenzyRevolver.isApplied(this.player)) return;
        this.savedMainhandItem = ItemStack.EMPTY;
        this.savedMainhandSlot = -1;
        FrenzyRevolver.removeLingering(this.player);
        ci.cancel();
    }
}
