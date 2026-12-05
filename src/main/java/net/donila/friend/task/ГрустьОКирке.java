package net.donila.friend.task;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class ГрустьОКирке implements Task {
   static final int RANK = 12;
   static final long НЕ_МЕНЬШЕ = 60L;
   static final long НЕ_ДОЛЬШЕ = 120L;
   private long с;
   private boolean кончил;
   private Vec3d рука;

   public String name() {
      return "грустит о кирке хозяйки";
   }

   public int rank() {
      return 12;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         World var3 = who.getWorld();
         boolean var10000;
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (who.кирка().грустьДо > мир.getTime() && !who.isTouchingWater()) {
               var10000 = true;
               return var10000;
            }
         }

         var10000 = false;
         return var10000;
      }
   }

   public void begin(BoryaEntity who) {
      this.с = who.getWorld().getTime();
      this.кончил = false;
      who.stop();
      this.рука = УчитсяКопать.гдеРука(who);
      who.eyes().смотреть(this.рука, false);
      McFriend.LOGGER.info("Боря: кирка хозяйки сломалась — стою, грущу");
   }

   public void tick(BoryaEntity who) {
      long сейчас = who.getWorld().getTime();
      who.stop();
      who.eyes().смотреть(this.рука, false);
      if (сейчас >= who.кирка().грустьДо && (!who.bubble().говорит() || сейчас - this.с >= 120L)) {
         this.кончил = true;
      }

   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   public void end(BoryaEntity who) {
      who.кирка().грустьДо = -1L;
      if (this.рука != null) {
         Gaze.отпустить(who, this.рука);
      }

      this.рука = null;
      McFriend.LOGGER.info("Боря: погрустил о кирке хозяйки {} с", (who.getWorld().getTime() - this.с) / 20L);
   }
}
