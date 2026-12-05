package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public final class ЗаПодарком implements Task {
   static final int RANK = 11;
   private final Pickup ноги = new Pickup();

   public String name() {
      return "за подарком на ходу";
   }

   public int rank() {
      return 11;
   }

   public boolean claims(BoryaEntity who) {
      return who.tasks().current() instanceof Follow && this.ноги.claims(who);
   }

   public void begin(BoryaEntity who) {
      this.ноги.begin(who);
   }

   public void tick(BoryaEntity who) {
      this.ноги.tick(who);
   }

   public void end(BoryaEntity who) {
      this.ноги.end(who);
   }

   public boolean done(BoryaEntity who) {
      return this.ноги.done(who);
   }

   public String doing() {
      return this.ноги.doing();
   }
}
