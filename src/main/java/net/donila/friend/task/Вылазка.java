package net.donila.friend.task;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;

final class Вылазка {
   static final double КРОШКА = (double)4.0F;
   static final int ОБХОД = 10;
   static final int КЛЕТОК = 700;
   static final double ПОВОДОК = (double)48.0F;
   static final int НЕ_ДОЛЬШЕ = 3600;
   static final int ПРОХОД = 8;
   private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
   final BlockPos окно;
   final List<BlockPos> путь = new ArrayList();
   final int начал;
   boolean назад;

   Вылазка(BlockPos окно, int тик) {
      this.окно = окно.toImmutable();
      this.начал = тик;
   }

   double длина() {
      double длина = (double)0.0F;
      BlockPos прошлая = this.окно;

      for(BlockPos точка : this.путь) {
         длина += Math.sqrt(точка.getSquaredDistance(прошлая));
         прошлая = точка;
      }

      return длина;
   }

   static BlockPos дальше(ServerWorld мир, BoryaEntity who, СвояШахта ш, BlockPos от, Set<BlockPos> дошёл, boolean начало) {
      дошёл.clear();
      double рост = (double)who.getHeight();
      Heat жар = Heat.of(мир);
      Map<BlockPos, Integer> шаги = new HashMap();
      ArrayDeque<BlockPos> очередь = new ArrayDeque();
      BlockPos старт = от.toImmutable();
      шаги.put(старт, 0);
      очередь.add(старт);
      дошёл.add(старт);
      BlockPos лучшая = null;
      boolean проход = !начало;

      while(!очередь.isEmpty() && шаги.size() < 700) {
         BlockPos здесь = (BlockPos)очередь.poll();
         int шаг = (Integer)шаги.get(здесь);
         if ((лучшая == null && шаг >= 3 || !проход && шаг >= 8) && !ш.место(здесь) && !ш.былТут(здесь, (double)4.0F) && !ш.опасноБлиже(здесь, (double)12.0F) && !рядомСШахтой(ш, здесь) && Where.подЗемлёй(мир, здесь)) {
            if (лучшая == null) {
               лучшая = здесь;
            }

            проход |= шаг >= 8;
         }

         if (шаг < 10) {
            for(int[] с : СТОРОНЫ) {
               for(int dy = -1; dy <= 1; ++dy) {
                  BlockPos туда = здесь.method_10069(с[0], dy, с[1]);
                  if (!шаги.containsKey(туда) && мир.canSetBlock(туда) && встанет(мир, жар, здесь, туда, dy, рост)) {
                     шаги.put(туда, шаг + 1);
                     очередь.add(туда);
                     дошёл.add(туда);
                  }
               }
            }
         }
      }

      return !проход && шаги.size() < 700 ? null : лучшая;
   }

   private static boolean встанет(ServerWorld мир, Heat жар, BlockPos здесь, BlockPos туда, int dy, double рост) {
      if (Terrain.standable(мир, туда, рост) && мир.getFluidState(туда).isEmpty() && мир.getFluidState(туда.up()).isEmpty()) {
         BlockPos надГоловой = dy > 0 ? здесь.up(2) : (dy < 0 ? туда.up(2) : null);
         if (надГоловой != null && !мир.getBlockState(надГоловой).getCollisionShape(мир, надГоловой).isEmpty()) {
            return false;
         } else {
            return жар.body(туда) > 3 && !Теснота.подСталактитом(мир, туда);
         }
      } else {
         return false;
      }
   }

   private static boolean рядомСШахтой(СвояШахта ш, BlockPos где) {
      for(BlockPos к : BlockPos.iterate(где.method_10069(-2, -1, -2), где.method_10069(2, 1, 2))) {
         if (ш.место(к)) {
            return true;
         }
      }

      return false;
   }
}
