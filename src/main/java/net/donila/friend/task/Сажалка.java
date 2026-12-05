package net.donila.friend.task;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

final class Сажалка {
   static final double РУКА = (double)4.0F;
   static final int ПАУЗА = 12;
   static final int К_ЛУНКЕ = 400;
   private final List<Роща.Лунка> план = new ArrayList();
   private Роща.Лунка сейчас;
   private int пауза;
   private int начал;
   private int посадил;
   private final Посылка посылка = new Посылка();

   void начать(ServerWorld мир, BoryaEntity who, Роща роща) {
      this.сброс();
      this.план.addAll(роща.план(мир, who, who.getRandom()));
      McFriend.LOGGER.info("Боря: роща — сажать {} лунок, саженцев с собой {}", this.план.size(), Роща.вМешке(who));
   }

   boolean пусто() {
      return this.план.isEmpty() && this.сейчас == null;
   }

   int посадил() {
      return this.посадил;
   }

   void сброс() {
      this.план.clear();
      this.сейчас = null;
      this.пауза = 0;
      this.посадил = 0;
      this.посылка.сброс();
   }

   void стоп(BoryaEntity who) {
      if (this.посылка.идёт(who)) {
         who.stop();
      }

   }

   boolean тик(ServerWorld мир, BoryaEntity who, Роща роща) {
      if (this.пауза > 0) {
         --this.пауза;
         return false;
      } else {
         if (this.сейчас == null) {
            if (this.план.isEmpty()) {
               return true;
            }

            this.сейчас = (Роща.Лунка)this.план.remove(0);
            this.начал = who.age;
            this.посылка.сброс();
         }

         BlockPos ц = (BlockPos)this.сейчас.где().get(0);
         Vec3d куда = this.сейчас.где().size() > 1 ? Vec3d.of(ц).add((double)1.0F, (double)0.5F, (double)1.0F) : Vec3d.ofCenter(ц);
         if (who.getEyePos().distanceTo(куда) > (double)4.0F) {
            if (who.age - this.начал > 400) {
               McFriend.LOGGER.info("Боря: роща — до лунки {} не дошёл, следующая", ц.toShortString());
               this.сейчас = null;
               return false;
            } else {
               this.посылка.к(who, ц, куда, (double)1.5F);
               return false;
            }
         } else {
            this.стоп(who);
            if (роща.посадить(мир, who, this.сейчас)) {
               ++this.посадил;
            }

            this.сейчас = null;
            this.пауза = 12;
            return false;
         }
      }
   }
}
