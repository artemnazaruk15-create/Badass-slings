package com.artem.sling;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/** Tells clients to spawn the flying pieces of a broken grenade. type 0 = pot pieces, 1 = hell pieces. */
public class ShardMessage
    implements IMessage {

  public double x;
  public double y;
  public double z;
  public int type;

  public ShardMessage() {
    // required
  }

  public ShardMessage(double x, double y, double z, int type) {

    this.x = x;
    this.y = y;
    this.z = z;
    this.type = type;
  }

  @Override
  public void fromBytes(ByteBuf buf) {

    this.x = buf.readDouble();
    this.y = buf.readDouble();
    this.z = buf.readDouble();
    this.type = buf.readInt();
  }

  @Override
  public void toBytes(ByteBuf buf) {

    buf.writeDouble(this.x);
    buf.writeDouble(this.y);
    buf.writeDouble(this.z);
    buf.writeInt(this.type);
  }
}
