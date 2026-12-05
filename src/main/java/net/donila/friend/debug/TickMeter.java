package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.server.MinecraftServer;

public final class TickMeter {
   private static final double BUDGET_MS = (double)50.0F;
   private static final double LOUD_MS = (double)25.0F;
   private static final double CEILING_MS = (double)25.0F;
   private static double afterMs = (double)5.0F;
   private static final double EASE = 0.1;
   private static long searchEnded;
   private static long began;
   private static double searchMs;
   private static int searches;

   private TickMeter() {
   }

   public static void searched(double ms) {
      searchMs += ms;
      ++searches;
      searchEnded = System.nanoTime();
   }

   public static double spent() {
      return (double)(System.nanoTime() - began) / (double)1000000.0F;
   }

   public static double spare() {
      return (double)25.0F - spent() - afterMs;
   }

   public static void begin(MinecraftServer server) {
      began = System.nanoTime();
   }

   public static void end(MinecraftServer server) {
      long now = System.nanoTime();
      double ms = (double)(now - began) / (double)1000000.0F;
      if (searches > 0 && searchEnded > began) {
         double after = (double)(now - searchEnded) / (double)1000000.0F;
         afterMs += (after - afterMs) * 0.1;
      }

      double theirs = ms - searchMs;
      if (ms >= (double)50.0F || theirs >= (double)25.0F) {
         McFriend.LOGGER.warn("ТИК РАСТЯНУЛСЯ: {} мс (норма {}) | поиск пути {} мс за {} раз | виноват {}", new Object[]{String.format("%.1f", ms), String.format("%.0f", (double)50.0F), String.format("%.1f", searchMs), searches, theirs >= (double)25.0F ? "НЕ МЫ — игра" : "мы, и это перебор"});
      }

      searchMs = (double)0.0F;
      searches = 0;
   }
}
