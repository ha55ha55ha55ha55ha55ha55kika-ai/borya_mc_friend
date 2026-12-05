package net.donila.friend.task;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class ЗаСаженцами implements Task {
   static final int RANK = 1;
   public static final String ИМЯ = "собирает саженцы";
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   static final int СОБИРАТЬ = 1200;
   static final int ЕЩЁ_ДЕРЕВО = 600;
   static final int СОБИРАТЬ_ДОЛЬШЕ = 3600;
   private List<Роща.Срубленное> решено = List.of();
   private List<Роща.Срубленное> цель = List.of();
   private Шаг шаг;
   private long смотрелВ;
   private boolean кончил;
   private int начал;
   private int собирать;
   private final Посылка посылка;
   private final Сажалка сажалка;
   private final ИзРощиДомой домой;

   public ЗаСаженцами() {
      this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
      this.смотрелВ = -4611686018427387904L;
      this.посылка = new Посылка();
      this.сажалка = new Сажалка();
      this.домой = new ИзРощиДомой();
   }

   public String name() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 1 -> var10000 = "сажает рощу";
         case 2 -> var10000 = "идёт домой";
         default -> var10000 = "собирает саженцы";
      }

      return var10000;
   }

   public int rank() {
      return 1;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (Роща.свободен(who)) {
               long сейчас = мир.getTime();
               if (сейчас - this.смотрелВ < 40L) {
                  return !this.решено.isEmpty();
               }

               this.смотрелВ = сейчас;
               this.решено = List.of();
               HomeMemory.Дом дом = who.дом().дом();
               if (дом != null && Роща.можноИдти(мир, who) && Роща.сундукСМестом(мир, who, дом) != null) {
                  List<Роща.Срубленное> к = who.роща().заход(мир, who);
                  if (к.stream().anyMatch((с) -> Роща.льёт(мир, с.низ()))) {
                     return false;
                  }

                  this.решено = к;
                  return !this.решено.isEmpty();
               }

               return false;
            }
         }

         return false;
      }
   }

   public void begin(BoryaEntity who) {
      this.цель = this.решено;
      this.решено = List.of();
      this.кончил = this.цель.isEmpty();
      this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
      this.начал = who.age;
      this.собирать = Math.min(3600, 1200 + Math.max(0, this.цель.size() - 1) * 600);
      this.посылка.сброс();
      this.сажалка.сброс();
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            who.роща().отпустить();
            List var5 = this.цель.stream().map(Роща.Срубленное::рамка).toList();
            who.хочу("собирает саженцы", (e) -> var5.stream().anyMatch((р) -> р.contains(e.getPos())) && Wood.упавшееСДерева(e.getStack()) && !(e.getOwner() instanceof PlayerEntity), мир.getTime() + (long)this.собирать + 200L);
            boolean ещёРаз = this.цель.stream().allMatch((с) -> с.заходов() > 0);
            McFriend.LOGGER.info("Боря: роща — иду за саженцами к деревьям ({}): {}{}{}", new Object[]{this.цель.size(), this.цель.stream().map((с) -> с.низ().toShortString()).collect(Collectors.joining("; ")), ещёРаз ? ", ещё раз: нападало после" : "", this.цель.stream().anyMatch(Роща.Срубленное::вРоще) ? " (есть в роще)" : ""});
            if (!ещёРаз && Роща.тыРядом(who)) {
               Remark.сказать(who, Lines.САЖЕНЦЫ_ИДУ, this, who.роща().метки());
            }

            return;
         }
      }

   }

   public void tick(BoryaEntity who) {
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            switch (this.шаг.ordinal()) {
               case 1:
                  if (this.сажалка.тик(мир, who, who.роща())) {
                     McFriend.LOGGER.info("Боря: роща — посадил у срубленного {}, саженцев с собой {}", this.сажалка.посадил(), Роща.вМешке(who));
                     this.дальше(мир, who);
                  }
                  break;
               case 2:
                  if (this.домой.тик(мир, who)) {
                     this.кончил = true;
                  }
                  break;
               default:
                  List<ItemEntity> лежит = this.цель.stream().flatMap((с) -> Роща.лежит(мир, с).stream()).distinct().toList();
                  if (!лежит.isEmpty() && who.age - this.начал <= this.собирать) {
                     Stream var10000 = лежит.stream();
                     Objects.requireNonNull(who);
                     ItemEntity ближе = (ItemEntity)var10000.min(Comparator.comparingDouble(who::squaredDistanceTo)).orElseThrow();
                     this.посылка.к(who, ближе.getBlockPos(), ближе.getPos(), (double)1.5F);
                     return;
                  }

                  who.неХочу("собирает саженцы");
                  who.роща().собрал(this.цель);
                  if (this.посылка.идёт(who)) {
                     who.stop();
                  }

                  McFriend.LOGGER.info("Боря: роща — собрал у деревьев ({}), саженцев с собой {}{}", new Object[]{this.цель.size(), Роща.вМешке(who), лежит.isEmpty() ? "" : ", остальное не достал"});
                  if (this.цель.stream().anyMatch(Роща.Срубленное::вРоще) && Роща.вМешке(who) > 0) {
                     this.сажалка.начать(мир, who, who.роща());
                     if (!this.сажалка.пусто()) {
                        this.шаг = ЗаСаженцами.Шаг.САЖАТЬ;
                        return;
                     }
                  }

                  this.дальше(мир, who);
            }

            return;
         }
      }

   }

   private void дальше(ServerWorld мир, BoryaEntity who) {
      if (Роща.вМешке(who) > 0) {
         who.роща().держать(мир.getTime());
         this.кончил = true;
      } else if (this.шаг == ЗаСаженцами.Шаг.САЖАТЬ && !who.запасБлоков().уСвоегоДома(who)) {
         this.шаг = ЗаСаженцами.Шаг.ДОМОЙ;
         this.домой.начать(who);
      } else {
         this.кончил = true;
      }
   }

   public boolean done(BoryaEntity who) {
      if (!this.кончил) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (this.шаг == ЗаСаженцами.Шаг.ДОМОЙ) {
               return false;
            }

            return Роща.пораБросить(мир, who) || Роща.льёт(мир, who.getBlockPos());
         }
      }

      return true;
   }

   public void end(BoryaEntity who) {
      who.неХочу("собирает саженцы");
      if (this.посылка.идёт(who)) {
         who.stop();
      }

      this.сажалка.стоп(who);
      this.сажалка.сброс();
      this.домой.стоп(who);
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (!this.кончил && Роща.льёт(мир, who.getBlockPos())) {
            who.роща().держать(мир.getTime());
         }

         this.смотрелВ = мир.getTime();
      }

      this.цель = List.of();
      this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
      this.кончил = false;
   }

   public String doing() {
      String var10000;
      switch (this.шаг.ordinal()) {
         case 1 -> var10000 = "сажает у срубленного";
         case 2 -> var10000 = "домой";
         default -> var10000 = this.цель.isEmpty() ? "" : "к деревьям " + this.цель.size();
      }

      return var10000;
   }

   private static enum Шаг {
      СОБИРАТЬ,
      САЖАТЬ,
      ДОМОЙ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{СОБИРАТЬ, САЖАТЬ, ДОМОЙ};
      }
   }
}
