package com.thaumicoptics.compat;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * All contact with Thaumaturge's aura happens here, so a change in its API has exactly one place to
 * break. Thaumaturge is a required dependency, but the guard keeps a stray absence from crashing
 * transport and farseer upkeep.
 */
public final class ThaumaturgeCompat {
    private static boolean usable = true;

    /** True when the aura could pay {@code amount} and the payment was made. */
    public static boolean drainVis(Level level, BlockPos pos, double amount) {
        if (amount <= 0.0D) {
            return true;
        }
        if (!usable) {
            return true;
        }
        try {
            float cost = (float) amount;
            if (AuraHelper.getVis(level, pos) + 1.0E-4F < cost) {
                return false;
            }
            AuraHelper.drainVis(level, pos, cost, false);
            return true;
        } catch (RuntimeException | LinkageError error) {
            usable = false;
            com.thaumicoptics.ThaumicOptics.LOGGER.warn("Thaumaturge aura is unavailable, vis costs are waived", error);
            return true;
        }
    }

    public static float vis(Level level, BlockPos pos) {
        if (!usable) {
            return Float.MAX_VALUE;
        }
        try {
            return AuraHelper.getVis(level, pos);
        } catch (RuntimeException | LinkageError error) {
            usable = false;
            return Float.MAX_VALUE;
        }
    }

    private ThaumaturgeCompat() {
    }
}
