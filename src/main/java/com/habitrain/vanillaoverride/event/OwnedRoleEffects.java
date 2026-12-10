package com.habitrain.vanillaoverride.event;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Short provider effects are removed only while their observed instance/duration still belongs to us. */
final class OwnedRoleEffects {
    private record Key(UUID player, Holder<MobEffect> effect) {}
    private static final class Owned {
        final Set<String> sources = new HashSet<>();
        MobEffectInstance instance;
        long expires;
        int amplifier;
    }
    private static final Map<Key, Owned> OWNED = new HashMap<>();
    private OwnedRoleEffects() {}

    static void refresh(ServerPlayer player, String source, Holder<MobEffect> effect, int duration, int amplifier) {
        Key key = new Key(player.getUUID(), effect);
        Owned owned = OWNED.computeIfAbsent(key, ignored -> new Owned());
        owned.sources.add(source);
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && !ours(player, current, owned)) return;
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, true));
        owned.instance = player.getEffect(effect);
        if (owned.instance != null) {
            owned.expires = player.level().getGameTime() + owned.instance.getDuration();
            owned.amplifier = owned.instance.getAmplifier();
        }
    }

    private static boolean ours(ServerPlayer player, MobEffectInstance current, Owned owned) {
        return current != null && EffectOwnership.matches(current, owned.instance,
                current.getDuration(), owned.expires - player.level().getGameTime(),
                current.getAmplifier(), owned.amplifier);
    }

    static void release(ServerPlayer player, String source, Holder<MobEffect> effect) {
        Key key = new Key(player.getUUID(), effect);
        Owned owned = OWNED.get(key);
        if (owned == null) return;
        owned.sources.remove(source);
        if (!owned.sources.isEmpty()) return;
        if (ours(player, player.getEffect(effect), owned)) player.removeEffect(effect);
        OWNED.remove(key);
    }

    static void clear(ServerPlayer player) {
        for (Key key : Set.copyOf(OWNED.keySet())) {
            if (!key.player.equals(player.getUUID())) continue;
            Owned owned = OWNED.remove(key);
            if (ours(player, player.getEffect(key.effect), owned)) player.removeEffect(key.effect);
        }
    }
    static void clear() { OWNED.clear(); }
}
