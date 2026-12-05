package net.donila.friend.task;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

public final class Ashore implements Task {
   static final int RANK = 20;
   static final int INNER = 1;
   static final int OUTER = 3;
   static final int DOWN = 4;
   static final int UP = 3;
   static final double ПОДОШЁЛ = (double)3.5F;
   static final int ИДТИ = 160;
   private Lines.Фраза фраза;
   private PlayerEntity ты;
   private int trip = -1;
   private int ждать;

   public String name() {
      return "вылез из воды";
   }

   public int rank() {
      return 20;
   }

   public String doing() {
      return this.фраза == null ? "" : "подходит к тебе";
   }

   public boolean claims(BoryaEntity who) {
      return who.вода().ждётПодойти() && !who.isTouchingWater();
   }

   public void begin(BoryaEntity who) {
      this.ты = who.вода().кому();
      this.фраза = who.вода().взятьПодойти();
      this.trip = -1;
      this.ждать = 160;
      if (this.ты != null && this.фраза != null) {
         BlockPos куда = who.шахта().нельзяЗаТобой() ? null : Spots.near(who.getWorld(), Spots.of(who.getWorld()), this.ты.getBlockPos(), 1, 3, 4, 3, who.getBlockPos(), (double)who.getHeight());
         if (куда != null) {
            who.hurry(false);
            who.вплавь(false);
            who.безЛопаты(true);
            who.sendTo(куда);
            this.trip = who.trip();
            McFriend.LOGGER.info("Боря: вылез из воды — подхожу к тебе, ты в {} бл", String.format(Locale.ROOT, "%.1f", who.distanceTo(this.ты)));
         }
      } else {
         this.фраза = null;
      }
   }

   public void tick(BoryaEntity who) {
      if (this.фраза != null) {
         boolean подошёл = (double)who.distanceTo(this.ты) <= (double)3.5F;
         if (подошёл || !this.идёт(who) || --this.ждать <= 0) {
            if (this.идёт(who)) {
               who.stop();
            }

            this.trip = -1;
            who.вода().сказатьНаБерегу(who, this.фраза, this.ты, подошёл ? "подошёл к тебе" : "не дошёл до тебя");
            this.фраза = null;
         }
      }
   }

   public void end(BoryaEntity who) {
      if (this.идёт(who)) {
         who.stop();
      }

      who.безЛопаты(false);
      this.фраза = null;
      this.ты = null;
      this.trip = -1;
   }

   public boolean done(BoryaEntity who) {
      return this.фраза == null;
   }

   private boolean идёт(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }
}
