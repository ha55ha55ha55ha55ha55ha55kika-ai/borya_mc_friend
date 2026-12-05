package net.donila.friend.entity;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.McFriend;
import net.donila.friend.okno.ОкноБори;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

public final class BoryaBag extends ScreenHandler {
   public static final ScreenHandlerType<BoryaBag> ТИП;
   static final int МЕШОК = 27;
   public static final int РУКА = 27;
   public static final int БРОНЯ = 28;
   public static final int ЯЧЕЙКИ = 32;
   public static final int БОРИНЫХ;
   public static final int РУКА_X = -30;
   public static final int РУКА_Y = 18;
   public static final int БРОНЯ_Y = 48;
   public static final int РЯДОВ = 5;
   private final Inventory мешок;
   private final BoryaEntity чей;
   private static final Identifier[] СИЛУЭТ_БРОНИ;

   public static void register() {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(игрок, мир, рука, кто, попал) -> {
         if (кто instanceof BoryaEntity боря) {
            if (можно(игрок)) {
               if (!мир.isClient) {
                  открыть(игрок, боря);
               }

               return ActionResult.field_5812;
            }
         }

         return ActionResult.field_5811;
      });
   }

   public static boolean можно(PlayerEntity игрок) {
      return игрок.isSneaking() && игрок.getAbilities().creativeMode && !игрок.isSpectator();
   }

   public static void открыть(PlayerEntity игрок, BoryaEntity боря) {
      игрок.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, твой, кто) -> new BoryaBag(id, твой, боря), Text.literal("Мешок Бори")));
   }

   public BoryaBag(int id, PlayerInventory твой) {
      this(id, твой, new МешокБори(), new SimpleInventory(1), new ОкноБори.Броня((BoryaEntity)null), (BoryaEntity)null);
   }

   public BoryaBag(int id, PlayerInventory твой, BoryaEntity боря) {
      this(id, твой, боря.bag(), new Рука(боря), new ОкноБори.Броня(боря), боря);
   }

   private BoryaBag(int id, PlayerInventory твой, Inventory мешок, Inventory рука, Inventory броня, BoryaEntity боря) {
      super(ТИП, id);
      this.мешок = мешок;
      this.чей = боря;
      мешок.onOpen(твой.player);

      for(int ряд = 0; ряд < 3; ++ряд) {
         for(int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(мешок, i + ряд * 9, 8 + i * 18, 18 + ряд * 18));
         }
      }

      this.addSlot(new Slot(рука, 0, -30, 18));

      for(int i = 0; i < 4; ++i) {
         this.addSlot(new Своё(броня, i, -30, 48 + i * 18, СИЛУЭТ_БРОНИ[i]));
      }

      for(int i = 0; i < МешокБори.В_ОКНЕ.length; ++i) {
         this.addSlot(new Своё(мешок, МешокБори.В_ОКНЕ[i], 8 + i * 18, 72, МешокБори.контур(МешокБори.В_ОКНЕ[i])));
      }

      this.addSlot(new Своё(мешок, 35, 8, 90, МешокБори.контур(35)));
      this.addSlot(new Своё(мешок, 36, 26, 90, МешокБори.контур(36)));

      for(int i = 0; i < МешокБори.ЗАПАСНЫЕ.length; ++i) {
         this.addSlot(new Своё(мешок, МешокБори.ЗАПАСНЫЕ[i], 8 + (2 + i) * 18, 90, МешокБори.контур(МешокБори.ЗАПАСНЫЕ[i])));
      }

      int вниз = 18;

      for(int ряд = 0; ряд < 3; ++ряд) {
         for(int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(твой, i + ряд * 9 + 9, 8 + i * 18, 103 + вниз + ряд * 18));
         }
      }

      for(int i = 0; i < 9; ++i) {
         this.addSlot(new Slot(твой, i, 8 + i * 18, 161 + вниз));
      }

   }

   public ItemStack quickMove(PlayerEntity player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (slot != null && slot.hasStack()) {
         ItemStack s = slot.getStack();
         ItemStack было = s.copy();
         if (index < БОРИНЫХ) {
            if (!this.insertItem(s, БОРИНЫХ, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.insertItem(s, 0, 27, false)) {
            return ItemStack.EMPTY;
         }

         if (s.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
         } else {
            slot.markDirty();
         }

         return было;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public boolean canUse(PlayerEntity player) {
      return this.чей == null || this.чей.isAlive() && player.squaredDistanceTo(this.чей) <= (double)64.0F && player.getAbilities().creativeMode;
   }

   public void onClosed(PlayerEntity player) {
      super.onClosed(player);
      this.мешок.onClose(player);
   }

   static {
      ТИП = (ScreenHandlerType)Registry.register(Registries.SCREEN_HANDLER, McFriend.id("borya_bag"), new ScreenHandlerType(BoryaBag::new, FeatureFlags.VANILLA_FEATURES));
      БОРИНЫХ = 42 + МешокБори.ЗАПАСНЫЕ.length;
      СИЛУЭТ_БРОНИ = new Identifier[]{PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE};
   }

   private static final class Своё extends Slot {
      private final Identifier контур;

      Своё(Inventory ящик, int место, int x, int y, Identifier контур) {
         super(ящик, место, x, y);
         this.контур = контур;
      }

      public boolean canInsert(ItemStack s) {
         return this.inventory.isValid(this.getIndex(), s);
      }

      public Pair<Identifier, Identifier> getBackgroundSprite() {
         return this.контур == null ? null : Pair.of(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, this.контур);
      }
   }

   private static final class Рука implements Inventory {
      private final BoryaEntity боря;

      Рука(BoryaEntity боря) {
         this.боря = боря;
      }

      public int size() {
         return 1;
      }

      public boolean isEmpty() {
         return this.боря.getMainHandStack().isEmpty();
      }

      public ItemStack getStack(int i) {
         return this.боря.getMainHandStack();
      }

      public ItemStack removeStack(int i, int сколько) {
         ItemStack вРуке = this.боря.getMainHandStack();
         if (!вРуке.isEmpty() && сколько > 0) {
            ItemStack взял = вРуке.split(сколько);
            if (вРуке.isEmpty()) {
               this.боря.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
            }

            return взял;
         } else {
            return ItemStack.EMPTY;
         }
      }

      public ItemStack removeStack(int i) {
         ItemStack вРуке = this.боря.getMainHandStack();
         this.боря.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
         return вРуке;
      }

      public void setStack(int i, ItemStack s) {
         this.боря.setStackInHand(Hand.field_5808, s);
         this.боря.setEquipmentDropChance(EquipmentSlot.field_6173, 2.0F);
      }

      public void markDirty() {
      }

      public boolean canPlayerUse(PlayerEntity player) {
         return true;
      }

      public void clear() {
         this.боря.setStackInHand(Hand.field_5808, ItemStack.EMPTY);
      }
   }
}
