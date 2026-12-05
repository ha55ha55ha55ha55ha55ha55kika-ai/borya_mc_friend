package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class ПодбираетРуду implements Task {
   static final int RANK = 11;
   static final int ДОЛЬШЕ = 300;
   private ItemEntity что;
   private int с;
   private final Посылка посылка = new Посылка();

   public String name() {
      return "подбирает твою руду";
   }

   public String doing() {
      return "идёт за рудой";
   }

   public int rank() {
      return 11;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return this.что != null && this.что.isAlive();
      } else {
         return who.подЗемлёй().обронил() != null && ПодЗемлёй.свободен(who);
      }
   }

   public void begin(BoryaEntity who) {
      this.что = who.подЗемлёй().обронил();
      this.с = who.age;
      this.посылка.сброс();
      if (this.что != null) {
         ItemEntity вещь = this.что;
         who.хочу("твоя руда", (лежит) -> лежит == вещь, who.getWorld().getTime() + 300L + 40L);
         McFriend.LOGGER.info("Боря: под землёй — ты обронил руду ({}), подберу: {}", вещь.getStack().getName().getString(), вещь.getBlockPos().toShortString());
      }
   }

   public void tick(BoryaEntity who) {
      if (this.что != null && this.что.isAlive()) {
         Gaze.глазами(who, (Entity)this.что);
         if (Pickup.достаёт(who, this.что)) {
            who.stop();
         } else {
            this.посылка.к(who, this.что.getBlockPos(), this.что.getPos(), (double)1.5F);
         }
      }
   }

   public boolean done(BoryaEntity who) {
      return this.что == null || !this.что.isAlive() || who.age - this.с > 300;
   }

   public void end(BoryaEntity who) {
      who.stop();
      who.неХочу("твоя руда");
      if (this.что != null) {
         Gaze.отпустить(who, this.что);
         if (this.что.isAlive() && who.age - this.с > 300) {
            who.подЗемлёй().недостал(this.что);
            McFriend.LOGGER.info("Боря: под землёй — твою руду не достать, оставляю: {}", this.что.getBlockPos().toShortString());
         }
      }

      this.что = null;
   }
}
