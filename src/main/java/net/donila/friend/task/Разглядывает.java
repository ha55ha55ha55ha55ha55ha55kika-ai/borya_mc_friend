package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CaveVines;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.block.enums.Thickness;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

public final class Разглядывает implements Task {
   static final int RANK = 11;
   static final int ПЕРВАЯ_НЕ_МЕНЬШЕ = 40;
   static final int ДОЛЬШЕ = 240;
   static final double ПОДОЙТИ = (double)2.5F;
   static final double ТЫ_ПОШЁЛ = 0.6;
   static final int ОГЛЯДЫВАЕТ = 30;
   private ПодЗемлёй.Встреча встреча;
   private PlayerEntity ты;
   private Vec3d тыГде;
   private int с;
   private boolean сказал;
   private boolean досказал;
   private boolean звучала;
   private boolean кончил;
   private int trip = -1;
   private Vec3d смотрит;
   private int оглядитсяВ;
   private List<Vec3d> цели = List.of();
   private int цель;
   static final int ЦЕЛИ_ДАЛЬ = 10;
   static final int ЦЕЛЕЙ = 4;
   static final double ТЫ_БЛИЖЕ = (double)8.0F;
   static final int ПЕРВАЯ_СИДИТ = 60;
   private int присел = -1;

   public String name() {
      return "разглядывает";
   }

   public String doing() {
      if (this.встреча == null) {
         return "";
      } else {
         String var10000;
         switch (this.встреча.как()) {
            case ПЕРВАЯ -> var10000 = "видит впервые";
            case СТОЯ -> var10000 = "разглядывает";
            case ВСПОМИНАЕТ -> var10000 = "вспоминает";
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }
   }

   public int rank() {
      return 11;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         PlayerEntity ты = ПодЗемлёй.ты(who);
         return who.подЗемлёй().встреча() != null && ПодЗемлёй.свободен(who) && ты != null && (double)who.distanceTo(ты) <= (double)8.0F && !who.bubble().говорит();
      }
   }

   public void begin(BoryaEntity who) {
      this.встреча = who.подЗемлёй().взятьВстречу();
      this.ты = ПодЗемлёй.ты(who);
      this.с = who.age;
      this.сказал = false;
      this.досказал = false;
      this.звучала = false;
      this.trip = -1;
      this.смотрит = null;
      this.оглядитсяВ = 0;
      this.цели = List.of();
      this.цель = 0;
      this.кончил = this.встреча == null || this.ты == null;
      if (!this.кончил) {
         this.тыГде = this.ты.getPos();
         this.присел = -1;
         if (this.встреча.как() != ПодЗемлёй.Как.СТОЯ && this.встреча.моб() == null) {
            who.stop();
         }

         Lines.Фраза фраза = this.фраза(who);
         if (фраза != null && !фраза.пусто()) {
            if (this.встреча.как() == ПодЗемлёй.Как.ВСПОМИНАЕТ) {
               who.said().сказал(Lines.ШАХТА_ВСПОМНИЛ, who.getWorld().getTime());
               who.met().встретил(Lines.ШАХТА_ВСПОМНИЛ);
            } else {
               who.said().сказал(this.встреча.вид(), who.getWorld().getTime());
            }

            if (this.встреча.как() == ПодЗемлёй.Как.СТОЯ) {
               who.met().встретил(this.встреча.вид());
            }

            if (this.встреча.моб() != null) {
               who.смотретьПокаГоворит(this.встреча.моб().getEyePos(), this);
            } else if (this.встреча.как() == ПодЗемлёй.Как.ПЕРВАЯ) {
               this.цели = целиВПещере(who, this.встреча.вид());
               if (фраза.наРельсы()) {
                  World var4 = who.getWorld();
                  if (var4 instanceof ServerWorld) {
                     ServerWorld мир = (ServerWorld)var4;
                     List<Vec3d> рельсы = who.постройки().рельсы(мир, who);
                     if (!рельсы.isEmpty()) {
                        this.цели = рельсы;
                     }
                  }
               }

               McFriend.LOGGER.info("Боря: под землёй — {} впервые, гляжу: {}", this.встреча.вид().getPath(), this.цели.isEmpty() ? "не на что, оглядываюсь" : this.цели.size() + ", ближний " + BlockPos.ofFloored((Position)this.цели.get(0)).toShortString());
               if (!this.цели.isEmpty()) {
                  this.смотрит = (Vec3d)this.цели.get(0);
                  this.цель = 1;
                  this.оглядитсяВ = who.age + 30;
                  who.eyes().разглядывать(this.смотрит, 2);
               }
            }

            who.bubble().сказатьСЛицом(фраза, this, this.встреча.вид().getPath());
            this.сказал = true;
            who.постройки().начато(who, this.встреча);
            McFriend.LOGGER.info("Боря: под землёй {} — {}: «{}»", new Object[]{this.doing(), this.встреча.вид().getPath(), фраза.текст()});
         } else {
            this.засчитать(who);
            this.кончил = true;
         }
      }
   }

   private Lines.Фраза фраза(BoryaEntity who) {
      Lines.Фраза var10000;
      switch (this.встреча.как()) {
         case ПЕРВАЯ:
         case СТОЯ:
            var10000 = this.встреча.моб() != null && this.встреча.вид().equals(Lines.имя(this.встреча.моб())) ? Lines.про(this.встреча.моб(), who.met(), who.getRandom()) : Lines.про(this.встреча.вид(), who, who.met(), who.getRandom(), this.встреча.есть(), this.встреча.нужно());
            break;
         case ВСПОМИНАЕТ:
            var10000 = Lines.про(Lines.ШАХТА_ВСПОМНИЛ, who, who.met(), who.getRandom(), Set.of(this.встреча.метка()), Set.of(this.встреча.метка()));
            break;
         default:
            throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   private void засчитать(BoryaEntity who) {
      Identifier вид = this.встреча.вид();
      if (this.встреча.как() != ПодЗемлёй.Как.СТОЯ && !who.постройки().засчитать(who, вид)) {
         who.met().встретил(вид);
      }

      who.подЗемлёй().состоялась(вид);
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         if (this.ты.getWorld() != who.getWorld()) {
            McFriend.LOGGER.info("Боря: под землёй — ты в другом мире, разглядывать бросаю");
            this.кончил = true;
         } else {
            Entity моб = this.встреча.моб();
            boolean тыПошёл = this.ты.getPos().distanceTo(this.тыГде) > 0.6;
            if (who.bubble().чья() == this) {
               this.звучала = true;
            }

            if (this.сказал && !this.досказал && !who.bubble().моя(this)) {
               if (!this.звучала) {
                  McFriend.LOGGER.info("Боря: под землёй — фразу ({}) не сказал, встреча не считается", this.встреча.вид().getPath());
                  this.кончил = true;
                  return;
               }

               this.досказал = true;
               if (this.встреча.как() != ПодЗемлёй.Как.СТОЯ) {
                  this.засчитать(who);
               }
            }

            if (!((double)who.distanceTo(this.ты) > (double)8.0F) || this.звучала && !this.досказал) {
               switch (this.встреча.как()) {
                  case ПЕРВАЯ:
                     if (моб != null && моб.isAlive()) {
                        Gaze.at(who, моб.getEyePos());
                        if (this.подойти(who, моб) && this.присел < 0) {
                           this.присел = who.age;
                        }
                     } else {
                        this.оглядываться(who);
                     }

                     boolean нагляделся = моб == null ? who.age - this.с >= 40 : this.присел >= 0 && who.age - this.присел >= 60;
                     if (this.досказал && нагляделся) {
                        this.кончил = true;
                     }
                     break;
                  case СТОЯ:
                     if (тыПошёл || моб == null || !моб.isAlive()) {
                        this.кончил = true;
                        return;
                     }

                     Gaze.at(who, моб.getEyePos());
                     this.подойти(who, моб);
                     break;
                  case ВСПОМИНАЕТ:
                     if (this.досказал) {
                        this.кончил = true;
                     }
               }

            } else {
               McFriend.LOGGER.info("Боря: под землёй — ты в {} бл, бросаю разглядывать, иду к тебе", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.ты)));
               this.кончил = true;
            }
         }
      }
   }

   private boolean подойти(BoryaEntity who, Entity моб) {
      if (!((double)who.distanceTo(моб) > (double)2.5F)) {
         who.stop();
         who.присесть(true);
         return true;
      } else {
         if (this.trip < 0 || who.trip() != this.trip) {
            BlockPos к = Spots.near(who.getWorld(), Spots.of(who.getWorld()), моб.getBlockPos(), 1, 2, 3, 2, who.getBlockPos(), (double)who.getHeight());
            if (к == null) {
               who.присесть(true);
               return true;
            }

            who.присесть(false);
            who.sendTo(к);
            this.trip = who.trip();
         }

         return false;
      }
   }

   private void оглядываться(BoryaEntity who) {
      if (who.age >= this.оглядитсяВ) {
         this.оглядитсяВ = who.age + 30;
         if (!this.цели.isEmpty()) {
            this.смотрит = (Vec3d)this.цели.get(this.цель % this.цели.size());
            ++this.цель;
         } else {
            float поворот = who.getYaw() + (who.getRandom().nextFloat() - 0.5F) * 200.0F;
            double вверх = (double)who.getRandom().nextFloat() * 0.8;
            Vec3d куда = Vec3d.fromPolar(0.0F, поворот).add((double)0.0F, вверх, (double)0.0F).normalize().multiply((double)6.0F);
            this.смотрит = who.getEyePos().add(куда);
         }
      }

      if (this.смотрит != null) {
         if (!this.цели.isEmpty()) {
            who.eyes().разглядывать(this.смотрит, 2);
         } else {
            Gaze.at(who, this.смотрит);
         }

      }
   }

   public static List<Vec3d> целиВПещере(BoryaEntity who, Identifier вид) {
      boolean карст = Lines.ШАХТА_КАРСТОВАЯ.equals(вид);
      if (!карст && !Lines.ШАХТА_ПЫШНАЯ.equals(вид)) {
         World var13 = who.getWorld();
         List var10000;
         if (var13 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var13;
            var10000 = who.постройки().цели(мир, who, вид);
         } else {
            var10000 = List.of();
         }

         return var10000;
      } else {
         World мир = who.getWorld();
         Vec3d глаза = who.getEyePos();
         BlockPos ц = BlockPos.ofFloored(глаза);
         List<BlockPos> найдено = new ArrayList();
         BlockPos.Mutable к = new BlockPos.Mutable();

         for(int dx = -10; dx <= 10; ++dx) {
            for(int dy = -10; dy <= 10; ++dy) {
               for(int dz = -10; dz <= 10; ++dz) {
                  if (dx * dx + dy * dy + dz * dz <= 100) {
                     к.set(ц.getX() + dx, ц.getY() + dy, ц.getZ() + dz);
                     BlockState что = мир.getBlockState(к);
                     if (карст) {
                        if (!сталактит(что)) {
                           continue;
                        }
                     } else if (!цветёт(что)) {
                        continue;
                     }

                     if (видно(мир, who, глаза, к)) {
                        найдено.add(к.toImmutable());
                     }
                  }
               }
            }
         }

         найдено.sort(Comparator.comparingDouble((р) -> Vec3d.ofCenter(р).squaredDistanceTo(глаза)));
         List<Vec3d> точки = new ArrayList();

         for(BlockPos р : найдено.subList(0, Math.min(4, найдено.size()))) {
            точки.add(Vec3d.ofCenter(р).add((double)0.0F, карст ? -0.3 : (double)0.0F, (double)0.0F));
         }

         return List.copyOf(точки);
      }
   }

   public static boolean сталактит(BlockState что) {
      return что.isOf(Blocks.field_28048) && что.get(PointedDripstoneBlock.VERTICAL_DIRECTION) == Direction.field_11033 && что.get(PointedDripstoneBlock.THICKNESS) == Thickness.field_28065;
   }

   public static boolean цветёт(BlockState что) {
      return (что.isOf(Blocks.field_28675) || что.isOf(Blocks.field_28676)) && (Boolean)что.get(CaveVines.BERRIES) || что.isOf(Blocks.field_28677) || что.isOf(Blocks.field_28679) || что.isOf(Blocks.field_28678);
   }

   static boolean видно(World мир, Entity who, Vec3d глаза, BlockPos к) {
      BlockHitResult удар = мир.raycast(new RaycastContext(глаза, Vec3d.ofCenter(к), ShapeType.field_17559, FluidHandling.field_1348, who));
      return удар.getType() == Type.field_1333 || удар.getBlockPos().equals(к);
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || this.ты == null || !this.ты.isAlive() || who.age - this.с > 240;
   }

   public void end(BoryaEntity who) {
      if (this.встреча != null && this.сказал && !this.досказал && !this.звучала) {
         who.bubble().оборвать(this);
      } else if (this.встреча != null && this.встреча.как() == ПодЗемлёй.Как.ПЕРВАЯ && this.сказал && !this.досказал) {
         who.подЗемлёй().прервана(this.встреча.вид(), this.встреча.метка());
      }

      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      who.присесть(false);
      if (this.встреча != null && this.встреча.моб() != null) {
         Gaze.отпустить(who, this.встреча.моб().getEyePos());
      }

      if (this.смотрит != null) {
         Gaze.отпустить(who, this.смотрит);
      }

      this.встреча = null;
      this.ты = null;
      this.смотрит = null;
      this.trip = -1;
   }
}
