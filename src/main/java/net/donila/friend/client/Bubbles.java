package net.donila.friend.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.Speaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Bubbles {
   private static final float ВЫШЕ = 0.5F;
   private static final double ДАЛЕКО = (double)24.0F;
   private static final double СЛЫШНО = (double)32.0F;
   private static final int ШИРИНА = 140;
   private static final int СТРОК = 3;
   private static final int ФОН = Integer.MIN_VALUE;
   private static final int БЕЛЫЙ = -1;
   private static final int ПУСТО = 0;
   private static final int ЯРКО = 15728880;
   private static final Map<Integer, Integer> СКАЗАННОЕ = new HashMap();

   private Bubbles() {
   }

   public static void draw(Entity who, MatrixStack pose, VertexConsumerProvider buffers, int light) {
      if (who instanceof Speaks говорящий) {
         if (!who.isInvisible()) {
            Bubble облако = говорящий.bubble();
            String текст = облако.текст();
            if (текст != null && !текст.isEmpty()) {
               MinecraftClient игра = MinecraftClient.getInstance();
               EntityRenderDispatcher рисует = игра.getEntityRenderDispatcher();
               if (рисует.getSquaredDistanceToCamera(who) > (double)576.0F) {
                  return;
               }

               TextRenderer шрифт = игра.textRenderer;
               List<OrderedText> строки = шрифт.wrapLines(Text.literal(текст), 140);
               if (строки.isEmpty()) {
                  return;
               }

               int всего = Math.min(3, строки.size());
               pose.push();
               pose.translate(0.0F, who.getHeight() + 0.5F, 0.0F);
               pose.multiply(рисует.getRotation());
               pose.scale(0.025F, -0.025F, 0.025F);
               Objects.requireNonNull(шрифт);
               int высота = всего * 9;

               for(int i = 0; i < всего; ++i) {
                  OrderedText строка = (OrderedText)строки.get(i);
                  float слева = (float)(-шрифт.getWidth(строка)) / 2.0F;
                  Objects.requireNonNull(шрифт);
                  float сверху = (float)(i * 9 - высота);
                  шрифт.draw(строка, слева, сверху, 0, false, pose.peek().getPositionMatrix(), buffers, TextLayerType.field_33993, Integer.MIN_VALUE, 15728880);
                  шрифт.draw(строка, слева, сверху, -1, true, pose.peek().getPositionMatrix(), buffers, TextLayerType.field_33993, 0, 15728880);
               }

               pose.pop();
               return;
            }

            return;
         }
      }

   }

   public static void слушать(MinecraftClient игра) {
      if (игра.player != null && игра.world != null) {
         for(Entity рядом : игра.world.getEntities()) {
            if (рядом instanceof Speaks) {
               Speaks говорит = (Speaks)рядом;
               if (!(рядом.squaredDistanceTo(игра.player) > (double)1024.0F)) {
                  Bubble облако = говорит.bubble();
                  int номер = облако.номер();
                  Integer было = (Integer)СКАЗАННОЕ.put(рядом.getId(), номер);
                  if (было != null && было != номер && (!облако.текст().isEmpty() || "мурчит".equals(облако.настроение()))) {
                     Sounds.мяу(рядом, облако.настроение());
                  }
               }
            }
         }

      }
   }
}
