package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class ПроситКусочек implements Task {
   static final int RANK = 11;
   static final double РЯДОМ = (double)8.0F;
   static final double ПОДОЙТИ = (double)2.5F;
   static final int ПОСЛЕ = 30;
   private PlayerEntity ты;
   private int неЕшьС = -1;
   private boolean идёт;
   private BlockPos куда;
   private int послалВ;

   public String name() {
      return "просит кусочек";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      return this.идёт ? "подходит к тебе" : "смотрит, как ты ешь";
   }

   public boolean claims(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (!who.isSleeping() && !who.вОбмороке() && !who.погиб() && !who.злится()) {
            if (!who.голод().ждётОтвета() && who.голод().кусочекДали() == null) {
               Task сейчас = who.tasks().current();
               if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода) && !(сейчас instanceof Follow)) {
                  return false;
               }

               return Поесть.просилБыКусочек(who, Поесть.сытость(who)) && кто(who, мир) != null;
            }

            return false;
         }
      }

      return false;
   }

   private static PlayerEntity кто(BoryaEntity who, ServerWorld мир) {
      PlayerEntity ты = мир.getClosestPlayer(who, (double)8.0F);
      return ты != null && !ты.isSpectator() && ты.isAlive() && Поесть.тыЕшь(ты) && who.canSee(ты) ? ты : null;
   }

   public void begin(BoryaEntity who) {
      ServerWorld мир = (ServerWorld)who.getWorld();
      this.ты = кто(who, мир);
      this.неЕшьС = -1;
      this.идёт = false;
      this.куда = null;
      this.послалВ = 0;
      if (this.ты != null) {
         long сейчас = мир.getTime();
         if (who.голод().можноКусочек(сейчас) && Remark.сказать(who, Lines.ЕДА_ТЫ_ЕШЬ, this)) {
            who.голод().кусочек(this.ты.getUuid(), сейчас);
         }

         McFriend.LOGGER.info("Боря: ты ешь, а я голоден и своей еды нет — подхожу, смотрю, прошу кусочек");
      }
   }

   public void tick(BoryaEntity who) {
      if (this.ты != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            Gaze.глазами(who, (Entity)this.ты);
            if (Поесть.тыЕшь(this.ты)) {
               this.неЕшьС = -1;
            } else if (this.неЕшьС < 0) {
               this.неЕшьС = who.age;
            }

            boolean подКрышей = who.погода().вУкрытии() && мир.hasRain(this.ты.getBlockPos().up());
            double до = (double)who.distanceTo(this.ты);
            if (до > (double)3.0F && !подКрышей) {
               BlockPos где = this.ты.getBlockPos();
               if (!this.идёт || who.age - this.послалВ >= 10 && где.getSquaredDistance(this.куда) > (double)2.25F) {
                  who.sendTo(где);
                  this.идёт = true;
                  this.куда = где;
                  this.послалВ = who.age;
               }
            } else if (this.идёт && (до <= (double)2.5F || подКрышей)) {
               who.stop();
               this.идёт = false;
               this.куда = null;
            }

            return;
         }
      }

   }

   public boolean done(BoryaEntity who) {
      if (this.ты != null && this.ты.isAlive() && !this.ты.isSpectator() && this.ты.getWorld() == who.getWorld()) {
         if (who.голод().кусочекДали() == null && !who.голод().ждётОтвета()) {
            if (!((double)who.distanceTo(this.ты) > (double)16.0F) && Поесть.просилБыКусочек(who, Поесть.сытость(who))) {
               return this.неЕшьС >= 0 && who.age - this.неЕшьС > 30;
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public void end(BoryaEntity who) {
      if (this.идёт) {
         who.stop();
         this.идёт = false;
      }

      Gaze.отпустить(who, this.ты);
      this.ты = null;
      this.куда = null;
   }
}
