package com.artem.sling;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public class ItemGrenade
    extends ItemBase {

  public enum Kind {
    CLAY("clay_grenade", "Зажигательная глиняная граната"),
    BLUE("blue_clay_grenade", "Проклятая глиняная граната"),
    BOMB("cast_iron_bomb", "Чугуниевая бомба"),
    BEE("beenade", "Пчелиная граната"),
    GLASS("glass_grenade", "Блендкёрпер");

    public final String id;
    public final String fallback;

    Kind(String id, String fallback) {

      this.id = id;
      this.fallback = fallback;
    }
  }

  /** A lit bomb is an item of its own: it carries its fuse (world time it goes off, and the id of the fizzle sound). */
  private static final String FUSE = "FuseEnd";
  private static final String FUSE_ID = "FuseId";

  public final Kind kind;

  public ItemGrenade(Kind kind) {

    super(kind.id, kind.fallback, true);
    this.kind = kind;
    this.setMaxStackSize(4);

    if (kind == Kind.BOMB) {
      this.addPropertyOverride(new ResourceLocation(SlingMod.MODID, "lit"), (stack, world, entity) -> {

        if (isLit(stack)) {
          return 1;
        }

        if (entity == null || SlingState.GUI_DRAW) {
          return 0; // hotbar, inventory, ground: always an ordinary bomb
        }

        return 0; // only a bomb that is really lit (its own fuse timer) burns
      });

      this.addPropertyOverride(new ResourceLocation(SlingMod.MODID, "flame"), (stack, world, entity) -> (System.currentTimeMillis() / 50) % 2 == 0 ? 0 : 1);
    }
  }

  public static boolean isLit(ItemStack stack) {

    return !stack.isEmpty() && stack.getItem() instanceof ItemGrenade && stack.hasTagCompound() && stack.getTagCompound().hasKey(FUSE);
  }

  public static long fuseEnd(ItemStack stack) {

    return isLit(stack) ? stack.getTagCompound().getLong(FUSE) : -1;
  }

  public static int fuseId(ItemStack stack) {

    return isLit(stack) ? stack.getTagCompound().getInteger(FUSE_ID) : 0;
  }

  /** The tag of a lit bomb. */
  public static void setLit(ItemStack stack, long fuseEnd, int fuseId) {

    net.minecraft.nbt.NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new net.minecraft.nbt.NBTTagCompound();
    tag.setLong(FUSE, fuseEnd);
    tag.setInteger(FUSE_ID, fuseId);
    stack.setTagCompound(tag);
  }

  /** Lit bombs never stack (each has its own timer). */
  @Override
  public int getItemStackLimit(ItemStack stack) {

    return isLit(stack) ? 1 : super.getItemStackLimit(stack);
  }

  @Override
  public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {

    ItemStack stack = player.getHeldItem(hand);

    if (!world.isRemote) {

      if (!GrenadeLogic.start(player, hand, stack, this)) {
        return new ActionResult<>(EnumActionResult.FAIL, stack); // all of them are already being thrown
      }
    }

    player.setActiveHand(hand);
    return new ActionResult<>(EnumActionResult.SUCCESS, stack);
  }

  @Override
  public int getMaxItemUseDuration(ItemStack stack) {

    return 72000;
  }

  @Override
  public EnumAction getItemUseAction(ItemStack stack) {

    return EnumAction.BOW; // first person: drawn back like a bow while preparing
  }

  /** Button released: the held grenade (now an entity) decides what happens. */
  @Override
  public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase living, int timeLeft) {

    if (!world.isRemote && living instanceof EntityPlayer) {
      GrenadeLogic.release(living.getUniqueID());
    }
  }

  @Override
  public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {

    return slotChanged || oldStack.getItem() != newStack.getItem();
  }
}
