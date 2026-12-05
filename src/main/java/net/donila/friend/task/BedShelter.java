package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;

public final class BedShelter {
   static final int ДАЛЬ = 50;
   static final int ЗА_ТИК = 400;
   static final int ВНИЗ = 12;
   static final int ПО_ВЫСОТЕ = 24;
   static final int ПУТЕЙ = 8;
   static final int РЯДОМ_С_НЕУДАЧЕЙ = 3;
   private Шаг шаг;
   private BlockPos откуда;
   private HomeMemory.Дом дом;
   private int кольцо;
   private int вКольце;
   private final List<Место> кандидаты;
   private final List<BlockPos> неудачи;
   private Thinker дорога;
   private Место пробуем;
   private Место нашёл;
   private int путей;
   private int столбов;
   private String итог;

   public BedShelter() {
      this.шаг = BedShelter.Шаг.НЕ_ИЩЕТ;
      this.кандидаты = new ArrayList();
      this.неудачи = new ArrayList();
      this.итог = "";
   }

   Место место() {
      return this.шаг == BedShelter.Шаг.НАШЁЛ ? this.нашёл : null;
   }

   boolean нет() {
      return this.шаг == BedShelter.Шаг.НЕТ;
   }

   String итог() {
      return this.итог;
   }

   void искать(BoryaEntity who, BlockPos откуда, Set<BlockPos> кроме) {
      this.бросить();
      this.откуда = откуда.toImmutable();
      this.дом = who.дом().дом();
      this.кольцо = 0;
      this.вКольце = 0;
      this.путей = 0;
      this.столбов = 0;
      this.кандидаты.clear();
      this.неудачи.clear();
      this.неудачи.addAll(кроме);
      this.нашёл = null;
      this.итог = "";
      this.шаг = BedShelter.Шаг.КОЛЬЦА;
   }

   void бросить() {
      if (this.дорога != null) {
         this.дорога.drop();
         this.дорога = null;
      }

      this.шаг = BedShelter.Шаг.НЕ_ИЩЕТ;
   }

   void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld) {
         ServerWorld мир = (ServerWorld)var3;
         switch (this.шаг.ordinal()) {
            case 1 -> this.кольца(who, мир);
            case 2 -> this.ждатьДорогу(who);
         }

      }
   }

   private void кольца(BoryaEntity who, ServerWorld мир) {
      for(int осталось = 400; осталось > 0; this.вКольце = 0) {
         if (this.кольцо > 50) {
            this.кандидаты.sort(Comparator.comparing((мx) -> !мx.вДоме()).thenComparingDouble(Место::даль));
            this.следующий(who);
            return;
         }

         int r = this.кольцо;

         int длина;
         for(длина = r == 0 ? 1 : 8 * r; this.вКольце < длина && осталось > 0; --осталось) {
            int[] dxz = наКольце(r, this.вКольце);
            if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 2500) {
               ++this.столбов;
               Место м = this.вСтолбе(мир, this.откуда.getX() + dxz[0], this.откуда.getZ() + dxz[1], (double)who.getHeight());
               if (м != null) {
                  this.кандидаты.add(м);
               }
            }

            ++this.вКольце;
         }

         if (this.вКольце < длина) {
            return;
         }

         ++this.кольцо;
      }

   }

   private static int[] наКольце(int r, int i) {
      if (r == 0) {
         return new int[]{0, 0};
      } else {
         int сторона = 2 * r;
         int грань = i / сторона;
         int шаг = i % сторона;
         int[] var10000;
         switch (грань) {
            case 0 -> var10000 = new int[]{-r + шаг, -r};
            case 1 -> var10000 = new int[]{r, -r + шаг};
            case 2 -> var10000 = new int[]{r - шаг, r};
            default -> var10000 = new int[]{-r, r - шаг};
         }

         return var10000;
      }
   }

   private Место вСтолбе(ServerWorld мир, int x, int z, double рост) {
      if (!мир.isChunkLoaded(x >> 4, z >> 4)) {
         return null;
      } else {
         int верх = мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, x, z);
         int низ = Math.max(верх - 12, this.откуда.getY() - 24);
         BlockPos.Mutable где = new BlockPos.Mutable();

         for(int y = Math.min(верх, this.откуда.getY() + 24); y >= низ; --y) {
            где.set(x, y, z);
            if (!(где.getSquaredDistance(this.откуда) > (double)2500.0F)) {
               Место м = место(мир, где.toImmutable(), рост, this.дом, this.откуда);
               if (м != null) {
                  return м;
               }
            }
         }

         return null;
      }
   }

   static Место место(ServerWorld мир, BlockPos голова, double рост, HomeMemory.Дом дом, BlockPos откуда) {
      if (!клетка(мир, голова)) {
         return null;
      } else {
         Место наКровать = null;

         for(Direction смотрит : net.minecraft.util.math.Direction.Type.field_11062) {
            BlockPos встать = годится(мир, голова, смотрит, рост);
            if (встать != null) {
               Место м = new Место(голова, смотрит, встать, дом != null && BoryaBed.вДоме(дом, голова), Math.sqrt(голова.getSquaredDistance(откуда)));
               if (!встать.equals(голова)) {
                  return м;
               }

               if (наКровать == null) {
                  наКровать = м;
               }
            }
         }

         return наКровать;
      }
   }

   public static BlockPos годится(ServerWorld мир, BlockPos голова, Direction смотрит, double рост) {
      BlockPos ноги = голова.method_10093(смотрит.getOpposite());
      if (клетка(мир, голова) && клетка(мир, ноги)) {
         for(BlockPos половина : new BlockPos[]{голова, ноги}) {
            for(Direction d : net.minecraft.util.math.Direction.Type.field_11062) {
               BlockPos рядом = половина.method_10093(d);
               if (!рядом.equals(голова) && !рядом.equals(ноги) && мир.getFluidState(рядом).isEmpty() && Terrain.standable(мир, рядом, рост)) {
                  return рядом.toImmutable();
               }
            }
         }

         if (пусто(мир, голова.up()) && пусто(мир, голова.up(2))) {
            return голова.toImmutable();
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static boolean клетка(ServerWorld мир, BlockPos к) {
      BlockState s = мир.getBlockState(к);
      if (s.getFluidState().isEmpty() && !s.isIn(BlockTags.field_21952) && (s.isAir() || s.isReplaceable())) {
         BlockPos под = к.method_10074();
         if (!мир.getBlockState(под).isSideSolidFullSquare(мир, под, Direction.field_11036)) {
            return false;
         } else {
            return подКрышей(мир, к) && !уДвери(мир, к);
         }
      } else {
         return false;
      }
   }

   static boolean подКрышей(ServerWorld мир, BlockPos к) {
      return мир.getTopPosition(net.minecraft.world.Heightmap.Type.field_13197, к).getY() > к.getY() + 1;
   }

   private static boolean уДвери(ServerWorld мир, BlockPos к) {
      for(Direction d : net.minecraft.util.math.Direction.Type.field_11062) {
         BlockState s = мир.getBlockState(к.method_10093(d));
         if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof TrapdoorBlock) {
            return true;
         }
      }

      return false;
   }

   private static boolean пусто(ServerWorld мир, BlockPos к) {
      return мир.getBlockState(к).getCollisionShape(мир, к).isEmpty() && мир.getFluidState(к).isEmpty();
   }

   private void следующий(BoryaEntity who) {
      this.кандидаты.removeIf((м) -> this.уНеудачи(м.голова()));
      if (this.кандидаты.isEmpty()) {
         this.кончить(String.format(Locale.ROOT, "под крышей мест нет до %d бл, столбов %d, путей %d", 50, this.столбов, this.путей));
      } else if (this.путей >= 8) {
         this.кончить(String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.путей, this.столбов));
      } else {
         this.пробуем = (Место)this.кандидаты.remove(0);
         ++this.путей;
         this.дорога = Thinker.start(who.getWorld(), who.getBlockPos(), this.пробуем.встать(), who.body(), (double)0.0F, false);
         this.шаг = BedShelter.Шаг.ПУТЬ;
      }
   }

   private void ждатьДорогу(BoryaEntity who) {
      if (this.дорога != null && this.дорога.ready()) {
         Route ответ = this.дорога.answer();
         this.дорога = null;
         if (ответ.reached()) {
            this.нашёл = this.пробуем;
            this.шаг = BedShelter.Шаг.НАШЁЛ;
            McFriend.LOGGER.info("Боря: навес для кровати — {} (столбов {}, путей {})", new Object[]{this.нашёл.словами(), this.столбов, this.путей});
         } else {
            McFriend.LOGGER.info("Боря: навес для кровати {} — не дойти: {}", this.пробуем.голова().toShortString(), ответ.why());
            this.неудачи.add(this.пробуем.голова());
            this.следующий(who);
         }
      }
   }

   private boolean уНеудачи(BlockPos где) {
      for(BlockPos н : this.неудачи) {
         if (н.getManhattanDistance(где) <= 3) {
            return true;
         }
      }

      return false;
   }

   private void кончить(String почему) {
      this.шаг = BedShelter.Шаг.НЕТ;
      this.итог = почему;
      McFriend.LOGGER.info("Боря: навеса для кровати нет — {}", почему);
   }

   static record Место(BlockPos голова, Direction смотрит, BlockPos встать, boolean вДоме, double даль) {
      BlockPos ноги() {
         return this.голова.method_10093(this.смотрит.getOpposite());
      }

      String словами() {
         return String.format(Locale.ROOT, "%s%s, %.0f бл от старой, встать %s", this.голова.toShortString(), this.вДоме ? " в доме" : "", this.даль, this.встать.equals(this.голова) ? "на кровать" : "рядом");
      }
   }

   private static enum Шаг {
      НЕ_ИЩЕТ,
      КОЛЬЦА,
      ПУТЬ,
      НАШЁЛ,
      НЕТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{НЕ_ИЩЕТ, КОЛЬЦА, ПУТЬ, НАШЁЛ, НЕТ};
      }
   }
}
