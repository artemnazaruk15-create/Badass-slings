package com.artem.sling;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class ShardHandler
    implements IMessageHandler<ShardMessage, IMessage> {

  @Override
  public IMessage onMessage(final ShardMessage message, MessageContext ctx) {

    Minecraft.getMinecraft().addScheduledTask(() -> {

      if (Minecraft.getMinecraft().world != null) {
        ClientHelper.shards(Minecraft.getMinecraft().world, message.x, message.y, message.z, message.type);
      }
    });

    return null;
  }
}
