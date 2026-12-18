package com.habitrain.vanillaoverride.role;

import com.habitrain.core.api.role.v2.RoleExtensionRegistrar;
import com.habitrain.core.api.role.v2.RoleKey;
import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.definition.ReplacementIdentity;
import com.habitrain.core.api.role.v2.definition.RoleCompatibilityProfile;
import com.habitrain.core.api.role.v2.definition.RoleDefinition;
import com.habitrain.core.api.role.v2.definition.RoleEconomyProfile;
import com.habitrain.core.api.role.v2.definition.RoleFactionProfile;
import com.habitrain.core.api.role.v2.definition.RoleInventoryProfile;
import com.habitrain.core.api.role.v2.definition.RolePresentation;
import com.habitrain.core.api.role.v2.definition.RoleReplacement;
import com.habitrain.core.api.role.v2.definition.RoleSpawnProfile;
import com.habitrain.core.api.role.v2.skill.RoleSkillSpec;
import com.habitrain.vanillaoverride.VanillaOverrideIds;
import com.habitrain.vanillaoverride.book.VanillaRoleBooks;
import com.habitrain.vanillaoverride.component.VanillaComponents;
import com.habitrain.vanillaoverride.event.VanillaRoleService;
import com.habitrain.vanillaoverride.item.VanillaItems;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.game.ShopContent;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Core v2 REPLACE declarations. All builders are submitted from the entrypoint transaction. */
public final class ReplacementDefinitions {
    public static final ResourceLocation CREEPER_ID = VanillaOverrideIds.id("creeper");
    public static final ResourceLocation CREEPER_TARGET = VanillaOverrideIds.bounsRole("creeper");
    public static final ResourceLocation DELAYER_ID = VanillaOverrideIds.id("delayer");
    public static final ResourceLocation DELAYER_TARGET = VanillaOverrideIds.noellesRole("delayer");

    private static final RoleKey CREEPER_KEY = RoleKey.of(CREEPER_ID);
    private static final RoleKey CREEPER_TARGET_KEY = RoleKey.of(CREEPER_TARGET);
    private static final RoleKey DELAYER_KEY = RoleKey.of(DELAYER_ID);
    private static final RoleKey DELAYER_TARGET_KEY = RoleKey.of(DELAYER_TARGET);

    private ReplacementDefinitions() {}

    public static void register(RoleExtensionRegistrar registrar) {
        registrar.replace(RoleReplacement.builder(CREEPER_TARGET_KEY, creeper())
                .identity(ReplacementIdentity.NEW_ID_WITH_ALIAS)
                .entryKey("creeper_replace")
                .build());
        registrar.replace(RoleReplacement.builder(DELAYER_TARGET_KEY, delayer())
                .identity(ReplacementIdentity.NEW_ID_WITH_ALIAS)
                .entryKey("delayer_replace")
                .build());

        // A definition has a fixed presentation color. Keep the deployed rainbow behavior as
        // a v2 overlay so it is evaluated when the live role is resolved.
        registrar.modify(com.habitrain.core.api.role.v2.definition.RolePatch.builder(CREEPER_KEY)
                .entryKey("creeper_color")
                .colorProvider((original, server) -> {
                    long now = System.currentTimeMillis();
                    float hue = (now % 5000L) / 5000.0F;
                    return 0xFF000000 | Mth.hsvToRgb(hue, 1.0F, 1.0F);
                })
                .build());
    }

    private static RoleDefinition creeper() {
        return RoleDefinition.builder(CREEPER_KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFFFF0000)
                        .moodType(SRERole.MoodType.FAKE)
                        .nameKey("role.vanilla_override.creeper.name")
                        .descriptionKey("rolebook.vanilla_override.creeper.full")
                        .simpleDescriptionKey("rolebook.vanilla_override.creeper.simple")
                        .build())
                .faction(RoleFactionProfile.builder().killer().build())
                .spawn(RoleSpawnProfile.builder().defaultMax(1).build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .sparseSlotKey(VanillaComponents.CREEPER)
                        .canSeeCoin(true)
                        .occupiedRoleCount(1)
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(() -> List.of(
                                new io.wifi.starrailexpress.game.KillerKnifeShopEntry(130),
                                new ShopEntry(TMMItems.LOCKPICK.getDefaultInstance(), 130, ShopEntry.Type.TOOL)))
                        .build())
                .skill(RoleSkillSpec.of(RoleSkill.skill(
                        VanillaOverrideIds.id("creeper_primed"),
                        "skill.vanilla_override.creeper.primed",
                        ctx -> VanillaRoleService.useCreeperIgnite(ctx.player())
                ).cooldownSeconds(0).showOnHud(true).build()))
                .book(VanillaRoleBooks.replacement("creeper"))
                .maxSprintTime(Integer.MAX_VALUE)
                .canSeeTime(true)
                .build();
    }

    private static RoleDefinition delayer() {
        return RoleDefinition.builder(DELAYER_KEY)
                .presentation(RolePresentation.builder()
                        .color(0xFF6464C8)
                        .moodType(SRERole.MoodType.FAKE)
                        .nameKey("role.vanilla_override.delayer.name")
                        .descriptionKey("rolebook.vanilla_override.delayer.full")
                        .simpleDescriptionKey("rolebook.vanilla_override.delayer.simple")
                        .build())
                .faction(RoleFactionProfile.builder().killer().build())
                .spawn(RoleSpawnProfile.builder().defaultMax(1).build())
                .compatibility(RoleCompatibilityProfile.builder()
                        .sparseSlotKey(VanillaComponents.DELAYER)
                        .canSeeCoin(true)
                        .occupiedRoleCount(1)
                        .build())
                .economy(RoleEconomyProfile.builder()
                        .live(() -> {
                            List<ShopEntry> out = new ArrayList<>();
                            for (ShopEntry entry : ShopContent.getDefaultKnifeEntries()) {
                                if (entry.stack().is(TMMItems.KNIFE)
                                        && !(entry instanceof io.wifi.starrailexpress.game.KillerKnifeShopEntry)) {
                                    out.add(new io.wifi.starrailexpress.game.KillerKnifeShopEntry(entry.price()));
                                } else {
                                    out.add(entry);
                                }
                            }
                            out.add(new ShopEntry(VanillaItems.CAMERA_SHEARS.getDefaultInstance(), 60, ShopEntry.Type.TOOL));
                            return out;
                        })
                        .build())
                .skill(RoleSkillSpec.of(RoleSkill.skill(
                        VanillaOverrideIds.id("delayer_mark"),
                        "skill.vanilla_override.delayer.mark",
                        ctx -> {
                            if (!(ctx.player() instanceof net.minecraft.server.level.ServerPlayer player)) return false;
                            java.util.UUID targetId = ctx.target();
                            return targetId == null
                                    ? VanillaRoleService.toggleDelayerMarkOnLook(player)
                                    : VanillaRoleService.toggleDelayerMark(player, targetId);
                        }
                ).withTarget().cooldownSeconds(60).showOnHud(true).build()))
                .book(VanillaRoleBooks.replacement("delayer"))
                .maxSprintTime(Integer.MAX_VALUE)
                .canSeeTime(true)
                .build();
    }
}
