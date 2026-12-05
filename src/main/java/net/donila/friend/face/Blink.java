package net.donila.friend.face;

public final class Blink {
   private Blink() {
   }

   public static int gap(double ровное, float среднее, int пол) {
      if (среднее <= 0.0F) {
         return пол;
      } else {
         double доля = -Math.log((double)1.0F - ровное);
         double потолок = (double)среднее * (double)20.0F * (double)5.0F;
         long тиков = Math.round(Math.min(доля * (double)среднее * (double)20.0F, потолок));
         return (int)Math.max((long)пол, Math.min(2147483647L, тиков));
      }
   }
}
