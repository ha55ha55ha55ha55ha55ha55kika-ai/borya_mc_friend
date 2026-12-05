package net.donila.friend.task;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;

public final class Тушится implements Task {
   static final int RANK = 57;
   static final int ШАГОВ = 8;
   static final int ВНИЗ = 3;
   static final double ЗЛОЙ_БЛИЖЕ = (double)8.0F;
   private static final double НАИСКОСЬ = Math.sqrt((double)2.0F);
   static final int ИСКАТЬ_КАЖДЫЕ = 5;
   static final int БЕЖАТЬ = 160;
   static final int НЕ_ИСКАТЬ = 60;
   private BlockPos куда;
   private boolean подДождь;
   private int с;
   private int искалВ = -1073741824;
   private BlockPos нашёл;
   private int неИскатьДо;
   private boolean кончил;

   public String name() {
      return "тушится";
   }

   public int rank() {
      return 57;
   }

   public String doing() {
      return this.подДождь ? "горит, бежит под дождь" : "горит, бежит в воду";
   }

   public boolean claims(BoryaEntity who) {
      if (who.isOnFire() && !who.isTouchingWater() && !who.isInLava() && !who.isSleeping() && !who.вОбмороке() && !who.hasVehicle() && who.age >= this.неИскатьДо) {
         Task дело = who.tasks().current();
         if (!(дело instanceof Fight) && !who.дерётсяСейчас()) {
            if (дело instanceof Foe) {
               Foe foe = (Foe)дело;
               if (!foe.провожают()) {
                  return false;
               }
            }

            if (!(дело instanceof Faint) && !(дело instanceof Fallen) && !(дело instanceof Замурован) && who.враги().нацелился(who) == null && who.враги().ближний(who, (double)8.0F) == null) {
               if (who.age - this.искалВ >= 5) {
                  this.искалВ = who.age;
                  this.нашёл = куда(who);
               }

               return this.нашёл != null;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   static BlockPos куда(BoryaEntity who) {
      World мир = who.getWorld();
      double рост = (double)who.getHeight();
      boolean дождь = мир.isRaining();
      BlockPos старт = who.getBlockPos();
      PriorityQueue<Путь> очередь = new PriorityQueue((а, б) -> Double.compare(а.блоков(), б.блоков()));
      Map<BlockPos, Double> лучше = new HashMap();
      очередь.add(new Путь(старт, (double)0.0F));
      лучше.put(старт, (double)0.0F);

      while(!очередь.isEmpty()) {
         Путь п = (Путь)очередь.poll();
         BlockPos где = п.где();
         if (!(п.блоков() > (Double)лучше.getOrDefault(где, Double.MAX_VALUE))) {
            if (п.блоков() > (double)0.0F && (Terrain.wet(мир, где) || дождь && мир.hasRain(где.up()))) {
               return где;
            }

            for(int dx = -1; dx <= 1; ++dx) {
               for(int dz = -1; dz <= 1; ++dz) {
                  if (dx != 0 || dz != 0) {
                     boolean наискось = dx != 0 && dz != 0;
                     if (!наискось || свободно(мир, где.method_10069(dx, 0, 0)) && свободно(мир, где.method_10069(0, 0, dz))) {
                        double блоков = п.блоков() + (наискось ? НАИСКОСЬ : (double)1.0F);
                        BlockPos рядом = блоков <= (double)8.0F ? следующая(мир, где.method_10069(dx, 0, dz), рост) : null;
                        if (рядом != null && блоков < (Double)лучше.getOrDefault(рядом, Double.MAX_VALUE)) {
                           лучше.put(рядом, блоков);
                           очередь.add(new Путь(рядом, блоков));
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean свободно(World мир, BlockPos клетка) {
      return Terrain.passable(мир, клетка) && Terrain.passable(мир, клетка.up());
   }

   private static BlockPos следующая(World мир, BlockPos клетка, double рост) {
      if (годится(мир, клетка, рост)) {
         return клетка;
      } else if (Terrain.passable(мир, клетка.up(2)) && годится(мир, клетка.up(), рост)) {
         return клетка.up();
      } else if (!Terrain.passable(мир, клетка)) {
         return null;
      } else {
         for(int вниз = 1; вниз <= 3; ++вниз) {
            BlockPos ниже = клетка.method_10087(вниз);
            if (годится(мир, ниже, рост)) {
               return ниже;
            }

            if (!Terrain.passable(мир, ниже)) {
               return null;
            }
         }

         return null;
      }
   }

   private static boolean годится(World мир, BlockPos ноги, double рост) {
      return Terrain.wet(мир, ноги) && Terrain.passable(мир, ноги.up()) || Terrain.standable(мир, ноги, рост);
   }

   public void begin(BoryaEntity who) {
      this.с = who.age;
      this.кончил = false;
      this.куда = this.нашёл != null ? this.нашёл : куда(who);
      if (this.куда == null) {
         this.кончил = true;
      } else {
         this.подДождь = !Terrain.wet(who.getWorld(), this.куда);
         who.вплавь(true);
         if (!who.sendTo(this.куда)) {
            this.кончил = true;
            this.неИскатьДо = who.age + 60;
         } else {
            McFriend.LOGGER.info("Боря: горю — бегу {} {}", this.подДождь ? "под дождь" : "в воду", this.куда.toShortString());
         }
      }
   }

   public void tick(BoryaEntity who) {
      if (!who.isOnFire()) {
         McFriend.LOGGER.info("Боря: потушился за {} тиков{}", who.age - this.с, who.isTouchingWater() ? ", в воде" : "");
         this.кончил = true;
      } else {
         if (who.age - this.с > 160) {
            McFriend.LOGGER.info("Боря: горю — к {} не добежал за {} с, бросаю", this.куда.toShortString(), 8);
            this.кончил = true;
            this.неИскатьДо = who.age + 60;
         }

      }
   }

   public boolean done(BoryaEntity who) {
      return this.кончил || !who.isOnFire();
   }

   public void end(BoryaEntity who) {
      who.вплавь(false);
      who.stop();
      this.куда = null;
      this.нашёл = null;
   }

   private static record Путь(BlockPos где, double блоков) {
   }
}
