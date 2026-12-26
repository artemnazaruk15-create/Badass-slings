package com.artem.sling;

import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = SlingMod.MODID, name = "Badass Sling", version = "1.0", acceptedMinecraftVersions = "[1.12.2]")
public class SlingMod {

  public static final String MODID = "badasssling";

  @Mod.Instance(MODID)
  public static SlingMod INSTANCE;

  public static SimpleNetworkWrapper NETWORK;

  /** Debug line in the player's chat (config "debug"). */
  public static void debug(net.minecraft.entity.player.EntityPlayer player, String text) {

    if (SlingConfig.get().debug && player != null) {
      player.sendMessage(new net.minecraft.util.text.TextComponentString("[badasssling " + (player.world.isRemote ? "client" : "server") + "] " + text));
    }
  }

  @Mod.EventHandler
  public void preInit(FMLPreInitializationEvent event) {

    SlingConfig.load(event.getModConfigurationDirectory());

    NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
    NETWORK.registerMessage(SpinHandler.class, SpinMessage.class, 0, Side.CLIENT);
    NETWORK.registerMessage(ShardHandler.class, ShardMessage.class, 1, Side.CLIENT);
    NETWORK.registerMessage(FuseHandler.class, FuseMessage.class, 2, Side.CLIENT);

    // tickets do not survive a restart: bombs are not saved either
    ForgeChunkManager.setForcedChunkLoadingCallback(this, (tickets, world) -> {

      for (ForgeChunkManager.Ticket ticket : tickets) {
        ForgeChunkManager.releaseTicket(ticket);
      }
    });
  }
}
