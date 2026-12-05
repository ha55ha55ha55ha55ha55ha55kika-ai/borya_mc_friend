package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.mind.Settings;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.wood.Request;

public final class Инструменты {
   public static final long ПЕРЕРЫВ = 1200L;
   static final int ВМЕСТЕ = 30;
   static final int СОБРАТЬ = 12;
   static final int ЖДЁТ_РУКИ = 60;
   static final double ПОЧТИ = 0.1;
   static final double ЗЛЫЕ_БЛИЖЕ = (double)16.0F;
   private final List<Подарок> ждут = new ArrayList();
   private final List<ItemStack> некуда = new ArrayList();
   private final List<ItemStack> послеЗагрузки = new ArrayList();
   private NbtList сырые;
   private final Map<Род, Long> фразаВ = new EnumMap(Род.class);
   private RegistryWrapper.WrapperLookup реестры;
   static final int ЗАНЯТ_НЕДАВНО = 200;
   private long занятВ = -4611686018427387904L;
   public static volatile String последняяПодсказка;

   public static Род род(ItemStack s) {
      if (s.isEmpty()) {
         return null;
      } else if (s.isIn(ItemTags.field_42614)) {
         return Инструменты.Род.КИРКА;
      } else if (s.isIn(ItemTags.field_42612)) {
         return Инструменты.Род.ТОПОР;
      } else if (s.isIn(ItemTags.field_42615)) {
         return Инструменты.Род.ЛОПАТА;
      } else if (s.isIn(ItemTags.field_42613)) {
         return Инструменты.Род.МОТЫГА;
      } else {
         return s.isOf(Items.field_8378) ? Инструменты.Род.УДОЧКА : null;
      }
   }

   public static boolean судить(BoryaEntity who, ItemStack s) {
      Род р = род(s);
      return р != null && (р != Инструменты.Род.ТОПОР || !ждётТопор(who));
   }

   static boolean ждётТопор(BoryaEntity who) {
      Request р = who.дрова();
      return р != null && р.шаг == Request.Шаг.ТОПОР && "топор".equals(р.вопрос);
   }

   static boolean молча(BoryaEntity who) {
      return Цветы.беда(who) || who.враги().рядом(who, (double)16.0F);
   }

   boolean свободен(BoryaEntity who) {
      return (Цветы.свободен(who) || Follow.самСтоит(who)) && !(who.tasks().current() instanceof Блоки) && (!(who.tasks().current() instanceof Pickup) || who.getWorld().getTime() - this.занятВ > 200L);
   }

   private void делоЗапомнить(BoryaEntity who) {
      Task дело = who.tasks().current();
      if (дело != null && (!Цветы.свободен(who) || дело instanceof Блоки) && !(дело instanceof Pickup) && !(дело instanceof Инструмент) && !(дело instanceof Получил) && !(дело instanceof Вернуть) && !(дело instanceof ДержитРыбу) && !(дело instanceof Follow) && !переждать(who) && !молча(who)) {
         this.занятВ = who.getWorld().getTime();
      }
   }

   private static boolean наХоду(BoryaEntity who) {
      return who.tasks().current() instanceof Follow && !Follow.стоитСТобой(who);
   }

   private static boolean переждать(BoryaEntity who) {
      Task дело = who.tasks().current();
      return дело instanceof Grumble || дело instanceof Уступает;
   }

   private boolean наПерерыве(Род род, long сейчас) {
      Long было = (Long)this.фразаВ.get(род);
      return было != null && сейчас - было < 1200L;
   }

   public void безПерерыва() {
      this.фразаВ.clear();
   }

   public void подобрал(BoryaEntity who, Drops.Taken взято) {
      Род род = род(взято.what());
      if (род != null && взято.from() != null && !ждётТопор(who)) {
         long сейчас = who.getWorld().getTime();
         this.ждут.add(new Подарок(взято.what().copyWithCount(1), род, взято.from(), сейчас - (long)взято.возраст(), сейчас, false));
         McFriend.LOGGER.info("Боря: инструмент {} от тебя — поднял", взято.what().getItem());
      }
   }

   public void тик(BoryaEntity who) {
      this.реестры = who.getRegistryManager();
      if (this.сырые != null) {
         for(int i = 0; i < this.сырые.size(); ++i) {
            Optional var10000 = ItemStack.fromNbt(this.реестры, this.сырые.getCompound(i));
            List var10001 = this.послеЗагрузки;
            Objects.requireNonNull(var10001);
            var10000.ifPresent(var10001::add);
         }

         this.сырые = null;
      }

      if (!this.послеЗагрузки.isEmpty()) {
         PlayerEntity ты = who.getWorld().getClosestPlayer(who, (double)32.0F);

         for(ItemStack s : this.послеЗагрузки) {
            Toss.подНоги(who, s, ты != null ? ты.getPos() : who.getPos());
         }

         McFriend.LOGGER.info("Боря: инструменты — вышел из игры, не кинув {} шт., кинул сейчас", this.послеЗагрузки.size());
         this.послеЗагрузки.clear();
      }

      this.делоЗапомнить(who);
      if (who.age % 10 == 5) {
         this.некудаИскать(who);
      }

      if (!this.ждут.isEmpty() && !(who.tasks().current() instanceof Инструмент)) {
         long сейчас = who.getWorld().getTime();
         Подарок первый = (Подарок)this.ждут.get(0);
         if (молча(who)) {
            this.безРуки(who, Инструменты.Режим.МОЛЧА);
         } else if (this.всеНаПерерыве(сейчас)) {
            this.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
         } else if (!this.свободен(who) && !переждать(who)) {
            if (сейчас - первый.взял() >= 12L) {
               this.безРуки(who, наХоду(who) ? Инструменты.Режим.НА_ХОДУ : Инструменты.Режим.ЗАНЯТ);
            }

         } else {
            if (сейчас - первый.взял() > 60L) {
               this.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
            }

         }
      }
   }

   boolean ждётРуку(BoryaEntity who) {
      if (!this.ждут.isEmpty() && !молча(who) && !ждётТопор(who)) {
         long сейчас = who.getWorld().getTime();
         return сейчас - ((Подарок)this.ждут.get(0)).взял() <= 60L && !this.всеНаПерерыве(сейчас);
      } else {
         return false;
      }
   }

   private boolean всеНаПерерыве(long сейчас) {
      for(Подарок п : this.пачка()) {
         if (!this.наПерерыве(п.род(), сейчас)) {
            return false;
         }
      }

      return true;
   }

   private List<Подарок> пачка() {
      Подарок первый = (Подарок)this.ждут.get(0);
      List<Подарок> пачка = new ArrayList();

      for(Подарок п : this.ждут) {
         if (Math.abs(п.брошен() - первый.брошен()) <= 30L) {
            пачка.add(п);
         }
      }

      return пачка;
   }

   void безРуки(BoryaEntity who, Режим режим) {
      Выбор выбор = this.выбрать(who, режим);
      if (выбор == null) {
         this.ждут.clear();
      } else {
         this.принять(who, выбор, режим);
         this.кинуть(who, выбор);
         if (выбор.вид() != null) {
            who.ответить(выбор.вид(), выбор.от(), выбор.метки());
         }

      }
   }

   private void некудаИскать(BoryaEntity who) {
      if (!ждётТопор(who) && !молча(who)) {
         long сейчас = who.getWorld().getTime();
         double рука = Settings.get().pickupReach();

         for(ItemEntity e : who.getWorld().getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(рука, (double)0.5F, рука), (в) -> в.isAlive() && Drops.ОТЛЕЖАВШЕЕСЯ.test(в) && Drops.notFrom(who).test(в) && в.getOwner() instanceof PlayerEntity && род(в.getStack()) != null && !who.цветокМусор(в))) {
            ItemStack лежит;
            Род род;
            boolean var10000;
            label26: {
               лежит = e.getStack();
               род = род(лежит);
               Inventory var12 = who.bag();
               if (var12 instanceof SimpleInventory) {
                  SimpleInventory мешок = (SimpleInventory)var12;
                  if (!мешок.canInsert(лежит)) {
                     var10000 = false;
                     break label26;
                  }
               }

               var10000 = true;
            }

            boolean влезет = var10000;
            if (!влезет && !this.наПерерыве(род, сейчас)) {
               Entity var14 = e.getOwner();
               if (var14 instanceof PlayerEntity) {
                  PlayerEntity от = (PlayerEntity)var14;
                  ItemStack взял = лежит.copy();
                  who.sendPickup(e, взял.getCount());
                  e.discard();
                  this.некуда.add(взял);
                  this.ждут.add(new Подарок(взял, род, от, сейчас - (long)e.getItemAge(), сейчас, true));
                  McFriend.LOGGER.info("Боря: инструмент {} от тебя — класть некуда, мешок полон: подержу и верну", взял.getItem());
               }
            }
         }

      }
   }

   private static List<ItemStack> есть(BoryaEntity who, Род род) {
      List<ItemStack> все = new ArrayList();
      if (род(who.getMainHandStack()) == род) {
         все.add(who.getMainHandStack());
      }

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (род(s) == род) {
            все.add(s);
         }
      }

      return все;
   }

   private static int вес(ItemStack s) {
      return МешокБори.весИнструмента(s);
   }

   static boolean почти(ItemStack s) {
      return s.isDamageable() && s.getMaxDamage() > 0 && (double)(s.getMaxDamage() - s.getDamage()) < 0.1 * (double)s.getMaxDamage();
   }

   Выбор выбрать(BoryaEntity who, Режим режим) {
      if (this.ждут.isEmpty()) {
         return null;
      } else {
         long сейчас = who.getWorld().getTime();
         List<Подарок> пачка = this.пачка();
         Map<Род, List<ItemStack>> было = new EnumMap(Род.class);
         Map<Подарок, ItemStack> чьё = new IdentityHashMap();
         Set<ItemStack> поднято = Collections.newSetFromMap(new IdentityHashMap());

         for(Подарок п : пачка) {
            if (п.некуда()) {
               for(ItemStack s : this.некуда) {
                  if (s == п.что()) {
                     чьё.put(п, s);
                  }
               }
            } else {
               for(ItemStack s : (List)было.computeIfAbsent(п.род(), (р) -> есть(who, р))) {
                  if (!поднято.contains(s) && ItemStack.areItemsAndComponentsEqual(s, п.что())) {
                     поднято.add(s);
                     чьё.put(п, s);
                     break;
                  }
               }
            }
         }

         for(List<ItemStack> все : было.values()) {
            Objects.requireNonNull(поднято);
            все.removeIf(поднято::contains);
         }

         Map<Подарок, Итог> итоги = new IdentityHashMap();
         List<Возврат> обратно = new ArrayList();
         List<ItemStack> неПоСилам = new ArrayList();
         StringBuilder словами = new StringBuilder();

         for(Подарок п : пачка) {
            ItemStack s = (ItemStack)чьё.get(п);
            if (s != null) {
               Итог итог;
               if (п.род() == Инструменты.Род.УДОЧКА) {
                  итог = Инструменты.Итог.УДОЧКА;
               } else if (!МешокБори.поСилам(s)) {
                  итог = Инструменты.Итог.НЕ_ПО_СИЛАМ;
                  неПоСилам.add(s);
               } else if (п.некуда()) {
                  итог = Инструменты.Итог.НЕКУДА;
               } else {
                  List<ItemStack> свои = (List)было.get(п.род());
                  свои.sort(Comparator.comparingInt(Инструменты::вес).reversed());
                  int n = свои.size();
                  int в = вес(s);
                  if (n == 0) {
                     итог = Инструменты.Итог.СПАСИБО;
                  } else if (в > вес((ItemStack)свои.get(0))) {
                     итог = Инструменты.Итог.ЛУЧШЕ_В_ДЕЛЕ;
                  } else if (n == 1) {
                     итог = Инструменты.Итог.ЗАПАС;
                  } else if (в > вес((ItemStack)свои.get(1))) {
                     итог = Инструменты.Итог.ЛУЧШЕ_ЗАПАСНОГО;
                  } else {
                     итог = Инструменты.Итог.ТРЕТИЙ;
                  }

                  if (итог == Инструменты.Итог.ТРЕТИЙ) {
                     обратно.add(new Возврат(s, false));
                  } else {
                     if (n >= 2) {
                        int худший;
                        for(худший = n - 1; худший >= 0 && КиркаХозяйки.она((ItemStack)свои.get(худший)); --худший) {
                        }

                        if (худший >= 0) {
                           обратно.add(new Возврат((ItemStack)свои.remove(худший), false));
                        }
                     }

                     свои.add(s);
                  }
               }

               if (итог == Инструменты.Итог.УДОЧКА || итог == Инструменты.Итог.НЕ_ПО_СИЛАМ || итог == Инструменты.Итог.НЕКУДА) {
                  обратно.add(new Возврат(s, п.некуда()));
               }

               итоги.put(п, итог);
               словами.append(s.getItem()).append(' ').append(итог).append(this.наПерерыве(п.род(), сейчас) ? " (перерыв)" : "").append("; ");
            }
         }

         PlayerEntity от = ((Подарок)пачка.get(0)).от();
         if (режим == Инструменты.Режим.МОЛЧА) {
            обратно.removeIf((вx) -> !вx.некуда());
            неПоСилам.clear();
            return new Выбор((Identifier)null, Set.of(), ItemStack.EMPTY, false, false, обратно, пачка, Set.of(), от, неПоСилам, словами.toString());
         } else {
            List<Подарок> громкие = new ArrayList();

            for(Подарок п : пачка) {
               if (итоги.containsKey(п) && !this.наПерерыве(п.род(), сейчас)) {
                  громкие.add(п);
               }
            }

            if (громкие.isEmpty()) {
               return new Выбор((Identifier)null, Set.of(), ItemStack.EMPTY, false, false, обратно, пачка, Set.of(), от, неПоСилам, словами.toString());
            } else {
               Set<Род> роды = new LinkedHashSet();
               boolean оставил = false;

               for(Подарок п : громкие) {
                  роды.add(п.род());
                  оставил |= ((Итог)итоги.get(п)).оставил();
               }

               Подарок г = (Подарок)громкие.get(0);
               ItemStack его = (ItemStack)чьё.get(г);
               Итог итог = (Итог)итоги.get(г);
               if (громкие.size() >= 2 && оставил) {
                  return new Выбор(режим == Инструменты.Режим.ЗАНЯТ ? Lines.ПОДАРОК_ЗАНЯТ : Lines.ПОДАРОК_МНОГО, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
               } else if (режим == Инструменты.Режим.ЗАНЯТ && итог.оставил()) {
                  return new Выбор(Lines.ПОДАРОК_ЗАНЯТ, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
               } else if (итог.оставил() && почти(его)) {
                  return new Выбор(Lines.ПОДАРОК_ПОЧТИ, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
               } else {
                  boolean наВещь = итог.держи() && итог != Инструменты.Итог.ЛУЧШЕ_ЗАПАСНОГО;
                  return new Выбор(вид(г.род(), итог), метки(г.род(), итог, его), его, наВещь, итог.держи(), обратно, пачка, роды, от, неПоСилам, словами.toString());
               }
            }
         }
      }
   }

   private static Identifier вид(Род род, Итог итог) {
      Identifier var10000;
      switch (итог.ordinal()) {
         case 0 -> var10000 = Lines.подарок(род.имя, "thanks");
         case 1 -> var10000 = Lines.подарок(род.имя, "spare");
         case 2 -> var10000 = Lines.подарок(род.имя, "third");
         case 3 -> var10000 = Lines.подарок(род.имя, "better_spare");
         case 4 -> var10000 = Lines.подарок(род.имя, "better_main");
         case 5 -> var10000 = род == Инструменты.Род.ЛОПАТА ? Lines.ЛОПАТА_НЕ_УМЕЮ : Lines.подарок(род.имя, "too_good");
         case 6 -> var10000 = Lines.ПОДАРОК_УДОЧКА;
         case 7 -> var10000 = Lines.ПОДАРОК_НЕКУДА;
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   private static Set<String> метки(Род род, Итог итог, ItemStack что) {
      if (итог == Инструменты.Итог.НЕ_ПО_СИЛАМ) {
         Item var4 = что.getItem();
         if (var4 instanceof ToolItem) {
            ToolItem t = (ToolItem)var4;
            boolean он = род == Инструменты.Род.ТОПОР;
            String материал = t.getMaterial() == ToolMaterials.field_8922 ? (он ? "деревянный" : "деревянная") : (t.getMaterial() == ToolMaterials.field_8927 ? (он ? "каменный" : "каменная") : (t.getMaterial() == ToolMaterials.field_8923 ? (он ? "железный" : "железная") : (t.getMaterial() == ToolMaterials.field_8929 ? (он ? "золотой" : "золотая") : (t.getMaterial() == ToolMaterials.field_8930 ? (он ? "алмазный" : "алмазная") : (он ? "незеритовый" : "незеритовая")))));
            return род == Инструменты.Род.ЛОПАТА ? Set.of("лопата", материал) : Set.of(материал);
         }
      }

      return Set.of();
   }

   void принять(BoryaEntity who, Выбор выбор, Режим режим) {
      long сейчас = who.getWorld().getTime();
      this.ждут.removeAll(выбор.пачка());

      for(Род р : выбор.роды()) {
         this.фразаВ.put(р, сейчас);
      }

      if (выбор.вид() == null && режим != Инструменты.Режим.МОЛЧА) {
         who.eyes().выходка(9, 1.5F);
      }

      for(ItemStack s : выбор.неПоСилам()) {
         Род р = род(s);
         String ключ = р == Инструменты.Род.ЛОПАТА ? "mcfriend.gear.no_shovel" : (р == Инструменты.Род.МОТЫГА ? "mcfriend.gear.no_hoe" : (р == Инструменты.Род.КИРКА ? (!OpenSkills.шахта() ? "mcfriend.gear.no_pickaxe_branch" : (!Кирка.умеет() ? "mcfriend.gear.no_pickaxe_learn" : "mcfriend.gear.no_pickaxe")) : "mcfriend.gear.no_axe"));
         последняяПодсказка = ключ;
         выбор.от().sendMessage(Text.translatable(ключ).formatted(Formatting.field_1080), false);
      }

      McFriend.LOGGER.info("Боря: инструменты, {} — {}фраза {}, обратно {} шт.", new Object[]{режим, выбор.словами(), выбор.вид() == null ? "молча" : выбор.вид().getPath(), выбор.обратно().size()});
   }

   void кинуть(BoryaEntity who, Выбор выбор) {
      for(Возврат в : выбор.обратно()) {
         this.кинуть(who, в, выбор.от());
      }

   }

   private void кинуть(BoryaEntity who, Возврат в, PlayerEntity от) {
      ItemStack s = в.что();
      Vec3d куда = от != null ? от.getPos() : who.getPos();
      if (в.некуда()) {
         if (this.некуда.removeIf((x) -> x == s)) {
            Toss.подНоги(who, s, куда);
         }

      } else {
         ItemStack взял = this.вынуть(who, s, true);
         if (взял.isEmpty()) {
            взял = this.вынуть(who, s, false);
         }

         if (!взял.isEmpty()) {
            Toss.подНоги(who, взял, куда);
         }

      }
   }

   private ItemStack вынуть(BoryaEntity who, ItemStack s, boolean та) {
      ItemStack вРуке;
      label36: {
         вРуке = who.getMainHandStack();
         if (та) {
            if (вРуке == s) {
               break label36;
            }
         } else if (ItemStack.areItemsAndComponentsEqual(вРуке, s)) {
            break label36;
         }

         int i = 0;

         ItemStack там;
         while(true) {
            if (i >= who.bag().size()) {
               return ItemStack.EMPTY;
            }

            там = who.bag().getStack(i);
            if (!там.isEmpty()) {
               if (та) {
                  if (там == s) {
                     break;
                  }
               } else if (ItemStack.areItemsAndComponentsEqual(там, s)) {
                  break;
               }
            }

            ++i;
         }

         who.bag().setStack(i, ItemStack.EMPTY);
         return там;
      }

      who.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
      return вРуке;
   }

   public void сохранить(NbtCompound тег) {
      NbtCompound и = new NbtCompound();
      NbtCompound когда = new NbtCompound();

      for(Map.Entry<Род, Long> одно : this.фразаВ.entrySet()) {
         когда.putLong(((Род)одно.getKey()).имя, (Long)одно.getValue());
      }

      и.put("Фраза", когда);
      NbtList вещи = this.сырые != null ? this.сырые.method_10612() : new NbtList();
      if (this.реестры != null) {
         for(ItemStack s : this.некуда) {
            if (!s.isEmpty()) {
               вещи.add(s.encode(this.реестры));
            }
         }

         for(ItemStack s : this.послеЗагрузки) {
            if (!s.isEmpty()) {
               вещи.add(s.encode(this.реестры));
            }
         }
      }

      if (!вещи.isEmpty()) {
         и.put("Некуда", вещи);
      }

      тег.put("Инструменты", и);
   }

   public void прочитать(NbtCompound тег) {
      NbtCompound и = тег.getCompound("Инструменты");
      NbtCompound когда = и.getCompound("Фраза");
      this.фразаВ.clear();

      for(Род р : Инструменты.Род.values()) {
         if (когда.contains(р.имя)) {
            this.фразаВ.put(р, когда.getLong(р.имя));
         }
      }

      this.ждут.clear();
      this.некуда.clear();
      this.послеЗагрузки.clear();
      this.сырые = и.contains("Некуда") ? и.getList("Некуда", 10).method_10612() : null;
   }

   public static enum Род {
      КИРКА("pickaxe"),
      ТОПОР("axe"),
      ЛОПАТА("shovel"),
      МОТЫГА("hoe"),
      УДОЧКА("rod");

      final String имя;

      private Род(String имя) {
         this.имя = имя;
      }

      // $FF: synthetic method
      private static Род[] $values() {
         return new Род[]{КИРКА, ТОПОР, ЛОПАТА, МОТЫГА, УДОЧКА};
      }
   }

   static enum Итог {
      СПАСИБО,
      ЗАПАС,
      ТРЕТИЙ,
      ЛУЧШЕ_ЗАПАСНОГО,
      ЛУЧШЕ_В_ДЕЛЕ,
      НЕ_ПО_СИЛАМ,
      УДОЧКА,
      НЕКУДА;

      boolean оставил() {
         return this == СПАСИБО || this == ЗАПАС || this == ЛУЧШЕ_ЗАПАСНОГО || this == ЛУЧШЕ_В_ДЕЛЕ;
      }

      boolean держи() {
         return this == ТРЕТИЙ || this == ЛУЧШЕ_ЗАПАСНОГО || this == НЕ_ПО_СИЛАМ || this == УДОЧКА || this == НЕКУДА;
      }

      // $FF: synthetic method
      private static Итог[] $values() {
         return new Итог[]{СПАСИБО, ЗАПАС, ТРЕТИЙ, ЛУЧШЕ_ЗАПАСНОГО, ЛУЧШЕ_В_ДЕЛЕ, НЕ_ПО_СИЛАМ, УДОЧКА, НЕКУДА};
      }
   }

   static enum Режим {
      РУКА,
      ЗАНЯТ,
      НА_ХОДУ,
      БЕЗ_РУКИ,
      МОЛЧА;

      // $FF: synthetic method
      private static Режим[] $values() {
         return new Режим[]{РУКА, ЗАНЯТ, НА_ХОДУ, БЕЗ_РУКИ, МОЛЧА};
      }
   }

   static record Подарок(ItemStack что, Род род, PlayerEntity от, long брошен, long взял, boolean некуда) {
   }

   static record Возврат(ItemStack что, boolean некуда) {
   }

   static record Выбор(Identifier вид, Set<String> метки, ItemStack вРуке, boolean смотретьНаВещь, boolean держи, List<Возврат> обратно, List<Подарок> пачка, Set<Род> роды, PlayerEntity от, List<ItemStack> неПоСилам, String словами) {
   }
}
