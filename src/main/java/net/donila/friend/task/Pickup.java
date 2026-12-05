package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;

public final class Pickup implements Task {
   static final int RANK = 3;
   static final double ДАЛЬ = (double)8.0F;
   static final int ДОЛЬШЕ = 200;
   static final int ПЕРЕПОСЛАТЬ = 20;
   private ItemEntity что;
   private int с;
   private int послалВ;
   private boolean дотянулся;
   private BlockPos куда;

   public String name() {
      return "поднимает, что ты бросил";
   }

   public int rank() {
      return 3;
   }

   public boolean claims(BoryaEntity who) {
      ItemEntity e = who.брошеноМне();
      return e != null && лежит(e) && !достаёт(who, e) && (double)e.distanceTo(who) <= (double)8.0F && !who.isSleeping() && !who.цветокМусор(e);
   }

   public void begin(BoryaEntity who) {
      this.что = who.брошеноМне();
      this.с = who.age;
      this.послалВ = -1073741824;
      this.дотянулся = false;
      this.куда = null;
   }

   public void tick(BoryaEntity who) {
      if (this.что != null && this.что.isAlive()) {
         Gaze.глазами(who, (Entity)this.что);
         if (достаёт(who, this.что)) {
            if (!this.дотянулся) {
               this.дотянулся = true;
               McFriend.LOGGER.info("Боря: дотянулся до {} — жду, когда можно поднять", this.что.getStack().getName().getString());
            }

            who.stop();
         } else {
            if (who.age - this.послалВ >= 20 && (who.цельХода() == null || this.куда == null || this.что.getBlockPos().getSquaredDistance(this.куда) > (double)2.25F)) {
               this.куда = this.что.getBlockPos();
               boolean пошёл = who.sendTo(this.куда);
               this.послалВ = who.age;
               McFriend.LOGGER.info("Боря: иду за {}, до неё {} бл{}", new Object[]{this.что.getStack().getName().getString(), String.format(Locale.ROOT, "%.1f", this.что.distanceTo(who)), пошёл ? "" : " — ноги не пошли"});
            }

         }
      }
   }

   public void end(BoryaEntity who) {
      who.stop();
      Gaze.отпустить(who, this.что);
      if (this.что != null && this.что.isAlive() && who.age - this.с > 200) {
         McFriend.LOGGER.info("Боря: за {} не дошёл за 10 с (до неё {} бл{}), бросаю", new Object[]{this.что.getStack().getName().getString(), String.format(Locale.ROOT, "%.1f", this.что.distanceTo(who)), this.дотянулся ? ", дотягивался" : ""});
         who.броски().недойти(this.что);
      }

      this.что = null;
   }

   public boolean done(BoryaEntity who) {
      return this.что == null || !this.что.isAlive() || who.age - this.с > 200 || (double)this.что.distanceTo(who) > (double)12.0F;
   }

   public String doing() {
      return "идёт за вещью";
   }

   static boolean лежит(ItemEntity e) {
      return e.isOnGround() || e.getVelocity().lengthSquared() < 0.01;
   }

   static boolean достаёт(BoryaEntity who, ItemEntity e) {
      double рука = Settings.get().pickupReach();
      return who.getBoundingBox().expand(рука, (double)0.5F, рука).intersects(e.getBoundingBox());
   }
}
