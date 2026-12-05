package net.donila.friend.meter;

import net.minecraft.nbt.NbtCompound;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Faint;

public final class Tiredness {
   public static final double КОПАТЬ = (double)2.0F;
   public static final double СТРОИТЬ = (double)1.5F;
   public static final double ПЛЫТЬ = (double)1.5F;
   public static final double БЕЖАТЬ = 1.1;
   public static final double ГОЛОДЕН = 1.2;
   public static final double ОЧЕНЬ_ГОЛОДЕН = (double)2.0F;
   public static final double НОЧЬ_ТИКОВ = (double)10918.0F;
   public static final double ЗА_ТИК_СНА = 9.159186664224216E-4;
   public static final double УСТАЛ = (double)3.0F;
   public static final double БЕЗ_СИЛ = (double)1.0F;
   public static final double ОТДОХНУЛ = (double)5.0F;
   private double отнялГолод;
   private long былДень = -1L;
   private boolean отдыхает;
   private boolean отказалЗаМной;

   public void tick(BoryaEntity who) {
      Meter энергия = who.meters().get("энергия");
      if (энергия != null) {
         long день = who.getWorld().getTimeOfDay();
         long прошло = this.былДень < 0L ? 1L : день - this.былДень;
         this.былДень = день;
         if (энергия.value() <= (double)1.0F) {
            this.отдыхает = true;
         } else if (энергия.value() >= (double)5.0F) {
            this.отдыхает = false;
            this.отказалЗаМной = false;
         }

         if (Faint.лежит(who)) {
            энергия.speed((double)0.0F);
            энергия.add(8.333333333333334E-4);
            if (прошло > 400L && энергия.value() < (double)3.0F) {
               энергия.set((double)3.0F);
            }

         } else if (who.вОбмороке()) {
            энергия.speed((double)0.0F);
         } else if (who.isSleeping()) {
            long спал = Math.max(1L, прошло);
            энергия.speed((double)0.0F);
            энергия.add(9.159186664224216E-4 * (double)спал);
            if (who.getHealth() < who.getMaxHealth()) {
               who.heal((float)((double)(who.getMaxHealth() * (float)спал) / (double)10918.0F));
            }

         } else {
            double работа = (double)1.0F;
            if (who.копаетСейчас() || who.дерётсяСейчас()) {
               работа = Math.max(работа, (double)2.0F);
            }

            if (who.кладётСейчас()) {
               работа = Math.max(работа, (double)1.5F);
            }

            if (who.isTouchingWater() && who.getVelocity().horizontalLengthSquared() > 1.0E-4) {
               работа = Math.max(работа, (double)1.5F);
            }

            if (who.isSprinting()) {
               работа = Math.max(работа, 1.1);
            }

            double сытость = who.meters().value("сытость");
            double голод = сытость < (double)2.0F ? (double)2.0F : (сытость < (double)5.0F ? 1.2 : (double)1.0F);
            энергия.speed(работа * голод);
            if (энергия.value() > энергия.min()) {
               this.отнялГолод += энергия.perMinute() * работа * (голод - (double)1.0F) / (double)1200.0F;
            }

         }
      }
   }

   public void поел(BoryaEntity who) {
      Meter энергия = who.meters().get("энергия");
      if (энергия != null && this.отнялГолод > (double)0.0F) {
         энергия.add(this.отнялГолод);
      }

      this.отнялГолод = (double)0.0F;
   }

   public double отнялГолод() {
      return this.отнялГолод;
   }

   public static boolean устал(BoryaEntity who) {
      return who.meters().value("энергия") < (double)3.0F;
   }

   public static boolean безСил(BoryaEntity who) {
      return who.meters().value("энергия") <= (double)1.0F;
   }

   public static boolean отдыхает(BoryaEntity who) {
      return безСил(who) || who.усталость().отдыхает && who.meters().value("энергия") < (double)5.0F;
   }

   public static boolean шагом(BoryaEntity who) {
      return устал(who) || отдыхает(who);
   }

   public boolean отказалЗаМной() {
      return this.отказалЗаМной;
   }

   public void отказалЗаМной(boolean отказал) {
      this.отказалЗаМной = отказал;
   }

   public void save(NbtCompound tag) {
      tag.putDouble("отнялГолод", this.отнялГолод);
      tag.putBoolean("отдыхает", this.отдыхает);
      tag.putBoolean("отказалЗаМной", this.отказалЗаМной);
   }

   public void load(NbtCompound tag) {
      this.отнялГолод = Math.max((double)0.0F, tag.getDouble("отнялГолод"));
      this.отдыхает = tag.getBoolean("отдыхает");
      this.отказалЗаМной = tag.getBoolean("отказалЗаМной");
   }
}
