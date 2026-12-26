package com.artem.sling;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class SpinHandler
    implements IMessageHandler<SpinMessage, IMessage> {

  @Override
  public IMessage onMessage(SpinMessage message, MessageContext ctx) {

    final long start = message.start;
    net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(() ->
        SlingMod.debug(net.minecraft.client.Minecraft.getMinecraft().player, "spin message: " + (start < 0 ? "stopped" : "started")));

    if (message.start < 0) {
      SlingState.CLIENT.remove(message.entityId);
    } else {
      SlingState.CLIENT.put(message.entityId, message.start);
    }

    return null;
  }
}
