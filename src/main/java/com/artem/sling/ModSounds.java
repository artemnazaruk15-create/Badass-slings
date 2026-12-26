package com.artem.sling;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

public class ModSounds {

  public static final SoundEvent SPIN = create("spin");               // blow, blow1 (random)
  public static final SoundEvent SHOT = create("shot");               // shot
  public static final SoundEvent GRENADE_BREAK = create("grenade_break"); // breakingclaygrenade
  public static final SoundEvent FUSE = create("fuse");               // grenadefizzle
  public static final SoundEvent BOUNCE = create("bounce");           // hits_ground
  public static final SoundEvent BEES = create("bees");               // angrybees (loop)

  private static SoundEvent create(String name) {

    ResourceLocation location = new ResourceLocation(SlingMod.MODID, name);
    return new SoundEvent(location).setRegistryName(location);
  }
}
