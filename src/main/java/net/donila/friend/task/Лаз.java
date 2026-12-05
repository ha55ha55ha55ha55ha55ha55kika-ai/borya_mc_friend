package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap.Type;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;

final class Лаз {
   static final int КОРОБКА = 40;
   static final int УЗЛОВ = 150000;
   static final int ВЕС = 110;
   static final int ШАГ = 6;
   static final int ПОДЛОЖИТЬ = 30;
   static final int ПОД_СЕБЯ = 20;
   static final double ОТ_ХОДА = (double)8.0F;
   static final double ОТ_ЗЛОГО = (double)12.0F;
   static final int ХОТЬ_НА = 6;
   private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
   private static final int НЕЛЬЗЯ = -1;
   private final ServerWorld мир;
   private final BoryaEntity who;
   private final СвояШахта шахта;
   private final BlockPos старт;
   private final List<ХодЗлого> ходы;
   private final List<Vec3d> злые;
   private final Heat жар;
   private final Placed твоё;
   private final PriorityQueue<Узел> очередь = new PriorityQueue();
   private final Map<Long, Integer> лучшее = new HashMap();
   private final Map<Long, Long> откуда = new HashMap();
   private final Map<Long, Integer> пустить = new HashMap();
   private final Map<Long, Integer> полы = new HashMap();
   private final Map<Long, Integer> верхи = new HashMap();
   private final BlockPos.Mutable клетка = new BlockPos.Mutable();
   private int номер;
   private int узлов;
   private boolean готово;
   private List<BlockPos> путь;
   private boolean доЗемли;
   private long высокий = -1L;
   private int высокийY;

   Лаз(ServerWorld мир, BoryaEntity who, СвояШахта шахта, BlockPos старт, List<ХодЗлого> ходы, List<Vec3d> злые) {
      this.мир = мир;
      this.who = who;
      this.шахта = шахта;
      this.старт = старт.toImmutable();
      this.ходы = List.copyOf(ходы);
      this.злые = List.copyOf(злые);
      this.жар = Heat.of(мир);
      this.твоё = Placed.of(мир);
      this.высокийY = старт.getY();
      long ключ = this.ключ(старт.getX(), старт.getY(), старт.getZ());
      this.лучшее.put(ключ, 0);
      this.очередь.add(new Узел(this.оценка(старт.getX(), старт.getY(), старт.getZ()), 0, ключ, this.номер++));
   }

   boolean готово() {
      return this.готово;
   }

   List<BlockPos> путь() {
      return this.путь;
   }

   int узлов() {
      return this.узлов;
   }

   boolean доЗемли() {
      return this.доЗемли;
   }

   boolean шаг(int бюджет) {
      int i = 0;

      while(true) {
         if (i < бюджет && !this.готово) {
            Узел у = (Узел)this.очередь.poll();
            if (у != null && this.узлов++ <= 150000) {
               if ((Integer)this.лучшее.getOrDefault(у.ключ, Integer.MAX_VALUE) >= у.цена) {
                  int x = this.x(у.ключ);
                  int y = this.y(у.ключ);
                  int z = this.z(у.ключ);
                  if (this.наЗемле(x, y, z)) {
                     this.доЗемли = true;
                     this.собрать(у.ключ);
                     return true;
                  }

                  if (y > this.высокийY) {
                     this.высокийY = y;
                     this.высокий = у.ключ;
                  }

                  if (x == this.старт.getX() && z == this.старт.getZ() && y <= this.старт.getY()) {
                     int блок = this.пустить(x, y - 1, z);
                     if (блок != -1 && this.пол(x, y - 1, z) == 0 && !this.жарко(x, y - 1, z)) {
                        this.открыть(у, x, y - 1, z, у.цена + блок + 6 + 20);
                     }
                  }

                  for(int[] с : СТОРОНЫ) {
                     int nx = x + с[0];
                     int nz = z + с[1];
                     if (Math.abs(nx - this.старт.getX()) <= 40 && Math.abs(nz - this.старт.getZ()) <= 40) {
                        int ноги = this.пустить(nx, y, nz);
                        int голова = this.пустить(nx, y + 1, nz);
                        if (ноги != -1 && голова != -1) {
                           int пол = this.пол(nx, y, nz);
                           if (пол != -1 && !this.жарко(nx, y, nz)) {
                              this.открыть(у, nx, y, nz, у.цена + ноги + голова + пол + 6);
                           }
                        }

                        if (голова != -1 && (у.ключ != this.ключ(this.старт.getX(), this.старт.getY(), this.старт.getZ()) || !this.сыпучее(x, y + 2, z) && !this.сыпучее(x, y + 3, z))) {
                           int надСобой = this.пустить(x, y + 2, z);
                           int выше = this.пустить(nx, y + 2, nz);
                           if (надСобой != -1 && выше != -1) {
                              int пол = this.пол(nx, y + 1, nz);
                              if (пол != -1 && !this.жарко(nx, y + 1, nz)) {
                                 this.открыть(у, nx, y + 1, nz, у.цена + надСобой + голова + выше + пол + 6);
                              }
                           }
                        }

                        if (ноги != -1 && голова != -1) {
                           int ниже = this.пустить(nx, y - 1, nz);
                           if (ниже != -1) {
                              int пол = this.пол(nx, y - 1, nz);
                              if (пол != -1 && !this.жарко(nx, y - 1, nz)) {
                                 this.открыть(у, nx, y - 1, nz, у.цена + ноги + голова + ниже + пол + 6);
                              }
                           }
                        }
                     }
                  }
               }

               ++i;
               continue;
            }

            if (this.высокий >= 0L && this.высокийY >= this.старт.getY() + 6) {
               this.собрать(this.высокий);
            } else {
               this.готово = true;
               this.путь = null;
            }

            return true;
         }

         return this.готово;
      }
   }

   private void открыть(Узел от, int x, int y, int z, int цена) {
      long ключ = this.ключ(x, y, z);
      if (цена < (Integer)this.лучшее.getOrDefault(ключ, Integer.MAX_VALUE)) {
         this.лучшее.put(ключ, цена);
         this.откуда.put(ключ, от.ключ);
         this.очередь.add(new Узел(цена + this.оценка(x, y, z), цена, ключ, this.номер++));
      }
   }

   private int оценка(int x, int y, int z) {
      return Math.max(0, this.верх(x, z) - y) * 110;
   }

   private void собрать(long ключ) {
      List<BlockPos> путь = new ArrayList();

      for(Long к = ключ; к != null && this.откуда.containsKey(к); к = (Long)this.откуда.get(к)) {
         путь.add(new BlockPos(this.x(к), this.y(к), this.z(к)));
      }

      Collections.reverse(путь);
      this.готово = true;
      this.путь = путь;
   }

   private long ключ(int x, int y, int z) {
      return (long)(x - this.старт.getX() + 64) << 32 | (long)(z - this.старт.getZ() + 64) << 16 | (long)(y + 128);
   }

   private int x(long ключ) {
      return (int)(ключ >> 32 & 65535L) - 64 + this.старт.getX();
   }

   private int z(long ключ) {
      return (int)(ключ >> 16 & 65535L) - 64 + this.старт.getZ();
   }

   private int y(long ключ) {
      return (int)(ключ & 65535L) - 128;
   }

   private int верх(int x, int z) {
      long ключ = (long)x << 32 ^ (long)z & 4294967295L;
      Integer был = (Integer)this.верхи.get(ключ);
      if (был != null) {
         return был;
      } else {
         int верх = this.мир.getTopY(Type.field_13203, x, z);
         this.верхи.put(ключ, верх);
         return верх;
      }
   }

   private boolean наЗемле(int x, int y, int z) {
      if (y >= this.верх(x, z) && y >= Where.рельеф(this.мир, x, z, Type.field_13195)) {
         for(Vec3d з : this.злые) {
            if (з.squaredDistanceTo((double)x + (double)0.5F, (double)y, (double)z + (double)0.5F) < (double)144.0F) {
               return false;
            }
         }

         for(ХодЗлого ход : this.ходы) {
            if (ход.доКлетки(x, y, z) < (double)8.0F) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private int пустить(int x, int y, int z) {
      long ключ = this.ключ(x, y, z);
      Integer было = (Integer)this.пустить.get(ключ);
      if (было != null) {
         return было;
      } else {
         int цена = this.считать(x, y, z);
         this.пустить.put(ключ, цена);
         return цена;
      }
   }

   private int считать(int x, int y, int z) {
      BlockPos.Mutable p = this.клетка.set(x, y, z);
      if (y - 1 > this.мир.getBottomY() && y + 2 < this.мир.getTopY() && this.мир.canSetBlock(p)) {
         BlockState s = this.мир.getBlockState(p);
         if (!s.getFluidState().isEmpty()) {
            return -1;
         } else if (Трасса.пусто(this.мир, p, s)) {
            if (Трасса.вредит(s)) {
               return -1;
            } else {
               for(ХодЗлого ход : this.ходы) {
                  if (ход.есть(p)) {
                     return -1;
                  }
               }

               return 0;
            }
         } else {
            return !Трасса.ломается(this.мир, this.who, this.шахта, this.твоё, p, s, true) ? -1 : 6 + (int)(s.getHardness(this.мир, p) * 8.0F);
         }
      } else {
         return -1;
      }
   }

   private int пол(int x, int y, int z) {
      long ключ = this.ключ(x, y, z);
      Integer было = (Integer)this.полы.get(ключ);
      if (было != null) {
         return было;
      } else {
         BlockPos.Mutable p = this.клетка.set(x, y - 1, z);
         BlockState пол = this.мир.getBlockState(p);
         int цена;
         if (пол.getFluidState().isEmpty() && !пол.isOf(Blocks.field_10092)) {
            if (пол.isSideSolidFullSquare(this.мир, p, Direction.field_11036)) {
               цена = 0;
            } else {
               цена = Трасса.пусто(this.мир, p, пол) ? 30 : -1;
            }
         } else {
            цена = -1;
         }

         this.полы.put(ключ, цена);
         return цена;
      }
   }

   private boolean сыпучее(int x, int y, int z) {
      return this.мир.getBlockState(this.клетка.set(x, y, z)).getBlock() instanceof FallingBlock;
   }

   private boolean жарко(int x, int y, int z) {
      for(int yy = y; yy <= y + 1; ++yy) {
         if (Трасса.жарПосле(this.мир, this.жар, this.клетка.set(x, yy, z)) <= 3) {
            return true;
         }
      }

      return false;
   }

   private static record Узел(int оценка, int цена, long ключ, int номер) implements Comparable<Узел> {
      public int compareTo(Узел другой) {
         return this.оценка != другой.оценка ? Integer.compare(this.оценка, другой.оценка) : Integer.compare(this.номер, другой.номер);
      }
   }
}
