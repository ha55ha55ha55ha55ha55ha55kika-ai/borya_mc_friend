package net.donila.friend.task;

import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

final class ДомойПешком implements Task {
   static final int RANK = 12;
   static final int СНОВА = 40;
   private int trip = -1;
   private int стоит;

   public String name() {
      return "домой пешком";
   }

   public String doing() {
      return "идёт домой пешком";
   }

   public int rank() {
      return 12;
   }

   public boolean claims(BoryaEntity who) {
      return who.другойМир().домойПешком() && who.другойМир().куда() != null && !who.isSleeping() && !who.вОбмороке() && !who.ordered();
   }

   public void begin(BoryaEntity who) {
      this.trip = -1;
      this.стоит = 0;
      this.пойти(who);
   }

   private void пойти(BoryaEntity who) {
      BlockPos куда = who.другойМир().куда();
      if (куда != null) {
         who.hurry(true);
         who.вплавь(true);
         who.строить(true);
         who.sendTo(куда);
         this.trip = who.trip();
         McFriend.LOGGER.info("Боря: иду домой пешком — {}, {} бл", куда.toShortString(), String.format(Locale.ROOT, "%.0f", Math.sqrt(куда.getSquaredDistance(who.getPos()))));
      }
   }

   public void tick(BoryaEntity who) {
      if (who.trip() == this.trip && who.цельХода() != null) {
         this.стоит = 0;
      } else if (++this.стоит >= 40) {
         this.стоит = 0;
         this.пойти(who);
      }

   }

   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
   }

   public boolean done(BoryaEntity who) {
      return !who.другойМир().домойПешком();
   }
}
