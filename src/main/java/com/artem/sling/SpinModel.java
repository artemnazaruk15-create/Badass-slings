package com.artem.sling;

import net.minecraft.client.Minecraft;

/** Where the spinning sling is in its turn (0..1). */
public class SpinModel {

  /** Where the turn is (0..1), counted from the moment the spin began: every spin starts at the same angle. */
  public static float phase(long spinStart) {

    Minecraft mc = Minecraft.getMinecraft();
    float turn = Math.max(1, SlingConfig.get().turnTicks);

    if (mc.world == null) {
      return 0.0f;
    }

    float phase = ((mc.world.getTotalWorldTime() - spinStart) + mc.getRenderPartialTicks()) / turn;
    return phase - (float) Math.floor(phase);
  }
}
