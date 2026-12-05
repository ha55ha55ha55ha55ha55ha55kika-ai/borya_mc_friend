package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

import net.donila.friend.entity.BoryaEntity;

public final class Grumble implements Task {
   static final int RANK = 1;
   private PlayerEntity кто;
   private boolean догоняет;
   private BlockPos куда;
   private int послалВ;

   public String name() {
      return "ворчит на тебя";
   }

   public int rank() {
      return 1;
   }

   public boolean claims(BoryaEntity who) {
      return (who.ворчитНа() != null || who.сдачиЖдут()) && !who.isSleeping();
   }

   public void begin(BoryaEntity who) {
      this.кто = who.ворчитНа();
      who.stop();
   }

   public void tick(BoryaEntity who) {
      PlayerEntity ты = who.ворчитНа() != null ? who.ворчитНа() : who.сдачиКому();
      if (ты != null) {
         this.кто = ты;
         Gaze.глазами(who, (Entity)ты);
      }

      if (who.сдачиДогоняет() && ты != null && !who.шахта().нельзяЗаТобой()) {
         BlockPos где = ты.getBlockPos();
         if (!this.догоняет || who.age - this.послалВ >= 10 && где.getSquaredDistance(this.куда) > (double)2.25F) {
            who.hurry(true);
            who.sendTo(где);
            this.догоняет = true;
            this.куда = где;
            this.послалВ = who.age;
         }
      } else if (this.догоняет) {
         this.стоп(who);
      }

   }

   private void стоп(BoryaEntity who) {
      who.hurry(false);
      who.stop();
      this.догоняет = false;
      this.куда = null;
   }

   public void end(BoryaEntity who) {
      if (this.догоняет) {
         this.стоп(who);
      }

      Gaze.отпустить(who, this.кто);
      this.кто = null;
   }

   public boolean done(BoryaEntity who) {
      return who.ворчитНа() == null && !who.сдачиЖдут();
   }
}
