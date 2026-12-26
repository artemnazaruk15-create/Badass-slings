package com.artem.sling;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

public class Collide {

  /**
   * Looks from "from" to "to" for the first block or (if wanted) entity.
   * Own implementation because the vanilla throwable ignores the first entity it meets.
   */
  public static RayTraceResult trace(World world, Entity self, Vec3d from, Vec3d to, boolean entities, Entity ignore) {

    RayTraceResult best = world.rayTraceBlocks(from, to, false, true, false);
    Vec3d end = (best != null) ? best.hitVec : to;

    if (!entities) {
      return best;
    }

    AxisAlignedBB box = new AxisAlignedBB(from.x, from.y, from.z, end.x, end.y, end.z).grow(1.0);
    List<Entity> list = world.getEntitiesWithinAABBExcludingEntity(self, box);
    double bestDist = from.squareDistanceTo(end);
    Entity bestEntity = null;
    Vec3d bestVec = null;

    for (Entity e : list) {

      if (e == ignore || e.isDead || !e.canBeCollidedWith()) {
        continue;
      }

      AxisAlignedBB bb = e.getEntityBoundingBox().grow(0.3);
      RayTraceResult r = bb.calculateIntercept(from, end);
      boolean inside = bb.contains(from);

      if (r == null && !inside) {
        continue;
      }

      Vec3d at = inside ? from : r.hitVec;
      double d = from.squareDistanceTo(at);

      if (d <= bestDist) {
        bestDist = d;
        bestEntity = e;
        bestVec = at;
      }
    }

    if (bestEntity != null) {
      RayTraceResult result = new RayTraceResult(bestEntity, bestVec);
      return result;
    }

    return best;
  }
}
