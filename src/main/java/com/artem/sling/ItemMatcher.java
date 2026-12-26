package com.artem.sling;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;

public class ItemMatcher {

  public static boolean matches(String spec, ItemStack stack) {

    if (stack.isEmpty() || spec == null) {
      return false;
    }

    if (spec.startsWith("ore:")) {
      int wanted = OreDictionary.getOreID(spec.substring(4));

      for (int id : OreDictionary.getOreIDs(stack)) {

        if (id == wanted) {
          return true;
        }
      }
      return false;
    }

    String[] parts = spec.split(":");

    if (parts.length < 2) {
      return false;
    }

    ResourceLocation name = stack.getItem().getRegistryName();

    if (name == null
        || !name.getResourceDomain().equals(parts[0])
        || !name.getResourcePath().equals(parts[1])) {
      return false;
    }

    if (parts.length > 2 && !parts[2].equals("*")) {

      try {
        return stack.getMetadata() == Integer.parseInt(parts[2]);

      } catch (NumberFormatException e) {
        return false;
      }
    }

    return true;
  }
}
