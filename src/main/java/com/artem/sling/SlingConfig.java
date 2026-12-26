package com.artem.sling;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Config file: config/badasssling.json (created on first launch, edit it and restart the game).
 */
public class SlingConfig {

  /** One kind of sling ammo. */
  public static class Ammo {

    public String id = "stone";
    public List<String> items = new ArrayList<>();  // "modid:name", "modid:name:meta" or "ore:oreDictName"
    public float damageMultiplier = 1;
    public float armorPiercePercent = 30;           // this part of the damage ignores armor

    public Ammo() {
      // for Gson
    }

    public Ammo(String id, String item, float multiplier, float pierce) {

      this.id = id;
      this.items.add(item);
      this.damageMultiplier = multiplier;
      this.armorPiercePercent = pierce;
    }
  }

  /** Numbers of one grenade type. */
  public static class Grenade {

    public String id = "";
    public float damageMultiplier = 0.8f;   // of the sling damage, used when a slung grenade hits a mob
    public float speedMultiplier = 0.8f;
    public int shieldDamage = 0;            // durability taken from a blocking shield by a direct hit
    public float armorPiercePercent = 0;

    public Grenade() {
      // for Gson
    }

    public Grenade(String id, float damage, float speed, int shield, float pierce) {

      this.id = id;
      this.damageMultiplier = damage;
      this.speedMultiplier = speed;
      this.shieldDamage = shield;
      this.armorPiercePercent = pierce;
    }
  }

  public static class Data {

  public boolean debug = false;              // prints what the grenade code does into the chat (turn off when everything works)
    public String readme = "Edit and restart the game. 20 ticks = 1 second. Item format: modid:name, modid:name:meta, ore:oreDictName.";

    // --- sling ---
    public int slingDurability = 300;
    public int turnTicks = 24;                 // one full turn of the sling (1.2 s)
    public int maxTurns = 9;                   // after this many turns the sling lets go by itself
    public float[] turnDamageMin = {6, 8, 15, 21, 21, 21, 21, 21, 21};   // damage after 1st, 2nd, 3rd... turn (last value is reused)
    public float[] turnDamageMax = {7, 12, 16, 22, 22, 22, 22, 22, 22};
    public double projectileSpeed = 4.5;       // blocks per tick (arrow at full draw is about 3)
    public float projectileGravity = 0.04f;    // arrow is 0.05
    public int projectileLifeTicks = 100;
    public int statusChancePercent = 15;       // chance of nausea + slowness on hit
    public int statusTicks = 100;
    public int shieldMinDurability = 100;      // a shield with LESS durability left than this does not stop sling shots
    public int grenadeMinTurns = 3;            // a grenade is only let go after this many full turns (earlier release does nothing)

    // --- grenades ---
    public int prepTicks = 25;                 // hold the button this long before a grenade can be thrown
    public double handThrowSpeed = 1.7;        // thrown by hand, before the grenade's own speed multiplier (x0.8). 1.7 is about 11 blocks looking straight ahead
    public boolean slowdownWhileUsing = false;  // true = slow walking while spinning the sling or preparing a grenade (like a bow)
    public double slingGrenadeSpeed = 4.5;     // grenade let go from the sling, before the grenade's own speed multiplier (x0.8); same scale as projectileSpeed
    public boolean bombKeepChunksLoaded = true; // lit bombs keep their chunk loaded, so they explode on time however far you are
    public float handThrowLiftDegrees = 0;     // optional arc: grenades thrown by hand are aimed this many degrees above where you look (0 = straight)
    public float grenadeGravity = 0.05f;
    public int sparks = 150;                   // clay grenade: sparks in the burst (a dense wall of fire)
    public float sparkRadius = 4;
    public int farSparks = 8;                  // a few sparks that fly much further
    public float farSparkRadius = 12;
    public float sparkFireChance = 0.9f;       // chance that a landing spark lights a fire
    public float sparkHeight = 3;

    // cast iron bomb
    public float bombFuseSeconds = 5.2f;       // from the moment the cap is pulled
    public int bombLightTicks = 20;            // the sling swing needs this long before a bomb is loaded (time for the cap); its timer counts from the start of the swing
    public float bombBounciness = 0.25f;      // share of speed kept going away from a surface after a bounce (was 0.45)
    public float bombEntityBounce = 0.125f;    // how hard the bomb springs off a mob (1 = the old strength, 0.125 = 8 times weaker)
    public float bombSlide = 0.55f;            // share of speed kept along the surface after a bounce / while rolling
    public float bombBlastRadius = 4;
    public float bombBlastDamage = 10;
    public int fragments = 300;
    public float fragmentDamage = 20;
    public float fragmentRange = 50;
    public int fragmentEffectSeconds = 6;      // nausea, slowness, blindness
    public float bombBreakHardness = 2.0f;     // blocks up to a plank's hardness are broken
    public float bombBreakRadius = 3;
    public float bombBreakChance = 0.5f;

    // bees
    public int beesMin = 5;
    public int beesMax = 6;
    public int beeLifeTicks = 3600;
    public float beeHealth = 2;
    public float beeWaterDamage = 1;           // damage a bee takes every half second while in water
    public float beeDamage = 1.5f;
    public int beePoisonChancePercent = 30;
    public int beePoisonSeconds = 4;
    public float beeParticleScale = 0.1f;      // size of the bee flickers (1 = the old, big size)

    // glass grenade
    public float cloudStartRadius = 4;
    public float cloudMaxRadius = 20;
    public int cloudGrowTicks = 60;            // the radius grows by 1 block this often (60 ticks = 3 seconds)
    public int cloudLifeSeconds = 90;          // how long the whole cloud lives (it grows first, then stays at full size until this runs out)
    public int cloudEffectSeconds = 15;

    public List<Ammo> ammo = new ArrayList<>();
    public List<Grenade> grenades = new ArrayList<>();
  }

  private static Data data = new Data();

  public static Data get() {

    return data;
  }

  public static Grenade grenade(String id) {

    for (Grenade g : data.grenades) {

      if (g.id.equals(id)) {
        return g;
      }
    }

    return new Grenade(id, 0.8f, 0.8f, 0, 0);
  }

  public static void load(File configDir) {

    File file = new File(configDir, "badasssling.json");
    Gson gson = new GsonBuilder().setPrettyPrinting().create();
    Data loaded = null;
    boolean broken = false;

    if (file.exists()) {

      try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
        loaded = gson.fromJson(reader, Data.class);

      } catch (Exception e) {
        broken = true;
        System.err.println("[badasssling] could not read " + file + ", using defaults (the file is NOT overwritten): " + e);
      }
    }

    if (loaded == null || loaded.ammo == null || loaded.ammo.isEmpty() || loaded.grenades == null || loaded.grenades.isEmpty()) {
      loaded = defaults();

      if (!broken) {

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
          gson.toJson(loaded, writer);

        } catch (Exception e) {
          System.err.println("[badasssling] could not write " + file + ": " + e);
        }
      }
    }

    data = loaded;
  }

  private static Data defaults() {

    Data d = new Data();
    d.ammo.add(new Ammo("stone", "ore:rock", 1.0f, 30));
    d.ammo.add(new Ammo("iron", "minecraft:iron_nugget", 1.3f, 30));
    d.ammo.add(new Ammo("gold", "minecraft:gold_nugget", 1.4f, 60));
    d.ammo.add(new Ammo("lead", "ore:nuggetLead", 1.6f, 40));

    d.grenades.add(new Grenade("clay_grenade", 0.8f, 0.8f, 100, 0));
    d.grenades.add(new Grenade("blue_clay_grenade", 0.8f, 0.8f, 100, 0));
    d.grenades.add(new Grenade("cast_iron_bomb", 1.1f, 0.8f, 0, 20));
    d.grenades.add(new Grenade("beenade", 0.8f, 0.8f, 0, 0));
    d.grenades.add(new Grenade("glass_grenade", 0.4f, 0.8f, 0, 0));
    return d;
  }

  public static float turnDamageMin(int turns) {

    return pick(data.turnDamageMin, turns);
  }

  public static float turnDamageMax(int turns) {

    return pick(data.turnDamageMax, turns);
  }

  private static float pick(float[] values, int turns) {

    if (values == null || values.length == 0) {
      return 1;
    }

    return values[Math.max(0, Math.min(turns - 1, values.length - 1))];
  }

  public static List<String> idsOf(List<Ammo> list) {

    List<String> ids = new ArrayList<>();

    for (Ammo a : list) {
      ids.add(a.id);
    }

    return Arrays.asList(ids.toArray(new String[0]));
  }
}
