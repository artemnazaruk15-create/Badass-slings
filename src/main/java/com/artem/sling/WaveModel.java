package com.artem.sling;

import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHandSide;

/** The normal player model, except that one arm is held up while a sling spins or a grenade is prepared. */
public class WaveModel
    extends ModelPlayer {

  public WaveModel(boolean slim) {

    super(0.0f, slim);
  }

  @Override
  public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entity) {

    super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor, entity);

    // ageInTicks is 0 when the game poses the model for the first person hand: leave that alone
    if (!(entity instanceof EntityPlayer) || ageInTicks < 0.0001f) {
      return;
    }

    EnumHandSide side = SlingClient.waveSide((EntityPlayer) entity);

    if (side == null) {
      return;
    }

    boolean right = side == EnumHandSide.RIGHT;
    ModelRenderer arm = right ? this.bipedRightArm : this.bipedLeftArm;

    arm.rotateAngleX = -2.7f;
    arm.rotateAngleY = 0.0f;
    arm.rotateAngleZ = (right ? -1 : 1) * 0.5f; // raised and leaning outwards, no waving

    copyModelAngles(this.bipedRightArm, this.bipedRightArmwear);
    copyModelAngles(this.bipedLeftArm, this.bipedLeftArmwear);
  }
}
