package net.donila.friend.client;

import net.minecraft.client.MinecraftClient;

import net.donila.friend.entity.МирЗагружен;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

@Environment(EnvType.CLIENT)
public final class МирЗагруженКлиент {
   private static Object сказано;

   private МирЗагруженКлиент() {
   }

   public static void тик(MinecraftClient игра) {
      if (игра.player != null && игра.world != null) {
         if (сказано != игра.world && игра.currentScreen == null && ClientPlayNetworking.canSend(МирЗагружен.TYPE)) {
            сказано = игра.world;
            ClientPlayNetworking.send(new МирЗагружен());
         }
      } else {
         сказано = null;
      }
   }
}
