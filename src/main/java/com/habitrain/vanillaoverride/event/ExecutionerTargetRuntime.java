package com.habitrain.vanillaoverride.event;

import com.habitrain.vanillaoverride.item.FrenzyRevolver;
import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.game.roles.killer.executioner.ExecutionerPlayerComponent;
import org.agmas.noellesroles.game.roles.killer.executioner.ShootingFrenzyPlayerComponent;

/** Scopes the upstream target restriction, reassignment and reward to a real kill attempt. */
public final class ExecutionerTargetRuntime {
    private record Attempt(Player killer, Player victim, boolean target) {}
    private static final ThreadLocal<Attempt> ATTEMPT = new ThreadLocal<>();
    private ExecutionerTargetRuntime() {}

    public static boolean isTargetKill(Player killer, Player victim) {
        Attempt attempt = ATTEMPT.get();
        return attempt != null && attempt.killer == killer && attempt.victim == victim && attempt.target;
    }

    public static void scoped(Player victim, Player killer, Runnable upstream) {
        if (!(killer instanceof ServerPlayer sp) || !VanillaRoleService.isModifiedExecutioner(sp)) {
            upstream.run();
            return;
        }
        var executioner = ExecutionerPlayerComponent.KEY.maybeGet(sp).orElse(null);
        var frenzy = ShootingFrenzyPlayerComponent.KEY.maybeGet(sp).orElse(null);
        if (executioner == null || frenzy == null) return;
        var target = executioner.target;
        boolean targetShot = victim != null && victim.getUUID().equals(target);
        if (!targetShot && !FrenzyRevolver.isFrenzyActive(sp)) return;
        Attempt previous = ATTEMPT.get();
        boolean previousFrenzy = frenzy.inFrenzy;
        ATTEMPT.set(new Attempt(killer, victim, targetShot));
        // Native confirmation reassigns before checking target. Preserve only its target exemption,
        // leaving forceDeath false and every normal death/shield event in the original call.
        frenzy.inFrenzy = true;
        try { upstream.run(); }
        finally {
            // A normal death callback may already have stopped frenzy. Never resurrect it.
            frenzy.inFrenzy = RoleRules.retainFrenzy(previousFrenzy, frenzy.inFrenzy,
                    FrenzyRevolver.isFrenzyActive(sp));
            if (victim != null && GameUtils.isPlayerAliveAndSurvival(victim)
                    && VanillaRoleService.isModifiedExecutioner(sp)) {
                executioner.target = target;
                executioner.sync();
            }
            if (previous == null) ATTEMPT.remove(); else ATTEMPT.set(previous);
        }
    }

    public static void kill(Player victim, boolean body, Player killer, ResourceLocation reason) {
        GameUtils.killPlayer(victim, body, killer, reason);
    }
}
