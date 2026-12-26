package com.artem.sling;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;

/** Damage with partial armor piercing and the "weak shield does not stop it" rule. */
public class DamageUtil {

  /** Projectile damage; "bypass" makes it ignore armor. */
  private static class Source
      extends EntityDamageSourceIndirect {

    Source(Entity direct, Entity thrower, boolean bypass) {

      super("thrown", direct, thrower);
      this.setProjectile();

      if (bypass) {
        this.setDamageBypassesArmor(); // also makes it unblockable, which is fine for this part
      }
    }
  }

  public static boolean isBlocking(Entity target) {

    return target instanceof EntityLivingBase && ((EntityLivingBase) target).isActiveItemStackBlocking();
  }

  /** True when the blocking shield has less durability left than the config demands. */
  public static boolean shieldIsWeak(Entity target) {

    if (!isBlocking(target)) {
      return false;
    }

    ItemStack shield = ((EntityLivingBase) target).getActiveItemStack();
    int max = shield.getMaxDamage();

    if (max <= 0) {
      return false; // unbreakable
    }

    return (max - shield.getItemDamage()) < SlingConfig.get().shieldMinDurability;
  }

  /** Takes durability away from the shield the target is blocking with. */
  public static void damageShield(Entity target, int amount) {

    if (amount > 0 && isBlocking(target)) {
      EntityLivingBase living = (EntityLivingBase) target;
      living.getActiveItemStack().damageItem(amount, living);
    }
  }

  public static void hit(Entity target, Entity direct, Entity thrower, float amount, float piercePercent) {

    if (amount <= 0 || target == null) {
      return;
    }

    boolean blocking = isBlocking(target);
    boolean weak = shieldIsWeak(target);

    if (weak) {
      // a weak shield does nothing: the whole hit ignores shield and armor
      apply(target, new Source(direct, thrower, true), amount);
      return;
    }

    float pierced = (piercePercent > 0 && !blocking) ? amount * piercePercent / 100.0f : 0;
    float normal = amount - pierced;

    if (pierced > 0) {
      apply(target, new Source(direct, thrower, true), pierced);
    }

    if (normal > 0) {
      apply(target, new Source(direct, thrower, false), normal);
    }
  }

  private static void apply(Entity target, DamageSource source, float amount) {

    if (target instanceof EntityLivingBase) {
      EntityLivingBase living = (EntityLivingBase) target;

      // every hit must count: no invulnerability frames between them
      int maxResistance = living.maxHurtResistantTime;
      living.maxHurtResistantTime = 0;
      living.hurtResistantTime = 0;
      living.hurtTime = 0;
      living.attackEntityFrom(source, amount);
      living.maxHurtResistantTime = maxResistance;
      living.hurtResistantTime = 0;

    } else {
      target.hurtResistantTime = 0;
      target.attackEntityFrom(source, amount);
    }
  }

  /** Plain damage without armor piercing, used by explosion fragments. */
  public static void hitSimple(Entity target, Entity thrower, float amount) {

    DamageSource source = (thrower != null) ? new Source(thrower, thrower, false) : new DamageSource("explosion");
    apply(target, source, amount);
  }
}
