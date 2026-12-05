package net.donila.friend.item;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

public final class Чары {
   private Чары() {
   }

   public static int уровень(ItemStack вещь, RegistryKey<Enchantment> чары) {
      for(Object2IntMap.Entry<RegistryEntry<Enchantment>> ч : вещь.getEnchantments().getEnchantmentEntries()) {
         if (((RegistryEntry)ч.getKey()).matchesKey(чары)) {
            return ч.getIntValue();
         }
      }

      return 0;
   }

   public static double эффективность(ItemStack вещь) {
      int у = уровень(вещь, Enchantments.field_9131);
      return у > 0 ? (double)(у * у) + (double)1.0F : (double)0.0F;
   }
}
