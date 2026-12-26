package com.artem.sling;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.NetworkRegistry;

/**
 * A grenade that has been taken out of the stack when the swing began. It is not an entity yet:
 * it only lives in the player's state until it is thrown (then it becomes an EntityGrenade),
 * handed back (swing cancelled) or, for a bomb, blown up / dropped.
 */
public class Charge {

  private static int nextFuseId = 1;

  public final EntityPlayer player;
  public final ItemGrenade.Kind kind;
  public final EnumHand hand;
  public final boolean bySling;
  public long start;
  public boolean carried;       // the bomb is already lit and was only picked up to be thrown: letting go early keeps it
  public long fuseEnd = -1;
  public int fuseId;
  public boolean released;
  private final boolean consumes;   // false in creative (except for a bomb)
  private boolean taken;             // one grenade was really removed from the stack (give it back on cancel)
  private boolean reservedInStack;   // hand throw, last grenade: it stays in the hand until thrown (an empty hand would end the swing)

  /** Takes one grenade out of the stack right now. For a bomb the fuse starts burning (timer + sound). */
  public Charge(EntityPlayer player, EnumHand hand, ItemStack stack, ItemGrenade.Kind kind, boolean bySling) {

    this(player, hand, stack, kind, bySling, player.world.getTotalWorldTime(), false);
  }

  /** The bomb's fuse is lit right away; "fuseStart" is when its timer started counting (it may be earlier than now). */
  public Charge(EntityPlayer player, EnumHand hand, ItemStack stack, ItemGrenade.Kind kind, boolean bySling, long fuseStart) {

    this(player, hand, stack, kind, bySling, fuseStart, true);
  }

  private Charge(EntityPlayer player, EnumHand hand, ItemStack stack, ItemGrenade.Kind kind, boolean bySling, long fuseStart, boolean lightNow) {

    this.player = player;
    this.hand = hand;
    this.kind = kind;
    this.bySling = bySling;
    this.start = fuseStart;

    // a bomb is used up even in creative
    this.consumes = !player.capabilities.isCreativeMode || kind == ItemGrenade.Kind.BOMB;

    if (kind == ItemGrenade.Kind.BOMB && !bySling) {
      // a hand-held bomb is not touched now: when its cap is off (ignite) it becomes a lit bomb in the hand
    } else if (this.consumes) {

      if (stack.getCount() > 1 || bySling) {
        stack.shrink(1); // gone from the stack right now
        this.taken = true;
      } else {
        this.reservedInStack = true; // the sling does not use this hand, but a hand throw does: see above
      }
    }

    if (kind == ItemGrenade.Kind.BOMB) {
      this.fuseId = nextFuseId++;

      if (lightNow) {
        this.light(this.start);
      }
    }
  }

  /** The cap is off: the fuse burns from "from" on (timer + sound). */
  private void light(long from) {

    this.fuseEnd = from + (long) (SlingConfig.get().bombFuseSeconds * 20);
    this.sendFuse(0);
  }

  /** A hand-held bomb needs "bombLightTicks" for its cap; then it becomes a lit bomb. False = the bomb is no longer in the hand (this swing is void). */
  public boolean tryLight(long now) {

    if (this.isBomb() && !this.bySling && this.fuseEnd < 0 && now - this.start >= SlingConfig.get().bombLightTicks) {
      return this.ignite(now);
    }

    return true;
  }

  /** A bomb that was already lit (a lit item in the hand / off hand): its timer goes on where it was. */
  public void adoptLit(ItemStack lit, boolean inHand) {

    this.fuseEnd = ItemGrenade.fuseEnd(lit);
    this.fuseId = ItemGrenade.fuseId(lit);

    if (inHand) {
      this.carried = true;
      this.reservedInStack = this.consumes;
    }
  }

  /** The cap is off: the bomb in the hand becomes a lit bomb (one item, own timer); the rest of the stack goes to the inventory. */
  private boolean ignite(long now) {

    ItemStack held = this.player.getHeldItem(this.hand);

    if (held.isEmpty() || held.getItem() != ModRegistry.BOMB || ItemGrenade.isLit(held)) {
      return false;
    }

    ItemStack lit = new ItemStack(ModRegistry.BOMB, 1);
    ItemStack rest = held.copy();
    rest.shrink(1);
    this.fuseEnd = now + (long) (SlingConfig.get().bombFuseSeconds * 20);
    ItemGrenade.setLit(lit, this.fuseEnd, this.fuseId);
    this.player.setHeldItem(this.hand, lit);

    if (!rest.isEmpty() && !this.player.inventory.addItemStackToInventory(rest)) {
      this.player.dropItem(rest, false);
    }

    this.carried = true;
    this.reservedInStack = true;
    this.start = now; // from here on the swing is a swing with a lit bomb
    this.sendFuse(0);
    return true;
  }

  public boolean isBomb() {

    return this.kind == ItemGrenade.Kind.BOMB;
  }

  public boolean fuseExpired(long now) {

    return this.fuseEnd >= 0 && now >= this.fuseEnd;
  }

  /** type 0 = fuse lit (sound, lit sprite in the holder's hand), 1 = no longer in the hand. */
  private void sendFuse(int type) {

    SlingMod.NETWORK.sendToAllAround(new FuseMessage(this.player.getEntityId(), this.fuseId, this.fuseEnd, type),
        new NetworkRegistry.TargetPoint(this.player.world.provider.getDimension(), this.player.posX, this.player.posY, this.player.posZ, 96));
  }

  /** True when this swing has claimed the last grenade of the stack without removing it. */
  public boolean isVirtual() {

    return this.reservedInStack;
  }

  /** The swing was cancelled: the grenade goes back to the stack, or drops out of the player if there is no room. */
  public void cancel() {

    if (this.taken && !this.player.isDead) {
      ItemStack back = new ItemStack(ModRegistry.itemFor(this.kind));

      if (!this.player.inventory.addItemStackToInventory(back)) {
        this.player.dropItem(back, false);
      }
    }

    this.taken = false;
    this.reservedInStack = false;
  }

  /** For the last grenade of a hand throw (it stays in the hand): false once it has left the hand (thrown out with Q, moved, swapped). */
  public boolean stillInHand() {

    if (!this.reservedInStack) {
      return true;
    }

    ItemStack held = this.player.getHeldItem(this.hand);
    return !held.isEmpty() && held.getItem() == ModRegistry.itemFor(this.kind);
  }

  /** The item left the hand by itself: this swing is void (no second grenade out of nothing). The lit fuse goes out. */
  public void forfeit() {

    this.reservedInStack = false;
    this.taken = false;

    if (this.isBomb() && this.fuseEnd >= 0) {
      this.sendFuse(1);
    }
  }

  /** The grenade is used up now. */
  private void spend() {

    if (this.reservedInStack) {
      ItemStack held = this.player.getHeldItem(this.hand);

      if (!held.isEmpty() && held.getItem() == ModRegistry.itemFor(this.kind)) {
        held.shrink(1);
      }
    }

    this.reservedInStack = false;
    this.taken = false;
  }

  /** Lets go: the grenade flies. */
  public EntityGrenade launch(Vec3d from, Vec3d dir, double speed, boolean slung, float damage) {

    if (this.isBomb() && this.fuseEnd < 0) {
      this.light(this.player.world.getTotalWorldTime()); // thrown before the cap was off: lit at the throw
    }

    EntityGrenade entity = new EntityGrenade(this.player.world, this.player, this.kind, slung, damage, this.fuseEnd, this.fuseId);
    entity.setPosition(from.x, from.y, from.z);
    entity.motionX = dir.x * speed;
    entity.motionY = dir.y * speed;
    entity.motionZ = dir.z * speed;
    this.player.world.spawnEntity(entity);
    this.spend();

    if (this.isBomb()) {
      this.sendFuse(1);
    }

    return entity;
  }

  /** A bomb that can not be thrown any more falls at the player's feet and burns on. */
  public void drop() {

    if (!this.isBomb()) {
      return;
    }

    this.launch(new Vec3d(this.player.posX, this.player.posY + 0.3, this.player.posZ), Vec3d.ZERO, 0, false, 0);
  }

  /** The fuse ran out before the bomb was thrown. */
  public void explodeInHand() {

    this.spend();
    this.sendFuse(1);
    BombBlast.explode(this.player.world, this.player.posX, this.player.posY + this.player.getEyeHeight() - 0.3, this.player.posZ, this.player);
  }
}
