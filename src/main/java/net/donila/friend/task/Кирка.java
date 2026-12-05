package net.donila.friend.task;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

public final class Кирка {
   public static final long ВМЕСТЕ_НАДО = 12000L;
   public static final long ВМЕСТЕ_САМ = 36000L;
   public static final double ВМЕСТЕ_БЛИЖЕ = (double)20.0F;
   public static final int РУД_НАДО = 2;
   static final long ПОМНИТ_ПОКАЗ = 24000L;
   static final int ПОКАЗАННЫХ = 32;
   static final String ЖЕЛЕЗНАЯ = "к3";
   private final List<Показанная> показал = new ArrayList();
   boolean окноЖдёт;
   private final Map<Item, Integer> своя = new LinkedHashMap();
   BlockPos самОт;
   static final double ПОВОДОК = (double)16.0F;
   static final int ЖИЛА_ТИКОВ = 600;
   static final double ОТ_ТЕБЯ = (double)24.0F;
   static final long ТЫ_ВСКРЫЛ_ЖДЁТ = 100L;
   static final long БРОСИЛ_НЕ_ТРОГАЕТ = 3600L;
   static final long НЕ_ДОСТАТЬ = 1200L;
   static final int ЛАВА_ВОКРУГ = 2;
   static final int ЛАВА_ПОД = 4;
   long грустьДо = -1L;
   Жила жила;
   final Set<BlockPos> полВыбит = new LinkedHashSet();
   final Set<BlockPos> местаУЛавы = new HashSet();
   boolean трещалаСказал;
   private final Map<BlockPos, Long> неТрогать = new HashMap();
   final Set<BlockPos> мои = new HashSet();
   final Set<Long> плохиеМеста = new HashSet();
   private final List<ТыСломал> тыСломал = new ArrayList();
   private int искалВ = -1073741824;
   private BlockPos нашёл;
   public static boolean навыкНаСтенде;
   private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
   boolean другойКиркой;
   private static final double[] ТОЧКИ_ГРАНИ = new double[]{(double)0.0F, -0.35, 0.35};
   static final double БЛИЗКО = (double)2.5F;
   static final double РУКА_СТРОЯ = 3.7;
   private String самЛог;
   private int самЛогВ = -1073741824;
   private final Map<BlockPos, int[]> запретОт = new HashMap();
   private final Map<BlockPos, Integer> отложены = new HashMap();
   Item показано;
   private boolean послеЗагрузки = true;
   long рудуТебеВ = -1L;
   UUID рудуТебеКому;
   static final long ПРОСИТ_ЧЕРЕЗ = 1200L;
   long сломаласьВ = -1L;
   boolean просилЗаСпуск;
   private boolean былаХозяйкина;
   static final int КРОВАТЬ_РЯДОМ = 8;
   static final long КРОВАТЬ_СВЕЖАЯ = 2400L;
   static final double ТЫ_ТУТ = (double)8.0F;
   BlockPos кроватьПослеСна;
   boolean тыБылТут;
   long проснулсяВ = -1L;
   boolean несётКровать;
   public BlockPos поблагодарилЗа;
   private boolean сказалНетВторой;

   static PlayerEntity ты(ServerWorld мир, BoryaEntity who, double ближе) {
      return мир.getClosestPlayer(who.getX(), who.getY(), who.getZ(), ближе, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   static boolean вместе(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
      return ты != null && (double)who.distanceTo(ты) <= (double)20.0F && Where.вШахте(мир, who.getBlockPos()) && Where.вШахте(мир, ты.getBlockPos());
   }

   public static boolean умеет() {
      return MineProgress.взят("к1");
   }

   public static boolean пораУчиться() {
      if (!умеет() && OpenSkills.шахта()) {
         long вместе = MineProgress.вместеВШахте();
         return вместе >= 36000L || вместе >= 12000L && MineProgress.рудыУчёбы().size() >= 2;
      } else {
         return false;
      }
   }

   public void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (who.age % 20 == 0) {
            if (OpenSkills.шахта() && !умеет()) {
               PlayerEntity ты = ты(мир, who, (double)20.0F);
               if (вместе(мир, who, ты)) {
                  boolean было = пораУчиться();
                  long стало = MineProgress.плюсВместе(20L);
                  if (стало % 1200L < 20L) {
                     McFriend.LOGGER.info("Боря: учёба кирке — вместе в шахте {} мин, руд {} {}", new Object[]{стало / 1200L, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы()});
                  }

                  if (!было && пораУчиться()) {
                     McFriend.LOGGER.info("Боря: учёба кирке — пора: вместе {} мин, руды {}", стало / 1200L, MineProgress.рудыУчёбы());
                  }
               }
            }

            this.показал.removeIf((п) -> мир.getTime() - п.когда() > 24000L);
            if (!this.мои.isEmpty() && !who.шахта().заперта()) {
               this.мои.clear();
            }

            this.проситьКирку(мир, who);
            this.нетВторой(мир, who);
            if (this.послеЗагрузки) {
               this.послеЗагрузки = false;
               if (показная(who.getOffHandStack()) && !(who.tasks().current() instanceof Добывает)) {
                  this.показано = who.getOffHandStack().getItem();
                  убратьПоказ(who);
               }
            }

            if (this.окноЖдёт && ПодЗемлёй.свободен(who) && !who.bubble().говорит()) {
               PlayerEntity ты = ты(мир, who, (double)64.0F);
               if (ты != null) {
                  this.окноЖдёт = false;
                  УчитсяКопать.послатьОкно(ты);
               }
            }

            return;
         }
      }

   }

   public void показал(BoryaEntity who, BlockPos где, ПодЗемлёй.Руда какая) {
      if (где != null && какая != null && !умеет()) {
         this.показал.add(new Показанная(где.toImmutable(), какая, who.getWorld().getTime()));

         while(this.показал.size() > 32) {
            this.показал.remove(0);
         }

      }
   }

   public static void подключить() {
      PlayerBlockBreakEvents.AFTER.register((PlayerBlockBreakEvents.After)(мир, ты, где, что, блок) -> {
         if (мир instanceof ServerWorld сервер) {
            if (!ты.isSpectator()) {
               boolean руда = рудаЛюбая(что);

               for(BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand((double)24.0F))) {
                  боря.кирка().тыСломалБлок(сервер, где);
                  if (руда) {
                     боря.кирка().тыДобыл(сервер, боря, ты, где, что);
                  }
               }

               return;
            }
         }

      });
   }

   static boolean рудаЛюбая(BlockState s) {
      return s.isIn(BlockTags.field_29193) || s.isIn(BlockTags.field_28988) || s.isIn(BlockTags.field_29195) || s.isIn(BlockTags.field_23062) || s.isIn(BlockTags.field_28990) || s.isIn(BlockTags.field_28991) || s.isIn(BlockTags.field_28989) || s.isIn(BlockTags.field_29194);
   }

   void тыДобыл(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos где, BlockState что) {
      if (OpenSkills.шахта() && вместе(мир, who, ты)) {
         if (!MineProgress.взят("к3")) {
            int уровень = MineProgress.добавитьОпыт(1);
            McFriend.LOGGER.info("Боря: шахта — ты добыл руду при мне, +1 опыта ({} из {}{})", new Object[]{MineProgress.опыт(), MineProgress.нужноОпыта(), уровень > 0 ? ", уровень " + уровень : ""});
         }

         ПодЗемлёй.Руда какая = ПодЗемлёй.руда(что);
         if (какая != null && !умеет()) {
            for(Показанная п : this.показал) {
               if (п.какая() == какая && близко(п.где(), где)) {
                  if (MineProgress.плюсРуда(какая.метка)) {
                     McFriend.LOGGER.info("Боря: учёба кирке — ты добыл руду, что я показал: {} (всего {} {})", new Object[]{какая.метка, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы()});
                  }

                  return;
               }
            }

         }
      }
   }

   private static boolean близко(BlockPos показанный, BlockPos где) {
      return показанный.getSquaredDistance(где) <= (double)64.0F;
   }

   public void добыл(Item что, int сколько) {
      if (сколько > 0) {
         this.своя.merge(что, сколько, Integer::sum);
      }

   }

   public int своя(BoryaEntity who, Item что) {
      Integer n = (Integer)this.своя.get(что);
      return n == null ? 0 : Math.min(n, сколькоУНего(who, что));
   }

   public Map<Item, Integer> своя(BoryaEntity who) {
      Map<Item, Integer> есть = new LinkedHashMap();

      for(Item что : this.своя.keySet()) {
         int n = this.своя(who, что);
         if (n > 0) {
            есть.put(что, n);
         }
      }

      return есть;
   }

   public void отдал(Item что, int сколько) {
      Integer n = (Integer)this.своя.get(что);
      if (n != null) {
         if (n - сколько <= 0) {
            this.своя.remove(что);
         } else {
            this.своя.put(что, n - сколько);
         }

      }
   }

   static int сколькоУНего(BoryaEntity who, Item что) {
      int n = 0;
      if (who.getMainHandStack().isOf(что)) {
         n += who.getMainHandStack().getCount();
      }

      for(int i = 0; i < who.bag().size(); ++i) {
         if (who.bag().getStack(i).isOf(что)) {
            n += who.bag().getStack(i).getCount();
         }
      }

      return n;
   }

   boolean сам() {
      return this.самОт != null;
   }

   boolean мояЖила(BlockPos где) {
      return this.мои.stream().anyMatch((м) -> м.getSquaredDistance(где) <= (double)9.0F);
   }

   public static int ступеньКирки() {
      if (!какВИгре()) {
         return 5;
      } else if (MineProgress.взят("к5")) {
         return 5;
      } else if (MineProgress.взят("к4")) {
         return 4;
      } else if (MineProgress.взят("к3")) {
         return 3;
      } else if (MineProgress.взят("к2")) {
         return 2;
      } else {
         return умеет() ? 1 : 0;
      }
   }

   public static boolean какВИгре() {
      return !СТЕНД || навыкНаСтенде;
   }

   public static boolean хозяйкинаВДеле(BoryaEntity who) {
      return какВИгре() && умеет() && естьХозяйкина(who) && !who.кирка().другойКиркой;
   }

   static boolean хозяйкинаНеБерёт(BoryaEntity who, BlockState s) {
      return какВИгре() && умеет() && естьХозяйкина(who) && !КиркаХозяйки.новая().isSuitableFor(s);
   }

   static ItemStack эталон() {
      if (MineProgress.взят("к5")) {
         return new ItemStack(Items.field_22024);
      } else if (MineProgress.взят("к4")) {
         return new ItemStack(Items.field_8377);
      } else if (MineProgress.взят("к3")) {
         return new ItemStack(Items.field_8403);
      } else if (MineProgress.взят("к2")) {
         return new ItemStack(Items.field_8387);
      } else {
         return умеет() ? new ItemStack(Items.field_8647) : ItemStack.EMPTY;
      }
   }

   static boolean поНавыку(BlockState s) {
      ItemStack э = эталон();
      return !э.isEmpty() && ПодЗемлёй.руда(s) != null && э.isSuitableFor(s);
   }

   static boolean естьЧем(BoryaEntity who, BlockState s) {
      if (годна(who.getMainHandStack(), s)) {
         return true;
      } else {
         for(int i = 0; i < who.bag().size(); ++i) {
            if (годна(who.bag().getStack(i), s)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean годна(ItemStack к, BlockState s) {
      return к.getItem() instanceof PickaxeItem && !КиркаХозяйки.спрятана(к) && МешокБори.поСилам(к) && к.isSuitableFor(s);
   }

   static String какаяНужна(BlockState s) {
      if ((new ItemStack(Items.field_8647)).isSuitableFor(s)) {
         return "деревянная кирка";
      } else if ((new ItemStack(Items.field_8387)).isSuitableFor(s)) {
         return "каменная кирка";
      } else {
         return (new ItemStack(Items.field_8403)).isSuitableFor(s) ? "железная кирка" : "алмазная кирка";
      }
   }

   static String какойУмеет() {
      if (MineProgress.взят("к5")) {
         return "незеритовая кирка";
      } else if (MineProgress.взят("к4")) {
         return "алмазная кирка";
      } else if (MineProgress.взят("к3")) {
         return "железная кирка";
      } else {
         return MineProgress.взят("к2") ? "каменная кирка" : "деревянная кирка";
      }
   }

   static boolean былаБы(BoryaEntity who, BlockState s) {
      return умеет() && поНавыку(s) && !естьЧем(who, s);
   }

   static Решение вместоПоказа(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos б) {
      BlockState s = мир.getBlockState(б);
      return поНавыку(s) && естьЧем(who, s) && !Tiredness.устал(who) && ты != null && !(Vec3d.ofCenter(б).distanceTo(ты.getPos()) > (double)24.0F) ? решитьЖилу(мир, who, б) : null;
   }

   static Решение решитьЖилу(ServerWorld мир, BoryaEntity who, BlockPos б) {
      ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
      if (какая == null) {
         return Кирка.Решение.МОЛЧА;
      } else {
         Set<BlockPos> жила = ПодЗемлёй.жила(мир, б, какая);
         Boolean лава = null;

         for(BlockPos к : жила) {
            Boolean л = лаваУ(мир, who, к);
            if (л != null) {
               лава = л || лава != null && лава;
               if (лава) {
                  break;
               }
            }
         }

         if (лава != null) {
            return лава ? Кирка.Решение.ЛАВА_У : Кирка.Решение.ЛАВА_ЗА;
         } else {
            for(BlockPos к : жила) {
               if (водаУ(мир, к)) {
                  return Кирка.Решение.МОЛЧА;
               }
            }

            return Кирка.Решение.ДОБУДЕТ;
         }
      }
   }

   static Boolean лаваУ(ServerWorld мир, BoryaEntity who, BlockPos руда) {
      Boolean видна = null;
      Vec3d глаза = who.getEyePos();
      int лучей = 0;

      for(BlockPos к : опасныеКлетки(мир, руда)) {
         if (лава(мир, к)) {
            if (видна == null) {
               видна = false;
            }

            if (!видна && лучей++ < 24) {
               double верх = (double)мир.getFluidState(к).getHeight(мир, к);
               видна = виднаТочка(мир, who, глаза, new Vec3d((double)к.getX() + (double)0.5F, (double)к.getY() + Math.max(0.05, верх - 0.05), (double)к.getZ() + (double)0.5F)) || виднаТочка(мир, who, глаза, Vec3d.ofCenter(к));
            }
         }
      }

      return видна;
   }

   static List<BlockPos> опасныеКлетки(ServerWorld мир, BlockPos руда) {
      List<BlockPos> клетки = new ArrayList();

      for(Direction d : Direction.values()) {
         клетки.add(руда.method_10093(d));
      }

      клетки.add(руда.method_10087(2));
      return клетки;
   }

   static boolean лава(ServerWorld мир, BlockPos к) {
      return мир.getFluidState(к).isIn(FluidTags.field_15518);
   }

   static boolean лаваПод(ServerWorld мир, BlockPos руда) {
      return лава(мир, руда.method_10074()) || лава(мир, руда.method_10087(2));
   }

   static boolean жилаНадЛавой(ServerWorld мир, BlockPos б) {
      ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
      if (какая == null) {
         return false;
      } else {
         for(BlockPos к : ПодЗемлёй.жила(мир, б, какая)) {
            if (лаваПод(мир, к)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean виднаТочка(ServerWorld мир, BoryaEntity who, Vec3d глаза, Vec3d точка) {
      BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, ShapeType.field_17558, FluidHandling.field_1347, who));
      return луч.getType() != Type.field_1333 && мир.getFluidState(луч.getBlockPos()).isIn(FluidTags.field_15518);
   }

   static boolean водаУ(ServerWorld мир, BlockPos руда) {
      for(Direction d : Direction.values()) {
         if (мир.getFluidState(руда.method_10093(d)).isIn(FluidTags.field_15517)) {
            return true;
         }
      }

      return false;
   }

   static boolean сыплетсяСверху(ServerWorld мир, BlockPos руда) {
      return мир.getBlockState(руда.up()).getBlock() instanceof FallingBlock;
   }

   static boolean рудаЛи(ServerWorld мир, BlockPos б, ПодЗемлёй.Руда какая) {
      return ПодЗемлёй.руда(мир.getBlockState(б)) == какая;
   }

   static boolean открыт(ServerWorld мир, BlockPos б) {
      for(Direction d : Direction.values()) {
         BlockPos перед = б.method_10093(d);
         if (мир.getBlockState(перед).getCollisionShape(мир, перед).isEmpty() && мир.getFluidState(перед).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   static boolean можноПодСобой(ServerWorld мир, BlockPos руда) {
      BlockPos под = руда.method_10074();
      return Block.isShapeFullCube(мир.getBlockState(под).getCollisionShape(мир, под)) && мир.getFluidState(под).isEmpty() && !лаваПод(мир, руда);
   }

   static boolean подТобой(PlayerEntity ты, BlockPos б) {
      if (ты == null) {
         return false;
      } else {
         Box тело = ты.getBoundingBox();
         Box под = new Box(тело.minX, тело.minY - 0.6, тело.minZ, тело.maxX, тело.minY, тело.maxZ);
         return под.intersects(new Box(б));
      }
   }

   static boolean дотянется(ServerWorld мир, BoryaEntity who, Vec3d глаза, BlockPos б) {
      return дотянется(мир, who, глаза, б, (double)4.5F);
   }

   static boolean дотянется(ServerWorld мир, BoryaEntity who, Vec3d глаза, BlockPos б, double рука) {
      if ((new Box(б)).squaredMagnitude(глаза) > рука * рука) {
         return false;
      } else {
         for(Direction d : Direction.values()) {
            BlockPos перед = б.method_10093(d);
            if (мир.getBlockState(перед).getCollisionShape(мир, перед).isEmpty()) {
               Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
               Vec3d у = d.getAxis() == Axis.field_11052 ? new Vec3d((double)1.0F, (double)0.0F, (double)0.0F) : new Vec3d((double)0.0F, (double)1.0F, (double)0.0F);
               Vec3d в = d.getAxis() == Axis.field_11051 ? new Vec3d((double)1.0F, (double)0.0F, (double)0.0F) : new Vec3d((double)0.0F, (double)0.0F, (double)1.0F);

               for(double а : ТОЧКИ_ГРАНИ) {
                  for(double бб : ТОЧКИ_ГРАНИ) {
                     Vec3d точка = Vec3d.ofCenter(б).add(нормаль.multiply(0.45)).add(у.multiply(а)).add(в.multiply(бб));
                     if (!(глаза.subtract(точка).dotProduct(нормаль) <= (double)0.0F)) {
                        BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, ShapeType.field_17558, FluidHandling.field_1348, who));
                        if (луч.getType() == Type.field_1333 || луч.getBlockPos().equals(б)) {
                           return true;
                        }
                     }
                  }
               }
            }
         }

         return false;
      }
   }

   static BlockPos гдеСтоит(ServerWorld мир, BoryaEntity who) {
      BlockPos я = who.getBlockPos();
      if (who.isOnGround() && !Terrain.standable(мир, я, (double)who.getHeight())) {
         Box коробка = who.getBoundingBox();
         BlockPos лучшая = null;
         double ближе = Double.MAX_VALUE;

         for(int x = MathHelper.floor(коробка.minX + 0.001); x <= MathHelper.floor(коробка.maxX - 0.001); ++x) {
            for(int z = MathHelper.floor(коробка.minZ + 0.001); z <= MathHelper.floor(коробка.maxZ - 0.001); ++z) {
               BlockPos клетка = new BlockPos(x, я.getY(), z);
               if (Terrain.standable(мир, клетка, (double)who.getHeight())) {
                  double даль = who.squaredDistanceTo((double)x + (double)0.5F, who.getY(), (double)z + (double)0.5F);
                  if (даль < ближе) {
                     ближе = даль;
                     лучшая = клетка;
                  }
               }
            }
         }

         return лучшая != null ? лучшая : я;
      } else {
         return я;
      }
   }

   static Vec3d глазаВ(BoryaEntity who, BlockPos ноги) {
      return Vec3d.ofBottomCenter(ноги).add((double)0.0F, (double)who.getStandingEyeHeight(), (double)0.0F);
   }

   static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos б) {
      Heat жар = Heat.of(мир);
      boolean[] уЛавы = new boolean[1];
      BlockPos близко = гдеВстать(мир, who, б, (double)2.5F, жар, уЛавы);
      return близко == null && !уЛавы[0] ? гдеВстать(мир, who, б, 4.2, жар, уЛавы) : близко;
   }

   static boolean местоУЛавы(ServerWorld мир, BoryaEntity who, BlockPos б) {
      Heat жар = Heat.of(мир);
      boolean[] уЛавы = new boolean[1];
      if (гдеВстать(мир, who, б, (double)2.5F, жар, уЛавы) != null) {
         return false;
      } else if (уЛавы[0]) {
         return true;
      } else if (гдеВстать(мир, who, б, 4.2, жар, уЛавы) != null) {
         return false;
      } else if (уЛавы[0]) {
         return true;
      } else {
         boolean[] точкаУЛавы = new boolean[1];
         return гдеСтроить(мир, who, б, who.кирка().плохиеМеста, жар, точкаУЛавы) == null && точкаУЛавы[0];
      }
   }

   void уЛавы(ServerWorld мир, BlockPos б) {
      if (this.местаУЛавы.size() > 256) {
         this.местаУЛавы.clear();
      }

      this.местаУЛавы.add(б.toImmutable());
      this.недостать(мир, б);
   }

   static boolean близко(BoryaEntity who, BlockPos место, BlockPos б) {
      return (new Box(б)).squaredMagnitude(глазаВ(who, место)) <= 6.250001;
   }

   private static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos б, double дальше, Heat жар, boolean[] уЛавы) {
      boolean сыплется = сыплетсяСверху(мир, б);
      Set<Long> плохие = who.кирка().плохиеМеста;
      BlockPos лучшая = null;
      double лучше = Double.MAX_VALUE;
      double рука = дальше * дальше;

      for(BlockPos к : BlockPos.iterate(б.method_10069(-4, -6, -4), б.method_10069(4, 1, 4))) {
         if (!к.equals(б) && !к.method_10074().equals(б) && !плохие.contains(к.asLong()) && !лава(мир, к.method_10074()) && !лава(мир, к.method_10087(2)) && (!сыплется || к.getX() != б.getX() || к.getZ() != б.getZ() || к.getY() >= б.getY())) {
            Vec3d глаза = глазаВ(who, к);
            if (!((new Box(б)).squaredMagnitude(глаза) > рука)) {
               double оценка = к.getSquaredDistance(who.getBlockPos()) + (double)0.5F * Vec3d.ofCenter(б).squaredDistanceTo(глаза);
               boolean горячо = жар.body(к) < 3;
               if (горячо) {
                  if (уЛавы[0]) {
                     continue;
                  }
               } else if (оценка >= лучше) {
                  continue;
               }

               if (Terrain.standable(мир, к, (double)who.getHeight()) && дотянется(мир, who, глаза, б)) {
                  if (горячо) {
                     уЛавы[0] = true;
                  } else {
                     лучшая = к.toImmutable();
                     лучше = оценка;
                  }
               }
            }
         }
      }

      return лучшая;
   }

   static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б) {
      return гдеСтроить(мир, who, б, who.кирка().плохиеМеста);
   }

   private static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б, Set<Long> плохие) {
      return гдеСтроить(мир, who, б, плохие, Heat.of(мир), new boolean[1]);
   }

   private static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б, Set<Long> плохие, Heat жар, boolean[] уЛавы) {
      if (!who.естьЧемСтроить()) {
         return null;
      } else {
         boolean сыплется = сыплетсяСверху(мир, б);
         int рост = MathHelper.ceil(who.getHeight());
         double рука = 13.690000000000001;
         List<BlockPos> годные = new ArrayList();
         List<BlockPos> горячие = new ArrayList();

         for(BlockPos к : BlockPos.iterate(б.method_10069(-4, -6, -4), б.method_10069(4, 2, 4))) {
            if (!к.equals(б) && !к.method_10074().equals(б) && !плохие.contains(к.asLong()) && (к.getX() != б.getX() || к.getZ() != б.getZ() || к.getY() <= б.getY()) && (!сыплется || к.getX() != б.getX() || к.getZ() != б.getZ() || к.getY() >= б.getY()) && !((new Box(б)).squaredMagnitude(глазаВ(who, к)) > рука) && !лава(мир, к.method_10074()) && !лава(мир, к.method_10087(2))) {
               boolean пусто = true;

               for(int y = 0; y < рост && пусто; ++y) {
                  BlockPos клетка = к.up(y);
                  пусто = мир.getBlockState(клетка).getCollisionShape(мир, клетка).isEmpty() && мир.getFluidState(клетка).isEmpty();
               }

               if (пусто && !Terrain.standable(мир, к, (double)who.getHeight())) {
                  (жар.body(к) < 3 ? горячие : годные).add(к.toImmutable());
               }
            }
         }

         BlockPos я = who.getBlockPos();
         годные.sort(Comparator.comparingDouble((кx) -> кx.getSquaredDistance(я) + (double)0.5F * Vec3d.ofCenter(б).squaredDistanceTo(глазаВ(who, кx))));

         for(BlockPos к : годные) {
            if (дотянется(мир, who, глазаВ(who, к), б, 3.7)) {
               return к;
            }
         }

         for(BlockPos к : горячие) {
            if (дотянется(мир, who, глазаВ(who, к), б, 3.7)) {
               уЛавы[0] = true;
               break;
            }
         }

         return null;
      }
   }

   BlockPos найти(ServerWorld мир, BoryaEntity who) {
      if (who.age - this.искалВ < 20 && who.age >= this.искалВ) {
         return this.нашёл;
      } else {
         this.искалВ = who.age;
         this.нашёл = this.искать(мир, who);
         return this.нашёл;
      }
   }

   private BlockPos искать(ServerWorld мир, BoryaEntity who) {
      boolean сам = this.сам();
      if (умеет() && !Tiredness.устал(who) && (сам || Теснота.подЗемлёй(мир, who.getBlockPos())) && !(who.getHealth() <= who.getMaxHealth() / 2.0F)) {
         PlayerEntity ты = ты(мир, who, (double)40.0F);
         if (ты == null && !сам) {
            return null;
         } else {
            long сейчас = мир.getTime();
            this.неТрогать.values().removeIf((до) -> до <= сейчас);
            this.снятьЗапретыПоМесту();
            this.тыСломал.removeIf((т) -> сейчас - т.когда() > 100L);
            Vec3d глаза = who.getEyePos();
            BlockPos центр = BlockPos.ofFloored(глаза);
            int r = 16;
            List<BlockPos> годные = new ArrayList();
            BlockPos.Mutable к = new BlockPos.Mutable();

            for(int dx = -r; dx <= r; ++dx) {
               for(int dy = -r; dy <= r; ++dy) {
                  for(int dz = -r; dz <= r; ++dz) {
                     if (dx * dx + dy * dy + dz * dz <= r * r) {
                        к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                        BlockState s = мир.getBlockState(к);
                        if (поНавыку(s) && !this.неТрогать.containsKey(к)) {
                           if (сам) {
                              if (к.getSquaredDistance(this.самОт) > (double)256.0F) {
                                 continue;
                              }
                           } else if (Vec3d.ofCenter(к).distanceTo(ты.getPos()) > (double)24.0F) {
                              continue;
                           }

                           годные.add(к.toImmutable());
                        }
                     }
                  }
               }
            }

            годные.sort(Comparator.comparingDouble((бx) -> Vec3d.ofCenter(бx).squaredDistanceTo(глаза)));
            Set<BlockPos> мимо = new HashSet();
            int неВижу = 0;
            int неБерёт = 0;
            int лаваВода = 0;

            for(BlockPos б : годные) {
               if (мимо.contains(б)) {
                  ++лаваВода;
               } else {
                  BlockState s = мир.getBlockState(б);
                  if (!естьЧем(who, s)) {
                     ++неБерёт;
                  } else if (!ПодЗемлёй.видит(мир, who, б)) {
                     ++неВижу;
                  } else if (!who.подЗемлёй().тыЛомалЖилу(б) && !подТобой(ты, б) && !Placed.of(мир).есть(б) && !this.тыВскрылНедавно(б)) {
                     Решение р = решитьЖилу(мир, who, б);
                     if (р == Кирка.Решение.ДОБУДЕТ) {
                        return б;
                     }

                     мимо.addAll(ПодЗемлёй.жила(мир, б, ПодЗемлёй.руда(s)));
                     ++лаваВода;
                     if (!сам && (р == Кирка.Решение.ЛАВА_У || р == Кирка.Решение.ЛАВА_ЗА) && who.подЗемлёй().лаваПоказ(мир, who, б, р)) {
                        return null;
                     }
                  }
               }
            }

            if (сам && !годные.isEmpty()) {
               String итог = годные.size() + " бл, не вижу " + неВижу + ", у лавы или воды " + лаваВода + ", кирка не берёт " + неБерёт;
               if (!итог.equals(this.самЛог) && who.age - this.самЛогВ >= 200) {
                  this.самЛог = итог;
                  this.самЛогВ = who.age;
                  McFriend.LOGGER.info("Боря: добыча — руда не дальше {} бл от моего хода: {}; не беру; я в {}, смотрю от {}", new Object[]{16, итог, who.getBlockPos().toShortString(), this.самОт.toShortString()});
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private boolean тыВскрылНедавно(BlockPos б) {
      for(ТыСломал т : this.тыСломал) {
         if (т.где().getSquaredDistance(б) <= (double)3.0F) {
            return true;
         }
      }

      return false;
   }

   void тыСломалБлок(ServerWorld мир, BlockPos где) {
      this.тыСломал.add(new ТыСломал(где.toImmutable(), мир.getTime()));

      while(this.тыСломал.size() > 32) {
         this.тыСломал.remove(0);
      }

   }

   boolean начать(ServerWorld мир, BoryaEntity who, BlockPos начало) {
      BlockState s = мир.getBlockState(начало);
      ПодЗемлёй.Руда какая = ПодЗемлёй.руда(s);
      if (какая == null) {
         return false;
      } else {
         this.жила = new Жила(ПодЗемлёй.жила(мир, начало, какая), какая, s);
         this.мои.addAll(this.жила.блоки);
         this.плохиеМеста.clear();
         this.отложены.clear();
         this.нашёл = null;
         this.искалВ = -1073741824;
         McFriend.LOGGER.info("Боря: добыча — беру жилу: {} в {}, блоков {}, ты в {} бл", new Object[]{какая.метка, начало.toShortString(), this.жила.блоки.size(), String.format(Locale.ROOT, "%.0f", Math.sqrt(начало.getSquaredDistance(who.getPos())))});
         return true;
      }
   }

   BlockPos следующий(ServerWorld мир, BoryaEntity who, BlockPos прошлая) {
      if (this.жила == null) {
         return null;
      } else {
         PlayerEntity ты = ты(мир, who, (double)64.0F);
         Vec3d глаза = who.getEyePos();
         BlockPos лучшая = null;
         double ближе = Double.MAX_VALUE;

         for(BlockPos б : this.жила.блоки) {
            double д = Vec3d.ofCenter(б).squaredDistanceTo(глаза);
            if (!(д >= ближе) && рудаЛи(мир, б, this.жила.какая) && открыт(мир, б) && !this.неТрогать.containsKey(б) && !подТобой(ты, б) && !Placed.of(мир).есть(б) && лаваУ(мир, who, б) == null && !водаУ(мир, б) && !this.отложен(б)) {
               лучшая = б;
               ближе = д;
            }
         }

         return лучшая;
      }
   }

   int осталось(ServerWorld мир) {
      if (this.жила == null) {
         return 0;
      } else {
         int n = 0;

         for(BlockPos б : this.жила.блоки) {
            if (рудаЛи(мир, б, this.жила.какая)) {
               ++n;
            }
         }

         return n;
      }
   }

   boolean докопать(ServerWorld мир, BoryaEntity who) {
      return this.жила != null && (this.сам() || ты(мир, who, (double)24.0F) != null) && who.getHealth() > who.getMaxHealth() / 2.0F && !Tiredness.устал(who) && естьЧем(who, this.жила.образец) && this.осталось(мир) > 0 && this.жила.безТебя <= 600;
   }

   void бросить(ServerWorld мир, String почему) {
      if (this.жила != null) {
         long до = мир.getTime() + (this.сам() ? 24000L : 3600L);

         for(BlockPos б : this.жила.блоки) {
            this.неТрогать.put(б, до);
         }

         McFriend.LOGGER.info("Боря: добыча — бросаю жилу ({}): {}, добыл {}, копал {} с", new Object[]{почему, this.жила.какая.метка, this.жила.добыто, this.жила.тиков / 20});
         this.отложены.clear();
         this.жила = null;
      }
   }

   void докопал(ServerWorld мир) {
      if (this.жила != null) {
         for(BlockPos б : this.отложены.keySet()) {
            if (рудаЛи(мир, б, this.жила.какая)) {
               this.недостать(мир, б);
            }
         }
      }

      this.отложены.clear();
      this.жила = null;
   }

   void недостать(ServerWorld мир, BlockPos б) {
      this.неТрогать.put(б.toImmutable(), мир.getTime() + (this.сам() ? 24000L : 1200L));
      if (this.сам()) {
         int[] было = (int[])this.запретОт.get(б);
         this.запретОт.put(б.toImmutable(), new int[]{this.самОт.getX(), this.самОт.getY(), this.самОт.getZ(), было == null ? 0 : было[3] + 1});
      }

   }

   private void снятьЗапретыПоМесту() {
      if (this.сам() && !this.запретОт.isEmpty()) {
         for(Map.Entry<BlockPos, int[]> е : this.запретОт.entrySet()) {
            int[] о = (int[])е.getValue();
            if (о[3] < 2 && this.самОт.getSquaredDistance(new BlockPos(о[0], о[1], о[2])) >= (double)9.0F) {
               this.неТрогать.remove(е.getKey());
               int var10002 = о[3]++;
               о[0] = -536870912;
            }
         }

      }
   }

   void отложить(BlockPos б) {
      if (this.жила != null) {
         this.отложены.put(б.toImmutable(), this.жила.добыто);
      }

   }

   private boolean отложен(BlockPos б) {
      Integer было = (Integer)this.отложены.get(б);
      return было != null && this.жила != null && было >= this.жила.добыто;
   }

   static BlockPos помеха(ServerWorld мир, BoryaEntity who, BlockPos б) {
      Vec3d глаза = who.getEyePos();
      if ((new Box(б)).squaredMagnitude(глаза) > (double)20.25F) {
         return null;
      } else {
         double[] сдвиги = ТОЧКИ_ГРАНИ;
         BlockPos лучшая = null;
         double ближе = Double.MAX_VALUE;

         for(Direction d : Direction.values()) {
            BlockPos перед = б.method_10093(d);
            if (мир.getBlockState(перед).getCollisionShape(мир, перед).isEmpty()) {
               Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
               Vec3d у = d.getAxis() == Axis.field_11052 ? new Vec3d((double)1.0F, (double)0.0F, (double)0.0F) : new Vec3d((double)0.0F, (double)1.0F, (double)0.0F);
               Vec3d в = d.getAxis() == Axis.field_11051 ? new Vec3d((double)1.0F, (double)0.0F, (double)0.0F) : new Vec3d((double)0.0F, (double)0.0F, (double)1.0F);

               for(double а : сдвиги) {
                  for(double бб : сдвиги) {
                     Vec3d точка = Vec3d.ofCenter(б).add(нормаль.multiply(0.45)).add(у.multiply(а)).add(в.multiply(бб));
                     if (!(глаза.subtract(точка).dotProduct(нормаль) <= (double)0.0F)) {
                        BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, ShapeType.field_17558, FluidHandling.field_1348, who));
                        if (луч.getType() != Type.field_1333 && !луч.getBlockPos().equals(б)) {
                           BlockPos к = луч.getBlockPos();
                           double даль = к.getSquaredDistance(б);
                           if (даль < ближе && годнаПомеха(мир, who, к, глаза)) {
                              ближе = даль;
                              лучшая = к.toImmutable();
                           }
                        }
                     }
                  }
               }
            }
         }

         return лучшая;
      }
   }

   static BlockPos заслон(ServerWorld мир, BoryaEntity who, BlockPos б) {
      Vec3d глаза = who.getEyePos();
      if ((new Box(б)).squaredMagnitude(глаза) > (double)20.25F) {
         return null;
      } else {
         PlayerEntity ты = ты(мир, who, (double)64.0F);
         BlockPos лучший = null;
         double ближе = Double.MAX_VALUE;

         for(Direction d : Direction.values()) {
            Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
            if (!(глаза.subtract(Vec3d.ofCenter(б).add(нормаль.multiply((double)0.5F))).dotProduct(нормаль) <= (double)0.0F)) {
               BlockPos к = б.method_10093(d);
               BlockState s = мир.getBlockState(к);
               if (!s.getCollisionShape(мир, к).isEmpty() && ПодЗемлёй.руда(s) == null && !подТобой(ты, к) && годнаПомеха(мир, who, к, глаза)) {
                  BlockHitResult луч = мир.raycast(new RaycastContext(глаза, Vec3d.ofCenter(к), ShapeType.field_17558, FluidHandling.field_1348, who));
                  if (луч.getType() != Type.field_1333 && луч.getBlockPos().equals(к)) {
                     double даль = Vec3d.ofCenter(к).squaredDistanceTo(глаза);
                     if (даль < ближе) {
                        ближе = даль;
                        лучший = к.toImmutable();
                     }
                  }
               }
            }
         }

         return лучший;
      }
   }

   private static boolean годнаПомеха(ServerWorld мир, BoryaEntity who, BlockPos к, Vec3d глаза) {
      BlockState s = мир.getBlockState(к);
      if (Terrain.natural(s) && !(s.getHardness(мир, к) < 0.0F) && !((new Box(к)).squaredMagnitude(глаза) > (double)20.25F) && !who.свояШахта().пол(к) && !к.equals(who.getBlockPos().method_10074()) && !Placed.of(мир).есть(к) && !(мир.getBlockState(к.up()).getBlock() instanceof FallingBlock)) {
         for(Direction d : Direction.values()) {
            if (!мир.getFluidState(к.method_10093(d)).isEmpty()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static BlockPos гдеВстатьБезЛуча(ServerWorld мир, BoryaEntity who, BlockPos б) {
      Heat жар = Heat.of(мир);
      BlockPos лучшая = null;
      double лучше = Double.MAX_VALUE;
      double рука = (double)16.0F;

      for(BlockPos к : BlockPos.iterate(б.method_10069(-4, -5, -4), б.method_10069(4, 1, 4))) {
         if (!к.equals(б) && !к.method_10074().equals(б) && !лава(мир, к.method_10074()) && !лава(мир, к.method_10087(2)) && жар.body(к) >= 3 && !((new Box(б)).squaredMagnitude(глазаВ(who, к)) > рука)) {
            double оценка = к.getSquaredDistance(who.getBlockPos()) + (double)0.5F * Vec3d.ofCenter(б).squaredDistanceTo(глазаВ(who, к));
            if (оценка < лучше && Terrain.standable(мир, к, (double)who.getHeight())) {
               лучшая = к.toImmutable();
               лучше = оценка;
            }
         }
      }

      return лучшая;
   }

   static String почемуОстался(ServerWorld мир, BoryaEntity who, BlockPos б) {
      String почему = почемуОсталсяБлок(мир, who, б);
      return who.свояШахта().пол(б) ? "в полу его хода; " + почему : почему;
   }

   private static String почемуОсталсяБлок(ServerWorld мир, BoryaEntity who, BlockPos б) {
      if (лаваУ(мир, who, б) == null && !водаУ(мир, б)) {
         if (who.кирка().местаУЛавы.contains(б)) {
            return "у лавы или воды (не берёт по правилу): встать можно только ближе трёх клеток к лаве";
         } else {
            BlockPos поПравилу = null;
            double ближе = Double.MAX_VALUE;

            for(BlockPos к : BlockPos.iterate(б.method_10069(-4, -6, -4), б.method_10069(4, 2, 4))) {
               if (!к.equals(б) && !к.method_10074().equals(б) && Terrain.standable(мир, к, (double)who.getHeight())) {
                  Vec3d глаза = глазаВ(who, к);
                  double даль = (new Box(б)).squaredMagnitude(глаза);
                  if (даль < ближе && даль <= (double)20.25F && дотянется(мир, who, глаза, б)) {
                     ближе = даль;
                     поПравилу = к.toImmutable();
                  }
               }
            }

            if (поПравилу != null) {
               return String.format(Locale.ROOT, "место есть в %s, оттуда достаёт (%.1f бл): не дошёл или место записано плохим", поПравилу.toShortString(), Math.sqrt(ближе));
            } else if (!who.естьЧемСтроить()) {
               return "готового места нет, а строить нечем";
            } else {
               BlockPos точка = гдеСтроить(мир, who, б, Set.of());
               if (точка != null) {
                  String var10000 = точка.toShortString();
                  return "точка для стройки есть в " + var10000 + (who.кирка().плохиеМеста.contains(точка.asLong()) ? ": записана плохой (ходок к ней не дошёл или оттуда не достал)" : ": к ней не шёл или не дошёл");
               } else {
                  return "ни готового места, ни точки для стройки (грань в тесной щели или под точкой лава)";
               }
            }
         }
      } else {
         return "у лавы или воды (не берёт по правилу)";
      }
   }

   static int[] осталосьОткрыто(ServerWorld мир, BoryaEntity who, Жила жила) {
      int[] счёт = new int[3];

      for(BlockPos б : жила.блоки) {
         if (рудаЛи(мир, б, жила.какая)) {
            int var10002 = счёт[0]++;
            if (открыт(мир, б)) {
               var10002 = счёт[1]++;
               if (лаваУ(мир, who, б) != null || водаУ(мир, б) || who.кирка().местаУЛавы.contains(б)) {
                  var10002 = счёт[2]++;
               }
            }
         }
      }

      return счёт;
   }

   void плохоеМесто(BlockPos к) {
      this.плохиеМеста.add(к.asLong());
   }

   static Map<Item, Integer> рудноеУНего(BoryaEntity who) {
      Map<Item, Integer> есть = new HashMap();
      if (ПодЗемлёй.рудное(who.getMainHandStack())) {
         есть.merge(who.getMainHandStack().getItem(), who.getMainHandStack().getCount(), Integer::sum);
      }

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (ПодЗемлёй.рудное(s)) {
            есть.merge(s.getItem(), s.getCount(), Integer::sum);
         }
      }

      return есть;
   }

   static boolean показная(ItemStack s) {
      return Добывает.показывает(s);
   }

   static void убратьПоказ(BoryaEntity who) {
      who.показывать(false);
      Получил.убратьИзРуки(who);
      Кирка к = who.кирка();
      if (к.показано != null && who.getOffHandStack().isOf(к.показано)) {
         who.equipStack(EquipmentSlot.field_6171, ItemStack.EMPTY);
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
      }

      к.показано = null;
   }

   PlayerEntity рудуТебе(BoryaEntity who) {
      PlayerEntity ты = this.рудуТебеКому == null ? null : who.getWorld().getPlayerByUuid(this.рудуТебеКому);
      return ты != null && ты.isAlive() && !ты.isSpectator() && (double)who.distanceTo(ты) <= (double)64.0F ? ты : null;
   }

   static boolean естьХозяйкина(BoryaEntity who) {
      if (КиркаХозяйки.она(who.getMainHandStack())) {
         return true;
      } else {
         for(int i = 0; i < who.bag().size(); ++i) {
            if (КиркаХозяйки.она(who.bag().getStack(i))) {
               return true;
            }
         }

         return false;
      }
   }

   public void сломалась(BoryaEntity who, Item что) {
      if (что instanceof PickaxeItem) {
         World var4 = who.getWorld();
         if (var4 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var4;
            boolean хозяйкина = this.былаХозяйкина && !естьХозяйкина(who);
            this.былаХозяйкина = естьХозяйкина(who);
            this.сломаласьВ = мир.getTime();
            if (хозяйкина) {
               this.грустьДо = мир.getTime() + 60L;
            }

            Remark.сказать(who, хозяйкина ? Lines.ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ : Lines.ШАХТА_КИРКА_ВСЁ, (Object)null);
            McFriend.LOGGER.info("Боря: кирка сломалась — {}", хозяйкина ? "кирка хозяйки" : что);
            return;
         }
      }

   }

   private void проситьКирку(ServerWorld мир, BoryaEntity who) {
      this.былаХозяйкина = естьХозяйкина(who);
      if (!who.шахта().заперта()) {
         this.просилЗаСпуск = false;
      }

      if (this.сломаласьВ >= 0L) {
         if (who.естьКирка()) {
            this.сломаласьВ = -1L;
         } else if (умеет() && who.шахта().заперта() && !this.просилЗаСпуск && мир.getTime() - this.сломаласьВ >= 1200L && ПодЗемлёй.свободен(who) && !who.bubble().говорит() && ты(мир, who, (double)24.0F) != null) {
            if (Remark.сказать(who, Lines.ШАХТА_ДАЙ_КИРКУ, (Object)null, Set.of(), Set.of(), Map.of("кирка", какойУмеет()))) {
               this.просилЗаСпуск = true;
               McFriend.LOGGER.info("Боря: кирка сломалась минуту назад, новой нет — прошу у тебя ({})", какойУмеет());
            }

         }
      }
   }

   public BlockPos тыПоставилКровать(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         for(BlockPos p : Placed.of(мир).свежие(who.getBlockPos(), 8, мир.getTime() - 2400L)) {
            BlockState s = мир.getBlockState(p);
            if (s.getBlock() instanceof BedBlock) {
               return ПослеСна.изголовье(p, s);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public void проснулсяВШахте(BoryaEntity who, ServerWorld мир, BlockPos кровать) {
      PlayerEntity ты = ты(мир, who, (double)512.0F);
      this.кроватьПослеСна = кровать == null ? null : кровать.toImmutable();
      this.тыБылТут = ты != null && (double)who.distanceTo(ты) <= (double)8.0F;
      this.проснулсяВ = мир.getTime();
      McFriend.LOGGER.info("Боря: сон в шахте — выспался до 7, ты {}", ты == null ? "далеко" : String.format(Locale.ROOT, "в %.0f бл", who.distanceTo(ты)));
   }

   private void нетВторой(ServerWorld мир, BoryaEntity who) {
      if (who.шахта().заперта() && !who.isSleeping() && Sleep.тыЛёг(мир, who)) {
         if (!this.сказалНетВторой && Sleep.кудаЛечь(мир, who) == null && !who.bubble().говорит()) {
            this.сказалНетВторой = Remark.сказать(who, Lines.СОН_НЕТ_ВТОРОЙ, (Object)null);
            if (this.сказалНетВторой) {
               McFriend.LOGGER.info("Боря: сон в шахте — ты лёг, а второй кровати рядом нет");
            }

         }
      } else {
         this.сказалНетВторой = false;
      }
   }

   public void save(NbtCompound tag) {
      NbtList список = new NbtList();

      for(Map.Entry<Item, Integer> е : this.своя.entrySet()) {
         NbtCompound т = new NbtCompound();
         т.putString("id", Registries.ITEM.getId((Item)е.getKey()).toString());
         т.putInt("n", (Integer)е.getValue());
         список.add(т);
      }

      tag.put("КиркаСвояРуда", список);
      NbtList показал = new NbtList();

      for(Показанная п : this.показал) {
         NbtCompound т = new NbtCompound();
         т.putLong("где", п.где().asLong());
         т.putString("руда", п.какая().name());
         т.putLong("когда", п.когда());
         показал.add(т);
      }

      tag.put("КиркаПоказал", показал);
      tag.putBoolean("КиркаОкноЖдёт", this.окноЖдёт);
      tag.putBoolean("КиркаТрещала", this.трещалаСказал);
      tag.putLong("КиркаСломалась", this.сломаласьВ);
      tag.putBoolean("КиркаПросил", this.просилЗаСпуск);
      if (this.кроватьПослеСна != null) {
         tag.putLong("КиркаКроватьСна", this.кроватьПослеСна.asLong());
      }

      tag.putBoolean("КиркаТыБылТут", this.тыБылТут);
      tag.putLong("КиркаПроснулся", this.проснулсяВ);
      tag.putBoolean("КиркаНесётКровать", this.несётКровать);
   }

   public void load(NbtCompound tag) {
      this.своя.clear();

      for(NbtElement т : tag.getList("КиркаСвояРуда", 10)) {
         NbtCompound к = (NbtCompound)т;
         Identifier id = Identifier.tryParse(к.getString("id"));
         if (id != null && Registries.ITEM.containsId(id) && к.getInt("n") > 0) {
            this.своя.merge((Item)Registries.ITEM.get(id), к.getInt("n"), Integer::sum);
         }
      }

      this.показал.clear();

      for(NbtElement т : tag.getList("КиркаПоказал", 10)) {
         NbtCompound к = (NbtCompound)т;

         try {
            this.показал.add(new Показанная(BlockPos.fromLong(к.getLong("где")), ПодЗемлёй.Руда.valueOf(к.getString("руда")), к.getLong("когда")));
         } catch (IllegalArgumentException var6) {
         }
      }

      this.окноЖдёт = tag.getBoolean("КиркаОкноЖдёт");
      this.трещалаСказал = tag.getBoolean("КиркаТрещала");
      this.сломаласьВ = tag.contains("КиркаСломалась") ? tag.getLong("КиркаСломалась") : -1L;
      this.просилЗаСпуск = tag.getBoolean("КиркаПросил");
      this.кроватьПослеСна = tag.contains("КиркаКроватьСна") ? BlockPos.fromLong(tag.getLong("КиркаКроватьСна")) : null;
      this.тыБылТут = tag.getBoolean("КиркаТыБылТут");
      this.проснулсяВ = tag.contains("КиркаПроснулся") ? tag.getLong("КиркаПроснулся") : -1L;
      this.несётКровать = tag.getBoolean("КиркаНесётКровать");
   }

   private static record Показанная(BlockPos где, ПодЗемлёй.Руда какая, long когда) {
   }

   static final class Жила {
      final Set<BlockPos> блоки;
      final ПодЗемлёй.Руда какая;
      final BlockState образец;
      int тиков;
      int безТебя;
      int добыто;

      Жила(Set<BlockPos> блоки, ПодЗемлёй.Руда какая, BlockState образец) {
         this.блоки = блоки;
         this.какая = какая;
         this.образец = образец;
      }

      BlockState руда() {
         return this.образец;
      }
   }

   private static record ТыСломал(BlockPos где, long когда) {
   }

   public static enum Решение {
      ДОБУДЕТ,
      ЛАВА_ЗА,
      ЛАВА_У,
      МОЛЧА;

      // $FF: synthetic method
      private static Решение[] $values() {
         return new Решение[]{ДОБУДЕТ, ЛАВА_ЗА, ЛАВА_У, МОЛЧА};
      }
   }
}
