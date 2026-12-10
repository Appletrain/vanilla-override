package com.habitrain.vanillaoverride.book;

import com.habitrain.core.api.role.v2.book.RoleBookContent;
import com.habitrain.core.api.role.v2.book.RoleBookPage;
import net.minecraft.network.chat.Component;

public final class VanillaRoleBooks {
    private VanillaRoleBooks() {}

    public static Component detailedDescription(String roleId) {
        return Component.translatable("rolebook.vanilla_override." + roleId + ".full");
    }

    public static Component simpleDescription(String roleId) {
        return Component.translatable("rolebook.vanilla_override." + roleId + ".simple");
    }

    /** Complete v2 REPLACE book content. Pages are provider-owned and defensively copied by Core. */
    public static RoleBookContent replacement(String roleId) {
        return RoleBookContent.of(
                RoleBookPage.of(
                        Component.translatable("rolebook.vanilla_override." + roleId + ".title"),
                        detailedDescription(roleId)),
                RoleBookPage.of(
                        Component.translatable("rolebook.vanilla_override.appendix.title"),
                        simpleDescription(roleId)));
    }

    public static RoleBookPage translatableAppendix(String translationKey) {
        return RoleBookPage.of(
                Component.translatable("rolebook.vanilla_override.appendix.title"),
                Component.translatable(translationKey));
    }
}
