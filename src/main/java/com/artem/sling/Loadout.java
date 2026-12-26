package com.artem.sling;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Finds what a sling can shoot, the way a bow looks for arrows: off hand first, then the inventory from the hotbar's left end. */
public class Loadout {

  public static class Found {

    public final ItemStack stack;
    public final SlingConfig.Ammo ammo;

    Found(ItemStack stack, SlingConfig.Ammo ammo) {

      this.stack = stack;
      this.ammo = ammo;
    }
  }

  public static Found findProjectile(EntityPlayer player) {

    Found found = check(player.getHeldItemOffhand());

    if (found != null) {
      return found;
    }

    for (int i = 0; i < player.inventory.mainInventory.size(); i++) {
      found = check(player.inventory.mainInventory.get(i));

      if (found != null) {
        return found;
      }
    }

    return null;
  }

  private static Found check(ItemStack stack) {

    if (stack.isEmpty() || stack.getItem() instanceof ItemGrenade || stack.getItem() instanceof ItemSling) {
      return null;
    }

    for (SlingConfig.Ammo ammo : SlingConfig.get().ammo) {

      for (String spec : ammo.items) {

        if (ItemMatcher.matches(spec, stack)) {
          return new Found(stack, ammo);
        }
      }
    }

    return null;
  }

  /** The grenade in the off hand, or null. Grenades are never picked automatically. */
  public static ItemStack offhandGrenade(EntityPlayer player) {

    ItemStack off = player.getHeldItemOffhand();
    return (!off.isEmpty() && off.getItem() instanceof ItemGrenade) ? off : null;
  }

  public static int indexOf(SlingConfig.Ammo ammo) {

    return Math.max(0, SlingConfig.get().ammo.indexOf(ammo));
  }
}
