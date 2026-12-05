package net.donila.friend.client.skills;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.OpenSkills;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BranchScreen extends Screen {
   private static final int ШИР = 370;
   private static final int ВЫС = 244;
   private static final int РАМКА = 9;
   private static final int ШАПКА = 40;
   private static final int КОЛ = 70;
   private static final int ШАГ = 46;
   private static final int КАРТ_Ш = 374;
   private static final int КАРТ_В = 253;
   private static final Identifier КРИТ = Identifier.ofVanilla("textures/particle/critical_hit.png");
   private static final Identifier ВЗМАХ = Identifier.ofVanilla("textures/particle/sweep_3.png");
   private static final Identifier ОПЫТ_ФОН = Identifier.ofVanilla("hud/experience_bar_background");
   private static final Identifier ОПЫТ = Identifier.ofVanilla("hud/experience_bar_progress");
   private final Screen родитель;
   private final Branches.Ветка ветка;
   private static final int ВЫЕЗД = 160;
   private static final int ВОЗВРАТ = 120;
   private static final int ПОДСКАЗКА_МС = 160;
   private static final float РОСТ_ЗНАЧКА = 0.12F;
   private final Map<String, Ход> ход = new HashMap();
   private Branches.Узел под;
   private long подсказкаС;

   public BranchScreen(Screen родитель, Branches.Ветка ветка) {
      super(Text.literal(ветка.название()));
      this.родитель = родитель;
      this.ветка = ветка;
   }

   public void close() {
      this.client.setScreen(this.родитель);
   }

   public boolean shouldPause() {
      return false;
   }

   private Branches.Вид вид(Branches.Узел n) {
      if (n.вид() == Branches.Вид.ПУСТО) {
         return Branches.Вид.ПУСТО;
      } else {
         return OpenSkills.открыт(this.ветка.id(), n.id()) ? Branches.Вид.ЕСТЬ : Branches.Вид.МОЖНО;
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int кнопка) {
      if (кнопка == 0 && this.под != null && this.вид(this.под) == Branches.Вид.МОЖНО) {
         if (BoryaProgress.взять(this.под.id())) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.field_15015, 1.0F));
            SkillSounds.звук(SoundEvents.field_14627, 0.22, 1.1);
            SkillSounds.звук(SoundEvents.field_26980, (double)0.5F, (double)1.0F);
         } else {
            SkillSounds.звук((SoundEvent)SoundEvents.field_14624.comp_349(), 0.35, 0.7);
         }

         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, кнопка);
      }
   }

   private static int цх(Branches.Узел n) {
      return 10 + n.ст() * 70 - 35;
   }

   private static int цу(Branches.Узел n) {
      return 72 + n.ряд() * 46;
   }

   private float масштаб() {
      Window окно = this.client.getWindow();
      return (float)((double)FightScreen.пикселейНаТочку(окно, 370, 244) / окно.getScaleFactor());
   }

   private Ход ход(Branches.Узел n) {
      return (Ход)this.ход.computeIfAbsent(n.id(), (id) -> new Ход());
   }

   private static double сПерелётом(double t) {
      double c1 = 1.70158;
      double c3 = c1 + (double)1.0F;
      return (double)1.0F + c3 * Math.pow(t - (double)1.0F, (double)3.0F) + c1 * Math.pow(t - (double)1.0F, (double)2.0F);
   }

   private static double плавно(double t) {
      return t * t * ((double)3.0F - (double)2.0F * t);
   }

   private static int рост(double v) {
      return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
   }

   private void навести(Branches.Узел над, long now) {
      for(Branches.Узел n : this.ветка.узлы()) {
         Ход х = this.ход(n);
         int цель = n == над ? 1 : 0;
         if (х.цель != цель) {
            х.цель = цель;
            х.от = х.v;
            х.t0 = now;
            х.идёт = true;
         }
      }

   }

   private void шаг(long now) {
      for(Ход х : this.ход.values()) {
         if (х.идёт) {
            double t = Math.min((double)1.0F, (double)(now - х.t0) / (double)(х.цель == 1 ? 160 : 120));
            х.v = х.цель == 1 ? х.от + ((double)1.0F - х.от) * сПерелётом(t) : х.от * ((double)1.0F - плавно(t));
            х.идёт = t < (double)1.0F;
         }
      }

   }

   private Branches.Узел найти(double x, double y) {
      if (this.под != null && Math.hypot(x + (double)0.5F - (double)цх(this.под), y + (double)0.5F - (double)цу(this.под)) <= (double)19.0F) {
         return this.под;
      } else {
         for(Branches.Узел n : this.ветка.узлы()) {
            if (Math.hypot(x + (double)0.5F - (double)цх(n), y + (double)0.5F - (double)цу(n)) <= (double)16.0F) {
               return n;
            }
         }

         return null;
      }
   }

   public void render(DrawContext g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g, mouseX, mouseY, partialTick);
      long now = Util.getMeasuringTimeMs();
      float k = this.масштаб();
      Window окно = this.client.getWindow();
      double gs = окно.getScaleFactor();
      double p = (double)k * gs;
      float x0 = (float)(Math.floor(((double)окно.getFramebufferWidth() - (double)370.0F * p) / (double)2.0F) / gs);
      float y0 = (float)(Math.floor(((double)окно.getFramebufferHeight() - (double)244.0F * p) / (double)2.0F + (double)3.0F * p) / gs);
      Branches.Узел над = this.найти((double)(((float)mouseX - x0) / k), (double)(((float)mouseY - y0) / k));
      if (над != this.под) {
         this.под = над;
         this.навести(над, now);
         if (над != null) {
            SkillSounds.звук((SoundEvent)SoundEvents.field_15204.comp_349(), 0.15, 1.6 * ((double)SkillSounds.разброс() * 0.05 + (double)1.0F));
            this.подсказкаС = now;
         }
      }

      this.шаг(now);
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(x0, y0, 0.0F);
      pose.scale(k, k, 1.0F);
      RenderSystem.enableBlend();
      g.drawTexture(this.ветка.окно(), -2, -7, 0.0F, 0.0F, 374, 253, 374, 253);
      this.связи(g);

      for(Branches.Узел n : this.ветка.узлы()) {
         this.кружок(g, n, рост(this.ход(n).v));
      }

      List<Branches.Узел> поПорядку = new ArrayList(this.ветка.узлы());
      поПорядку.sort((a, b) -> Double.compare(this.ход(a).v, this.ход(b).v));

      for(Branches.Узел n : поПорядку) {
         this.значок(g, n, this.ход(n).v);
      }

      this.опыт(g);
      if (this.под != null) {
         this.подсказка(g, this.под, now, ((float)this.width - x0) / k);
      }

      pose.pop();
   }

   private void связи(DrawContext g) {
      for(int r = 0; r < 4; ++r) {
         if (!this.ветка.безСвязей().contains(r)) {
            Branches.Узел пред = null;

            for(int ст = 1; ст <= 5; ++ст) {
               Branches.Узел n = this.узел(r, ст);
               if (n != null) {
                  if (пред != null) {
                     int x1 = цх(пред);
                     int x2 = цх(n);
                     int y = цу(n);
                     boolean вкл = this.вид(пред) == Branches.Вид.ЕСТЬ && this.вид(n) == Branches.Вид.ЕСТЬ;
                     g.fill(x1 - 1, y - 1, x2 + 2, y + 2, -956301312);
                     g.fill(x1, y, x2 + 1, y + 1, вкл ? -1 : -8224120);
                  }

                  пред = n;
               }
            }
         }
      }

   }

   private Branches.Узел узел(int ряд, int ст) {
      for(Branches.Узел n : this.ветка.узлы()) {
         if (n.ряд() == ряд && n.ст() == ст) {
            return n;
         }
      }

      return null;
   }

   private void кружок(DrawContext g, Branches.Узел n, int рост) {
      int cx = цх(n);
      int cy = цу(n);
      g.draw();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      g.drawGuiTexture(McFriend.id("skills/branch_shadow"), cx - 26, cy - 24, 52, 52);
      Branches.Вид в = this.вид(n);
      if (в == Branches.Вид.ЕСТЬ) {
         g.drawGuiTexture(McFriend.id("skills/branch_gold_" + рост), cx - 24, cy - 24, 48, 48);
      }

      g.drawGuiTexture(McFriend.id(в == Branches.Вид.ПУСТО ? "skills/branch_empty_" + рост : "skills/borya_3_" + рост), cx - 24, cy - 24, 48, 48);
   }

   private void значок(DrawContext g, Branches.Узел n, double f) {
      if (n.вид() == Branches.Вид.ПУСТО) {
         g.drawText(this.textRenderer, "?", цх(n) - 2, цу(n) - 4, 10132122, true);
      } else {
         float cx = (float)цх(n) + n.sx();
         float cy = (float)цу(n) + n.sy() - (float)Math.max((double)0.0F, f);
         float к = 1.0F + 0.12F * (float)f;
         float кт = 1.0F + 0.04F * (float)f;
         float сдв = 2.0F + (float)Math.max((double)0.0F, f);
         float ал = (float)Math.min((double)1.0F, Math.max((double)0.0F, f * (double)4.0F));
         float тень = 0.6F - 0.1F * (float)Math.max((double)0.0F, f);
         boolean веер = !n.веер().isEmpty() && f > 0.001;
         if (веер) {
            for(Branches.Веер в : n.веер()) {
               this.предмет(g, в.что(), cx + сдв, cy + сдв, кт, в.угол() * (float)f, n.рукX(), n.рукY(), 0.0F, 0.0F, 0.0F, 0.0F, ал * тень);
            }
         }

         this.предмет(g, n.значок(), cx + сдв, cy + сдв, кт, 0.0F, n.рукX(), n.рукY(), 1.0F, 0.0F, 0.0F, 0.0F, тень);
         if (веер) {
            for(Branches.Веер в : n.веер()) {
               this.предмет(g, в.что(), cx, cy, к, в.угол() * (float)f, n.рукX(), n.рукY(), 2.0F, 1.0F, 1.0F, 1.0F, ал);
            }
         }

         if (n.знак() == Branches.Знак.ВЗМАХ) {
            this.поверх(g, ВЗМАХ, cx, cy, к, 0, 0, 16, 32, 3.0F, 0.75F);
         }

         this.предмет(g, n.значок(), cx, cy, к, 0.0F, n.рукX(), n.рукY(), 4.0F, 1.0F, 1.0F, 1.0F, 1.0F);
         if (n.знак() == Branches.Знак.КРИТ) {
            this.поверх(g, КРИТ, cx, cy, к, 8, 0, 8, 8, 400.0F, 1.0F);
         }

      }
   }

   private void предмет(DrawContext g, ItemStack s, float x, float y, float мас, float угол, float px, float py, float z, float r, float gg, float b, float a) {
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(x + px * мас, y + py * мас, z);
      if (угол != 0.0F) {
         pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(угол));
      }

      pose.translate(-16.0F * мас - px * мас, -16.0F * мас - py * мас, 0.0F);
      pose.scale(2.0F * мас, 2.0F * мас, 1.0F);
      RenderSystem.setShaderColor(r, gg, b, a);
      g.drawItem(s, 0, 0);
      g.draw();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      pose.pop();
   }

   private void поверх(DrawContext g, Identifier tex, float x, float y, float мас, int u, int v, int размер, int текстура, float z, float a) {
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(x - 16.0F * мас, y - 16.0F * мас, z);
      pose.scale(2.0F * мас, 2.0F * мас, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, a);
      g.drawTexture(tex, u, v, размер, размер, 0.0F, 0.0F, текстура, текстура, текстура, текстура);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      pose.pop();
   }

   private void опыт(DrawContext g) {
      int ox = 185;
      int oy = 40;
      g.draw();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      g.drawGuiTexture(ОПЫТ_ФОН, ox - 91, oy, 182, 5);
      int пw = (int)Math.floor((double)(182.0F * BoryaProgress.доля()));
      if (пw > 0) {
         g.drawGuiTexture(ОПЫТ, 182, 5, 0, 0, ox - 91, oy, пw, 5);
      }

      int очки = BoryaProgress.очки();
      if (очки > 0) {
         String тк = "Очки: " + очки;
         g.drawText(this.textRenderer, тк, 353 - this.textRenderer.getWidth(тк), oy - 2, 8453920, true);
      }

      String ур = String.valueOf(BoryaProgress.заработано());
      int ux = ox - this.textRenderer.getWidth(ур) / 2 + 1;
      int uy = oy - 9;
      g.drawText(this.textRenderer, ур, ux + 1, uy, 0, false);
      g.drawText(this.textRenderer, ур, ux - 1, uy, 0, false);
      g.drawText(this.textRenderer, ур, ux, uy + 1, 0, false);
      g.drawText(this.textRenderer, ур, ux, uy - 1, 0, false);
      g.drawText(this.textRenderer, ур, ux, uy, 8453920, false);
   }

   private String предыдущий(Branches.Узел n) {
      Branches.Узел пред = this.узел(n.ряд(), n.ст() - 1);
      return пред == null ? "" : пред.имя().toLowerCase(Locale.ROOT);
   }

   private List<FightScreen.Строка> строки(Branches.Узел n) {
      if (n.вид() == Branches.Вид.ПУСТО) {
         return List.of(new FightScreen.Строка((String)this.ветка.ряды().get(n.ряд()) + " — ступень " + n.ст(), 16777215), new FightScreen.Строка("Что здесь будет — решим.", 11184810));
      } else {
         FightScreen.Строка как;
         if (this.вид(n) == Branches.Вид.ЕСТЬ) {
            как = new FightScreen.Строка("Взято", 5635925);
         } else if (!BoryaProgress.доступен(n.id())) {
            как = new FightScreen.Строка("Сначала: " + this.предыдущий(n), 9079434);
         } else {
            как = new FightScreen.Строка("Можно взять — нужно очко", 16755200);
            как.хвост = "твое";
            как.хвост2 = ". Нагибайся";
         }

         List<FightScreen.Строка> стр = new ArrayList(List.of(new FightScreen.Строка(n.имя(), 16777215), new FightScreen.Строка(n.что(), 11184810)));
         if (Branches.ЗАБАГОВАНЫ.contains(n.id())) {
            стр.add(new FightScreen.Строка("Пока очень забаговано", 16733525));
         }

         if (!n.место()) {
            стр.add(new FightScreen.Строка("Место в древе — не решено", 9079434));
         }

         стр.add(как);
         return стр;
      }
   }

   private void подсказка(DrawContext g, Branches.Узел n, long now, float справа) {
      List<FightScreen.Строка> строки = this.строки(n);
      double τ = (double)(now - this.подсказкаС) - (double)6000.0F;

      for(FightScreen.Строка s : строки) {
         if (s.хвост != null) {
            s.шире = FightScreen.зажать(τ / (double)300.0F, (double)0.0F, (double)1.0F);
            s.хвостА = плавно(FightScreen.зажать((τ - (double)300.0F) / (double)2500.0F, (double)0.0F, (double)1.0F));
            double τ2 = τ - (double)7800.0F;
            s.шире2 = FightScreen.зажать(τ2 / (double)300.0F, (double)0.0F, (double)1.0F);
            s.хвост2А = плавно(FightScreen.зажать((τ2 - (double)300.0F) / (double)2500.0F, (double)0.0F, (double)1.0F));
         }
      }

      int w = 0;

      for(FightScreen.Строка s : строки) {
         w = Math.max(w, this.ширина(s));
      }

      int h = строки.size() == 1 ? 8 : строки.size() * 10;
      int cx = цх(n);
      int cy = цу(n);
      int ay = cy - 12;
      boolean вправо = (float)(cx + 12 + w + 8) <= справа;
      int ox = вправо ? cx + 12 : cx - 12;
      int x = вправо ? ox + 4 : ox - w - 4;
      int y = ay - h - 4;
      double p = Math.min((double)1.0F, (double)(now - this.подсказкаС) / (double)160.0F);
      double м = Math.max((double)0.0F, сПерелётом(p));
      if (!(м < 0.01)) {
         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate((float)ox, (float)ay, 400.0F);
         pose.scale((float)м, (float)м, 1.0F);
         pose.translate((float)(-ox), (float)(-ay), 0.0F);
         TooltipBackgroundRenderer.render(g, x, y, w, h, 0);
         int yy = y;

         for(int i = 0; i < строки.size(); ++i) {
            FightScreen.Строка s = (FightScreen.Строка)строки.get(i);
            int c = -16777216 | s.c;
            g.drawText(this.textRenderer, s.t, x, yy, c, true);
            if (s.хвост != null) {
               this.текст(g, s.хвост, x + this.textRenderer.getWidth(s.t) + 4, yy, FightScreen.сАльфой(c, s.хвостА));
            }

            if (s.хвост2 != null && s.хвост2А > (double)0.0F) {
               int x2 = x + this.textRenderer.getWidth(s.t) + 4 + this.textRenderer.getWidth(s.хвост);
               this.текст(g, s.хвост2, x2, yy, FightScreen.сАльфой(c, s.хвост2А));
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)s.хвост2А);
               FightScreen.картинка(g, FightScreen.ТРОЛЛЬ, (double)(x2 + this.textRenderer.getWidth(s.хвост2) + 4), (double)(yy + 4) - (double)6.0F, (double)FightScreen.КАРТИНКА_Ш, (double)12.0F, 0, 0, 68, 64, 68, 64);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }

            yy += 10 + (i == 0 ? 2 : 0);
         }

         pose.pop();
      }
   }

   private int ширина(FightScreen.Строка s) {
      int w = this.textRenderer.getWidth(s.t);
      if (s.хвост != null && s.шире > (double)0.0F) {
         w += (int)Math.round((double)(4 + this.textRenderer.getWidth(s.хвост)) * s.шире);
      }

      if (s.хвост2 != null && s.шире2 > (double)0.0F) {
         w += (int)Math.round((double)(this.textRenderer.getWidth(s.хвост2) + 4 + FightScreen.КАРТИНКА_Ш) * s.шире2);
      }

      return w;
   }

   private void текст(DrawContext g, String s, int x, int y, int argb) {
      if (argb >>> 24 >= 4) {
         g.drawText(this.textRenderer, s, x, y, argb, true);
      }

   }

   @Environment(EnvType.CLIENT)
   private static final class Ход {
      int цель;
      double от;
      double v;
      long t0 = -1L;
      boolean идёт;
   }
}
