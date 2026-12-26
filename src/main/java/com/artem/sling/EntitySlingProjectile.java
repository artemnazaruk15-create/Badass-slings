package com.artem.sling;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A stone or nugget flying out of the sling. */
public class EntitySlingProjectile
    extends Entity {

  private static final DataParameter<Integer> AMMO = EntityDataManager.createKey(EntitySlingProjectile.class, DataSerializers.VARINT);

  private Entity owner;
  private float damage;
  private float pierce;

  public EntitySlingProjectile(World world) {

    super(world);
    this.setSize(0.25f, 0.25f);
    this.noClip = false;
  }

  public EntitySlingProjectile(World world, Entity owner) {

    this(world);
    this.owner = owner;
  }

  public void configure(float damage, float pierce, int ammoIndex) {

    this.damage = damage;
    this.pierce = pierce;
    this.dataManager.set(AMMO, ammoIndex);
  }

  public int getAmmoIndex() {

    return this.dataManager.get(AMMO);
  }

  @Override
  protected void entityInit() {

    this.dataManager.register(AMMO, 0);
  }

  @Override
  public void onUpdate() {

    super.onUpdate();

    SlingConfig.Data cfg = SlingConfig.get();

    if (this.ticksExisted > cfg.projectileLifeTicks) {
      this.setDead();
      return;
    }

    Vec3d from = new Vec3d(this.posX, this.posY, this.posZ);
    Vec3d to = from.addVector(this.motionX, this.motionY, this.motionZ);

    if (!this.world.isRemote) {
      Entity ignore = (this.ticksExisted < 4) ? this.owner : null;
      RayTraceResult hit = Collide.trace(this.world, this, from, to, true, ignore);

      if (hit != null) {
        this.setPosition(hit.hitVec.x, hit.hitVec.y, hit.hitVec.z);

        if (hit.entityHit != null) {
          this.hitEntity(hit.entityHit);
        }

        this.setDead();
        return;
      }
    }

    this.posX = to.x;
    this.posY = to.y;
    this.posZ = to.z;
    this.motionY -= cfg.projectileGravity;
    this.setPosition(this.posX, this.posY, this.posZ);
  }

  private void hitEntity(Entity target) {

    boolean blocked = DamageUtil.isBlocking(target) && !DamageUtil.shieldIsWeak(target);
    DamageUtil.hit(target, this, this.owner, this.damage, this.pierce);

    if (!blocked && target instanceof EntityLivingBase && this.rand.nextInt(100) < SlingConfig.get().statusChancePercent) {
      EntityLivingBase living = (EntityLivingBase) target;
      living.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, SlingConfig.get().statusTicks));
      living.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, SlingConfig.get().statusTicks));
    }
  }

  @Override
  protected void readEntityFromNBT(NBTTagCompound compound) {

    this.setDead(); // flying shots are not saved
  }

  @Override
  protected void writeEntityToNBT(NBTTagCompound compound) {
    // nothing to save
  }
}
