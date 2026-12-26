package com.artem.sling;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Loader;

import javax.vecmath.Matrix4f;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;

/**
 * HOW THE SPINNING SLING IS PLACED IN THE HAND - everything you may want to tune is here.
 *
 * The spinning sling is the plain sprite (sling_attack) held like a vanilla tool, then turned around a PIVOT
 * in the plane of the sprite. The numbers live in  config/badasssling_pose.json  and are re-read about once a second
 * while the game runs: edit the file, save, look at the game - no rebuild needed.
 * (Delete the file to get the defaults back.)
 *
 * "first" / "third" = the spinning sling (first / third person view), "restFirst" / "restThird" = the sling hanging in the hand.
 *
 * The sprite is measured 0..1 from its bottom-left corner: pivotX 0 = left edge, pivotY 0 = bottom edge, 1 = right / top edge.
 *
 *   pivotX, pivotY  the point of the SPRITE that is held / that the sling turns around. 0,0 = bottom-left corner of the sprite.
 *   gripX, gripY    the point of the HAND (same 0..1 scale, as a vanilla tool is held) where that sprite point is put. Rarely changed.
 *   startAngle      degrees; turns the sprite as a whole (at rest this is THE angle: 0 = as a vanilla tool, the rest defaults make it hang straight)
 *   spinDirection   1 or -1: which way it goes round
 *   tiltX, tiltY    degrees; leans the circle of the spin (like turning a plate): tiltX = forward/back, tiltY = sideways
 *   offsetX/Y/Z     moves the whole thing, in 1/16 of a block (hand-relative: this is the same "translation" as in item json)
 *
 * Left hand: spinDirection, tiltY and offsetX are mirrored by the code, you tune only the right hand.
 */
public class SlingPose {

  public static class Mode {

    public float pivotX = 0.0f;
    public float pivotY = 0.0f;
    public float gripX = 0.1875f;
    public float gripY = 0.1875f;
    public float startAngle = 0.0f;
    public float spinDirection = 1.0f;
    public float tiltX = 0.0f;
    public float tiltY = 0.0f;
    public float offsetX = 0.0f;
    public float offsetY = 0.0f;
    public float offsetZ = 0.0f;
  }

  public Mode first = new Mode();
  public Mode third = new Mode();
  public Mode restFirst = restMode(0.5f, 0.94f, -25.0f);
  public Mode restThird = restMode(0.5f, 0.94f, -55.0f);

  private static Mode restMode(float pivotX, float pivotY, float angle) {

    Mode m = new Mode();
    m.pivotX = pivotX;
    m.pivotY = pivotY;
    m.startAngle = angle;
    return m;
  }

  private static SlingPose current = new SlingPose();
  private static long lastCheck = 0;
  private static long lastModified = -1;

  private static File file() {

    return new File(Loader.instance().getConfigDir(), "badasssling_pose.json");
  }

  private static SlingPose get() {

    long now = System.currentTimeMillis();

    if (now - lastCheck < 1000) {
      return current;
    }

    lastCheck = now;
    File f = file();
    Gson gson = new GsonBuilder().setPrettyPrinting().create();

    try {
      if (!f.exists()) {
        try (FileWriter w = new FileWriter(f)) {
          gson.toJson(new SlingPose(), w);
        }
        lastModified = f.lastModified();
        return current;
      }

      if (f.lastModified() != lastModified) {
        lastModified = f.lastModified();

        try (Reader r = new FileReader(f)) {
          SlingPose loaded = gson.fromJson(r, SlingPose.class);

          if (loaded != null && loaded.first != null && loaded.third != null && loaded.restFirst != null && loaded.restThird != null) {
            current = loaded;
          }
        }
      }
    } catch (Throwable t) {
      System.err.println("[badasssling] could not read badasssling_pose.json (using the last good values): " + t);
    }

    return current;
  }

  /** Spinning: the hand matrix of the item (from the vanilla tool json, null = none) with the turn put on top of it. */
  public static Matrix4f spin(Matrix4f hand, boolean firstPerson, boolean leftHand, float phase) {

    Mode m = firstPerson ? get().first : get().third;
    return place(hand, m, leftHand, m.spinDirection * (float) (Math.PI * 2.0) * phase);
  }

  /** At rest: the same thing without turning ("restFirst" / "restThird" in the file). */
  public static Matrix4f rest(Matrix4f hand, boolean firstPerson, boolean leftHand) {

    Mode m = firstPerson ? get().restFirst : get().restThird;
    return place(hand, m, leftHand, 0.0f);
  }

  /**
   * The sprite point (pivotX, pivotY) is put on the grip point of the hand (gripX, gripY: where a vanilla tool is held),
   * then the sprite is leaned (tiltX, tiltY) and turned by startAngle + spin around that point.
   */
  private static Matrix4f place(Matrix4f hand, Mode m, boolean leftHand, float spinRadians) {

    float mirror = leftHand ? -1.0f : 1.0f;
    float angle = mirror * ((float) Math.toRadians(m.startAngle) + spinRadians);

    Matrix4f result = new Matrix4f();

    if (hand != null) {
      result.set(hand);
    } else {
      result.setIdentity();
    }

    Matrix4f t = new Matrix4f();
    Matrix4f r = new Matrix4f();

    t.setIdentity();
    t.setTranslation(new javax.vecmath.Vector3f(mirror * m.offsetX / 16.0f, m.offsetY / 16.0f, m.offsetZ / 16.0f));
    result.mul(t);

    t.setIdentity();
    t.setTranslation(new javax.vecmath.Vector3f(m.gripX, m.gripY, 0.0f));
    result.mul(t);

    r.rotX((float) Math.toRadians(m.tiltX));
    result.mul(r);
    r.rotY((float) Math.toRadians(mirror * m.tiltY));
    result.mul(r);
    r.rotZ(angle);
    result.mul(r);

    t.setIdentity();
    t.setTranslation(new javax.vecmath.Vector3f(-m.pivotX, -m.pivotY, 0.0f));
    result.mul(t);

    return result;
  }
}
