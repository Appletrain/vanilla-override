package com.habitrain.vanillaoverride.event;

import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Reprices the resolved offer without replacing native purchase, display or failure behavior. */
public class PricedShopEntry extends ShopEntry {
    private final ShopEntry delegate;
    public PricedShopEntry(ShopEntry delegate, int price) {
        super(delegate.stack().copy(), price, delegate.type(), delegate.currency(), delegate.weight());
        this.delegate = delegate;
    }
    @Override public boolean canDisplay(Player player) { return delegate.canDisplay(player); }
    @Override public boolean canBuy(Player player) { return delegate.canBuy(player); }
    @Override public boolean onBuy(Player player) { return delegate.onBuy(player); }
    @Override public boolean isSafeTime(Player player) { return delegate.isSafeTime(player); }
    @Override public Component getFailedMessage() { return delegate.getFailedMessage(); }
    @Override public void setFailedMessage(Component message) { delegate.setFailedMessage(message); }
}
