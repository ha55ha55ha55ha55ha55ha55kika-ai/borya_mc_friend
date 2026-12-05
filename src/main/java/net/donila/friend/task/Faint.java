package net.donila.friend.task;

import net.minecraft.entity.EntityPose;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class Faint implements Task {
   static final int RANK = 60;
   static final int ПОСЛЕ_УДАРА = 200;
   private long очнулсяОтУдара = -1L;
   private boolean лежит;
   private int падает = -1;
   static final int ПАДАЕТ_ДОЛЬШЕ = 60;
   private boolean убегает;
   private long прочьВ = -1L;
   private long спокойноС = -1L;
   static final double УГРОЗА_БЛИЖЕ = (double)12.0F;
   static final int ПРОЧЬ = 14;
   static final int СПОКОЙНО = 60;
   static final double ВПЛОТНУЮ = (double)3.0F;
   private Burrow нора;
   private boolean неСпрятаться;

   public static boolean лежит(BoryaEntity who) {
      Task var2 = who.tasks().current();
      boolean var10000;
      if (var2 instanceof Faint обморок) {
         if (обморок.лежит && !обморок.убегает) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   public String name() {
      return "обморок";
   }

   public int rank() {
      return 60;
   }

   public String doing() {
      return "лежит без сил";
   }

   public boolean claims(BoryaEntity who) {
      if (who.обморокСохранён()) {
         if (who.meters().value("энергия") < (double)3.0F && who.isAlive() && !who.isSleeping()) {
            return true;
         }

         who.обморокСохранён(false);
      }

      if (!(who.meters().value("энергия") > (double)0.0F) && !who.isSleeping() && who.isAlive()) {
         if (this.очнулсяОтУдара >= 0L && who.getWorld().getTime() - this.очнулсяОтУдара < 200L) {
            return false;
         } else {
            return who.isTouchingWater() || who.isOnGround() && !who.isClimbing();
         }
      } else {
         return false;
      }
   }

   public void begin(BoryaEntity who) {
      boolean дальше = who.обморокСохранён();
      who.обморокСохранён(false);
      this.лежит = false;
      this.убегает = false;
      this.спокойноС = -1L;
      who.stop();
      if (!дальше && !who.isTouchingWater() && Remark.сказать(who, Lines.ПАДАЮ, this)) {
         this.падает = 0;
         McFriend.LOGGER.info("Боря: силы кончаются — «падаю»");
      } else {
         this.упасть(who, дальше);
      }
   }

   private void упасть(BoryaEntity who, boolean дальше) {
      this.падает = -1;
      this.лежит = true;
      who.bubble().спит(true);
      who.setPose(EntityPose.field_18078);
      if (дальше) {
         McFriend.LOGGER.info("Боря: перезашли — лежу в обмороке дальше");
      } else {
         long сейчас = who.getWorld().getTime();
         who.diary().write(сейчас, "обморок", "упал в обморок", "", 1, this.name(), who.isTouchingWater() ? "кончились силы в воде" : "кончились силы");
         World var6 = who.getWorld();
         if (var6 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var6;
            мир.getServer().getPlayerManager().broadcast(Text.translatable(who.isTouchingWater() ? "mcfriend.faint.water" : "mcfriend.faint"), false);
         }

         McFriend.LOGGER.info("Боря: ОБМОРОК — силы кончились{}", who.isTouchingWater() ? " в воде" : "");
      }
   }

   public void tick(BoryaEntity who) {
      if (this.падает >= 0) {
         Vec3d стоит = who.getVelocity();
         who.setVelocity((double)0.0F, стоит.y, (double)0.0F);
         if (++this.падает >= 60 || !who.bubble().моя(this) || who.isTouchingWater()) {
            this.упасть(who, false);
         }
      } else {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (this.лежит && !this.убегает && !who.нораОткрыть().isEmpty() && who.meters().value("энергия") >= (double)3.0F) {
               Burrow.открыть(who, мир, this);
            } else if (this.нора != null && this.нора.лёг && this.нора.шаг != Burrow.Шаг.ЛЕЖИТ) {
               this.нора.tick(who, мир);
               if (!who.isInPose(EntityPose.field_18078)) {
                  who.setPose(EntityPose.field_18078);
               }

            } else {
               boolean вНоре = !who.нораОткрыть().isEmpty() || this.нора != null && this.нора.шаг == Burrow.Шаг.ЛЕЖИТ;
               MobEntity угроза = вНоре || who.age % 10 != 0 && !this.убегает ? null : угроза(who);
               if (this.убегает) {
                  if (this.нора != null) {
                     this.прятаться(who, мир, угроза);
                  } else {
                     this.убегать(who, мир, угроза);
                  }

               } else if (угроза != null) {
                  this.убегает = true;
                  this.спокойноС = -1L;
                  who.setPose(EntityPose.field_18076);
                  who.bubble().спит(false);
                  who.diary().write(who.getWorld().getTime(), "обморок", "встал от угрозы", "", 1, this.name(), угроза.getType().getName().getString());
                  if ((double)угроза.distanceTo(who) >= (double)3.0F && !this.неСпрятаться) {
                     this.нора = Burrow.найти(who, мир);
                  }

                  if (this.нора != null) {
                     McFriend.LOGGER.info("Боря: в обмороке — рядом {}, встаю и прячусь: {}", угроза.getType().getName().getString(), this.нора);
                  } else {
                     McFriend.LOGGER.info("Боря: в обмороке — рядом {}, встаю и бегу", угроза.getType().getName().getString());
                     this.прочь(who, угроза);
                  }
               } else {
                  if (!who.isInPose(EntityPose.field_18078)) {
                     who.setPose(EntityPose.field_18078);
                  }

                  Vec3d v = who.getVelocity();
                  who.setVelocity((double)0.0F, v.y, (double)0.0F);
               }
            }
         }
      }
   }

   private void прятаться(BoryaEntity who, ServerWorld мир, MobEntity угроза) {
      if (угроза != null && (double)угроза.distanceTo(who) < (double)2.0F && !this.нора.лёг) {
         McFriend.LOGGER.info("Боря: прятался — {} настиг, бегу", угроза.getType().getName().getString());
         this.нора = null;
         this.прочь(who, угроза);
      } else if (!this.нора.tick(who, мир)) {
         McFriend.LOGGER.info("Боря: спрятаться не вышло — {}", this.нора);
         this.нора = null;
         this.неСпрятаться = true;
         who.stop();
      } else {
         if (this.нора.лёг) {
            this.убегает = false;
            who.удирает(false);
            who.bubble().спит(true);
            who.setPose(EntityPose.field_18078);
         }

      }
   }

   private void убегать(BoryaEntity who, ServerWorld мир, MobEntity угроза) {
      long сейчас = who.getWorld().getTime();
      if (угроза != null) {
         this.спокойноС = -1L;
         if (сейчас - this.прочьВ >= 40L) {
            this.прочь(who, угроза);
         }

      } else {
         if (this.спокойноС < 0L) {
            this.спокойноС = сейчас;
         }

         if (сейчас - this.спокойноС >= 60L && (who.isOnGround() || who.isTouchingWater())) {
            if (!this.неСпрятаться) {
               this.нора = Burrow.найти(who, мир);
               if (this.нора != null) {
                  McFriend.LOGGER.info("Боря: отбежал — прячусь: {}", this.нора);
                  return;
               }
            }

            this.убегает = false;
            who.удирает(false);
            who.stop();
            who.bubble().спит(true);
            who.setPose(EntityPose.field_18078);
            McFriend.LOGGER.info("Боря: угрозы нет — снова падаю");
         }
      }
   }

   private void прочь(BoryaEntity who, MobEntity угроза) {
      Vec3d от = who.getPos().subtract(угроза.getPos());
      Vec3d куда = от.horizontalLengthSquared() < 1.0E-4 ? new Vec3d((double)1.0F, (double)0.0F, (double)0.0F) : от.normalize();
      BlockPos цель = BlockPos.ofFloored(who.getX() + куда.x * (double)14.0F, who.getY(), who.getZ() + куда.z * (double)14.0F);
      who.удирает(true);
      who.sendTo(цель);
      this.прочьВ = who.getWorld().getTime();
   }

   private static MobEntity угроза(BoryaEntity who) {
      Stream var10000 = who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand((double)12.0F), Threat::угроза).stream();
      Objects.requireNonNull(who);
      return (MobEntity)var10000.min(Comparator.comparingDouble(who::squaredDistanceTo)).orElse((Object)null);
   }

   public boolean done(BoryaEntity who) {
      return who.meters().value("энергия") >= (double)3.0F && who.нораОткрыть().isEmpty() || !who.isAlive();
   }

   public void end(BoryaEntity who) {
      this.падает = -1;
      this.нора = null;
      this.неСпрятаться = false;
      if (!who.нораОткрыть().isEmpty()) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;

            for(BlockPos где : who.нораОткрыть()) {
               мир.breakBlock(где, true, who);
               who.подобрать(где);
            }

            who.нораОткрыть(List.of());
         }
      }

      if (this.лежит) {
         this.лежит = false;
         if (this.убегает) {
            this.убегает = false;
            who.удирает(false);
         }

         who.setPose(EntityPose.field_18076);
         who.bubble().спит(false);
         long сейчас = who.getWorld().getTime();
         boolean выспался = who.meters().value("энергия") >= (double)3.0F;
         if (!выспался) {
            this.очнулсяОтУдара = сейчас;
            if (who.isAlive()) {
               Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, (Object)null, Set.of("в обмороке"));
            }
         }

         if (выспался) {
            Remark.сказать(who, Lines.ОЧНУЛСЯ, (Object)null);
         }

         who.diary().write(сейчас, "обморок", выспался ? "очнулся" : "очнулся от удара", "", 1, this.name(), String.format(Locale.ROOT, "энергия %.1f", who.meters().value("энергия")));
         McFriend.LOGGER.info("Боря: очнулся{} — энергия {}", выспался ? "" : " раньше времени", String.format(Locale.ROOT, "%.1f", who.meters().value("энергия")));
      }
   }
}
