package net.donila.friend.task;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

import net.donila.friend.entity.BoryaEntity;

public final class ОтдаётРуду implements Task {
   static final int RANK = 11;
   static final double БЛИЖЕ = (double)2.5F;
   static final int ДОЛЬШЕ = 300;
   private PlayerEntity ты;
   private int с;
   private final Посылка посылка = new Посылка();
   private int trip = -1;
   private boolean кончил;

   public String name() {
      return "отдаёт твою руду";
   }

   public String doing() {
      return "несёт тебе руду";
   }

   public int rank() {
      return 11;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         return who.подЗемлёй().пораОтдать(who) && ПодЗемлёй.свободен(who);
      }
   }

   public void begin(BoryaEntity who) {
      this.ты = ПодЗемлёй.тыДляРуды(who);
      this.с = who.age;
      this.посылка.сброс();
      this.trip = -1;
      this.кончил = this.ты == null;
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         if ((double)who.distanceTo(this.ты) <= (double)2.5F) {
            who.stop();
            Gaze.at(who, this.ты.getEyePos());
            who.подЗемлёй().отдать(who, this.ты);
            this.кончил = true;
         } else {
            if (this.посылка.пора(who, this.ты.getPos(), (double)2.0F)) {
               BlockPos к = Spots.near(who.getWorld(), Spots.of(who.getWorld()), this.ты.getBlockPos(), 1, 2, 2, 2, who.getBlockPos(), (double)who.getHeight());
               this.посылка.кТебе(who, к != null ? к : this.ты.getBlockPos(), this.ты.getPos(), (double)2.0F);
               this.trip = who.trip();
            }

         }
      }
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || this.ты == null || !this.ты.isAlive() || who.age - this.с > 300;
   }

   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      Gaze.отпустить(who, this.ты != null ? this.ты.getEyePos() : null);
      this.ты = null;
      this.trip = -1;
   }
}
