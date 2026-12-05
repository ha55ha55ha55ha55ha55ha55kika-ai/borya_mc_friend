package net.donila.friend.task;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome.Precipitation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.perception.Weather;

public final class Shelter {
   public static final double ДОМ = (double)24.0F;
   public static final int ДАЛЬ = 100;
   static final int ЗА_ТИК = 400;
   static final int ВНИЗ = 12;
   static final int ПО_ВЫСОТЕ = 24;
   static final int ПУТЕЙ = 8;
   static final int ВЫХОД = 24;
   static final int ВЫХОД_КЛЕТОК = 1500;
   static final int РЯДОМ_С_НЕУДАЧЕЙ = 3;
   static final double ОТОШЁЛ = (double)8.0F;
   static final int ЗАНОВО = 200;
   static final List<Block> ПЕЧКИ;
   private Шаг шаг;
   private BlockPos откуда;
   private long начат;
   private int кольцо;
   private int вКольце;
   private final List<Место> кандидаты;
   private final List<BlockPos> неудачи;
   private final Set<BlockPos> безВыхода;
   private final Map<BlockPos, Long> плохие;
   static final int ПЛОХОЕ = 1200;
   private BlockPos спрятался;
   private Thinker дорога;
   private Место пробуем;
   private Место вДоме;
   private Место нашёл;
   private int путей;
   private int столбов;
   private String итог;
   static final int ВГЛУБЬ = 2;

   public Shelter() {
      this.шаг = Shelter.Шаг.НЕ_ИЩЕТ;
      this.кандидаты = new ArrayList();
      this.неудачи = new ArrayList();
      this.безВыхода = new HashSet();
      this.плохие = new HashMap();
      this.итог = "";
   }

   public BlockPos спрятался() {
      return this.спрятался;
   }

   void спрятался(BlockPos где) {
      this.спрятался = где;
   }

   public Место место() {
      return this.шаг == Shelter.Шаг.НАШЁЛ ? this.нашёл : null;
   }

   public boolean нет() {
      return this.шаг == Shelter.Шаг.НЕТ;
   }

   public boolean ищет() {
      return this.шаг == Shelter.Шаг.ДОМ || this.шаг == Shelter.Шаг.КОЛЬЦА || this.шаг == Shelter.Шаг.ПУТЬ;
   }

   public String словами() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 0 -> var10000 = "не ищет";
         case 4 -> var10000 = this.нашёл.словами();
         case 5 -> var10000 = "укрытия нет — " + this.итог;
         default -> var10000 = String.format(Locale.ROOT, "ищет: кольцо %d, путей %d", this.кольцо, this.путей);
      }

      return var10000;
   }

   public int путей() {
      return this.путей;
   }

   public int столбов() {
      return this.столбов;
   }

   public void искать(BoryaEntity who) {
      this.бросить();
      this.откуда = who.getBlockPos();
      this.начат = who.getWorld().getTime();
      this.кольцо = 0;
      this.вКольце = 0;
      this.путей = 0;
      this.столбов = 0;
      this.кандидаты.clear();
      this.неудачи.clear();
      this.безВыхода.clear();
      this.нашёл = null;
      this.вДоме = null;
      long сейчас = who.getWorld().getTime();
      this.плохие.values().removeIf((до) -> до <= сейчас);
      this.неудачи.addAll(this.плохие.keySet());
      this.вДоме = вДоме(who);
      if (this.вДоме != null && this.уНеудачи(this.вДоме.где())) {
         this.вДоме = null;
      }

      if (this.вДоме != null) {
         this.пробовать(who, this.вДоме);
         this.шаг = Shelter.Шаг.ДОМ;
      } else if (сухоТут(who)) {
         this.нашёл(who, new Место(who.getBlockPos(), Shelter.Вид.ТУТ, (double)0.0F, 0));
      } else {
         this.шаг = Shelter.Шаг.КОЛЬЦА;
      }
   }

   public void неудача(BoryaEntity who, BlockPos где) {
      this.плохие.put(где, who.getWorld().getTime() + 1200L);
      this.искать(who);
   }

   public void бросить() {
      if (this.дорога != null) {
         this.дорога.drop();
         this.дорога = null;
      }

      this.шаг = Shelter.Шаг.НЕ_ИЩЕТ;
   }

   public void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         Weather.Сводка погода = who.погода().сейчас();
         boolean дождь = погода.что() == Weather.Осадки.ДОЖДЬ || погода.что() == Weather.Осадки.ГРОЗА;
         boolean нужно = дождь && (погода.где() == Weather.Где.НА_НЁМ || погода.где() == Weather.Где.УКРЫТ);
         if (!нужно) {
            if (this.шаг != Shelter.Шаг.НЕ_ИЩЕТ) {
               this.бросить();
            }

            this.спрятался = null;
         } else {
            if (this.спрятался == null && who.погода().вУкрытии()) {
               this.спрятался = who.getBlockPos();
            }

            if (!(who.tasks().current() instanceof Hide)) {
               long сейчас = мир.getTime();
               boolean вытолкнули = this.шаг == Shelter.Шаг.НАШЁЛ && this.нашёл.вид() == Shelter.Вид.ТУТ && погода.где() == Weather.Где.НА_НЁМ;
               boolean устарел = this.шаг == Shelter.Шаг.НЕ_ИЩЕТ || вытолкнули || (this.шаг == Shelter.Шаг.НАШЁЛ || this.шаг == Shelter.Шаг.НЕТ) && (сейчас - this.начат >= 200L || Math.sqrt(who.getBlockPos().getSquaredDistance(this.откуда)) > (double)8.0F);
               if (устарел) {
                  this.искать(who);
               }

               switch (this.шаг.ordinal()) {
                  case 1:
                  case 3:
                     this.ждатьДорогу(who);
                     break;
                  case 2:
                     this.кольца(who, мир);
               }

            }
         }
      }
   }

   static Место вДоме(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            double даль = Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ());
            if (даль > (double)24.0F) {
               return null;
            }

            Zones.Зона зона = new Zones.Зона(вДвойные(дом.углыX()), вДвойные(дом.углыZ()), дом.низ(), дом.верх(), 0);
            List<BlockPos> места = new ArrayList();

            for(BlockPos м : HomeGuess.места(мир, зона, (double)who.getHeight())) {
               if (сухо(мир, м)) {
                  места.add(м);
               }
            }

            if (места.isEmpty()) {
               return null;
            }

            BlockPos печка = печка(мир, дом);
            BlockPos куда;
            if (печка != null) {
               куда = (BlockPos)места.stream().min(Comparator.comparingDouble((мx) -> мx.getSquaredDistance(печка))).orElseThrow();
            } else {
               double x = места.stream().mapToDouble(Vec3i::getX).average().orElse((double)0.0F);
               double y = места.stream().mapToDouble(Vec3i::getY).average().orElse((double)0.0F);
               double z = места.stream().mapToDouble(Vec3i::getZ).average().orElse((double)0.0F);
               куда = (BlockPos)места.stream().min(Comparator.comparingDouble((мx) -> мx.getSquaredDistanceFromCenter(x, y, z))).orElseThrow();
            }

            return new Место(куда, печка != null ? Shelter.Вид.ДОМ_У_ПЕЧКИ : Shelter.Вид.ДОМ, Math.sqrt(who.getBlockPos().getSquaredDistance(куда)), 0);
         }
      }

      return null;
   }

   private static double[] вДвойные(float[] из) {
      double[] в = new double[из.length];

      for(int i = 0; i < из.length; ++i) {
         в[i] = (double)из[i];
      }

      return в;
   }

   public static boolean дома(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом != null && !(who.getY() < (double)(дом.низ() - 1)) && !(who.getY() > (double)(дом.верх() + 1))) {
         Zones.Зона зона = new Zones.Зона(вДвойные(дом.углыX()), вДвойные(дом.углыZ()), дом.низ(), дом.верх(), 0);
         return HomeGuess.внутри(зона, who.getX(), who.getZ());
      } else {
         return false;
      }
   }

   public static BlockPos печкаДома(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      BlockPos var10000;
      if (дом != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            var10000 = печка(мир, дом);
            return var10000;
         }
      }

      var10000 = null;
      return var10000;
   }

   private static BlockPos печка(ServerWorld мир, HomeMemory.Дом дом) {
      double минX = Double.MAX_VALUE;
      double максX = -Double.MAX_VALUE;
      double минZ = Double.MAX_VALUE;
      double максZ = -Double.MAX_VALUE;

      for(int i = 0; i < дом.углыX().length; ++i) {
         минX = Math.min(минX, (double)дом.углыX()[i]);
         максX = Math.max(максX, (double)дом.углыX()[i]);
         минZ = Math.min(минZ, (double)дом.углыZ()[i]);
         максZ = Math.max(максZ, (double)дом.углыZ()[i]);
      }

      BlockPos лучшая = null;
      double лучше = Double.MAX_VALUE;
      BlockPos.Mutable где = new BlockPos.Mutable();

      for(int x = (int)Math.floor(минX); x <= (int)Math.ceil(максX); ++x) {
         for(int z = (int)Math.floor(минZ); z <= (int)Math.ceil(максZ); ++z) {
            for(int y = дом.низ(); y <= дом.верх(); ++y) {
               BlockState блок = мир.getBlockState(где.set(x, y, z));
               if (ПЕЧКИ.contains(блок.getBlock())) {
                  double д = Math.hypot((double)x + (double)0.5F - дом.x(), (double)z + (double)0.5F - дом.z());
                  if (д < лучше) {
                     лучше = д;
                     лучшая = где.toImmutable();
                  }
               }
            }
         }
      }

      return лучшая;
   }

   private void кольца(BoryaEntity who, ServerWorld мир) {
      int осталось = 400;

      while(осталось > 0) {
         if (this.кольцо > 100) {
            if (!this.кандидаты.isEmpty()) {
               this.следующий(who);
            } else {
               this.кончить(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.столбов, this.путей));
            }

            return;
         }

         int r = this.кольцо;

         int длина;
         for(длина = r == 0 ? 1 : 8 * r; this.вКольце < длина && осталось > 0; --осталось) {
            int[] dxz = наКольце(r, this.вКольце);
            if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 10000) {
               ++this.столбов;
               BlockPos сухая = вСтолбе(мир, this.откуда, this.откуда.getX() + dxz[0], this.откуда.getZ() + dxz[1], (double)who.getHeight());
               if (сухая != null && !this.уНеудачи(сухая)) {
                  BlockPos глубже = вглубь(мир, сухая, (double)who.getHeight());
                  Вид вид = !подКрышей(мир, глубже) ? Shelter.Вид.СУХО : (подЛиствой(мир, глубже) ? Shelter.Вид.ЛИСТВА : Shelter.Вид.КРЫША);
                  this.кандидаты.add(new Место(глубже, вид, Math.sqrt(this.откуда.getSquaredDistance(сухая)), 0));
               }
            }

            ++this.вКольце;
         }

         if (this.вКольце < длина) {
            return;
         }

         ++this.кольцо;
         this.вКольце = 0;
         if (this.кандидаты.stream().anyMatch((м) -> м.даль() <= (double)this.кольцо)) {
            this.следующий(who);
            return;
         }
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

   static BlockPos вСтолбе(ServerWorld мир, BlockPos откуда, int x, int z, double рост) {
      if (!мир.isChunkLoaded(x >> 4, z >> 4)) {
         return null;
      } else {
         int верх = мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, x, z);
         int низ = Math.max(верх - 12, откуда.getY() - 24);
         BlockPos.Mutable где = new BlockPos.Mutable();

         for(int y = Math.min(верх, откуда.getY() + 24); y >= низ; --y) {
            где.set(x, y, z);
            if (мир.getFluidState(где).isEmpty() && Terrain.standable(мир, где, рост) && сухо(мир, где)) {
               return где.toImmutable();
            }
         }

         return null;
      }
   }

   static BlockPos вглубь(ServerWorld мир, BlockPos клетка, double рост) {
      BlockPos лучшая = клетка;
      int больше = сухихВокруг(мир, клетка, рост);
      double ближе = (double)0.0F;

      for(int dx = -2; dx <= 2; ++dx) {
         for(int dz = -2; dz <= 2; ++dz) {
            for(int dy = -1; dy <= 1; ++dy) {
               BlockPos та = клетка.method_10069(dx, dy, dz);
               if (!та.equals(клетка) && мир.getFluidState(та).isEmpty() && Terrain.standable(мир, та, рост) && сухо(мир, та)) {
                  int сухих = сухихВокруг(мир, та, рост);
                  double даль = Math.sqrt(та.getSquaredDistance(клетка));
                  if (сухих > больше || сухих == больше && даль < ближе) {
                     лучшая = та;
                     больше = сухих;
                     ближе = даль;
                  }
               }
            }
         }
      }

      return лучшая;
   }

   private static int сухихВокруг(ServerWorld мир, BlockPos клетка, double рост) {
      int сухих = 0;

      for(int dx = -1; dx <= 1; ++dx) {
         for(int dz = -1; dz <= 1; ++dz) {
            BlockPos сосед = клетка.method_10069(dx, 0, dz);
            if ((dx != 0 || dz != 0) && Terrain.standable(мир, сосед, рост) && сухо(мир, сосед)) {
               ++сухих;
            }
         }
      }

      return сухих;
   }

   static boolean сухо(ServerWorld мир, BlockPos ноги) {
      return Weather.падает(мир, ноги) == Precipitation.field_9384 && Weather.падает(мир, ноги.up()) == Precipitation.field_9384 && (подКрышей(мир, ноги) || мир.isRaining());
   }

   static boolean подКрышей(ServerWorld мир, BlockPos ноги) {
      return мир.getTopPosition(net.minecraft.world.Heightmap.Type.field_13197, ноги).getY() > ноги.getY() + 1;
   }

   private static boolean сухоТут(BoryaEntity who) {
      World var2 = who.getWorld();
      boolean var10000;
      if (var2 instanceof ServerWorld мир) {
         if (сухо(мир, who.getBlockPos())) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   private static boolean подЛиствой(ServerWorld мир, BlockPos ноги) {
      BlockPos.Mutable где = new BlockPos.Mutable();
      int верх = мир.getTopPosition(net.minecraft.world.Heightmap.Type.field_13197, ноги).getY();

      for(int y = ноги.getY() + 2; y < верх; ++y) {
         BlockState блок = мир.getBlockState(где.set(ноги.getX(), y, ноги.getZ()));
         if (блок.getBlock() instanceof LeavesBlock) {
            return true;
         }

         if (блок.blocksMovement() || !блок.getFluidState().isEmpty()) {
            return false;
         }
      }

      return false;
   }

   private boolean уНеудачи(BlockPos где) {
      for(BlockPos н : this.неудачи) {
         if (н.getManhattanDistance(где) <= 3) {
            return true;
         }
      }

      return false;
   }

   private void следующий(BoryaEntity who) {
      while(true) {
         this.кандидаты.removeIf((мx) -> this.уНеудачи(мx.где()));
         this.кандидаты.sort(Comparator.comparingDouble(Место::даль));
         boolean кольцаЕщё = this.кольцо <= 100;
         if (this.кандидаты.isEmpty() || кольцаЕщё && ((Место)this.кандидаты.get(0)).даль() > (double)this.кольцо) {
            if (кольцаЕщё) {
               this.шаг = Shelter.Шаг.КОЛЬЦА;
            } else {
               this.кончить(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.столбов, this.путей));
            }

            return;
         }

         Место м = (Место)this.кандидаты.get(0);
         boolean знаю = this.безВыхода.contains(м.где());
         World var6 = who.getWorld();
         if (var6 instanceof ServerWorld мир) {
            if (!this.выход(мир, м.где(), (double)who.getHeight())) {
               this.кандидаты.remove(0);
               if (!знаю) {
                  McFriend.LOGGER.info("Боря: укрытие {} в {} — выхода на улицу нет", м.вид().слово, м.где().toShortString());
               }
               continue;
            }
         }

         if (this.путей >= 8) {
            this.кончить(who, String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.путей, this.столбов));
            return;
         }

         this.пробовать(who, (Место)this.кандидаты.remove(0));
         this.шаг = Shelter.Шаг.ПУТЬ;
         return;
      }
   }

   private boolean выход(ServerWorld мир, BlockPos откуда, double рост) {
      if (this.безВыхода.contains(откуда)) {
         return false;
      } else if (!подКрышей(мир, откуда)) {
         return true;
      } else {
         Map<BlockPos, Integer> шагов = new HashMap();
         ArrayDeque<BlockPos> очередь = new ArrayDeque();
         шагов.put(откуда, 0);
         очередь.add(откуда);
         boolean упёрся = false;
         List<BlockPos> куда = new ArrayList(6);

         while(!очередь.isEmpty()) {
            BlockPos тут = (BlockPos)очередь.poll();
            int ш = (Integer)шагов.get(тут);
            if (ш >= 24) {
               упёрся = true;
            } else {
               куда.clear();

               for(Direction к : net.minecraft.util.math.Direction.Type.field_11062) {
                  for(int dy = 1; dy >= -3; --dy) {
                     куда.add(тут.method_10069(к.getOffsetX(), dy, к.getOffsetZ()));
                  }
               }

               куда.add(тут.up());
               куда.add(тут.method_10074());

               for(BlockPos та : куда) {
                  if (!шагов.containsKey(та)) {
                     if (!мир.isChunkLoaded(та.getX() >> 4, та.getZ() >> 4)) {
                        упёрся = true;
                     } else if (шагнуть(мир, тут, та, рост)) {
                        if (!подКрышей(мир, та)) {
                           return true;
                        }

                        if (шагов.size() >= 1500) {
                           this.безВыхода.add(откуда);
                           return false;
                        }

                        шагов.put(та, ш + 1);
                        очередь.add(та);
                     }
                  }
               }
            }
         }

         if (упёрся) {
            this.безВыхода.add(откуда);
         } else {
            this.безВыхода.addAll(шагов.keySet());
         }

         return false;
      }
   }

   private static boolean шагнуть(ServerWorld мир, BlockPos тут, BlockPos та, double рост) {
      if (!Terrain.standable(мир, та, рост)) {
         return false;
      } else {
         int клеток = Math.max(1, (int)Math.ceil(рост));
         int dy = та.getY() - тут.getY();
         if (та.getX() == тут.getX() && та.getZ() == тут.getZ()) {
            return лазалка(мир, та) || dy > 0 && лазалка(мир, тут);
         } else if (dy > 0) {
            for(int k = 1; k <= клеток; ++k) {
               if (!Terrain.passable(мир, тут.up(k))) {
                  return false;
               }
            }

            return true;
         } else {
            for(int y = та.getY() + клеток; y <= тут.getY() + клеток - 1; ++y) {
               if (!Terrain.passable(мир, new BlockPos(та.getX(), y, та.getZ()))) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static boolean лазалка(ServerWorld мир, BlockPos где) {
      return мир.getBlockState(где).isIn(BlockTags.field_22414);
   }

   private void пробовать(BoryaEntity who, Место место) {
      this.пробуем = место;
      ++this.путей;
      this.дорога = Thinker.start(who.getWorld(), who.getBlockPos(), место.где(), who.body(), (double)0.0F, false);
   }

   private void ждатьДорогу(BoryaEntity who) {
      if (this.дорога != null && this.дорога.ready()) {
         Route ответ = this.дорога.answer();
         this.дорога = null;
         if (ответ.reached()) {
            this.нашёл(who, new Место(this.пробуем.где(), this.пробуем.вид(), this.пробуем.даль(), ответ.size()));
         } else {
            McFriend.LOGGER.info("Боря: укрытие {} в {} — не дойти: {}", new Object[]{this.пробуем.вид().слово, this.пробуем.где().toShortString(), ответ.why()});
            this.неудачи.add(this.пробуем.где());
            if (this.шаг == Shelter.Шаг.ДОМ) {
               if (сухоТут(who)) {
                  this.нашёл(who, new Место(who.getBlockPos(), Shelter.Вид.ТУТ, (double)0.0F, 0));
               } else {
                  this.шаг = Shelter.Шаг.КОЛЬЦА;
               }

            } else {
               this.следующий(who);
            }
         }
      }
   }

   private void нашёл(BoryaEntity who, Место место) {
      this.нашёл = место;
      this.шаг = Shelter.Шаг.НАШЁЛ;
      this.итог = "";
      McFriend.LOGGER.info("Боря: укрытие — {} ({}; столбов {}, путей {})", new Object[]{место.словами(), место.где().toShortString(), this.столбов, this.путей});
   }

   private void кончить(BoryaEntity who, String почему) {
      this.шаг = Shelter.Шаг.НЕТ;
      this.итог = почему;
      McFriend.LOGGER.info("Боря: укрытия нет — {}", почему);
   }

   static {
      ПЕЧКИ = List.of(Blocks.field_10181, Blocks.field_16334, Blocks.field_16333, Blocks.field_17350, Blocks.field_23860);
   }

   public static enum Вид {
      ТУТ("уже в укрытии"),
      ДОМ("дом"),
      ДОМ_У_ПЕЧКИ("дом, у печки"),
      КРЫША("под крышей"),
      ЛИСТВА("под листвой"),
      СУХО("на сухом, где дождя нет");

      public final String слово;

      private Вид(String слово) {
         this.слово = слово;
      }

      // $FF: synthetic method
      private static Вид[] $values() {
         return new Вид[]{ТУТ, ДОМ, ДОМ_У_ПЕЧКИ, КРЫША, ЛИСТВА, СУХО};
      }
   }

   public static record Место(BlockPos где, Вид вид, double даль, int ходов) {
      public String словами() {
         return this.вид == Shelter.Вид.ТУТ ? this.вид.слово : String.format(Locale.ROOT, "%s, %.0f бл, ходов %d", this.вид.слово, this.даль, this.ходов);
      }
   }

   private static enum Шаг {
      НЕ_ИЩЕТ,
      ДОМ,
      КОЛЬЦА,
      ПУТЬ,
      НАШЁЛ,
      НЕТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{НЕ_ИЩЕТ, ДОМ, КОЛЬЦА, ПУТЬ, НАШЁЛ, НЕТ};
      }
   }
}
