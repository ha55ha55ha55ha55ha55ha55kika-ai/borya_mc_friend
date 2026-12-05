package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import net.donila.friend.diary.Where;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.OpenSkills;

public final class Теснота {
   static final int ПРОХОДОВ = 3;
   static final int ПОТОЛОК = 4;
   static final int СТАЛАКТИТ_ВЫШЕ = 12;

   private Теснота() {
   }

   public static boolean узко(World мир, BlockPos ноги) {
      int проходов = 0;

      for(int dx = -1; dx <= 1; ++dx) {
         for(int dz = -1; dz <= 1; ++dz) {
            if (dx != 0 || dz != 0) {
               BlockPos к = ноги.method_10069(dx, 0, dz);
               if (Terrain.passable(мир, к) && Terrain.passable(мир, к.up())) {
                  ++проходов;
                  if (проходов > 3) {
                     return false;
                  }
               }
            }
         }
      }

      for(int h = 2; h <= 4; ++h) {
         if (!Terrain.passable(мир, ноги.up(h))) {
            return true;
         }
      }

      return false;
   }

   public static boolean подСталактитом(World мир, BlockPos ноги) {
      for(int h = 2; h <= 12; ++h) {
         BlockState что = мир.getBlockState(ноги.up(h));
         if (!что.isAir()) {
            return что.isOf(Blocks.field_28048) && что.get(PointedDripstoneBlock.VERTICAL_DIRECTION) == Direction.field_11033;
         }
      }

      return false;
   }

   public static boolean подЗемлёй(World мир, BlockPos ноги) {
      if (!OpenSkills.шахта()) {
         return false;
      } else {
         boolean var10000;
         if (мир instanceof ServerWorld) {
            ServerWorld сервер = (ServerWorld)мир;
            if (Where.подЗемлёй(сервер, ноги)) {
               var10000 = true;
               return var10000;
            }
         }

         var10000 = false;
         return var10000;
      }
   }
}
