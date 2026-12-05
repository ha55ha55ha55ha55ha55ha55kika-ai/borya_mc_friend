package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;

public final class RainTalk {
   static final int МЕЖДУ = 80;
   static final double БЕЖАТЬ_ЕЩЁ = (double)5.0F;
   static final int ПЕРЕЖДАТЬ_ОТ = 2400;
   static final int ПЕРЕЖДАТЬ_ДО = 3600;
   static final int ЖДАТЬ_СКАЗАТЬ = 160;
   static final int ЖДАТЬ_ВЫСОХ = 400;
   static final int ЖДАТЬ_НАЧАЛО = 100;
   static final int НОВЫЙ_ДОЖДЬ = 600;
   static final int ГЛЯДЕТЬ = 20;
   static final int ДОВЕСТИ = 20;
   static final int ИСКАТЬ_УЛИЦУ = 8;
   static final double ТЫ_РЯДОМ = (double)16.0F;
   public static final String ПРО_ПОГОДУ = "сказал про погоду";
   private static final AtomicInteger СБРОС;
   private int сброшено;
   private boolean дождь;
   private long дождьБыл;
   private boolean началоГотово;
   private long началоЖдётС;
   private boolean бегСказан;
   private boolean прятался;
   private Shelter.Вид добежалДо;
   private long добежалКогда;
   private long пережидатьС;
   private boolean негдеСказано;
   private long негдеС;
   private boolean высохСказано;
   private long высохЖдётС;
   private boolean мокВЭтотДождь;
   private long конецЖдётС;
   private long снегБыл;
   private boolean снегЖдёт;
   private Сценка сценка;
   private Vec3d смотрелНаТочку;
   private PlayerEntity смотрелНаТебя;
   private long последняя;
   private Lines.Фраза говорит;
   private int кусок;
   private int взгляд;
   private final List<Identifier> история;
   private Lines.Фраза последняяФраза;

   public RainTalk() {
      this.сброшено = СБРОС.get();
      this.дождьБыл = -1L;
      this.началоЖдётС = -1L;
      this.добежалКогда = -1L;
      this.пережидатьС = -1L;
      this.негдеС = -1L;
      this.высохЖдётС = -1L;
      this.конецЖдётС = -1L;
      this.снегБыл = -1L;
      this.последняя = -1L;
      this.кусок = -1;
      this.взгляд = Integer.MIN_VALUE;
      this.история = new ArrayList();
   }

   public static void сброс() {
      СБРОС.incrementAndGet();
   }

   public void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         long var9 = мир.getTime();
         if (this.сброшено != СБРОС.get()) {
            this.сброшено = СБРОС.get();
            this.сбросить(who, var9);
         }

         this.лицоПоКуску(who);
         if (who.bubble().моя(this)) {
            this.последняя = var9;
         }

         Weather погода = who.погода();
         boolean снаружи = погода.снаружиДождь();
         boolean наНём = снаружи && погода.сейчас().где() == Weather.Где.НА_НЁМ;
         boolean прячется = who.tasks().current() instanceof Hide;
         if (снаружи) {
            if (!this.дождь || var9 - this.дождьБыл > 600L) {
               this.новыйДождь();
            }

            this.дождь = true;
            this.дождьБыл = var9;
         } else if (this.дождь && !мир.isRaining()) {
            this.дождь = false;
            this.кончился(who, var9);
         }

         this.сценка(who, var9, прячется);
         if (this.дождь) {
            this.началоИБег(who, var9, наНём, прячется);
            this.добежал(who, var9);
            this.высох(who, var9, прячется);
            this.пережидает(who, var9, прячется);
            this.негде(who, var9, наНём, прячется);
         } else {
            this.конец(who, var9);
         }

         this.снег(who, var9);
         this.прятался = прячется;
      }
   }

   private void новыйДождь() {
      this.началоГотово = false;
      this.началоЖдётС = -1L;
      this.пережидатьС = -1L;
      this.негдеСказано = false;
      this.негдеС = -1L;
      this.высохСказано = false;
      this.высохЖдётС = -1L;
      this.мокВЭтотДождь = false;
      this.конецЖдётС = -1L;
   }

   private void началоИБег(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
      if (!this.началоГотово && наНём) {
         if (this.началоЖдётС < 0L) {
            this.началоЖдётС = сейчас;
         }

         if (who.said().можно(Lines.ДОЖДЬ_НАЧАЛСЯ, сейчас) && сейчас - this.началоЖдётС <= 100L) {
            if (this.можно(who, сейчас) && this.сразу(who, Lines.ДОЖДЬ_НАЧАЛСЯ, "первые капли", сейчас)) {
               this.началоГотово = true;
            }
         } else {
            this.началоГотово = true;
         }
      }

      if (прячется && !this.прятался) {
         this.бегСказан = false;
      }

      if (прячется && !this.бегСказан && who.said().можно(Lines.ДОЖДЬ_БЕЖИТ, сейчас)) {
         Shelter.Место м = who.укрытие().место();
         if (м != null && Math.sqrt(who.getBlockPos().getSquaredDistance(м.где())) > (double)5.0F && this.можно(who, сейчас)) {
            this.бегСказан = this.сразу(who, Lines.ДОЖДЬ_БЕЖИТ, "бежит в укрытие: " + м.словами(), сейчас);
         }

      }
   }

   void спрятался(BoryaEntity who, Shelter.Вид вид) {
      this.добежалДо = вид;
      this.добежалКогда = who.getWorld().getTime();
   }

   private void добежал(BoryaEntity who, long сейчас) {
      if (this.добежалДо != null) {
         if (сейчас - this.добежалКогда > 160L) {
            this.добежалДо = null;
         } else if (this.можно(who, сейчас)) {
            boolean дом = this.добежалДо == Shelter.Вид.ДОМ || this.добежалДо == Shelter.Вид.ДОМ_У_ПЕЧКИ;
            Identifier вид = дом ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
            if (who.said().можно(вид, сейчас)) {
               this.глядя(who, вид, Set.of(), "спрятался: " + this.добежалДо.слово, false, сейчас);
            }

            this.добежалДо = null;
            this.пережидатьС = сейчас + (long)this.через(who);
         }
      }
   }

   private void высох(BoryaEntity who, long сейчас, boolean прячется) {
      int уровень = who.вода().уровень();
      if (уровень > 0) {
         this.мокВЭтотДождь = true;
      }

      if (!this.высохСказано && this.высохЖдётС < 0L && this.мокВЭтотДождь && уровень == 0 && who.погода().вСухомУДождя() && !прячется) {
         this.высохЖдётС = сейчас;
         this.мокВЭтотДождь = false;
         this.добежалДо = null;
      }

      if (this.высохЖдётС >= 0L) {
         if (сейчас - this.высохЖдётС <= 400L && who.погода().вСухомУДождя()) {
            if (this.можно(who, сейчас)) {
               Identifier вид = Shelter.дома(who) ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
               this.глядя(who, вид, Set.of("сухой"), "высох в укрытии", false, сейчас);
               this.высохСказано = true;
               this.высохЖдётС = -1L;
            }

         } else {
            this.высохЖдётС = -1L;
         }
      }
   }

   private void пережидает(BoryaEntity who, long сейчас, boolean прячется) {
      if (who.погода().вСухомУДождя() && !прячется) {
         if (this.пережидатьС < 0L) {
            this.пережидатьС = сейчас + (long)this.через(who);
         } else {
            if (сейчас >= this.пережидатьС && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_ЖДЁТ, сейчас)) {
               this.глядя(who, Lines.ДОЖДЬ_ЖДЁТ, Set.of(), "пережидает дождь", false, сейчас);
               this.пережидатьС = сейчас + (long)this.через(who);
            }

         }
      }
   }

   private void негде(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
      if (наНём && !прячется && who.укрытие().нет()) {
         boolean пора = !this.негдеСказано || сейчас >= this.негдеС;
         if (пора && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_НЕГДЕ, сейчас)) {
            this.сразу(who, Lines.ДОЖДЬ_НЕГДЕ, "укрытия нет", сейчас);
            this.негдеСказано = true;
            this.негдеС = сейчас + (long)this.через(who);
         }

      }
   }

   private void кончился(BoryaEntity who, long сейчас) {
      this.добежалДо = null;
      this.высохЖдётС = -1L;
      if (this.сценка != null && this.сценка.шаг != RainTalk.Шаг.ГОВОРИТ) {
         this.бросить(who);
      }

      if (who.said().можно(Lines.ДОЖДЬ_КОНЧИЛСЯ, сейчас)) {
         this.конецЖдётС = сейчас;
      }

   }

   private void конец(BoryaEntity who, long сейчас) {
      if (this.конецЖдётС >= 0L) {
         if (сейчас - this.конецЖдётС > 160L) {
            this.конецЖдётС = -1L;
         } else {
            if (this.можно(who, сейчас)) {
               this.конецЖдётС = -1L;
               this.глядя(who, Lines.ДОЖДЬ_КОНЧИЛСЯ, Set.of(), "дождь кончился", true, сейчас);
            }

         }
      }
   }

   private void снег(BoryaEntity who, long сейчас) {
      Weather.Сводка с = who.погода().сейчас();
      boolean наНём = с.что() == Weather.Осадки.СНЕГ && с.где() == Weather.Где.НА_НЁМ;
      if (наНём) {
         if (this.снегБыл < 0L || сейчас - this.снегБыл > 600L) {
            this.снегЖдёт = true;
         }

         this.снегБыл = сейчас;
      }

      if (this.снегЖдёт) {
         if (наНём && who.said().можно(Lines.СНЕГ, сейчас)) {
            if (this.можно(who, сейчас)) {
               this.сразу(who, Lines.СНЕГ, "пошёл снег", сейчас);
               this.снегЖдёт = false;
            }

         } else {
            this.снегЖдёт = false;
         }
      }
   }

   private boolean сразу(BoryaEntity who, Identifier вид, String почему, long сейчас) {
      Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom(), this.есть(who));
      if (ф.пусто()) {
         return false;
      } else {
         Сценка с = new Сценка(вид, ф, почему);
         с.ты = ф.тебе() ? this.ты(who) : null;
         this.говорить(who, с, сейчас);
         return true;
      }
   }

   private void глядя(BoryaEntity who, Identifier вид, Set<String> нужно, String почему, boolean поглядеть, long сейчас) {
      Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom(), this.есть(who), нужно);
      if (!ф.пусто()) {
         Сценка с = new Сценка(вид, ф, почему);
         PlayerEntity ты = this.ты(who);
         Vec3d улица = улица(who);
         if (поглядеть && улица != null) {
            с.шаг = RainTalk.Шаг.УЛИЦА;
            с.точка = улица;
            с.ты = ф.тебе() ? ты : null;
         } else {
            с.шаг = RainTalk.Шаг.ПОВОРОТ;
            if (ф.тебе() && ты != null) {
               с.ты = ты;
            } else if (улица != null) {
               с.точка = улица;
            } else {
               с.ты = ты;
            }
         }

         if (!с.естьКуда()) {
            this.говорить(who, с, сейчас);
         } else {
            с.с = сейчас;
            this.сценка = с;
            this.смотреть(who, с);
         }
      }
   }

   private void сценка(BoryaEntity who, long сейчас, boolean прячется) {
      Сценка с = this.сценка;
      if (с != null) {
         Task дело = who.tasks().current();
         if (!(дело instanceof Boom) && !(дело instanceof Fear) && !(дело instanceof Foe) && !(дело instanceof Fallen) && !who.ordered() && !прячется && !занятКроватью(дело) && who.ворчитНа() == null) {
            long прошло = сейчас - с.с;
            switch (с.шаг.ordinal()) {
               case 0:
                  this.смотреть(who, с);
                  if ((!who.eyes().наЦели() || прошло < 20L) && прошло < 40L) {
                     return;
                  }

                  if (с.ты != null) {
                     с.точка = null;
                     с.шаг = RainTalk.Шаг.ПОВОРОТ;
                     с.с = сейчас;
                     this.смотреть(who, с);
                     return;
                  }

                  this.говоритьВСценке(who, с, сейчас);
                  break;
               case 1:
                  this.смотреть(who, с);
                  if (who.eyes().наЦели() || прошло >= 20L) {
                     this.говоритьВСценке(who, с, сейчас);
                  }
                  break;
               case 2:
                  if (who.bubble().моя(this)) {
                     this.смотреть(who, с);
                     return;
                  }

                  this.бросить(who);
            }

         } else {
            this.бросить(who);
         }
      }
   }

   private void говоритьВСценке(BoryaEntity who, Сценка с, long сейчас) {
      if (who.bubble().говорит()) {
         if (сейчас - с.с > 160L) {
            this.бросить(who);
         }

      } else {
         this.говорить(who, с, сейчас);
      }
   }

   private void смотреть(BoryaEntity who, Сценка с) {
      if (с.шаг == RainTalk.Шаг.УЛИЦА && с.точка != null) {
         who.eyes().смотреть(с.точка, false);
      } else if (с.ты != null) {
         who.eyes().смотреть(с.ты);
      } else if (с.точка != null) {
         who.eyes().смотреть(с.точка, false);
      }

   }

   private void бросить(BoryaEntity who) {
      Сценка с = this.сценка;
      this.сценка = null;
      if (с != null) {
         boolean наш = с.ты != null && who.eyes().кто() == с.ты || с.точка != null && who.eyes().точка() == с.точка;
         if (наш) {
            who.eyes().отпустить();
         }

      }
   }

   public boolean держитВзгляд() {
      return this.сценка != null && this.сценка.естьКуда();
   }

   private boolean можно(BoryaEntity who, long сейчас) {
      if (this.сценка == null && !who.bubble().говорит() && (this.последняя < 0L || сейчас - this.последняя >= 80L)) {
         Water вода = who.вода();
         if (!вода.вВоде() && !вода.мнётся() && "НЕТ".equals(вода.наБерегу())) {
            Task дело = who.tasks().current();
            return !(дело instanceof Boom) && !(дело instanceof Fear) && !(дело instanceof Foe) && !(дело instanceof Fallen) && !(дело instanceof Tell) && !(дело instanceof Ashore) && !занятКроватью(дело) && who.ворчитНа() == null;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean занятКроватью(Task дело) {
      boolean var10000;
      if (!(дело instanceof BedCarry)) {
         label26: {
            if (дело instanceof Sleep) {
               Sleep сон = (Sleep)дело;
               if (сон.занятКроватью()) {
                  break label26;
               }
            }

            var10000 = false;
            return var10000;
         }
      }

      var10000 = true;
      return var10000;
   }

   private void говорить(BoryaEntity who, Сценка с, long сейчас) {
      Lines.Фраза ф = с.ф;
      who.bubble().сказать((Lines.Фраза)ф, (Object)this);
      who.said().сказал(с.вид, сейчас);
      who.met().встретил(с.вид);
      this.говорит = ф;
      this.кусок = -1;
      this.взгляд = Integer.MIN_VALUE;
      this.последняя = сейчас;
      this.история.add(с.вид);
      this.последняяФраза = ф;
      this.смотрелНаТочку = с.ты == null ? с.точка : null;
      this.смотрелНаТебя = с.ты;
      if (с.естьКуда()) {
         с.шаг = RainTalk.Шаг.ГОВОРИТ;
         с.с = сейчас;
         this.сценка = с;
         this.смотреть(who, с);
      }

      who.diary().write(сейчас, ф.тебе() ? "сказал игроку" : "сказал про погоду", "«" + ф.текст() + "»", "", 1, who.ordered() ? "приказ человека" : who.tasks().now(), с.почему);
      McFriend.LOGGER.info("Боря: погода — «{}» ({}, {}; глядя {})", new Object[]{ф.текст(), с.вид.getPath(), с.почему, с.ты != null ? "на тебя" : (с.точка != null ? "на улицу" : "как есть")});
   }

   private Set<String> есть(BoryaEntity who) {
      Set<String> есть = new HashSet();
      ServerWorld мир = (ServerWorld)who.getWorld();
      if (who.вода().уровень() == 0 && !who.вода().вВоде()) {
         есть.add("сухой");
      } else {
         есть.add("мокрый");
      }

      PlayerEntity ты = this.ты(who);
      if (ты != null && (мир.hasRain(ты.getBlockPos()) || мир.hasRain(BlockPos.ofFloored(ты.getX(), ты.getBoundingBox().maxY, ты.getZ())))) {
         есть.add("ты под дождём");
      }

      if (!Shelter.дома(who)) {
         есть.add("не дома");
      }

      BlockPos печка = Shelter.печкаДома(who);
      if (печка != null) {
         есть.add("есть печка");
         BlockState блок = мир.getBlockState(печка);
         if (блок.contains(Properties.LIT) && (Boolean)блок.get(Properties.LIT)) {
            есть.add("печка горит");
         }
      }

      Weather.Крыша чем = who.погода().сейчас().чем();
      if (чем == Weather.Крыша.ЛИСТВА) {
         есть.add("под деревом");
      } else if (чем == Weather.Крыша.КРЫША || чем == Weather.Крыша.ВОДА) {
         есть.add("не под деревом");
      }

      return есть;
   }

   private PlayerEntity ты(BoryaEntity who) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), (double)16.0F, (кто) -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
   }

   private int через(BoryaEntity who) {
      return 2400 + who.getRandom().nextInt(1201);
   }

   static Vec3d улица(BoryaEntity who) {
      ServerWorld мир = (ServerWorld)who.getWorld();
      Vec3d глаза = who.getEyePos();
      BlockPos ноги = who.getBlockPos();
      if (!Shelter.подКрышей(мир, ноги)) {
         return глаза.add(Vec3d.fromPolar(-45.0F, who.getHeadYaw()).multiply((double)6.0F));
      } else {
         List<BlockPos> открытые = new ArrayList();

         for(int dx = -8; dx <= 8; ++dx) {
            for(int dz = -8; dz <= 8; ++dz) {
               if (dx != 0 || dz != 0) {
                  int x = ноги.getX() + dx;
                  int z = ноги.getZ() + dz;
                  if (мир.getTopY(net.minecraft.world.Heightmap.Type.field_13197, x, z) <= ноги.getY() + 1) {
                     открытые.add(new BlockPos(x, ноги.getY(), z));
                  }
               }
            }
         }

         открытые.sort(Comparator.comparingDouble((к) -> к.getSquaredDistance(ноги)));

         for(BlockPos к : открытые) {
            Vec3d цель = new Vec3d((double)к.getX() + (double)0.5F, глаза.y, (double)к.getZ() + (double)0.5F);
            HitResult удар = мир.raycast(new RaycastContext(глаза, цель, ShapeType.field_23142, FluidHandling.field_1348, who));
            if (удар.getType() == net.minecraft.util.hit.HitResult.Type.field_1333) {
               return цель.add(цель.subtract(глаза).normalize().multiply((double)2.0F));
            }
         }

         return null;
      }
   }

   private void сбросить(BoryaEntity who, long сейчас) {
      who.said().забыть();
      this.последняя = -1L;
      this.началоГотово = false;
      this.началоЖдётС = -1L;
      this.высохСказано = false;
      this.негдеСказано = false;
      this.снегЖдёт = this.снегБыл >= 0L;
      this.пережидатьС = сейчас + 100L;
      this.негдеС = сейчас + 100L;
      McFriend.LOGGER.info("Боря: молчание сброшено — из окна");
   }

   private void лицоПоКуску(BoryaEntity who) {
      if (this.говорит != null) {
         if (who.bubble().чья() != this) {
            this.говорит = null;
         } else {
            int сейчас = who.bubble().кусок();
            if (сейчас >= 0 && сейчас != this.кусок) {
               this.кусок = сейчас;
               if (сейчас < this.говорит.куски().size() && ((Lines.Кусок)this.говорит.куски().get(сейчас)).моргнуть()) {
                  who.eyes().моргнутьСейчас();
               }

               int лицо = this.говорит.взглядКуска(сейчас);
               if (лицо != this.взгляд) {
                  this.взгляд = лицо;
                  if (лицо != 0) {
                     float секунд = this.говорит.держать(сейчас);
                     if (who.eyes().выходкаСейчас() == лицо) {
                        who.eyes().продлить(лицо, секунд);
                     } else {
                        who.eyes().выходка(лицо, секунд);
                     }
                  }
               }

            }
         }
      }
   }

   public List<Identifier> история() {
      return this.история;
   }

   public Vec3d улицаСейчас() {
      Сценка с = this.сценка;
      if (с == null) {
         return null;
      } else {
         return с.шаг != RainTalk.Шаг.УЛИЦА && с.ты != null ? null : с.точка;
      }
   }

   public Lines.Фраза последняяФраза() {
      return this.последняяФраза;
   }

   public Vec3d смотрелНаТочку() {
      return this.смотрелНаТочку;
   }

   public PlayerEntity смотрелНаТебя() {
      return this.смотрелНаТебя;
   }

   static {
      Diary.класс("сказал про погоду", Diary.Класс.ВПЕЧАТЛЕНИЯ);
      СБРОС = new AtomicInteger();
   }

   private static enum Шаг {
      УЛИЦА,
      ПОВОРОТ,
      ГОВОРИТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{УЛИЦА, ПОВОРОТ, ГОВОРИТ};
      }
   }

   private static final class Сценка {
      final Identifier вид;
      final Lines.Фраза ф;
      final String почему;
      Шаг шаг;
      long с;
      Vec3d точка;
      PlayerEntity ты;

      Сценка(Identifier вид, Lines.Фраза ф, String почему) {
         this.вид = вид;
         this.ф = ф;
         this.почему = почему;
      }

      boolean естьКуда() {
         return this.точка != null || this.ты != null;
      }
   }
}
