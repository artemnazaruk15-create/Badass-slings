package com.artem.sling;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;

import java.util.Random;

/** Everything that may only run on the client. Never touch this class from server code paths. */
public class ClientHelper {

  private static final Random RANDOM = new Random();

  public static String languageCode() {

    return Minecraft.getMinecraft().getLanguageManager().getCurrentLanguage().getLanguageCode().toLowerCase();
  }

  public static long clientTime() {

    World world = Minecraft.getMinecraft().world;
    return (world != null) ? world.getTotalWorldTime() : 0;
  }

  /** The angry bees' buzzing, follows the bee and stops when it is gone. */
  public static void startBeeSound(Entity bee) {

    Minecraft.getMinecraft().getSoundHandler().playSound(new FollowSound(ModSounds.BEES, SoundCategory.NEUTRAL, bee, 1.0f, true));
  }

  /** The fizzle of a lit bomb: follows the player who holds it, then the bomb itself, until the fuse is over. */
  public static void startFuseSound(int playerId, int fuseId, long fuseEnd) {

    Minecraft.getMinecraft().getSoundHandler().playSound(new FuseSound(playerId, fuseId, fuseEnd));
  }

  public static void beeParticle(World world, double x, double y, double z) {

    TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(SlingMod.MODID + ":particles/bee_particle");
    Minecraft.getMinecraft().effectRenderer.addEffect(new ParticleBee(world, x, y, z, sprite));
  }

  /** Pieces of a broken grenade: pot pieces 3 x #1, 2 x #2, 1 x #3; hell pieces 3 x #1, 1 x #2, 2 x #3. */
  public static void shards(World world, double x, double y, double z, int type) {

    String prefix = (type == 1) ? "hellpiece" : "potpiece";
    int[] counts = (type == 1) ? new int[] {3, 1, 2} : new int[] {3, 2, 1};

    for (int piece = 0; piece < 3; piece++) {
      TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(SlingMod.MODID + ":particles/" + prefix + (piece + 1));

      for (int i = 0; i < counts[piece]; i++) {
        double angle = RANDOM.nextDouble() * Math.PI * 2;
        double speed = 0.12 + RANDOM.nextDouble() * 0.25;
        Minecraft.getMinecraft().effectRenderer.addEffect(new ParticleShard(world, x, y + 0.1, z,
            Math.cos(angle) * speed, 0.2 + RANDOM.nextDouble() * 0.25, Math.sin(angle) * speed, sprite));
      }
    }
  }

  public static class FollowSound
      extends MovingSound {

    private final Entity entity;

    FollowSound(SoundEvent sound, SoundCategory category, Entity entity, float volume, boolean loop) {

      super(sound, category);
      this.entity = entity;
      this.repeat = loop;
      this.repeatDelay = 0;
      this.volume = volume;
      this.xPosF = (float) entity.posX;
      this.yPosF = (float) entity.posY;
      this.zPosF = (float) entity.posZ;
    }

    @Override
    public void update() {

      if (this.entity.isDead) {
        this.donePlaying = true;
        return;
      }

      this.xPosF = (float) this.entity.posX;
      this.yPosF = (float) this.entity.posY;
      this.zPosF = (float) this.entity.posZ;
    }
  }

  public static class FuseSound
      extends MovingSound {

    private final int playerId;
    private final int fuseId;
    private final long fuseEnd;
    private Entity bomb;

    FuseSound(int playerId, int fuseId, long fuseEnd) {

      super(ModSounds.FUSE, SoundCategory.NEUTRAL);
      this.playerId = playerId;
      this.fuseId = fuseId;
      this.fuseEnd = fuseEnd;
      this.repeat = false;
      this.volume = 2.0f;
      this.update();
    }

    @Override
    public void update() {

      World world = Minecraft.getMinecraft().world;

      if (world == null || world.getTotalWorldTime() >= this.fuseEnd) {
        this.donePlaying = true;
        return;
      }

      if (this.bomb == null || this.bomb.isDead) {
        this.bomb = null;

        for (Entity e : world.loadedEntityList) {

          if (e instanceof EntityGrenade && ((EntityGrenade) e).getFuseId() == this.fuseId) {
            this.bomb = e;
            break;
          }
        }
      }

      Entity target = (this.bomb != null) ? this.bomb : world.getEntityByID(this.playerId);

      if (target != null) {
        this.xPosF = (float) target.posX;
        this.yPosF = (float) target.posY;
        this.zPosF = (float) target.posZ;
      }
    }
  }
}
