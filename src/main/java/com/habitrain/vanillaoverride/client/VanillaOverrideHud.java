package com.habitrain.vanillaoverride.client;

import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.client.RoleClientExtensionEntrypoint;
import com.habitrain.core.api.role.v2.client.RoleClientExtensionRegistrar;
import com.habitrain.core.api.role.v2.client.RoleHudWidget;
import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.component.DelayerComponent;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Core v2 client declaration for the Delayer mark widget. */
public final class VanillaOverrideHud implements RoleClientExtensionEntrypoint {
    private static final ResourceLocation DELAYER_ID = VanillaOverrideIds.id("delayer");
    private static final RoleKey DELAYER = RoleKey.of(DELAYER_ID);

    @Override
    public void register(RoleClientExtensionRegistrar registrar) {
        if (!io.wifi.starrailexpress.game.ProductionBalance.enabled()) return;
        registrar.hudWidget(
                VanillaOverrideIds.id("delayer_mark"),
                "delayer_replace",
                DELAYER,
                this::renderDelayerMark);
    }

    private void renderDelayerMark(int width, int height, float tickDelta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.isSpectator() || client.level == null || client.options.hideGui) return;
        var game = io.wifi.starrailexpress.cca.SREGameWorldComponent.KEY.maybeGet(client.level).orElse(null);
        if (game == null || !game.isRunning() || game.getRole(client.player) == null
                || !DELAYER_ID.equals(game.getRole(client.player).getIdentifier())) return;

        DelayerComponent component = VanillaComponents.DELAYER.peek(client.player);
        if (component == null) return;
        UUID markedId = component.getMarkedTarget();
        String markText;
        if (markedId != null) {
            String name = null;
            if (client.getConnection() != null) {
                var info = client.getConnection().getPlayerInfo(markedId);
                if (info != null) name = info.getProfile().getName();
            }
            markText = net.minecraft.network.chat.Component.translatable(
                    name != null ? "hud.vanilla_override.delayer.mark" : "hud.vanilla_override.delayer.offline",
                    name != null ? name : "").getString();
        } else {
            markText = net.minecraft.network.chat.Component.translatable("hud.vanilla_override.delayer.none").getString();
        }

        GuiGraphics graphics = new GuiGraphics(client, client.renderBuffers().bufferSource());
        try {
            int x = width - client.font.width(markText) - 4;
            int y = height - 32;
            graphics.drawString(client.font, markText, x, y, 0xFFFFFF);
        } finally {
            graphics.flush();
        }
    }
}
