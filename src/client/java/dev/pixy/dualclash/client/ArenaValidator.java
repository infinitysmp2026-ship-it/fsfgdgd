package dev.pixy.dualclash.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class ArenaValidator {
    /** Returns null when the lane is flat and clear. */
    static String check(Level level, Vec3 anchor, Vec3 axis, float half) {
        Vec3 right = new Vec3(-axis.z, 0, axis.x);
        double far = Math.max(half, dev.pixy.dualclash.timeline.Choreography.finalDefenderU(half) + 2);
        for (double u = -half - 1; u <= far; u += 0.5) {
            for (double w = -2; w <= 2; w += 0.5) {
                BlockPos feet = BlockPos.containing(anchor.add(axis.scale(u)).add(right.scale(w)).add(0, 0.1, 0));
                if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP))
                    return "Arena floor is uneven or missing at " + feet.below().toShortString();
                for (int h = 0; h < 5; h++) {
                    BlockPos p = feet.above(h);
                    if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                            || !level.getFluidState(p).isEmpty())
                        return "Something is in the way at " + p.toShortString();
                }
            }
        }
        return null;
    }
}
