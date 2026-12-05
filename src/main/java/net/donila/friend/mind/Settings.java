package net.donila.friend.mind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;

public class Settings {
   public String url = "http://127.0.0.1:11434/v1/chat/completions";
   public String model = "friend";
   public double temperature = 0.7;
   public int maxTokens = 120;
   public int timeoutSeconds = 60;
   public boolean enabled = true;
   public double hearingRange = (double)16.0F;
   public boolean explain = true;
   public boolean showPaths = true;
   public boolean lay = false;
   public int layPause = 8;
   public int ownLoading = 4;
   public double satietyPerMinute = (double)0.5F;
   public double attentionPerMinute = 0.2;
   public double energyPerMinute = 0.14285714285714285;
   public int eatPause = 6;
   public int talkPause = 30;
   public double pickupReach = (double)1.5F;
   public boolean panelOpen = true;
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private static Settings current;
   public double idleStandMinSeconds = (double)4.0F;
   public double idleStandMaxSeconds = (double)15.0F;
   public double idleStandAgainChance = 0.4;
   public double idleShortWalkChance = 0.7;
   public double idleLookAroundMinSeconds = (double)1.5F;
   public double idleLookAroundMaxSeconds = (double)5.0F;
   public double idleStepAsideChance = 0.15;

   public int layPause() {
      return Math.max(0, Math.min(40, this.layPause));
   }

   public int ownLoading() {
      return Math.max(2, Math.min(10, this.ownLoading));
   }

   public double satietyPerMinute() {
      return Math.max((double)0.0F, Math.min((double)10.0F, this.satietyPerMinute));
   }

   public double energyPerMinute() {
      return Math.max((double)0.0F, Math.min((double)10.0F, this.energyPerMinute));
   }

   public double attentionPerMinute() {
      return Math.max((double)0.0F, Math.min((double)10.0F, this.attentionPerMinute));
   }

   public int eatPause() {
      return Math.max(1, Math.min(40, this.eatPause));
   }

   public int talkPause() {
      return Math.max(0, Math.min(200, this.talkPause));
   }

   public double pickupReach() {
      return Math.max((double)0.0F, Math.min((double)8.0F, this.pickupReach));
   }

   public static Settings get() {
      if (current == null) {
         current = load();
      }

      return current;
   }

   public Llm.Settings forRequest() {
      return new Llm.Settings(this.url, this.model, this.temperature, this.maxTokens, this.timeoutSeconds);
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("mcfriend.json");
   }

   private static Settings load() {
      Path path = file();
      if (Files.exists(path, new LinkOption[0])) {
         try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            Settings loaded = (Settings)GSON.fromJson(json, Settings.class);
            if (loaded != null) {
               McFriend.LOGGER.info("Настройки прочитаны: {}", path);
               return loaded;
            }
         } catch (Exception e) {
            McFriend.LOGGER.warn("Не смог прочитать {}, беру значения по умолчанию: {}", path, e.getMessage());
         }
      }

      Settings fresh = new Settings();
      fresh.save();
      return fresh;
   }

   public void save() {
      Path path = file();

      try {
         Files.createDirectories(path.getParent());
         Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
         McFriend.LOGGER.info("Настройки записаны: {}", path);
      } catch (IOException e) {
         McFriend.LOGGER.warn("Не смог записать настройки: {}", e.getMessage());
      }

   }

   public int idleStandMinTicks() {
      return ticks(this.idleStandMinSeconds, (double)1.0F, (double)120.0F);
   }

   public int idleStandMaxTicks() {
      return Math.max(this.idleStandMinTicks(), ticks(this.idleStandMaxSeconds, (double)1.0F, (double)120.0F));
   }

   public double idleStandAgainChance() {
      return share(this.idleStandAgainChance);
   }

   public double idleShortWalkChance() {
      return share(this.idleShortWalkChance);
   }

   public int idleLookAroundMinTicks() {
      return ticks(this.idleLookAroundMinSeconds, (double)0.25F, (double)30.0F);
   }

   public int idleLookAroundMaxTicks() {
      return Math.max(this.idleLookAroundMinTicks(), ticks(this.idleLookAroundMaxSeconds, (double)0.25F, (double)30.0F));
   }

   public double idleStepAsideChance() {
      return share(this.idleStepAsideChance);
   }

   private static int ticks(double seconds, double least, double most) {
      return (int)Math.round(Math.max(least, Math.min(most, seconds)) * (double)20.0F);
   }

   private static double share(double raw) {
      return Math.max((double)0.0F, Math.min((double)1.0F, raw));
   }
}
