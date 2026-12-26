package com.artem.sling;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Item whose name comes from the lang files, with a built-in Russian name as a fallback. */
public class ItemBase
    extends Item {

  private final String fallbackName;

  public ItemBase(String name, String fallbackName, boolean inCreativeTab) {

    this.setRegistryName(SlingMod.MODID, name);
    this.setUnlocalizedName(SlingMod.MODID + "." + name);
    this.fallbackName = fallbackName;

    if (inCreativeTab) {
      this.setCreativeTab(CreativeTabs.COMBAT);
    }
  }

  @Override
  public String getItemStackDisplayName(ItemStack stack) {

    return Names.translate(SlingMod.MODID, this.getUnlocalizedName(stack) + ".name", this.fallbackName);
  }
}
