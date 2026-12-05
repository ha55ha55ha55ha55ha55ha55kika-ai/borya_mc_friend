package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class ПроситсяНочью implements Task {
   static final int RANK = 11;
   static final double ПОДОШЁЛ = (double)4.0F;
   static final double НЕ_ДОГНАТЬ = (double)40.0F;
   static final int НЕ_ДОЙТИ = 200;
   static final int СКАЗАТЬ_ПРОБУЕТ = 40;
   private PlayerEntity ты;
   private int trip = -1;
   private BlockPos куда;
   private int послалВ;
   private double ближе;
   private int ближеВ;
   private int сказатьДо = -1;
   private String делает = "";

   public String name() {
      return "просится тренироваться";
   }

   public int rank() {
      return 11;
   }

   public String doing() {
      return this.делает;
   }

   public boolean claims(BoryaEntity who) {
      if (who.getWorld() instanceof ServerWorld && !who.isSleeping() && !who.вОбмороке() && !who.погиб()) {
         СамПросится сам = who.шахта().сам();
         return сам.проситсяДраться() || сам.пораДраться(who);
      } else {
         return false;
      }
   }

   private static PlayerEntity ближний(BoryaEntity who) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   public void begin(BoryaEntity who) {
      this.ты = ближний(who);
      this.trip = -1;
      this.куда = null;
      this.послалВ = 0;
      this.ближе = Double.MAX_VALUE;
      this.ближеВ = who.age;
      this.сказатьДо = -1;
      this.делает = "идёт к тебе";
      who.шахта().сам().началНочью();
      McFriend.LOGGER.info("Боря: стемнело, мы наверху, я без дела — иду к тебе проситься тренироваться драться");
   }

   public void tick(BoryaEntity who) {
      СамПросится сам = who.шахта().сам();
      if (this.ты == null || !this.ты.isAlive() || this.ты.getWorld() != who.getWorld()) {
         this.ты = ближний(who);
      }

      if (this.ты == null) {
         сам.неПопросилсяНочью(who, "тебя нет");
      } else {
         double до = (double)who.distanceTo(this.ты);
         if (до > (double)40.0F) {
            сам.неПопросилсяНочью(who, "ты ушёл, пока я шёл к тебе");
         } else {
            if (до < this.ближе - (double)1.0F) {
               this.ближе = до;
               this.ближеВ = who.age;
            }

            boolean недойти = who.age - this.ближеВ > 200;
            if (!(до <= (double)4.0F) && !недойти && this.сказатьДо < 0) {
               this.делает = "идёт к тебе";
               this.идти(who);
            } else {
               this.стоять(who);
               Gaze.глазами(who, (Entity)this.ты);
               this.делает = "просится";
               if (this.сказатьДо < 0) {
                  this.сказатьДо = who.age + 40;
               }

               boolean сказал = Remark.сказать(who, Lines.БОЙ_ПРОСИТСЯ_НОЧЬЮ, this);
               if (сказал || who.age >= this.сказатьДо) {
                  сам.попросилсяНочью(who);
                  сам.оповестить(who, this.ты, "fight");
                  McFriend.LOGGER.info("Боря: {} — прошусь тренироваться драться{}; ответа не жду, этой ночью сам не ложусь и держусь рядом", недойти && до > (double)4.0F ? "не дойти до тебя, говорю отсюда" : "подошёл", сказал ? "" : " (фразу сказать не вышло)");
               }

            }
         }
      }
   }

   private void идти(BoryaEntity who) {
      BlockPos где = this.ты.getBlockPos();
      boolean идёт = this.trip >= 0 && who.trip() == this.trip;
      if (!идёт || who.age - this.послалВ >= 20 && (this.куда == null || где.getSquaredDistance(this.куда) > (double)2.25F)) {
         this.trip = who.sendTo(где) ? who.trip() : -1;
         this.куда = где;
         this.послалВ = who.age;
      }

   }

   private void стоять(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
      this.куда = null;
   }

   public boolean done(BoryaEntity who) {
      return !who.шахта().сам().проситсяДраться();
   }

   public void end(BoryaEntity who) {
      this.стоять(who);
      Gaze.отпустить(who, this.ты);
      if (who.шахта().сам().проситсяДраться() && who.tasks().вытесняет() != null) {
         who.шахта().сам().проситьНочьюСнова();
         McFriend.LOGGER.info("Боря: просился тренироваться — перебили ({}), потом попрошусь снова", who.tasks().вытесняет().name());
      }

      this.ты = null;
   }
}
