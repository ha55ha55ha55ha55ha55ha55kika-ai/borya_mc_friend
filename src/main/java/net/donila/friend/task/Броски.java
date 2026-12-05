package net.donila.friend.task;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ПробаПодарка;
import net.donila.friend.entity.BoryaEntity;

public final class Броски {
   public static final double ПОРОГ = 0.65;
   static final double ОСНОВА = (double)-3.0F;
   static final double ВЗГЛЯД = (double)2.5F;
   static final double БЛИЗКО = (double)1.5F;
   static final double УПАЛА = (double)1.5F;
   static final double СТОЯЛ = (double)1.0F;
   static final double УГОЛ_ДА = (double)15.0F;
   static final double УГОЛ_НЕТ = (double)60.0F;
   static final double ДАЛЬ_ДА = (double)3.0F;
   static final double ДАЛЬ_НЕТ = (double)8.0F;
   static final double УПАЛА_ДА = (double)1.5F;
   static final double УПАЛА_НЕТ = (double)3.5F;
   static final double СКОРОСТЬ_ДА = (double)1.0F;
   static final double СКОРОСТЬ_НЕТ = (double)5.0F;
   static final double ЗАМЕЧАЕТ = (double)16.0F;
   static final int ЛЕЧЬ_ДОЛЬШЕ = 30;
   static final int ГЛЯНУТЬ = 20;
   static final double ЗАБЫТЬ_ДАЛЬ = (double)24.0F;
   static final int ЗАБЫТЬ_ПОСЛЕ = 6000;
   static final int СЛЕД = 6;
   private final Map<UUID, Бросок> все = new LinkedHashMap();
   private final Map<UUID, ArrayDeque<Vec3d>> следы = new HashMap();

   public void тик(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         long var12 = мир.getTime();

         for(PlayerEntity ты : мир.getPlayers()) {
            ArrayDeque<Vec3d> след = (ArrayDeque)this.следы.computeIfAbsent(ты.getUuid(), (u) -> new ArrayDeque());
            if ((double)ты.distanceTo(who) > (double)32.0F) {
               след.clear();
            } else {
               след.addLast(ты.getPos());

               while(след.size() > 6) {
                  след.removeFirst();
               }
            }
         }

         for(ItemEntity e : мир.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand((double)16.0F), (в) -> в.isAlive() && в.getItemAge() <= 2 && в.getOwner() instanceof PlayerEntity)) {
            if (!this.все.containsKey(e.getUuid())) {
               Entity var8 = e.getOwner();
               if (var8 instanceof PlayerEntity) {
                  PlayerEntity ты = (PlayerEntity)var8;
                  if (!ты.isSpectator()) {
                     Суд суд = просьба(who, e.getStack(), var12) ? Броски.Суд.ПРОСЬБА : Броски.Суд.ЛЕТИТ;
                     this.все.put(e.getUuid(), new Бросок(e, ты, угол(ты, who), (double)ты.distanceTo(who), this.скорость(ты), суд, var12));
                     if (суд == Броски.Суд.ПРОСЬБА) {
                        boolean var10000;
                        label91: {
                           Task var11 = who.tasks().current();
                           if (var11 instanceof Поесть) {
                              Поесть поесть = (Поесть)var11;
                              if (!поесть.просит() && поесть.ищетСебе(who)) {
                                 var10000 = true;
                                 break label91;
                              }
                           }

                           var10000 = false;
                        }

                        boolean ищет = var10000;
                        McFriend.LOGGER.info("Боря: {} от тебя — {}, беру без суда", e.getStack().getName().getString(), ищет ? "голоден, ищу еду" : "это я сам просил");
                     }
                  }
               }
            }
         }

         Iterator<Map.Entry<UUID, Бросок>> it = this.все.entrySet().iterator();

         while(it.hasNext()) {
            Бросок б = (Бросок)((Map.Entry)it.next()).getValue();
            ItemEntity e = б.вещь;
            if (e.isAlive() && e.getWorld() == мир && !((double)e.distanceTo(who) > (double)24.0F) && e.getItemAge() <= 6000) {
               if (б.суд == Броски.Суд.ЛЕТИТ) {
                  boolean легла = e.isOnGround() || e.isTouchingWater() || e.getItemAge() > 5 && e.getVelocity().lengthSquared() < 4.0E-4 || e.getItemAge() >= 30 || !e.cannotPickup();
                  if (легла) {
                     this.судить(who, б, var12);
                  }
               }
            } else {
               it.remove();
            }
         }

      }
   }

   private void судить(BoryaEntity who, Бросок б, long сейчас) {
      double dx = б.вещь.getX() - who.getX();
      double dz = б.вещь.getZ() - who.getZ();
      б.упала = Math.sqrt(dx * dx + dz * dz);
      double взгляд = (double)2.5F * доля(б.угол, (double)15.0F, (double)60.0F);
      double близко = (double)1.5F * доля(б.даль, (double)3.0F, (double)8.0F);
      double рядом = (double)1.5F * доля(б.упала, (double)1.5F, (double)3.5F);
      double стоял = (double)1.0F * доля(б.скорость, (double)1.0F, (double)5.0F);
      б.процент = (double)1.0F / ((double)1.0F + Math.exp(-((double)-3.0F + взгляд + близко + рядом + стоял)));
      б.суд = б.процент >= 0.65 ? Броски.Суд.ПОДАРОК : Броски.Суд.МУСОР;
      б.судилВ = сейчас;
      String что = б.вещь.getStack().getName().getString();
      McFriend.LOGGER.info("Боря: {} — {} {}% (повёрнут {}°, ты в {} бл, легла в {} бл, шёл {} бл/с)", new Object[]{что, б.суд == Броски.Суд.ПОДАРОК ? "подарок" : "мусор, не беру", Math.round(б.процент * (double)100.0F), String.format(Locale.ROOT, "%.0f", б.угол), String.format(Locale.ROOT, "%.1f", б.даль), String.format(Locale.ROOT, "%.1f", б.упала), String.format(Locale.ROOT, "%.1f", б.скорость)});
      if (who.getCommandTags().contains("mcfriend.proba_podarka")) {
         ПробаПодарка.сказать(б.кто, что, б.процент, б.суд == Броски.Суд.ПОДАРОК, б.угол, взгляд, б.даль, близко, б.упала, рядом, б.скорость, стоял);
      }

   }

   static boolean просьба(BoryaEntity who, ItemStack s, long сейчас) {
      if (s.contains(DataComponentTypes.field_50075)) {
         Task var5 = who.tasks().current();
         if (var5 instanceof Поесть) {
            Поесть поесть = (Поесть)var5;
            if (поесть.просит() || поесть.ищетСебе(who) && Поесть.можноИзРук(s)) {
               return true;
            }
         }

         if (who.голод().кусочекЖдёт(сейчас)) {
            return true;
         }
      }

      if (s.isIn(ItemTags.field_42612) && Инструменты.ждётТопор(who)) {
         return true;
      } else if (!who.запасДерева().просит(who, s) && !who.запасЖелеза().просит(who, s)) {
         if (who.снаряжение().ждёт()) {
            if (who.снаряжение().ждётБроню()) {
               if (s.getItem() instanceof ArmorItem) {
                  return true;
               }
            } else if (s.isIn(ItemTags.field_42611)) {
               return true;
            }
         }

         return Рыба.рыба(s) && who.рыба().ждёт(сейчас);
      } else {
         return true;
      }
   }

   static double угол(PlayerEntity ты, Entity к) {
      double dx = к.getX() - ты.getX();
      double dz = к.getZ() - ты.getZ();
      if (dx * dx + dz * dz < 1.0E-4) {
         return (double)0.0F;
      } else {
         double надо = Math.toDegrees(Math.atan2(-dx, dz));
         return Math.abs(MathHelper.wrapDegrees((double)ты.getYaw() - надо));
      }
   }

   double скорость(PlayerEntity ты) {
      ArrayDeque<Vec3d> след = (ArrayDeque)this.следы.get(ты.getUuid());
      if (след != null && след.size() >= 2) {
         Vec3d было = (Vec3d)след.peekFirst();
         Vec3d стало = (Vec3d)след.peekLast();
         double dx = стало.x - было.x;
         double dz = стало.z - было.z;
         return Math.sqrt(dx * dx + dz * dz) * (double)20.0F / (double)(след.size() - 1);
      } else {
         return (double)0.0F;
      }
   }

   static double доля(double x, double да, double нет) {
      return MathHelper.clamp((нет - x) / (нет - да), (double)0.0F, (double)1.0F);
   }

   public boolean мусор(ItemEntity e) {
      Бросок б = (Бросок)this.все.get(e.getUuid());
      return б != null && б.суд == Броски.Суд.МУСОР;
   }

   public boolean ждётСуда(ItemEntity e) {
      Бросок б = (Бросок)this.все.get(e.getUuid());
      return б != null && б.суд == Броски.Суд.ЛЕТИТ;
   }

   public Boolean судил(ItemEntity e) {
      Бросок б = (Бросок)this.все.get(e.getUuid());
      return б != null && б.суд != Броски.Суд.ЛЕТИТ ? б.взять() : null;
   }

   public ItemEntity ближнийПодарок(BoryaEntity who, Predicate<ItemStack> какой) {
      ItemEntity ближний = null;

      for(Бросок б : this.все.values()) {
         ItemEntity e = б.вещь;
         if (б.взять() && !б.недойти && e.isAlive() && какой.test(e.getStack()) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && !((double)e.distanceTo(who) > (double)8.0F) && (ближний == null || e.squaredDistanceTo(who) < ближний.squaredDistanceTo(who))) {
            ближний = e;
         }
      }

      return ближний;
   }

   public void недойти(ItemEntity e) {
      Бросок б = (Бросок)this.все.get(e.getUuid());
      if (б != null) {
         б.недойти = true;
      }

   }

   public ItemEntity глядеть(long сейчас) {
      Бросок последний = null;

      for(Бросок б : this.все.values()) {
         boolean глядит = б.суд == Броски.Суд.ЛЕТИТ || б.суд == Броски.Суд.ПРОСЬБА && сейчас - б.бросилВ <= 50L || б.судилВ >= 0L && сейчас - б.судилВ <= 20L;
         if (глядит && б.вещь.isAlive() && (последний == null || б.бросилВ >= последний.бросилВ)) {
            последний = б;
         }
      }

      return последний != null ? последний.вещь : null;
   }

   public boolean мусорРядом(PlayerEntity ты, BoryaEntity who) {
      for(Бросок б : this.все.values()) {
         if (б.суд == Броски.Суд.МУСОР && б.кто == ты && б.вещь.isAlive() && (double)б.вещь.distanceTo(who) <= (double)8.0F) {
            return true;
         }
      }

      return false;
   }

   public int этоТебе(PlayerEntity ты, BoryaEntity who) {
      int стало = 0;

      for(Бросок б : this.все.values()) {
         if (б.суд == Броски.Суд.МУСОР && б.кто == ты && б.вещь.isAlive() && (double)б.вещь.distanceTo(who) <= (double)8.0F) {
            б.суд = Броски.Суд.ПОДАРОК;
            б.недойти = false;
            ++стало;
         }
      }

      McFriend.LOGGER.info("Боря: «Это тебе» — {} мусорных стали подарками", стало);
      return стало;
   }

   public static enum Суд {
      ЛЕТИТ,
      ПОДАРОК,
      МУСОР,
      ПРОСЬБА;

      // $FF: synthetic method
      private static Суд[] $values() {
         return new Суд[]{ЛЕТИТ, ПОДАРОК, МУСОР, ПРОСЬБА};
      }
   }

   public static final class Бросок {
      final ItemEntity вещь;
      final PlayerEntity кто;
      final double угол;
      final double даль;
      final double скорость;
      Суд суд;
      double процент = (double)-1.0F;
      double упала = (double)-1.0F;
      long судилВ = -1L;
      long бросилВ;
      boolean недойти;

      Бросок(ItemEntity вещь, PlayerEntity кто, double угол, double даль, double скорость, Суд суд, long бросилВ) {
         this.вещь = вещь;
         this.кто = кто;
         this.угол = угол;
         this.даль = даль;
         this.скорость = скорость;
         this.суд = суд;
         this.бросилВ = бросилВ;
      }

      boolean взять() {
         return this.суд == Броски.Суд.ПОДАРОК || this.суд == Броски.Суд.ПРОСЬБА;
      }
   }
}
