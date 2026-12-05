package net.donila.friend.face;

import net.minecraft.entity.EntityType.Builder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public final class Peepers {
   public static final EntityType<Peeper> PEEPER;
   public static final Item GAZE;
   private static final RegistryKey<ItemGroup> TOOLS;

   private Peepers() {
   }

   public static void register() {
      FabricDefaultAttributeRegistry.register(PEEPER, Peeper.createAttributes());
      ItemGroupEvents.modifyEntriesEvent(TOOLS).register((ItemGroupEvents.ModifyEntries)(entries) -> entries.add(GAZE));
      FacePanel.start();
   }

   static {
      PEEPER = (EntityType)Registry.register(Registries.ENTITY_TYPE, McFriend.id("lupoglazych"), Builder.create(Peeper::new, SpawnGroup.field_6294).dimensions(0.6F, 1.8F).build("lupoglazych"));
      GAZE = (Item)Registry.register(Registries.ITEM, McFriend.id("gaze"), new EyeWand((new Item.Settings()).maxCount(1)));
      TOOLS = RegistryKey.of(RegistryKeys.ITEM_GROUP, Identifier.ofVanilla("tools_and_utilities"));
   }
}
