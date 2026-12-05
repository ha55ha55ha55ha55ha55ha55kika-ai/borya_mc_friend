package net.donila.friend.task;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap.Type;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Set;
import net.donila.friend.diary.Where;

public final class ХодЗлого {
   static final int ДАЛЬ = 24;
   static final int КЛЕТОК = 8000;
   public static final int КАМНЯ = 2;
   private final Long2IntOpenHashMap шаги = new Long2IntOpenHashMap();
   private boolean общий;
   private LongOpenHashSet столбцы;

   private ХодЗлого() {
      this.шаги.defaultReturnValue(-1);
   }

   static boolean открыта(ServerWorld мир, BlockPos к) {
      return мир.canSetBlock(к) && мир.getBlockState(к).getCollisionShape(мир, к).isEmpty();
   }

   public static ХодЗлого от(ServerWorld мир, BlockPos откуда, BlockPos боря) {
      ХодЗлого ход = new ХодЗлого();
      LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
      BlockPos.Mutable к = new BlockPos.Mutable();
      long ноги = боря.asLong();
      long голова = боря.up().asLong();

      for(int dy = 0; dy <= 1; ++dy) {
         к.set(откуда.getX(), откуда.getY() + dy, откуда.getZ());
         if (открыта(мир, к) && подКрышей(мир, к)) {
            ход.шаги.put(к.asLong(), 0);
            очередь.enqueue(к.asLong());
         }
      }

      while(!очередь.isEmpty() && ход.шаги.size() < 8000) {
         long тут = очередь.dequeueLong();
         int шагов = ход.шаги.get(тут);
         int x = BlockPos.unpackLongX(тут);
         int y = BlockPos.unpackLongY(тут);
         int z = BlockPos.unpackLongZ(тут);
         if (тут == ноги || тут == голова) {
            ход.общий = true;
         }

         for(Direction d : Direction.values()) {
            int nx = x + d.getOffsetX();
            int ny = y + d.getOffsetY();
            int nz = z + d.getOffsetZ();
            if (Math.abs(nx - откуда.getX()) <= 24 && Math.abs(ny - откуда.getY()) <= 24 && Math.abs(nz - откуда.getZ()) <= 24) {
               long туда = BlockPos.asLong(nx, ny, nz);
               if (!ход.шаги.containsKey(туда)) {
                  к.set(nx, ny, nz);
                  if (открыта(мир, к) && подКрышей(мир, к)) {
                     ход.шаги.put(туда, шагов + 1);
                     очередь.enqueue(туда);
                  }
               }
            }
         }
      }

      return ход;
   }

   private static boolean подКрышей(ServerWorld мир, BlockPos к) {
      return к.getY() < мир.getTopY(Type.field_13203, к.getX(), к.getZ()) || к.getY() < Where.рельеф(мир, к.getX(), к.getZ(), Type.field_13195);
   }

   public boolean пуст() {
      return this.шаги.isEmpty();
   }

   public int клеток() {
      return this.шаги.size();
   }

   public boolean общий() {
      return this.общий;
   }

   public boolean есть(BlockPos к) {
      return this.шаги.containsKey(к.asLong());
   }

   public double доХода(int x, int z) {
      if (this.столбцы == null) {
         this.столбцы = new LongOpenHashSet();
         LongIterator var3 = this.шаги.keySet().iterator();

         while(var3.hasNext()) {
            long к = (Long)var3.next();
            this.столбцы.add((long)BlockPos.unpackLongX(к) << 32 | (long)BlockPos.unpackLongZ(к) & 4294967295L);
         }
      }

      double ближе = Double.MAX_VALUE;

      double dx;
      double dz;
      for(LongIterator var5 = this.столбцы.iterator(); var5.hasNext(); ближе = Math.min(ближе, dx * dx + dz * dz)) {
         long с = (Long)var5.next();
         dx = (double)((int)(с >> 32) - x);
         dz = (double)((int)с - z);
      }

      return Math.sqrt(ближе);
   }

   public double доКлетки(int x, int y, int z) {
      double ближе = Double.MAX_VALUE;

      double dx;
      double dy;
      double dz;
      for(LongIterator все = this.шаги.keySet().iterator(); все.hasNext(); ближе = Math.min(ближе, dx * dx + dy * dy + dz * dz)) {
         long к = все.nextLong();
         dx = (double)(BlockPos.unpackLongX(к) - x);
         dy = (double)(BlockPos.unpackLongY(к) - y);
         dz = (double)(BlockPos.unpackLongZ(к) - z);
      }

      return Math.sqrt(ближе);
   }

   public int шагов(BlockPos к) {
      return this.шаги.get(к.asLong());
   }

   public void стенки(ServerWorld мир, int камня, Set<BlockPos> куда) {
      Long2IntOpenHashMap слой = new Long2IntOpenHashMap();
      слой.defaultReturnValue(-1);
      LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
      BlockPos.Mutable к = new BlockPos.Mutable();
      LongIterator var7 = this.шаги.keySet().iterator();

      while(var7.hasNext()) {
         long клетка = (Long)var7.next();
         очередь.enqueue(клетка);
         слой.put(клетка, 0);
      }

      while(!очередь.isEmpty()) {
         long тут = очередь.dequeueLong();
         int глубина = слой.get(тут);
         if (глубина < камня) {
            int x = BlockPos.unpackLongX(тут);
            int y = BlockPos.unpackLongY(тут);
            int z = BlockPos.unpackLongZ(тут);

            for(Direction d : Direction.values()) {
               long туда = BlockPos.asLong(x + d.getOffsetX(), y + d.getOffsetY(), z + d.getOffsetZ());
               if (!слой.containsKey(туда)) {
                  к.set(x + d.getOffsetX(), y + d.getOffsetY(), z + d.getOffsetZ());
                  if (!открыта(мир, к)) {
                     слой.put(туда, глубина + 1);
                     очередь.enqueue(туда);
                     куда.add(к.toImmutable());
                  }
               }
            }
         }
      }

   }
}
