package net.donila.friend.task;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;

public final class Hide implements Task {
   static final int RANK = 2;
   static final double РЯДОМ = (double)2.0F;
   static final int ДОШАГНУТЬ = 2;
   static final double ОТ_МЕСТА = (double)4.0F;
   static final int ИДТИ = 1200;
   public static final String СПРЯТАЛСЯ = "спрятался от дождя";
   private Shelter.Место место;
   private int trip = -1;
   private int шёл;
   private boolean кончил;
   private int дошагивал;
   static final double СТОБОЙ_УКРЫТИЕ = (double)24.0F;
   static final int СУХО_ВОКРУГ = 4;

   public String name() {
      return "укрыться";
   }

   public int rank() {
      return 2;
   }

   public String doing() {
      return this.место == null ? "" : "идёт в укрытие: " + this.место.словами();
   }

   public static boolean сТобойПрячется(BoryaEntity who) {
      if (who.switched("ходить за мной") && who.погода().снаружиДождь() && who.тыОстановился()) {
         PlayerEntity ты = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), (double)-1.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
         if (ты != null && сухоУТебя(who, ты)) {
            return false;
         } else if (who.погода().вУкрытии()) {
            return ты == null || Math.hypot(who.getX() - ты.getX(), who.getZ() - ты.getZ()) <= (double)24.0F;
         } else {
            Shelter.Место м = who.укрытие().место();
            return м != null && ты != null && м.вид() != Shelter.Вид.ТУТ && Math.hypot((double)м.где().getX() + (double)0.5F - ты.getX(), (double)м.где().getZ() + (double)0.5F - ты.getZ()) <= (double)24.0F;
         }
      } else {
         return false;
      }
   }

   static boolean сухоУТебя(BoryaEntity who, PlayerEntity ты) {
      World мир = who.getWorld();
      BlockPos тут = ты.getBlockPos().up();

      for(int dx = -4; dx <= 4; ++dx) {
         for(int dz = -4; dz <= 4; ++dz) {
            if (dx * dx + dz * dz <= 16 && мир.hasRain(тут.method_10069(dx, 0, dz))) {
               return false;
            }
         }
      }

      return true;
   }

   public boolean claims(BoryaEntity who) {
      Weather погода = who.погода();
      if (погода.снаружиДождь() && !who.ordered()) {
         if (who.вПутиДомой()) {
            return false;
         } else if (who.switched("ходить за мной") && !сТобойПрячется(who)) {
            return false;
         } else {
            Shelter.Место м = who.укрытие().место();
            if (м != null && м.вид() != Shelter.Вид.ТУТ && !дошёл(who, м.где())) {
               boolean дом = м.вид() == Shelter.Вид.ДОМ || м.вид() == Shelter.Вид.ДОМ_У_ПЕЧКИ;
               BlockPos спрятался = who.укрытие().спрятался();
               boolean неТам = спрятался == null || Math.sqrt(спрятался.getSquaredDistance(м.где())) > (double)1.5F;
               return !сухо(who) || дом && (неТам || Math.sqrt(who.getBlockPos().getSquaredDistance(м.где())) > (double)4.5F);
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public void begin(BoryaEntity who) {
      this.место = who.укрытие().место();
      this.шёл = 0;
      this.кончил = false;
      this.trip = -1;
      this.дошагивал = 0;
      if (this.место == null) {
         this.кончил = true;
      } else {
         who.удирает(true);
         who.безЛопаты(true);
         if (!who.sendTo(this.место.где())) {
            this.неДошёл(who, "ноги не взяли цель");
         } else {
            this.trip = who.trip();
            McFriend.LOGGER.info("Боря: иду в укрытие — {} ({})", this.место.словами(), this.место.где().toShortString());
         }
      }
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил && this.место != null) {
         if (!who.getWorld().isRaining()) {
            if (this.идёт(who)) {
               who.stop();
            }

            this.кончил = true;
            McFriend.LOGGER.info("Боря: дождь кончился — в укрытие не бегу");
         } else if (дошёл(who, this.место.где())) {
            if (this.идёт(who)) {
               who.stop();
            }

            this.дошёлСюда(who);
         } else if (!this.идёт(who)) {
            double даль = Math.sqrt(who.getBlockPos().getSquaredDistance(this.место.где()));
            if (даль <= (double)2.0F && this.дошагивал < 2 && who.sendTo(this.место.где())) {
               ++this.дошагивал;
               this.trip = who.trip();
            } else if (даль <= (double)2.0F && сухо(who)) {
               this.дошёлСюда(who);
            } else {
               this.неДошёл(who, String.format(Locale.ROOT, "ноги встали в %.1f бл от места", даль));
            }
         } else {
            if (++this.шёл > 1200) {
               who.stop();
               this.неДошёл(who, "за 60 с не дошёл");
            }

         }
      }
   }

   private void дошёлСюда(BoryaEntity who) {
      this.кончил = true;
      who.укрытие().спрятался(this.место.где());
      who.оДожде().спрятался(who, this.место.вид());
      who.diary().write(who.getWorld().getTime(), "спрятался от дождя", this.место.вид().слово, "", 1, "укрыться", who.погода().сейчас().что().слово);
      McFriend.LOGGER.info("Боря: спрятался от дождя — {}", this.место.вид().слово);
   }

   private void неДошёл(BoryaEntity who, String почему) {
      this.кончил = true;
      McFriend.LOGGER.info("Боря: до укрытия не дошёл — {}", почему);
      who.укрытие().неудача(who, this.место.где());
   }

   public void end(BoryaEntity who) {
      if (this.идёт(who)) {
         who.stop();
      }

      who.удирает(false);
      who.безЛопаты(false);
      this.trip = -1;
      this.место = null;
   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   private boolean идёт(BoryaEntity who) {
      return this.trip >= 0 && who.trip() == this.trip;
   }

   static boolean дошёл(BoryaEntity who, BlockPos где) {
      return who.getBlockPos().equals(где);
   }

   static boolean сухо(BoryaEntity who) {
      World var2 = who.getWorld();
      boolean var10000;
      if (var2 instanceof ServerWorld мир) {
         if (Shelter.сухо(мир, who.getBlockPos())) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   static {
      Diary.класс("спрятался от дождя", Diary.Класс.ВПЕЧАТЛЕНИЯ);
   }
}
