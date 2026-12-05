package net.donila.friend.wood;

import net.minecraft.block.Blocks;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;

import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.item.Чары;
import net.donila.friend.skills.OpenSkills;

public final class Axes {
   private Axes() {
   }

   public static int ступень(ItemStack чем) {
      if (!чем.isEmpty() && чем.getItem() instanceof AxeItem) {
         Item var2 = чем.getItem();
         if (var2 instanceof ToolItem) {
            ToolItem t = (ToolItem)var2;
            if (t.getMaterial() == ToolMaterials.field_8922) {
               return 1;
            }

            if (t.getMaterial() != ToolMaterials.field_8927 && t.getMaterial() != ToolMaterials.field_8929) {
               if (t.getMaterial() == ToolMaterials.field_8923) {
                  return 3;
               }

               if (t.getMaterial() == ToolMaterials.field_8930) {
                  return 4;
               }

               return 5;
            }

            return 2;
         }
      }

      return 0;
   }

   public static int умеет() {
      return OpenSkills.инструменты();
   }

   public static boolean годится(ItemStack чем) {
      int с = ступень(чем);
      return с > 0 && с <= умеет();
   }

   public static double скорость(ItemStack топор) {
      double с = (double)топор.getMiningSpeedMultiplier(Blocks.field_10431.getDefaultState());
      return с > (double)1.0F ? с + Чары.эффективность(топор) : с;
   }

   public static int ранг(ItemStack топор) {
      if (ступень(топор) == 0) {
         return 0;
      } else {
         int быстрота = (int)Math.min(499L, Math.round(скорость(топор) * (double)10.0F));
         return (золотой(топор) ? 1 : 500) + быстрота;
      }
   }

   private static boolean золотой(ItemStack топор) {
      Item var2 = топор.getItem();
      boolean var10000;
      if (var2 instanceof ToolItem t) {
         if (t.getMaterial() == ToolMaterials.field_8929) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   public static ItemStack лучший(WalkerEntity who) {
      ItemStack лучший = годится(who.getMainHandStack()) ? who.getMainHandStack() : ItemStack.EMPTY;

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (годится(s) && ранг(s) > ранг(лучший)) {
            лучший = s;
         }
      }

      return лучший;
   }

   public static int ступеньУ(WalkerEntity who) {
      int с = годится(who.getMainHandStack()) ? ступень(who.getMainHandStack()) : 0;

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (годится(s)) {
            с = Math.max(с, ступень(s));
         }
      }

      return с;
   }

   public static int сколько(int ступень, int выбрано) {
      if (ступень < 4) {
         return ступень >= 2 ? 32 : 16;
      } else {
         boolean можно = выбрано == 16 || выбрано == 32 || выбрано == 64 || ступень >= 5 && выбрано == 128;
         return можно ? выбрано : 32;
      }
   }
}
