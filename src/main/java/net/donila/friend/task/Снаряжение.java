package net.donila.friend.task;

import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot.Type;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.item.Чары;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class Снаряжение {
   public static int умеетНаСтенде;
   static final int ЖДЁТ = 600;
   static final double ПРОСИТ_БЛИЖЕ = (double)8.0F;
   static final int УБРАТЬ_ПОСЛЕ = 40;
   private BoryaEntity.Подобрал виделПодарок;
   private long дракаВ = -4611686018427387904L;
   private long лукВзялВ = -4611686018427387904L;
   private long щитВзялВ = -4611686018427387904L;
   private int просилМеч;
   private int просилБроню;
   private long ждётС = -1L;
   private boolean ждётБроню;
   public static boolean размахНаСтенде;
   public static boolean прыжокНаСтенде;
   public static boolean лукНаСтенде;
   public static boolean щитНаСтенде;
   public static boolean скелетыНаСтенде;
   public static boolean криперНаСтенде;
   private ItemStack мечДраки;
   private final Инструменты инструменты;
   private Получено получено;
   private Обратно обратно;

   public Снаряжение() {
      this.мечДраки = ItemStack.EMPTY;
      this.инструменты = new Инструменты();
   }

   boolean лукТолькоВзял(BoryaEntity who) {
      return who.getWorld().getTime() == this.лукВзялВ;
   }

   public boolean щитТолькоВзял(BoryaEntity who) {
      return who.getWorld().getTime() == this.щитВзялВ;
   }

   private boolean можно() {
      return умеетНаСтенде > 0 || OpenSkills.бой();
   }

   public static int ступеньМеча(ItemStack чем) {
      if (!чем.isEmpty() && чем.getItem() instanceof SwordItem) {
         Item var2 = чем.getItem();
         if (var2 instanceof ToolItem) {
            ToolItem t = (ToolItem)var2;
            if (t.getMaterial() == ToolMaterials.field_8922) {
               return 1;
            }

            if (t.getMaterial() == ToolMaterials.field_8927) {
               return 2;
            }

            if (t.getMaterial() != ToolMaterials.field_8923 && t.getMaterial() != ToolMaterials.field_8929) {
               return t.getMaterial() == ToolMaterials.field_8930 ? 4 : 5;
            }

            return 3;
         }
      }

      return 0;
   }

   public static int ступеньБрони(ItemStack чем) {
      if (!чем.isEmpty()) {
         Item var2 = чем.getItem();
         if (var2 instanceof ArmorItem) {
            ArmorItem броня = (ArmorItem)var2;
            RegistryEntry<ArmorMaterial> материал = броня.getMaterial();
            if (!материал.equals(ArmorMaterials.field_7897) && !материал.equals(ArmorMaterials.CHAIN) && !материал.equals(ArmorMaterials.field_7890)) {
               if (!материал.equals(ArmorMaterials.field_7892) && !материал.equals(ArmorMaterials.field_7895)) {
                  return материал.equals(ArmorMaterials.field_7889) ? 3 : 4;
               }

               return 2;
            }

            return 1;
         }
      }

      return 0;
   }

   private static boolean умеетМеч(int ступень) {
      return ступень > 0 && (умеетНаСтенде >= ступень || OpenSkills.открыт("fight", "м" + ступень));
   }

   static boolean умеетМечом(ItemStack меч) {
      return умеетМеч(ступеньМеча(меч));
   }

   static boolean умеетРазмах(BoryaEntity who) {
      return (размахНаСтенде || OpenSkills.открыт("fight", "размах")) && !лучшийМеч(who).isEmpty();
   }

   static boolean умеетПрыжок(BoryaEntity who) {
      return прыжокНаСтенде || OpenSkills.открыт("fight", "прыжок");
   }

   private static boolean навыкЛука() {
      return лукНаСтенде || OpenSkills.открыт("fight", "лук");
   }

   static boolean умеетЛук(BoryaEntity who) {
      return навыкЛука() && !найти(who, Items.field_8102, true).isEmpty() && !найти(who, Items.field_8107, false).isEmpty();
   }

   private static boolean навыкЩита() {
      return щитНаСтенде || OpenSkills.открыт("fight", "щит");
   }

   static boolean умеетЩит() {
      return навыкЩита();
   }

   static boolean навыкКрипера() {
      return криперНаСтенде || OpenSkills.открыт("fight", "крипер");
   }

   static boolean навыкСкелетов() {
      return скелетыНаСтенде || OpenSkills.открыт("fight", "скелеты");
   }

   static boolean умеетЩит(BoryaEntity who) {
      return навыкЩита() && (who.getOffHandStack().isOf(Items.field_8255) || !найти(who, Items.field_8255, false).isEmpty()) && who.щитМожно();
   }

   boolean достатьЩит(BoryaEntity who) {
      this.дракаВ = who.getWorld().getTime();
      if (who.getOffHandStack().isOf(Items.field_8255)) {
         return true;
      } else {
         ItemStack щит = найти(who, Items.field_8255, false);
         Inventory мешок = who.bag();

         for(int i = 0; i < мешок.size() && !щит.isEmpty(); ++i) {
            if (мешок.getStack(i) == щит) {
               мешок.setStack(i, who.getOffHandStack());
               who.setStackInHand(Hand.field_5810, щит);
               this.щитВзялВ = who.getWorld().getTime();
               return true;
            }
         }

         return false;
      }
   }

   private static ItemStack найти(BoryaEntity who, Item что, boolean рука) {
      if (рука && who.getMainHandStack().isOf(что)) {
         return who.getMainHandStack();
      } else {
         for(int i = 0; i < who.bag().size(); ++i) {
            if (who.bag().getStack(i).isOf(что)) {
               return who.bag().getStack(i);
            }
         }

         return ItemStack.EMPTY;
      }
   }

   static boolean естьСтрелы(BoryaEntity who) {
      return !найти(who, Items.field_8107, false).isEmpty();
   }

   static void минусСтрела(BoryaEntity who, ItemStack лук) {
      if (!бесконечный(лук)) {
         найти(who, Items.field_8107, false).decrement(1);
      }

   }

   static boolean бесконечный(ItemStack лук) {
      return Чары.уровень(лук, Enchantments.field_9125) > 0;
   }

   static ItemStack лучшийЛук(BoryaEntity who) {
      ItemStack лучший = who.getMainHandStack().isOf(Items.field_8102) ? who.getMainHandStack() : ItemStack.EMPTY;

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (s.isOf(Items.field_8102) && (лучший.isEmpty() || Чары.уровень(s, Enchantments.field_9103) > Чары.уровень(лучший, Enchantments.field_9103))) {
            лучший = s;
         }
      }

      return лучший;
   }

   void достатьЛук(BoryaEntity who) {
      this.дракаВ = who.getWorld().getTime();
      ItemStack лук = лучшийЛук(who);
      if (!лук.isEmpty() && лук != who.getMainHandStack()) {
         Inventory мешок = who.bag();

         for(int i = 0; i < мешок.size(); ++i) {
            if (мешок.getStack(i) == лук) {
               мешок.setStack(i, who.getMainHandStack());
               who.setStackInHand(Hand.field_5808, лук);
               this.лукВзялВ = who.getWorld().getTime();
               return;
            }
         }

      }
   }

   void убратьЛук(BoryaEntity who, Entity цель) {
      ItemStack вРуке = who.getMainHandStack();
      if (вРуке.isOf(Items.field_8102)) {
         this.вернутьМеч(who, цель);
         if (who.getMainHandStack() == вРуке) {
            Inventory мешок = who.bag();

            for(int i = 0; i < мешок.size(); ++i) {
               if (мешок.getStack(i).isEmpty()) {
                  мешок.setStack(i, вРуке);
                  who.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
                  return;
               }
            }

         }
      }
   }

   private static boolean умеетБроню(int ступень) {
      return ступень > 0 && (умеетНаСтенде >= ступень || OpenSkills.открыт("fight", "б" + ступень));
   }

   static boolean умеетЖелезнуюБроню() {
      return умеетБроню(2);
   }

   public void ужеПросил() {
      this.просилМеч = умеетМечДо();
      this.просилБроню = умеетБронюДо();
   }

   private static int умеетМечДо() {
      for(int с = 5; с >= 1; --с) {
         if (умеетМеч(с)) {
            return с;
         }
      }

      return 0;
   }

   private static int умеетБронюДо() {
      for(int с = 4; с >= 1; --с) {
         if (умеетБроню(с)) {
            return с;
         }
      }

      return 0;
   }

   static float уронБезЧар(ItemStack меч) {
      Item var2 = меч.getItem();
      float var10000;
      if (var2 instanceof ToolItem t) {
         var10000 = t.getMaterial().getAttackDamage() + 4.0F;
      } else {
         var10000 = 2.0F;
      }

      return var10000;
   }

   public static float урон(ItemStack меч, Entity цель) {
      float урон = уронБезЧар(меч);
      int острота = Чары.уровень(меч, Enchantments.field_9118);
      if (острота > 0) {
         урон += 0.5F * (float)острота + 0.5F;
      }

      if (цель != null && цель.getType().isIn(EntityTypeTags.field_49931)) {
         урон += 2.5F * (float)Чары.уровень(меч, Enchantments.field_9123);
      }

      if (цель != null && цель.getType().isIn(EntityTypeTags.field_48285)) {
         урон += 2.5F * (float)Чары.уровень(меч, Enchantments.field_9112);
      }

      return урон;
   }

   public static float силаМеча(ItemStack меч) {
      return урон(меч, (Entity)null);
   }

   static double очкиМеча(ItemStack меч, Entity цель) {
      return ступеньМеча(меч) > 0 ? (double)3.0F * (double)(урон(меч, цель) - 3.0F) : (double)0.0F;
   }

   static ItemStack лучшийМеч(BoryaEntity who, Entity цель) {
      ItemStack вРуке = who.getMainHandStack();
      ItemStack лучший = умеетМеч(ступеньМеча(вРуке)) ? вРуке : ItemStack.EMPTY;
      float сила = лучший.isEmpty() ? 0.0F : урон(лучший, цель);

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (умеетМеч(ступеньМеча(s))) {
            float с = урон(s, цель);
            if (лучший.isEmpty() || с > сила) {
               лучший = s;
               сила = с;
            }
         }
      }

      return лучший;
   }

   static ItemStack лучшийМеч(BoryaEntity who) {
      return лучшийМеч(who, (Entity)null);
   }

   static boolean незеритВесь(BoryaEntity who) {
      if (!естьМеч(who, 5)) {
         return false;
      } else {
         for(EquipmentSlot место : EquipmentSlot.values()) {
            if (место.getType() == Type.field_6178 && ступеньБрони(who.getEquippedStack(место)) < 4) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean естьМеч(BoryaEntity who, int ступень) {
      if (!умеетМеч(ступень)) {
         return false;
      } else if (ступеньМеча(who.getMainHandStack()) == ступень) {
         return true;
      } else {
         for(int i = 0; i < who.bag().size(); ++i) {
            if (ступеньМеча(who.bag().getStack(i)) == ступень) {
               return true;
            }
         }

         return false;
      }
   }

   static double очкиБрони(ItemStack часть) {
      Item var2 = часть.getItem();
      if (var2 instanceof ArmorItem броня) {
         return (double)броня.getProtection() / (double)2.0F + (double)броня.getToughness() / (double)2.0F + (double)0.5F * (double)Чары.уровень(часть, Enchantments.field_9111);
      } else {
         return (double)0.0F;
      }
   }

   static double бонус(BoryaEntity who, boolean стрелки, Entity цель) {
      double бонус = очкиМеча(who.снаряжение().мечДляДраки(who, цель), цель);
      if (умеетЛук(who)) {
         бонус += стрелки ? (double)1.0F : (double)3.0F;
      }

      if (умеетЩит(who)) {
         бонус += стрелки ? (double)8.0F : (double)6.0F;
      }

      for(EquipmentSlot место : EquipmentSlot.values()) {
         if (место.getType() == Type.field_6178) {
            бонус += очкиБрони(who.getEquippedStack(место));
         }
      }

      return бонус;
   }

   void достатьМеч(BoryaEntity who, Entity цель) {
      this.дракаВ = who.getWorld().getTime();
      this.мечДраки = лучшийМеч(who, цель);
      this.вРуку(who, this.мечДраки);
   }

   void вернутьМеч(BoryaEntity who, Entity цель) {
      if (!есть(who, this.мечДраки)) {
         this.достатьМеч(who, цель);
      } else {
         this.дракаВ = who.getWorld().getTime();
         this.вРуку(who, this.мечДраки);
      }
   }

   ItemStack мечДляДраки(BoryaEntity who, Entity цель) {
      return who.tasks().current() instanceof Fight && есть(who, this.мечДраки) ? this.мечДраки : лучшийМеч(who, цель);
   }

   private static boolean есть(BoryaEntity who, ItemStack вещь) {
      if (вещь.isEmpty()) {
         return false;
      } else if (who.getMainHandStack() == вещь) {
         return true;
      } else {
         for(int i = 0; i < who.bag().size(); ++i) {
            if (who.bag().getStack(i) == вещь) {
               return true;
            }
         }

         return false;
      }
   }

   private void вРуку(BoryaEntity who, ItemStack вещь) {
      if (!вещь.isEmpty() && вещь != who.getMainHandStack()) {
         Inventory мешок = who.bag();

         for(int i = 0; i < мешок.size(); ++i) {
            if (мешок.getStack(i) == вещь) {
               мешок.setStack(i, who.getMainHandStack());
               who.setStackInHand(Hand.field_5808, вещь);
               return;
            }
         }

      }
   }

   void дерётся(BoryaEntity who) {
      this.дракаВ = who.getWorld().getTime();
   }

   public boolean ждёт() {
      return this.ждётС >= 0L;
   }

   public boolean ждётБроню() {
      return this.ждётБроню;
   }

   public void покаТак(BoryaEntity who, PlayerEntity ты) {
      this.ждётС = -1L;
      who.ответить(Lines.БОЙ_КУЛАКАМИ, ты, Set.of(this.ждётБроню ? "броня" : "меч"));
   }

   public Инструменты инструменты() {
      return this.инструменты;
   }

   public void тик(BoryaEntity who) {
      this.инструменты.тик(who);
      if (this.можно()) {
         long сейчас = who.getWorld().getTime();
         ItemStack вРуке = who.getMainHandStack();
         if ((ступеньМеча(вРуке) > 0 || вРуке.isOf(Items.field_8102)) && сейчас - this.дракаВ > 40L && !(who.tasks().current() instanceof Fight)) {
            this.мечДраки = ItemStack.EMPTY;
            Inventory мешок = who.bag();

            for(int i = 0; i < мешок.size(); ++i) {
               if (мешок.getStack(i).isEmpty()) {
                  мешок.setStack(i, вРуке);
                  who.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
                  break;
               }
            }
         }

         ItemStack вЛевой = who.getOffHandStack();
         if (вЛевой.isOf(Items.field_8255) && сейчас - this.дракаВ > 40L && !(who.tasks().current() instanceof Fight) && !(who.tasks().current() instanceof Вернуть) && !who.щитПоднят()) {
            Inventory мешок = who.bag();

            for(int i = 0; i < мешок.size(); ++i) {
               if (мешок.getStack(i).isEmpty()) {
                  мешок.setStack(i, вЛевой);
                  who.setStackInHand(Hand.field_5810, ItemStack.EMPTY);
                  break;
               }
            }
         }

         BoryaEntity.Подобрал п = who.подобрал();
         if (п != null && п != this.виделПодарок) {
            this.виделПодарок = п;
            if (п.от() != null) {
               this.подарок(who, п.что(), п.от());
            }
         }

         this.просить(who, сейчас);
      }
   }

   Получено получено() {
      return this.получено;
   }

   void забытьПолученное() {
      this.получено = null;
   }

   public boolean показать(BoryaEntity who, ItemStack что, PlayerEntity от, Identifier вид, Set<String> метки) {
      if (!Получил.можно(who)) {
         return false;
      } else {
         this.получено = new Получено(что, от, вид, метки, who.getWorld().getTime());
         return true;
      }
   }

   static Identifier неУмею(ItemStack что) {
      return что.isIn(ItemTags.field_42615) ? Lines.ЛОПАТА_НЕ_УМЕЮ : (что.isIn(ItemTags.field_42612) ? Lines.ДРОВА_НЕ_УМЕЮ : Lines.БОЙ_НЕ_УМЕЮ);
   }

   public void подарок(BoryaEntity who, ItemStack что, PlayerEntity от) {
      if (!МешокБори.лопатаНеПоСилам(что)) {
         if (!что.isOf(Items.field_8102) && !что.isOf(Items.field_8107) && !что.isOf(Items.field_8255)) {
            int меч = ступеньМеча(что);
            int броня = ступеньБрони(что);
            if (меч == 0 && броня == 0) {
               if (this.ждётС >= 0L) {
                  this.ждётС = who.getWorld().getTime();
                  if (Цветы.вид(что) == null && !МешокБори.блок(что) && Инструменты.род(что) == null) {
                     who.ответить(Lines.БОЙ_ДРУГОЕ, от, Set.of(this.ждётБроню ? "броня" : "меч"));
                  }
               }

            } else {
               Set<String> метки = new HashSet();
               метки.add(меч > 0 ? "меч" : "броня");
               метки.add(меч > 0 ? видМеча(что) : видБрони(что));
               if (умеетМеч(4)) {
                  метки.add("умеет алмазный");
               }

               boolean умеет = меч > 0 ? умеетМеч(меч) : умеетБроню(броня);
               if (!умеет) {
                  this.отдатьОбратно(who, что, от, метки);
                  от.sendMessage(Text.translatable(меч > 0 ? "mcfriend.gear.no_sword" : "mcfriend.gear.no_armor").formatted(Formatting.field_1080), false);
                  McFriend.LOGGER.info("Боря: снаряжение — {}, таким не умею, вернул", что.getItem());
               } else {
                  boolean просил = this.ждётС >= 0L && !this.ждётБроню;
                  this.ждётС = -1L;
                  if (броня > 0) {
                     надеть(who);
                  }

                  if (!просил || меч == 0 || !this.показать(who, что, от, Lines.БОЙ_ВЗЯЛ, метки)) {
                     who.ответить(Lines.БОЙ_ВЗЯЛ, от, метки);
                  }

                  McFriend.LOGGER.info("Боря: снаряжение — ты дал {}", что.getItem());
               }
            }
         } else {
            this.подарокЛук(who, что, от);
         }
      }
   }

   private void подарокЛук(BoryaEntity who, ItemStack что, PlayerEntity от) {
      boolean щит = что.isOf(Items.field_8255);
      boolean стрелы = что.isOf(Items.field_8107);
      boolean умеет = щит ? навыкЩита() : навыкЛука();
      Set<String> метки = Set.of(щит ? "щит" : (стрелы ? "стрелы" : "лук"));
      if (!стрелы && !умеет) {
         this.отдатьОбратно(who, что, от, метки);
         от.sendMessage(Text.translatable(щит ? "mcfriend.gear.no_shield" : "mcfriend.gear.no_bow").formatted(Formatting.field_1080), false);
         McFriend.LOGGER.info("Боря: снаряжение — {}, таким не умею, вернул", что.getItem());
      } else {
         if (умеет && (!стрелы || !найти(who, Items.field_8102, true).isEmpty())) {
            who.ответить(Lines.БОЙ_ВЗЯЛ, от, метки);
         }

         McFriend.LOGGER.info("Боря: снаряжение — ты дал {}", что.getItem());
      }
   }

   private static String видМеча(ItemStack чем) {
      Item var2 = чем.getItem();
      if (var2 instanceof ToolItem t) {
         return t.getMaterial() == ToolMaterials.field_8922 ? "деревянный" : (t.getMaterial() == ToolMaterials.field_8927 ? "каменный" : (t.getMaterial() == ToolMaterials.field_8923 ? "железный" : (t.getMaterial() == ToolMaterials.field_8929 ? "золотой" : (t.getMaterial() == ToolMaterials.field_8930 ? "алмазный" : "незеритовый"))));
      } else {
         return "";
      }
   }

   private static String видБрони(ItemStack чем) {
      Item var2 = чем.getItem();
      if (var2 instanceof ArmorItem броня) {
         RegistryEntry<ArmorMaterial> материал = броня.getMaterial();
         return материал.equals(ArmorMaterials.field_7897) ? "кожаная" : (материал.equals(ArmorMaterials.CHAIN) ? "кольчужная" : (материал.equals(ArmorMaterials.field_7892) ? "железная" : (материал.equals(ArmorMaterials.field_7895) ? "золотая" : (материал.equals(ArmorMaterials.field_7889) ? "алмазная" : (материал.equals(ArmorMaterials.field_21977) ? "незеритовая" : "")))));
      } else {
         return "";
      }
   }

   Обратно обратно() {
      return this.обратно;
   }

   private void отдатьОбратно(BoryaEntity who, ItemStack что, PlayerEntity от, Set<String> метки) {
      if (this.обратно != null) {
         this.вернутьСейчас(who);
      }

      if (Вернуть.можно(who)) {
         this.обратно = new Обратно(что.copy(), от, метки, who.getWorld().getTime());
      } else {
         this.вернуть(who, что, от);
         who.ответить(неУмею(что), от, метки);
      }
   }

   boolean подержатьИВернуть(BoryaEntity who, ItemStack что, PlayerEntity от) {
      if (!Вернуть.можно(who)) {
         return false;
      } else {
         if (this.обратно != null) {
            this.вернутьСейчас(who);
         }

         this.обратно = new Обратно(что.copy(), от, Set.of(), who.getWorld().getTime());
         return true;
      }
   }

   void вернутьСейчас(BoryaEntity who) {
      if (this.обратно != null) {
         this.вернуть(who, this.обратно.что(), this.обратно.от());
         this.обратно = null;
      }

   }

   void вернутьПоСтарому(BoryaEntity who) {
      Обратно о = this.обратно;
      if (о != null) {
         this.вернутьСейчас(who);
         who.ответить(неУмею(о.что()), о.от(), о.метки());
      }

   }

   private void вернуть(BoryaEntity who, ItemStack что, PlayerEntity от) {
      Inventory мешок = who.bag();

      for(int i = 0; i < мешок.size(); ++i) {
         ItemStack s = мешок.getStack(i);
         if (ItemStack.areItemsEqual(s, что)) {
            мешок.setStack(i, ItemStack.EMPTY);
            Toss.подНоги(who, s, от.getPos());
            return;
         }
      }

      ItemStack вРуке = who.getMainHandStack();
      if (ItemStack.areItemsEqual(вРуке, что)) {
         who.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
         Toss.подНоги(who, вРуке, от.getPos());
      }

   }

   public static void надеть(BoryaEntity who) {
      Inventory мешок = who.bag();

      for(int i = 0; i < мешок.size(); ++i) {
         ItemStack s = мешок.getStack(i);
         int с = ступеньБрони(s);
         if (с != 0 && умеетБроню(с)) {
            Item var6 = s.getItem();
            if (var6 instanceof ArmorItem) {
               ArmorItem броня = (ArmorItem)var6;
               EquipmentSlot место = броня.getSlotType();
               ItemStack надето = who.getEquippedStack(место);
               if (очкиБрони(s) > очкиБрони(надето)) {
                  мешок.setStack(i, надето);
                  who.equipStack(место, s);
                  who.setEquipmentDropChance(место, 2.0F);
               }
            }
         }
      }

   }

   private void просить(BoryaEntity who, long сейчас) {
      if (this.ждётС >= 0L) {
         if (сейчас - this.ждётС >= 600L) {
            this.ждётС = -1L;
            PlayerEntity ты = who.getWorld().getClosestPlayer(who, (double)-1.0F);
            if (!this.ждётБроню && ты != null && who.canSee(ты)) {
               Remark.сказать(who, Lines.БОЙ_КУЛАКАМИ, (Object)null, Set.of("меч"));
            }
         }

      } else if (who.age % 40 == 0 && (who.tasks().current() instanceof NothingToDo || who.tasks().current() instanceof Follow)) {
         PlayerEntity ты = who.getWorld().getClosestPlayer(who, (double)8.0F);
         if (ты instanceof ServerPlayerEntity && !ты.isSpectator() && who.canSee(ты)) {
            int меч = умеетМечДо();
            if (меч > this.просилМеч && лучшийМеч(who).isEmpty() && !ДеревянныеВещи.добыча()) {
               this.просилМеч = меч;
               this.ждётС = сейчас;
               this.ждётБроню = false;
               who.ответить(Lines.БОЙ_ДАЙ, ты, Set.of("меч"));
            } else {
               int броня = умеетБронюДо();
               if (броня >= 2 && броня > this.просилБроню && !естьБроня(who) && !ЖелезныеВещи.делает()) {
                  this.просилБроню = броня;
                  this.ждётС = сейчас;
                  this.ждётБроню = true;
                  who.ответить(Lines.БОЙ_ДАЙ, ты, Set.of("броня"));
               }

            }
         }
      }
   }

   private static boolean естьБроня(BoryaEntity who) {
      for(EquipmentSlot место : EquipmentSlot.values()) {
         if (место.getType() == Type.field_6178 && !who.getEquippedStack(место).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public void сохранить(NbtCompound тег) {
      тег.putInt("ПросилМеч", this.просилМеч);
      тег.putInt("ПросилБроню", this.просилБроню);
      this.инструменты.сохранить(тег);
   }

   public void прочитать(NbtCompound тег) {
      this.просилМеч = тег.getInt("ПросилМеч");
      this.просилБроню = тег.getInt("ПросилБроню");
      this.инструменты.прочитать(тег);
   }

   static record Получено(ItemStack что, PlayerEntity от, Identifier вид, Set<String> метки, long когда) {
   }

   static record Обратно(ItemStack что, PlayerEntity от, Set<String> метки, long когда) {
   }
}
