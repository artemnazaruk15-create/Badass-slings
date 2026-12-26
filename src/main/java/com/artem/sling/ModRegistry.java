package com.artem.sling;

import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

@Mod.EventBusSubscriber(modid = SlingMod.MODID)
public class ModRegistry {

  public static final ItemSling SLING = new ItemSling();
  public static final ItemGrenade CLAY = new ItemGrenade(ItemGrenade.Kind.CLAY);
  public static final ItemGrenade BLUE = new ItemGrenade(ItemGrenade.Kind.BLUE);
  public static final ItemGrenade BOMB = new ItemGrenade(ItemGrenade.Kind.BOMB);
  public static final ItemGrenade BEE = new ItemGrenade(ItemGrenade.Kind.BEE);
  public static final ItemGrenade GLASS = new ItemGrenade(ItemGrenade.Kind.GLASS);

  /** Only used to draw the shots in flight (stone, iron, gold, lead). Not obtainable. */
  public static final String[] ICON_NAMES = {"proj_stone", "proj_iron", "proj_gold", "proj_lead"};
  public static final ItemBase[] ICONS = new ItemBase[ICON_NAMES.length];

  static {
    for (int i = 0; i < ICONS.length; i++) {
      ICONS[i] = new ItemBase(ICON_NAMES[i], ICON_NAMES[i], false);
    }
  }

  /** Only used to draw a lit bomb in flight (two flame frames). Not obtainable. */
  public static final ItemBase[] BOMB_FLAME = {new ItemBase("bomb_flame1", "bomb_flame1", false), new ItemBase("bomb_flame2", "bomb_flame2", false)};

  public static ItemGrenade itemFor(ItemGrenade.Kind kind) {

    switch (kind) {
      case BLUE:
        return BLUE;
      case BOMB:
        return BOMB;
      case BEE:
        return BEE;
      case GLASS:
        return GLASS;
      default:
        return CLAY;
    }
  }

  public static ItemBase icon(int index) {

    return ICONS[Math.max(0, Math.min(ICONS.length - 1, index))];
  }

  @SubscribeEvent
  public static void registerItems(RegistryEvent.Register<Item> event) {

    SLING.setMaxDamage(Math.max(1, SlingConfig.get().slingDurability));
    event.getRegistry().registerAll(SLING, CLAY, BLUE, BOMB, BEE, GLASS);
    event.getRegistry().registerAll(ICONS);
    event.getRegistry().registerAll(BOMB_FLAME);
  }

  @SubscribeEvent
  public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {

    event.getRegistry().registerAll(ModSounds.SPIN, ModSounds.SHOT, ModSounds.GRENADE_BREAK, ModSounds.FUSE, ModSounds.BOUNCE, ModSounds.BEES);
  }

  @SubscribeEvent
  public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {

    event.getRegistry().registerAll(
        entry(EntitySlingProjectile.class, "sling_projectile", 1, 64, 1, true),
        entry(EntityGrenade.class, "grenade", 2, 160, 1, true),
        entry(EntitySpark.class, "spark", 3, 64, 1, true),
        entry(EntityBee.class, "rabid_bee", 4, 64, 2, true),
        entry(EntityToxicCloud.class, "toxic_cloud", 5, 128, 20, false)
    );
  }

  private static EntityEntry entry(Class<? extends Entity> type, String name, int id, int range, int frequency, boolean velocity) {

    return EntityEntryBuilder.create()
        .entity(type)
        .id(new ResourceLocation(SlingMod.MODID, name), id)
        .name(SlingMod.MODID + "." + name)
        .tracker(range, frequency, velocity)
        .build();
  }
}
