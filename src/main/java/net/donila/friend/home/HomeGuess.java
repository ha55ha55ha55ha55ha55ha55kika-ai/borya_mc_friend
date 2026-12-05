package net.donila.friend.home;

import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AbstractSkullBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.chunk.WorldChunk;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.donila.friend.move.Terrain;

public final class HomeGuess {
   public static final double ОСНОВА = -2.74;
   public static final double ЗАПАС = 0.05;
   private static final int НУЖНО_КЛЕТОК = 2;
   private static final int ТЕСНО_ДО = 3;
   private static final int ОКРЕСТ = 5;
   private static final int ВЫХОД_ЗА = 3;
   private static final int ПОТОЛОК = 3;
   public static final double ПРИРОДНЫЕ = -0.33;
   public static final double ОБЖИТО_ВЕС = 1.2;
   public static final double ОБЖИТО_ЗА = (double)1200.0F;
   private static final int ОБЖИТО_ЗАПАС = 2;
   private static final int ДОРАСТИТЬ_ДО = 32768;
   private static final int МЕСТ_ДО = 16384;
   private static final int ОБХОД_ДО = 4096;
   private static final int ПРЫЖОК = 3;

   private HomeGuess() {
   }

   public static Ступень ступень(double p) {
      Ступень итог = HomeGuess.Ступень.ПОСТРОЙКА;

      for(Ступень с : HomeGuess.Ступень.values()) {
         if (p >= с.от) {
            итог = с;
         }
      }

      return итог;
   }

   public static Ступень ступень(double p, Ступень было) {
      if (было == null) {
         return ступень(p);
      } else {
         Ступень[] все = HomeGuess.Ступень.values();

         int i;
         for(i = было.ordinal(); i + 1 < все.length && p >= все[i + 1].от + 0.05; ++i) {
         }

         while(i > 0 && p < все[i].от - 0.05) {
            --i;
         }

         return все[i];
      }
   }

   public static String словами(int улики) {
      StringBuilder s = new StringBuilder();

      for(Улика у : HomeGuess.Улика.values()) {
         if ((улики & у.бит()) != 0) {
            s.append(s.isEmpty() ? "" : ", ").append(у.слово);
         }
      }

      return s.toString();
   }

   public static String материалом(float[] доли) {
      List<Материал> порядок = new ArrayList(List.of(HomeGuess.Материал.values()));
      порядок.sort(Comparator.comparingDouble((мx) -> (double)доли[мx.ordinal()]).reversed());
      StringBuilder s = new StringBuilder();

      for(Материал м : порядок) {
         if (доли[м.ordinal()] >= 0.05F) {
            s.append(s.isEmpty() ? "" : ", ").append(String.format(Locale.ROOT, "%s %.0f%%", м.слово, доли[м.ordinal()] * 100.0F));
         }
      }

      return s.toString();
   }

   public static double вероятность(Признаки п) {
      double сумма = -2.74;

      for(Улика у : HomeGuess.Улика.values()) {
         if (п.есть(у)) {
            сумма += у.вес;
         }
      }

      for(Материал м : HomeGuess.Материал.values()) {
         сумма += м.вес * (double)п.доля(м);
      }

      сумма += -0.33 * (double)п.природные();
      сумма += 1.2 * (double)п.обжито();
      return (double)1.0F / ((double)1.0F + Math.exp(-сумма));
   }

   public static List<Оценка> оценить(ServerWorld level, BlockPos центр, int радиус) {
      return оценить(level, центр, радиус, (ServerPlayerEntity)null);
   }

   public static List<Оценка> оценить(ServerWorld level, BlockPos центр, int радиус, ServerPlayerEntity игрок) {
      LongOpenHashSet клетки = клетки(level, центр, радиус);
      List<Оценка> все = new ArrayList();

      for(Zones.Зона зона : Zones.зоны(клетки)) {
         Признаки п = признаки(level, зона, клетки, игрок);
         все.add(new Оценка(зона, п, вероятность(п)));
      }

      все.sort(Comparator.comparingDouble(Оценка::вероятность).reversed());
      return все;
   }

   public static Optional<Оценка> дом(ServerWorld level, BlockPos центр, int радиус) {
      return дом(level, центр, радиус, (ServerPlayerEntity)null);
   }

   public static Optional<Оценка> дом(ServerWorld level, BlockPos центр, int радиус, ServerPlayerEntity игрок) {
      List<Оценка> все = оценить(level, центр, радиус, игрок);
      return !все.isEmpty() && ((Оценка)все.get(0)).дом() ? Optional.of((Оценка)все.get(0)) : Optional.empty();
   }

   private static LongOpenHashSet клетки(ServerWorld level, BlockPos центр, int радиус) {
      Placed отметки = Placed.of(level);
      LongOpenHashSet клетки = new LongOpenHashSet(отметки.рядом(центр, радиус));
      LongArrayList очередь = new LongArrayList();
      LongIterator var6 = клетки.iterator();

      while(var6.hasNext()) {
         long к = (Long)var6.next();
         if (Math.abs(BlockPos.unpackLongX(к) - центр.getX()) == радиус || Math.abs(BlockPos.unpackLongY(к) - центр.getY()) == радиус || Math.abs(BlockPos.unpackLongZ(к) - центр.getZ()) == радиус) {
            очередь.add(к);
         }
      }

      BlockPos.Mutable сосед = new BlockPos.Mutable();

      while(!очередь.isEmpty() && клетки.size() < 32768) {
         long к = очередь.removeLong(очередь.size() - 1);
         int x = BlockPos.unpackLongX(к);
         int y = BlockPos.unpackLongY(к);
         int z = BlockPos.unpackLongZ(к);

         for(int dx = -1; dx <= 1; ++dx) {
            for(int dy = -1; dy <= 1; ++dy) {
               for(int dz = -1; dz <= 1; ++dz) {
                  long с = BlockPos.asLong(x + dx, y + dy, z + dz);
                  if (!клетки.contains(с) && отметки.есть(сосед.set(x + dx, y + dy, z + dz))) {
                     клетки.add(с);
                     очередь.add(с);
                  }
               }
            }
         }
      }

      return клетки;
   }

   public static Признаки признаки(ServerWorld level, Zones.Зона зона, LongOpenHashSet клетки) {
      return признаки(level, зона, клетки, (ServerPlayerEntity)null);
   }

   public static Признаки признаки(ServerWorld level, Zones.Зона зона, LongOpenHashSet клетки, ServerPlayerEntity игрок) {
      int улики = HomeGuess.Улика.СТЕНЫ.бит();
      int[] материал = new int[HomeGuess.Материал.values().length];
      int x0 = (int)Math.floor(мин(зона.x()));
      int x1 = (int)Math.ceil(макс(зона.x())) - 1;
      int z0 = (int)Math.floor(мин(зона.z()));
      int z1 = (int)Math.ceil(макс(зона.z())) - 1;
      BlockPos.Mutable pos = new BlockPos.Mutable();
      LongIterator var11 = клетки.iterator();

      while(var11.hasNext()) {
         long к = (Long)var11.next();
         int x = BlockPos.unpackLongX(к);
         int y = BlockPos.unpackLongY(к);
         int z = BlockPos.unpackLongZ(к);
         if (y >= зона.низ() && y < зона.верх() && внутри(зона, (double)x + (double)0.5F, (double)z + (double)0.5F)) {
            WorldChunk кусок = level.method_14178().getWorldChunk(x >> 4, z >> 4);
            if (кусок != null) {
               pos.set(x, y, z);
               BlockState state = кусок.getBlockState(pos);
               Block блок = state.getBlock();
               if (блок instanceof DoorBlock) {
                  улики |= HomeGuess.Улика.ДВЕРЬ.бит();
               } else if (блок instanceof BedBlock) {
                  улики |= HomeGuess.Улика.КРОВАТЬ.бит();
               } else if (!(блок instanceof ChestBlock) && !(блок instanceof BarrelBlock)) {
                  if (печь(state)) {
                     улики |= HomeGuess.Улика.ПЕЧЬ.бит();
                  } else if (рабочий(state)) {
                     улики |= HomeGuess.Улика.ВЕРСТАК.бит();
                  } else if (state.getLuminance() > 0) {
                     улики |= HomeGuess.Улика.СВЕТ.бит();
                  } else if (!(блок instanceof TransparentBlock) && !(блок instanceof PaneBlock)) {
                     if (декор(state)) {
                        улики |= HomeGuess.Улика.ДЕКОР.бит();
                     } else if (!state.getCollisionShape(кусок, pos).isEmpty()) {
                        ++материал[материал(state).ordinal()];
                     }
                  } else {
                     улики |= HomeGuess.Улика.ОКНА.бит();
                  }
               } else {
                  улики |= HomeGuess.Улика.СУНДУКИ.бит();
                  BlockEntity var21 = кусок.getBlockEntity(pos);
                  if (var21 instanceof Inventory) {
                     Inventory ящик = (Inventory)var21;
                     if (!ящик.isEmpty()) {
                        улики |= HomeGuess.Улика.ВЕЩИ.бит();
                     }
                  }
               }
            }
         }
      }

      if ((улики & HomeGuess.Улика.ДЕКОР.бит()) == 0 && !level.getEntitiesByClass(AbstractDecorationEntity.class, new Box((double)x0, (double)зона.низ(), (double)z0, (double)(x1 + 1), (double)зона.верх(), (double)(z1 + 1)), (вещь) -> внутри(зона, вещь.getX(), вещь.getZ())).isEmpty()) {
         улики |= HomeGuess.Улика.ДЕКОР.бит();
      }

      int коробка = 0;
      int подКрышей = 0;
      int площадь = 0;
      int природных = 0;
      int чужих = 0;
      boolean выход = false;
      LongOpenHashSet обошли = new LongOpenHashSet();
      int ex0 = x0 - 5;
      int ex1 = x1 + 5;
      int ez0 = z0 - 5;
      int ez1 = z1 + 5;
      int ширина = ez1 - ez0 + 1;
      boolean[] колонки = new boolean[Math.max(0, (ex1 - ex0 + 1) * ширина)];
      BlockPos.Mutable ноги = new BlockPos.Mutable();
      BlockPos.Mutable голова = new BlockPos.Mutable();
      int верхНог = Math.max(зона.верх() - 2, зона.низ());
      LongOpenHashSet смотрели = new LongOpenHashSet();
      LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
      double середX = (double)0.0F;
      double середZ = (double)0.0F;

      for(int i = 0; i < зона.x().length; ++i) {
         середX += зона.x()[i] / (double)зона.x().length;
         середZ += зона.z()[i] / (double)зона.z().length;
      }

      boolean дырявая = Structures.естьЧасть(level, BlockPos.ofFloored(середX, (double)зона.низ(), середZ));

      for(int y = зона.низ(); y <= верхНог; ++y) {
         for(int x = x0; x <= x1; ++x) {
            for(int z = z0; z <= z1; ++z) {
               if (внутри(зона, (double)x + (double)0.5F, (double)z + (double)0.5F)) {
                  long к = BlockPos.asLong(x, y, z);
                  смотрели.add(к);
                  очередь.enqueue(к);
               }
            }
         }
      }

      while(!очередь.isEmpty()) {
         long к = очередь.dequeueLong();
         int x = BlockPos.unpackLongX(к);
         int y = BlockPos.unpackLongY(к);
         int z = BlockPos.unpackLongZ(к);
         голова.set(x, y + 1, z);
         if (форма(level, голова).isEmpty()) {
            boolean подСводом = свод(level, голова);
            int удары = окружена(level, зона, голова, клетки, дырявая && подСводом ? 1 : 0);
            if (удары >= 0 || подСводом) {
               for(Direction вбок : Type.field_11062) {
                  int nx = x + вбок.getOffsetX();
                  int nz = z + вбок.getOffsetZ();
                  if (рядом(зона, (double)nx + (double)0.5F, (double)nz + (double)0.5F, 5)) {
                     for(int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ++ny) {
                        long сосед = BlockPos.asLong(nx, ny, nz);
                        if (смотрели.add(сосед)) {
                           очередь.enqueue(сосед);
                        }
                     }
                  }
               }

               if (удары >= 0) {
                  int колонка = (x - ex0) * ширина + (z - ez0);
                  if (колонка >= 0 && колонка < колонки.length && !колонки[колонка]) {
                     колонки[колонка] = true;
                     ++площадь;
                  }

                  ноги.set(x, y, z);
                  boolean стоять = встать(level, ноги);
                  if (стоять || мебель(level.getBlockState(ноги))) {
                     ++коробка;
                     природных += удары & 7;
                     чужих += удары >> 3;
                     if (крыша(level, зона, голова, клетки)) {
                        ++подКрышей;
                     }

                     if (!выход && стоять && !обошли.contains(ноги.asLong()) && пройти(level, ноги, голова)) {
                        выход = выйти(level, зона, ноги, обошли);
                     }

                     if (коробка >= 2 && подКрышей >= 2 && площадь > 3 && выход) {
                        break;
                     }
                  }
               }
            }
         }
      }

      if (коробка >= 2) {
         улики |= HomeGuess.Улика.КОРОБКА.бит();
         if (площадь <= 3) {
            улики |= HomeGuess.Улика.ТЕСНО.бит();
         }

         if (!выход) {
            улики |= HomeGuess.Улика.ЗАМУРОВАНО.бит();
         }
      }

      if (подКрышей >= 2) {
         улики |= HomeGuess.Улика.КРЫША.бит();
      }

      int всего = 0;

      for(int n : материал) {
         всего += n;
      }

      float[] доли = new float[материал.length];

      for(int i = 0; i < материал.length && всего > 0; ++i) {
         доли[i] = (float)материал[i] / (float)всего;
      }

      float природные = коробка >= 2 ? (float)природных / (4.0F * (float)коробка) : 0.0F;
      float чужие = коробка >= 2 ? (float)чужих / (4.0F * (float)коробка) : 0.0F;
      float обжито = 0.0F;
      if (игрок != null) {
         BlockPos кровать = игрок.getSpawnPointPosition();
         if (кровать != null && игрок.getSpawnPointDimension() == level.getRegistryKey() && кровать.getY() >= зона.низ() - 1 && кровать.getY() <= зона.верх() && рядом(зона, (double)кровать.getX() + (double)0.5F, (double)кровать.getZ() + (double)0.5F, 1)) {
            улики |= HomeGuess.Улика.НОЧУЕТ.бит();
         }

         double секунд = Presence.of(level).сколько(игрок.getUuid(), зона, 2, level.getTime());
         обжито = (float)((double)1.0F - Math.exp(-секунд / (double)1200.0F));
      }

      return new Признаки(улики, доли, площадь, природные, обжито, чужие);
   }

   public static Материал материал(BlockState state) {
      if (!state.isIn(BlockTags.field_33716) && !state.isOf(Blocks.field_10515)) {
         if (!state.isIn(BlockTags.field_25806) && !state.isIn(BlockTags.field_25807) && !state.isOf(Blocks.field_10445) && !state.isOf(Blocks.field_9989) && !state.isOf(Blocks.field_29031)) {
            return !state.isIn(BlockTags.field_15475) && !state.isIn(BlockTags.field_15471) && !state.isIn(BlockTags.field_15468) && !state.isIn(BlockTags.field_15502) && !state.isIn(BlockTags.field_17619) ? HomeGuess.Материал.ОБРАБОТАННОЕ : HomeGuess.Материал.ДЕРЕВО;
         } else {
            return HomeGuess.Материал.КАМЕНЬ;
         }
      } else {
         return HomeGuess.Материал.ПОДРУЧНОЕ;
      }
   }

   public static boolean мебель(BlockState state) {
      Block блок = state.getBlock();
      return блок instanceof BedBlock || блок instanceof ChestBlock || блок instanceof BarrelBlock || рабочий(state) || декор(state);
   }

   private static boolean декор(BlockState state) {
      return state.isIn(BlockTags.field_15479) || state.isIn(BlockTags.field_15470) || state.isIn(BlockTags.field_15501) || state.isIn(BlockTags.field_26983) || state.isIn(BlockTags.field_41282) || state.isOf(Blocks.field_10504) || state.isOf(Blocks.field_40276) || state.isOf(Blocks.field_42752) || state.isOf(Blocks.field_16330) || state.isOf(Blocks.field_10223) || state.isOf(Blocks.field_10183) || state.getBlock() instanceof AbstractSkullBlock;
   }

   public static List<BlockPos> места(ServerWorld level, Zones.Зона зона, double рост) {
      int x0 = (int)Math.floor(мин(зона.x()));
      int x1 = (int)Math.ceil(макс(зона.x())) - 1;
      int z0 = (int)Math.floor(мин(зона.z()));
      int z1 = (int)Math.ceil(макс(зона.z())) - 1;
      int верхНог = Math.max(зона.верх() - 2, зона.низ());
      double середX = (double)0.0F;
      double середZ = (double)0.0F;

      for(int i = 0; i < зона.x().length; ++i) {
         середX += зона.x()[i] / (double)зона.x().length;
         середZ += зона.z()[i] / (double)зона.z().length;
      }

      boolean дырявая = Structures.естьЧасть(level, BlockPos.ofFloored(середX, (double)зона.низ(), середZ));
      LongOpenHashSet ничьи = new LongOpenHashSet();
      LongOpenHashSet смотрели = new LongOpenHashSet();
      LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
      List<BlockPos> места = new ArrayList();
      List<BlockPos> проходы = new ArrayList();
      BlockPos.Mutable голова = new BlockPos.Mutable();

      for(int y = зона.низ(); y <= верхНог; ++y) {
         for(int x = x0; x <= x1; ++x) {
            for(int z = z0; z <= z1; ++z) {
               if (внутри(зона, (double)x + (double)0.5F, (double)z + (double)0.5F)) {
                  long к = BlockPos.asLong(x, y, z);
                  смотрели.add(к);
                  очередь.enqueue(к);
               }
            }
         }
      }

      while(!очередь.isEmpty() && смотрели.size() < 16384) {
         long к = очередь.dequeueLong();
         int x = BlockPos.unpackLongX(к);
         int y = BlockPos.unpackLongY(к);
         int z = BlockPos.unpackLongZ(к);
         if (level.method_14178().getWorldChunk(x >> 4, z >> 4) != null) {
            голова.set(x, y + 1, z);
            if (форма(level, голова).isEmpty()) {
               boolean подСводом = свод(level, голова);
               int удары = окружена(level, зона, голова, ничьи, дырявая && подСводом ? 1 : 0);
               if (удары >= 0 || подСводом) {
                  for(Direction вбок : Type.field_11062) {
                     int nx = x + вбок.getOffsetX();
                     int nz = z + вбок.getOffsetZ();
                     if (рядом(зона, (double)nx + (double)0.5F, (double)nz + (double)0.5F, 5)) {
                        for(int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ++ny) {
                           long сосед = BlockPos.asLong(nx, ny, nz);
                           if (смотрели.add(сосед)) {
                              очередь.enqueue(сосед);
                           }
                        }
                     }
                  }

                  BlockPos ноги = new BlockPos(x, y, z);
                  BlockState state = блок(level, ноги);
                  if (встать(level, ноги) && !Terrain.wet(state) && Terrain.standable(level, ноги, рост, state)) {
                     (удары < 0 ? проходы : места).add(ноги);
                  }
               }
            }
         }
      }

      if (!места.isEmpty() && !проходы.isEmpty()) {
         int мx0 = Integer.MAX_VALUE;
         int мx1 = Integer.MIN_VALUE;
         int мy0 = Integer.MAX_VALUE;
         int мy1 = Integer.MIN_VALUE;
         int мz0 = Integer.MAX_VALUE;
         int мz1 = Integer.MIN_VALUE;

         for(BlockPos p : места) {
            мx0 = Math.min(мx0, p.getX());
            мx1 = Math.max(мx1, p.getX());
            мy0 = Math.min(мy0, p.getY());
            мy1 = Math.max(мy1, p.getY());
            мz0 = Math.min(мz0, p.getZ());
            мz1 = Math.max(мz1, p.getZ());
         }

         for(BlockPos p : проходы) {
            if (p.getX() >= мx0 && p.getX() <= мx1 && p.getY() >= мy0 && p.getY() <= мy1 && p.getZ() >= мz0 && p.getZ() <= мz1) {
               места.add(p);
            }
         }

         return места;
      } else {
         return места;
      }
   }

   private static boolean выйти(ServerWorld level, Zones.Зона зона, BlockPos откуда, LongOpenHashSet обошли) {
      LongArrayList очередь = new LongArrayList();
      очередь.add(откуда.asLong());
      обошли.add(откуда.asLong());
      BlockPos.Mutable ноги = new BlockPos.Mutable();
      BlockPos.Mutable голова = new BlockPos.Mutable();
      int обойдено = 0;

      while(!очередь.isEmpty()) {
         ++обойдено;
         if (обойдено > 4096) {
            return true;
         }

         long к = очередь.removeLong(очередь.size() - 1);
         int x = BlockPos.unpackLongX(к);
         int y = BlockPos.unpackLongY(к);
         int z = BlockPos.unpackLongZ(к);

         for(Direction сторона : Type.field_11062) {
            int nx = x + сторона.getOffsetX();
            int nz = z + сторона.getOffsetZ();
            boolean снаружи = !рядом(зона, (double)nx + (double)0.5F, (double)nz + (double)0.5F, 3);

            for(int dy = -1; dy <= 1; ++dy) {
               int ny = y + dy;
               ноги.set(nx, ny, nz);
               голова.set(nx, ny + 1, nz);
               if (снаружи) {
                  if (пройти(level, ноги, голова)) {
                     return true;
                  }
               } else {
                  long с = ноги.asLong();
                  if (ny >= зона.низ() - 1 - 3 && ny <= зона.верх() && !обошли.contains(с) && пройти(level, ноги, голова)) {
                     обошли.add(с);
                     очередь.add(с);
                  }
               }
            }

            ноги.set(nx, y, nz);
            голова.set(nx, y + 1, nz);
            if (форма(level, ноги).isEmpty() && форма(level, голова).isEmpty()) {
               for(int k = 2; k <= 3; ++k) {
                  int ny = y - k;
                  ноги.set(nx, ny, nz);
                  голова.set(nx, ny + 1, nz);
                  if (!форма(level, голова).isEmpty()) {
                     break;
                  }

                  if (пройти(level, ноги, голова)) {
                     if (снаружи) {
                        return true;
                     }

                     long с = ноги.asLong();
                     if (ny >= зона.низ() - 1 - 3 && обошли.add(с)) {
                        очередь.add(с);
                     }
                     break;
                  }
               }
            }
         }
      }

      return false;
   }

   private static boolean пройти(ServerWorld level, BlockPos ноги, BlockPos голова) {
      Block н = блок(level, ноги).getBlock();
      Block г = блок(level, голова).getBlock();
      boolean головаДа = г instanceof DoorBlock || форма(level, голова).isEmpty();
      if (!(н instanceof DoorBlock) && !(н instanceof FenceGateBlock)) {
         VoxelShape низ = форма(level, ноги);
         if (!низ.isEmpty()) {
            return низ.getMax(Axis.field_11052) <= (double)0.5F && головаДа;
         } else {
            return !форма(level, ноги.method_10074()).isEmpty() && головаДа;
         }
      } else {
         return головаДа;
      }
   }

   private static boolean встать(ServerWorld level, BlockPos ноги) {
      VoxelShape низ = форма(level, ноги);
      return низ.isEmpty() || низ.getMax(Axis.field_11052) <= (double)0.5F;
   }

   private static int окружена(ServerWorld level, Zones.Зона зона, BlockPos клетка, LongOpenHashSet клетки, int допуск) {
      int природных = 0;
      int чужих = 0;
      int мимо = 0;

      for(Direction сторона : Type.field_11062) {
         BlockPos.Mutable луч = клетка.mutableCopy();
         boolean упёрся = false;

         for(int шаг = 0; шаг < 256; ++шаг) {
            луч.move(сторона);
            if (!рядом(зона, (double)луч.getX() + (double)0.5F, (double)луч.getZ() + (double)0.5F, 5)) {
               break;
            }

            if (твёрдое(level, луч)) {
               упёрся = true;
               if (!клетки.contains(луч.asLong())) {
                  ++природных;
                  if (!природа(блок(level, луч))) {
                     ++чужих;
                  }
               }
               break;
            }
         }

         if (!упёрся) {
            ++мимо;
            if (мимо > допуск) {
               return -1;
            }
         }
      }

      return природных + 8 * чужих;
   }

   public static boolean природа(BlockState state) {
      return state.isIn(BlockTags.field_25806) || state.isIn(BlockTags.field_25807) || state.isIn(BlockTags.field_33716) || state.isIn(BlockTags.field_29193) || state.isIn(BlockTags.field_28988) || state.isIn(BlockTags.field_29195) || state.isIn(BlockTags.field_23062) || state.isIn(BlockTags.field_28990) || state.isIn(BlockTags.field_28991) || state.isIn(BlockTags.field_28989) || state.isIn(BlockTags.field_29194) || state.isOf(Blocks.field_9979) || state.isOf(Blocks.field_10344) || state.isOf(Blocks.field_10540) || state.isOf(Blocks.field_9987) || state.isOf(Blocks.field_27114) || state.isOf(Blocks.field_28049) || state.isOf(Blocks.field_27159) || state.isOf(Blocks.field_28681) || state.isOf(Blocks.field_10295) || state.isOf(Blocks.field_10225) || state.isOf(Blocks.field_10384);
   }

   private static boolean крыша(ServerWorld level, Zones.Зона зона, BlockPos голова, LongOpenHashSet клетки) {
      BlockPos.Mutable луч = голова.mutableCopy();
      int доСвода = голова.getY() + 3;

      for(int y = голова.getY() + 1; y <= Math.max(зона.верх(), доСвода); ++y) {
         луч.method_33098(y);
         if (твёрдое(level, луч) && (y <= зона.верх() || !клетки.contains(луч.asLong()) && y <= доСвода)) {
            return true;
         }
      }

      return false;
   }

   static boolean рядом(Zones.Зона зона, double px, double pz, int радиус) {
      if (внутри(зона, px, pz)) {
         return true;
      } else {
         double[] x = зона.x();
         double[] z = зона.z();
         int n = x.length;
         double ближе = Double.MAX_VALUE;

         for(int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            double dx = x[j] - x[i];
            double dz = z[j] - z[i];
            double длина = dx * dx + dz * dz;
            double t = длина == (double)0.0F ? (double)0.0F : Math.max((double)0.0F, Math.min((double)1.0F, ((px - x[i]) * dx + (pz - z[i]) * dz) / длина));
            double qx = x[i] + t * dx - px;
            double qz = z[i] + t * dz - pz;
            ближе = Math.min(ближе, qx * qx + qz * qz);
         }

         return ближе <= (double)(радиус * радиус);
      }
   }

   private static BlockState блок(ServerWorld level, BlockPos pos) {
      WorldChunk кусок = level.method_14178().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
      return кусок == null ? Blocks.field_10124.getDefaultState() : кусок.getBlockState(pos);
   }

   private static VoxelShape форма(ServerWorld level, BlockPos pos) {
      return блок(level, pos).getCollisionShape(level, pos);
   }

   private static boolean твёрдое(ServerWorld level, BlockPos pos) {
      return !форма(level, pos).isEmpty();
   }

   private static boolean свод(ServerWorld level, BlockPos голова) {
      BlockPos.Mutable луч = голова.mutableCopy();

      for(int i = 1; i <= 3; ++i) {
         луч.method_33098(голова.getY() + i);
         if (твёрдое(level, луч)) {
            return true;
         }
      }

      return false;
   }

   static boolean печь(BlockState state) {
      return state.getBlock() instanceof AbstractFurnaceBlock;
   }

   static boolean рабочий(BlockState state) {
      return state.isOf(Blocks.field_9980) || state.getBlock() instanceof AbstractFurnaceBlock || state.isOf(Blocks.field_10535) || state.isOf(Blocks.field_10105) || state.isOf(Blocks.field_10414) || state.isOf(Blocks.field_16329) || state.isOf(Blocks.field_16335) || state.isOf(Blocks.field_10083) || state.isOf(Blocks.field_16336) || state.isOf(Blocks.field_16331) || state.isOf(Blocks.field_10333) || state.isOf(Blocks.field_10485) || state.isOf(Blocks.field_16337);
   }

   public static boolean внутри(Zones.Зона зона, double px, double pz) {
      double[] x = зона.x();
      double[] z = зона.z();
      int n = x.length;

      for(int i = 0; i < n; ++i) {
         int j = (i + 1) % n;
         if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) {
            return false;
         }
      }

      return true;
   }

   private static double мин(double[] a) {
      double m = Double.MAX_VALUE;

      for(double v : a) {
         m = Math.min(m, v);
      }

      return m;
   }

   private static double макс(double[] a) {
      double m = -Double.MAX_VALUE;

      for(double v : a) {
         m = Math.max(m, v);
      }

      return m;
   }

   public static enum Ступень {
      ПОСТРОЙКА("просто постройка", (double)0.0F),
      ВРЕМЯНКА("времянка", 0.2),
      ПОЧТИ_ДОМ("почти дом", (double)0.5F),
      ДОМ("дом", 0.8);

      public final String слово;
      public final double от;

      private Ступень(String слово, double от) {
         this.слово = слово;
         this.от = от;
      }

      // $FF: synthetic method
      private static Ступень[] $values() {
         return new Ступень[]{ПОСТРОЙКА, ВРЕМЯНКА, ПОЧТИ_ДОМ, ДОМ};
      }
   }

   public static enum Улика {
      СТЕНЫ("стены", (double)0.0F),
      КОРОБКА("коробка", 0.69),
      КРЫША("крыша", 0.62),
      ДВЕРЬ("дверь", 0.45),
      ОКНА("окна", 0.52),
      КРОВАТЬ("кровать", (double)1.0F),
      СУНДУКИ("сундуки", 0.79),
      ВЕЩИ("вещи в сундуках", 0.06),
      ВЕРСТАК("верстак", 0.515),
      ПЕЧЬ("печь", 0.515),
      СВЕТ("свет", 0.26),
      ДЕКОР("декор", 0.72),
      ТЕСНО("тесно", -0.31),
      ЗАМУРОВАНО("замуровано", -0.83),
      НОЧУЕТ("ночует тут", (double)1.5F);

      public final String слово;
      public final double вес;

      private Улика(String слово, double вес) {
         this.слово = слово;
         this.вес = вес;
      }

      public int бит() {
         return 1 << this.ordinal();
      }

      // $FF: synthetic method
      private static Улика[] $values() {
         return new Улика[]{СТЕНЫ, КОРОБКА, КРЫША, ДВЕРЬ, ОКНА, КРОВАТЬ, СУНДУКИ, ВЕЩИ, ВЕРСТАК, ПЕЧЬ, СВЕТ, ДЕКОР, ТЕСНО, ЗАМУРОВАНО, НОЧУЕТ};
      }
   }

   public static enum Материал {
      ПОДРУЧНОЕ("подручное", -0.74),
      КАМЕНЬ("камень", -0.08),
      ДЕРЕВО("дерево", (double)0.0F),
      ОБРАБОТАННОЕ("обработанное", 0.53);

      public final String слово;
      public final double вес;

      private Материал(String слово, double вес) {
         this.слово = слово;
         this.вес = вес;
      }

      // $FF: synthetic method
      private static Материал[] $values() {
         return new Материал[]{ПОДРУЧНОЕ, КАМЕНЬ, ДЕРЕВО, ОБРАБОТАННОЕ};
      }
   }

   public static record Признаки(int улики, float[] доли, int площадь, float природные, float обжито, float чужие) {
      public boolean есть(Улика у) {
         return (this.улики & у.бит()) != 0;
      }

      public float доля(Материал м) {
         return this.доли[м.ordinal()];
      }
   }

   public static record Оценка(Zones.Зона зона, Признаки признаки, double вероятность) {
      public int улики() {
         return this.признаки.улики();
      }

      public Ступень ступень() {
         return HomeGuess.ступень(this.вероятность);
      }

      public boolean дом() {
         return this.ступень() == HomeGuess.Ступень.ДОМ;
      }

      public boolean есть(Улика у) {
         return this.признаки.есть(у);
      }

      public String словами() {
         return HomeGuess.словами(this.улики());
      }

      public String материалом() {
         return HomeGuess.материалом(this.признаки.доли());
      }
   }
}
