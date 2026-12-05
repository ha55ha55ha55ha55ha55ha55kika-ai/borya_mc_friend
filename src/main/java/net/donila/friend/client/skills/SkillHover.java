package net.donila.friend.client.skills;

import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class SkillHover {
   static final long НЕТ = Long.MIN_VALUE;
   final SkillBranches.Ветка ветка;
   final Настр н;
   final boolean мордочка;
   final boolean добыча;
   final boolean удар;
   final boolean корм;
   final boolean урожай;
   final boolean бой;
   final boolean дружба;
   static final double ВХОД = (double)160.0F;
   static final double ВЫХОД = (double)120.0F;
   double нав;
   boolean былНад;
   private long былоКадр = Long.MIN_VALUE;
   final List<Частица> частицы = new ArrayList();
   final List<Сердце> сердца = new ArrayList();
   final List<Звезда> звёзды = new ArrayList();
   long конецВсплеска;
   boolean естьАлмаз;
   boolean естьКурица;
   long ударНачало = Long.MIN_VALUE;
   long тряскаДо;
   boolean ударБыл;
   long кормНачало = Long.MIN_VALUE;
   long добычаС;
   long следСердце;
   boolean кормБыл;
   long биениеНачало = Long.MIN_VALUE;
   long мурНачало;
   long моргНачало = Long.MIN_VALUE;
   int ударовСердца;
   double мышьX;
   double мышьY;
   long внизДо;
   long следВниз;
   long следМорг;
   long моргС = Long.MIN_VALUE;
   long голосБыл = Long.MIN_VALUE;
   long мордаБыло = Long.MIN_VALUE;
   final double[][] мзр = new double[2][2];
   double уголКирки;
   long значокБыло = Long.MIN_VALUE;
   long клипНачало = Long.MIN_VALUE;
   long эффектКадр = Long.MIN_VALUE;
   double клипНазадT0;
   double клипНазадОт;
   boolean клипНазад;
   boolean клипДоиграть;
   double[] клипТочки;
   SkillClip.Разбор клипУходОт;
   SkillClip.Разбор клипСмесьОт;
   long клипУходT0;
   long клипСмесьT0;
   boolean клипУход;
   boolean клипСмесь;
   boolean клипСмесьНаведение;
   boolean клипЖдёт;
   double клипУходПрозр;
   double клипПрозр = (double)1.0F;
   Замок замок;
   boolean сам;
   boolean слеш;
   long дёрг;
   long сломан;
   private static final Set<String> КУРИНОЕ = Set.of("chicken", "feather", "egg");
   static final Set<String> САМОЦВЕТЫ = Set.of("diamond", "emerald", "amethyst_shard", "lapis_lazuli");
   private static final List<SkillBranches.Доля> ШЕРСТЬ = List.of(new SkillBranches.Доля("white_wool", 81.836), new SkillBranches.Доля("light_gray_wool", (double)5.0F), new SkillBranches.Доля("gray_wool", (double)5.0F), new SkillBranches.Доля("black_wool", (double)5.0F), new SkillBranches.Доля("brown_wool", (double)3.0F), new SkillBranches.Доля("pink_wool", 0.164));
   private static final double КУРИЦА_ШАНС = (double)0.25F;
   static final long КОРМ_ЖДАТЬ = 120L;
   static final long КОРМ_ВПЕРЁД = 130L;
   static final long КОРМ_НАЗАД = 260L;
   static final long КОРМ_ДОБЫЧА = 250L;
   static final long БИЕНИЕ_МС = 860L;
   static final double РУКОЯТЬ_X = (double)-10.0F;
   static final double РУКОЯТЬ_Y = (double)13.0F;
   private static final double ЗАМАХ_МС = (double)140.0F;
   private static final double УДАР_МС = (double)70.0F;
   static final long МОРДА_ЖДЁТ = 1000L;
   private static final double МОРДА_СКОРОСТЬ = (double)9.0F;
   private static final double[][] МОРДА_ГЛАЗА = new double[][]{{(double)1.375F, (double)5.0F}, {(double)6.625F, (double)5.0F}};
   private static final double[][] МОРДА_ХОД = new double[][]{{-1.04, 0.4}, {-0.4, 1.04}};
   private static final long БЛИК = 233L;
   private static final double НАЗАД_БЫСТРЕЕ = (double)1.5F;
   static final long УХОД_МС = 150L;
   static final long ТРЕСК_МС = 690L;
   static final long ПОЯВЛ_МС = 420L;
   static final long ХВОСТ_МС = 300L;
   private static final double ГРОМКОСТЬ_РАЙЗЕРА = 0.15;
   Повышение пов;
   final List<Осколок> осколки;
   private final List<Отложенный> отложено;

   private static Настр настр(String id) {
      Настр var10000;
      switch (id) {
         case "garden" -> var10000 = new Настр(false, (double)200.0F, (double)1.0F, (double)0.5F, (double)0.0F, (double)1.0F, (double)0.0F, (double)0.5F, (double)0.25F);
         case "mine" -> var10000 = new Настр(true, (double)200.0F, 0.6, (double)0.5F, (double)35.0F, (double)0.75F, (double)0.0F, (double)0.25F, 0.35);
         case "herd" -> var10000 = new Настр(false, (double)200.0F, 0.6, (double)0.5F, (double)0.0F, (double)1.0F, 0.29, 0.55, 0.4);
         case "fight" -> var10000 = new Настр(false, (double)200.0F, 0.6, (double)0.5F, (double)40.0F, 0.9, (double)0.0F, 0.3, 0.35);
         case "friend" -> var10000 = new Настр(false, (double)200.0F, 0.4, (double)0.5F, (double)0.0F, (double)1.0F, (double)0.0F, (double)0.0F, 0.2);
         default -> var10000 = new Настр(false, (double)200.0F, 0.4, (double)0.5F, (double)0.0F, (double)1.0F, (double)0.0F, 0.4, (double)0.5F);
      }

      return var10000;
   }

   SkillHover(SkillBranches.Ветка ветка) {
      this.замок = SkillHover.Замок.НЕТ;
      this.слеш = true;
      this.дёрг = Long.MIN_VALUE;
      this.сломан = Long.MIN_VALUE;
      this.осколки = new ArrayList();
      this.отложено = new ArrayList();
      this.ветка = ветка;
      this.н = настр(ветка.id());
      String id = ветка.id();
      this.мордочка = id.equals("borya");
      this.добыча = this.удар = id.equals("mine");
      this.корм = id.equals("herd");
      this.урожай = id.equals("garden");
      this.бой = id.equals("fight");
      this.дружба = id.equals("friend");
   }

   int видимая() {
      if (this.пов != null) {
         return this.пов.разбит ? this.пов.в : this.пов.старая;
      } else {
         return SkillTiers.показано(this.ветка.id());
      }
   }

   SkillBranches.Ступень ступень() {
      return (SkillBranches.Ступень)this.ветка.ступени().get(this.видимая() - 1);
   }

   static double сПерелётом(double t) {
      double c1 = 1.70158;
      double c3 = c1 + (double)1.0F;
      return (double)1.0F + c3 * Math.pow(t - (double)1.0F, (double)3.0F) + c1 * Math.pow(t - (double)1.0F, (double)2.0F);
   }

   static double плавно(double t) {
      return t * t * ((double)3.0F - (double)2.0F * t);
   }

   static double шум(double t, double зерно) {
      double[] r = new double[7];

      for(int n = 1; n <= 6; ++n) {
         double v = StrictMath.sin(зерно * 12.9898 + (double)n * 78.233) * 43758.5453;
         r[n] = v - Math.floor(v);
      }

      return (double)0.5F * Math.sin(t * ((double)1.5F + r[1]) * (double)2.0F + r[2] * 6.283) + 0.3 * Math.sin(t * (2.6 + r[3]) * (double)2.0F + r[4] * 6.283) + 0.2 * Math.sin(t * (4.1 + r[5]) * (double)2.0F + r[6] * 6.283);
   }

   double f(boolean над) {
      return над ? сПерелётом(this.нав) : плавно(this.нав);
   }

   int рост(boolean над) {
      return (int)Math.min((double)2.0F, Math.max((double)0.0F, Math.floor((double)2.0F * this.f(над) + (double)0.5F)));
   }

   void кадр(boolean над, long now, SkillClip клип) {
      Iterator<Отложенный> it = this.отложено.iterator();

      while(it.hasNext()) {
         Отложенный о = (Отложенный)it.next();
         if (now >= о.когда()) {
            SkillSounds.звук(о.з(), о.громкость(), о.высота());
            it.remove();
         }
      }

      long dt = Math.min(100L, this.былоКадр == Long.MIN_VALUE ? 0L : now - this.былоКадр);
      this.былоКадр = now;
      this.нав = Math.max((double)0.0F, Math.min((double)1.0F, this.нав + (над ? (double)dt / (double)160.0F : (double)(-dt) / (double)120.0F)));
      if (над && !this.былНад) {
         тикНаведения();
      }

      if (над != this.былНад) {
         this.навёл(над, now, клип);
      }

      this.былНад = над;
      if (this.удар && над && this.ударНачало != Long.MIN_VALUE && !this.ударБыл && (double)now >= (double)this.ударНачало + this.моментУдара()) {
         this.ударБыл = true;
         this.всплеск(now);
         SkillSounds.звук(SoundEvents.field_15026, (double)1.0F * this.н.громкостьЗначка(), (double)SkillSounds.случ((double)0.75F, 0.85));
         this.тряскаДо = now + 120L;
      }

      if (this.корм && над && this.кормНачало != Long.MIN_VALUE && !this.кормБыл && now >= this.кормНачало + 130L) {
         this.кормБыл = true;
         this.всплеск(now + 250L);
         SkillSounds.звук(SoundEvents.field_20614, ((double)0.5F + (double)0.5F * SkillSounds.СЛУЧАЙ.nextDouble()) * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.2 + (double)1.0F);
         this.добычаС = now + 250L;
         long t = 0L;

         for(int i = 0; i < 5; t += (long)SkillSounds.случ((double)40.0F, (double)90.0F)) {
            this.сердце(now + t);
            ++i;
         }

         this.следСердце = now + (long)SkillSounds.случ((double)700.0F, (double)1300.0F);
      }

      if (this.корм && над && this.кормБыл && now >= this.следСердце) {
         this.сердце(now);
         this.следСердце = now + (long)SkillSounds.случ((double)700.0F, (double)1300.0F);
      }

      if (this.дружба && над && this.биениеНачало != Long.MIN_VALUE) {
         int стук = (int)((now - this.биениеНачало) / 860L);
         if (стук >= this.ударовСердца) {
            this.ударовСердца = стук + 1;
            SkillSounds.звук(SoundEvents.field_38068, 0.7 * this.н.громкостьЗначка(), 1.35);
         }

         if (now - this.мурНачало >= 2800L) {
            this.мурНачало = now;
            this.мур();
         }
      }

      if (this.бой && клип != null && this.пов != null) {
         if (this.клипНачало != Long.MIN_VALUE || this.клипНазад || this.клипТочки != null) {
            this.клипНачало = Long.MIN_VALUE;
            this.клипНазад = false;
            this.клипДоиграть = false;
            this.клипТочки = null;
            this.клипУход = false;
            this.клипСмесь = false;
            this.сам = false;
         }

         if (над) {
            this.клипЖдёт = true;
         }
      } else if (this.бой && клип != null && this.клипЖдёт) {
         this.клипЖдёт = false;
         if (над) {
            this.клипНавёл(now, клип);
         }
      }

      if (this.бой && клип != null && (над || this.сам) && this.клипНачало != Long.MIN_VALUE && !this.ударБыл && this.кадрКлипа(now, клип) >= клип.удар) {
         this.ударБыл = true;
         this.ударПоЗамку(now);
      }

   }

   private void ударПоЗамку(long now) {
      switch (this.замок.ordinal()) {
         case 1:
            this.слеш = false;
            this.дёрг = now;
            SkillSounds.звук((SoundEvent)SoundEvents.field_14624.comp_349(), 0.35, 0.7);
            break;
         case 2:
            this.сломан = now;
            this.ударМеча(now);
            SkillSounds.звук(SoundEvents.field_15075, 0.3, (double)1.0F);
            SkillSounds.звук(SoundEvents.field_22463, 0.4, (double)1.0F);
            this.отложено.add(new Отложенный(now + 30L, SoundEvents.field_14627, 0.22, 1.1));
            break;
         default:
            this.ударМеча(now);
            this.тряскаДо = now + 120L;
      }

   }

   void клипСам(long now) {
      this.сам = true;
      this.клипНазад = false;
      this.клипДоиграть = false;
      this.клипУход = false;
      this.клипСмесь = false;
      this.ударБыл = false;
      this.слеш = true;
      this.клипНачало = now;
   }

   private void навёл(boolean над, long now, SkillClip клип) {
      if (над) {
         this.конецВсплеска = 0L;
         this.естьАлмаз = false;
         if (!this.удар && !this.бой) {
            if (this.корм) {
               this.кормНачало = now + 120L;
               this.кормБыл = false;
               this.естьКурица = false;
            } else if (this.дружба) {
               this.биениеНачало = now;
               this.ударовСердца = 0;
               this.мурНачало = now;
               this.моргНачало = now + 450L;
               this.мур();
            } else if (this.мордочка) {
               this.внизДо = 0L;
               this.следВниз = now + 1000L;
               this.следМорг = now + (long)SkillSounds.случ((double)900.0F, (double)2200.0F);
               if (this.голосБыл == Long.MIN_VALUE || now - this.голосБыл < 0L || now - this.голосБыл >= 2000L) {
                  this.голосБыл = now;
                  SkillSounds.звук(SoundEvents.field_14589, (double)3.0F * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.2 + (double)1.0F);
               }
            } else {
               this.всплеск(now);
               SkillSounds.звук(SoundEvents.field_14846, 0.8 * this.н.громкостьЗначка(), (double)1.0F);
            }
         } else {
            this.ударНачало = now;
            if (!this.сам) {
               this.ударБыл = false;
            }

            if (this.бой && клип != null && !this.сам) {
               this.клипНавёл(now, клип);
            }
         }
      } else {
         this.отпустить(now);
         this.ударНачало = Long.MIN_VALUE;
         this.кормНачало = Long.MIN_VALUE;
         this.биениеНачало = Long.MIN_VALUE;
         if (this.бой && клип != null && (!this.сам || this.ударБыл)) {
            this.клипУшла(now, клип);
         }
      }

   }

   private static void тикНаведения() {
      SkillSounds.звук((SoundEvent)SoundEvents.field_15204.comp_349(), 0.15, 1.6 * ((double)SkillSounds.разброс() * 0.05 + (double)1.0F));
   }

   private void мур() {
      SkillSounds.звук(SkillSounds.МУРЧАНИЕ, 0.8 * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.1 + (double)1.0F);
   }

   private static List<String> сВесом(List<SkillBranches.Доля> список, int n) {
      List<SkillBranches.Доля> остаток = new ArrayList(список);
      List<String> out = new ArrayList();

      while(out.size() < n && !остаток.isEmpty()) {
         double всего = (double)0.0F;

         for(SkillBranches.Доля д : остаток) {
            всего += д.вес();
         }

         double r = SkillSounds.СЛУЧАЙ.nextDouble() * всего;

         int i;
         for(i = 0; (r -= ((SkillBranches.Доля)остаток.get(i)).вес()) > (double)0.0F && i < остаток.size() - 1; ++i) {
         }

         out.add(((SkillBranches.Доля)остаток.remove(i)).что());
      }

      return out;
   }

   private List<String> наборСкота(List<SkillBranches.Доля> список, int n) {
      List<SkillBranches.Доля> не = new ArrayList();
      List<SkillBranches.Доля> кур = new ArrayList();

      for(SkillBranches.Доля д : список) {
         (КУРИНОЕ.contains(д.что()) ? кур : не).add(д);
      }

      List<String> набор = сВесом(не, n);
      if (!кур.isEmpty() && SkillSounds.СЛУЧАЙ.nextDouble() < (double)0.25F) {
         String к = (String)сВесом(кур, 1).get(0);
         if (набор.size() >= n) {
            набор.set(SkillSounds.СЛУЧАЙ.nextInt(набор.size()), к);
         } else {
            набор.add(SkillSounds.СЛУЧАЙ.nextInt(набор.size() + 1), к);
         }
      }

      return набор;
   }

   void всплеск(long now) {
      int n = 5 + SkillSounds.СЛУЧАЙ.nextInt(3);
      List<SkillBranches.Доля> список = this.ступень().лут();
      List<String> набор = this.корм ? this.наборСкота(список, n) : сВесом(список, n);
      if (this.урожай && !набор.isEmpty() && список.stream().anyMatch((д) -> д.что().equals("potato")) && SkillSounds.СЛУЧАЙ.nextDouble() < 0.08) {
         набор.set(0, "poisonous_potato");
      }

      for(int i = 0; i < набор.size(); ++i) {
         if (((String)набор.get(i)).equals("шерсть")) {
            набор.set(i, (String)сВесом(ШЕРСТЬ, 1).get(0));
         }
      }

      this.естьАлмаз = набор.contains("diamond");
      Stream var10001 = набор.stream();
      Set var10002 = КУРИНОЕ;
      Objects.requireNonNull(var10002);
      this.естьКурица = var10001.anyMatch(var10002::contains);
      List<Double> углы = new ArrayList();

      for(int i = 0; i < набор.size(); ++i) {
         углы.add(Math.toRadians((double)-105.0F + (double)210.0F * ((double)i + (double)0.5F) / (double)набор.size() + (double)SkillSounds.случ((double)-14.0F, (double)14.0F)));
      }

      Collections.shuffle(углы);
      double к = this.н.времяПолёта() / (double)490.0F;
      double[] щель = this.удар ? new double[]{(double)15.0F, (double)60.0F} : new double[]{(double)45.0F, (double)160.0F};
      double t = (double)now + (double)SkillSounds.случ((double)0.0F, this.удар ? (double)15.0F : (double)50.0F) * к;

      for(int i = 0; i < набор.size(); ++i) {
         this.частицы.add(new Частица((String)набор.get(i), (long)t, this.н.времяПолёта() * (double)SkillSounds.случ(0.85, 1.15), (Double)углы.get(i)));
         t += (double)SkillSounds.случ(щель[0], щель[1]) * к;
      }

      long конец = 0L;

      for(Частица ч : this.частицы) {
         if (ч.уход == null) {
            конец = Math.max(конец, ч.t0 + (long)ч.полёт);
         }
      }

      this.конецВсплеска = конец;
   }

   private void отпустить(long now) {
      double к = this.н.времяПолёта() / (double)490.0F;
      List<Частица> мои = new ArrayList();

      for(Частица ч : this.частицы) {
         if (ч.уход == null) {
            мои.add(ч);
         }
      }

      Collections.shuffle(мои);
      double t = (double)now;

      for(Частица ч : мои) {
         if (ч.t0 > now) {
            ч.мёртвая = true;
         } else {
            ч.уход = new Уход(this.н.падают(), (long)t, к, this.н.времяПолёта() * (double)SkillSounds.случ(0.85, 1.15));
            t += (double)SkillSounds.случ((double)20.0F, (double)110.0F) * к;
         }
      }

   }

   double[] гдеЧастица(Частица ч, long now) {
      if (ч.уход != null && now >= ч.уход.t0) {
         Уход у = ч.уход;
         if (у.из == null) {
            у.из = полёт(ч, у.t0);
         }

         double fx = у.из[0];
         double fy = у.из[1];
         if (у.падают) {
            double d = (double)(now - у.t0) / (double)1000.0F / у.к;
            return new double[]{fx + у.vx * d, fy + у.vy * d + (double)450.0F * d * d / (double)2.0F, (double)1.0F - d / 0.6, (double)0.0F};
         } else {
            double q = Math.max((double)0.0F, Math.min((double)1.0F, (double)(now - у.t0) / у.dur));
            double e = q * q;
            return new double[]{fx - fx * e, fy - fy * e, q > 0.6 ? (double)1.0F - (q - 0.6) / 0.4 : (double)1.0F, q >= (double)1.0F ? (double)1.0F : (double)0.0F};
         }
      } else {
         double[] п = полёт(ч, now);
         return new double[]{п[0], п[1], (double)1.0F, (double)0.0F};
      }
   }

   private static double[] полёт(Частица ч, long вр) {
      double p = Math.max((double)0.0F, Math.min((double)1.0F, (double)(вр - ч.t0) / ч.полёт));
      double e = (double)1.0F - Math.pow((double)1.0F - p, (double)3.0F);
      double bx = Math.sin((double)вр / (double)1000.0F * ч.ω + ч.фаза) * ч.амп * e;
      double by = Math.cos((double)вр / (double)1000.0F * ч.ω * 0.8 + ч.фаза2) * ч.амп * 0.7 * e;
      return new double[]{Math.sin(ч.a) * ч.даль * e + bx, -Math.cos(ч.a) * ч.даль * e + by};
   }

   List<Видна> частицыКадр(long now) {
      List<Видна> out = new ArrayList();

      for(int k = this.частицы.size() - 1; k >= 0; --k) {
         Частица ч = (Частица)this.частицы.get(k);
         if (ч.мёртвая) {
            this.частицы.remove(k);
         } else if (now >= ч.t0) {
            double[] п = this.гдеЧастица(ч, now);
            if (ч.уход != null && now >= ч.уход.t0 && !ч.уход.звук && (ч.уход.падают || п[3] == (double)1.0F)) {
               ч.уход.звук = true;
               this.звукУхода();
            }

            if (!(п[2] <= (double)0.0F) && п[3] != (double)1.0F) {
               if (!ч.чпок) {
                  ч.чпок = true;
                  this.звукПоявления(ч);
               }

               out.add(new Видна(ч, п[0], п[1], Math.min((double)1.0F, п[2])));
            } else {
               this.частицы.remove(k);
            }
         }
      }

      return out;
   }

   List<double[]> сердцаКадр(long now) {
      List<double[]> out = new ArrayList();

      for(int k = this.сердца.size() - 1; k >= 0; --k) {
         Сердце с = (Сердце)this.сердца.get(k);
         double t = (double)(now - с.t0());
         if (t > с.жизнь()) {
            this.сердца.remove(k);
         } else if (!(t < (double)0.0F)) {
            double p = t / с.жизнь();
            double e = (double)1.0F - ((double)1.0F - p) * ((double)1.0F - p);
            out.add(new double[]{с.x() + Math.sin(t / (double)180.0F + с.кач()) * 0.8, с.y() - с.подъём() * e, p > 0.7 ? ((double)1.0F - p) / 0.3 : (double)1.0F});
         }
      }

      return out;
   }

   List<double[]> звёздыКадр(long now) {
      List<double[]> out = new ArrayList();

      for(int k = this.звёзды.size() - 1; k >= 0; --k) {
         Звезда з = (Звезда)this.звёзды.get(k);
         double t = (double)(now - з.t0());
         if (t >= з.жизнь()) {
            this.звёзды.remove(k);
         } else if (!(t < (double)0.0F)) {
            double сек = t / (double)1000.0F;
            double тор = ((double)1.0F - Math.exp((double)-4.0F * сек)) / (double)4.0F;
            out.add(new double[]{(double)12.0F + з.vx() * тор, (double)-12.0F + з.vy() * тор + (double)40.0F * сек * сек, з.серый() * ((double)1.0F - t / з.жизнь())});
         }
      }

      return out;
   }

   void звукПоявления(Частица ч) {
      if (this.добыча && САМОЦВЕТЫ.contains(ч.имя)) {
         SkillSounds.звук(SkillSounds.АМЕТИСТ, (double)0.5F * this.н.громкостьЛута(), (double)SkillSounds.случ(0.9, 1.3));
      } else {
         SkillSounds.звук(SoundEvents.field_15197, 0.2 * this.н.громкостьЛута(), ((double)SkillSounds.разброс() * 0.7 + (double)1.0F) * (double)2.0F);
      }

      if (this.корм && КУРИНОЕ.contains(ч.имя)) {
         SkillSounds.звук(SoundEvents.field_14871, 1.6 * this.н.громкостьЗначка(), (double)SkillSounds.разброс() * 0.2 + (double)1.0F);
      }

   }

   void звукУхода() {
      SkillSounds.звук(SoundEvents.field_15197, 0.2 * this.н.громкостьЛута(), ((double)SkillSounds.разброс() * 0.4 + (double)1.0F) * 1.1);
   }

   private void сердце(long t0) {
      this.сердца.add(new Сердце(t0, (double)SkillSounds.случ((double)-13.0F, (double)13.0F), (double)SkillSounds.случ((double)-16.0F, (double)-8.0F), (double)SkillSounds.случ((double)12.0F, (double)20.0F), (double)SkillSounds.случ((double)700.0F, (double)950.0F), (double)SkillSounds.случ((double)0.0F, 6.283)));
   }

   private void ударМеча(long now) {
      SkillBranches.Ступень с = this.ступень();
      SoundEvent var10000;
      switch (с.звукМеча() == null ? "weak" : с.звукМеча()) {
         case "strong" -> var10000 = SoundEvents.field_14840;
         case "sweep" -> var10000 = SoundEvents.field_14706;
         default -> var10000 = SoundEvents.field_14625;
      }

      SkillSounds.звук(var10000, this.н.громкостьЗначка(), (double)1.0F);
      if (с.крит()) {
         SkillSounds.звук(SoundEvents.field_15016, this.н.громкостьЗначка(), (double)1.0F);

         for(int i = 0; i < 14; ++i) {
            double a = (double)SkillSounds.случ((double)0.0F, 6.283);
            double v = (double)SkillSounds.случ((double)30.0F, (double)80.0F);
            this.звёзды.add(new Звезда(now + (long)SkillSounds.случ((double)0.0F, (double)40.0F), Math.cos(a) * v, Math.sin(a) * v - (double)15.0F, (double)SkillSounds.случ((double)300.0F, (double)500.0F), (double)SkillSounds.случ(0.7, (double)1.0F)));
         }
      }

   }

   double протяжка(boolean над, long now) {
      if (this.корм && над && this.кормНачало != Long.MIN_VALUE) {
         long t = now - this.кормНачало;
         if (t < 0L) {
            return (double)0.0F;
         } else if (t < 130L) {
            return плавно((double)t / (double)130.0F);
         } else {
            return t < 390L ? (double)1.0F - сПерелётом((double)(t - 130L) / (double)260.0F) : (double)0.0F;
         }
      } else {
         return (double)0.0F;
      }
   }

   double биение(boolean над, long now) {
      if (!this.дружба) {
         return (double)0.0F;
      } else if (над && this.биениеНачало != Long.MIN_VALUE) {
         return толчок((now - this.биениеНачало) % 860L);
      } else {
         return this.ступень().блеск() ? 0.35 * толчок(now % 1100L) : (double)0.0F;
      }
   }

   private static double толчок(long t) {
      return t >= 0L && t < 110L ? Math.sin(Math.PI * (double)t / (double)110.0F) : (double)0.0F;
   }

   private double моментУдара() {
      return (double)210.0F / this.н.скоростьУдара();
   }

   double уголУдара(long now) {
      if (this.удар && this.ударНачало != Long.MIN_VALUE) {
         double ск = this.н.скоростьУдара();
         double A = Math.toRadians(this.н.замах());
         double t = (double)(now - this.ударНачало);
         double T1 = (double)140.0F / ск;
         double T2 = (double)70.0F / ск;
         if (t < T1) {
            return -A * ((double)1.0F - Math.pow((double)1.0F - t / T1, (double)2.0F));
         } else if (t < T1 + T2) {
            double q = (t - T1) / T2;
            return -A + A * 1.35 * q * q;
         } else {
            double τ = (t - T1 - T2) / (double)1000.0F * ск;
            return A * 0.35 * Math.exp((double)-9.0F * τ) * Math.cos((double)30.0F * τ);
         }
      } else {
         return (double)0.0F;
      }
   }

   private static double промежуток(double среднее) {
      double пол = Math.max((double)1.0F, Math.floor(среднее * (double)20.0F * (double)0.25F + (double)0.5F));
      double тиков = Math.floor(Math.min(-Math.log((double)1.0F - SkillSounds.СЛУЧАЙ.nextDouble()) * среднее * (double)20.0F, среднее * (double)20.0F * (double)5.0F) + (double)0.5F);
      return Math.max(пол, тиков) / (double)20.0F;
   }

   private static double кЦели(double от, double к, double шаг) {
      return Math.abs(к - от) <= шаг ? к : от + Math.signum(к - от) * шаг;
   }

   double живаяМордочка(boolean над, double мx, double мy, double cx, double cy, double f, long now) {
      double dt = Math.min(0.1, (double)Math.max(0L, this.мордаБыло == Long.MIN_VALUE ? 0L : now - this.мордаБыло) / (double)1000.0F);
      this.мордаБыло = now;
      double[][] цели = new double[2][2];
      if (над) {
         if (мx != this.мышьX || мy != this.мышьY) {
            this.мышьX = мx;
            this.мышьY = мy;
            this.внизДо = 0L;
            this.следВниз = now + 1000L;
         }

         if (now >= this.внизДо && now >= this.следВниз) {
            this.внизДо = now + (long)SkillSounds.случ((double)1000.0F, (double)1400.0F);
            this.следВниз = this.внизДо + (long)SkillSounds.случ((double)2500.0F, (double)4500.0F);
         }

         if (now >= this.внизДо) {
            double рост = (double)1.0F + 0.3 * f;
            double клетка = (double)2.5F * рост;
            double u = (double)4.0F + (мx + (double)0.5F - cx) / клетка;
            double v = (double)4.0F + (мy + (double)0.5F - (cy - (double)1.5F * f - (double)1.5F * рост)) / клетка;

            for(int e = 0; e < 2; ++e) {
               цели[e][0] = (u - МОРДА_ГЛАЗА[e][0]) / 2.4;
               цели[e][1] = (v - МОРДА_ГЛАЗА[e][1]) / 2.4;
            }
         } else {
            цели[0][1] = цели[1][1] = (double)0.75F;
         }

         if (this.моргС == Long.MIN_VALUE && now >= this.следМорг) {
            this.моргС = now;
            this.следМорг = now + 233L + (long)(промежуток((double)3.0F) * (double)1000.0F);
         }
      }

      for(int e = 0; e < 2; ++e) {
         this.мзр[e][0] = кЦели(this.мзр[e][0], Math.max(МОРДА_ХОД[e][0], Math.min(МОРДА_ХОД[e][1], цели[e][0])), (double)9.0F * dt);
         this.мзр[e][1] = кЦели(this.мзр[e][1], Math.max(-0.85, Math.min((double)0.75F, цели[e][1])), (double)9.0F * dt);
      }

      double веко = (double)0.0F;
      if (this.моргС != Long.MIN_VALUE) {
         double t = (double)(now - this.моргС) / (double)233.0F;
         if (!(t >= (double)1.0F) && !(t < (double)0.0F)) {
            веко = t < 0.4 ? t / 0.4 : ((double)1.0F - t) / 0.6;
         } else {
            this.моргС = Long.MIN_VALUE;
         }
      }

      return веко;
   }

   int кадрКлипа(long now, SkillClip клип) {
      return (int)Math.floor((double)((now - this.клипНачало) * (long)клип.fps) / (double)1000.0F + (double)0.5F);
   }

   private double кадрНазад(long now, SkillClip клип) {
      return this.клипНазадОт - ((double)now - this.клипНазадT0) * (double)клип.fps / (double)1000.0F * (double)1.5F;
   }

   private void клипНавёл(long now, SkillClip клип) {
      if (this.пов != null) {
         this.клипЖдёт = true;
      } else if (this.клипНачало != Long.MIN_VALUE) {
         this.клипДоиграть = false;
      } else {
         double f = this.клипНазад ? Math.max((double)0.0F, this.кадрНазад(now, клип)) : (double)0.0F;
         this.клипСмесь = false;
         if (!this.клипНазад) {
            if (this.клипТочки != null) {
               this.клипСмесь = true;
               this.клипСмесьНаведение = false;
               this.клипСмесьОт = SkillClip.разобрать(this.клипТочки);
               this.клипСмесьT0 = now;
            } else if (this.нав > (double)0.5F) {
               this.клипСмесь = true;
               this.клипСмесьНаведение = true;
               this.клипСмесьT0 = now;
            }
         }

         this.клипНазад = false;
         this.клипДоиграть = false;
         this.ударБыл = false;
         this.слеш = true;
         this.клипУход = false;
         this.клипНачало = now - (long)(f * (double)1000.0F / (double)клип.fps);
      }
   }

   private void клипУшла(long now, SkillClip клип) {
      this.клипЖдёт = false;
      if (this.клипНачало != Long.MIN_VALUE) {
         int f = Math.max(0, Math.min(клип.кадров - 1, this.кадрКлипа(now, клип)));
         if (!this.ударБыл && f < клип.удар) {
            this.клипНазад = true;
            this.клипНазадT0 = (double)now;
            this.клипНазадОт = (double)f;
            this.клипНачало = Long.MIN_VALUE;
         } else {
            if (!this.ударБыл) {
               this.ударБыл = true;
               this.ударПоЗамку(now);
            }

            this.клипДоиграть = true;
         }

      }
   }

   int клипКадр(boolean над, long now, SkillClip клип) {
      if (this.клипНазад) {
         double f = this.кадрНазад(now, клип);
         if (f <= (double)0.0F) {
            this.клипНазад = false;
            this.клипТочки = null;
            return -1;
         } else {
            return (int)Math.max((double)0.0F, Math.min((double)(клип.кадров - 1), Math.floor(f + (double)0.5F)));
         }
      } else if (this.клипНачало == Long.MIN_VALUE) {
         return -1;
      } else {
         int i = this.кадрКлипа(now, клип);
         if (!над && i >= клип.замер) {
            this.клипНачало = Long.MIN_VALUE;
            this.клипДоиграть = false;
            this.сам = false;
            return -1;
         } else {
            return Math.max(0, Math.min(клип.кадров - 1, i));
         }
      }
   }

   private static double[] точкиКадра(SkillClip клип, int k, double mx, double my) {
      float[] к = клип.меч[k];
      return new double[]{mx + (double)к[0], my + (double)к[1], mx + (double)к[2], my + (double)к[3], mx + (double)к[4], my + (double)к[5]};
   }

   МечКадр мечКадр(boolean над, long now, SkillClip клип, double mx, double my, double[] покой) {
      double q = (double)0.0F;
      int i = this.клипКадр(над, now, клип);
      double[] т;
      if (i >= 0) {
         т = точкиКадра(клип, i, mx, my);
         if (this.клипСмесь) {
            double q0 = Math.max((double)0.0F, Math.min((double)1.0F, (double)(now - this.клипСмесьT0) / (double)120.0F));
            if (q0 >= (double)1.0F) {
               this.клипСмесь = false;
            } else {
               SkillClip.Разбор от = this.клипСмесьНаведение ? SkillClip.разобрать(точкиКадра(клип, клип.кадров - 1, mx, my)) : this.клипСмесьОт;
               т = SkillClip.собрать(SkillClip.смешать(от, SkillClip.разобрать(т), плавно(q0)));
            }
         }

         this.клипПрозр = (double)клип.меч[i][6];
         this.клипТочки = т;
         this.клипУход = false;
      } else {
         if (this.клипТочки == null) {
            return null;
         }

         if (!this.клипУход) {
            this.клипУход = true;
            this.клипУходT0 = now;
            this.клипУходОт = SkillClip.разобрать(this.клипТочки);
            this.клипУходПрозр = this.клипПрозр;
         }

         q = Math.max((double)0.0F, Math.min((double)1.0F, (double)(now - this.клипУходT0) / (double)150.0F));
         if (q >= (double)1.0F) {
            this.клипТочки = null;
            this.клипУход = false;
            return null;
         }

         double e = (double)1.0F - Math.pow((double)1.0F - q, (double)3.0F);
         т = SkillClip.собрать(SkillClip.смешать(this.клипУходОт, SkillClip.разобрать(покой), e));
         this.клипПрозр = this.клипУходПрозр + ((double)1.0F - this.клипУходПрозр) * e;
      }

      double tн = i >= 0 ? Math.max((double)0.0F, Math.min((double)1.0F, (double)i * (double)1000.0F / (double)клип.fps / (double)160.0F)) : (double)1.0F - q;
      return new МечКадр(т, this.клипПрозр, tн);
   }

   void начатьПовышение(long now) {
      int старая = SkillTiers.показано(this.ветка.id());
      this.пов = new Повышение(старая, старая + 1, now);
      SkillSounds.звук(SkillSounds.РАЙЗЕР, 0.3, (double)1.0F);
      int[] стадии = new int[]{1, 3, 5, 7, 9};

      for(int k = 0; k < стадии.length; ++k) {
         long когда = now + Math.round((double)(690L * (long)стадии[k]) / (double)10.0F);
         this.отложено.add(this.урожай ? new Отложенный(когда, SoundEvents.field_14846, (0.9 + 0.3 * (double)k) * 0.15, 0.8 + 0.1 * (double)k) : new Отложенный(когда, SkillSounds.СТУК, (0.6 + 0.15 * (double)k) * 0.15, (double)0.5F + 0.08 * (double)k));
      }

   }

   void разбить(long now, SkillArt.Картинка старый) {
      this.пов.разбит = true;
      if (старый != null) {
         int w = старый.w();
         double мз = (double)32.0F / (double)w;
         double доля = this.мордочка ? 0.22 : 0.45 * Math.pow((double)16.0F / (double)w, (double)2.0F);
         SkillBranches.Ступень с = (SkillBranches.Ступень)this.ветка.ступени().get(this.пов.старая - 1);

         for(int y = 0; y < старый.h(); ++y) {
            for(int x = 0; x < w; ++x) {
               int c = старый.p()[y * w + x];
               if (c >>> 24 != 0 && !(SkillSounds.СЛУЧАЙ.nextDouble() > доля)) {
                  double ox = ((double)x + (double)0.5F - (double)w / (double)2.0F) * мз + (double)с.dx();
                  double oy = ((double)y + (double)0.5F - (double)w / (double)2.0F) * мз + (double)с.dy();
                  double d = Math.hypot(ox, oy);
                  double сила = (double)SkillSounds.случ((double)50.0F, (double)150.0F);
                  d = d == (double)0.0F ? (double)1.0F : d;
                  this.осколки.add(new Осколок(now, ox, oy, ox / d * сила + (double)SkillSounds.случ((double)-30.0F, (double)30.0F), oy / d * сила - (double)SkillSounds.случ((double)40.0F, (double)110.0F), (double)SkillSounds.случ((double)450.0F, (double)800.0F), -16777216 | c & 16777215));
               }
            }
         }
      }

      SkillSounds.звук(SoundEvents.field_15075, 0.8 * this.н.громкостьЗначка(), (double)SkillSounds.случ(0.8, 1.2));
      SkillSounds.звук(SoundEvents.field_14709, 0.6 * this.н.громкостьЗначка(), (double)1.0F);
   }

   boolean доиграло(long now) {
      return this.пов != null && now - this.пов.t0 > 1410L;
   }

   void снятьПовышение() {
      this.пов = null;
      this.отложено.clear();
   }

   List<double[]> осколкиКадр(long now) {
      List<double[]> out = new ArrayList();

      for(int k = this.осколки.size() - 1; k >= 0; --k) {
         Осколок о = (Осколок)this.осколки.get(k);
         double d = (double)(now - о.t0()) / (double)1000.0F;
         if (d * (double)1000.0F > о.жизнь()) {
            this.осколки.remove(k);
         } else if (!(d < (double)0.0F)) {
            out.add(new double[]{о.x() + о.vx() * d, о.y() + о.vy() * d + (double)600.0F * d * d / (double)2.0F, (double)1.0F - d * (double)1000.0F / о.жизнь(), (double)о.цвет()});
         }
      }

      return out;
   }

   @Environment(EnvType.CLIENT)
   static record Настр(boolean падают, double времяПолёта, double силаВигла, double скоростьВигла, double замах, double скоростьУдара, double протяжка, double громкостьЛута, double громкостьЗначка) {
   }

   @Environment(EnvType.CLIENT)
   static final class Частица {
      final String имя;
      final boolean куб;
      final long t0;
      final double полёт;
      final double a;
      final double даль;
      final double фаза;
      final double фаза2;
      final double ω;
      final double амп;
      Уход уход;
      boolean чпок;
      boolean мёртвая;

      Частица(String имя, long t0, double полёт, double a) {
         this.имя = имя;
         this.куб = имя.endsWith("_wool");
         this.t0 = t0;
         this.полёт = полёт;
         this.a = a;
         this.даль = (double)SkillSounds.случ((double)24.0F, (double)38.0F);
         this.фаза = (double)SkillSounds.случ((double)0.0F, 6.283);
         this.фаза2 = (double)SkillSounds.случ((double)0.0F, 6.283);
         this.ω = (double)SkillSounds.случ(1.8, 3.4);
         this.амп = (double)SkillSounds.случ((double)1.0F, 2.2);
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Уход {
      final boolean падают;
      final long t0;
      final double к;
      final double vx;
      final double vy;
      final double dur;
      double[] из;
      boolean звук;

      Уход(boolean падают, long t0, double к, double dur) {
         this.падают = падают;
         this.t0 = t0;
         this.к = к;
         this.vx = (double)SkillSounds.случ((double)-25.0F, (double)25.0F);
         this.vy = (double)SkillSounds.случ((double)-70.0F, (double)-30.0F);
         this.dur = dur;
      }
   }

   @Environment(EnvType.CLIENT)
   static record Сердце(long t0, double x, double y, double подъём, double жизнь, double кач) {
   }

   @Environment(EnvType.CLIENT)
   static record Звезда(long t0, double vx, double vy, double жизнь, double серый) {
   }

   @Environment(EnvType.CLIENT)
   static enum Замок {
      НЕТ,
      ЗАПЕРТ,
      ЛОМАЕТСЯ;

      // $FF: synthetic method
      private static Замок[] $values() {
         return new Замок[]{НЕТ, ЗАПЕРТ, ЛОМАЕТСЯ};
      }
   }

   @Environment(EnvType.CLIENT)
   static record Видна(Частица ч, double x, double y, double a) {
   }

   @Environment(EnvType.CLIENT)
   static record МечКадр(double[] т, double прозр, double tн) {
   }

   @Environment(EnvType.CLIENT)
   static final class Повышение {
      final int старая;
      final int в;
      final long t0;
      boolean разбит;

      Повышение(int старая, int в, long t0) {
         this.старая = старая;
         this.в = в;
         this.t0 = t0;
      }
   }

   @Environment(EnvType.CLIENT)
   static record Осколок(long t0, double x, double y, double vx, double vy, double жизнь, int цвет) {
   }

   @Environment(EnvType.CLIENT)
   private static record Отложенный(long когда, SoundEvent з, double громкость, double высота) {
   }
}
