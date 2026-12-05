package net.donila.friend.task;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

public final class Разгрузка implements Task {
   static final int RANK = 1;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
   static final int НЕТ_СУНДУКА = 180;
   static final double ДАЛЬ = (double)64.0F;
   private final КСундуку поход = new КСундуку((double)64.0F);
   private BlockPos решено;
   private long смотрелВ = -4611686018427387904L;
   private boolean кончил;

   public String name() {
      return "кладёт лишнее в сундук";
   }

   public String doing() {
      return this.поход.сундук() == null ? "" : "сундук " + this.поход.сундук().toShortString();
   }

   public int rank() {
      return 1;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         if (!who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.вОбмороке()) {
            World var3 = who.getWorld();
            if (var3 instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)var3;
               Task сейчас = who.tasks().current();
               if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle)) {
                  return false;
               }

               long t = мир.getTime();
               if (t - this.смотрелВ < 20L) {
                  return this.решено != null;
               }

               this.смотрелВ = t;
               this.решено = null;
               if (who.дом().дом() != null && who.запасБлоков().уСвоегоДома(who) && Лишнее.мест(who) >= 9) {
                  this.решено = who.инвентарь().сундук(who, мир, (double)64.0F);
                  if (this.решено == null) {
                     this.смотрелВ = t + 180L;
                  }

                  return this.решено != null;
               }

               return false;
            }
         }

         return false;
      }
   }

   public void begin(BoryaEntity who) {
      this.кончил = false;
      long сейчас = who.getWorld().getTime();
      if (this.решено == null) {
         this.кончил = true;
      } else {
         McFriend.LOGGER.info("Боря: инвентарь — лишнего {} мест, несу в сундук {}", Лишнее.мест(who), this.решено.toShortString());
         this.поход.начать(who, this.решено, сейчас);
         this.решено = null;
      }
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            long var5 = мир.getTime();
            switch (this.поход.тик(who, мир, var5)) {
               case ИДЁТ:
               default:
                  break;
               case ГОТОВО:
                  this.кончил = true;
                  break;
               case НЕ_ДОШЁЛ:
                  who.инвентарь().неДошёл(var5);
                  this.кончил = true;
            }

            return;
         }
      }

   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   public void end(BoryaEntity who) {
      this.поход.стоп(who);
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         this.поход.закрыть(мир);
      }

      if (this.поход.положено > 0) {
         who.инвентарь().разгрузился();
      }

      this.поход.положено = 0;
      this.смотрелВ = who.getWorld().getTime();
   }
}
