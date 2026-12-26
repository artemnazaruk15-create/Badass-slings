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

public class ItemSling
    extends ItemBase {

  public ItemSling() {

    super("sling", "Праща", true);
    this.setMaxStackSize(1);
    this.setMaxDamage(300);

    // 0 = inventory sprite, 1 = in a hand, resting along the arm, 2 = in a hand, spinning
    this.addPropertyOverride(new ResourceLocation(SlingMod.MODID, "mode"), (stack, world, entity) -> {

      if (entity == null) {
        return 0;
      }

      return SlingState.CLIENT.containsKey(entity.getEntityId()) ? 2 : 1;
    });
  }

  @Override
  public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {

    ItemStack stack = player.getHeldItem(hand);

    if (hand != EnumHand.MAIN_HAND) {
      return new ActionResult<>(EnumActionResult.PASS, stack);
    }

    if (Loadout.offhandGrenade(player) == null && Loadout.findProjectile(player) == null) {

      if (!world.isRemote) {
        player.sendStatusMessage(Names.component(SlingMod.MODID, "badasssling.msg.no_ammo", "Нет снарядов"), true);
      }

      return new ActionResult<>(EnumActionResult.FAIL, stack);
    }

    if (!world.isRemote) {

      if (SlingState.SERVER.containsKey(player.getUniqueID())) {
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
      }

      SlingLogic.start(player, world.getTotalWorldTime());
    }

    player.setActiveHand(hand); // the client needs this to notice when the button is released
    return new ActionResult<>(EnumActionResult.SUCCESS, stack);
  }

  @Override
  public int getMaxItemUseDuration(ItemStack stack) {

    return 72000;
  }

  @Override
  public EnumAction getItemUseAction(ItemStack stack) {

    return EnumAction.NONE;
  }

  /** Button released: finish the current turn, then let go. */
  @Override
  public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) {

    if (!world.isRemote && entity instanceof EntityPlayer) {
      SlingState.Spin spin = SlingState.SERVER.get(entity.getUniqueID());

      if (spin != null) {
        spin.releasing = true;
      }
    }
  }

  @Override
  public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {

    return slotChanged || oldStack.getItem() != newStack.getItem();
  }
}
