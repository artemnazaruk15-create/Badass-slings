package com.artem.sling;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWaterFlying;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.World;

/** One rabid bee of a swarm. Drawn as flickering particles; only fire and explosions (or fiery weapons) hurt it. */
public class EntityBee
    extends EntityCreature {

  private boolean soundStarted;

  public EntityBee(World world) {

    super(world);
    this.setSize(0.6f, 0.9f);
    this.enablePersistence();
    this.moveHelper = new EntityFlyHelper(this); // flies, like a parrot
    this.setNoGravity(true);
  }

  @Override
  protected PathNavigate createNavigator(World worldIn) {

    PathNavigateFlying navigator = new PathNavigateFlying(this, worldIn);
    navigator.setCanOpenDoors(false);
    navigator.setCanFloat(true);
    navigator.setCanEnterDoors(true);
    return navigator;
  }

  @Override
  public void fall(float distance, float damageMultiplier) {
    // flying: no fall damage
  }

  @Override
  protected void updateFallState(double y, boolean onGroundIn, IBlockState state, BlockPos pos) {
    // flying: no fall damage
  }

  @Override
  protected void initEntityAI() {

    this.tasks.addTask(1, new EntityAIAttackMelee(this, 1.0, false));
    this.tasks.addTask(2, new EntityAIWanderAvoidWaterFlying(this, 0.8));
    this.tasks.addTask(3, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0f));
    this.tasks.addTask(4, new EntityAILookIdle(this));
    this.targetTasks.addTask(1, new EntityAINearestAttackableTarget<EntityLivingBase>(this, EntityLivingBase.class, 10, false, false, e -> !(e instanceof EntityBee)));
  }

  @Override
  protected void applyEntityAttributes() {

    super.applyEntityAttributes();
    this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(SlingConfig.get().beeHealth);
    this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.23);    // zombie
    this.getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED);
    this.getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.23);       // same speed in the air
    this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24.0);
  }

  @Override
  public boolean attackEntityAsMob(Entity target) {

    SlingConfig.Data cfg = SlingConfig.get();
    boolean hurt = target.attackEntityFrom(new EntityDamageSource("mob", this).setDamageBypassesArmor(), cfg.beeDamage);

    if (hurt && target instanceof EntityLivingBase && this.rand.nextInt(100) < cfg.beePoisonChancePercent) {
      ((EntityLivingBase) target).addPotionEffect(new PotionEffect(MobEffects.POISON, cfg.beePoisonSeconds * 20));
    }

    return hurt;
  }

  @Override
  public boolean attackEntityFrom(DamageSource source, float amount) {

    boolean allowed = source.isFireDamage() || source.isExplosion() || source == DamageSource.OUT_OF_WORLD;

    if (!allowed) {
      Entity attacker = source.getTrueSource();

      if (attacker instanceof EntityLivingBase && EnchantmentHelper.getFireAspectModifier((EntityLivingBase) attacker) > 0) {
        allowed = true;
      }
    }

    return allowed && super.attackEntityFrom(source, amount);
  }

  @Override
  public void onLivingUpdate() {

    super.onLivingUpdate();

    if (this.world.isRemote) {

      if (!this.soundStarted) {
        this.soundStarted = true;
        ClientHelper.startBeeSound(this);
      }

      for (int i = 0; i < 3; i++) {
        ClientHelper.beeParticle(this.world,
            this.posX + (this.rand.nextDouble() - 0.5) * 0.6,
            this.posY + this.rand.nextDouble() * 0.9,
            this.posZ + (this.rand.nextDouble() - 0.5) * 0.6);
      }

    } else {

      if (this.ticksExisted > SlingConfig.get().beeLifeTicks) {
        this.setDead();
        return;
      }

      // water hurts them (goes straight to the vanilla code, past the "only fire" filter)
      if (this.isInWater() && this.ticksExisted % 10 == 0) {
        super.attackEntityFrom(DamageSource.DROWN, SlingConfig.get().beeWaterDamage);
      }
    }
  }
}
