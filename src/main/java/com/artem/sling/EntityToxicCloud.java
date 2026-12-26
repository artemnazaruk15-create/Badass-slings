package com.artem.sling;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

/** The cloud from a glass grenade: grows block by block, then lingers and fades. */
public class EntityToxicCloud
    extends Entity {

  private static final DataParameter<Float> RADIUS = EntityDataManager.createKey(EntityToxicCloud.class, DataSerializers.FLOAT);

  public EntityToxicCloud(World world) {

    super(world);
    this.setSize(0.5f, 0.5f);
    this.noClip = true;
  }

  public float getRadius() {

    return this.dataManager.get(RADIUS);
  }

  @Override
  protected void entityInit() {

    this.dataManager.register(RADIUS, SlingConfig.get().cloudStartRadius);
  }

  @Override
  public void onUpdate() {

    super.onUpdate();

    SlingConfig.Data cfg = SlingConfig.get();
    int grow = Math.max(1, cfg.cloudGrowTicks);
    float radius = Math.min(cfg.cloudMaxRadius, cfg.cloudStartRadius + this.ticksExisted / grow);

    if (this.ticksExisted > cfg.cloudLifeSeconds * 20) {
      this.setDead();
      return;
    }

    if (this.world.isRemote) {
      int n = 12 + (int) (radius * 2);

      for (int i = 0; i < n; i++) {
        double a = this.rand.nextDouble() * Math.PI * 2;
        double d = Math.sqrt(this.rand.nextDouble()) * radius;
        double h = this.rand.nextDouble() * 2.5;
        this.world.spawnParticle(EnumParticleTypes.SPELL_MOB, this.posX + Math.cos(a) * d, this.posY + h, this.posZ + Math.sin(a) * d, 0.55, 0.8, 0.15);
      }

      return;
    }

    this.dataManager.set(RADIUS, radius);

    if (this.ticksExisted % 10 == 0) {
      AxisAlignedBB area = new AxisAlignedBB(this.posX - radius, this.posY - 3, this.posZ - radius, this.posX + radius, this.posY + 5, this.posZ + radius);
      int ticks = cfg.cloudEffectSeconds * 20;

      for (EntityLivingBase e : this.world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
        double dx = e.posX - this.posX;
        double dz = e.posZ - this.posZ;

        if (dx * dx + dz * dz <= radius * radius) {
          e.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, ticks));
          e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, ticks));
          e.addPotionEffect(new PotionEffect(MobEffects.POISON, ticks));
        }
      }
    }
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
