package com.artem.sling;

import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who is spinning a sling right now (server) and what the client knows about it (for drawing). */
public class SlingState {

  public static class Spin {

    public final long start;
    public boolean releasing = false;
    public boolean bombChecked = false;   // the bomb (if any) is loaded once, after the cap delay
    public SlingConfig.Ammo ammo;          // the projectile taken from the stack when the spin began
    public ItemStack ammoTaken;            // that one item (given back if the spin is cancelled)
    public Charge grenade;                 // the grenade being spun (taken from the off hand when the spin began)

    public Spin(long start) {

      this.start = start;
    }
  }

  /** Server side: player -> spin. */
  public static final Map<UUID, Spin> SERVER = new HashMap<>();

  /** Client side: when the local player began preparing a grenade (-1 = not), and with which hand. */
  public static volatile long PREP_START = -1;
  public static volatile net.minecraft.util.EnumHand PREP_HAND = net.minecraft.util.EnumHand.MAIN_HAND;

  /** Client side: true while a GUI (hotbar, inventory, chest...) draws item sprites: a bomb is never shown lit there. */
  public static volatile boolean GUI_DRAW = false;

  /** Client side: holders (entity id -> world time) who have a lit bomb ready in hand. */
  public static final Map<Integer, Long> LIT_HOLDERS = new ConcurrentHashMap<>();

  /** Client side: entity id of a player -> world time when his spin started. */
  public static final Map<Integer, Long> CLIENT = new ConcurrentHashMap<>();
}
