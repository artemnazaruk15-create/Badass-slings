package com.artem.sling;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.Side;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Reads the mod's own .lang files (assets/&lt;modid&gt;/lang/&lt;language&gt;.lang) straight from the jar,
 * so translations work no matter what the game's own language loader does.
 * Order: current language, en_us, the game's own loader, built-in fallback text.
 */
@SuppressWarnings("deprecation")
public class Names {

  private static final Map<String, Map<String, String>> CACHE = new HashMap<>();

  public static String translate(String modid, String key, String fallback) {

    String value = lookup(modid, currentLanguage(), key);

    if (value == null) {
      value = lookup(modid, "en_us", key);
    }

    if (value == null && net.minecraft.util.text.translation.I18n.canTranslate(key)) {
      value = net.minecraft.util.text.translation.I18n.translateToLocal(key);
    }

    return (value != null) ? value : fallback;
  }

  public static ITextComponent component(String modid, String key, String fallback) {

    return new TextComponentString(translate(modid, key, fallback));
  }

  private static String currentLanguage() {

    try {
      if (FMLCommonHandler.instance().getSide() == Side.CLIENT) {
        return ClientHelper.languageCode();
      }
    } catch (Throwable ignored) {
      // fall through to the default
    }

    return "en_us";
  }

  private static synchronized String lookup(String modid, String language, String key) {

    String id = modid + "/" + language;
    Map<String, String> map = CACHE.get(id);

    if (map == null) {
      map = load("/assets/" + modid + "/lang/" + language + ".lang");
      CACHE.put(id, map);
    }

    return map.get(key);
  }

  private static Map<String, String> load(String path) {

    Map<String, String> map = new HashMap<>();

    try (InputStream stream = Names.class.getResourceAsStream(path)) {

      if (stream == null) {
        return map;
      }

      BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
      String line;

      while ((line = reader.readLine()) != null) {
        line = line.trim();

        if (line.startsWith("\uFEFF")) {
          line = line.substring(1);
        }

        int eq = line.indexOf('=');

        if (line.isEmpty() || line.startsWith("#") || eq <= 0) {
          continue;
        }

        map.put(line.substring(0, eq).trim(), line.substring(eq + 1));
      }

    } catch (Exception e) {
      System.err.println("[badasssling] Could not read lang file " + path + ": " + e);
    }

    return map;
  }
}
