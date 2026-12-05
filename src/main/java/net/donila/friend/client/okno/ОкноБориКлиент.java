package net.donila.friend.client.okno;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.client.util.InputUtil;

import net.donila.friend.McFriend;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.okno.ОкноБориМир;
import net.donila.friend.okno.ОкноБориОткрыть;
import net.donila.friend.okno.ОкноБориСостояние;
import net.donila.friend.okno.ОкноБориСущества;
import net.donila.friend.okno.ОкноБориФигура;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class ОкноБориКлиент {
   static KeyBinding клавиша;
   static boolean зажатаБыла;

   private ОкноБориКлиент() {
   }

   static boolean зажата(MinecraftClient игра) {
      InputUtil.Key кнопка = KeyBindingHelper.getBoundKeyOf(клавиша);
      long окно = игра.getWindow().getHandle();
      if (кнопка.getCategory() == Type.field_1672) {
         return GLFW.glfwGetMouseButton(окно, кнопка.getCode()) == 1;
      } else {
         return кнопка.getCode() != InputUtil.UNKNOWN_KEY.getCode() && InputUtil.isKeyPressed(окно, кнопка.getCode());
      }
   }

   public static void register() {
      HandledScreens.register(ОкноБори.ТИП, ОкноБориScreen::new);
      клавиша = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mcfriend.borya_window", Type.field_1668, 72, "category.mcfriend"));
      ClientTickEvents.END_CLIENT_TICK.register((ClientTickEvents.EndTick)(client) -> {
         boolean было = зажатаБыла;
         зажатаБыла = зажата(client);

         boolean щёлкнули;
         for(щёлкнули = false; клавиша.wasPressed(); щёлкнули = true) {
         }

         if (щёлкнули && !было && client.currentScreen == null && client.player != null) {
            ClientPlayNetworking.send(new ОкноБориОткрыть());
         }

      });
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориСостояние.TYPE, (состояние, context) -> context.client().execute(() -> ОкноБориScreen.состояние = состояние));
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориФигура.TYPE, (фигура, context) -> context.client().execute(() -> ОкноБориScreen.фигура(фигура)));
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориМир.TYPE, (мир, context) -> context.client().execute(() -> МирКопия.принять(мир)));
      ClientPlayNetworking.registerGlobalReceiver(ОкноБориСущества.TYPE, (кто, context) -> context.client().execute(() -> СуществаВОкне.принять(кто)));
      CoreShaderRegistrationCallback.EVENT.register((CoreShaderRegistrationCallback)(контекст) -> контекст.register(McFriend.id("okno_mir"), VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL, (шейдер) -> КамераБори.шейдер = шейдер));
   }
}
