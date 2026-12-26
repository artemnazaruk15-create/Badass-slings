package com.artem.sling;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/** Tells the clients that a player started (start >= 0) or stopped (start < 0) spinning a sling. */
public class SpinMessage
    implements IMessage {

  public int entityId;
  public long start;

  public SpinMessage() {
    // required
  }

  public SpinMessage(int entityId, long start) {

    this.entityId = entityId;
    this.start = start;
  }

  @Override
  public void fromBytes(ByteBuf buf) {

    this.entityId = buf.readInt();
    this.start = buf.readLong();
  }

  @Override
  public void toBytes(ByteBuf buf) {

    buf.writeInt(this.entityId);
    buf.writeLong(this.start);
  }
}
