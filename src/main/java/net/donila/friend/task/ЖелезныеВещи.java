package net.donila.friend.task;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;

public final class ЖелезныеВещи {
   public static final int БИТ_ДОСПЕХОВ = 15;
   private static final Object[] ПОРЯДОК;
   public static final int ТИКОВ_НА_ШТУКУ = 200;

   private ЖелезныеВещи() {
   }

   public static boolean слиток(ItemStack s) {
      return s.isOf(Items.field_8620);
   }

   public static boolean сырьё(ItemStack s) {
      return s.isOf(Items.field_33400) || s.isIn(ItemTags.field_28994);
   }

   public static boolean железо(ItemStack s) {
      return слиток(s) || сырьё(s);
   }

   public static boolean уголь(ItemStack s) {
      return s.isOf(Items.field_8713) || s.isOf(Items.field_8665);
   }

   public static int слитковУНего(BoryaEntity who) {
      return Box.count(who.bag(), ЖелезныеВещи::слиток);
   }

   public static int сырьяУНего(BoryaEntity who) {
      return Box.count(who.bag(), ЖелезныеВещи::сырьё);
   }

   public static int угляУНего(BoryaEntity who) {
      return Box.count(who.bag(), ЖелезныеВещи::уголь);
   }

   public static int вСундуках(BoryaEntity who, ServerWorld мир) {
      int всего = 0;

      for(BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
         Inventory ящик = Box.at(мир, p);
         if (ящик != null) {
            всего += Box.count(ящик, ЖелезныеВещи::железо);
         }
      }

      return всего;
   }

   public static boolean своё(BoryaEntity who, ItemStack s) {
      if (s.isOf(Items.FURNACE)) {
         return true;
      } else {
         return (железо(s) || уголь(s)) && (who.запасЖелеза().нужноЖелезное() || who.запасЖелеза().плавит() != null);
      }
   }

   public static boolean делает() {
      return ДеревянныеВещи.добыча() && ДеревянныеВещи.железоКакВИгре();
   }

   public static boolean нужнаЖелезная(BoryaEntity who, ДеревянныеВещи.Вещь в) {
      if (!ДеревянныеВещи.умеет(в, ДеревянныеВещи.Ступень.ЖЕЛЕЗО)) {
         return false;
      } else {
         List<ItemStack> мои = ДеревянныеВещи.мои(who, в);
         return мои.isEmpty() || ДеревянныеВещи.хуже(в, мои, ДеревянныеВещи.Ступень.ЖЕЛЕЗО) || мои.stream().allMatch(ДеревянныеВещи::почтиСломана);
      }
   }

   public static boolean нужен(BoryaEntity who, Доспех д) {
      if (!ДеревянныеВещи.железоКакВИгре()) {
         return false;
      } else {
         Inventory мешок = who.bag();
         if (д == ЖелезныеВещи.Доспех.ЩИТ) {
            if (Снаряжение.умеетЩит() && !(who.getOffHandStack().getItem() instanceof ShieldItem)) {
               return !Box.has(мешок, (sx) -> sx.getItem() instanceof ShieldItem);
            } else {
               return false;
            }
         } else if (Снаряжение.умеетЖелезнуюБроню() && Снаряжение.ступеньБрони(who.getEquippedStack(д.место)) < 2) {
            for(int i = 0; i < мешок.size(); ++i) {
               ItemStack s = мешок.getStack(i);
               Item var6 = s.getItem();
               if (var6 instanceof ArmorItem) {
                  ArmorItem броня = (ArmorItem)var6;
                  if (броня.getSlotType() == д.место && Снаряжение.ступеньБрони(s) >= 2) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   static Расклад посчитать(BoryaEntity who, ServerWorld мир) {
      Расклад р = new Расклад();
      if (!ДеревянныеВещи.железоКакВИгре()) {
         return р;
      } else {
         р.слитков = слитковУНего(who);
         р.сырья = сырьяУНего(who);
         р.вПечке = who.запасЖелеза().моёВПечке();
         р.вСундуках = who.дом().дом() == null ? 0 : вСундуках(who, мир);
         int есть = р.всего();
         int слитков = р.слитков;
         boolean хватает = true;

         for(Object о : ПОРЯДОК) {
            int надо;
            if (о instanceof ДеревянныеВещи.Вещь) {
               ДеревянныеВещи.Вещь в = (ДеревянныеВещи.Вещь)о;
               if (!нужнаЖелезная(who, в)) {
                  continue;
               }

               надо = в.досок;
               р.нужныВсе.add(в);
            } else {
               Доспех д = (Доспех)о;
               if (!нужен(who, д)) {
                  continue;
               }

               надо = д.железа;
               р.доспехиВсе.add(д);
            }

            р.нужно += надо;
            if (хватает && есть >= надо) {
               есть -= надо;
               р.наЦель += надо;
               boolean сейчас = слитков >= надо;
               if (!сейчас && р.первойЖдёт == 0) {
                  р.первойЖдёт = надо;
                  р.слитковПодНеё = слитков;
               }

               слитков = сейчас ? слитков - надо : 0;
               if (о instanceof ДеревянныеВещи.Вещь) {
                  ДеревянныеВещи.Вещь в = (ДеревянныеВещи.Вещь)о;
                  р.цель.add(в);
                  if (сейчас) {
                     р.сейчас.add(в);
                  }
               } else {
                  р.доспехи.add((Доспех)о);
                  if (сейчас) {
                     р.доспехиСейчас.add((Доспех)о);
                  }
               }
            } else {
               хватает = false;
            }
         }

         return р;
      }
   }

   public static boolean цель(BoryaEntity who, ДеревянныеВещи.Вещь в) {
      if (ДеревянныеВещи.железоКакВИгре()) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            return who.запасЖелеза().расклад(who, мир).цель.contains(в);
         }
      }

      return false;
   }

   public static boolean сейчас(BoryaEntity who, ServerWorld мир, ДеревянныеВещи.Вещь в) {
      return who.запасЖелеза().расклад(who, мир).сейчас.contains(в);
   }

   public static int маска(Расклад р) {
      int маска = 0;

      for(ДеревянныеВещи.Вещь в : р.нужныВсе) {
         маска |= (new ДеревянныеВещи.Заказ(в, ДеревянныеВещи.Ступень.ЖЕЛЕЗО)).бит();
      }

      for(Доспех д : р.доспехиВсе) {
         маска |= д.бит();
      }

      return маска;
   }

   public static int угляНа(int руды) {
      return (руды + 7) / 8;
   }

   public static int досокНаПлавку(int руды) {
      return (руды * 2 + 2) / 3;
   }

   public static int оставитьСебе(BoryaEntity who, Map<Item, Integer> отдаёт) {
      if (делает()) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            if (!отдаёт.isEmpty()) {
               Расклад р = who.запасЖелеза().расклад(who, мир);
               int надоСырья = Math.max(0, р.нужно - р.слитков - р.вПечке);
               int оставил = 0;
               int сырьяОставил = 0;

               for(Map.Entry<Item, Integer> е : отдаёт.entrySet()) {
                  if (надоСырья <= 0) {
                     break;
                  }

                  if (сырьё(new ItemStack((ItemConvertible)е.getKey()))) {
                     int n = Math.min((Integer)е.getValue(), надоСырья);
                     е.setValue((Integer)е.getValue() - n);
                     надоСырья -= n;
                     сырьяОставил += n;
                     оставил += n;
                  }
               }

               int сырьяВсего = Math.min(Math.max(0, р.нужно - р.слитков - р.вПечке), р.сырья);
               int угляНадо = сырьяОставил <= 0 && сырьяВсего <= 0 ? 0 : угляНа(Math.max(сырьяОставил, сырьяВсего));

               for(Map.Entry<Item, Integer> е : отдаёт.entrySet()) {
                  if (угляНадо <= 0) {
                     break;
                  }

                  if (уголь(new ItemStack((ItemConvertible)е.getKey()))) {
                     int n = Math.min((Integer)е.getValue(), угляНадо);
                     е.setValue((Integer)е.getValue() - n);
                     угляНадо -= n;
                     оставил += n;
                  }
               }

               отдаёт.values().removeIf((nx) -> nx <= 0);
               return оставил;
            }
         }
      }

      return 0;
   }

   static boolean вынутьСлитки(BoryaEntity who, int сколько) {
      return ДеревянныеВещи.вынуть(who, ЖелезныеВещи::слиток, сколько);
   }

   public static ItemStack сделать(BoryaEntity who, ServerWorld мир, Доспех д) {
      if (слитковУНего(who) < д.железа) {
         return ItemStack.EMPTY;
      } else {
         if (д.досок > 0) {
            ДеревянныеВещи.вДоски(who, мир, д.досок);
            if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::доска, д.досок)) {
               return ItemStack.EMPTY;
            }
         }

         return !вынутьСлитки(who, д.железа) ? ItemStack.EMPTY : new ItemStack(д.вещь);
      }
   }

   static {
      ПОРЯДОК = new Object[]{ДеревянныеВещи.Вещь.МЕЧ, ДеревянныеВещи.Вещь.КИРКА, ДеревянныеВещи.Вещь.ТОПОР, ЖелезныеВещи.Доспех.НАГРУДНИК, ЖелезныеВещи.Доспех.ПОНОЖИ, ЖелезныеВещи.Доспех.БОТИНКИ, ЖелезныеВещи.Доспех.ШЛЕМ, ЖелезныеВещи.Доспех.ЩИТ, ДеревянныеВещи.Вещь.ЛОПАТА, ДеревянныеВещи.Вещь.МОТЫГА};
   }

   public static enum Доспех implements ДеревянныеВещи.Изделие {
      НАГРУДНИК(Items.field_8523, EquipmentSlot.field_6174, 8, 0, "железный нагрудник", "делает нагрудник"),
      ПОНОЖИ(Items.field_8396, EquipmentSlot.field_6172, 7, 0, "железные поножи", "делает поножи"),
      БОТИНКИ(Items.field_8660, EquipmentSlot.field_6166, 4, 0, "железные ботинки", "делает ботинки"),
      ШЛЕМ(Items.field_8743, EquipmentSlot.field_6169, 5, 0, "железный шлем", "делает шлем"),
      ЩИТ(Items.field_8255, EquipmentSlot.field_6171, 1, 6, "щит", "делает щит");

      public final Item вещь;
      public final EquipmentSlot место;
      public final int железа;
      public final int досок;
      public final String имя;
      public final String дело;

      private Доспех(Item вещь, EquipmentSlot место, int железа, int досок, String имя, String дело) {
         this.вещь = вещь;
         this.место = место;
         this.железа = железа;
         this.досок = досок;
         this.имя = имя;
         this.дело = дело;
      }

      public Item предмет() {
         return this.вещь;
      }

      public String имя() {
         return this.имя;
      }

      public String дело() {
         return this.дело;
      }

      public ДеревянныеВещи.Ступень ступень() {
         return ДеревянныеВещи.Ступень.ЖЕЛЕЗО;
      }

      public int железа() {
         return this.железа;
      }

      public int досокСверх() {
         return this.досок;
      }

      public int бит() {
         return 1 << 15 + this.ordinal();
      }

      // $FF: synthetic method
      private static Доспех[] $values() {
         return new Доспех[]{НАГРУДНИК, ПОНОЖИ, БОТИНКИ, ШЛЕМ, ЩИТ};
      }
   }

   public static final class Расклад {
      public final EnumSet<ДеревянныеВещи.Вещь> цель = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
      public final EnumSet<ДеревянныеВещи.Вещь> сейчас = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
      public final List<Доспех> доспехи = new ArrayList();
      public final List<Доспех> доспехиСейчас = new ArrayList();
      public final EnumSet<ДеревянныеВещи.Вещь> нужныВсе = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
      public final List<Доспех> доспехиВсе = new ArrayList();
      public int нужно;
      public int слитков;
      public int сырья;
      public int вПечке;
      public int вСундуках;
      public int первойЖдёт;
      public int слитковПодНеё;
      public int наЦель;

      public int всего() {
         return this.слитков + this.сырья + this.вПечке + this.вСундуках;
      }

      public int неХватает() {
         return Math.max(0, this.нужно - this.всего());
      }

      public boolean естьСейчас() {
         return !this.сейчас.isEmpty() || !this.доспехиСейчас.isEmpty();
      }

      public String toString() {
         int var10000 = this.нужно;
         return "нужно " + var10000 + " (" + String.valueOf(this.нужныВсе) + String.valueOf(this.доспехиВсе) + "), слитков " + this.слитков + ", сырья " + this.сырья + ", в печке " + this.вПечке + ", в сундуках " + this.вСундуках + "; цель " + String.valueOf(this.цель) + String.valueOf(this.доспехи) + ", сейчас " + String.valueOf(this.сейчас) + String.valueOf(this.доспехиСейчас);
      }
   }
}
