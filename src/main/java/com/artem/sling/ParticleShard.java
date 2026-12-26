package com.artem.sling;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.World;

/** A piece of a broken pot: flies, falls, bounces and slides on the ground, then fades. */
public class ParticleShard
    extends Particle {

  public ParticleShard(World world, double x, double y, double z, double vx, double vy, double vz, TextureAtlasSprite sprite) {

    super(world, x, y, z, 0, 0, 0);
    this.setParticleTexture(sprite);
    this.motionX = vx;
    this.motionY = vy;
    this.motionZ = vz;
    this.particleMaxAge = 50 + this.rand.nextInt(20);
    this.particleScale = 1.0f;
    this.canCollide = true;
  }

  @Override
  public int getFXLayer() {

    return 1;
  }

  @Override
  public void onUpdate() {

    this.prevPosX = this.posX;
    this.prevPosY = this.posY;
    this.prevPosZ = this.posZ;

    if (this.particleAge++ >= this.particleMaxAge) {
      this.setExpired();
      return;
    }

    this.motionY -= 0.04;
    double fall = this.motionY;
    this.move(this.motionX, this.motionY, this.motionZ);

    if (this.onGround) {
      this.motionX *= 0.6;
      this.motionZ *= 0.6;
      this.motionY = (fall < -0.12) ? -fall * 0.4 : 0;
    } else {
      this.motionX *= 0.98;
      this.motionZ *= 0.98;
    }

    int left = this.particleMaxAge - this.particleAge;

    if (left < 10) {
      this.setAlphaF(left / 10f);
    }
  }
}
