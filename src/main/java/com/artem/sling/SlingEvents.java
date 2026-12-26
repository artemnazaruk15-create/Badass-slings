package com.artem.sling;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = SlingMod.MODID)
public class SlingEvents {

  @SubscribeEvent
  public static void onPlayerTick(TickEvent.PlayerTickEvent event) {

    if (event.phase != TickEvent.Phase.END || event.player.world.isRemote) {
      return;
    }

    GrenadeLogic.tick(event.player);
    GrenadeLogic.expireCarried(event.player);

    SlingState.Spin spin = SlingState.SERVER.get(event.player.getUniqueID());

    if (spin != null) {
      SlingLogic.tick(event.player, spin);
    }
  }

  /** A lit bomb that becomes an item on the ground (dropped with Q, death, broken container) stays a burning bomb: it becomes the flying entity again. */
  @SubscribeEvent
  public static void onItemSpawn(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {

    if (event.getWorld().isRemote || !(event.getEntity() instanceof net.minecraft.entity.item.EntityItem)) {
      return;
    }

    net.minecraft.entity.item.EntityItem item = (net.minecraft.entity.item.EntityItem) event.getEntity();
    net.minecraft.item.ItemStack stack = item.getItem();

    if (!ItemGrenade.isLit(stack) || ((ItemGrenade) stack.getItem()).kind != ItemGrenade.Kind.BOMB) {
      return;
    }

    EntityPlayer owner = item.getThrower() != null ? event.getWorld().getPlayerEntityByName(item.getThrower()) : null;
    EntityGrenade bomb = new EntityGrenade(event.getWorld(), owner, ItemGrenade.Kind.BOMB, false, 0, ItemGrenade.fuseEnd(stack), ItemGrenade.fuseId(stack));
    bomb.setPosition(item.posX, item.posY, item.posZ);
    bomb.motionX = item.motionX;
    bomb.motionY = item.motionY;
    bomb.motionZ = item.motionZ;
    event.getWorld().spawnEntity(bomb);
    event.setCanceled(true);
  }

  @SubscribeEvent
  public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {

    SlingState.Spin spin = SlingState.SERVER.remove(event.player.getUniqueID());

    if (spin != null && spin.grenade != null) {
      spin.grenade.drop();
    }

    GrenadeLogic.forget(event.player);
  }

  @SubscribeEvent
  public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {

    EntityPlayer player = event.player;

    if (SlingState.SERVER.containsKey(player.getUniqueID())) {
      SlingLogic.cancel(player);
    }
  }
}
