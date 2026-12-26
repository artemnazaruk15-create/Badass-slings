package com.artem.sling;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.fml.common.network.NetworkRegistry;

/**
 * A grenade. It exists from the moment you start preparing it (it is already taken out of your stack then and
 * follows your hand, invisible) and becomes a flying grenade when thrown. Hand thrown ones ignore mobs, slung ones hit them.
 */
public class EntityGrenade
    extends Entity {

  private static final DataParameter<Integer> KIND = EntityDataManager.createKey(EntityGrenade.class, DataSerializers.VARINT);
  private static final DataParameter<Boolean> LIT = EntityDataManager.createKey(EntityGrenade.class, DataSerializers.BOOLEAN);
  private static final DataParameter<Integer> FUSE_ID = EntityDataManager.createKey(EntityGrenade.class, DataSerializers.VARINT);

  private Entity owner;
  private boolean slung;
  private float damage;
  private long fuseEnd = -1;
  private int flightTicks;
  private boolean bouncedOffEntity;
  private int restTicks;
  private ForgeChunkManager.Ticket ticket;
  private int forcedX = Integer.MIN_VALUE;
  private int forcedZ = Integer.MIN_VALUE;

  public EntityGrenade(World world) {

    super(world);
    this.setSize(0.25f, 0.25f);
  }

  public EntityGrenade(World world, Entity owner, ItemGrenade.Kind kind, boolean slung, float damage, long fuseEnd, int fuseId) {

    this(world);
    this.owner = owner;
    this.dataManager.set(KIND, kind.ordinal());
    this.slung = slung;
    this.damage = damage;
    this.fuseEnd = fuseEnd;
    this.dataManager.set(LIT, fuseEnd >= 0);
    this.dataManager.set(FUSE_ID, fuseId);
  }

  public ItemGrenade.Kind getKind() {

    ItemGrenade.Kind[] kinds = ItemGrenade.Kind.values();
    return kinds[Math.max(0, Math.min(kinds.length - 1, this.dataManager.get(KIND)))];
  }

  public boolean isLit() {

    return this.dataManager.get(LIT);
  }

  public int getFuseId() {

    return this.dataManager.get(FUSE_ID);
  }

  @Override
  protected void entityInit() {

    this.dataManager.register(KIND, 0);
    this.dataManager.register(LIT, false);
    this.dataManager.register(FUSE_ID, 0);
  }

  @Override
  public void onUpdate() {

    super.onUpdate();

    ItemGrenade.Kind kind = this.getKind();
    SlingConfig.Data cfg = SlingConfig.get();

    if (this.world.isRemote) {

      if (this.isLit()) {
        this.world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, this.posX, this.posY + 0.2, this.posZ, 0, 0.02, 0);
        this.world.spawnParticle(EnumParticleTypes.FLAME, this.posX, this.posY + 0.2, this.posZ, 0, 0, 0);
      }

    } else {

      if (++this.flightTicks > 1200) {
        this.setDead();
        return;
      }

      if (kind == ItemGrenade.Kind.BOMB && this.fuseEnd >= 0) {

        if (this.world.getTotalWorldTime() >= this.fuseEnd) {
          BombBlast.explode(this.world, this.posX, this.posY + 0.1, this.posZ, this.owner);
          this.setDead();
          return;
        }

        this.keepChunkLoaded(cfg);
      }
    }

    Vec3d from = new Vec3d(this.posX, this.posY, this.posZ);
    Vec3d to = from.addVector(this.motionX, this.motionY, this.motionZ);

    boolean entitiesMatter = this.slung && (kind != ItemGrenade.Kind.BOMB || !this.bouncedOffEntity);
    Entity ignore = (this.flightTicks < 4) ? this.owner : null;
    RayTraceResult hit = this.world.isRemote ? null : Collide.trace(this.world, this, from, to, entitiesMatter, ignore);

    if (hit != null) {

      if (hit.entityHit != null) {
        this.hitEntity(hit.entityHit, hit.hitVec, kind);

        if (this.isDead) {
          return;
        }

      } else if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {

        if (kind != ItemGrenade.Kind.BOMB) {
          this.setPosition(hit.hitVec.x, hit.hitVec.y, hit.hitVec.z);
          this.burst(kind);
          return;
        }

        this.bounce(hit);
        return;
      }
    }

    // free flight
    this.posX = to.x;
    this.posY = to.y;
    this.posZ = to.z;
    this.motionY -= cfg.grenadeGravity;

    if (kind == ItemGrenade.Kind.BOMB && this.onGround) {
      this.motionX *= cfg.bombSlide;
      this.motionZ *= cfg.bombSlide;
    }

    this.setPosition(this.posX, this.posY, this.posZ);
  }

  // ---------------------------------------------------------------- keeping a lit bomb's chunk loaded

  private void keepChunkLoaded(SlingConfig.Data cfg) {

    if (!cfg.bombKeepChunksLoaded) {
      return;
    }

    try {

      if (this.ticket == null) {
        this.ticket = ForgeChunkManager.requestTicket(SlingMod.INSTANCE, this.world, ForgeChunkManager.Type.ENTITY);

        if (this.ticket == null) {
          return;
        }

        this.ticket.bindEntity(this);
      }

      int cx = ((int) Math.floor(this.posX)) >> 4;
      int cz = ((int) Math.floor(this.posZ)) >> 4;

      if (cx != this.forcedX || cz != this.forcedZ) {

        if (this.forcedX != Integer.MIN_VALUE) {
          ForgeChunkManager.unforceChunk(this.ticket, new ChunkPos(this.forcedX, this.forcedZ));
        }

        ForgeChunkManager.forceChunk(this.ticket, new ChunkPos(cx, cz));
        this.forcedX = cx;
        this.forcedZ = cz;
      }

    } catch (Throwable t) {
      System.err.println("[badasssling] could not keep a bomb's chunk loaded: " + t);
    }
  }

  @Override
  public void setDead() {

    super.setDead();

    if (this.ticket != null) {
      ForgeChunkManager.releaseTicket(this.ticket);
      this.ticket = null;
    }
  }

  // ---------------------------------------------------------------- flight

  private void hitEntity(Entity target, Vec3d at, ItemGrenade.Kind kind) {

    SlingConfig.Grenade g = SlingConfig.grenade(kind.id);
    boolean blocked = DamageUtil.isBlocking(target) && !DamageUtil.shieldIsWeak(target);

    DamageUtil.hit(target, this, this.owner, this.damage, g.armorPiercePercent);

    if (blocked) {
      DamageUtil.damageShield(target, g.shieldDamage);
    }

    this.setPosition(at.x, at.y, at.z);

    if (kind == ItemGrenade.Kind.BOMB) {
      // once off the mob, then it flies on and lands like an ordinary bomb
      this.bouncedOffEntity = true;
      double f = SlingConfig.get().bombEntityBounce;
      this.motionX = (-this.motionX * 0.3 + (this.rand.nextDouble() - 0.5) * 0.2) * f;
      this.motionY = 0.25 * f;
      this.motionZ = (-this.motionZ * 0.3 + (this.rand.nextDouble() - 0.5) * 0.2) * f;
      this.playBounce(1.0f);

    } else {
      this.burst(kind);
    }
  }

  private void bounce(RayTraceResult hit) {

    double speed = Math.sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
    EnumFacing side = hit.sideHit;

    this.setPosition(hit.hitVec.x + side.getFrontOffsetX() * 0.13, hit.hitVec.y + side.getFrontOffsetY() * 0.13, hit.hitVec.z + side.getFrontOffsetZ() * 0.13);

    SlingConfig.Data cfg = SlingConfig.get();
    float keep = cfg.bombBounciness;
    float slide = cfg.bombSlide;

    switch (side.getAxis()) {
      case X:
        this.motionX = -this.motionX * keep;
        this.motionY *= slide;
        this.motionZ *= slide;
        break;

      case Y:
        this.motionY = -this.motionY * keep;
        this.motionX *= slide;
        this.motionZ *= slide;
        break;

      default:
        this.motionZ = -this.motionZ * keep;
        this.motionX *= slide;
        this.motionY *= slide;
        break;
    }

    if (side == EnumFacing.UP && Math.abs(this.motionY) < 0.08) {
      this.motionY = 0;
      this.onGround = true;
    }

    if (speed > 0.25) {
      this.playBounce((float) Math.min(1.0, speed / 1.5));
    }

    double horizontal = this.motionX * this.motionX + this.motionZ * this.motionZ;

    if (this.onGround && horizontal < 0.0004) {
      this.restTicks++;

      // an unlit bomb that stopped is just a dud: it becomes an item again
      if (this.fuseEnd < 0 && this.restTicks > 20) {
        this.world.spawnEntity(new EntityItem(this.world, this.posX, this.posY, this.posZ, new ItemStack(ModRegistry.BOMB)));
        this.setDead();
      }
    }
  }

  private void playBounce(float volume) {

    this.world.playSound(null, this.posX, this.posY, this.posZ, ModSounds.BOUNCE, SoundCategory.NEUTRAL, volume * 2.0f, 0.9f + this.rand.nextFloat() * 0.2f);
  }

  private void shards(int type) {

    SlingMod.NETWORK.sendToAllAround(new ShardMessage(this.posX, this.posY, this.posZ, type),
        new NetworkRegistry.TargetPoint(this.world.provider.getDimension(), this.posX, this.posY, this.posZ, 64));
  }

  private void burst(ItemGrenade.Kind kind) {

    SlingConfig.Data cfg = SlingConfig.get();
    double x = this.posX;
    double y = this.posY;
    double z = this.posZ;

    switch (kind) {
      case CLAY:
      case BLUE:
        this.world.playSound(null, x, y, z, ModSounds.GRENADE_BREAK, SoundCategory.NEUTRAL, 3.0f, 1.0f);
        this.shards(kind == ItemGrenade.Kind.BLUE ? 1 : 0);

        for (int i = 0; i < cfg.sparks; i++) {
          EntitySpark spark = new EntitySpark(this.world, kind == ItemGrenade.Kind.BLUE);
          spark.setPosition(x, y + 0.2, z);
          double distance = 0.5 + Math.sqrt(this.rand.nextDouble()) * (cfg.sparkRadius - 0.5);
          spark.launch(this.rand.nextDouble() * Math.PI * 2, distance, cfg.sparkHeight * (0.7 + this.rand.nextDouble() * 0.3));
          this.world.spawnEntity(spark);
        }

        // a few strays that fly far, to draw the eye away
        for (int i = 0; i < cfg.farSparks; i++) {
          EntitySpark spark = new EntitySpark(this.world, kind == ItemGrenade.Kind.BLUE);
          spark.setPosition(x, y + 0.2, z);
          double distance = cfg.sparkRadius + this.rand.nextDouble() * Math.max(0, cfg.farSparkRadius - cfg.sparkRadius);
          spark.launch(this.rand.nextDouble() * Math.PI * 2, distance, cfg.sparkHeight * (1.0 + this.rand.nextDouble() * 0.6));
          this.world.spawnEntity(spark);
        }
        break;

      case BEE:
        this.world.playSound(null, x, y, z, ModSounds.GRENADE_BREAK, SoundCategory.NEUTRAL, 3.0f, 1.2f);
        this.shards(0);
        int count = cfg.beesMin + this.rand.nextInt(Math.max(1, cfg.beesMax - cfg.beesMin + 1));

        for (int i = 0; i < count; i++) {
          EntityBee bee = new EntityBee(this.world);
          bee.setPosition(x + (this.rand.nextDouble() - 0.5), y + 0.3, z + (this.rand.nextDouble() - 0.5));
          this.world.spawnEntity(bee);
        }
        break;

      case GLASS:
        this.world.playSound(null, x, y, z, SoundEvents.ENTITY_SPLASH_POTION_BREAK, SoundCategory.NEUTRAL, 1.0f, 1.0f);
        EntityToxicCloud cloud = new EntityToxicCloud(this.world);
        cloud.setPosition(x, y, z);
        this.world.spawnEntity(cloud);
        break;

      default:
        BombBlast.explode(this.world, x, y, z, this.owner);
        break;
    }

    this.setDead();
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
