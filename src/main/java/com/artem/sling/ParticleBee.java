package com.artem.sling;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.World;

/** One flicker of a rabid bee swarm. */
public class ParticleBee
    extends Particle {

  public ParticleBee(World world, double x, double y, double z, TextureAtlasSprite sprite) {

    super(world, x, y, z, 0, 0, 0);
    this.setParticleTexture(sprite);
    this.particleMaxAge = 2;
    this.particleScale = (2.5f + this.rand.nextFloat() * 1.5f) * SlingConfig.get().beeParticleScale;
    this.particleAlpha = 1.0f;
    this.motionX = (this.rand.nextDouble() - 0.5) * 0.05;
    this.motionY = (this.rand.nextDouble() - 0.5) * 0.05;
    this.motionZ = (this.rand.nextDouble() - 0.5) * 0.05;
    this.canCollide = false;
  }

  @Override
  public int getFXLayer() {

    return 1; // block atlas, where the sprite was stitched in
  }

  @Override
  public int getBrightnessForRender(float partialTicks) {

    return 15728880;
  }
}
