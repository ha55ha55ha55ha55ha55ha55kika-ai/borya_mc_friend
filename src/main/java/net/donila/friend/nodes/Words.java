package net.donila.friend.nodes;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Diary;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.TalkAction;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;

public final class Words {
   static final String ДА = "да";
   static final String НЕТ = "нет";
   static final int COSTLY_EVERY = 20;
   private static final Set<String> METERS = Set.of("сытость", "отношения", "желание внимания");
   static final double FAR = (double)64.0F;
   static final int ГЛЯНУТЬ_ОТДАВАЯ = 30;
   private static final Set<String> EVENTS = Set.of("игрок дал");
   private static final int FULL = 20;

   private Words() {
   }

   private static String yes(boolean answer) {
      return answer ? "да" : "нет";
   }

   public static Question costly(final Question question) {
      return new Question() {
         private int askedAt = Integer.MIN_VALUE;
         private String answer;
         private PlayerEntity player;

         public String ask(Run run) {
            int now = run.who.age;
            if (this.answer != null && now >= this.askedAt && now - this.askedAt < 20) {
               run.player = this.player;
               return this.answer;
            } else {
               this.answer = question.ask(run);
               this.askedAt = now;
               this.player = run.player;
               return this.answer;
            }
         }
      };
   }

   private static String meter(String name) {
      if (!METERS.contains(name)) {
         throw new IllegalArgumentException("показателя «" + name + "» у Бори нет");
      } else {
         return name;
      }
   }

   public static Question meterBelow(String meter, double number) {
      String name = meter(meter);
      return (run) -> yes(run.who.meters().value(name) < number);
   }

   public static Question meterAbove(String meter, double number) {
      String name = meter(meter);
      return (run) -> yes(run.who.meters().value(name) > number);
   }

   public static Question belt(String meter, double[] edges, String... answers) {
      String name = meter(meter);
      if (answers.length != edges.length + 1) {
         throw new IllegalArgumentException("у «" + name + "» поясов " + (edges.length + 1) + ", а ответов " + answers.length);
      } else {
         return (run) -> {
            Meter m = run.who.meters().get(name);
            if (!Arrays.equals(m.edges(), edges)) {
               throw new IllegalStateException("границы поясов «" + name + "» у показателя " + Arrays.toString(m.edges()) + ", а у этой ноды " + Arrays.toString(edges) + " — собранное из нод протухло, пересобери мод");
            } else {
               return answers[m.level()];
            }
         };
      }
   }

   public static Question sumBelow(String first, String second, double number) {
      String a = meter(first);
      String b = meter(second);
      return (run) -> yes(run.who.meters().value(a) + run.who.meters().value(b) < number);
   }

   public static Action changeMeter(String meter, double delta) {
      String name = meter(meter);
      return instant((run) -> run.who.meters().get(name).add(delta));
   }

   public static Question bagHas(String rule) {
      Predicate<ItemStack> fits = Rules.of(rule);
      return (run) -> yes(Box.has(run.who.bag(), fits));
   }

   public static Question giftMatches(String rule) {
      Predicate<ItemStack> fits = Rules.of(rule);
      return (run) -> yes(!run.gift().isEmpty() && fits.test(run.gift()));
   }

   public static Question chance(double share) {
      return (run) -> yes(run.who.getRandom().nextDouble() < share);
   }

   public static Question switchOn(String name) {
      if (!"ходить за мной".equals(name) && !"брать из моих сундуков".equals(name)) {
         throw new IllegalArgumentException("галочки «" + name + "» у Бори нет");
      } else {
         return (run) -> yes(run.who.switched(name));
      }
   }

   public static Question playerNear(double blocks) {
      return (run) -> {
         run.player = nearest(run.who, blocks);
         return yes(run.player != null);
      };
   }

   static PlayerEntity nearest(BoryaEntity who, double within) {
      return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), within, (entity) -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
   }

   public static Action lookAt(final String what, double seconds, double until) {
      final int from = (int)Math.round(Math.max((double)0.0F, seconds) * (double)20.0F);
      final int to = (int)Math.round(Math.max((double)0.0F, until) * (double)20.0F);
      return new Action() {
         private int left;

         public Step start(Run run) {
            this.цель(run);
            this.left = to > from ? from + run.who.getRandom().nextInt(to - from + 1) : from;
            return this.left <= 0 ? Step.DONE : Step.RUNNING;
         }

         public Step tick(Run run) {
            if (--this.left > 0) {
               return Step.RUNNING;
            } else {
               run.who.eyes().отпустить();
               run.lookAt = null;
               return Step.DONE;
            }
         }

         public void stop(Run run) {
            if (this.left > 0) {
               run.who.eyes().отпустить();
               run.lookAt = null;
            }

         }

         public boolean gazes() {
            return true;
         }

         public String doing() {
            return "смотрит";
         }

         private void цель(Run run) {
            if ("вперёд себя".equals(what)) {
               run.who.eyes().отпустить();
               run.lookAt = null;
            } else if (!"игрока".equals(what)) {
               throw new IllegalArgumentException("смотреть на «" + what + "» мод пока не умеет");
            } else {
               if (run.player == null) {
                  run.player = Words.nearest(run.who, (double)64.0F);
               }

               if (run.player != null) {
                  run.who.eyes().смотреть(run.player);
               }

               run.lookAt = run.player;
            }
         }
      };
   }

   public static Action goTo(String where) {
      Object var10000;
      switch (where) {
         case "сундук" -> var10000 = new ChestWords.Walk();
         case "игрок" -> var10000 = new PlayerWalk((double)4.0F);
         default -> throw new IllegalArgumentException("идти к «" + where + "» мод пока не умеет");
      }

      return (Action)var10000;
   }

   public static Action comeTo(double blocks) {
      return new PlayerWalk(blocks);
   }

   public static Question chestNear(String whose, double blocks) {
      if (!"игрока".equals(whose)) {
         throw new IllegalArgumentException("сундуки «" + whose + "» книжка мест пока не различает");
      } else {
         return new ChestWords.Near(blocks);
      }
   }

   public static Action putIntoChest(String rule) {
      return new ChestWords.Put(Rules.of(rule));
   }

   public static Action waitFor(double seconds, double until) {
      final int from = (int)Math.round(Math.max((double)0.0F, seconds) * (double)20.0F);
      final int to = (int)Math.round(Math.max((double)0.0F, until) * (double)20.0F);
      return new Action() {
         private int waited;
         private int ticks;

         public Step start(Run run) {
            this.waited = 0;
            this.ticks = to > from ? from + run.who.getRandom().nextInt(to - from + 1) : from;
            return this.ticks <= 0 ? Step.DONE : Step.RUNNING;
         }

         public Step tick(Run run) {
            return ++this.waited >= this.ticks ? Step.DONE : Step.RUNNING;
         }

         public String doing() {
            return "ждёт";
         }
      };
   }

   public static Question happened(String what, String rule, double minutes) {
      event(what);
      if (minutes < (double)0.0F) {
         throw new IllegalArgumentException("«" + what + "» за " + minutes + " минут — назад журнал не смотрит");
      } else {
         long within = Math.round(minutes * (double)60.0F * (double)20.0F);
         if (within > Diary.life(what)) {
            throw new IllegalArgumentException("нода спрашивает про «" + what + "» за " + minutes + " минут, а журнал помнит его " + (double)Diary.life(what) / (double)1200.0F + ". Ответ был бы враньём — укороти вопрос или удлини память события");
         } else {
            Predicate<Diary.Entry> fits = anything(rule) ? (entry) -> true : byRule(Rules.of(rule));
            return (run) -> yes(run.who.diary().happened(run.who.getWorld().getTime(), what, within, fits));
         }
      }
   }

   private static String event(String name) {
      if (!EVENTS.contains(name)) {
         throw new IllegalArgumentException("события «" + name + "» мод не записывает. Есть: " + String.join(", ", EVENTS));
      } else {
         return name;
      }
   }

   private static boolean anything(String rule) {
      return rule == null || rule.isBlank() || "что-нибудь".equals(rule);
   }

   private static Predicate<Diary.Entry> byRule(Predicate<ItemStack> fits) {
      return (entry) -> {
         ItemStack thing = thing(entry.thing());
         return !thing.isEmpty() && fits.test(thing);
      };
   }

   static ItemStack thing(String name) {
      if (name != null && !name.isEmpty()) {
         Identifier id = Identifier.tryParse(name);
         if (id == null) {
            return ItemStack.EMPTY;
         } else {
            Item item = (Item)Registries.ITEM.get(id);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public static Action talk(String name, String task, String wait, double seconds, String eye, double look, String... answers) {
      boolean var10000;
      switch (wait) {
         case "да" -> var10000 = true;
         case "нет" -> var10000 = false;
         default -> throw new IllegalArgumentException("ждать ответа — «да» или «нет», а не «" + wait + "»");
      }

      boolean waiting = var10000;
      switch (eye == null ? "" : eye.trim()) {
         case "да":
         case "":
            var10000 = true;
            break;
         case "нет":
            var10000 = false;
            break;
         default:
            throw new IllegalArgumentException("зрительный контакт — «да» или «нет», а не «" + eye + "»");
      }

      boolean looking = var10000;
      if (name.isBlank()) {
         throw new IllegalArgumentException("у разговора нет имени — не понять, куда писать промт");
      } else {
         int held = look > (double)0.0F ? (int)Math.round(look * (double)20.0F) : 0;
         return new TalkAction(name.trim(), task, List.of(answers), waiting, (int)Math.round(seconds), looking, held);
      }
   }

   public static Question flagSet(String name) {
      return (run) -> yes(run.who.notes().flag(name));
   }

   public static Action setFlag(String name) {
      return instant((run) -> run.who.notes().flag(name, true));
   }

   public static Action clearFlag(String name) {
      return instant((run) -> run.who.notes().flag(name, false));
   }

   public static Question markSet(String name) {
      return (run) -> yes(run.who.notes().mark(name, run.who.getWorld().getTime()));
   }

   public static Action setMark(String name, double seconds) {
      return instant((run) -> run.who.notes().mark(name, seconds, run.who.getWorld().getTime()));
   }

   public static Question counterReached(String name, double number) {
      return (run) -> yes((double)run.who.notes().count(name) >= number);
   }

   public static Action countUp(String name) {
      return instant((run) -> run.who.notes().bump(name));
   }

   public static Action resetCounters() {
      return instant((run) -> run.who.notes().resetAll());
   }

   public static Question foodThatFits() {
      return (run) -> {
         Meter satiety = run.who.meters().get("сытость");
         return satiety == null ? "нет" : yes(!Food.best(run.who.bag(), satiety.max() - satiety.value()).isEmpty());
      };
   }

   public static Action eat(String how) {
      boolean var10000;
      switch (how) {
         case "скромное" -> var10000 = true;
         case "сытное" -> var10000 = false;
         default -> throw new IllegalArgumentException("есть можно «скромное» или «сытное», а не «" + how + "»");
      }

      boolean modest = var10000;
      return eating((run) -> {
         Meter satiety = run.who.meters().get("сытость");
         double room = satiety == null ? (double)10.0F : satiety.max() - satiety.value();
         ItemStack food = modest ? Food.modest(run.who.bag(), room) : Food.best(run.who.bag(), room);
         return food.isEmpty() ? Food.smallest(run.who.bag()) : food;
      });
   }

   public static Action eatGift() {
      return eating((run) -> {
         ItemStack same = alike(run.who.bag(), run.gift());
         if (same.isEmpty()) {
            McFriend.LOGGER.info("Боря: «съесть ту вещь» — {}", run.gift().isEmpty() ? "а вещи и не давали; иду дальше" : "«" + run.gift().getName().getString() + "» в мешке нет; иду дальше");
         }

         return same;
      });
   }

   public static Action giveBack() {
      return instant((run) -> {
         ItemStack gift = run.gift();
         if (gift.isEmpty()) {
            McFriend.LOGGER.info("Боря: «вернуть ту вещь» — а вещи и не давали; иду дальше");
         } else {
            ItemStack back = Toss.take(run.who.bag(), gift, gift.getCount());
            if (back.isEmpty()) {
               McFriend.LOGGER.info("Боря: «вернуть ту вещь» — {} в мешке нет; иду дальше", gift.getName().getString());
            } else {
               PlayerEntity to = run.giver() != null ? run.giver() : run.player;
               if (to != null) {
                  run.who.eyes().оглянуться(to.getEyePos(), 30);
               }

               Toss.toss(run.who, back, to == null ? null : to.getPos().add((double)0.0F, (double)0.5F, (double)0.0F));
               McFriend.LOGGER.info("Боря: вернул {} {}", Toss.name(back), to == null ? "просто наземь" : "человеку " + to.getName().getString());
            }
         }
      });
   }

   public static Action giveTo(String rule, String how, int count, String which) {
      Predicate<ItemStack> fits = Rules.of(rule);
      String mode = how == null ? "" : how.trim();
      if (!"число".equals(mode) && !"сколько не хватает".equals(mode) && !"половину своего".equals(mode)) {
         throw new IllegalArgumentException("отдавать можно «число», «сколько не хватает» или «половину своего», а не «" + how + "»");
      } else {
         boolean var10000;
         switch (which == null ? "" : which.trim()) {
            case "скромное":
            case "":
               var10000 = true;
               break;
            case "сытное":
               var10000 = false;
               break;
            default:
               throw new IllegalArgumentException("отдавать можно «скромное» или «сытное», а не «" + which + "»");
         }

         boolean modest = var10000;
         return instant((run) -> {
            PlayerEntity to = run.player != null ? run.player : nearest(run.who, (double)64.0F);
            if (to == null) {
               McFriend.LOGGER.info("Боря: «отдать игроку» — а игрока рядом нет; иду дальше");
            } else {
               run.player = to;
               Inventory bag = run.who.bag();
               ItemStack pick = pickOut(bag, fits, modest);
               if (pick.isEmpty()) {
                  McFriend.LOGGER.info("Боря: «отдать игроку» — {} в мешке нет; иду дальше", rule);
               } else {
                  int var10000;
                  switch (mode) {
                     case "сколько не хватает" -> var10000 = toFill(to, pick);
                     case "половину своего" -> var10000 = Math.max(1, sameCount(bag, pick) / 2);
                     default -> var10000 = count;
                  }

                  int want = var10000;
                  ItemStack out = Toss.take(bag, pick, want);
                  if (out.isEmpty()) {
                     McFriend.LOGGER.info("Боря: «отдать игроку» — просил себя отдать {} шт., а отдавать нечего; иду дальше", want);
                  } else {
                     run.who.eyes().оглянуться(to.getEyePos(), 30);
                     Toss.toss(run.who, out, to.getPos().add((double)0.0F, (double)0.5F, (double)0.0F));
                     McFriend.LOGGER.info("Боря: отдал {} человеку {}", Toss.name(out), to.getName().getString());
                  }
               }
            }
         });
      }
   }

   private static ItemStack pickOut(Inventory bag, Predicate<ItemStack> fits, boolean modest) {
      ItemStack best = ItemStack.EMPTY;
      double mark = (double)0.0F;
      if (bag == null) {
         return best;
      } else {
         for(int slot = 0; slot < bag.size(); ++slot) {
            ItemStack there = bag.getStack(slot);
            if (!there.isEmpty() && fits.test(there)) {
               double gives = Food.restores(there);
               if (!best.isEmpty()) {
                  if (modest) {
                     if (!(gives < mark)) {
                        continue;
                     }
                  } else if (!(gives > mark)) {
                     continue;
                  }
               }

               best = there;
               mark = gives;
            }
         }

         return best;
      }
   }

   private static int sameCount(Inventory bag, ItemStack like) {
      int found = 0;

      for(int slot = 0; slot < bag.size(); ++slot) {
         ItemStack there = bag.getStack(slot);
         if (!there.isEmpty() && ItemStack.areItemsAndComponentsEqual(there, like)) {
            found += there.getCount();
         }
      }

      return found;
   }

   private static int toFill(PlayerEntity to, ItemStack food) {
      double gives = Food.restores(food) * (double)2.0F;
      if (gives <= (double)0.0F) {
         return 1;
      } else {
         int missing = Math.max(0, 20 - to.getHungerManager().getFoodLevel());
         return Math.max(1, (int)Math.ceil((double)missing / gives));
      }
   }

   private static ItemStack alike(Inventory bag, ItemStack want) {
      if (bag != null && want != null && !want.isEmpty()) {
         for(int slot = 0; slot < bag.size(); ++slot) {
            ItemStack stack = bag.getStack(slot);
            if (!stack.isEmpty() && ItemStack.areItemsAndComponentsEqual(stack, want)) {
               return stack;
            }
         }

         return ItemStack.EMPTY;
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static Action eating(final Function<Run, ItemStack> choose) {
      return new Action() {
         private ItemStack food;
         private boolean dressed;
         private ItemStack costume;
         private int pause;
         private int waited;
         private int chewed;
         private int chewing;

         {
            this.food = ItemStack.EMPTY;
            this.costume = ItemStack.EMPTY;
         }

         public Step start(Run run) {
            this.food = (ItemStack)choose.apply(run);
            if (this.food.isEmpty()) {
               return Step.DONE;
            } else {
               ItemStack held = run.who.getMainHandStack();
               if (held.isEmpty() || run.who.stow(held).isEmpty()) {
                  this.costume = this.food.copyWithCount(1);
                  run.who.setStackInHand(Hand.field_5808, this.costume);
                  run.who.setEquipmentDropChance(EquipmentSlot.field_6173, 0.0F);
                  this.dressed = true;
               }

               this.pause = Settings.get().eatPause();
               this.waited = 0;
               this.chewed = 0;
               this.chewing = Math.max(1, Food.chewTicks(this.food) - 1);
               return Step.RUNNING;
            }
         }

         public Step tick(Run run) {
            if (this.food.isEmpty()) {
               this.undress(run);
               return Step.DONE;
            } else if (this.waited < this.pause) {
               ++this.waited;
               if (this.waited == this.pause && this.dressed) {
                  run.who.setCurrentHand(Hand.field_5808);
               }

               return Step.RUNNING;
            } else if (++this.chewed < this.chewing) {
               return Step.RUNNING;
            } else if (this.dressed && !run.who.isUsingItem()) {
               this.undress(run);
               return Step.DONE;
            } else {
               if (this.dressed) {
                  run.who.clearActiveItem();
               }

               String name = this.food.getName().getString();
               double gives = Food.eat(run.who.bag(), this.food);
               Meter satiety = run.who.meters().get("сытость");
               if (satiety != null) {
                  satiety.add(gives);
               }

               run.who.усталость().поел(run.who);
               run.who.getWorld().playSound((PlayerEntity)null, run.who.getX(), run.who.getY(), run.who.getZ(), SoundEvents.field_19149, SoundCategory.field_15254, 0.4F, 1.0F);
               McFriend.LOGGER.info("Боря: съел {} — сытости прибыло {}", name, String.format("%.1f", gives));
               this.undress(run);
               return Step.DONE;
            }
         }

         public void stop(Run run) {
            run.who.clearActiveItem();
            this.undress(run);
         }

         private void undress(Run run) {
            this.food = ItemStack.EMPTY;
            if (this.dressed) {
               this.dressed = false;
               if (run.who.getMainHandStack() == this.costume) {
                  run.who.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
                  run.who.setEquipmentDropChance(EquipmentSlot.field_6173, 2.0F);
               } else {
                  Words.strip(run.who.bag(), this.costume);
               }

               this.costume = ItemStack.EMPTY;
            }
         }

         public String doing() {
            return "ест";
         }
      };
   }

   private static void strip(Inventory bag, ItemStack stack) {
      for(int slot = 0; slot < bag.size(); ++slot) {
         if (bag.getStack(slot) == stack) {
            bag.setStack(slot, ItemStack.EMPTY);
            bag.markDirty();
            return;
         }
      }

   }

   private static Action instant(final Consumer<Run> what) {
      return new Action() {
         public Step start(Run run) {
            what.accept(run);
            return Step.DONE;
         }

         public Step tick(Run run) {
            return Step.DONE;
         }
      };
   }

   static final class PlayerWalk implements Action {
      static final double DEFAULT = (double)4.0F;
      static final double NEAREST = (double)1.0F;
      static final double FARTHEST = (double)16.0F;
      static final double REAIM = (double)3.0F;
      static final int CHECK = 10;
      static final int GIVE_UP = 1200;
      private final double close;
      private final int inner;
      private final int outer;
      private final double reaim;
      private PlayerEntity player;
      private Vec3d aimedAt;
      private int trip = -1;
      private int walked;
      private int nextCheck;

      PlayerWalk(double blocks) {
         double want = Math.max((double)1.0F, Math.min((double)16.0F, blocks));
         this.outer = (int)Math.round(want);
         this.inner = Math.max(1, this.outer - 2);
         this.close = Math.max((double)1.0F, want - (double)1.0F);
         this.reaim = Math.max((double)1.0F, Math.min((double)3.0F, this.close));
      }

      public Step start(Run run) {
         this.player = run.player != null ? run.player : Words.nearest(run.who, (double)64.0F);
         this.trip = -1;
         this.walked = 0;
         if (this.player == null) {
            return Step.done("не дошёл");
         } else {
            run.player = this.player;
            return this.close(run) ? Step.done("дошёл") : this.aim(run);
         }
      }

      public Step tick(Run run) {
         BoryaEntity who = run.who;
         if (!this.player.isRemoved() && this.player.isAlive()) {
            Gaze.глазами(who, (Entity)this.player);
            if (this.close(run)) {
               this.stop(run);
               return Step.done("дошёл");
            } else if (!this.mine(who)) {
               Gaze.отпустить(who, this.player);
               return Step.done((double)who.distanceTo(this.player) <= (double)this.outer + (double)1.0F ? "дошёл" : "не дошёл");
            } else if (++this.walked > 1200) {
               this.stop(run);
               return Step.done("не дошёл");
            } else {
               if (who.age >= this.nextCheck) {
                  this.nextCheck = who.age + 10;
                  if (this.player.getPos().squaredDistanceTo(this.aimedAt) > this.reaim * this.reaim) {
                     return this.aim(run);
                  }
               }

               return Step.RUNNING;
            }
         } else {
            this.stop(run);
            return Step.done("не дошёл");
         }
      }

      public void stop(Run run) {
         if (this.mine(run.who)) {
            run.who.stop();
         }

         Gaze.отпустить(run.who, this.player);
      }

      public String doing() {
         return "идёт к игроку";
      }

      public boolean gazes() {
         return true;
      }

      private boolean close(Run run) {
         return (double)run.who.distanceTo(this.player) <= this.close;
      }

      private boolean mine(BoryaEntity who) {
         return this.trip >= 0 && who.trip() == this.trip;
      }

      private Step aim(Run run) {
         BoryaEntity who = run.who;
         BlockPos spot = Spots.near(who.getWorld(), Spots.of(who.getWorld()), this.player.getBlockPos(), this.inner, this.outer, 4, 3, who.getBlockPos(), (double)who.getHeight());
         if (spot == null) {
            this.stop(run);
            return Step.done("не дошёл");
         } else {
            who.sendTo(spot);
            this.aimedAt = this.player.getPos();
            this.trip = who.trip();
            this.nextCheck = who.age + 10;
            return Step.RUNNING;
         }
      }
   }
}
