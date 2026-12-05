package net.donila.friend.nodes.built;

public final class Belts {
   private Belts() {
   }

   public static double[] of(String meter) {
      double[] var10000;
      switch (meter) {
         case "сытость" -> var10000 = new double[]{(double)3.0F, (double)5.0F, (double)7.0F};
         case "отношения" -> var10000 = new double[]{(double)1.0F, (double)4.0F, (double)6.0F, (double)8.0F};
         case "желание внимания" -> var10000 = new double[0];
         default -> throw new IllegalArgumentException("показателя «" + meter + "» словарь нод не знает — правь пояса в ноды.html");
      }

      return var10000;
   }
}
