package com.artem.sling;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class FuseHandler
    implements IMessageHandler<FuseMessage, IMessage> {

  @Override
  public IMessage onMessage(final FuseMessage message, MessageContext ctx) {

    Minecraft.getMinecraft().addScheduledTask(() -> {

      if (Minecraft.getMinecraft().world == null) {
        return;
      }

      SlingMod.debug(Minecraft.getMinecraft().player, "fuse message type " + message.type + " end " + message.fuseEnd);

      if (message.type == 0) {
        SlingState.LIT_HOLDERS.put(message.playerId, message.fuseEnd);
        ClientHelper.startFuseSound(message.playerId, message.fuseId, message.fuseEnd);
      } else {
        SlingState.LIT_HOLDERS.remove(message.playerId);
      }
    });

    return null;
  }
}
