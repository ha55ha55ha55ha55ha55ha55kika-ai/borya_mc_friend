package net.donila.friend.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import net.donila.friend.skills.MineProgress;

public final class КиркаХозяйки {
   private static final String МЕТКА = "mcfriend_kirka_hozyaiki";
   public static final int БЛОКОВ = 40;
   public static final int ТРЕЩИТ = 5;

   private КиркаХозяйки() {
   }

   public static ItemStack новая() {
      ItemStack s = new ItemStack(Items.field_8647);
      s.set(DataComponentTypes.field_50239, Text.literal("Кирка прежней хозяйки"));
      s.set(DataComponentTypes.field_49632, new LoreComponent(List.of(Text.literal("Досталась Боре от прежней хозяйки. Совсем старая.").styled((стиль) -> стиль.withColor(Formatting.field_1080).withItalic(false)))));
      NbtCompound метка = new NbtCompound();
      метка.putBoolean("mcfriend_kirka_hozyaiki", true);
      s.set(DataComponentTypes.field_49628, NbtComponent.of(метка));
      s.setDamage(Math.max(0, s.getMaxDamage() - 40));
      return s;
   }

   public static boolean она(ItemStack s) {
      if (!s.isEmpty() && s.isOf(Items.field_8647)) {
         NbtComponent д = (NbtComponent)s.get(DataComponentTypes.field_49628);
         return д != null && д.copyNbt().getBoolean("mcfriend_kirka_hozyaiki");
      } else {
         return false;
      }
   }

   public static boolean спрятана(ItemStack s) {
      return она(s) && !MineProgress.взят("к1");
   }

   public static int осталось(ItemStack s) {
      return s.getMaxDamage() - s.getDamage();
   }
}
