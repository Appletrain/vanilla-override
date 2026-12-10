package com.habitrain.vanillaoverride.net;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Server-snapshot authorization and success-only commit for a bound, single-use pistol. */
final class PistolAuthority {
    record Shot(UUID shooter, UUID holder, UUID mercenary, UUID employer, UUID victim,
                UUID token, UUID activeToken, boolean shooterLive, boolean mercenaryLive,
                boolean victimLive, boolean sameDimension, boolean activeContract,
                boolean heldAndReady, double distanceSquared, boolean aimed) {}

    private PistolAuthority() {}

    static boolean allows(Shot shot) {
        return shot.shooterLive && shot.mercenaryLive && shot.victimLive && shot.sameDimension
                && shot.activeContract && shot.heldAndReady && shot.aimed
                && shot.shooter != null && shot.shooter.equals(shot.holder)
                && shot.mercenary != null && shot.employer != null && shot.victim != null
                && !shot.shooter.equals(shot.victim)
                && (shot.victim.equals(shot.mercenary) || shot.victim.equals(shot.employer))
                && shot.token != null && Objects.equals(shot.token, shot.activeToken)
                && Double.isFinite(shot.distanceSquared) && shot.distanceSquared >= 0 && shot.distanceSquared < 900;
    }

    static boolean fire(Shot shot, Runnable normalDeath, BooleanSupplier stillAlive, Runnable consume) {
        if (!allows(shot)) return false;
        normalDeath.run();
        if (stillAlive.getAsBoolean()) return false;
        consume.run();
        return true;
    }
}
