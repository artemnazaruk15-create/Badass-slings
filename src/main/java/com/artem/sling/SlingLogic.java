package com.artem.sling;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Random;

/** Server side of the sling: counts turns, plays sounds, lets go of the load. */
public class SlingLogic {

  private static final Random RANDOM = new Random();

  public static void start(EntityPlayer player, long time) {

    SlingState.Spin spin = new SlingState.Spin(time);
    ItemStack offhand = Loadout.offhandGrenade(player);

    if (offhand != null && ((ItemGrenade) offhand.getItem()).kind != ItemGrenade.Kind.BOMB) {
      // taken out of the stack right away; given back if the throw is cancelled
      spin.grenade = new Charge(player, EnumHand.OFF_HAND, offhand, ((ItemGrenade) offhand.getItem()).kind, true);
    }

    // a bomb needs a moment for its cap: it is loaded after "bombLightTicks", but its timer counts from the start of the swing

    if (offhand == null) {
      // a stone / nugget: taken out of the stack now, given back if the spin is cancelled
      Loadout.Found found = Loadout.findProjectile(player);

      if (found != null) {
        spin.ammo = found.ammo;
        spin.ammoTaken = found.stack.copy();
        spin.ammoTaken.setCount(1);

        if (!player.capabilities.isCreativeMode) {
          found.stack.shrink(1);
        }
      }
    }

    SlingState.SERVER.put(player.getUniqueID(), spin);
    send(player, time);
    playSpin(player);
  }

  /** Stops the spin for good; a grenade that is still held is cancelled (a bomb drops and burns on). */
  public static void cancel(EntityPlayer player) {

    SlingState.Spin spin = end(player);

    if (spin != null && spin.ammoTaken != null && !player.capabilities.isCreativeMode && !player.isDead) {

      if (!player.inventory.addItemStackToInventory(spin.ammoTaken)) {
        player.dropItem(spin.ammoTaken, false);
      }
    }

    if (spin != null && spin.grenade != null) {

      if (spin.grenade.isBomb()) {
        spin.grenade.drop(); // the bomb falls and burns on
      } else {
        spin.grenade.cancel(); // given back
      }
    }
  }

  private static SlingState.Spin end(EntityPlayer player) {

    SlingState.Spin spin = SlingState.SERVER.remove(player.getUniqueID());
    send(player, -1);
    return spin;
  }

  private static void send(EntityPlayer player, long start) {

    SlingMod.NETWORK.sendToAllTracking(new SpinMessage(player.getEntityId(), start), player);

    if (player instanceof EntityPlayerMP) {
      SlingMod.NETWORK.sendTo(new SpinMessage(player.getEntityId(), start), (EntityPlayerMP) player);
    }
  }

  private static void playSpin(EntityPlayer player) {

    player.world.playSound(null, player.posX, player.posY, player.posZ, ModSounds.SPIN, SoundCategory.PLAYERS,
        1.5f, 0.9f + RANDOM.nextFloat() * 0.2f);
  }

  /** Called every tick for every player who is spinning a sling. */
  public static void tick(EntityPlayer player, SlingState.Spin spin) {

    World world = player.world;
    SlingConfig.Data cfg = SlingConfig.get();

    if (player.isDead || player.getHealth() <= 0 || !(player.getHeldItemMainhand().getItem() instanceof ItemSling)) {
      cancel(player);
      return;
    }

    long ticks = world.getTotalWorldTime() - spin.start;

    if (spin.grenade == null && ticks >= cfg.bombLightTicks) {
      ItemStack offhand = Loadout.offhandGrenade(player);

      if (offhand != null && !spin.bombChecked && ((ItemGrenade) offhand.getItem()).kind == ItemGrenade.Kind.BOMB) {
        if (ItemGrenade.isLit(offhand)) {
          ItemStack litCopy = offhand.copy();
          spin.grenade = new Charge(player, EnumHand.OFF_HAND, offhand, ItemGrenade.Kind.BOMB, true); // takes it out of the hand, not lit again
          spin.grenade.adoptLit(litCopy, false);                                                      // its own timer goes on
        } else {
          spin.grenade = new Charge(player, EnumHand.OFF_HAND, offhand, ItemGrenade.Kind.BOMB, true, spin.start);
        }
      }

      spin.bombChecked = true;
    }
    int turnTicks = Math.max(1, cfg.turnTicks);
    boolean boundary = ticks > 0 && ticks % turnTicks == 0;
    int turns = (int) (ticks / turnTicks);

    if (boundary) {
      playSpin(player);
    }

    if (spin.grenade != null && spin.grenade.isBomb() && spin.grenade.fuseExpired(world.getTotalWorldTime())) {
      end(player);
      player.stopActiveHand();
      spin.grenade.explodeInHand(); // not thrown in time
      return;
    }

    if (!boundary || !(spin.releasing || turns >= cfg.maxTurns)) {
      return;
    }

    if (spin.grenade != null && turns < cfg.grenadeMinTurns) {

      if (spin.grenade.isBomb()) {
        return; // a bomb is not cancelled: the sling goes on spinning until it can be thrown
      }

      cancel(player); // let go too early: the grenade is given back
      return;
    }

    release(player, spin, turns);
  }

  private static void release(EntityPlayer player, SlingState.Spin spin, int turns) {

    World world = player.world;
    SlingConfig.Data cfg = SlingConfig.get();

    end(player);
    player.stopActiveHand();

    float min = SlingConfig.turnDamageMin(turns);
    float max = SlingConfig.turnDamageMax(turns);
    float damage = min + RANDOM.nextFloat() * Math.max(0, max - min);

    Vec3d look = player.getLookVec();
    Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
    Vec3d from = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ)
        .add(look.scale(0.4)).add(right.scale(0.4)).addVector(0, 0.2, 0);

    if (spin.grenade != null) {

      SlingConfig.Grenade g = SlingConfig.grenade(spin.grenade.kind.id);
      spin.grenade.launch(from, look, cfg.slingGrenadeSpeed * g.speedMultiplier, true, damage * g.damageMultiplier);

    } else {
      if (spin.ammo == null) {
        return; // nothing was loaded
      }

      EntitySlingProjectile shot = new EntitySlingProjectile(world, player);
      shot.setPosition(from.x, from.y, from.z);
      shot.configure(damage * spin.ammo.damageMultiplier, spin.ammo.armorPiercePercent, Loadout.indexOf(spin.ammo));
      shot.motionX = look.x * cfg.projectileSpeed;
      shot.motionY = look.y * cfg.projectileSpeed;
      shot.motionZ = look.z * cfg.projectileSpeed;
      world.spawnEntity(shot);
    }

    world.playSound(null, player.posX, player.posY, player.posZ, ModSounds.SHOT, SoundCategory.PLAYERS, 2.0f, 1.0f);
    player.getHeldItemMainhand().damageItem(1, player);
  }
}
