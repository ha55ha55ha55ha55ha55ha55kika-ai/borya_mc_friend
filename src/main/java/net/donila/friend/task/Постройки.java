package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.EndPortalFrameBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TrialSpawnerBlock;
import net.minecraft.block.VaultBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.enums.TrialSpawnerState;
import net.minecraft.block.enums.VaultState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.StorageMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Met;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;

public final class Постройки {
   static final int ДАЛЬ = 10;
   static final double ВНУТРИ = (double)6.0F;
   static final long ПАУТИНА_РАЗ_В = 2400L;
   public static final double ОТ_СПАВНЕРА = (double)5.0F;
   static final int КАНЬОН_ГЛУБЖЕ = 12;
   static final double ОГРОМНАЯ_ВВЕРХ = (double)10.0F;
   static final long ЛАВА_РАЗ_В = 3600L;
   static final double ТЫ_СДВИНУЛСЯ = 0.3;
   static final int ТЫ_СТОИШЬ = 60;
   private final Set<String> сказано = new HashSet();
   private final Map<Long, String> спавнеры = new HashMap();
   private final Set<Long> темницы = new HashSet();
   private boolean жеодуВидел;
   private long паутинаВ = -4611686018427387904L;
   private long лаваВ = -4611686018427387904L;
   private final Map<Long, BlockPos> вошёл = new HashMap();
   private final Map<Long, TrialSpawnerState> испытания = new HashMap();
   private final Map<Long, VaultState> хранилища = new HashMap();
   private boolean тьма;
   private boolean присев;
   private Обзор обзор;
   private boolean естьВстреча;
   private Vec3d тыБыл;
   private long тыСтоишьС;
   private List<Vec3d> линия;
   private double поЛинии;
   private long варденВ;
   private static final Set<UUID> ТРОНУТЫ = Collections.synchronizedSet(new HashSet());
   static final double ЛАВА_ТЫ_БЛИЖЕ = (double)8.0F;
   static final int ОГРОМНАЯ_ШАР = 12;
   static final double ОГРОМНАЯ_ВОЗДУХА = 0.45;
   static final double У_ЖЕОДЫ = (double)6.0F;
   private static final List<Ждём> ЖДЁМ = new ArrayList();

   public Постройки() {
      this.обзор = Постройки.Обзор.ПУСТО;
      this.варденВ = -4611686018427387904L;
   }

   public boolean естьВстреча() {
      return this.естьВстреча;
   }

   static StructureStart постройка(ServerWorld мир, BlockPos где, RegistryKey<Structure> какая) {
      StructureStart s = мир.getStructureAccessor().getStructureContaining(где, (h) -> h.matchesKey(какая));
      return s.hasChildren() ? s : null;
   }

   static StructureStart постройка(ServerWorld мир, BlockPos где, TagKey<Structure> род) {
      StructureStart s = мир.getStructureAccessor().getStructureContaining(где, род);
      return s.hasChildren() ? s : null;
   }

   static StructurePiece кусок(StructureStart s, BlockPos где) {
      for(StructurePiece p : s.getChildren()) {
         if (p.getBoundingBox().contains(где)) {
            return p;
         }
      }

      return null;
   }

   static long ключ(StructureStart s) {
      return s.getPos().toLong();
   }

   public static boolean вТьме(Entity who) {
      return who.getWorld().getBiome(who.getBlockPos()).matchesKey(BiomeKeys.field_37543);
   }

   public static float тише(Entity who) {
      return who instanceof BoryaEntity && вТьме(who) ? 0.33333334F : 1.0F;
   }

   public boolean тьма() {
      return this.тьма;
   }

   public boolean присев() {
      return this.присев;
   }

   public void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         long var6 = мир.getTime();
         if (who.age % 10 == 0) {
            boolean была = this.тьма;
            this.тьма = вТьме(who);
            if (была != this.тьма) {
               who.applyDefaultSpeed();
               McFriend.LOGGER.info("Боря: {}", this.тьма ? "вошёл в глубокую тьму" : "вышел из глубокой тьмы");
            }

            this.следитьЗаТобой(who, var6);
            this.отметитьВход(мир, who);
         }

         if (this.тьма) {
            who.eyes().бой(16);
            BlockPos цель = who.цельХода();
            this.присев = цель != null && Vec3d.ofBottomCenter(цель).distanceTo(who.getPos()) <= (double)6.0F;
         } else {
            this.присев = false;
         }

         this.вестиПоРельсам(who);
         if (who.age % 10 == 0) {
            this.паутина(who, var6);
            this.испытанияИХранилища(мир, who);
            this.факел(мир, who);
         }

         if (who.age % 20 == 0) {
            if (Теснота.подЗемлёй(мир, who.getBlockPos()) && ПодЗемлёй.ты(who) != null) {
               this.обзор = this.осмотреть(мир, who);
               this.забытьДальнее(who);
               this.естьВстреча = this.встреча(мир, who) != null;
               if (ПодЗемлёй.свободен(who) && !who.bubble().говорит()) {
                  this.сказатьЧтоВидит(мир, who, var6);
               }
            } else {
               this.обзор = Постройки.Обзор.ПУСТО;
               this.естьВстреча = false;
            }
         }
      }
   }

   private void следитьЗаТобой(BoryaEntity who, long сейчас) {
      PlayerEntity ты = ПодЗемлёй.ты(who);
      if (ты == null) {
         this.тыБыл = null;
      } else {
         if (this.тыБыл == null || ты.getPos().distanceTo(this.тыБыл) > 0.3) {
            this.тыБыл = ты.getPos();
            this.тыСтоишьС = сейчас;
         }

      }
   }

   public boolean тыСтоишь(BoryaEntity who) {
      return this.тыБыл != null && who.getWorld().getTime() - this.тыСтоишьС >= 60L;
   }

   private void отметитьВход(ServerWorld мир, BoryaEntity who) {
      BlockPos ноги = who.getBlockPos();

      for(RegistryKey<Structure> какая : List.of(StructureKeys.field_37178, StructureKeys.field_38428, StructureKeys.field_47411)) {
         StructureStart s = постройка(мир, ноги, какая);
         if (s != null) {
            this.вошёл.putIfAbsent(ключ(s), ноги);
         }
      }

   }

   private boolean внутри(StructureStart s, BoryaEntity who) {
      BlockPos вход = (BlockPos)this.вошёл.get(ключ(s));
      return вход != null && Vec3d.ofBottomCenter(вход).distanceTo(who.getPos()) >= (double)6.0F;
   }

   private void забытьДальнее(BoryaEntity who) {
      BlockPos я = who.getBlockPos();
      this.вошёл.values().removeIf((где) -> где.getSquaredDistance(я) > (double)90000.0F);
      this.испытания.keySet().removeIf((к) -> BlockPos.fromLong(к).getSquaredDistance(я) > (double)4096.0F);
      this.хранилища.keySet().removeIf((к) -> BlockPos.fromLong(к).getSquaredDistance(я) > (double)4096.0F);
   }

   private Обзор осмотреть(ServerWorld мир, BoryaEntity who) {
      BlockPos ц = BlockPos.ofFloored(who.getEyePos());
      List<BlockPos> спавнеры = new ArrayList();
      List<BlockPos> рельсы = new ArrayList();
      List<BlockPos> подпорки = new ArrayList();
      List<BlockPos> паутина = new ArrayList();
      List<BlockPos> полки = new ArrayList();
      List<BlockPos> рамки = new ArrayList();
      List<BlockPos> крикуны = new ArrayList();
      List<BlockPos> испытания = new ArrayList();
      List<BlockPos> хранилища = new ArrayList();
      List<BlockPos> кристаллы = new ArrayList();
      List<BlockPos> аметист = new ArrayList();
      List<BlockPos> кости = new ArrayList();
      List<BlockPos> обсидиан = new ArrayList();
      List<BlockPos> скалк = new ArrayList();
      List<BlockPos> мох = new ArrayList();
      List<BlockPos> залы = new ArrayList();
      BlockPos.Mutable к = new BlockPos.Mutable();

      for(int dx = -10; dx <= 10; ++dx) {
         for(int dy = -10; dy <= 10; ++dy) {
            for(int dz = -10; dz <= 10; ++dz) {
               if (dx * dx + dy * dy + dz * dz <= 100) {
                  к.set(ц.getX() + dx, ц.getY() + dy, ц.getZ() + dz);
                  BlockState s = мир.getBlockState(к);
                  if (!s.isAir()) {
                     List<BlockPos> куда = s.isOf(Blocks.field_10260) ? спавнеры : (s.isIn(BlockTags.field_15463) ? рельсы : (s.isIn(BlockTags.field_17619) ? подпорки : (s.isOf(Blocks.field_10343) ? паутина : (s.isOf(Blocks.field_10504) ? полки : (s.isOf(Blocks.field_10398) ? рамки : (s.isOf(Blocks.field_37571) ? крикуны : (s.isOf(Blocks.field_47336) ? испытания : (s.isOf(Blocks.field_48851) ? хранилища : (кристалл(s) ? кристаллы : (!s.isOf(Blocks.field_27159) && !s.isOf(Blocks.field_27160) ? (s.isOf(Blocks.field_10166) ? кости : (!s.isOf(Blocks.field_10540) && !s.isOf(Blocks.field_22423) ? (!s.isOf(Blocks.field_37568) && !s.isOf(Blocks.field_28108) && !s.isOf(Blocks.field_37570) && !s.isOf(Blocks.field_37569) ? (s.isOf(Blocks.field_9989) ? мох : (!s.isOf(Blocks.field_42752) && !s.isOf(Blocks.field_47076) && !s.isOf(Blocks.field_47079) && !s.isOf(Blocks.field_47061) && !s.isOf(Blocks.field_47034) && !s.isOf(Blocks.field_47039) ? null : залы)) : скалк) : обсидиан)) : аметист))))))))));
                     if (куда != null) {
                        куда.add(к.toImmutable());
                     }
                  }
               }
            }
         }
      }

      Vec3d глаза = who.getEyePos();
      Comparator<BlockPos> ближе = Comparator.comparingDouble((р) -> Vec3d.ofCenter(р).squaredDistanceTo(глаза));

      for(List<BlockPos> список : List.of(спавнеры, рельсы, подпорки, паутина, полки, рамки, крикуны, испытания, хранилища, кристаллы, аметист, кости, обсидиан, скалк, мох, залы)) {
         список.sort(ближе);
      }

      return new Обзор(спавнеры, рельсы, подпорки, паутина, полки, рамки, крикуны, испытания, хранилища, кристаллы, аметист, кости, обсидиан, скалк, мох, залы);
   }

   public static boolean кристалл(BlockState s) {
      return s.isOf(Blocks.field_27161) || s.isOf(Blocks.field_27162) || s.isOf(Blocks.field_27163) || s.isOf(Blocks.field_27164);
   }

   static List<BlockPos> видные(ServerWorld мир, BoryaEntity who, List<BlockPos> что, int n) {
      List<BlockPos> видно = new ArrayList();
      Vec3d глаза = who.getEyePos();

      for(BlockPos р : что) {
         if (видно(мир, who, глаза, р)) {
            видно.add(р);
            if (видно.size() >= n) {
               break;
            }
         }
      }

      return видно;
   }

   static boolean видно(World мир, Entity who, Vec3d глаза, BlockPos к) {
      BlockHitResult удар = мир.raycast(new RaycastContext(глаза, Vec3d.ofCenter(к), ShapeType.field_17558, FluidHandling.field_1348, who));
      return удар.getType() == net.minecraft.util.hit.HitResult.Type.field_1333 || удар.getBlockPos().equals(к);
   }

   ПодЗемлёй.Встреча встреча(ServerWorld мир, BoryaEntity who) {
      BlockPos ноги = who.getBlockPos();
      Met met = who.met();
      StructureStart город = постройка(мир, ноги, StructureKeys.field_38428);
      if (город != null && met.встреч(Lines.ШАХТА_ГОРОД) == 0 && this.внутри(город, who)) {
         return первая(Lines.ШАХТА_ГОРОД);
      } else if (город == null && this.тьма && met.встреч(Lines.ШАХТА_ТЬМА) == 0) {
         return первая(Lines.ШАХТА_ТЬМА);
      } else {
         StructureStart крепость = постройка(мир, ноги, StructureKeys.field_37178);
         if (крепость != null && met.встреч(Lines.ШАХТА_КРЕПОСТЬ) == 0 && this.внутри(крепость, who)) {
            return первая(Lines.ШАХТА_КРЕПОСТЬ);
         } else {
            StructureStart залы = постройка(мир, ноги, StructureKeys.field_47411);
            if (залы != null && met.встреч(Lines.ШАХТА_ЗАЛЫ) == 0 && this.внутри(залы, who)) {
               return первая(Lines.ШАХТА_ЗАЛЫ);
            } else {
               StructureStart шахта = постройка(мир, ноги, StructureTags.field_37046);
               if (шахта != null && met.встреч(Lines.ШАХТА_ЗАБРОШЕННАЯ) == 0 && !this.цели(мир, who, Lines.ШАХТА_ЗАБРОШЕННАЯ).isEmpty()) {
                  return первая(Lines.ШАХТА_ЗАБРОШЕННАЯ);
               } else if (met.встреч(Lines.ШАХТА_ТЕМНИЦА) == 0 && this.темницаЧиста(мир, who) != null) {
                  return первая(Lines.ШАХТА_ТЕМНИЦА);
               } else if (!this.жеодуВидел && met.встреч(Lines.ШАХТА_ЖЕОДА) == 0 && вЖеоде(мир, who) && видные(мир, who, вместе(this.обзор.кристаллы(), this.обзор.аметист()), 4).size() >= 4) {
                  return new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ПЕРВАЯ, Lines.ШАХТА_ЖЕОДА, "общее", (Entity)null, Set.of("первый взгляд"), Set.of("первый взгляд"));
               } else if (met.встреч(Lines.ШАХТА_КОСТИ) == 0 && видные(мир, who, this.обзор.кости(), 2).size() >= 2) {
                  return первая(Lines.ШАХТА_КОСТИ);
               } else if (met.встреч(Lines.ШАХТА_КАНЬОН) == 0 && каньон(мир, who) != null) {
                  return первая(Lines.ШАХТА_КАНЬОН);
               } else if (met.встреч(Lines.ШАХТА_ОГРОМНАЯ) == 0 && город == null && !this.тьма && крепость == null && залы == null && огромная(мир, who)) {
                  return первая(Lines.ШАХТА_ОГРОМНАЯ);
               } else {
                  Entity тележка = this.тележка(мир, who);
                  if (тележка == null) {
                     return null;
                  } else {
                     StructureStart её = постройка(мир, тележка.getBlockPos(), StructureTags.field_37046);
                     boolean снова = её != null && this.сказано.contains("m:" + ключ(её));
                     return new ПодЗемлёй.Встреча(ПодЗемлёй.Как.СТОЯ, Lines.ШАХТА_ТЕЛЕЖКА, "общее", тележка, снова ? Set.of("снова") : Set.of(), Set.of());
                  }
               }
            }
         }
      }
   }

   private static ПодЗемлёй.Встреча первая(Identifier вид) {
      return new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ПЕРВАЯ, вид, "общее", (Entity)null);
   }

   private static List<BlockPos> вместе(List<BlockPos> а, List<BlockPos> б) {
      List<BlockPos> всё = new ArrayList(а);
      всё.addAll(б);
      return всё;
   }

   void начато(BoryaEntity who, ПодЗемлёй.Встреча в) {
      if (Lines.ШАХТА_ТЕЛЕЖКА.equals(в.вид()) && в.моб() != null) {
         World var4 = who.getWorld();
         if (var4 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var4;
            this.сказано.add("c:" + String.valueOf(в.моб().getUuid()));
            StructureStart её = постройка(мир, в.моб().getBlockPos(), StructureTags.field_37046);
            if (её != null) {
               this.сказано.add("m:" + ключ(её));
            }
         }
      }

   }

   boolean засчитать(BoryaEntity who, Identifier вид) {
      if (Lines.ШАХТА_ЖЕОДА.equals(вид)) {
         this.жеодуВидел = true;
         return true;
      } else {
         if (Lines.ШАХТА_ГОРОД.equals(вид)) {
            who.met().встретил(Lines.ШАХТА_ТЬМА);
         }

         return false;
      }
   }

   List<Vec3d> цели(ServerWorld мир, BoryaEntity who, Identifier вид) {
      List<BlockPos> что;
      if (Lines.ШАХТА_ЗАБРОШЕННАЯ.equals(вид)) {
         List<BlockPos> р = видные(мир, who, this.обзор.рельсы(), 2);
         List<BlockPos> п = видные(мир, who, this.обзор.подпорки(), 2);
         List<BlockPos> в = видные(мир, who, this.обзор.паутина(), 2);
         что = new ArrayList();

         for(int i = 0; i < 2; ++i) {
            for(List<BlockPos> из : List.of(р, п, в)) {
               if (i < из.size()) {
                  что.add((BlockPos)из.get(i));
               }
            }
         }
      } else if (Lines.ШАХТА_ЖЕОДА.equals(вид)) {
         что = видные(мир, who, вместе(this.обзор.кристаллы(), this.обзор.аметист()), 4);
      } else if (Lines.ШАХТА_КОСТИ.equals(вид)) {
         что = видные(мир, who, this.обзор.кости(), 4);
      } else if (Lines.ШАХТА_ТЕМНИЦА.equals(вид)) {
         что = видные(мир, who, this.обзор.мох(), 4);
      } else if (Lines.ШАХТА_ЗАЛЫ.equals(вид)) {
         что = видные(мир, who, вместе(this.обзор.залы(), this.обзор.испытания()), 4);
      } else {
         if (!Lines.ШАХТА_ГОРОД.equals(вид) && !Lines.ШАХТА_ТЬМА.equals(вид)) {
            if (Lines.ШАХТА_КАНЬОН.equals(вид)) {
               BlockPos дно = каньон(мир, who);
               return дно == null ? List.of() : List.of(Vec3d.ofCenter(дно));
            }

            return List.of();
         }

         что = видные(мир, who, вместе(this.обзор.скалк(), this.обзор.крикуны()), 4);
      }

      List<Vec3d> точки = new ArrayList();

      for(BlockPos р : что) {
         точки.add(Vec3d.ofCenter(р));
      }

      return List.copyOf(точки);
   }

   List<Vec3d> рельсы(ServerWorld мир, BoryaEntity who) {
      List<Vec3d> точки = new ArrayList();

      for(BlockPos р : видные(мир, who, this.обзор.рельсы(), 3)) {
         точки.add(Vec3d.ofBottomCenter(р).add((double)0.0F, 0.1, (double)0.0F));
      }

      return точки;
   }

   private Entity тележка(ServerWorld мир, BoryaEntity who) {
      Entity ближняя = null;
      double ближе = Double.MAX_VALUE;

      for(StorageMinecartEntity т : мир.getEntitiesByClass(StorageMinecartEntity.class, who.getBoundingBox().expand((double)12.0F), (тx) -> тx.isAlive() && тx.getType() == EntityType.field_6126)) {
         double даль = т.squaredDistanceTo(who);
         if (!(даль >= ближе) && !(даль > (double)144.0F) && т.getLootTable() != null && !ТРОНУТЫ.contains(т.getUuid()) && !this.сказано.contains("c:" + String.valueOf(т.getUuid())) && ПодЗемлёй.видноЕго(мир, who, т)) {
            ближе = даль;
            ближняя = т;
         }
      }

      return ближняя;
   }

   private BlockPos темницаЧиста(ServerWorld мир, BoryaEntity who) {
      for(long к : this.темницы) {
         BlockPos где = BlockPos.fromLong(к);
         if (!(где.getSquaredDistance(who.getBlockPos()) > (double)100.0F) && !мир.getBlockState(где).isOf(Blocks.field_10260) && видно(мир, who, who.getEyePos(), где) && мир.getEntitiesByClass(MobEntity.class, (new Box(где)).expand((double)10.0F), (м) -> м.isAlive() && м instanceof Monster).isEmpty()) {
            return где;
         }
      }

      return null;
   }

   static BlockPos каньон(ServerWorld мир, BoryaEntity who) {
      return who.isOnGround() ? каньон(мир, who.getBlockPos()) : null;
   }

   public static BlockPos каньон(ServerWorld мир, BlockPos ноги) {
      BlockPos ближнееДно = обрыв(мир, ноги);
      if (ближнееДно == null) {
         return null;
      } else {
         double sx = (double)0.0F;
         double sz = (double)0.0F;
         double sxx = (double)0.0F;
         double szz = (double)0.0F;
         double sxz = (double)0.0F;
         int n = 0;

         for(int dx = -12; dx <= 12; ++dx) {
            for(int dz = -12; dz <= 12; ++dz) {
               if (dx * dx + dz * dz <= 144 && дно(мир, ноги.getX() + dx, ноги.getY(), ноги.getZ() + dz) != null) {
                  ++n;
                  sx += (double)dx;
                  sz += (double)dz;
                  sxx += (double)(dx * dx);
                  szz += (double)(dz * dz);
                  sxz += (double)(dx * dz);
               }
            }
         }

         if (n < 12) {
            return null;
         } else {
            double mx = sx / (double)n;
            double mz = sz / (double)n;
            double a = sxx / (double)n - mx * mx;
            double c = szz / (double)n - mz * mz;
            double b = sxz / (double)n - mx * mz;
            double след = a + c;
            double корень = Math.sqrt(Math.max((double)0.0F, (a - c) * (a - c) / (double)4.0F + b * b));
            double l1 = след / (double)2.0F + корень;
            double l2 = след / (double)2.0F - корень;
            if (!(l2 > (double)9.0F) && !(l1 < (double)4.0F * Math.max(l2, (double)0.25F))) {
               return ближнееДно;
            } else {
               return null;
            }
         }
      }
   }

   public static BlockPos обрыв(ServerWorld мир, BlockPos ноги) {
      for(int dx = -2; dx <= 2; ++dx) {
         for(int dz = -2; dz <= 2; ++dz) {
            BlockPos дно = дно(мир, ноги.getX() + dx, ноги.getY(), ноги.getZ() + dz);
            if (дно != null) {
               return дно;
            }
         }
      }

      return null;
   }

   static BlockPos дно(ServerWorld мир, int x, int y, int z) {
      BlockPos.Mutable к = new BlockPos.Mutable(x, y - 1, z);
      int пусто = 0;

      while(пусто < 64 && к.getY() > мир.getBottomY()) {
         BlockState s = мир.getBlockState(к);
         if (!s.getCollisionShape(мир, к).isEmpty() || !s.getFluidState().isEmpty()) {
            break;
         }

         ++пусто;
         к.move(0, -1, 0);
      }

      return пусто >= 12 ? к.toImmutable() : null;
   }

   private static BlockPos лаваВнизу(ServerWorld мир, BoryaEntity who) {
      return лаваВнизу(мир, who.getBlockPos(), who.getEyePos(), who);
   }

   private static BlockPos лаваВнизу(ServerWorld мир, BlockPos ноги, Vec3d глаза, Entity кто) {
      for(int dx = -6; dx <= 6; ++dx) {
         for(int dz = -6; dz <= 6; ++dz) {
            BlockPos дно = дно(мир, ноги.getX() + dx, ноги.getY(), ноги.getZ() + dz);
            if (дно != null && мир.getFluidState(дно).isIn(FluidTags.field_15518)) {
               Vec3d верх = Vec3d.ofCenter(дно).add((double)0.0F, 0.6, (double)0.0F);
               if (мир.raycast(new RaycastContext(глаза, верх, ShapeType.field_17558, FluidHandling.field_1348, кто)).getType() == net.minecraft.util.hit.HitResult.Type.field_1333) {
                  return дно;
               }
            }
         }
      }

      return null;
   }

   static boolean огромная(ServerWorld мир, BoryaEntity who) {
      return огромная(мир, who.getEyePos(), who);
   }

   public static boolean огромная(ServerWorld мир, Vec3d глаза, Entity who) {
      if (луч(мир, who, глаза, new Vec3d((double)0.0F, (double)1.0F, (double)0.0F), (double)40.0F) < (double)10.0F) {
         return false;
      } else {
         BlockPos ц = BlockPos.ofFloored(глаза);
         BlockPos.Mutable к = new BlockPos.Mutable();
         int всего = 0;
         int воздуха = 0;
         int r = 12;

         for(int dx = -r; dx <= r; dx += 2) {
            for(int dy = -r; dy <= r; dy += 2) {
               for(int dz = -r; dz <= r; dz += 2) {
                  if (dx * dx + dy * dy + dz * dz <= r * r) {
                     ++всего;
                     к.set(ц.getX() + dx, ц.getY() + dy, ц.getZ() + dz);
                     if (мир.getBlockState(к).isAir()) {
                        ++воздуха;
                     }
                  }
               }
            }
         }

         return (double)воздуха >= (double)всего * 0.45;
      }
   }

   private static double луч(ServerWorld мир, Entity who, Vec3d от, Vec3d куда, double даль) {
      BlockHitResult удар = мир.raycast(new RaycastContext(от, от.add(куда.multiply(даль)), ShapeType.field_17558, FluidHandling.field_1348, who == null ? ShapeContext.absent() : ShapeContext.of(who)));
      return удар.getType() == net.minecraft.util.hit.HitResult.Type.field_1333 ? даль : удар.getPos().distanceTo(от);
   }

   private void сказатьЧтоВидит(ServerWorld мир, BoryaEntity who, long сейчас) {
      for(BlockPos где : видные(мир, who, this.обзор.спавнеры(), 3)) {
         String чей = чейСпавнер(мир, где);
         this.спавнеры.putIfAbsent(где.asLong(), чей == null ? "" : чей);
         if (темничный(чей) && постройка(мир, где, StructureTags.field_37046) == null && постройка(мир, где, StructureKeys.field_37178) == null && постройка(мир, где, StructureKeys.field_47411) == null) {
            this.темницы.add(где.asLong());
         }

         if (this.сказано.add("s:" + где.asLong()) && this.проСпавнер(who, где, чей)) {
            return;
         }
      }

      StructureStart шахта = постройка(мир, who.getBlockPos(), StructureTags.field_37046);
      if (шахта != null && who.met().встреч(Lines.ШАХТА_ЗАБРОШЕННАЯ) > 0 && !this.сказано.contains("r:" + ключ(шахта))) {
         List<Vec3d> линия = this.линияРельсов(мир, who);
         if (линия.size() >= 4) {
            this.линия = линия;
            this.поЛинии = (double)0.0F;
            who.смотретьПокаГоворит((Vec3d)линия.get(0), this);
            if (Remark.сказать(who, Lines.ШАХТА_РЕЛЬСЫ, this)) {
               this.сказано.add("r:" + ключ(шахта));
               McFriend.LOGGER.info("Боря: рельсы — гляжу вдоль, {} точек, от {}", линия.size(), BlockPos.ofFloored((Position)линия.get(0)).toShortString());
               return;
            }

            this.линия = null;
         }
      }

      StructureStart крепость = постройка(мир, who.getBlockPos(), StructureKeys.field_37178);
      if (крепость != null) {
         StructurePiece кусок = кусок(крепость, who.getBlockPos());
         if (кусок != null && кусок.getType() == StructurePieceType.STRONGHOLD_LIBRARY) {
            String ключ = "l:" + кусок.getBoundingBox().getCenter().asLong();
            List<BlockPos> полки = видные(мир, who, this.обзор.полки(), 5);
            if (полки.size() >= 5 && !this.сказано.contains(ключ)) {
               who.смотретьПокаГоворит(Vec3d.ofCenter((Vec3i)полки.get(0)), this);
               if (Remark.сказать(who, Lines.ШАХТА_БИБЛИОТЕКА, this)) {
                  this.сказано.add(ключ);
                  return;
               }
            }
         }
      }

      List<BlockPos> рамки = видные(мир, who, this.обзор.рамки(), 12);
      if (рамки.size() >= 2) {
         BlockPos первая = (BlockPos)рамки.get(0);
         StructureStart её = постройка(мир, первая, StructureKeys.field_37178);
         long var10000 = её != null ? ключ(её) : первая.asLong();
         String ключ = "f:" + var10000;
         if (!this.сказано.contains(ключ)) {
            who.смотретьПокаГоворит(середина(рамки), this);
            if (Remark.сказать(who, Lines.ШАХТА_РАМКА, this)) {
               this.сказано.add(ключ);
               return;
            }
         }
      }

      if (who.met().встреч(Lines.ШАХТА_КРИКУН) == 0) {
         List<BlockPos> крикун = видные(мир, who, this.обзор.крикуны(), 1);
         if (!крикун.isEmpty()) {
            who.смотретьПокаГоворит(Vec3d.ofCenter((Vec3i)крикун.get(0)), this);
            if (Remark.сказать(who, Lines.ШАХТА_КРИКУН, this)) {
               who.met().встретил(Lines.ШАХТА_КРИКУН);
               return;
            }
         }
      }

      for(BlockPos камень : видные(мир, who, this.обзор.обсидиан(), 3)) {
         StructureStart портал = постройка(мир, камень, StructureTags.field_37048);
         if (портал != null && !this.сказано.contains("p:" + ключ(портал))) {
            who.смотретьПокаГоворит(Vec3d.ofCenter(камень), this);
            if (Remark.сказать(who, Lines.ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ, this)) {
               this.сказано.add("p:" + ключ(портал));
               return;
            }
         }
      }

      PlayerEntity тыЛава = ПодЗемлёй.ты(who);
      if (сейчас - this.лаваВ >= 3600L && тыЛава != null && (double)тыЛава.distanceTo(who) <= (double)8.0F && тыЛава.isOnGround() && обрыв(мир, тыЛава.getBlockPos()) != null) {
         BlockPos лава = лаваВнизу(мир, тыЛава.getBlockPos(), тыЛава.getEyePos(), тыЛава);
         if (лава == null) {
            лава = лаваВнизу(мир, who.getBlockPos(), who.getEyePos(), who);
         }

         if (лава != null) {
            who.смотретьПокаГоворит(Vec3d.ofCenter(лава), this);
            if (Remark.сказать(who, Lines.ШАХТА_КАНЬОН_ЛАВА, this)) {
               this.лаваВ = сейчас;
            }
         }
      }

   }

   private static Vec3d середина(List<BlockPos> что) {
      double x = (double)0.0F;
      double y = (double)0.0F;
      double z = (double)0.0F;

      for(BlockPos р : что) {
         x += (double)р.getX() + (double)0.5F;
         y += (double)р.getY() + (double)0.5F;
         z += (double)р.getZ() + (double)0.5F;
      }

      return new Vec3d(x / (double)что.size(), y / (double)что.size(), z / (double)что.size());
   }

   public static String чейСпавнер(World мир, BlockPos где) {
      BlockEntity var3 = мир.getBlockEntity(где);
      if (var3 instanceof MobSpawnerBlockEntity с) {
         return чей(с);
      } else {
         return null;
      }
   }

   static String чей(MobSpawnerBlockEntity с) {
      NbtCompound т = с.getLogic().writeNbt(new NbtCompound());
      String id = т.getCompound("SpawnData").getCompound("entity").getString("id");
      return id.isEmpty() ? null : id;
   }

   static boolean темничный(String чей) {
      return "minecraft:zombie".equals(чей) || "minecraft:skeleton".equals(чей) || "minecraft:spider".equals(чей);
   }

   private boolean проСпавнер(BoryaEntity who, BlockPos где, String чей) {
      String var10000;
      if (чей == null) {
         var10000 = null;
      } else {
         switch (чей) {
            case "minecraft:zombie" -> var10000 = "зомби";
            case "minecraft:skeleton" -> var10000 = "скелет";
            case "minecraft:spider" -> var10000 = "паук";
            default -> var10000 = null;
         }
      }

      String метка = var10000;
      who.смотретьПокаГоворит(Vec3d.ofCenter(где), this);
      boolean сказал = "minecraft:cave_spider".equals(чей) ? Remark.сказать(who, Lines.ШАХТА_СПАВНЕР_ПАУКОВ, this) : метка != null && Remark.сказать(who, Lines.ШАХТА_СПАВНЕР, this, Set.of(метка), Set.of(метка));
      McFriend.LOGGER.info("Боря: спавнер {} ({}) — {}", new Object[]{где.toShortString(), чей, сказал ? "сказал" : "фраз нет, молчу"});
      return сказал;
   }

   private void факел(ServerWorld мир, BoryaEntity who) {
      if (who.met().встреч(Lines.ШАХТА_ФАКЕЛ) <= 0 && ПодЗемлёй.ты(who) != null) {
         BlockPos лезут = this.лезут(мир, who);
         if (лезут != null) {
            who.смотретьПокаГоворит(Vec3d.ofCenter(лезут), this);
            if (Remark.сказать(who, Lines.ШАХТА_ФАКЕЛ, this)) {
               who.met().встретил(Lines.ШАХТА_ФАКЕЛ);
               McFriend.LOGGER.info("Боря: из спавнера {} лезут — про факел", лезут.toShortString());
            }

         }
      }
   }

   private BlockPos лезут(ServerWorld мир, BoryaEntity who) {
      for(Map.Entry<Long, String> е : this.спавнеры.entrySet()) {
         BlockPos где = BlockPos.fromLong((Long)е.getKey());
         if (!(где.getSquaredDistance(who.getBlockPos()) > (double)256.0F) && мир.getBlockState(где).isOf(Blocks.field_10260) && !мир.getEntitiesByClass(MobEntity.class, (new Box(где)).expand((double)4.0F), (м) -> м.isAlive() && м instanceof Monster && м.age < 60).isEmpty()) {
            return где;
         }
      }

      return null;
   }

   private List<Vec3d> линияРельсов(ServerWorld мир, BoryaEntity who) {
      List<BlockPos> видно = видные(мир, who, this.обзор.рельсы(), 1);
      if (видно.isEmpty()) {
         return List.of();
      } else {
         List<BlockPos> путь = new ArrayList();
         Set<BlockPos> было = new HashSet();
         BlockPos сейчас = (BlockPos)видно.get(0);

         BlockPos дальше;
         for(Vec3d глаза = who.getEyePos(); сейчас != null && путь.size() < 16; сейчас = дальше) {
            путь.add(сейчас);
            было.add(сейчас);
            дальше = null;
            double дальшеОт = (double)-1.0F;

            for(Direction d : net.minecraft.util.math.Direction.Type.field_11062) {
               for(int dy = -1; dy <= 1; ++dy) {
                  BlockPos р = сейчас.method_10093(d).up(dy);
                  if (!было.contains(р) && мир.getBlockState(р).isIn(BlockTags.field_15463) && видно(мир, who, глаза, р)) {
                     double от = Vec3d.ofCenter(р).squaredDistanceTo(глаза);
                     if (от > дальшеОт) {
                        дальшеОт = от;
                        дальше = р;
                     }
                  }
               }
            }
         }

         List<Vec3d> точки = new ArrayList();

         for(BlockPos р : путь) {
            точки.add(Vec3d.ofBottomCenter(р).add((double)0.0F, 0.1, (double)0.0F));
         }

         return точки;
      }
   }

   private void вестиПоРельсам(BoryaEntity who) {
      if (this.линия != null) {
         if (!who.bubble().моя(this) && who.bubble().чья() != this) {
            this.линия = null;
         } else if (who.bubble().чья() == this) {
            this.поЛинии += (double)0.125F;
            int n = this.линия.size();
            double круг = (double)(n - 1) * (double)2.0F;
            double т = this.поЛинии % круг;
            double где = т <= (double)(n - 1) ? т : круг - т;
            int i = (int)Math.floor(где);
            Vec3d а = (Vec3d)this.линия.get(Math.min(i, n - 1));
            Vec3d б = (Vec3d)this.линия.get(Math.min(i + 1, n - 1));
            who.смотретьДальше(а.lerp(б, где - (double)i), this);
         }
      }
   }

   private void паутина(BoryaEntity who, long сейчас) {
      if (сейчас - this.паутинаВ >= 2400L && ПодЗемлёй.ты(who) != null) {
         BlockPos ноги = who.getBlockPos();
         if (who.getWorld().getBlockState(ноги).isOf(Blocks.field_10343) || who.getWorld().getBlockState(ноги.up()).isOf(Blocks.field_10343)) {
            if (Remark.сказать(who, Lines.ШАХТА_ПАУТИНА, this)) {
               this.паутинаВ = сейчас;
               McFriend.LOGGER.info("Боря: застрял в паутине");
            }

         }
      }
   }

   private void испытанияИХранилища(ServerWorld мир, BoryaEntity who) {
      if (ПодЗемлёй.ты(who) != null) {
         for(BlockPos где : this.обзор.испытания()) {
            BlockState s = мир.getBlockState(где);
            if (s.isOf(Blocks.field_47336)) {
               TrialSpawnerState стало = (TrialSpawnerState)s.get(TrialSpawnerBlock.TRIAL_SPAWNER_STATE);
               TrialSpawnerState было = (TrialSpawnerState)this.испытания.put(где.asLong(), стало);
               if (было != стало && стало == TrialSpawnerState.field_47385) {
                  who.смотретьПокаГоворит(Vec3d.ofCenter(где), this);
                  Remark.сказать(who, Lines.ШАХТА_ИСПЫТАНИЕ, this);
                  McFriend.LOGGER.info("Боря: испытательный спавнер {} ожил", где.toShortString());
                  return;
               }
            }
         }

         for(BlockPos где : this.обзор.хранилища()) {
            BlockState s = мир.getBlockState(где);
            if (s.isOf(Blocks.field_48851)) {
               VaultState стало = (VaultState)s.get(VaultBlock.VAULT_STATE);
               VaultState было = (VaultState)this.хранилища.put(где.asLong(), стало);
               if (было != null && было != стало && стало == VaultState.field_48901) {
                  who.смотретьПокаГоворит(Vec3d.ofCenter(где), this);
                  Remark.сказать(who, Lines.ШАХТА_ХРАНИЛИЩЕ, this);
                  McFriend.LOGGER.info("Боря: хранилище {} открылось ключом", где.toShortString());
                  return;
               }
            }
         }

      }
   }

   public boolean звенеть(BoryaEntity who) {
      if (this.жеодуВидел && who.met().встреч(Lines.ШАХТА_ЖЕОДА) <= 0 && who.isOnGround()) {
         BlockState под = who.getWorld().getBlockState(who.getBlockPos().method_10074());
         return под.isOf(Blocks.field_27159) || под.isOf(Blocks.field_27160);
      } else {
         return false;
      }
   }

   public boolean играть(BoryaEntity who) {
      boolean var10000;
      if (who.met().встреч(Lines.ШАХТА_ЖЕОДА) > 0 && this.тыУЖеоды(who) && !this.обзор.кристаллы().isEmpty()) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (!видные(мир, who, this.обзор.кристаллы(), 1).isEmpty()) {
               var10000 = true;
               return var10000;
            }
         }
      }

      var10000 = false;
      return var10000;
   }

   public boolean тыУЖеоды(BoryaEntity who) {
      PlayerEntity ты = ПодЗемлёй.ты(who);
      if (ты == null) {
         return false;
      } else {
         for(List<BlockPos> что : List.of(this.обзор.кристаллы(), this.обзор.аметист())) {
            for(BlockPos к : что) {
               if (Vec3d.ofCenter(к).distanceTo(ты.getPos()) <= (double)6.0F) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   static boolean вЖеоде(ServerWorld мир, BoryaEntity who) {
      BlockPos ноги = who.getBlockPos();
      if (!блокЖеоды(мир.getBlockState(ноги.method_10074())) && !блокЖеоды(мир.getBlockState(ноги))) {
         BlockPos голова = ноги.up();
         int стен = 0;

         for(Direction d : Direction.values()) {
            for(int i = 1; i <= 5; ++i) {
               BlockState s = мир.getBlockState(голова.method_10079(d, i));
               if (!s.isAir()) {
                  if (блокЖеоды(s)) {
                     ++стен;
                  }
                  break;
               }
            }
         }

         return стен >= 4;
      } else {
         return true;
      }
   }

   static boolean блокЖеоды(BlockState s) {
      return s.isOf(Blocks.field_27159) || s.isOf(Blocks.field_27160) || s.isOf(Blocks.field_27114) || s.isOf(Blocks.field_29032) || кристалл(s);
   }

   public List<BlockPos> кристаллы(BoryaEntity who) {
      World var3 = who.getWorld();
      List var10000;
      if (var3 instanceof ServerWorld мир) {
         var10000 = видные(мир, who, this.обзор.кристаллы(), 6);
      } else {
         var10000 = List.of();
      }

      return var10000;
   }

   public List<BlockPos> аметист() {
      return this.обзор.аметист();
   }

   public static boolean заметил(BoryaEntity who, MobEntity м, Object чья) {
      Identifier вид = м instanceof SlimeEntity && !(м instanceof MagmaCubeEntity) ? Lines.ШАХТА_СЛИЗЕНЬ : (м.getType() == EntityType.field_47244 ? Lines.ШАХТА_БРИЗ : (м.getType() == EntityType.field_38095 ? Lines.ШАХТА_ВАРДЕН : null));
      if (вид == null) {
         return false;
      } else {
         long сейчас = who.getWorld().getTime();
         if (Lines.ШАХТА_ВАРДЕН.equals(вид)) {
            if (сейчас - who.постройки().варденВ >= 200L && Remark.сказать(who, вид, чья)) {
               who.постройки().варденВ = сейчас;
               McFriend.LOGGER.info("Боря: Варден — «уходим»");
            }

            who.подЗемлёй().сказалПро(м);
            return true;
         } else if (who.met().встреч(вид) > 0) {
            return false;
         } else if (Remark.сказать(who, вид, (Object)null)) {
            who.met().встретил(вид);
            who.подЗемлёй().сказалПро(м);
            McFriend.LOGGER.info("Боря: {} впервые", вид.getPath());
            return true;
         } else {
            return false;
         }
      }
   }

   void спавнерСломан(BoryaEntity who, BlockPos где, String чей) {
      this.спавнеры.remove(где.asLong());
      World var5 = who.getWorld();
      if (var5 instanceof ServerWorld мир) {
         if (темничный(чей) && постройка(мир, где, StructureTags.field_37046) == null && постройка(мир, где, StructureKeys.field_37178) == null) {
            this.темницы.add(где.asLong());
         }
      }

      if (ПодЗемлёй.ты(who) != null && Remark.сказать(who, Lines.ШАХТА_СПАВНЕР_СЛОМАН, this)) {
         McFriend.LOGGER.info("Боря: ты сломал спавнер {} ({}) — рад", где.toShortString(), чей);
      }

   }

   void чешуйница(BoryaEntity who) {
      if (who.met().встреч(Lines.ШАХТА_ЧЕШУЙНИЦА) == 0 && ПодЗемлёй.ты(who) != null && Remark.сказать(who, Lines.ШАХТА_ЧЕШУЙНИЦА, this)) {
         who.met().встретил(Lines.ШАХТА_ЧЕШУЙНИЦА);
         McFriend.LOGGER.info("Боря: чешуйница из камня в крепости");
      }

   }

   void портал(BoryaEntity who, boolean край, BlockPos где) {
      if (ПодЗемлёй.ты(who) != null) {
         who.смотретьПокаГоворит(Vec3d.ofCenter(где), this);
         boolean дом = who.дом().дом() != null;
         boolean сказал = край ? Remark.сказать(who, Lines.ШАХТА_ПОРТАЛ_КРАЙ, this, дом ? Set.of("дом") : Set.of()) : Remark.сказать(who, Lines.ШАХТА_ПОРТАЛ_АД, this);
         McFriend.LOGGER.info("Боря: портал {} открылся у {} — {}", new Object[]{край ? "в Край" : "в ад", где.toShortString(), сказал ? "сказал" : "не сказал"});
      }
   }

   public static void подключить() {
      PlayerBlockBreakEvents.AFTER.register((PlayerBlockBreakEvents.After)(мир, ты, где, что, блок) -> {
         if (мир instanceof ServerWorld сервер) {
            if (!ты.isSpectator()) {
               if (что.isOf(Blocks.field_10260)) {
                  String var10000;
                  if (блок instanceof MobSpawnerBlockEntity) {
                     MobSpawnerBlockEntity с = (MobSpawnerBlockEntity)блок;
                     var10000 = чей(с);
                  } else {
                     var10000 = null;
                  }

                  String чей = var10000;

                  for(BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, (new Box(где)).expand((double)24.0F))) {
                     боря.постройки().спавнерСломан(боря, где, чей);
                  }
               }

               if (что.getBlock() instanceof InfestedBlock && постройка(сервер, где, StructureKeys.field_37178) != null) {
                  for(BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, (new Box(где)).expand((double)16.0F))) {
                     боря.постройки().чешуйница(боря);
                  }
               }

               return;
            }
         }

      });
      UseBlockCallback.EVENT.register((UseBlockCallback)(ты, мир, рука, удар) -> {
         if (!мир.isClient && мир instanceof ServerWorld сервер) {
            if (!ты.isSpectator()) {
               ItemStack вРуке = ты.getStackInHand(рука);
               BlockPos где = удар.getBlockPos();
               BlockState s = мир.getBlockState(где);
               if (s.isOf(Blocks.field_10398) && вРуке.isOf(Items.field_8449) && !(Boolean)s.get(EndPortalFrameBlock.EYE)) {
                  ЖДЁМ.add(new Ждём(сервер, где, true, сервер.getTime() + 5L));
               } else if (вРуке.isOf(Items.field_8884) || вРуке.isOf(Items.field_8814)) {
                  ЖДЁМ.add(new Ждём(сервер, где.method_10093(удар.getSide()), false, сервер.getTime() + 5L));
               }

               return ActionResult.field_5811;
            }
         }

         return ActionResult.field_5811;
      });
      UseEntityCallback.EVENT.register((UseEntityCallback)(ты, мир, рука, кто, удар) -> {
         if (!мир.isClient && кто.getType() == EntityType.field_6126) {
            ТРОНУТЫ.add(кто.getUuid());
         }

         return ActionResult.field_5811;
      });
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(ты, мир, рука, кто, удар) -> {
         if (!мир.isClient && кто.getType() == EntityType.field_6126) {
            ТРОНУТЫ.add(кто.getUuid());
         }

         return ActionResult.field_5811;
      });
      ServerTickEvents.END_SERVER_TICK.register((ServerTickEvents.EndTick)(сервер) -> {
         if (!ЖДЁМ.isEmpty()) {
            for(Ждём ж : List.copyOf(ЖДЁМ)) {
               BlockPos портал = найтиПортал(ж.мир(), ж.где(), ж.край());
               if (портал != null) {
                  ЖДЁМ.remove(ж);

                  for(BoryaEntity боря : ж.мир().getNonSpectatingEntities(BoryaEntity.class, (new Box(портал)).expand((double)32.0F))) {
                     боря.постройки().портал(боря, ж.край(), портал);
                  }
               } else if (ж.мир().getTime() > ж.до()) {
                  ЖДЁМ.remove(ж);
               }
            }

         }
      });
   }

   private static BlockPos найтиПортал(ServerWorld мир, BlockPos где, boolean край) {
      int r = край ? 3 : 2;
      Iterator var4 = BlockPos.iterate(где.method_10069(-r, -r, -r), где.method_10069(r, r, r)).iterator();

      BlockPos р;
      while(true) {
         if (!var4.hasNext()) {
            return null;
         }

         р = (BlockPos)var4.next();
         BlockState s = мир.getBlockState(р);
         if (край) {
            if (s.isOf(Blocks.field_10027)) {
               break;
            }
         } else if (s.isOf(Blocks.field_10316)) {
            break;
         }
      }

      return р.toImmutable();
   }

   public static boolean уСпавнера(BoryaEntity who, BlockPos место) {
      for(long к : who.постройки().спавнеры.keySet()) {
         BlockPos где = BlockPos.fromLong(к);
         if (Vec3d.ofCenter(где).distanceTo(Vec3d.ofBottomCenter(место)) < (double)5.0F && who.getWorld().getBlockState(где).isOf(Blocks.field_10260)) {
            return true;
         }
      }

      return false;
   }

   public void save(NbtCompound tag) {
      NbtCompound моё = new NbtCompound();
      NbtList сказано = new NbtList();

      for(String с : this.сказано) {
         сказано.add(NbtString.of(с));
      }

      моё.put("сказано", сказано);
      NbtList спавнеры = new NbtList();

      for(Map.Entry<Long, String> е : this.спавнеры.entrySet()) {
         NbtCompound с = new NbtCompound();
         с.putLong("где", (Long)е.getKey());
         с.putString("чей", (String)е.getValue());
         спавнеры.add(с);
      }

      моё.put("спавнеры", спавнеры);
      моё.putLongArray("темницы", this.темницы.stream().mapToLong(Long::longValue).toArray());
      моё.putBoolean("жеодуВидел", this.жеодуВидел);
      tag.put("mcfriend_постройки", моё);
   }

   public void load(NbtCompound tag) {
      if (tag.contains("mcfriend_постройки")) {
         NbtCompound моё = tag.getCompound("mcfriend_постройки");
         this.сказано.clear();

         for(NbtElement с : моё.getList("сказано", 8)) {
            this.сказано.add(с.asString());
         }

         this.спавнеры.clear();

         for(NbtElement т : моё.getList("спавнеры", 10)) {
            NbtCompound с = (NbtCompound)т;
            this.спавнеры.put(с.getLong("где"), с.getString("чей"));
         }

         this.темницы.clear();

         for(long к : моё.getLongArray("темницы")) {
            this.темницы.add(к);
         }

         this.жеодуВидел = моё.getBoolean("жеодуВидел");
      }
   }

   public void забыть() {
      this.сказано.clear();
      this.спавнеры.clear();
      this.темницы.clear();
      this.жеодуВидел = false;
      this.вошёл.clear();
      this.паутинаВ = -4611686018427387904L;
      this.лаваВ = -4611686018427387904L;
      this.варденВ = -4611686018427387904L;
   }

   public String обзорСтрокой() {
      Обзор о = this.обзор;
      int var10000 = о.спавнеры().size();
      return "спавнеров " + var10000 + ", рельсов " + о.рельсы().size() + ", подпорок " + о.подпорки().size() + ", паутины " + о.паутина().size() + ", полок " + о.полки().size() + ", рамок " + о.рамки().size() + ", крикунов " + о.крикуны().size() + ", кристаллов " + о.кристаллы().size() + ", аметиста " + о.аметист().size() + ", костей " + о.кости().size() + ", обсидиана " + о.обсидиан().size() + ", скалка " + о.скалк().size() + (this.тьма ? ", тьма" : "");
   }

   static record Обзор(List<BlockPos> спавнеры, List<BlockPos> рельсы, List<BlockPos> подпорки, List<BlockPos> паутина, List<BlockPos> полки, List<BlockPos> рамки, List<BlockPos> крикуны, List<BlockPos> испытания, List<BlockPos> хранилища, List<BlockPos> кристаллы, List<BlockPos> аметист, List<BlockPos> кости, List<BlockPos> обсидиан, List<BlockPos> скалк, List<BlockPos> мох, List<BlockPos> залы) {
      static final Обзор ПУСТО = new Обзор(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
   }

   private static record Ждём(ServerWorld мир, BlockPos где, boolean край, long до) {
   }
}
