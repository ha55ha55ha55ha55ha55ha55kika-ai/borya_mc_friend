package net.donila.friend.home;

import net.minecraft.util.math.BlockPos;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Zones {
   public static final double ПОЛЕ = (double)1.0F;
   private static final double ЩЕЛЬ = 1.0E-9;

   private Zones() {
   }

   public static List<Зона> зоны(LongOpenHashSet клетки) {
      List<Зона> все = new ArrayList();

      for(LongArrayList постройка : постройки(клетки)) {
         все.add(зона(постройка));
      }

      boolean слили = true;

      label36:
      while(слили) {
         слили = false;

         for(int i = 0; i < все.size(); ++i) {
            for(int j = i + 1; j < все.size(); ++j) {
               if (пересекаются((Зона)все.get(i), (Зона)все.get(j))) {
                  все.set(i, слить((Зона)все.get(i), (Зона)все.get(j)));
                  все.remove(j);
                  слили = true;
                  continue label36;
               }
            }
         }
      }

      return все;
   }

   private static List<LongArrayList> постройки(LongOpenHashSet клетки) {
      LongOpenHashSet осталось = new LongOpenHashSet(клетки);
      List<LongArrayList> все = new ArrayList();

      while(!осталось.isEmpty()) {
         long начало = осталось.iterator().nextLong();
         осталось.remove(начало);
         LongArrayList группа = new LongArrayList();
         группа.add(начало);

         for(int i = 0; i < группа.size(); ++i) {
            long к = группа.getLong(i);
            int x = BlockPos.unpackLongX(к);
            int y = BlockPos.unpackLongY(к);
            int z = BlockPos.unpackLongZ(к);

            for(int dx = -1; dx <= 1; ++dx) {
               for(int dy = -1; dy <= 1; ++dy) {
                  for(int dz = -1; dz <= 1; ++dz) {
                     long сосед = BlockPos.asLong(x + dx, y + dy, z + dz);
                     if (осталось.remove(сосед)) {
                        группа.add(сосед);
                     }
                  }
               }
            }
         }

         все.add(группа);
      }

      return все;
   }

   private static Зона зона(LongArrayList группа) {
      int низ = Integer.MAX_VALUE;
      int верх = Integer.MIN_VALUE;
      LongOpenHashSet колонки = new LongOpenHashSet();

      for(int i = 0; i < группа.size(); ++i) {
         long к = группа.getLong(i);
         низ = Math.min(низ, BlockPos.unpackLongY(к));
         верх = Math.max(верх, BlockPos.unpackLongY(к) + 1);
         колонки.add(BlockPos.asLong(BlockPos.unpackLongX(к), 0, BlockPos.unpackLongZ(к)));
      }

      double[][] точки = new double[колонки.size() * 4][];
      int n = 0;

      double x;
      double z;
      for(LongIterator var6 = колонки.iterator(); var6.hasNext(); точки[n++] = new double[]{x - (double)1.0F, z + (double)1.0F + (double)1.0F}) {
         long к = (Long)var6.next();
         x = (double)BlockPos.unpackLongX(к);
         z = (double)BlockPos.unpackLongZ(к);
         точки[n++] = new double[]{x - (double)1.0F, z - (double)1.0F};
         точки[n++] = new double[]{x + (double)1.0F + (double)1.0F, z - (double)1.0F};
         точки[n++] = new double[]{x + (double)1.0F + (double)1.0F, z + (double)1.0F + (double)1.0F};
      }

      return изТочек(оболочка(точки), низ, верх, группа.size());
   }

   private static Зона слить(Зона а, Зона б) {
      double[][] точки = new double[а.x().length + б.x().length][];
      int n = 0;

      for(int i = 0; i < а.x().length; ++i) {
         точки[n++] = new double[]{а.x()[i], а.z()[i]};
      }

      for(int i = 0; i < б.x().length; ++i) {
         точки[n++] = new double[]{б.x()[i], б.z()[i]};
      }

      return изТочек(оболочка(точки), Math.min(а.низ(), б.низ()), Math.max(а.верх(), б.верх()), а.клеток() + б.клеток());
   }

   private static Зона изТочек(double[][] оболочка, int низ, int верх, int клеток) {
      double[] xs = new double[оболочка.length];
      double[] zs = new double[оболочка.length];

      for(int i = 0; i < оболочка.length; ++i) {
         xs[i] = оболочка[i][0];
         zs[i] = оболочка[i][1];
      }

      return new Зона(xs, zs, низ, верх, клеток);
   }

   static boolean пересекаются(Зона а, Зона б) {
      if (а.низ() <= б.верх() && б.низ() <= а.верх()) {
         return !разделены(а, б) && !разделены(б, а);
      } else {
         return false;
      }
   }

   private static boolean разделены(Зона а, Зона б) {
      int n = а.x().length;

      for(int i = 0; i < n; ++i) {
         int j = (i + 1) % n;
         double nx = а.z()[j] - а.z()[i];
         double nz = а.x()[i] - а.x()[j];
         double аМин = Double.MAX_VALUE;
         double аМакс = -Double.MAX_VALUE;
         double бМин = Double.MAX_VALUE;
         double бМакс = -Double.MAX_VALUE;

         for(int k = 0; k < n; ++k) {
            double p = а.x()[k] * nx + а.z()[k] * nz;
            аМин = Math.min(аМин, p);
            аМакс = Math.max(аМакс, p);
         }

         for(int k = 0; k < б.x().length; ++k) {
            double p = б.x()[k] * nx + б.z()[k] * nz;
            бМин = Math.min(бМин, p);
            бМакс = Math.max(бМакс, p);
         }

         if (аМакс < бМин - 1.0E-9 || бМакс < аМин - 1.0E-9) {
            return true;
         }
      }

      return false;
   }

   static double[][] оболочка(double[][] точки) {
      double[][] p = (double[][])(([[D)точки).clone();
      Arrays.sort(p, (a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(a[1], b[1]));
      double[][] out = new double[p.length * 2][];
      int k = 0;
      double[][] var4 = p;
      int var5 = p.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         double[] q;
         for(q = var4[var6]; k >= 2 && поворот(out[k - 2], out[k - 1], q) <= (double)0.0F; --k) {
         }

         out[k++] = q;
      }

      int i = p.length - 2;

      for(int низ = k + 1; i >= 0; --i) {
         double[] q;
         for(q = p[i]; k >= низ && поворот(out[k - 2], out[k - 1], q) <= (double)0.0F; --k) {
         }

         out[k++] = q;
      }

      return (double[][])Arrays.copyOf(out, Math.max(0, k - 1));
   }

   private static double поворот(double[] a, double[] b, double[] c) {
      return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
   }

   public static record Зона(double[] x, double[] z, int низ, int верх, int клеток) {
   }
}
