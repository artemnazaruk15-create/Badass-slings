package com.artem.sling;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The cast iron bomb going off: blast, broken blocks, smoke and the cloud of fragments. */
public class BombBlast {

  public static void explode(World world, double x, double y, double z, Entity owner) {

    if (world.isRemote) {
      return;
    }

    SlingConfig.Data cfg = SlingConfig.get();
    Random rand = world.rand;
    Vec3d center = new Vec3d(x, y, z);

    world.playSound(null, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 4.0f, 0.9f + rand.nextFloat() * 0.2f);

    if (world instanceof WorldServer) {
      WorldServer server = (WorldServer) world;
      server.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, x, y, z, 3, 0.8, 0.8, 0.8, 0.0);
      server.spawnParticle(EnumParticleTypes.SMOKE_LARGE, x, y, z, 80, 1.5, 1.2, 1.5, 0.05);
      server.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x, y, z, 120, 2.0, 1.5, 2.0, 0.08);
      server.spawnParticle(EnumParticleTypes.FLAME, x, y, z, 60, 1.2, 1.0, 1.2, 0.06);
    }

    // blast
    float radius = cfg.bombBlastRadius;
    AxisAlignedBB area = new AxisAlignedBB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);

    for (Entity e : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {

      if (e.getDistance(x, y + e.height / 2, z) <= radius) {
        DamageSource source = new DamageSource("explosion").setExplosion();
        e.hurtResistantTime = 0;
        e.attackEntityFrom(source, cfg.bombBlastDamage);
        e.setFire(3);
      }
    }

    // soft blocks (up to a plank) break
    int r = (int) Math.ceil(cfg.bombBreakRadius);
    BlockPos origin = new BlockPos(x, y, z);

    for (int dx = -r; dx <= r; dx++) {
      for (int dy = -r; dy <= r; dy++) {
        for (int dz = -r; dz <= r; dz++) {

          if (dx * dx + dy * dy + dz * dz > cfg.bombBreakRadius * cfg.bombBreakRadius) {
            continue;
          }

          BlockPos pos = origin.add(dx, dy, dz);
          IBlockState state = world.getBlockState(pos);

          if (state.getMaterial().isLiquid() || world.isAirBlock(pos)) {
            continue;
          }

          float hardness = state.getBlockHardness(world, pos);

          if (hardness >= 0 && hardness <= cfg.bombBreakHardness && rand.nextFloat() < cfg.bombBreakChance) {
            world.destroyBlock(pos, true);
          }
        }
      }
    }

    fragments(world, center, owner, cfg);
  }

  private static void fragments(World world, Vec3d center, Entity owner, SlingConfig.Data cfg) {

    Random rand = world.rand;
    Set<Integer> affected = new HashSet<>();
    double range = cfg.fragmentRange;
    AxisAlignedBB area = new AxisAlignedBB(center.x - range, center.y - range, center.z - range, center.x + range, center.y + range, center.z + range);
    List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class, area);

    for (int i = 0; i < cfg.fragments; i++) {

      // random direction, uniform over the sphere
      double u = rand.nextDouble() * 2 - 1;
      double a = rand.nextDouble() * Math.PI * 2;
      double s = Math.sqrt(1 - u * u);
      Vec3d dir = new Vec3d(s * Math.cos(a), u, s * Math.sin(a));
      Vec3d end = center.add(dir.scale(range));

      RayTraceResult block = world.rayTraceBlocks(center, end, false, true, false);
      double limit = (block != null) ? center.distanceTo(block.hitVec) : range;
      EntityLivingBase hit = null;
      double best = limit;

      for (EntityLivingBase e : candidates) {

        if (e.isDead || e.getHealth() <= 0) {
          continue;
        }

        AxisAlignedBB bb = e.getEntityBoundingBox();
        RayTraceResult r = bb.calculateIntercept(center, end);
        boolean inside = bb.contains(center);

        if (r == null && !inside) {
          continue;
        }

        double d = inside ? 0 : center.distanceTo(r.hitVec);

        if (d <= best) {
          best = d;
          hit = e;
        }
      }

      if (hit != null) {
        DamageUtil.hitSimple(hit, owner, cfg.fragmentDamage);

        if (affected.add(hit.getEntityId())) {
          int ticks = cfg.fragmentEffectSeconds * 20;
          hit.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, ticks));
          hit.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, ticks));
          hit.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, ticks));
        }
      }
    }
  }
}
