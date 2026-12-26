package com.artem.sling;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Hand throws. A player can have several charges at once (a bomb keeps preparing after the button is let go). */
public class GrenadeLogic {

  private static final Map<UUID, List<Charge>> CHARGES = new HashMap<>();

  /** How many grenades of this kind the player has already reserved by swings that are not finished. */
  public static int reserved(EntityPlayer player, ItemGrenade.Kind kind) {

    int n = 0;
    List<Charge> list = CHARGES.get(player.getUniqueID());

    if (list != null) {

      for (Charge c : list) {

        if (c.kind == kind && c.isVirtual()) {
          n++;
        }
      }
    }

    SlingState.Spin spin = SlingState.SERVER.get(player.getUniqueID());


    return n;
  }

  /** True when there is still a grenade left that no swing has claimed. */
  public static boolean available(EntityPlayer player, ItemStack stack, ItemGrenade.Kind kind) {

    return player.capabilities.isCreativeMode && kind != ItemGrenade.Kind.BOMB || stack.getCount() > reserved(player, kind);
  }

  public static boolean start(EntityPlayer player, EnumHand hand, ItemStack stack, ItemGrenade item) {

    release(player.getUniqueID()); // a new press means the button was let go before

    if (!available(player, stack, item.kind)) {
      return false;
    }

    List<Charge> list = CHARGES.get(player.getUniqueID());

    if (list == null) {
      list = new ArrayList<>();
      CHARGES.put(player.getUniqueID(), list);
    }

    Charge charge = new Charge(player, hand, stack, item.kind, false);

    if (item.kind == ItemGrenade.Kind.BOMB && ItemGrenade.isLit(stack)) {
      charge.adoptLit(stack, true); // an already lit bomb: only the throw is prepared
    }

    list.add(charge);
    SlingMod.debug(player, "charge started: " + item.kind + ", stack now " + stack.getCount());
    return true;
  }

  public static void release(UUID id) {

    List<Charge> list = CHARGES.get(id);

    if (list != null) {

      for (Charge c : list) {
        c.released = true;
      }
    }
  }

  public static void tick(EntityPlayer player) {

    List<Charge> list = CHARGES.get(player.getUniqueID());

    if (list == null) {
      return;
    }

    SlingConfig.Data cfg = SlingConfig.get();
    long now = player.world.getTotalWorldTime();
    boolean gone = player.isDead || player.getHealth() <= 0;
    boolean holding = player.isHandActive() && player.getActiveItemStack().getItem() instanceof ItemGrenade;

    for (Iterator<Charge> it = list.iterator(); it.hasNext(); ) {
      Charge c = it.next();

      if (gone) {
        c.drop(); // a bomb falls and burns on, anything else is lost
        it.remove();
        continue;
      }

      if (!c.stillInHand()) {
        c.forfeit(); // dropped with Q / moved away: only the item remains, no bomb on top of it
        it.remove();
        continue;
      }

      if (!c.tryLight(now)) {
        c.forfeit(); // the bomb is not in the hand any more
        it.remove();
        continue;
      }

      if (c.isBomb() && c.fuseExpired(now)) {
        c.explodeInHand();
        it.remove();
        continue;
      }

      if (!c.released && !holding) {
        c.released = true;
      }

      if (!c.released) {
        continue;
      }

      long age = now - c.start;

      if (age >= cfg.prepTicks && c.isBomb() && c.fuseEnd < 0) {
        c.cancel(); // never lit: nothing to throw
        it.remove();

      } else if (age >= cfg.prepTicks) {
        SlingMod.debug(player, "thrown: " + c.kind + " after " + age + " ticks");
        throwIt(c, cfg);
        it.remove();

      } else if (!c.isBomb() || c.carried || c.fuseEnd < 0) {
        SlingMod.debug(player, "cancelled (let go after " + age + " ticks, needs " + cfg.prepTicks + "): " + c.kind);
        c.cancel(); // let go too early
        it.remove();
      } // a bomb is not cancelled: it keeps preparing and is thrown when ready
    }

    if (list.isEmpty()) {
      CHARGES.remove(player.getUniqueID());
    }
  }

  /** A lit bomb anywhere in the player's inventory (hands, hotbar, armor slots, the cursor) goes off when its fuse is out. */
  public static void expireCarried(EntityPlayer player) {

    long now = player.world.getTotalWorldTime();
    java.util.List<net.minecraft.util.NonNullList<ItemStack>> lists = new ArrayList<>();
    lists.add(player.inventory.mainInventory);
    lists.add(player.inventory.armorInventory);
    lists.add(player.inventory.offHandInventory);

    for (net.minecraft.util.NonNullList<ItemStack> inv : lists) {

      for (int i = 0; i < inv.size(); i++) {

        if (burnt(inv.get(i), now)) {
          inv.set(i, ItemStack.EMPTY);
          blast(player);
        }
      }
    }

    if (burnt(player.inventory.getItemStack(), now)) {
      player.inventory.setItemStack(ItemStack.EMPTY);
      blast(player);
    }
  }

  private static boolean burnt(ItemStack stack, long now) {

    return ItemGrenade.isLit(stack) && ((ItemGrenade) stack.getItem()).kind == ItemGrenade.Kind.BOMB && now >= ItemGrenade.fuseEnd(stack);
  }

  private static void blast(EntityPlayer player) {

    BombBlast.explode(player.world, player.posX, player.posY + player.getEyeHeight() - 0.3, player.posZ, player);
  }

  /** Logout or similar: bombs fall where the player stood, the rest is dropped. */
  public static void forget(EntityPlayer player) {

    List<Charge> list = CHARGES.remove(player.getUniqueID());

    if (list != null) {

      for (Charge c : list) {
        c.drop();
      }
    }
  }

  private static void throwIt(Charge c, SlingConfig.Data cfg) {

    EntityPlayer player = c.player;
    SlingConfig.Grenade g = SlingConfig.grenade(c.kind.id);
    double yaw = Math.toRadians(player.rotationYaw);
    double pitch = Math.toRadians(Math.max(-89.0, player.rotationPitch - cfg.handThrowLiftDegrees));
    Vec3d dir = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    Vec3d from = new Vec3d(player.posX, player.posY + player.getEyeHeight() - 0.1, player.posZ).add(player.getLookVec().scale(0.3));

    player.world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 0.7f, 0.8f);
    c.launch(from, dir, cfg.handThrowSpeed * g.speedMultiplier, false, 0);
  }
}
