package com.artem.sling;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;

/** A burning spark thrown up by a cursed clay grenade: passes through mobs, sets them on fire, no damage. */
public class EntitySpark
    extends Entity {

  private static final DataParameter<Boolean> BLUE = EntityDataManager.createKey(EntitySpark.class, DataSerializers.BOOLEAN);
  private static final float GRAVITY = 0.06f;

  private final Set<Integer> burned = new HashSet<>();

  public EntitySpark(World world) {

    super(world);
    this.setSize(0.2f, 0.2f);
  }

  public EntitySpark(World world, boolean blue) {

    this(world);
    this.dataManager.set(BLUE, blue);
  }

  public boolean isBlue() {

    return this.dataManager.get(BLUE);
  }

  @Override
  protected void entityInit() {

    this.dataManager.register(BLUE, false);
  }

  /** Launches the spark on a short arc that rises "height" blocks and lands "distance" blocks away. */
  public void launch(double angle, double distance, double height) {

    double vy = Math.sqrt(2 * GRAVITY * Math.max(0.5, height));
    double flight = 2 * vy / GRAVITY;
    double vh = distance / flight;
    this.motionX = Math.cos(angle) * vh;
    this.motionZ = Math.sin(angle) * vh;
    this.motionY = vy;
  }

  @Override
  public void onUpdate() {

    super.onUpdate();

    boolean blue = this.isBlue();

    if (this.world.isRemote) {

      if (blue) {
        this.world.spawnParticle(EnumParticleTypes.SPELL_MOB, this.posX, this.posY, this.posZ, 0.2, 0.5, 1.0);
      } else {
        this.world.spawnParticle(EnumParticleTypes.FLAME, this.posX, this.posY, this.posZ, 0, 0, 0);
      }
    }

    Vec3d from = new Vec3d(this.posX, this.posY, this.posZ);
    Vec3d to = from.addVector(this.motionX, this.motionY, this.motionZ);

    if (!this.world.isRemote) {

      if (this.ticksExisted > 100) {
        this.setDead();
        return;
      }

      // mobs on the way are set on fire but do not stop the spark
      for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox().expand(this.motionX, this.motionY, this.motionZ).grow(0.4))) {

        if (e instanceof EntityLivingBase && !e.isDead && !this.burned.contains(e.getEntityId())) {
          this.burned.add(e.getEntityId());
          this.ignite((EntityLivingBase) e, blue);
        }
      }

      RayTraceResult hit = this.world.rayTraceBlocks(from, to, false, true, false);

      if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
        this.land(hit, blue);
        this.setDead();
        return;
      }
    }

    this.posX = to.x;
    this.posY = to.y;
    this.posZ = to.z;
    this.motionY -= GRAVITY;
    this.setPosition(this.posX, this.posY, this.posZ);
  }

  private void ignite(EntityLivingBase target, boolean blue) {

    if (blue) {
      Potion potion = Potion.REGISTRY.getObject(new ResourceLocation("netherex", "fire_burning"));

      if (potion != null) {
        target.addPotionEffect(new PotionEffect(potion, 160));
        return;
      }
    }

    target.setFire(8);
  }

  private void land(RayTraceResult hit, boolean blue) {

    if (this.rand.nextFloat() > SlingConfig.get().sparkFireChance) {
      return;
    }

    // a thin replaceable block that was hit itself (a layer of snow, ...) is replaced; otherwise the fire goes on top
    BlockPos pos = hit.getBlockPos();
    IBlockState state = this.world.getBlockState(pos);
    Block block = state.getBlock();

    if (state.getMaterial().isLiquid() || !block.isReplaceable(this.world, pos)) {
      pos = pos.offset(hit.sideHit);
      state = this.world.getBlockState(pos);
      block = state.getBlock();
    }

    boolean free = this.world.isAirBlock(pos)
        || (block.isReplaceable(this.world, pos) && !state.getMaterial().isLiquid());

    if (!free) {
      return;
    }

    Block fire = Blocks.FIRE;

    if (blue) {
      Block nether = Block.REGISTRY.getObject(new ResourceLocation("netherex", "blue_fire"));

      if (nether != null && nether != Blocks.AIR) {
        fire = nether;
      }
    }

    this.world.setBlockState(pos, fire.getDefaultState(), 3);
  }

  @Override
  protected void readEntityFromNBT(NBTTagCompound compound) {

    this.setDead();
  }

  @Override
  protected void writeEntityToNBT(NBTTagCompound compound) {
    // nothing
  }
}
