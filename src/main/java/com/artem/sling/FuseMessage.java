package com.artem.sling;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/** A bomb's fuse: type 0 = lit (play the sound, show the lit sprite in the holder's hand), 1 = left the hand. */
public class FuseMessage
    implements IMessage {

  public int playerId;
  public int fuseId;
  public long fuseEnd;
  public int type;

  public FuseMessage() {
    // required
  }

  public FuseMessage(int playerId, int fuseId, long fuseEnd, int type) {

    this.playerId = playerId;
    this.fuseId = fuseId;
    this.fuseEnd = fuseEnd;
    this.type = type;
  }

  @Override
  public void fromBytes(ByteBuf buf) {

    this.playerId = buf.readInt();
    this.fuseId = buf.readInt();
    this.fuseEnd = buf.readLong();
    this.type = buf.readInt();
  }

  @Override
  public void toBytes(ByteBuf buf) {

    buf.writeInt(this.playerId);
    buf.writeInt(this.fuseId);
    buf.writeLong(this.fuseEnd);
    buf.writeInt(this.type);
  }
}
