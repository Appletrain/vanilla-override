package com.habitrain.vanillaoverride.mixin;

import net.minecraft.world.item.ItemStack;
import org.agmas.noellesroles.game.roles.killer.executioner.ShootingFrenzyPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ShootingFrenzyPlayerComponent.class)
public interface ShootingFrenzyAccessor {
    @Accessor("savedMainhandItem") ItemStack vanillaOverride$getSavedMainhand();
    @Accessor("savedMainhandItem") void vanillaOverride$setSavedMainhand(ItemStack value);
    @Accessor("savedMainhandSlot") void vanillaOverride$setSavedMainhandSlot(int value);
}
