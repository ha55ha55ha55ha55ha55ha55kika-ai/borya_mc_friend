package net.donila.friend.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import net.donila.friend.entity.BoryaBag;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class BoryaBagScreen extends HandledScreen<BoryaBag> {
   private static final Identifier СУНДУК = Identifier.ofVanilla("textures/gui/container/generic_54.png");
   private static final String ПОДПИСЬ = "в руке";
   private static final String БРОНЯ = "броня";
   private static final int ВЛЕВО = 12;
   private static final int ВВЕРХ = 18;
   private static final int ВПРАВО = 28;
   private static final int ВНИЗ = 107;

   public BoryaBagScreen(BoryaBag menu, PlayerInventory твой, Text title) {
      super(menu, твой, title);
      this.backgroundHeight = 204;
      this.playerInventoryTitleY = this.backgroundHeight - 94;
   }

   public void render(DrawContext g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
      this.drawMouseoverTooltip(g, mouseX, mouseY);
   }

   protected void drawBackground(DrawContext g, float partialTick, int mouseX, int mouseY) {
      int x = (this.width - this.backgroundWidth) / 2;
      int y = (this.height - this.backgroundHeight) / 2;
      int рядов = 5;
      g.drawTexture(СУНДУК, x, y, 0, 0, this.backgroundWidth, рядов * 18 + 17);
      g.drawTexture(СУНДУК, x, y + рядов * 18 + 17, 0, 126, this.backgroundWidth, 96);
      g.fill(x + 7 + 144, y + 17 + 54, x + 7 + 162, y + 17 + 72, -3750202);
      int sx = x + -30;
      int sy = y + 18;
      int л = sx - 12;
      int в = sy - 18;
      int п = sx + 28;
      int н = sy + 107;
      g.fill(л, в, п, н, -16777216);
      g.fill(л + 1, в + 1, п - 1, н - 1, -3750202);
      g.fill(л + 1, в + 1, п - 2, в + 2, -1);
      g.fill(л + 1, в + 1, л + 2, н - 2, -1);
      g.fill(л + 2, н - 2, п - 1, н - 1, -11184811);
      g.fill(п - 2, в + 2, п - 1, н - 1, -11184811);
      g.drawTexture(СУНДУК, sx - 1, sy - 1, 7, 17, 18, 18);

      for(int i = 0; i < 4; ++i) {
         g.drawTexture(СУНДУК, sx - 1, y + 48 + i * 18 - 1, 7, 17, 18, 18);
      }

   }

   protected void drawForeground(DrawContext g, int mouseX, int mouseY) {
      super.drawForeground(g, mouseX, mouseY);
      int ширина = this.textRenderer.getWidth("в руке");
      g.drawText(this.textRenderer, "в руке", -22 - ширина / 2, 7, -12566464, false);
      ширина = this.textRenderer.getWidth("броня");
      g.drawText(this.textRenderer, "броня", -22 - ширина / 2, 38, -12566464, false);
   }

   protected boolean isClickOutsideBounds(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
      int sx = guiLeft + -30;
      int sy = guiTop + 18;
      boolean наПлашке = mouseX >= (double)(sx - 12) && mouseX < (double)(sx + 28) && mouseY >= (double)(sy - 18) && mouseY < (double)(sy + 107);
      return !наПлашке && super.isClickOutsideBounds(mouseX, mouseY, guiLeft, guiTop, mouseButton);
   }
}
