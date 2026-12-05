package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;

public final class ЗапасБлоков {
   public static final int ПОЛНО = 128;
   public static final int МАЛО = 16;
   public static final int СТАК = 64;
   public static boolean наСтенде = Boolean.getBoolean("mcfriend.blocks.stand");
   private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
   static final double ДОМ = (double)32.0F;
   static final double ИСКАТЬ_ДО = (double)64.0F;
   static final int ПРЕДЕЛ_ДОМА = 8;
   static final int РАДИУС_С = 2;
   static final int ПРЕДЕЛ_РЯДОМ = 5;
   static final int ТЫ_СТОИШЬ = 60;
   static final double ТЫ_РЯДОМ = (double)6.0F;
   static final double ТЫ_СДВИНУЛСЯ = (double)1.0F;
   static final long ДНЁМ_ДО = 11000L;
   static final long ЗАКАТ = 11500L;
   static final int ИСКАТЬ_СНОВА = 1200;
   static final int ГОДНЫХ_У_МЕСТА = 15;
   static final int ГОДНЫХ_РЯДОМ = 4;
   static final int РЯДОМ_СКАЗАТЬ_СНОВА = 600;
   private boolean нужда;
   private Яма место;
   private boolean переехало;
   private boolean сказалУход;
   private boolean негде;
   private boolean неясно;
   private long искалВ = -1200L;
   private final List<BlockPos> плохие = new ArrayList();
   private boolean просил;
   private BoryaEntity.Подобрал виделПодарок;
   private PlayerEntity тыБлизко;
   private Vec3d тыГде;
   private long тыСтоишьС;
   private boolean рядом;
   private boolean уВхода;
   private boolean тут;
   private Vec3d тутПустоГде;
   private long тутВ = -1L;
   private BlockPos тутГде;
   private long тутИскалВ;
   private Vec3d рядомПустоГде;
   private long рядомСказалВ = -600L;
   private long отпустилВ;
   private boolean отпущен;
   private Яма ямаУВхода;
   private BlockPos входЯмы;
   private long искалУВходаВ = -1200L;
   static final long ТУТ_МЕЖДУ = 400L;
   private static final int[][] СОСЕДИ_ТУТ = new int[][]{{5, 0}, {-5, 0}, {0, 5}, {0, -5}, {4, 4}, {4, -4}, {-4, 4}, {-4, -4}};
   static final int ОБХОД = 60000;

   static boolean выключен() {
      return СТЕНД && !наСтенде;
   }

   public static int всего(BoryaEntity who) {
      Inventory var2 = who.bag();
      if (var2 instanceof МешокБори мешок) {
         ItemStack var3 = who.getMainHandStack();
         return мешок.блоковВЯчейке() + мешок.блоковВМешке() + (МешокБори.блок(var3) ? var3.getCount() : 0);
      } else {
         return 0;
      }
   }

   public boolean нужда() {
      return this.нужда;
   }

   public float доляВОкне(BoryaEntity who) {
      return this.нужда ? Math.min(1.0F, (float)всего(who) / 128.0F) : -1.0F;
   }

   boolean можноРядом() {
      return this.рядом;
   }

   boolean можноУВхода() {
      return this.уВхода;
   }

   boolean отпущен() {
      return this.отпущен;
   }

   boolean можноТут() {
      return this.тут;
   }

   boolean держитТут(long сейчас) {
      return this.отпущен && this.нужда && this.тутВ >= 0L && сейчас - this.тутВ <= 400L;
   }

   void тутПусто(BoryaEntity who) {
      this.тутПустоГде = who.getPos();
      this.тут = false;
   }

   public void отпустил() {
      this.отпущен = true;
      this.отпустилВ = 0L;
      this.тутВ = -1L;
      McFriend.LOGGER.info("Боря: блоки — ты отпустил: не в походе, рядом с тобой не копаю");
   }

   PlayerEntity тыБлизко() {
      return this.тыБлизко;
   }

   Яма место() {
      return this.место;
   }

   boolean переехало() {
      return this.переехало;
   }

   boolean сказалУход() {
      return this.сказалУход;
   }

   void сказалУход(boolean было) {
      this.сказалУход = было;
      this.переехало = false;
   }

   void рядомПусто() {
      this.рядомПустоГде = this.тыГде;
      this.рядом = false;
   }

   boolean рядомСказать(long сейчас) {
      if (сейчас - this.рядомСказалВ < 600L) {
         return false;
      } else {
         this.рядомСказалВ = сейчас;
         return true;
      }
   }

   void плохоеМесто() {
      if (this.место != null) {
         this.плохие.add(this.место.центр);
         McFriend.LOGGER.info("Боря: блоки — до места {} не дойти, ищу другое", this.место.центр.toShortString());
         this.место = null;
         this.искалВ = -1200L;
      }

   }

   void плохоеУВхода() {
      if (this.ямаУВхода != null) {
         this.плохие.add(this.ямаУВхода.центр);
         McFriend.LOGGER.info("Боря: блоки — у входа место {} не выходит, ищу другое", this.ямаУВхода.центр.toShortString());
         this.ямаУВхода = null;
         this.искалУВходаВ = -1200L;
      }

   }

   public void тик(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (выключен()) {
            if (who.age % 10 == 0) {
               Inventory var10 = who.bag();
               if (var10 instanceof МешокБори) {
                  МешокБори мешок = (МешокБори)var10;
                  мешок.добратьБлоки();
               }
            }

            this.нужда = false;
            this.рядом = false;
            this.уВхода = false;
            this.тут = false;
         } else {
            BoryaEntity.Подобрал п = who.подобрал();
            if (п != null && п != this.виделПодарок) {
               this.виделПодарок = п;
               this.подарок(who, п);
            }

            if (who.age % 10 == 0) {
               Inventory var5 = who.bag();
               if (var5 instanceof МешокБори) {
                  МешокБори мешок = (МешокБори)var5;
                  мешок.добратьБлоки();
               }

               int всего = всего(who);
               if (всего < 16 && !this.нужда) {
                  this.нужда = true;
                  McFriend.LOGGER.info("Боря: блоки — осталось {}, нужны", всего);
               }

               if (всего >= 128 && this.нужда) {
                  this.нужда = false;
                  this.сказалУход = false;
                  McFriend.LOGGER.info("Боря: блоки — полно, {}", всего);
               }

               if (всего >= 16) {
                  this.просил = false;
               }

               if (this.отпущен && this.отпустилВ == 0L) {
                  this.отпустилВ = мир.getTime();
               }

               if (this.отпущен && (who.switched("ходить за мной") || who.tasks().current() instanceof Follow) && мир.getTime() - this.отпустилВ > 40L) {
                  this.отпущен = false;
                  McFriend.LOGGER.info("Боря: блоки — снова за тобой: поход");
               }

               if (!who.шахта().ждётУВхода(who)) {
                  this.ямаУВхода = null;
                  this.входЯмы = null;
               }

               long сейчас = мир.getTime();
               this.тыСтоишь(мир, who, сейчас);
               this.рядом = this.считатьРядом(мир, who, сейчас);
               this.уВхода = this.считатьУВхода(мир, who);
               this.тут = this.считатьТут(мир, who);
               if (this.тут || Блоки.копаетТут(who)) {
                  this.тутВ = сейчас;
               }

               this.попросить(мир, who);
            }
         }
      }
   }

   private boolean считатьТут(ServerWorld мир, BoryaEntity who) {
      if (this.нужда && this.отпущен && !this.уСвоегоДома(who) && !who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.вОбмороке()) {
         if (днём(мир) && !Sleep.тыЛёг(мир, who) && !(who.meters().value("энергия") < (double)5.0F) && (!мир.isRaining() || !мир.hasRain(who.getBlockPos().up()))) {
            Task дело = who.tasks().current();
            if (дело != null && !(дело instanceof NothingToDo) && !(дело instanceof Блоки)) {
               return false;
            } else {
               BlockPos ноги = who.getBlockPos();
               if (this.можноТутГде(мир, who, ноги)) {
                  this.тутГде = ноги;
                  return true;
               } else {
                  long сейчас = мир.getTime();
                  if (сейчас - this.тутИскалВ < 20L) {
                     return false;
                  } else {
                     this.тутИскалВ = сейчас;

                     for(int[] с : СОСЕДИ_ТУТ) {
                        int x = ноги.getX() + с[0];
                        int z = ноги.getZ() + с[1];
                        BlockPos где = new BlockPos(x, мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, x, z), z);
                        if (Math.abs(где.getY() - ноги.getY()) <= 3 && this.можноТутГде(мир, who, где)) {
                           this.тутГде = где;
                           return true;
                        }
                     }

                     return false;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean можноТутГде(ServerWorld мир, BoryaEntity who, BlockPos где) {
      if (this.тутПустоГде != null && Vec3d.ofBottomCenter(где).distanceTo(this.тутПустоГде) < (double)3.0F) {
         return false;
      } else {
         return ЗапасБлоков.Яма.рядом(мир, где).годных(мир, who.дом().дом(), (PlayerEntity)null, 4) >= 4;
      }
   }

   BlockPos тутГде() {
      return this.тутГде;
   }

   private void тыСтоишь(ServerWorld мир, BoryaEntity who, long сейчас) {
      PlayerEntity ты = мир.getClosestPlayer(who, (double)8.0F);
      if (ты != null && !ты.isSpectator()) {
         if (ты != this.тыБлизко || this.тыГде == null || ты.getPos().distanceTo(this.тыГде) > (double)1.0F) {
            this.тыБлизко = ты;
            this.тыГде = ты.getPos();
            this.тыСтоишьС = сейчас;
         }

      } else {
         this.тыБлизко = null;
         this.тыГде = null;
      }
   }

   private boolean считатьРядом(ServerWorld мир, BoryaEntity who, long сейчас) {
      if (this.нужда && !this.отпущен && this.тыБлизко != null && сейчас - this.тыСтоишьС >= 60L && this.тыГде != this.рядомПустоГде) {
         if (!who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.вОбмороке() && !this.уСвоегоДома(who) && !((double)who.distanceTo(this.тыБлизко) > (double)6.0F)) {
            if (днём(мир) && !Sleep.тыЛёг(мир, who) && !(who.meters().value("энергия") < (double)5.0F) && (!мир.isRaining() || !мир.hasRain(this.тыБлизко.getBlockPos().up()))) {
               Task дело = who.tasks().current();
               if (дело != null && !(дело instanceof NothingToDo) && !(дело instanceof Блоки)) {
                  if (!(дело instanceof Follow)) {
                     return false;
                  }

                  Follow за = (Follow)дело;
                  if (!за.стоитРядом(who)) {
                     return false;
                  }
               }

               return ЗапасБлоков.Яма.рядом(мир, this.тыБлизко.getBlockPos()).годных(мир, who.дом().дом(), this.тыБлизко, 4) >= 4;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean считатьУВхода(ServerWorld мир, BoryaEntity who) {
      Task дело = who.tasks().current();
      if (this.нужда && (дело instanceof УВхода || дело instanceof Блоки) && who.шахта().ждётУВхода(who) && !who.isTouchingWater()) {
         if (днём(мир) && !(who.meters().value("энергия") < (double)5.0F) && (!мир.isRaining() || !мир.hasRain(who.getBlockPos().up()))) {
            return this.ямаУВхода(мир, who) != null;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   Яма ямаУВхода(ServerWorld мир, BoryaEntity who) {
      BlockPos вход = who.шахта().вход();
      if (вход == null) {
         return null;
      } else if (this.ямаУВхода != null && вход.equals(this.входЯмы) && !this.ямаУВхода.кончилось) {
         return this.ямаУВхода;
      } else {
         long сейчас = мир.getTime();
         if (сейчас - this.искалУВходаВ < 1200L) {
            return null;
         } else {
            this.искалУВходаВ = сейчас;
            this.ямаУВхода = null;
            BlockPos ц = this.найтиМесто(мир, who, who.дом().дом(), вход);
            if (ц == null) {
               Яма тут = ЗапасБлоков.Яма.уНог(мир, who.getBlockPos(), 8, 2, 2);
               if (тут.годных(мир, who.дом().дом(), (PlayerEntity)null, 4) >= 4) {
                  this.ямаУВхода = тут;
                  this.входЯмы = вход.toImmutable();
                  McFriend.LOGGER.info("Боря: блоки — у входа {} места нет, копаю ямой вокруг себя", вход.toShortString());
                  return this.ямаУВхода;
               }
            }

            if (ц == null) {
               if (this.неясно) {
                  this.искалУВходаВ = сейчас - 1200L + 200L;
                  McFriend.LOGGER.info("Боря: блоки — у входа {} не понял, куда дойду, жду", вход.toShortString());
               } else {
                  McFriend.LOGGER.info("Боря: блоки — у входа {} земли до {} блоков нет", вход.toShortString(), 64);
               }

               return null;
            } else {
               this.ямаУВхода = ЗапасБлоков.Яма.снять(мир, ц, 8, 2, 2);
               this.входЯмы = вход.toImmutable();
               McFriend.LOGGER.info("Боря: блоки — место у входа в шахту {}, от входа {} бл", ц.toShortString(), String.format("%.0f", Math.hypot((double)(ц.getX() - вход.getX()), (double)(ц.getZ() - вход.getZ()))));
               return this.ямаУВхода;
            }
         }
      }
   }

   private void попросить(ServerWorld мир, BoryaEntity who) {
      if (!this.просил && this.негде && всего(who) < 16 && !who.злится() && who.age % 40 == 0) {
         Task дело = who.tasks().current();
         if (дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof Follow) {
            PlayerEntity ты = мир.getClosestPlayer(who, (double)8.0F);
            if (ты instanceof ServerPlayerEntity && !ты.isSpectator() && who.canSee(ты)) {
               if (who.ответить(Lines.БЛОКИ_ДАЙ, ты)) {
                  this.просил = true;
                  McFriend.LOGGER.info("Боря: блоки — земли рядом нет, попросил у тебя");
               }

            }
         }
      }
   }

   private void подарок(BoryaEntity who, BoryaEntity.Подобрал п) {
      if (п.от() != null && МешокБори.блок(п.что())) {
         int до = всего(who) - п.что().getCount();
         if (ЗапасДерева.камняНеХватало(who, п, who.запасДерева().нужны())) {
            McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}: спасибо — за камень на вещи", new Object[]{п.что().getCount(), п.что().getItem(), до});
         } else {
            World var5 = who.getWorld();
            if (var5 instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)var5;
               if (who.запасЖелеза().каменьНаПечку(who, мир, п)) {
                  McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}: спасибо — за булыжник на печку", new Object[]{п.что().getCount(), п.что().getItem(), до});
                  return;
               }
            }

            if (до < 128) {
               who.ответить(Lines.БЛОКИ_СПАСИБО, п.от());
            } else if (до >= 192) {
               who.ответить(Lines.БЛОКИ_МНОГО, п.от());
            }

            McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}", new Object[]{п.что().getCount(), п.что().getItem(), до});
         }
      }
   }

   static boolean днём(ServerWorld мир) {
      long t = мир.getTimeOfDay() % 24000L;
      return t < 11000L || t >= 23460L;
   }

   static boolean закат(ServerWorld мир) {
      long t = мир.getTimeOfDay() % 24000L;
      return t >= 11500L && t < 23460L;
   }

   boolean уСвоегоДома(BoryaEntity who) {
      HomeMemory.Дом дом = who.дом().дом();
      if (дом == null) {
         return false;
      } else if (отКраяДома(дом, who.getX(), who.getZ()) <= (double)32.0F) {
         return true;
      } else {
         return this.место != null && Math.hypot(who.getX() - ((double)this.место.центр.getX() + (double)0.5F), who.getZ() - ((double)this.место.центр.getZ() + (double)0.5F)) <= (double)(this.место.радиус + 8);
      }
   }

   public static double отКраяДома(HomeMemory.Дом дом, double x, double z) {
      float[] xs = дом.углыX();
      float[] zs = дом.углыZ();
      int n = xs.length;
      if (n < 3) {
         return Math.hypot(x - дом.x(), z - дом.z());
      } else {
         boolean внутри = true;

         for(int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            if ((double)(xs[j] - xs[i]) * (z - (double)zs[i]) - (double)(zs[j] - zs[i]) * (x - (double)xs[i]) < -1.0E-9) {
               внутри = false;
               break;
            }
         }

         if (внутри) {
            return (double)0.0F;
         } else {
            double ближе = Double.MAX_VALUE;

            for(int i = 0; i < n; ++i) {
               int j = (i + 1) % n;
               double ax = (double)xs[i];
               double az = (double)zs[i];
               double bx = (double)xs[j];
               double bz = (double)zs[j];
               double dx = bx - ax;
               double dz = bz - az;
               double длина = dx * dx + dz * dz;
               double t = длина <= 1.0E-9 ? (double)0.0F : MathHelper.clamp(((x - ax) * dx + (z - az) * dz) / длина, (double)0.0F, (double)1.0F);
               ближе = Math.min(ближе, Math.hypot(x - (ax + t * dx), z - (az + t * dz)));
            }

            return ближе;
         }
      }
   }

   Яма место(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
      if (this.место != null) {
         if (отКраяДома(дом, (double)this.место.центр.getX() + (double)0.5F, (double)this.место.центр.getZ() + (double)0.5F) <= (double)32.0F) {
            McFriend.LOGGER.info("Боря: блоки — дом подрос, моё место {} теперь у дома, ищу новое", this.место.центр.toShortString());
            this.место = null;
            this.переехало = true;
            this.искалВ = -1200L;
         } else {
            if (!this.место.кончилось) {
               return this.место;
            }

            McFriend.LOGGER.info("Боря: блоки — место {} выкопано, ищу новое", this.место.центр.toShortString());
            this.место = null;
            this.искалВ = -1200L;
         }
      }

      long сейчас = мир.getTime();
      if (сейчас - this.искалВ < 1200L) {
         return null;
      } else {
         this.искалВ = сейчас;
         BlockPos ц = this.найтиМесто(мир, who, дом, (BlockPos)null);
         if (ц == null && this.неясно) {
            this.искалВ = сейчас - 1200L + 200L;
            return null;
         } else if (ц == null) {
            if (!this.негде) {
               McFriend.LOGGER.info("Боря: блоки — земли до {} блоков от дома нет", 64);
            }

            this.негде = true;
            return null;
         } else {
            this.негде = false;
            this.место = ЗапасБлоков.Яма.снять(мир, ц, 8, 2, 2);
            McFriend.LOGGER.info("Боря: блоки — место копать {}, от дома {} бл", ц.toShortString(), String.format("%.0f", отКраяДома(дом, (double)ц.getX() + (double)0.5F, (double)ц.getZ() + (double)0.5F)));
            return this.место;
         }
      }
   }

   private BlockPos найтиМесто(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом, BlockPos откуда) {
      this.неясно = false;
      BlockPos старт = null;
      if (дом != null && (BoryaBed.вДоме(дом, who.getBlockPos()) || отКраяДома(дом, who.getX(), who.getZ()) <= (double)0.0F)) {
         старт = заДверью(мир, who, дом);
         if (старт == null) {
            this.неясно = true;
            return null;
         }
      }

      double x0;
      double x1;
      double z0;
      double z1;
      if (откуда != null) {
         x0 = x1 = (double)откуда.getX();
         z0 = z1 = (double)откуда.getZ();
      } else {
         float[] xs = дом.углыX();
         float[] zs = дом.углыZ();
         x0 = дом.x() - (double)8.0F;
         x1 = дом.x() + (double)8.0F;
         z0 = дом.z() - (double)8.0F;
         z1 = дом.z() + (double)8.0F;

         for(int i = 0; i < xs.length; ++i) {
            x0 = Math.min(x0, (double)xs[i]);
            x1 = Math.max(x1, (double)xs[i]);
            z0 = Math.min(z0, (double)zs[i]);
            z1 = Math.max(z1, (double)zs[i]);
         }
      }

      int ox0 = MathHelper.floor(x0 - (double)64.0F - (double)8.0F);
      int ox1 = MathHelper.ceil(x1 + (double)64.0F + (double)8.0F);
      int oz0 = MathHelper.floor(z0 - (double)64.0F - (double)8.0F);
      int oz1 = MathHelper.ceil(z1 + (double)64.0F + (double)8.0F);
      LongOpenHashSet дойдёт = откуда != null ? null : обход(мир, who, дом, ox0, ox1, oz0, oz1, старт);
      if (дойдёт != null && дойдёт.size() < 100) {
         this.неясно = true;
         return null;
      } else {
         List<double[]> кандидаты = new ArrayList();

         for(int x = MathHelper.floor(x0 - (double)64.0F); x <= MathHelper.ceil(x1 + (double)64.0F); x += 4) {
            for(int z = MathHelper.floor(z0 - (double)64.0F); z <= MathHelper.ceil(z1 + (double)64.0F); z += 4) {
               double д = откуда != null ? Math.hypot((double)(x - откуда.getX()), (double)(z - откуда.getZ())) : отКраяДома(дом, (double)x + (double)0.5F, (double)z + (double)0.5F);
               boolean уДома = дом != null && (откуда == null ? д : отКраяДома(дом, (double)x + (double)0.5F, (double)z + (double)0.5F)) <= (double)35.0F;
               if (!уДома && !(д > (double)64.0F) && (дойдёт == null || дойдёт.contains(столб(x, z)))) {
                  boolean плохое = false;

                  for(BlockPos п : this.плохие) {
                     if (Math.abs(п.getX() - x) <= 8 && Math.abs(п.getZ() - z) <= 8) {
                        плохое = true;
                        break;
                     }
                  }

                  if (!плохое) {
                     кандидаты.add(new double[]{(double)x, (double)z, д});
                  }
               }
            }
         }

         кандидаты.sort((а, б) -> Double.compare(а[2], б[2]));
         Placed поставил = Placed.of(мир);
         BlockPos лучшее = null;
         double первоеД = (double)0.0F;
         int лучшийСклон = -1;
         int проверено = 0;

         for(double[] к : кандидаты) {
            if (лучшее != null && к[2] > первоеД + (double)8.0F) {
               break;
            }

            ++проверено;
            if (проверено > 120) {
               break;
            }

            int x = (int)к[0];
            int z = (int)к[1];
            BlockPos верх = new BlockPos(x, ЗапасБлоков.Яма.верхСтолба(мир, x, z), z);
            if (ЗапасБлоков.Яма.земля(мир.getBlockState(верх))) {
               int годных = 0;
               int низ = Integer.MAX_VALUE;
               int выс = Integer.MIN_VALUE;

               for(int dx = -2; dx <= 2; ++dx) {
                  for(int dz = -2; dz <= 2; ++dz) {
                     BlockPos клетка = new BlockPos(x + dx, ЗапасБлоков.Яма.верхСтолба(мир, x + dx, z + dz), z + dz);
                     if (ЗапасБлоков.Яма.можноКопать(мир, клетка, дом, (PlayerEntity)null)) {
                        ++годных;
                        низ = Math.min(низ, клетка.getY());
                        выс = Math.max(выс, клетка.getY());
                     }
                  }
               }

               if (годных >= 15 && !поставил.естьРядом(верх, 8)) {
                  int склон = выс - низ;
                  if (лучшее == null) {
                     первоеД = к[2];
                  }

                  if (лучшее == null || склон > лучшийСклон) {
                     лучшее = верх;
                     лучшийСклон = склон;
                  }
               }
            }
         }

         return лучшее;
      }
   }

   static BlockPos заДверью(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом) {
      float[] xs = дом.углыX();
      float[] zs = дом.углыZ();
      if (xs.length < 3) {
         return null;
      } else {
         int x0 = Integer.MAX_VALUE;
         int x1 = Integer.MIN_VALUE;
         int z0 = Integer.MAX_VALUE;
         int z1 = Integer.MIN_VALUE;

         for(int i = 0; i < xs.length; ++i) {
            x0 = Math.min(x0, MathHelper.floor(xs[i]));
            x1 = Math.max(x1, MathHelper.ceil(xs[i]));
            z0 = Math.min(z0, MathHelper.floor(zs[i]));
            z1 = Math.max(z1, MathHelper.ceil(zs[i]));
         }

         BlockPos дверь = null;
         BlockPos проём = null;
         double дверьБлиже = Double.MAX_VALUE;
         double проёмБлиже = Double.MAX_VALUE;

         for(int y = дом.низ() - 1; y <= дом.низ() + 2; ++y) {
            for(int x = x0 - 1; x <= x1 + 1; ++x) {
               for(int z = z0 - 1; z <= z1 + 1; ++z) {
                  BlockPos п = new BlockPos(x, y, z);
                  BlockState s = мир.getBlockState(п);
                  if (s.getBlock() instanceof DoorBlock && s.get(DoorBlock.HALF) == DoubleBlockHalf.field_12607) {
                     Direction к = (Direction)s.get(DoorBlock.FACING);

                     for(BlockPos у : new BlockPos[]{п.method_10093(к), п.method_10093(к.getOpposite())}) {
                        BlockPos ноги = снаружиВстать(мир, дом, у);
                        double д = ноги == null ? Double.MAX_VALUE : who.squaredDistanceTo(Vec3d.ofBottomCenter(ноги));
                        if (д < дверьБлиже) {
                           дверьБлиже = д;
                           дверь = ноги;
                        }
                     }
                  } else if (дверь == null && BoryaBed.вДоме(дом, п) && встать(мир, п)) {
                     for(Direction к : net.minecraft.util.math.Direction.Type.field_11062) {
                        BlockPos ноги = снаружиВстать(мир, дом, п.method_10093(к));
                        double д = ноги == null ? Double.MAX_VALUE : who.squaredDistanceTo(Vec3d.ofBottomCenter(ноги));
                        if (д < проёмБлиже) {
                           проёмБлиже = д;
                           проём = ноги;
                        }
                     }
                  }
               }
            }
         }

         BlockPos где = дверь != null ? дверь : проём;
         if (где != null) {
            McFriend.LOGGER.info("Боря: блоки — я в доме, место ищу от {} {}", дверь != null ? "двери" : "проёма", где.toShortString());
         }

         return где;
      }
   }

   private static BlockPos снаружиВстать(ServerWorld мир, HomeMemory.Дом дом, BlockPos у) {
      if (!BoryaBed.вДоме(дом, у) && !(отКраяДома(дом, (double)у.getX() + (double)0.5F, (double)у.getZ() + (double)0.5F) <= (double)0.0F)) {
         for(int вниз = 0; вниз <= 2; ++вниз) {
            BlockPos ноги = у.method_10087(вниз);
            if (встать(мир, ноги)) {
               return ноги;
            }

            if (!мир.getBlockState(ноги).getCollisionShape(мир, ноги).isEmpty()) {
               return null;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static boolean встать(ServerWorld мир, BlockPos ноги) {
      return мир.getBlockState(ноги).getCollisionShape(мир, ноги).isEmpty() && мир.getFluidState(ноги).isEmpty() && мир.getBlockState(ноги.up()).getCollisionShape(мир, ноги.up()).isEmpty() && !мир.getBlockState(ноги.method_10074()).getCollisionShape(мир, ноги.method_10074()).isEmpty();
   }

   private static long столб(int x, int z) {
      return (long)x << 32 | (long)z & 4294967295L;
   }

   private static LongOpenHashSet обход(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом, int x0, int x1, int z0, int z1, BlockPos старт) {
      LongOpenHashSet был = new LongOpenHashSet();
      ArrayDeque<int[]> очередь = new ArrayDeque();
      int sx = старт != null ? старт.getX() : who.getBlockX();
      int sz = старт != null ? старт.getZ() : who.getBlockZ();
      int sy = старт != null ? старт.getY() - 1 : MathHelper.floor(who.getY() + 0.01) - 1;
      был.add(столб(sx, sz));
      очередь.add(new int[]{sx, sz, sy});
      if (мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, sx, sz) - 1 > sy + 1) {
         for(int dx = -6; dx <= 6; ++dx) {
            for(int dz = -6; dz <= 6; ++dz) {
               int x = sx + dx;
               int z = sz + dz;
               if (x >= x0 && x <= x1 && z >= z0 && z <= z1 && мир.isChunkLoaded(new BlockPos(x, 0, z))) {
                  int y = мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, x, z) - 1;
                  if (Math.abs(y - sy) <= 1 && был.add(столб(x, z))) {
                     очередь.add(new int[]{x, z, y});
                  }
               }
            }
         }
      }

      int[][] стороны = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
      Placed поставил = Placed.of(мир);

      while(!очередь.isEmpty() && был.size() < 60000) {
         int[] к = (int[])очередь.poll();

         for(int[] с : стороны) {
            int nx = к[0] + с[0];
            int nz = к[1] + с[1];
            if (nx >= x0 && nx <= x1 && nz >= z0 && nz <= z1 && !был.contains(столб(nx, nz)) && мир.isChunkLoaded(new BlockPos(nx, 0, nz))) {
               int ny = мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, nx, nz) - 1;
               BlockPos верх = new BlockPos(nx, ny, nz);
               if (!мир.getFluidState(верх).isIn(FluidTags.field_15518) && (дом == null || !BoryaBed.вДоме(дом, new BlockPos(nx, дом.низ(), nz))) && (ny - к[2] <= 1 && к[2] - ny <= 3 || Terrain.natural(мир.getBlockState(верх)) && !поставил.есть(верх))) {
                  был.add(столб(nx, nz));
                  очередь.add(new int[]{nx, nz, ny});
               }
            }
         }
      }

      return был;
   }

   public void сохранить(NbtCompound tag) {
      tag.putBoolean("БлокиНужда", this.нужда);
      tag.putBoolean("БлокиСказалУход", this.сказалУход);
      tag.putBoolean("БлокиПереехало", this.переехало);
      tag.putBoolean("БлокиОтпущен", this.отпущен);
      if (this.место != null) {
         tag.putLong("БлокиМесто", this.место.центр.asLong());
         tag.putIntArray("БлокиВерх", this.место.верх);
         tag.putInt("БлокиРадиус", this.место.радиус);
      }

   }

   public void прочитать(NbtCompound tag) {
      this.нужда = tag.getBoolean("БлокиНужда");
      this.сказалУход = tag.getBoolean("БлокиСказалУход");
      this.переехало = tag.getBoolean("БлокиПереехало");
      this.отпущен = tag.getBoolean("БлокиОтпущен");
      this.отпустилВ = 0L;
      this.место = null;
      if (tag.contains("БлокиМесто") && tag.contains("БлокиВерх")) {
         int[] верх = tag.getIntArray("БлокиВерх");
         int n = 17;
         if (верх.length == n * n) {
            this.место = new Яма(BlockPos.fromLong(tag.getLong("БлокиМесто")), 8, 2, верх, Math.max(2, tag.getInt("БлокиРадиус")));
         }
      }

   }

   static final class Яма {
      final BlockPos центр;
      final int предел;
      final int слоёв;
      final int[] верх;
      int радиус;
      boolean кончилось;
      final Set<Long> пропущено = new HashSet();
      static final int РЯДОМ_ПО_ВЫСОТЕ = 2;

      Яма(BlockPos центр, int предел, int слоёв, int[] верх, int радиус) {
         this.центр = центр.toImmutable();
         this.предел = предел;
         this.слоёв = слоёв;
         this.верх = верх;
         this.радиус = Math.min(радиус, предел);
      }

      static Яма снять(ServerWorld мир, BlockPos центр, int предел, int слоёв, int радиус) {
         int n = 2 * предел + 1;
         int[] верх = new int[n * n];

         for(int dx = -предел; dx <= предел; ++dx) {
            for(int dz = -предел; dz <= предел; ++dz) {
               int x = центр.getX() + dx;
               int z = центр.getZ() + dz;
               верх[(dx + предел) * n + dz + предел] = мир.isChunkLoaded(new BlockPos(x, 0, z)) ? верхСтолба(мир, x, z) : Integer.MIN_VALUE;
            }
         }

         return new Яма(центр, предел, слоёв, верх, радиус);
      }

      static Яма рядом(ServerWorld мир, BlockPos где) {
         return уНог(мир, где, 5, 1, 5);
      }

      static Яма уНог(ServerWorld мир, BlockPos где, int предел, int слоёв, int радиус) {
         Яма я = снять(мир, где, предел, слоёв, радиус);

         for(int i = 0; i < я.верх.length; ++i) {
            if (я.верх[i] != Integer.MIN_VALUE && Math.abs(я.верх[i] - (где.getY() - 1)) > 2) {
               я.верх[i] = Integer.MIN_VALUE;
            }
         }

         return я;
      }

      static int верхСтолба(ServerWorld мир, int x, int z) {
         int y = мир.getTopY(net.minecraft.world.Heightmap.Type.field_13203, x, z) - 1;
         if (мир.getBlockState(new BlockPos(x, y, z)).isOf(Blocks.field_10477)) {
            --y;
         }

         return y;
      }

      static boolean земля(BlockState s) {
         return s.isOf(Blocks.field_10219) || s.isOf(Blocks.field_10566) || s.isOf(Blocks.field_10520) || s.isOf(Blocks.field_10402);
      }

      static boolean сверхуМожно(BlockState s) {
         return s.isAir() || s.isOf(Blocks.field_10477) || s.isOf(Blocks.field_10479) || s.isOf(Blocks.field_10214) || s.isOf(Blocks.field_10112) || s.isOf(Blocks.field_10313) || s.isOf(Blocks.field_10428);
      }

      static boolean можноКопать(ServerWorld мир, BlockPos к, HomeMemory.Дом дом, PlayerEntity ты) {
         if (мир.canSetBlock(к) && земля(мир.getBlockState(к)) && сверхуМожно(мир.getBlockState(к.up()))) {
            int небо = мир.getTopY(net.minecraft.world.Heightmap.Type.field_13197, к.getX(), к.getZ());

            for(int y = к.getY() + 2; y < небо && y < к.getY() + 24; ++y) {
               if (!сверхуМожно(мир.getBlockState(new BlockPos(к.getX(), y, к.getZ())))) {
                  return false;
               }
            }

            BlockPos под = к.method_10074();
            if (мир.getBlockState(под).getCollisionShape(мир, под).isEmpty()) {
               return false;
            } else {
               for(int dx = -1; dx <= 1; ++dx) {
                  for(int dy = -1; dy <= 1; ++dy) {
                     for(int dz = -1; dz <= 1; ++dz) {
                        if (!мир.getFluidState(к.method_10069(dx, dy, dz)).isEmpty()) {
                           return false;
                        }
                     }
                  }
               }

               Placed поставил = Placed.of(мир);
               if (поставил.естьРядом(к, 1)) {
                  return false;
               } else if (дом == null || !BoryaBed.вДоме(дом, к) && !(ЗапасБлоков.отКраяДома(дом, (double)к.getX() + (double)0.5F, (double)к.getZ() + (double)0.5F) <= (double)32.0F)) {
                  return ты == null || Math.abs((double)к.getX() + (double)0.5F - ты.getX()) >= 1.3 || Math.abs((double)к.getZ() + (double)0.5F - ты.getZ()) >= 1.3 || (double)к.getY() >= ты.getY() || (double)к.getY() < ты.getY() - (double)3.0F;
               } else {
                  return false;
               }
            }
         } else {
            return false;
         }
      }

      private int верх(int dx, int dz) {
         int n = 2 * this.предел + 1;
         return this.верх[(dx + this.предел) * n + dz + this.предел];
      }

      BlockPos следующая(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом, PlayerEntity ты) {
         while(true) {
            BlockPos лучшая = null;
            double ближе = Double.MAX_VALUE;

            for(int слой = 0; слой < this.слоёв; ++слой) {
               int r = this.радиус - слой;

               for(int dx = -r; dx <= r; ++dx) {
                  for(int dz = -r; dz <= r; ++dz) {
                     int в = this.верх(dx, dz);
                     if (в != Integer.MIN_VALUE) {
                        BlockPos к = new BlockPos(this.центр.getX() + dx, в - слой, this.центр.getZ() + dz);
                        if (!this.пропущено.contains(к.asLong()) && можноКопать(мир, к, дом, ты)) {
                           double д = who.squaredDistanceTo(Vec3d.ofCenter(к));
                           if (д < ближе) {
                              ближе = д;
                              лучшая = к;
                           }
                        }
                     }
                  }
               }
            }

            if (лучшая != null) {
               return лучшая;
            }

            if (this.радиус >= this.предел) {
               this.кончилось = true;
               return null;
            }

            ++this.радиус;
         }
      }

      int годных(ServerWorld мир, HomeMemory.Дом дом, PlayerEntity ты, int хватит) {
         int годных = 0;

         for(int слой = 0; слой < this.слоёв; ++слой) {
            int r = this.радиус - слой;

            for(int dx = -r; dx <= r; ++dx) {
               for(int dz = -r; dz <= r; ++dz) {
                  int в = this.верх(dx, dz);
                  if (в != Integer.MIN_VALUE && можноКопать(мир, new BlockPos(this.центр.getX() + dx, в - слой, this.центр.getZ() + dz), дом, ты)) {
                     ++годных;
                     if (годных >= хватит) {
                        return годных;
                     }
                  }
               }
            }
         }

         return годных;
      }
   }
}
