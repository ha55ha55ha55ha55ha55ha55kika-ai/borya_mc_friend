package net.donila.friend.talk;

import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.Откуда;
import net.donila.friend.entity.BoryaEntity;

public final class Bubble {
   private final MobEntity who;
   private final TrackedData<NbtCompound> КЛЮЧ;
   private final Deque<Lines.Кусок> очередь = new ArrayDeque();
   private int осталось;
   private int номер;
   private String настроение = "спокойно";
   private int кусок = -1;
   private Object чья;
   private boolean лицоВедёт;
   private Lines.Фраза фразаСейчас;
   private int лицоСейчас = 0;
   private int лицоЖдёт = 0;
   private long лицоЖдётДо;
   private final Deque<Ждёт> ждут = new ArrayDeque();
   static final int МЕЖДУ = 10;
   private boolean между;
   private String откуда;
   private String место;
   private Ждёт тебеЖдёт;
   private long тебеЖдётДо;
   static final int ТЕБЕ_ЖДАТЬ = 100;
   private final Map<Object, Место> места = new IdentityHashMap();
   private boolean спит;
   private static final long НЕ_ЗНАЕМ = Long.MIN_VALUE;
   private long звучалоВ = Long.MIN_VALUE;
   private final ArrayDeque<Прозвучала> прозвучали = new ArrayDeque();
   static final int МУРЧАТЬ = 70;
   private String текст = "";
   private String какСейчас = "спокойно";
   private int номерСейчас;

   public Bubble(MobEntity who, TrackedData<NbtCompound> ключ) {
      this.who = who;
      this.КЛЮЧ = ключ;
   }

   public static NbtCompound начало() {
      return сложить("", "спокойно", 0);
   }

   public void сказать(Lines.Фраза фраза, Object чья) {
      this.сказать(фраза, чья, false);
   }

   public void сказатьСЛицом(Lines.Фраза фраза, Object чья) {
      this.сказать(фраза, чья, true, (String)null);
   }

   public void сказатьСЛицом(Lines.Фраза фраза, Object чья, String место) {
      this.сказать(фраза, чья, true, место);
   }

   public String откуда() {
      return this.откуда;
   }

   private boolean ставитьЛицо(BoryaEntity боря, float секунд) {
      if (!боря.eyes().охотится()) {
         return true;
      } else if (!Lines.БОЙ_СЗАДИ.getPath().equals(this.место)) {
         return false;
      } else {
         боря.eyes().обязательное(секунд);
         return true;
      }
   }

   private void сказать(Lines.Фраза фраза, Object чья, boolean лицо) {
      this.сказать(фраза, чья, лицо, (String)null);
   }

   private void сказать(Lines.Фраза фраза, Object чья, boolean лицо, String место) {
      if (!this.спит && !фраза.куски().isEmpty()) {
         String откуда = null;
         if (ActionLog.пишет()) {
            String где = Откуда.где();
            откуда = место == null ? где : (где != null && !где.isEmpty() ? где + " · " + место : место);
         }

         MobEntity var7 = this.who;
         if (var7 instanceof BoryaEntity) {
            BoryaEntity боря = (BoryaEntity)var7;
            if (боря.злитсяМолчит(чья)) {
               return;
            }
         }

         var7 = this.who;
         if (var7 instanceof BoryaEntity) {
            BoryaEntity тихий = (BoryaEntity)var7;
            if (тихий.молчитБезТебя()) {
               this.вЛог("не сказана: дома, тебя рядом нет", фраза, чья, место);
               return;
            }
         }

         if (this.говорит()) {
            this.ждут.add(new Ждёт(фраза, чья, лицо, откуда, место));
            this.вЛог("ждёт очереди", фраза, чья, место);
         } else {
            this.начать(фраза, чья, лицо, откуда, место);
         }
      }
   }

   private void вЛог(String что, Lines.Фраза фраза, Object чья, String место) {
      if (this.who instanceof BoryaEntity && фраза != null) {
         McFriend.LOGGER.info("Боря: фраза {} — «{}» ({}{}, {})", new Object[]{что, фраза.текст(), место == null ? "" : место + ", ", фраза.тебе() ? "тебе" : "в пространство", чья == null ? "ничья" : чья.getClass().getSimpleName()});
      }
   }

   public void неДальше(Object чья, Vec3d точка, double блоков) {
      if (чья != null) {
         this.места.put(чья, new Место(точка, блоков));
      }

   }

   public void безМеста(Object чья) {
      this.места.remove(чья);
   }

   private void начать(Lines.Фраза фраза, Object чья, boolean лицо, String откуда, String место) {
      MobEntity var7 = this.who;
      if (var7 instanceof BoryaEntity тихий) {
         if (тихий.молчитБезТебя()) {
            this.вЛог("не сказана: дома, тебя рядом нет", фраза, чья, место);
            this.тебеЖдёт = null;
            if (чья != null) {
               this.места.remove(чья);
            }

            this.паузаПередСледующей();
            return;
         }
      }

      if (фраза.тебе()) {
         var7 = this.who;
         if (var7 instanceof BoryaEntity) {
            BoryaEntity боря = (BoryaEntity)var7;
            if (боря.тебяНеВидит(чья)) {
               if (this.тебеЖдёт == null || this.тебеЖдёт.фраза() != фраза) {
                  this.тебеЖдёт = new Ждёт(фраза, чья, лицо, откуда, место);
                  this.тебеЖдётДо = this.who.getWorld().getTime() + 100L;
                  this.вЛог("ждёт, пока увидит тебя", фраза, чья, место);
               }

               return;
            }
         }
      }

      Место место0 = чья == null ? null : (Место)this.места.remove(чья);
      if (место0 != null && this.who.getPos().distanceTo(место0.точка()) > место0.блоков()) {
         McFriend.LOGGER.info("Боря: фраза не сказана — отошёл от места на {} бл, а говорить её не дальше {}", String.format(Locale.ROOT, "%.1f", this.who.getPos().distanceTo(место0.точка())), место0.блоков());
         this.тебеЖдёт = null;
         this.паузаПередСледующей();
      } else {
         this.тебеЖдёт = null;
         MobEntity var8 = this.who;
         if (var8 instanceof BoryaEntity) {
            BoryaEntity вТьме = (BoryaEntity)var8;
            if (вТьме.постройки().тьма()) {
               фраза = фраза.тон("страх", (String)null);
            }
         }

         this.откуда = откуда;
         this.место = место;
         this.очередь.clear();
         this.чья = чья;
         this.кусок = -1;
         this.между = false;
         this.лицоВедёт = лицо;
         this.фразаСейчас = фраза;
         this.лицоСейчас = 0;
         this.вЛог("говорит", фраза, чья, место);
         this.прозвучали.addFirst(new Прозвучала(фраза.текст(), this.who.getWorld().getTime(), место));

         while(this.прозвучали.size() > 3) {
            this.прозвучали.removeLast();
         }

         if (фраза.вена()) {
            var8 = this.who;
            if (var8 instanceof BoryaEntity) {
               BoryaEntity злой = (BoryaEntity)var8;
               злой.вена(фраза.длится());
            }
         }

         if (лицо && фраза.неМоргает()) {
            var8 = this.who;
            if (var8 instanceof BoryaEntity) {
               BoryaEntity боря = (BoryaEntity)var8;
               боря.eyes().неМоргать(Math.round(фраза.длится() * 20.0F) + 10);
            }
         }

         this.очередь.addAll(фраза.куски());
         if (фраза.тебе()) {
            var8 = this.who;
            if (var8 instanceof BoryaEntity) {
               BoryaEntity тебеБоря = (BoryaEntity)var8;
               тебеБоря.тебеЗазвучала(фраза, чья);
            }
         }

         this.осталось = 0;
         this.дальше();
      }
   }

   public void сказать(String фраза, String настроение, Object чья) {
      String как = настроение != null && !настроение.isBlank() ? настроение : "спокойно";
      List<Lines.Кусок> куски = new ArrayList();

      for(String кусок : нарезать(фраза)) {
         куски.add(new Lines.Кусок(кусок, 0, как));
      }

      this.сказать(new Lines.Фраза(куски, 0, как), чья);
   }

   public void сказать(String фраза, String настроение) {
      this.сказать(фраза, настроение, (Object)null);
   }

   public void сказать(String фраза) {
      this.сказать(фраза, "спокойно", (Object)null);
   }

   public static float секунд(String фраза) {
      int тиков = 0;

      for(String кусок : нарезать(фраза)) {
         тиков += висеть(кусок);
      }

      return (float)тиков / 20.0F;
   }

   public Lines.Фраза фразаСейчас() {
      return this.фразаСейчас;
   }

   public boolean говорит() {
      return this.осталось > 0 || !this.очередь.isEmpty() || !this.ждут.isEmpty() || this.тебеЖдёт != null;
   }

   private boolean звучит() {
      return !this.между && (this.осталось > 0 || !this.очередь.isEmpty());
   }

   public Object чья() {
      return this.звучит() ? this.чья : null;
   }

   public boolean моя(Object чья) {
      if (чья == null) {
         return false;
      } else if ((!this.звучит() || this.чья != чья) && (this.тебеЖдёт == null || this.тебеЖдёт.чья() != чья)) {
         for(Ждёт ж : this.ждут) {
            if (ж.чья() == чья) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public int кусок() {
      return this.звучит() ? this.кусок : -1;
   }

   public void спит(boolean спит) {
      this.спит(спит, false);
   }

   public void спит(boolean спит, boolean досказать) {
      this.спит = спит;
      if (спит) {
         if (досказать) {
            this.ждут.clear();
         } else {
            this.замолчать();
         }
      }

   }

   public void замолчать() {
      if (this.фразаСейчас != null) {
         this.вЛог("оборвана (замолчал)", this.фразаСейчас, this.чья, this.место);
      }

      for(Ждёт ж : this.ждут) {
         this.вЛог("выброшена из очереди (замолчал)", ж.фраза(), ж.чья(), ж.место());
      }

      if (this.тебеЖдёт != null) {
         this.вЛог("выброшена, ждала тебя (замолчал)", this.тебеЖдёт.фраза(), this.тебеЖдёт.чья(), this.тебеЖдёт.место());
      }

      this.ждут.clear();
      this.тебеЖдёт = null;
      this.стихнуть();
   }

   private void стихнуть() {
      if (this.лицоВедёт && this.лицоСейчас != 0) {
         MobEntity var2 = this.who;
         if (var2 instanceof BoryaEntity) {
            BoryaEntity боря = (BoryaEntity)var2;
            боря.eyes().погасить(this.лицоСейчас);
         }
      }

      this.лицоВедёт = false;
      this.фразаСейчас = null;
      this.лицоСейчас = 0;
      this.лицоЖдёт = 0;
      this.очередь.clear();
      this.осталось = 0;
      this.чья = null;
      this.кусок = -1;
      this.между = false;
      this.положить("");
   }

   public void оборвать(Object чья) {
      if (чья != null) {
         for(Ждёт ж : this.ждут) {
            if (ж.чья() == чья) {
               this.вЛог("выброшена из очереди (дело кончилось)", ж.фраза(), ж.чья(), ж.место());
            }
         }

         this.ждут.removeIf((жx) -> жx.чья() == чья);
         this.места.remove(чья);
         if (this.тебеЖдёт != null && this.тебеЖдёт.чья() == чья) {
            this.вЛог("выброшена, ждала тебя (дело кончилось)", this.тебеЖдёт.фраза(), чья, this.тебеЖдёт.место());
            this.тебеЖдёт = null;
            this.паузаПередСледующей();
         }

         if (this.звучит() && this.чья == чья) {
            this.вЛог("оборвана (дело кончилось)", this.фразаСейчас, чья, this.место);
            this.стихнуть();
            this.паузаПередСледующей();
         }

      }
   }

   public long молчит() {
      long сейчас = this.who.getWorld().getTime();
      if (this.звучалоВ == Long.MIN_VALUE || this.звучалоВ > сейчас) {
         this.звучалоВ = сейчас;
      }

      return this.звучит() ? 0L : сейчас - this.звучалоВ;
   }

   public void молчитДляПроверки(long тиков) {
      this.звучалоВ = this.who.getWorld().getTime() - тиков;
   }

   public List<Прозвучала> прозвучали() {
      return List.copyOf(this.прозвучали);
   }

   public void tick() {
      if (!this.who.getWorld().isClient) {
         if (this.звучит() || this.звучалоВ == Long.MIN_VALUE) {
            this.звучалоВ = this.who.getWorld().getTime();
         }

         if (this.лицоЖдёт != 0) {
            MobEntity var2 = this.who;
            if (var2 instanceof BoryaEntity) {
               BoryaEntity боря = (BoryaEntity)var2;
               if (!боря.eyes().испугИграет()) {
                  long осталосьТиков = this.лицоЖдётДо - this.who.getWorld().getTime();
                  if (осталосьТиков > 10L && this.ставитьЛицо(боря, (float)осталосьТиков / 20.0F)) {
                     боря.eyes().откудаЛица(this.откуда == null ? null : "фраза: " + this.откуда);
                     боря.eyes().лицоРеплики(this.лицоЖдёт, (float)осталосьТиков / 20.0F);
                  }

                  this.лицоЖдёт = 0;
               }
            }
         }

         if (this.тебеЖдёт == null) {
            if (this.осталось > 0) {
               if (--this.осталось <= 0) {
                  this.дальше();
               }

            }
         } else {
            Ждёт ж = this.тебеЖдёт;
            MobEntity var3 = this.who;
            if (var3 instanceof BoryaEntity) {
               BoryaEntity боря = (BoryaEntity)var3;
               if (боря.тебяНеВидит(ж.чья())) {
                  if (this.who.getWorld().getTime() >= this.тебеЖдётДо) {
                     this.тебеЖдёт = null;
                     this.места.remove(ж.чья());
                     McFriend.LOGGER.info("Боря: фраза тебе не сказана — 5 с не видел тебя");
                     this.паузаПередСледующей();
                  }

                  return;
               }
            }

            this.тебеЖдёт = null;
            this.начать(ж.фраза(), ж.чья(), ж.лицо(), ж.откуда(), ж.место());
         }
      }
   }

   private void паузаПередСледующей() {
      if (!this.ждут.isEmpty()) {
         this.между = true;
         this.осталось = 10;
      }

   }

   private void дальше() {
      if (this.между) {
         this.между = false;
         Ждёт следующая = (Ждёт)this.ждут.poll();
         if (следующая != null) {
            this.начать(следующая.фраза(), следующая.чья(), следующая.лицо(), следующая.откуда(), следующая.место());
         }

      } else {
         Lines.Кусок часть = (Lines.Кусок)this.очередь.poll();
         if (часть != null && часть.пауза() > 0) {
            this.очередь.addFirst(new Lines.Кусок(часть.текст(), часть.взгляд(), часть.голос(), 0, часть.моргнуть()));
            this.осталось = часть.пауза();
         } else if (часть == null) {
            this.чья = null;
            this.кусок = -1;
            this.лицоВедёт = false;
            this.фразаСейчас = null;
            this.лицоСейчас = 0;
            this.лицоЖдёт = 0;
            this.положить("");
            this.паузаПередСледующей();
         } else {
            String кусок = часть.текст();
            this.настроение = часть.голос() != null && !часть.голос().isBlank() ? часть.голос() : "спокойно";
            this.осталось = висеть(часть);
            ++this.номер;
            ++this.кусок;
            this.положить(кусок);
            if (this.лицоВедёт) {
               this.лицоКуска(часть);
            }

         }
      }
   }

   private void лицоКуска(Lines.Кусок часть) {
      MobEntity var3 = this.who;
      if (var3 instanceof BoryaEntity боря) {
         if (this.фразаСейчас != null) {
            if (часть.моргнуть()) {
               боря.eyes().моргнутьСейчас();
            }

            int лицо = часть.взгляд();
            if (лицо != this.лицоСейчас || лицо != 0 && this.лицоЖдёт == 0 && боря.eyes().выходкаСейчас() != лицо) {
               this.лицоЖдёт = 0;
               if (лицо != 0 && лицо != 5 && боря.eyes().испугИграет()) {
                  this.лицоЖдёт = лицо;
                  this.лицоЖдётДо = this.who.getWorld().getTime() + (long)Math.round(this.фразаСейчас.держать(this.кусок) * 20.0F);
                  this.лицоСейчас = лицо;
                  return;
               }

               if (лицо != 0) {
                  float секунд = this.фразаСейчас.держать(this.кусок);
                  if (!this.ставитьЛицо(боря, секунд)) {
                     this.лицоСейчас = 0;
                     return;
                  }

                  боря.eyes().откудаЛица(this.откуда == null ? null : "фраза: " + this.откуда);
                  if (боря.eyes().выходкаСейчас() == лицо) {
                     боря.eyes().продлитьРеплики(лицо, секунд);
                  } else {
                     боря.eyes().лицоРеплики(лицо, секунд);
                  }
               } else if (this.лицоСейчас != 0) {
                  боря.eyes().погасить(this.лицоСейчас);
               }

               this.лицоСейчас = лицо;
               return;
            }

            return;
         }
      }

   }

   public int лицоРеплики() {
      return this.лицоВедёт && this.звучит() ? this.лицоСейчас : 0;
   }

   private void положить(String текст) {
      this.who.getDataTracker().set(this.КЛЮЧ, сложить(текст, this.настроение, this.номер));
   }

   static int висеть(String кусок) {
      int тиков = 10 + Math.round((float)кусок.length() * 3.2F);
      return Math.max(24, Math.min(240, тиков));
   }

   static int висеть(Lines.Кусок кусок) {
      return кусок.мурчит() ? 70 : висеть(кусок.текст());
   }

   static List<String> нарезать(String фраза) {
      List<String> куски = new ArrayList();
      if (фраза == null) {
         return куски;
      } else {
         StringBuilder кусок = new StringBuilder();

         for(int i = 0; i < фраза.length(); ++i) {
            char з = фраза.charAt(i);
            кусок.append(з);
            if (з == '.' || з == '!' || з == '?' || з == 8230) {
               while(i + 1 < фраза.length() && ".!?…".indexOf(фраза.charAt(i + 1)) >= 0) {
                  ++i;
                  кусок.append(фраза.charAt(i));
               }

               добавить(куски, кусок);
            }
         }

         добавить(куски, кусок);
         return куски;
      }
   }

   private static void добавить(List<String> куски, StringBuilder кусок) {
      String готово = кусок.toString().trim();
      if (!готово.isEmpty() && готово.chars().anyMatch(Character::isLetterOrDigit)) {
         куски.add(готово);
      }

      кусок.setLength(0);
   }

   private static NbtCompound сложить(String текст, String настроение, int номер) {
      NbtCompound свёрток = new NbtCompound();
      свёрток.putString("т", текст);
      свёрток.putString("как", настроение);
      свёрток.putInt("н", номер);
      return свёрток;
   }

   public void число(TrackedData<?> ключ) {
      if (this.КЛЮЧ.equals(ключ)) {
         this.разобрать();
      }

   }

   public void числа(List<DataTracker.SerializedEntry<?>> список) {
      for(DataTracker.SerializedEntry<?> ч : список) {
         if (ч.comp_1115() == this.КЛЮЧ.comp_2327()) {
            this.разобрать();
            return;
         }
      }

   }

   private void разобрать() {
      NbtCompound свёрток = (NbtCompound)this.who.getDataTracker().get(this.КЛЮЧ);
      this.текст = свёрток.getString("т");
      this.какСейчас = свёрток.getString("как");
      this.номерСейчас = свёрток.getInt("н");
   }

   public String текст() {
      return this.текст;
   }

   public String настроение() {
      return this.какСейчас;
   }

   public int номер() {
      return this.номерСейчас;
   }

   private static record Ждёт(Lines.Фраза фраза, Object чья, boolean лицо, String откуда, String место) {
   }

   private static record Место(Vec3d точка, double блоков) {
   }

   public static record Прозвучала(String текст, long когда, String место) {
   }
}
