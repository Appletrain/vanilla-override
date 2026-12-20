package com.habitrain.vanillaoverride.event;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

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
        MobEffectInstance previous;
        long started;
    }
    private static final Map<Key, Owned> OWNED = new HashMap<>();
    private OwnedRoleEffects() {}

    static void boostSpeed(ServerPlayer player, String source, int duration) {
        var speed = MobEffects.MOVEMENT_SPEED;
        var current = player.getEffect(speed);
        if (current == null) {
            refresh(player, source, speed, duration, 0);
            return;
        }
        int amplifier = current.getAmplifier() + 1;
        var previous = new MobEffectInstance(current);
        if (!player.addEffect(new MobEffectInstance(speed, duration, amplifier, false, false, true))) return;
        var owned = new Owned();
        owned.previous = previous;
        owned.started = player.level().getGameTime();
        owned.expires = owned.started + duration;
        owned.amplifier = amplifier;
        owned.instance = player.getEffect(speed);
        owned.sources.add(source);
        OWNED.put(new Key(player.getUUID(), speed), owned);
    }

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

    private static void removeOwned(ServerPlayer player, Holder<MobEffect> effect, Owned owned) {
        if (!ours(player, player.getEffect(effect), owned)) return;
        player.removeEffect(effect);
        // Vanilla normally restores weaker effects on expiry. Early cleanup must do the same.
        var prior = owned.previous;
        if (prior == null) return;
        int left = prior.isInfiniteDuration() ? -1
                : prior.getDuration() - (int) (player.level().getGameTime() - owned.started);
        if (left > 0 || prior.isInfiniteDuration()) {
            player.addEffect(new MobEffectInstance(effect, left, prior.getAmplifier(),
                    prior.isAmbient(), prior.isVisible(), prior.showIcon()));
        }
    }

    static void release(ServerPlayer player, String source, Holder<MobEffect> effect) {
        Key key = new Key(player.getUUID(), effect);
        Owned owned = OWNED.get(key);
        if (owned == null) return;
        owned.sources.remove(source);
        if (!owned.sources.isEmpty()) return;
        removeOwned(player, effect, owned);
        OWNED.remove(key);
    }

    static void clear(ServerPlayer player) {
        for (Key key : Set.copyOf(OWNED.keySet())) {
            if (!key.player.equals(player.getUUID())) continue;
            Owned owned = OWNED.remove(key);
            removeOwned(player, key.effect, owned);
        }
    }
    static void clear() { OWNED.clear(); }
}
