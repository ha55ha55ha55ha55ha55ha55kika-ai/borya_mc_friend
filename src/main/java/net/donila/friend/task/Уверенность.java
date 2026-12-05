package net.donila.friend.task;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;

final class Уверенность {
   static final double ЗАПАС = (double)10.0F;
   static final double СЧИТАЕТ = (double)16.0F;
   static final double НА_ТЕБЕ = (double)5.0F;
   static final double НА_ТЕБЕ_НЕ_ИЗ_ТАБЛИЦЫ = (double)2.0F;
   static final double НЕ_ИЗ_ТАБЛИЦЫ = (double)50.0F;
   static final double НИКОГДА = (double)1000.0F;
   private static final float ВЕСЬ_ЗАПАС_ОТ = 0.75F;
   private static final double СЛЕДУЮЩИЙ_ПРИ_РАЗМАХЕ = 0.6666666666666666;
   private static final double КРИПЕР_У_ДОМА = (double)12.0F;
   static final double НЕЙТРАЛЬНЫЙ_ОТ = (double)5.0F;
   static final double УВЕРЕННЫЙ_ОТ = (double)10.0F;

   static double вес(MobEntity м, boolean незеритВесь) {
      EntityType<?> т = м.getType();
      if (т != EntityType.field_20346 && т != EntityType.field_38095 && т != EntityType.field_6119 && т != EntityType.field_6116 && т != EntityType.field_6086 && т != EntityType.field_6078) {
         if (м instanceof SlimeEntity) {
            SlimeEntity слизень = (SlimeEntity)м;
            if (!(м instanceof MagmaCubeEntity)) {
               return слизень.getSize() >= 4 ? (double)8.0F : (double)2.0F;
            }
         }

         if (т != EntityType.field_6125 && т != EntityType.field_6128 && т != EntityType.field_30052) {
            if (т != EntityType.field_6079 && т != EntityType.field_6055) {
               if (т != EntityType.field_6137 && т != EntityType.field_6098 && т != EntityType.field_49148 && т != EntityType.field_6105) {
                  if (т == EntityType.field_6123 && м.getMainHandStack().isOf(Items.field_8547)) {
                     return незеритВесь ? (double)15.0F : (double)1000.0F;
                  } else if (т == EntityType.field_6046) {
                     return Снаряжение.навыкКрипера() ? (double)12.0F : (double)1000.0F;
                  } else if (т != EntityType.field_6051 && т != EntityType.field_6071 && т != EntityType.field_6054 && т != EntityType.field_6123) {
                     if (т == EntityType.field_6084) {
                        return (double)8.0F;
                     } else if (т != EntityType.field_6145 && т != EntityType.field_6042 && т != EntityType.field_6118 && т != EntityType.field_6050 && т != EntityType.field_6059) {
                        return т != EntityType.field_6117 && т != EntityType.field_6091 && т != EntityType.field_6090 ? (double)50.0F : (double)30.0F;
                     } else {
                        return (double)16.0F;
                     }
                  } else {
                     double var10000;
                     if (м instanceof ZombieEntity) {
                        ZombieEntity зомби = (ZombieEntity)м;
                        if (зомби.isBaby()) {
                           var10000 = (double)8.0F;
                           return var10000;
                        }
                     }

                     var10000 = (double)6.0F;
                     return var10000;
                  }
               } else {
                  return Снаряжение.навыкСкелетов() ? (double)15.0F : (double)1000.0F;
               }
            } else {
               return (double)4.0F;
            }
         } else {
            return (double)2.0F;
         }
      } else {
         return (double)1000.0F;
      }
   }

   static boolean вплотную(MobEntity м) {
      EntityType<?> т = м.getType();
      return !Enemies.стрелок(м) && т != EntityType.field_6145 && т != EntityType.field_6046 && т != EntityType.field_6118 && т != EntityType.field_6090 && (т != EntityType.field_6123 || !м.getMainHandStack().isOf(Items.field_8547));
   }

   static double запас(BoryaEntity who) {
      return запас(who, false, (MobEntity)null);
   }

   static double запас(BoryaEntity who, boolean стрелки, MobEntity цель) {
      float доля = who.getHealth() / who.getMaxHealth();
      return ((double)10.0F + Снаряжение.бонус(who, стрелки, цель)) * (double)(доля > 0.75F ? 1.0F : доля);
   }

   static boolean стрелкиВСчёте(BoryaEntity who, MobEntity цель) {
      if (цель != null && Enemies.стрелок(цель)) {
         return true;
      } else {
         Enemies враги = who.враги();

         for(MobEntity м : враги.злые()) {
            if (м.isAlive() && (double)м.distanceTo(who) <= (double)16.0F && враги.знает(м) && Enemies.стрелок(м)) {
               return true;
            }
         }

         return false;
      }
   }

   static double сумма(BoryaEntity who, MobEntity цель) {
      double сумма = (double)0.0F;
      double самый = цель == null ? (double)0.0F : сколько(who, цель);
      Enemies враги = who.враги();

      for(MobEntity м : враги.злые()) {
         if (м.isAlive() && м != цель && !((double)м.distanceTo(who) > (double)16.0F) && враги.знает(м)) {
            сумма += сколько(who, м);
            самый = Math.max(самый, сколько(who, м));
         }
      }

      сумма = цель == null ? сумма : сумма + сколько(who, цель);
      return Снаряжение.умеетРазмах(who) ? самый + (сумма - самый) * 0.6666666666666666 : сумма;
   }

   private static double сколько(BoryaEntity who, MobEntity м) {
      double вес = вес(м, Снаряжение.незеритВесь(who));
      return Threat.наКого(м) instanceof PlayerEntity && вплотную(м) ? вес / (вес == (double)50.0F ? (double)2.0F : (double)5.0F) : вес;
   }

   static boolean осилит(BoryaEntity who, MobEntity цель) {
      return сумма(who, цель) <= запас(who, стрелкиВСчёте(who, цель), цель);
   }

   static Set<String> метки(BoryaEntity who, MobEntity цель) {
      Set<String> метки = new HashSet(Enemies.про(цель));
      Enemies враги = who.враги();
      int ещё = 0;
      boolean разные = false;

      for(MobEntity м : враги.злые()) {
         if (м.isAlive() && м != цель && (double)м.distanceTo(who) <= (double)16.0F && враги.знает(м)) {
            ++ещё;
            разные |= м.getType() != цель.getType();
         }
      }

      if (ещё > 0) {
         метки.add("много");
      }

      if (разные) {
         метки.add("разные");
      }

      if (цель instanceof DrownedEntity) {
         метки.add(цель.isTouchingWater() ? "в воде" : "на суше");
      }

      World var10 = who.getWorld();
      if (var10 instanceof ServerWorld мир) {
         if (мир.isNearOccupiedPointOfInterest(who.getBlockPos())) {
            метки.add("в деревне");
         }
      }

      HomeMemory.Дом дом = who.дом().дом();
      if (цель instanceof CreeperEntity && дом != null && Math.hypot(цель.getX() - дом.x(), цель.getZ() - дом.z()) <= (double)12.0F) {
         метки.add("у дома");
      }

      метки.add(тон(сильнее(who, цель)));
      if (who.getMainHandStack().isEmpty()) {
         метки.add("кулаки");
      }

      return метки;
   }

   static double сильнее(BoryaEntity who, MobEntity цель) {
      return запас(who, стрелкиВСчёте(who, цель), цель) - сумма(who, цель);
   }

   static String тон(double сильнее) {
      return сильнее >= (double)10.0F ? "уверенный" : (сильнее >= (double)5.0F ? "нейтральный" : "неуверенный");
   }

   static String тонДоДраки(BoryaEntity who, MobEntity цель) {
      boolean дерётся = (Fight.всегда || OpenSkills.бой()) && !who.getCommandTags().contains("mcfriend.без_драки");
      return дерётся ? тон(сильнее(who, цель)) : "неуверенный";
   }

   private Уверенность() {
   }
}
