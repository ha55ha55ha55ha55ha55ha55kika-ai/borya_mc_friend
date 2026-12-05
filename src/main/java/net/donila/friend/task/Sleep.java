package net.donila.friend.task;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage.OccupationStatus;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Sounds;

public final class Sleep implements Task {
   static final int RANK = 3;
   static final int ДАЛЬ = 48;
   static final double ЛЕЧЬ = (double)2.0F;
   static final double ЛЕЧЬ_ПО_ВЫСОТЕ = (double)1.5F;
   static final long НОЧЬ_С = 12542L;
   static final long НОЧЬ_ДО = 23460L;
   public static final int ПРОВЕРЯТЬ = 20;
   static final int ИДТИ = 1200;
   private int идтиТиков = 1200;
   static final int ИСКАТЬ = 300;
   private final BedShelter навес = new BedShelter();
   private boolean ищет;
   private int искал;
   private int смотрел;
   static final int ПРИЦЕЛ = 8;
   static final int ЛОМАТЬ = 30;
   static final int ВЗМАХ = 6;
   private int ломал = -1;
   private boolean чужая;
   private long чужаяЦелаВидел = -1L;
   private int ворчал = -1;
   static final int ВОРЧАТЬ = 40;
   private Object взгляд;
   private long лёгВ = -1L;
   private boolean заТобойЛёг;
   private boolean лёгСТобой;
   public static final int ДОМ_ОЧЕНЬ_ДАЛЕКО = 300;
   private boolean лёгДнём;
   private boolean лёгВПути;
   private boolean вШахте;
   private boolean тыПоставил;
   static final double ВШАХТЕ_ДО = (double)7.0F;
   private static final Object ИДУ_СПАТЬ_ЧЬЯ = new Object();
   private boolean лёгСухим;
   private boolean промок;
   public static final double ЖДАТЬ_У_КРОВАТИ = (double)16.0F;
   public static final long РАЗБУДИЛИ = 1200L;
   static final long РАЗБУДИЛИ_БЕЗ_СИЛ = 200L;
   static final double ВЫСПАЛСЯ = (double)9.0F;
   private boolean желает;
   private boolean пожелал;
   private boolean мокнет;
   private boolean мокнетБезСил;
   static final double СИЛ_НЕСТИ = (double)1.0F;
   private boolean уступает;
   private PlayerEntity уступаетКому;
   private long уступилДо = -1L;
   private boolean уступилСказал;
   private PlayerEntity уступилКому;
   private BlockPos уступил;
   static final int УСТУПИЛ_ЖДАТЬ = 160;
   private int гонит = -1;
   static final int ГНАТЬ = 30;
   static final long УСТУПИТЬ = 200L;
   private BedShelter.Место куда;
   private BlockPos кровать;
   private BlockPos найдена;
   private boolean лёг;
   private boolean кончил;
   private int trip = -1;
   private int шёл;
   private final Set<BlockPos> плохие = new HashSet();
   private long ночьПлохих = -1L;
   static final int РЯДОМ_НИЧЬЯ = 24;
   static final int СПИТ_ДОЛГО = 100;
   private boolean немогуЛечь;
   static final double МОНСТРЫ_ВБОК = (double)8.0F;
   static final double МОНСТРЫ_ВЫСОТА = (double)5.0F;
   static final double ПОЖЕЛАТЬ_РЯДОМ = (double)16.0F;
   static final double УШЁЛ = (double)6.0F;
   private PlayerEntity ворчалСтоя;

   static boolean неЛожится(ServerWorld мир, BoryaEntity who) {
      long в = who.разбудилиВ();
      if (в < 0L) {
         return false;
      } else {
         double сил = who.meters().value("энергия");
         long прошло = мир.getTime() - в;
         if (!(сил < (double)3.0F) && !who.разбудилиБезСил()) {
            if (!(сил < (double)9.0F) && who.разбудилиДоУтра()) {
               if (мир.isDay()) {
                  who.разбудилиЗабыть();
                  return false;
               } else {
                  return true;
               }
            } else {
               return прошло < 1200L;
            }
         } else {
            return прошло < 200L;
         }
      }
   }

   public String name() {
      return "спать";
   }

   public int rank() {
      return this.лёг ? 50 : (this.занятКроватью() ? 15 : 3);
   }

   public String doing() {
      if (this.лёг) {
         return "спит";
      } else if (this.ворчал >= 0) {
         return "ворчит: в его кровати лежат";
      } else if (this.гонит >= 0) {
         return "прогоняет жителя из своей кровати";
      } else {
         return this.кровать == null ? "" : (this.чужая ? "идёт в другую кровать " : "идёт к кровати ") + this.кровать.toShortString();
      }
   }

   boolean занятКроватью() {
      return this.ищет || this.ломал >= 0 || this.ворчал >= 0 || this.гонит >= 0 || this.уступилДо >= 0L;
   }

   public boolean claims(BoryaEntity who) {
      if (who.isSleeping()) {
         return true;
      } else {
         if (who.age % 20 == 0) {
            World var3 = who.getWorld();
            if (var3 instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)var3;
               if (who.вПутиДомой() && !Tiredness.устал(who)) {
                  return false;
               }

               if (who.hurtTime > 0) {
                  return false;
               }

               BlockPos ждал = who.ждётНочиУ();
               if (ждал != null && (!Tiredness.устал(who) || !(мир.getBlockState(ждал).getBlock() instanceof BedBlock))) {
                  who.ждётНочиУ((BlockPos)null);
               }

               if (!пораПоВремени(мир, who)) {
                  return false;
               }

               if (who.ждётНочиУ() == null || пораЛечь(мир, who) || !ждётРядом(who) && !(who.tasks().current() instanceof Hide)) {
                  if (мир.getTime() < who.обиделсяДо()) {
                     return false;
                  }

                  if (неЛожится(мир, who) && !тыЛёг(мир, who)) {
                     return false;
                  }

                  Task сейчас = who.tasks().current();
                  if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !Tiredness.устал(who)) {
                     return false;
                  }

                  who.кровать().проверить(who);
                  who.кровать().изМешка(who, мир);
                  BlockPos куда = кудаЛечь(мир, who);
                  if (куда != null && !this.плохие(мир).contains(куда) && пораСпать(who)) {
                     this.найдена = куда;
                     return true;
                  }

                  return false;
               }

               return false;
            }
         }

         return false;
      }
   }

   static boolean можноСпать(ServerWorld мир) {
      return !мир.isDay();
   }

   public static boolean ждётРядом(BoryaEntity who) {
      BlockPos кровать = who.ждётНочиУ();
      if (кровать == null) {
         return false;
      } else {
         Vec3d к = Vec3d.ofBottomCenter(кровать);
         double dx = who.getX() - к.x;
         double dz = who.getZ() - к.z;
         return dx * dx + dz * dz <= (double)256.0F;
      }
   }

   static boolean тыЛёг(ServerWorld мир, BoryaEntity who) {
      for(ServerPlayerEntity игрок : мир.getPlayers()) {
         if (игрок.isSleeping() && игрок.squaredDistanceTo(who) <= (double)2304.0F) {
            return true;
         }
      }

      return false;
   }

   static boolean пораПоВремени(ServerWorld мир, BoryaEntity who) {
      if (who.свояШахта().вПоходе()) {
         return Tiredness.отдыхает(who);
      } else if (!who.шахта().заперта() && !who.заМнойДалеко()) {
         boolean заМной = who.switched("ходить за мной");
         if (!Tiredness.отдыхает(who) && (!Tiredness.устал(who) || заМной)) {
            if (!можноСпать(мир)) {
               return false;
            } else {
               return ночь(мир) && !заМной && !who.шахта().сам().тренировочнаяНочь(who) || тыЛёг(мир, who);
            }
         } else {
            return true;
         }
      } else {
         return кроватьВШахте(мир, who) != null || можноСпать(мир) && тыЛёг(мир, who);
      }
   }

   static boolean вПутиДалеко(BoryaEntity who) {
      HomeMemory.Дом д = who.дом().дом();
      return who.вПутиДомой() && д != null && Math.hypot(who.getX() - д.x(), who.getZ() - д.z()) > (double)32.0F;
   }

   static boolean пораЛечь(ServerWorld мир, BoryaEntity who) {
      if (!who.шахта().заперта() && !who.заМнойДалеко()) {
         if (вПутиДалеко(who) && Tiredness.устал(who)) {
            return true;
         } else if (Tiredness.отдыхает(who)) {
            return true;
         } else if (!можноСпать(мир)) {
            return false;
         } else {
            boolean заМной = who.switched("ходить за мной");
            return ночь(мир) && !заМной && (!who.шахта().сам().тренировочнаяНочь(who) || Tiredness.устал(who)) || тыЛёг(мир, who);
         }
      } else {
         return кроватьВШахте(мир, who) != null || можноСпать(мир) && тыЛёг(мир, who);
      }
   }

   public static boolean естьГдеЛечь(BoryaEntity who) {
      World var2 = who.getWorld();
      boolean var10000;
      if (var2 instanceof ServerWorld мир) {
         if (кудаЛечь(мир, who) != null) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   public static boolean домОченьДалеко(BoryaEntity who) {
      BlockPos своя = who.кровать().где();
      return своя != null && своя.getSquaredDistance(who.getBlockPos()) > (double)90000.0F;
   }

   static String случайСна(BoryaEntity who, boolean сТобой) {
      double сил = who.meters().value("энергия");
      return сТобой ? "лёг с тобой" : (сил <= (double)1.0F ? "без сил" : (сил < (double)5.0F ? "уставший" : "бодрый"));
   }

   static BlockPos кудаЛечь(ServerWorld мир, BoryaEntity who) {
      BlockPos своя = who.кровать().где();
      long сейчас = мир.getTime();
      if (who.шахта().заперта()) {
         BlockPos вШахте = кроватьВШахте(мир, who);
         if (вШахте != null) {
            return вШахте;
         } else if (!тыЛёг(мир, who)) {
            return null;
         } else {
            BlockPos ничья = ничьяРядом(мир, who, сейчас, 24, false, true);
            return ничья != null ? ничья : сЖителемРядом(мир, who, сейчас, 24);
         }
      } else if (своя == null || !who.кровать().доступна(своя, мир) || who.кровать().уступлена(своя, сейчас) || !(своя.getSquaredDistance(who.getBlockPos()) <= (double)2304.0F) || !свободна(мир, своя) && !занятаЖителем(мир, своя) && BoryaBed.изголовье(мир, своя) && (!занятаИгроком(мир, своя) || кудаВместо(мир, who, своя) == null)) {
         boolean своейНет = своя == null || !who.кровать().доступна(своя, мир) || своя.getSquaredDistance(who.getBlockPos()) > (double)2304.0F;
         if (Tiredness.устал(who)) {
            BlockPos рядом = ничьяРядом(мир, who, сейчас, 48, Tiredness.безСил(who), true);
            if (рядом != null) {
               return рядом;
            } else {
               BlockPos сЖителем = сЖителемРядом(мир, who, сейчас, 48);
               if (сЖителем != null) {
                  return сЖителем;
               } else if (вПутиДалеко(who)) {
                  return null;
               } else {
                  return своя == null || !who.кровать().доступна(своя, мир) || who.кровать().уступлена(своя, сейчас) || !(своя.getSquaredDistance(who.getBlockPos()) <= (double)90000.0F) || !свободна(мир, своя) && !занятаЖителем(мир, своя) && BoryaBed.изголовье(мир, своя) ? null : своя;
               }
            }
         } else if (своейНет || who.switched("ходить за мной") && тыЛёг(мир, who)) {
            BlockPos ничья = ничьяРядом(мир, who, сейчас);
            if (ничья == null) {
               ничья = ничьяРядом(мир, who, сейчас, 24, false, true);
            }

            return ничья != null ? ничья : сЖителемРядом(мир, who, сейчас, 24);
         } else {
            return null;
         }
      } else {
         return своя;
      }
   }

   public static BlockPos кроватьВШахте(ServerWorld мир, BoryaEntity who) {
      if (who.шахта().заперта() && Tiredness.устал(who)) {
         BlockPos твоя = who.кирка().тыПоставилКровать(who);
         if (твоя != null && свободна(мир, твоя) && who.кровать().доступна(твоя, мир)) {
            return твоя;
         } else {
            return Tiredness.безСил(who) ? ничьяРядом(мир, who, мир.getTime(), 24, false, false) : null;
         }
      } else {
         return null;
      }
   }

   static BlockPos ничьяРядом(ServerWorld мир, BoryaEntity who, long сейчас) {
      return ничьяРядом(мир, who, сейчас, 24, false, false);
   }

   static BlockPos ничьяРядом(ServerWorld мир, BoryaEntity who, long сейчас, int даль, boolean твоюМожно, boolean жителяМожно) {
      Set<BlockPos> игроков = твоюМожно ? Set.of() : BoryaBed.кроватиТвои(мир, who);
      return (BlockPos)мир.getPointOfInterestStorage().getNearestPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (где) -> свободна(мир, где) && !игроков.contains(где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас), who.getBlockPos(), даль, жителяМожно ? OccupationStatus.field_18489 : OccupationStatus.field_18487).orElse((Object)null);
   }

   static BlockPos сЖителемРядом(ServerWorld мир, BoryaEntity who, long сейчас, int даль) {
      Set<BlockPos> игроков = BoryaBed.кроватиТвои(мир, who);
      return (BlockPos)мир.getPointOfInterestStorage().getNearestPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (где) -> занятаЖителем(мир, где) && !игроков.contains(где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас), who.getBlockPos(), даль, OccupationStatus.field_18489).orElse((Object)null);
   }

   static boolean занятаЖителем(ServerWorld мир, BlockPos где) {
      return занявший(мир, где) instanceof VillagerEntity;
   }

   public static boolean спитДолго(BoryaEntity who) {
      boolean var10000;
      if (who.isSleeping()) {
         Task var2 = who.tasks().current();
         if (var2 instanceof Sleep) {
            Sleep сон = (Sleep)var2;
            if (сон.лёг && сон.лёгВ >= 0L && who.getWorld().getTime() - сон.лёгВ >= 100L) {
               var10000 = true;
               return var10000;
            }
         }
      }

      var10000 = false;
      return var10000;
   }

   public static boolean идётСпать(BoryaEntity who) {
      Task сейчас = who.tasks().current();
      return who.isSleeping() || сейчас instanceof Sleep || сейчас instanceof BedCarry || пораСпать(who);
   }

   public static boolean пораСпать(BoryaEntity who) {
      World var2 = who.getWorld();
      if (var2 instanceof ServerWorld мир) {
         if (!who.ordered() && !who.isSleeping() && пораПоВремени(мир, who)) {
            return кудаЛечь(мир, who) != null;
         }
      }

      return false;
   }

   static BlockPos кудаВместо(ServerWorld мир, BoryaEntity who, BlockPos своя) {
      BlockPos пара = парная(мир, своя);
      if (пара != null && свободна(мир, пара)) {
         return пара;
      } else {
         long сейчас = мир.getTime();
         BlockPos свободная = (BlockPos)мир.getPointOfInterestStorage().getNearestPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (где) -> !где.equals(своя) && свободна(мир, где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас), своя, 48, OccupationStatus.field_18487).orElse((Object)null);
         if (свободная != null) {
            return свободная;
         } else {
            return пара != null && занятаЖителем(мир, пара) ? пара : (BlockPos)мир.getPointOfInterestStorage().getNearestPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (где) -> !где.equals(своя) && занятаЖителем(мир, где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас), своя, 48, OccupationStatus.field_18489).orElse((Object)null);
         }
      }
   }

   static BlockPos парная(ServerWorld мир, BlockPos голова) {
      BlockState s = мир.getBlockState(голова);
      if (!(s.getBlock() instanceof BedBlock)) {
         return null;
      } else {
         Direction смотрит = (Direction)s.get(BedBlock.FACING);

         for(Direction бок : new Direction[]{смотрит.rotateYClockwise(), смотрит.rotateYCounterclockwise()}) {
            BlockPos рядом = голова.method_10093(бок);
            BlockState т = мир.getBlockState(рядом);
            if (т.getBlock() instanceof BedBlock && т.get(BedBlock.PART) == BedPart.field_12560 && т.get(BedBlock.FACING) == смотрит) {
               return рядом;
            }
         }

         return null;
      }
   }

   static LivingEntity занявший(ServerWorld мир, BlockPos где) {
      for(ServerPlayerEntity игрок : мир.getPlayers()) {
         if (игрок.isSleeping() && где.equals(игрок.getSleepingPosition().orElse((Object)null))) {
            return игрок;
         }
      }

      return (LivingEntity)мир.getEntitiesByClass(LivingEntity.class, (new Box(где)).expand((double)1.0F), (е) -> е.isSleeping() && где.equals(е.getSleepingPosition().orElse((Object)null))).stream().findFirst().orElse((Object)null);
   }

   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.немогуЛечь = false;
      this.шёл = 0;
      this.trip = -1;
      this.ищет = false;
      this.ломал = -1;
      this.гонит = -1;
      this.желает = false;
      this.пожелал = false;
      this.мокнет = false;
      this.мокнетБезСил = false;
      this.уступает = false;
      this.уступаетКому = null;
      this.уступилДо = -1L;
      this.уступилКому = null;
      this.уступил = null;
      this.заТобойЛёг = false;
      this.лёгСТобой = false;
      if (Tiredness.отдыхает(who) && who.switched("ходить за мной") && естьГдеЛечь(who) && !who.шахта().заперта() && !who.заМнойДалеко()) {
         who.flip("ходить за мной", false);
         McFriend.LOGGER.info("Боря: сил нет — иду спать, «ходи за мной» снял");
      }

      this.лёг = who.isSleeping();
      if (this.лёг) {
         this.кровать = (BlockPos)who.getSleepingPosition().orElse((Object)null);
         this.лёгВ = who.getWorld().getTime();
         this.лёгДнём = who.getWorld().isDay();
         this.лёгВПути = вПутиДалеко(who);
         this.заТобойЛёг = who.switched("ходить за мной") && !Tiredness.отдыхает(who);
         this.лёгСТобой = this.заТобойЛёг || мирГроза(who) && тыЛёгРядом(who);
         this.вШахте = who.шахта().заперта() && Tiredness.устал(who) && !тыЛёгРядом(who);
         if (this.вШахте) {
            this.заТобойЛёг = false;
            this.лёгСТобой = false;
         }

         this.тыПоставил = false;
         who.bubble().спит(true);
         McFriend.LOGGER.info("Боря: сплю дальше");
      } else {
         this.кровать = this.найдена;
         this.лёгВ = -1L;
         World var4 = who.getWorld();
         BlockPos var10000;
         if (var4 instanceof ServerWorld) {
            ServerWorld мирШ = (ServerWorld)var4;
            var10000 = кроватьВШахте(мирШ, who);
         } else {
            var10000 = null;
         }

         BlockPos вШахте = var10000;
         this.вШахте = вШахте != null && вШахте.equals(this.кровать) && !тыЛёгРядом(who);
         this.тыПоставил = this.вШахте && who.кирка().тыПоставилКровать(who) != null && this.кровать.equals(who.кирка().тыПоставилКровать(who));
         this.чужая = this.кровать != null && !this.кровать.equals(who.кровать().где());
         this.ворчал = -1;
         if (this.кровать != null) {
            var4 = who.getWorld();
            if (var4 instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)var4;
               if (BoryaBed.изголовье(мир, this.кровать) && !свободна(мир, this.кровать)) {
                  BlockPos пара = парная(мир, this.кровать);
                  if (пара != null && свободна(мир, пара) && !занятаЖителем(мир, this.кровать)) {
                     McFriend.LOGGER.info("Боря: на моей половине двойной лежат — лягу на другую {}", пара.toShortString());
                     this.кровать = пара;
                     this.чужая = true;
                     who.кровать().замена(мир, пара);
                  } else if (!занятаИгроком(мир, this.кровать) && !занятаЖителем(мир, this.кровать)) {
                     this.кончил = true;
                     return;
                  }
               } else if (this.чужая) {
                  who.кровать().замена(мир, this.кровать);
               }

               who.безЛопаты(true);
               who.вплавь(true);
               if (!who.sendTo(this.кровать)) {
                  this.неПройти(who, "ноги не взяли цель");
                  return;
               }

               this.trip = who.trip();
               this.идтиТиков = 1200 + (int)(Math.sqrt(this.кровать.getSquaredDistance(who.getBlockPos())) / (double)3.0F * (double)20.0F);
               if (Tiredness.безСил(who)) {
                  this.пожелал |= Remark.сказать(who, Lines.БЕЗ_СИЛ, (Object)null);
               } else if (Tiredness.устал(who) && мир.hasRain(who.getBlockPos().up())) {
                  this.пожелал |= Remark.сказать(who, Lines.СПАТЬ_ПОД_ДОЖДЁМ, (Object)null);
               } else if (ночь(мир) && кому(мир, who) == null) {
                  this.пожелал |= Remark.сказать(who, Lines.ИДУ_СПАТЬ, ИДУ_СПАТЬ_ЧЬЯ);
               }

               McFriend.LOGGER.info("Боря: иду спать — кровать {}", this.кровать.toShortString());
               return;
            }
         }

         this.кончил = true;
      }
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил && this.кровать != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (!this.лёг) {
               if (this.уступилДо >= 0L) {
                  this.уступилИдти(who, мир);
                  return;
               }

               if (!пораПоВремени(мир, who)) {
                  if (this.идёт(who)) {
                     who.stop();
                  }

                  this.навес.бросить();
                  this.кончил = true;
                  McFriend.LOGGER.info("Боря: не пора спать — не иду (утро, или ты встал)");
                  return;
               }

               if (this.желает) {
                  if (who.bubble().моя(this)) {
                     return;
                  }

                  this.желает = false;
               }

               if (this.гонит >= 0) {
                  this.гнать(who, мир);
                  return;
               }

               if (this.ломал >= 0) {
                  this.ломать(who, мир);
                  return;
               }

               if (this.ищет) {
                  this.искатьНавес(who, мир);
                  return;
               }

               if (this.ворчал >= 0) {
                  this.ворчать(who, мир);
                  return;
               }

               if (this.ворчитСтоя(who)) {
                  return;
               }

               if (!this.чужая && who.age % 20 == 0) {
                  who.кровать().проверить(who);
                  if (!this.кровать.equals(who.кровать().где())) {
                     if (this.идёт(who)) {
                        who.stop();
                     }

                     this.кончил = true;
                     if (who.кровать().где() != null) {
                        Remark.сказать(who, Lines.КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ, (Object)null);
                     }

                     McFriend.LOGGER.info("Боря: кровать {} больше не моя — иду к своей", this.кровать.toShortString());
                     return;
                  }
               }

               if (BoryaBed.изголовье(мир, this.кровать) && this.чужая && BoryaBed.видитМесто(who, this.кровать)) {
                  this.чужаяЦелаВидел = мир.getTime();
               }

               if (!BoryaBed.изголовье(мир, this.кровать)) {
                  if (this.чужая && BoryaBed.заметилПропажу(who, this.кровать, this.чужаяЦелаВидел)) {
                     if (this.идёт(who)) {
                        who.stop();
                     }

                     if (!this.вместо(who, мир)) {
                        this.неДошёл(who, "кровать на ночь сломали, другой нет");
                     }

                     return;
                  }
               } else if (!свободна(мир, this.кровать)) {
                  if (this.чужая && !занятаЖителем(мир, this.кровать)) {
                     if (this.идёт(who)) {
                        who.stop();
                     }

                     if (!this.вместо(who, мир)) {
                        this.неДошёл(who, "и эту кровать заняли, другой нет");
                     }

                     return;
                  }

                  if (!занятаИгроком(мир, this.кровать) && !занятаЖителем(мир, this.кровать)) {
                     if (this.идёт(who)) {
                        who.stop();
                     }

                     this.неДошёл(who, "кровать занята или её нет");
                     return;
                  }
               }

               if (рядом(who, this.кровать)) {
                  if (this.идёт(who)) {
                     who.stop();
                  }

                  if (!BoryaBed.изголовье(мир, this.кровать)) {
                     if (this.чужая) {
                        if (!this.вместо(who, мир)) {
                           this.неДошёл(who, "кровать на ночь сломали, другой нет");
                        }
                     } else {
                        who.кровать().нетНаМесте(who);
                        this.кончил = true;
                     }

                     return;
                  }

                  if (!пораЛечь(мир, who)) {
                     this.ждать(who);
                     return;
                  }

                  if (!this.чужая && занятаИгроком(мир, this.кровать)) {
                     this.ворчал = 0;
                     return;
                  }

                  if (занятаЖителем(мир, this.кровать)) {
                     this.гонит = 0;
                     return;
                  }

                  if (!this.чужая && !this.мокнет && BoryaBed.подДождём(мир, this.кровать)) {
                     if (who.meters().value("энергия") < (double)1.0F) {
                        who.кровать().мокну(who, "сил нет переносить");
                        this.мокнет = true;
                        this.мокнетБезСил = true;
                     } else if (who.кровать().можноПеренести(мир)) {
                        this.ищет = true;
                        this.искал = 0;
                        this.смотрел = 0;
                        this.навес.искать(who, this.кровать, Set.of());
                        McFriend.LOGGER.info("Боря: на кровать {} льёт — ищу навес", this.кровать.toShortString());
                        return;
                     }
                  }

                  this.лечь(who);
                  return;
               }

               if (!this.идёт(who)) {
                  this.неПройти(who, String.format(Locale.ROOT, "ноги встали в %.1f бл от кровати", who.getPos().distanceTo(Vec3d.ofBottomCenter(this.кровать))));
                  return;
               }

               if (++this.шёл > this.идтиТиков) {
                  who.stop();
                  this.неПройти(who, "за " + this.идтиТиков / 20 + " с не дошёл");
               }

               return;
            }

            if (!who.isSleeping()) {
               this.встал(who, "разбудили");
               if (who.hurtTime > 0) {
                  Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, (Object)null, Set.of(случайСна(who, this.лёгСТобой)));
               }

               return;
            }

            if (this.уступает) {
               this.уступить(who, мир);
               return;
            }

            if (this.заТобойЛёг && who.switched("ходить за мной") && тыУшёл(мир, who)) {
               who.wakeUp();
               this.встал(who, "ты встал и ушёл — иду за тобой");
               this.сказатьВставая(who, мир);
               return;
            }

            if (this.вШахте) {
               if (who.meters().value("энергия") >= (double)7.0F) {
                  who.wakeUp();
                  this.встал(who, "в шахте выспался до 7");
                  who.кирка().проснулсяВШахте(who, мир, this.кровать);
               }

               return;
            }

            if (this.лёгДнём && ночь(мир)) {
               this.лёгДнём = false;
            }

            if (!this.промок && this.лёгСухим && who.age % 20 == 0 && BoryaBed.подДождём(мир, this.кровать)) {
               this.промок = true;
            }

            if (мир.isDay()) {
               if (this.лёгДнём && (Tiredness.отдыхает(who) || this.лёгВПути && who.meters().value("энергия") < (double)5.0F)) {
                  return;
               }

               who.wakeUp();
               this.встал(who, this.лёгДнём ? "отдохнул до 5" : "утро");
               if (!this.лёгДнём) {
                  boolean невыспался = !this.промок && who.meters().value("энергия") < (double)5.0F;
                  who.обУсталости().утром(who, невыспался ? Lines.НЕ_ВЫСПАЛСЯ : (this.промок ? Lines.ПРОМОК_ВО_СНЕ : Lines.УТРО));
               }
            }

            return;
         }
      }

   }

   private void искатьНавес(BoryaEntity who, ServerWorld мир) {
      if (!свободна(мир, this.кровать)) {
         this.ищет = false;
         this.навес.бросить();
         this.неДошёл(who, "кровать занята или её нет");
      } else if (!BoryaBed.подДождём(мир, this.кровать)) {
         this.ищет = false;
         this.навес.бросить();
         McFriend.LOGGER.info("Боря: дождь над кроватью кончился — ложусь");
         this.лечь(who);
      } else {
         BlockState s = мир.getBlockState(this.кровать);
         Vec3d середина = BoryaBed.середина(this.кровать, (Direction)s.get(BedBlock.FACING));
         this.глядеть(who, середина);
         ++this.смотрел;
         this.навес.tick(who);
         BedShelter.Место место = this.навес.место();
         if (место == null || this.смотрел >= 8 && !(Gaze.вбокДо(who, середина) > (double)15.0F) || this.смотрел >= 30) {
            if (место != null) {
               this.ищет = false;
               this.куда = место;
               this.ломал = 0;
               Remark.сказать(who, Lines.НЕСУ_КРОВАТЬ, (Object)null);
            } else {
               if (this.навес.нет() || ++this.искал > 300) {
                  String почему = this.навес.нет() ? this.навес.итог() : "искал 15 с";
                  this.ищет = false;
                  this.навес.бросить();
                  who.кровать().мокну(who, почему);
                  this.мокнет = true;
                  this.лечь(who);
               }

            }
         }
      }
   }

   private void ломать(BoryaEntity who, ServerWorld мир) {
      if (!свободна(мир, this.кровать)) {
         this.трещиныПрочь(who, мир);
         this.ломал = -1;
         this.неДошёл(who, "кровать занята или её нет");
      } else {
         BlockState s = мир.getBlockState(this.кровать);
         Direction смотрит = (Direction)s.get(BedBlock.FACING);
         BlockPos ноги = this.кровать.method_10093(смотрит.getOpposite());
         this.глядеть(who, BoryaBed.середина(this.кровать, смотрит));
         if (this.ломал % 6 == 0) {
            who.swingHand(Hand.field_5808);
            BlockSoundGroup звук = s.getSoundGroup();
            мир.playSound((PlayerEntity)null, this.кровать, звук.getHitSound(), SoundCategory.field_15245, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
            Vec3d середина = BoryaBed.середина(this.кровать, смотрит);
            мир.spawnParticles(new BlockStateParticleEffect(ParticleTypes.field_11217, s), середина.x, середина.y + 0.1, середина.z, 6, 0.3, 0.05, 0.3, 0.02);
         }

         ++this.ломал;
         int стадия = Math.min(9, this.ломал * 10 / 30);
         мир.setBlockBreakingInfo(who.getId(), this.кровать, стадия);
         мир.setBlockBreakingInfo(-1 - who.getId(), ноги, стадия);
         who.кровать().трещины(стадия);
         if (this.ломал >= 30) {
            this.трещиныПрочь(who, мир);
            this.ломал = -1;
            who.кровать().проверить(who);
            if (!this.кровать.equals(who.кровать().где())) {
               this.ужеНеМоя(who);
            } else {
               who.кровать().мимоСнял(Gaze.вбокДо(who, BoryaBed.середина(this.кровать, смотрит)));
               who.кровать().взял(who, мир, this.куда.голова(), this.куда.смотрит());
               this.неГлядеть(who);
               this.кровать = null;
               this.кончил = true;
            }
         }
      }
   }

   private void трещиныПрочь(BoryaEntity who, ServerWorld мир) {
      мир.setBlockBreakingInfo(who.getId(), this.кровать, -1);
      BlockState s = мир.getBlockState(this.кровать);
      if (s.getBlock() instanceof BedBlock) {
         мир.setBlockBreakingInfo(-1 - who.getId(), this.кровать.method_10093(((Direction)s.get(BedBlock.FACING)).getOpposite()), -1);
      }

      who.кровать().трещины(-1);
   }

   private void ворчать(BoryaEntity who, ServerWorld мир) {
      LivingEntity кто = занявший(мир, this.кровать);
      BlockState s = мир.getBlockState(this.кровать);
      Vec3d смотреть = кто != null ? кто.getEyePos() : (s.getBlock() instanceof BedBlock ? BoryaBed.середина(this.кровать, (Direction)s.get(BedBlock.FACING)) : Vec3d.ofCenter(this.кровать));
      if (кто != null) {
         this.глядеть(who, (Entity)кто);
      } else {
         this.глядеть(who, смотреть);
      }

      if (this.ворчал == 0) {
         who.кровать().ворчит(who, мир, кто == null ? "кто-то" : (кто instanceof ServerPlayerEntity ? "ты" : кто.getName().getString()));
         if (!Remark.сказать(who, Lines.КРОВАТЬ_ЗАНЯЛ, this)) {
            Sounds.голосом(who, "ворчит");
         }
      }

      if (++this.ворчал >= 40) {
         this.ворчал = -1;
         who.кровать().мимоВорча(Gaze.вбокДо(who, смотреть));
         this.неГлядеть(who);
         if (!свободна(мир, this.кровать)) {
            if (!this.вместо(who, мир)) {
               this.кончил = true;
               McFriend.LOGGER.info("Боря: в моей кровати лежат, а другой свободной нет — не сплю");
            }

         }
      }
   }

   private boolean вместо(BoryaEntity who, ServerWorld мир) {
      BlockPos своя = who.кровать().где();
      BlockPos куда = своя == null ? null : кудаВместо(мир, who, своя);
      if (куда != null && !this.плохие(мир).contains(куда)) {
         this.кровать = куда;
         this.чужая = true;
         this.шёл = 0;
         who.кровать().замена(мир, куда);
         if (!who.sendTo(куда)) {
            return false;
         } else {
            this.trip = who.trip();
            McFriend.LOGGER.info("Боря: иду спать в другую — {}", куда.toShortString());
            return true;
         }
      } else {
         return false;
      }
   }

   private MobEntity монстрУКровати(BoryaEntity who) {
      Stream var10000 = who.getWorld().getEntitiesByClass(MobEntity.class, (new Box(this.кровать)).expand((double)8.0F, (double)5.0F, (double)8.0F), Enemies::злой).stream();
      Objects.requireNonNull(who);
      return (MobEntity)var10000.min(Comparator.comparingDouble(who::squaredDistanceTo)).orElse((Object)null);
   }

   private void лечь(BoryaEntity who) {
      MobEntity монстр = this.монстрУКровати(who);
      if (монстр != null) {
         if (!this.немогуЛечь) {
            this.немогуЛечь = true;
            McFriend.LOGGER.info("Боря: у кровати {} — не могу лечь", монстр.getType().getName().getString());
            Remark.сказать(who, Lines.БОЙ_НЕ_ЛЕЧЬ, this);
         }

         if (who.age % 60 < 20) {
            this.глядеть(who, монстр.getEyePos());
         } else {
            this.неГлядеть(who);
         }

      } else {
         if (this.немогуЛечь) {
            this.немогуЛечь = false;
            this.неГлядеть(who);
            McFriend.LOGGER.info("Боря: монстры ушли — ложусь");
         }

         if (!this.чужая) {
            who.кровать().проверить(who);
            if (!this.кровать.equals(who.кровать().где())) {
               this.ужеНеМоя(who);
               return;
            }
         }

         if (!this.пожелал && this.мокнет && Remark.сказать(who, this.мокнетБезСил ? Lines.МОКНУ_БЕЗ_СИЛ : Lines.МОКНУ, this)) {
            this.пожелал = true;
            this.желает = true;
         } else if (!this.пожелал && who.getWorld().isDay() && Tiredness.отдыхает(who) && Remark.сказать(who, Lines.СПЛЮ_ДНЁМ, this)) {
            this.пожелал = true;
            this.желает = true;
         } else {
            boolean своё = who.bubble().моя(this);
            if (!who.bubble().говорит() || своё) {
               boolean спасибо = this.тыПоставил && !своё && !this.пожелал && !this.кровать.equals(who.кирка().поблагодарилЗа) && Remark.сказать(who, Lines.СОН_ТЫ_ПОСТАВИЛ, this);
               if (спасибо) {
                  who.кирка().поблагодарилЗа = this.кровать.toImmutable();
               }

               boolean var10001;
               label93: {
                  this.пожелал |= спасибо;
                  boolean желаю = !спасибо && !своё && !this.пожелал && this.пожелать(who);
                  this.пожелал |= желаю;
                  this.неГлядеть(who);
                  who.sleep(this.кровать);
                  who.разбудилиЗабыть();
                  who.bubble().спит(true, желаю || своё || спасибо);
                  this.лёг = true;
                  this.лёгСТобой = !this.вШахте && who.switched("ходить за мной") && !Tiredness.отдыхает(who) || мирГроза(who) && тыЛёгРядом(who);
                  this.лёгВ = who.getWorld().getTime();
                  this.заТобойЛёг = !this.вШахте && who.switched("ходить за мной") && !Tiredness.отдыхает(who);
                  this.лёгДнём = who.getWorld().isDay();
                  this.лёгВПути = вПутиДалеко(who);
                  World var7 = who.getWorld();
                  if (var7 instanceof ServerWorld) {
                     ServerWorld м = (ServerWorld)var7;
                     if (BoryaBed.подДождём(м, this.кровать)) {
                        var10001 = true;
                        break label93;
                     }
                  }

                  var10001 = false;
               }

               this.лёгСухим = !var10001;
               this.промок = false;
               who.ждётНочиУ((BlockPos)null);
               McFriend.LOGGER.info("Боря: лёг спать — кровать {}", this.кровать.toShortString());
            }
         }
      }
   }

   private boolean пожелать(BoryaEntity who) {
      World var3 = who.getWorld();
      if (!(var3 instanceof ServerWorld мир)) {
         return false;
      } else {
         ServerPlayerEntity var10 = кому(мир, who);
         long сейчас = мир.getTime();
         BlockPos пара = парная(мир, this.кровать);
         boolean рядомНаДвойной = false;

         for(ServerPlayerEntity игрок : мир.getPlayers()) {
            if (пара != null && игрок.isSleeping() && пара.equals(игрок.getSleepingPosition().orElse((Object)null))) {
               var10 = игрок;
               рядомНаДвойной = true;
               break;
            }
         }

         Identifier вид = рядомНаДвойной ? Lines.ДВОЙНАЯ : (мир.isThundering() && !ночь(мир) ? Lines.ГРОЗА_ДНЁМ : Lines.СПОКОЙНОЙ_НОЧИ);
         if (who.шахта().сам().хотелДраться(who)) {
            вид = Lines.БОЙ_ХОТЕЛ_ДРАТЬСЯ;
         }

         if (var10 != null && Lines.знаем(вид) && who.said().можно(вид, сейчас)) {
            Lines.Фраза фраза = Lines.про(вид, who, who.met(), who.getRandom());
            if (фраза.пусто()) {
               return false;
            } else {
               who.said().сказал(вид, сейчас);
               who.met().встретил(вид);
               who.bubble().сказатьСЛицом(фраза, this);
               who.diary().write(сейчас, "сказал игроку", "«" + фраза.текст() + "»", "", 1, this.name(), "ты уже лёг спать, и я лёг");
               McFriend.LOGGER.info("Боря: «{}» — ты уже лежишь", фраза.текст());
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static ServerPlayerEntity кому(ServerWorld мир, BoryaEntity who) {
      for(ServerPlayerEntity игрок : мир.getPlayers()) {
         if (игрок.isSleeping() && (double)игрок.distanceTo(who) <= (double)16.0F) {
            return игрок;
         }
      }

      return null;
   }

   private void гнать(BoryaEntity who, ServerWorld мир) {
      LivingEntity кто = занявший(мир, this.кровать);
      if (кто instanceof VillagerEntity житель) {
         this.глядеть(who, (Entity)житель);
         if (this.гонит == 0) {
            this.сказатьЖителю(who, мир);
         }

         if (++this.гонит >= 30) {
            житель.wakeUp();
            житель.getBrain().getOptionalRegisteredMemory(MemoryModuleType.field_18438).filter((дом) -> дом.comp_2208().equals(this.кровать) && дом.comp_2207() == мир.getRegistryKey()).ifPresent((дом) -> {
               житель.getBrain().forget(MemoryModuleType.field_18438);
               мир.getPointOfInterestStorage().releaseTicket(this.кровать);
            });
            this.гонит = -1;
            this.неГлядеть(who);
            McFriend.LOGGER.info("Боря: прогнал жителя из {} кровати {}", this.чужая ? "чужой" : "своей", this.кровать.toShortString());
         }
      } else {
         this.гонит = -1;
         this.неГлядеть(who);
      }
   }

   private void ждать(BoryaEntity who) {
      boolean уже = this.кровать.equals(who.ждётНочиУ());
      who.ждётНочиУ(this.кровать);
      this.неГлядеть(who);
      this.кончил = true;
      McFriend.LOGGER.info("Боря: устал — жду ночи у кровати {}, брожу рядом", this.кровать.toShortString());
      if (!уже) {
         Remark.сказать(who, Lines.ЖДУ_НОЧИ, (Object)null);
      }

   }

   public static boolean разбудить(BoryaEntity who, PlayerEntity ты) {
      if (who.isSleeping()) {
         Task var3 = who.tasks().current();
         if (var3 instanceof Sleep) {
            Sleep сон = (Sleep)var3;
            double var5 = who.meters().value("энергия");
            who.разбудили(who.getWorld().getTime(), var5 >= (double)9.0F, var5 < (double)3.0F);
            who.wakeUp();
            сон.встал(who, "разбудил ты — колесом");
            who.ворчать(Lines.РАЗБУДИЛ, Set.of(Lines.меткаЭнергии(var5)), ты);
            return true;
         }
      }

      return false;
   }

   static boolean тыУшёл(ServerWorld мир, BoryaEntity who) {
      ServerPlayerEntity ближний = null;
      double ближе = Double.MAX_VALUE;

      for(ServerPlayerEntity игрок : мир.getPlayers()) {
         double даль = игрок.squaredDistanceTo(who);
         if (!игрок.isSpectator() && даль < ближе) {
            ближе = даль;
            ближний = игрок;
         }
      }

      return ближний != null && !ближний.isSleeping() && ближе > (double)36.0F;
   }

   private void сказатьВставая(BoryaEntity who, ServerWorld мир) {
      long сейчас = мир.getTime();
      if (Lines.знаем(Lines.ВСТАЛ_ЗА_ТОБОЙ) && who.said().можно(Lines.ВСТАЛ_ЗА_ТОБОЙ, сейчас)) {
         Lines.Фраза фраза = Lines.про(Lines.ВСТАЛ_ЗА_ТОБОЙ, who, who.met(), who.getRandom());
         if (!фраза.пусто()) {
            who.said().сказал(Lines.ВСТАЛ_ЗА_ТОБОЙ, сейчас);
            who.met().встретил(Lines.ВСТАЛ_ЗА_ТОБОЙ);
            who.bubble().сказатьСЛицом(фраза, this);
         }

      }
   }

   private void сказатьЖителю(BoryaEntity who, ServerWorld мир) {
      long сейчас = мир.getTime();
      Identifier вид = this.чужая ? Lines.ЖИТЕЛЬ_В_ЧУЖОЙ : Lines.ЖИТЕЛЬ_В_КРОВАТИ;
      if (Lines.знаем(вид) && who.said().можно(вид, сейчас)) {
         Lines.Фраза фраза = Lines.про(вид, who, who.met(), who.getRandom());
         if (!фраза.пусто()) {
            who.said().сказал(вид, сейчас);
            who.met().встретил(вид);
            who.bubble().сказатьСЛицом(фраза, this);
            return;
         }
      }

      Sounds.голосом(who, "ворчит");
   }

   public static boolean уступить(BoryaEntity who, BlockPos кровать, PlayerEntity ты) {
      if (who.isSleeping() && кровать.equals(who.getSleepingPosition().orElse((Object)null))) {
         Task var4 = who.tasks().current();
         if (var4 instanceof Sleep) {
            Sleep сон = (Sleep)var4;
            if (сон.лёг) {
               сон.уступает = true;
               сон.уступаетКому = ты;
               return true;
            }
         }
      }

      return false;
   }

   private void уступить(BoryaEntity who, ServerWorld мир) {
      this.уступает = false;
      this.желает = false;
      BlockPos была = this.кровать;
      who.wakeUp();
      who.bubble().спит(false);
      this.лёг = false;
      this.лёгВ = -1L;
      String чья = была.equals(who.кровать().где()) ? "своя" : (BoryaBed.кроватиИгроков(мир).contains(была) ? "твоя" : "ничья");
      PlayerEntity ты = this.уступаетКому;
      this.уступаетКому = null;
      boolean сказал = ты != null ? who.ворчать(Lines.УСТУПИЛ, Set.of(чья), ты) : Remark.сказать(who, Lines.УСТУПИЛ, this, Set.of(чья));
      if (!сказал) {
         Sounds.голосом(who, "ворчит");
      }

      long сейчас = мир.getTime();
      who.кровать().уступил(была, сейчас + 200L);
      this.уступилДо = сейчас + (long)(сказал ? 160 : 20);
      this.уступилСказал = сказал;
      this.уступилКому = ты;
      this.уступил = была;
      if (ты != null) {
         this.глядеть(who, (Entity)ты);
      }

   }

   private void уступилИдти(BoryaEntity who, ServerWorld мир) {
      long сейчас = мир.getTime();
      if (сейчас >= this.уступилДо || this.уступилСказал && who.ворчитНа() == null) {
         BlockPos была = this.уступил;
         this.уступилДо = -1L;
         this.уступилКому = null;
         this.уступил = null;
         this.неГлядеть(who);
         BlockPos другая = (BlockPos)мир.getPointOfInterestStorage().getNearestPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (где) -> !где.equals(была) && свободна(мир, где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас) && !this.плохие(мир).contains(где), была, 48, OccupationStatus.field_18487).orElse((Object)null);
         McFriend.LOGGER.info("Боря: ты хочешь в кровать {}, где я сплю, — уступаю, {}", была.toShortString(), другая == null ? "другой нет, стою" : "иду в " + другая.toShortString());
         if (другая != null && who.sendTo(другая)) {
            this.кровать = другая;
            this.чужая = !другая.equals(who.кровать().где());
            this.шёл = 0;
            this.trip = who.trip();
            if (this.чужая) {
               who.кровать().замена(мир, другая);
            }

         } else {
            this.кончил = true;
         }
      } else {
         if (this.уступилКому != null && this.уступилКому.isAlive()) {
            this.глядеть(who, (Entity)this.уступилКому);
         }

      }
   }

   private void встал(BoryaEntity who, String почему) {
      who.bubble().спит(false);
      this.лёг = false;
      this.кончил = true;
      McFriend.LOGGER.info("Боря: проснулся — {}", почему);
   }

   private void глядеть(BoryaEntity who, Vec3d куда) {
      Gaze.глазами(who, куда);
      this.взгляд = who.eyes().точка();
   }

   private void глядеть(BoryaEntity who, Entity кто) {
      Gaze.глазами(who, кто);
      this.взгляд = кто;
   }

   private void неГлядеть(BoryaEntity who) {
      Gaze.отпустить(who, this.взгляд);
      this.взгляд = null;
   }

   private void неПройти(BoryaEntity who, String почему) {
      Remark.сказать(who, Lines.КРОВАТЬ_НЕ_ПРОЙТИ, (Object)null);
      this.неДошёл(who, почему);
   }

   private void ужеНеМоя(BoryaEntity who) {
      this.кончил = true;
      if (who.кровать().где() != null) {
         Remark.сказать(who, Lines.КРОВАТЬ_УЖЕ_НЕ_МОЯ, (Object)null);
      }

      McFriend.LOGGER.info("Боря: у самой кровати {} — уже не моя", this.кровать.toShortString());
   }

   private void неДошёл(BoryaEntity who, String почему) {
      this.неГлядеть(who);
      this.кончил = true;
      this.плохие.add(this.кровать);
      World var4 = who.getWorld();
      if (var4 instanceof ServerWorld мир) {
         if (this.кровать.equals(who.кровать().где())) {
            who.кровать().недоступна(this.кровать, мир);
         }
      }

      McFriend.LOGGER.info("Боря: до кровати {} не дошёл — {}", this.кровать.toShortString(), почему);
   }

   public void end(BoryaEntity who) {
      if (who.isSleeping()) {
         who.wakeUp();
      }

      who.bubble().спит(false);
      who.bubble().оборвать(ИДУ_СПАТЬ_ЧЬЯ);
      if (this.лёг && who.hurtTime > 0) {
         label29: {
            long сейчас = who.getWorld().getTime();
            LivingEntity var5 = who.getAttacker();
            if (var5 instanceof PlayerEntity) {
               PlayerEntity ты = (PlayerEntity)var5;
               if (who.ударВоСне(сейчас) >= 3) {
                  who.ударыВоСнеЗабыть();
                  who.обиделсяДо(сейчас + 1200L);
                  who.ворчать(Lines.ДАЛ_СДАЧИ, Set.of(), ты);
                  who.датьСдачи(ты);
                  break label29;
               }
            }

            Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, (Object)null, Set.of(случайСна(who, this.лёгСТобой)));
         }
      }

      if (this.идёт(who)) {
         who.stop();
      }

      this.навес.бросить();
      this.ищет = false;
      if (this.ломал >= 0 && this.кровать != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            this.трещиныПрочь(who, мир);
         }
      }

      this.ломал = -1;
      this.ворчал = -1;
      this.гонит = -1;
      this.желает = false;
      this.уступает = false;
      this.уступаетКому = null;
      this.уступилДо = -1L;
      this.уступилКому = null;
      this.уступил = null;
      this.лёгВ = -1L;
      this.чужая = false;
      this.неГлядеть(who);
      who.безЛопаты(false);
      who.вплавь(false);
      this.лёг = false;
      this.trip = -1;
      this.кровать = null;
   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   private boolean идёт(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }

   private boolean ворчитСтоя(BoryaEntity who) {
      PlayerEntity ты = who.ворчитНа();
      if (ты != null && who.bubble().чья() == who.ворчание()) {
         if (this.ворчалСтоя == null) {
            this.ворчалСтоя = ты;
            if (this.идёт(who)) {
               who.stop();
            }
         }

         Gaze.глазами(who, (Entity)ты);
         return true;
      } else if (this.ворчалСтоя == null) {
         return false;
      } else {
         Gaze.отпустить(who, this.ворчалСтоя);
         this.ворчалСтоя = null;
         if (!this.идёт(who) && !рядом(who, this.кровать)) {
            if (!who.sendTo(this.кровать)) {
               this.неПройти(who, "договорил — а ноги не взяли цель");
               return true;
            }

            this.trip = who.trip();
         }

         return false;
      }
   }

   private Set<BlockPos> плохие(ServerWorld мир) {
      long ночьСейчас = мир.getTimeOfDay() / 24000L;
      if (ночьСейчас != this.ночьПлохих) {
         this.плохие.clear();
         this.ночьПлохих = ночьСейчас;
      }

      return this.плохие;
   }

   BlockPos любаяРядом(ServerWorld мир, BoryaEntity who) {
      Set<BlockPos> игроков = BoryaBed.кроватиИгроков(мир);
      Set<BlockPos> не = this.плохие(мир);
      return (BlockPos)мир.getPointOfInterestStorage().getNearestPosition((тип) -> тип.matchesKey(PointOfInterestTypes.field_39291), (где) -> !игроков.contains(где) && !не.contains(где) && свободна(мир, где), who.getBlockPos(), 48, OccupationStatus.field_18487).orElse((Object)null);
   }

   static boolean занятаИгроком(ServerWorld мир, BlockPos где) {
      return занявший(мир, где) instanceof ServerPlayerEntity;
   }

   static boolean свободна(ServerWorld мир, BlockPos где) {
      BlockState s = мир.getBlockState(где);
      return s.getBlock() instanceof BedBlock && s.get(BedBlock.PART) == BedPart.field_12560 && !(Boolean)s.get(BedBlock.OCCUPIED);
   }

   static boolean рядом(BoryaEntity who, BlockPos кровать) {
      if (близко(who, кровать)) {
         return true;
      } else {
         BlockState s = who.getWorld().getBlockState(кровать);
         return s.getBlock() instanceof BedBlock && s.contains(BedBlock.FACING) ? близко(who, кровать.method_10093(((Direction)s.get(BedBlock.FACING)).getOpposite())) : false;
      }
   }

   private static boolean близко(BoryaEntity who, BlockPos клетка) {
      Vec3d к = Vec3d.ofBottomCenter(клетка);
      double dx = who.getX() - к.x;
      double dz = who.getZ() - к.z;
      return Math.sqrt(dx * dx + dz * dz) <= (double)2.0F && Math.abs(who.getY() - к.y) <= (double)1.5F;
   }

   private static boolean мирГроза(BoryaEntity who) {
      World var2 = who.getWorld();
      boolean var10000;
      if (var2 instanceof ServerWorld мир) {
         if (мир.isThundering() && !ночь(мир)) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   private static boolean тыЛёгРядом(BoryaEntity who) {
      World var2 = who.getWorld();
      boolean var10000;
      if (var2 instanceof ServerWorld мир) {
         if (тыЛёг(мир, who)) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   static boolean ночь(ServerWorld мир) {
      long t = мир.getTimeOfDay() % 24000L;
      return t >= 12542L && t < 23460L;
   }
}
