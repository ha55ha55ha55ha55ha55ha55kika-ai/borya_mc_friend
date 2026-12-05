package net.donila.friend.client.skills;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class BoryaFace {
   static final int W = 64;
   private static final int K = 5;
   private static final int OX = 12;
   private static final int OY = 9;
   private static final int[][] ОШЕЙНИК = new int[][]{{-2075574, -5231066, -8774633}, {-2419, -668633, -4954838}};
   private static final String[] КОЛОКОЛЬЧИК = new String[]{"..jfj..", ".fhkhf.", "fhkkihf", "fhkiihf", "fhiiihf", "jfhhhfj", "..jjj.."};
   private static final String[] БИРКА = new String[]{".hhh.", "hgigh", "hi.ih", "hiiih", "higih", "hiiih", ".hhh."};

   private BoryaFace() {
   }

   private static int цветКолокольчика(char c) {
      int var10000;
      switch (c) {
         case 'f':
            var10000 = -2910670;
            break;
         case 'g':
         case 'j':
         default:
            var10000 = -6533354;
            break;
         case 'h':
            var10000 = -76231;
            break;
         case 'i':
            var10000 = -5041;
            break;
         case 'k':
            var10000 = -2419;
      }

      return var10000;
   }

   private static int цветБирки(char c) {
      int var10000;
      switch (c) {
         case 'h' -> var10000 = -10730473;
         case 'i' -> var10000 = -1652852;
         default -> var10000 = -3232659;
      }

      return var10000;
   }

   private static int окр(double v) {
      return (int)Math.floor(v + (double)0.5F);
   }

   private static void прямо(int[] p, double x0, double y0, double x1, double y1, int цвет) {
      int a = окр(x0);
      int b = окр(y0);
      int c = окр(x1);
      int d = окр(y1);

      for(int y = Math.max(0, b); y < Math.min(64, d); ++y) {
         for(int x = Math.max(0, a); x < Math.min(64, c); ++x) {
            p[y * 64 + x] = цвет;
         }
      }

   }

   private static void узором(int[] p, String[] узор, boolean колокольчик, double x0, double y0, double s) {
      for(int j = 0; j < узор.length; ++j) {
         for(int i = 0; i < узор[j].length(); ++i) {
            char c = узор[j].charAt(i);
            if (c != '.') {
               прямо(p, x0 + (double)i * s, y0 + (double)j * s, x0 + (double)(i + 1) * s, y0 + (double)(j + 1) * s, колокольчик ? цветКолокольчика(c) : цветБирки(c));
            }
         }
      }

   }

   private static double между(double v, double a, double b) {
      return Math.max(a, Math.min(b, v));
   }

   static int[] нарисовать(int[] шкура, int шкураW, int ступень, double[][] зр, double веко, boolean толькоОшейник) {
      int[] p = new int[4096];
      if (!толькоОшейник) {
         слой(p, шкура, шкураW, 8);

         for(int e = 0; e < 2; ++e) {
            boolean левый = e == 0;
            double ex0 = левый ? -0.05 : 5.2;
            double ex1 = левый ? 2.8 : 8.05;
            double wx0 = левый ? -0.69 : 8.05;
            double wx1 = левый ? -0.05 : 8.69;
            double px0 = левый ? 0.35 : 5.6;
            прямо(p, X(ex0), Y(2.98), X(ex1), Y(7.01), -2714);
            прямо(p, X(wx0), Y(3.72), X(wx1), Y(6.18), -2714);
            прямо(p, X(ex0), Y(6.2), X(ex1), Y(7.01), -71401);
            double зx = левый ? между(зр[e][0], -1.04, 0.4) : между(зр[e][0], -0.4, 1.04);
            double зy = между(зр[e][1], -0.85, (double)0.75F);
            прямо(p, X(px0 + зx), Y(3.85 + зy), X(px0 + зx + 2.05), Y(6.05 + зy), -15790321);
            if (веко > (double)0.0F) {
               double нв = 2.98 + веко * 4.029999999999999;
               прямо(p, X(ex0), Y(2.98), X(ex1), Y(нв), -16119286);
               прямо(p, X(wx0), Y(3.72), X(wx1), Y(Math.min(6.18, нв)), -16119286);
            }
         }

         слой(p, шкура, шкураW, 40);
      }

      if (ступень < 2) {
         return p;
      } else {
         int[] кр = ОШЕЙНИК[ступень == 5 ? 1 : 0];
         double x0 = (double)17.0F;
         double x1 = (double)47.0F;
         double y0 = (double)49.0F;
         double h = (double)5.0F;
         int т = Math.max(1, окр((double)1.25F));
         прямо(p, x0, y0, x1, y0 + h, кр[1]);
         прямо(p, x0, y0, x1, y0 + (double)т, кр[0]);
         прямо(p, x0, y0 + h - (double)т, x1, y0 + h, кр[2]);
         if (ступень == 5) {
            for(double xi : new double[]{x0 + (double)6.0F, x0 + (double)23.0F}) {
               прямо(p, xi, y0 + (double)т, xi + (double)2.5F, y0 + h - (double)т, -544);
            }
         }

         double s = 1.4285714285714286;
         if (ступень >= 3) {
            узором(p, КОЛОКОЛЬЧИК, true, (double)32.0F - (double)3.5F * s, y0 + h - s, s);
         }

         if (ступень == 4) {
            узором(p, БИРКА, false, (double)32.0F - (double)3.5F * s - 8.928571428571429 - (double)1.0F, y0 + h - s, 1.7857142857142858);
         }

         return p;
      }
   }

   static String ключ(int ступень, double[][] зр, double веко) {
      StringBuilder к = (new StringBuilder()).append(ступень);

      for(int e = 0; e < 2; ++e) {
         boolean левый = e == 0;
         double px0 = левый ? 0.35 : 5.6;
         double зx = левый ? между(зр[e][0], -1.04, 0.4) : между(зр[e][0], -0.4, 1.04);
         double зy = между(зр[e][1], -0.85, (double)0.75F);
         к.append('|').append(окр(X(px0 + зx))).append(',').append(окр(X(px0 + зx + 2.05))).append(',').append(окр(Y(3.85 + зy))).append(',').append(окр(Y(6.05 + зy)));
      }

      if (веко > (double)0.0F) {
         double нв = 2.98 + веко * 4.029999999999999;
         к.append("|в").append(окр(Y(нв))).append(',').append(окр(Y(Math.min(6.18, нв))));
      }

      return к.toString();
   }

   private static double X(double v) {
      return (double)12.0F + v * (double)5.0F;
   }

   private static double Y(double v) {
      return (double)9.0F + v * (double)5.0F;
   }

   private static void слой(int[] p, int[] шкура, int шкураW, int du) {
      for(int v = 0; v < 8; ++v) {
         for(int u = 0; u < 8; ++u) {
            int c = шкура[(8 + v) * шкураW + du + u];
            if (c >>> 24 > 0) {
               прямо(p, (double)(12 + u * 5), (double)(9 + v * 5), (double)(12 + (u + 1) * 5), (double)(9 + (v + 1) * 5), -16777216 | c & 16777215);
            }
         }
      }

   }
}
