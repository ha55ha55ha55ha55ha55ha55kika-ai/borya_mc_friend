package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

@Environment(EnvType.CLIENT)
public final class FrameMeter {
   private static final double LOUD_MS = (double)40.0F;
   private static final double AWFUL_MS = (double)100.0F;
   private static final long WINDOW_NS = 60000000000L;
   private static long previous;
   private static long windowBegan;
   private static int stalls;
   private static double worst;

   private FrameMeter() {
   }

   public static void frame(WorldRenderContext context) {
      long now = System.nanoTime();
      if (previous != 0L && now - previous <= 1000000000L) {
         double ms = (double)(now - previous) / (double)1000000.0F;
         previous = now;
         if (ms >= (double)40.0F) {
            ++stalls;
            worst = Math.max(worst, ms);
            McFriend.LOGGER.warn("КАДР ЗАСТРЯЛ: {} мс{}", String.format("%.0f", ms), ms >= (double)100.0F ? " — это уже видно невооружённым глазом" : "");
         }

         if (now - windowBegan >= 60000000000L) {
            if (stalls > 0) {
               McFriend.LOGGER.warn("ЗА МИНУТУ: застреваний {}, самое долгое {} мс", stalls, String.format("%.0f", worst));
            }

            windowBegan = now;
            stalls = 0;
            worst = (double)0.0F;
         }

      } else {
         previous = now;
         windowBegan = now;
      }
   }
}
