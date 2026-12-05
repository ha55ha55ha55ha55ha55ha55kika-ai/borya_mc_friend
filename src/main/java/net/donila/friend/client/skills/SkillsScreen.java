package net.donila.friend.client.skills;

import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Eyes;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class SkillsScreen extends Screen {
   private static final int R1 = 15;
   private static final int S = 48;
   private static final int C = 24;
   private static final int РОСТ = 33;
   private static final int СГЛАЖ = 3;
   private static final Identifier КНОПКА = Identifier.ofVanilla("widget/button");
   private static final Identifier КНОПКА_НАД = Identifier.ofVanilla("widget/button_highlighted");
   private static final Identifier КНОПКА_НЕЛЬЗЯ = Identifier.ofVanilla("widget/button_disabled");
   private static final float РОСТ_ЗНАЧКА = 0.3F;
   private static final float ВИГЛ_СДВИГ = 1.2F;
   private static final double ВИГЛ_ПОВОРОТ = Math.toRadians((double)6.0F);
   private static final int ПОЛЕ = 8;
   private static final float[] ЗОЛОТОЙ_БЛЕСК = new float[]{1.25F, 1.05F, 0.5F};
   public static KeyBinding клавиша;
   private static boolean ждётОтпускания;
   private boolean клавишаОтпущена;
   public static volatile boolean шахтуСразу;
   private SkillArt арт;
   private SkillClip клип;
   private SkillUpgrades повышения;
   private SkillOpening появление;
   private final SkillGaze взгляд = new SkillGaze();
   private final Eyes.Кукла кукла = new Eyes.Кукла();
   private long открыт = Long.MIN_VALUE;
   private final Map<String, double[]> сдвиг = new HashMap();
   private final Map<String, SkillHover> наведение = new LinkedHashMap();
   private final Map<String, Boolean> над = new HashMap();
   private int W = 400;
   private int H = 260;
   private int s = 1;
   private double f = (double)1.0F;
   private static final List<List<Точка>> КОЛЬЦА = List.of(кольцо(0), кольцо(1), кольцо(2));
   private static final long МУТНЕЕТ_МС = 300L;
   private SimpleFramebuffer резкий;
   private final Map<String, long[]> тряска = new HashMap();
   private final Map<String, Boolean> надЗапертой = new HashMap();
   private final Map<String, SkillArt.Картинка> мордочки = new HashMap();
   private SkillArt.Текстура живаяТ;
   private SkillArt.Текстура живаяК;
   private String живаяКлюч;
   private double значокДx;
   private double значокДy;
   private final Map<String, SkillArt.Текстура> трещины = new HashMap();
   private final Map<String, SkillArt.Текстура> трещиныКруга = new HashMap();
   private final Map<String, String> трещиныКлюч = new HashMap();
   private int[] текстураБлеска;
   private final Map<String, boolean[]> маски = new HashMap();
   private final Map<String, SkillArt.Текстура> блески = new HashMap();
   private final int[] пикселиБлеска = new int[1024];
   private int размерБлеска = 128;
   private static final Identifier ЗАМОК = Identifier.ofVanilla("container/cartography_table/locked");
   private static final long ЛОМКА_МС = 900L;
   private final Map<String, SkillArt.Картинка> тусклые = new HashMap();
   private static final List<double[]> ОСКОЛКИ_ЗАМКА = new ArrayList();
   private static final List<double[]> ИСКРЫ_ЗАМКА = new ArrayList();
   private static final String[] ЗАМОК_КЛЕТКИ = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};
   private BoryaEntity боря;
   private SimpleFramebuffer слой;
   private boolean позади;

   public SkillsScreen() {
      super(Text.translatable("screen.mcfriend.skills"));
      this.клавишаОтпущена = клавиша == null || !клавиша.isPressed();
   }

   private static boolean клавишаНажата(MinecraftClient игра) {
      if (клавиша == null) {
         return false;
      } else {
         InputUtil.Key к = InputUtil.fromTranslationKey(клавиша.getBoundKeyTranslationKey());
         return к.getCategory() == Type.field_1668 && к.getCode() >= 0 && InputUtil.isKeyPressed(игра.getWindow().getHandle(), к.getCode());
      }
   }

   public void шахтуЕслиМожно() {
      if (шахтуСразу && this.client != null && this.client.currentScreen == this && this.появление != null && this.появление.встали(Util.getMeasuringTimeMs()) && !this.заперто()) {
         шахтуСразу = false;
         this.позади = true;
         this.client.setScreen(new MineScreen(this));
      }
   }

   public static boolean можноОткрыть(MinecraftClient игра) {
      if (ждётОтпускания && !клавишаНажата(игра)) {
         ждётОтпускания = false;
      }

      return !ждётОтпускания;
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (клавиша != null && клавиша.matchesKey(keyCode, scanCode)) {
         if (this.клавишаОтпущена && !this.заперто()) {
            ждётОтпускания = true;
            this.close();
         }

         return true;
      } else {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
      if (клавиша != null && клавиша.matchesKey(keyCode, scanCode)) {
         this.клавишаОтпущена = true;
      }

      return super.keyReleased(keyCode, scanCode, modifiers);
   }

   public boolean shouldPause() {
      return this.повышения != null && this.повышения.занят();
   }

   public boolean shouldCloseOnEsc() {
      return !this.заперто();
   }

   private boolean заперто() {
      return this.повышения != null && this.повышения.занят();
   }

   protected void init() {
      if (this.арт == null) {
         this.арт = new SkillArt();
         this.клип = SkillClip.загрузить(this.client.getResourceManager());

         for(SkillBranches.Ветка в : SkillBranches.ВСЕ) {
            this.наведение.put(в.id(), new SkillHover(в));
         }

         this.повышения = new SkillUpgrades(this.наведение.values());
         this.появление = new SkillOpening(SkillBranches.ВСЕ);
         this.заготовить();
      }

   }

   private void заготовить() {
      for(SkillBranches.Ветка в : SkillBranches.ВСЕ) {
         for(int ступень = SkillTiers.показано(в.id()); ступень <= SkillTiers.ступень(в.id()); ++ступень) {
            SkillBranches.Ступень с = (SkillBranches.Ступень)в.ступени().get(ступень - 1);
            String var10000 = в.id();
            String ключ = var10000 + ступень;
            SkillArt.Картинка к = this.картинкаЗначка(с, ступень);
            this.значокПоТочкам(ключ, к);
            this.значокКрупно(ключ, к);

            for(SkillBranches.Доля д : с.лут()) {
               if (!д.что().equals("шерсть")) {
                  this.предмет(д.что());
               }
            }

            if (в.id().equals("borya") && ступень >= 2) {
               this.ошейник(ступень);
            }
         }
      }

      if (SkillTiers.ступень("borya") > SkillTiers.показано("borya")) {
         this.значокКрупно("borya1", this.мордочка(1, false));
      }

      for(int i = 0; i < 10; ++i) {
         this.стадия(i);
      }

      this.белая();
      this.вспышка();
      this.предмет("poisonous_potato");

      for(String шерсть : new String[]{"white_wool", "light_gray_wool", "gray_wool", "black_wool", "brown_wool", "pink_wool"}) {
         this.кубик(шерсть);
      }

      if (this.клип != null) {
         for(int i = 0; i < this.клип.кадров; ++i) {
            if (this.клип.эффект[i]) {
               this.слеш(i);
            }
         }
      }

      this.частицаИгры("heart");
      this.частицаИгры("critical_hit");
   }

   private SkillArt.Текстура предмет(String имя) {
      return this.арт.текстура("пр_" + имя, this.арт.картинка(Identifier.ofVanilla("textures/item/" + имя + ".png")), 1, 0, false);
   }

   private SkillArt.Текстура кубик(String имя) {
      return this.арт.текстура("куб_" + имя, this.арт.картинка(McFriend.id("textures/gui/skills/cube_" + имя + ".png")), 1, 0, true);
   }

   private SkillArt.Текстура слеш(int i) {
      return this.арт.текстура("slash_" + i, this.арт.картинка(McFriend.id("textures/gui/skills/slash_" + i + ".png")), 1, 0, true);
   }

   private SkillArt.Картинка стадия(int i) {
      return this.арт.картинка(Identifier.ofVanilla("textures/block/destroy_stage_" + i + ".png"));
   }

   private SkillArt.Текстура белая() {
      return this.арт.текстура("белая", new SkillArt.Картинка(1, 1, new int[]{-1}), 1, 0, false);
   }

   private SkillArt.Текстура вспышка() {
      return this.арт.текстура("вспышка", SkillArt.круг(64), 1, 2, true);
   }

   private SkillArt.Текстура ошейник(int ступень) {
      return this.арт.текстура("ошейник" + ступень, this.мордочка(ступень, true), 2, 8, true);
   }

   private SkillArt.Текстура частицаИгры(String имя) {
      return this.арт.текстура("ч_" + имя, this.арт.картинка(Identifier.ofVanilla("textures/particle/" + имя + ".png")), 1, 0, false);
   }

   private void масштаб() {
      Window окно = this.client.getWindow();
      int PW = окно.getFramebufferWidth();
      int PH = окно.getFramebufferHeight();

      int s;
      for(s = 1; PW / (s + 1) >= 420 && PH / (s + 1) >= 300; ++s) {
      }

      this.s = s;
      this.W = PW / s;
      this.H = PH / s;
      this.f = (double)s / окно.getScaleFactor();
   }

   private double[] мышь() {
      if (this.позади) {
         return new double[]{(double)-10000.0F, (double)-10000.0F};
      } else {
         Window окно = this.client.getWindow();
         double px = this.client.mouse.getX() * (double)окно.getFramebufferWidth() / (double)Math.max(1, окно.getWidth());
         double py = this.client.mouse.getY() * (double)окно.getFramebufferHeight() / (double)Math.max(1, окно.getHeight());
         return new double[]{Math.floor(px / (double)this.s), Math.floor(py / (double)this.s)};
      }
   }

   private float поТочкам(double v) {
      return (float)(Math.floor(v * (double)this.s + (double)0.5F) / (double)this.s);
   }

   private Раскладка раскладка() {
      double yT = (double)46.0F;
      double yB = (double)(this.H - 63);
      double cx = Math.floor((double)this.W / (double)2.0F);
      double cy = (yT + yB) / (double)2.0F;
      double ry = Math.min((yB - yT) / (double)2.0F, (Math.floor((double)this.W / (double)2.0F) - (double)58.0F) / Math.sin((Math.PI / 3D)));
      double rx = ry;
      double сверху = cy - ry + (double)15.0F + (double)16.0F;
      double снизу = cy + ry - (double)15.0F - (double)8.0F;
      double K = Math.max((double)1.5F, Math.min((снизу - сверху) / (double)33.0F, (ry * Math.sin((Math.PI / 3D)) - (double)15.0F - (double)12.0F) / (double)7.0F));
      int footY = (int)Math.round((сверху + снизу) / (double)2.0F + (double)16.0F * K);
      List<Место> места = new ArrayList();

      for(SkillBranches.Ветка в : SkillBranches.ВСЕ) {
         double a = Math.toRadians((double)в.угол());
         места.add(new Место(в, (int)Math.round(cx + rx * Math.sin(a)), (int)Math.round(cy - ry * Math.cos(a))));
      }

      return new Раскладка(K, (int)cx, footY, места);
   }

   private boolean надВеткой(Место м, SkillHover h, double мx, double мy) {
      int з = h.былНад ? 3 : 0;
      double пол = Math.max((double)this.textRenderer.getWidth(м.ветка().название()) / (double)2.0F + (double)2.0F, (double)10.5F) + (double)з;
      return Math.hypot(мx - (double)м.x(), мy - (double)м.y()) <= (double)(19 + з) || Math.abs(мx - (double)м.x()) <= пол && мy >= (double)м.y() && мy <= (double)(м.y() + 15 + 16 + з);
   }

   private static List<Точка> кольцо(int рост) {
      Круг обводка = new Круг((double)15.5F + (double)рост);
      Круг край = new Круг((double)(18 + рост));
      List<Точка> список = new ArrayList();

      for(int py = 0; py < 48; ++py) {
         for(int px = 0; px < 48; ++px) {
            boolean наКраю = край.на(px, py);
            boolean шкала = край.внутри(px, py) && !обводка.на(px, py) && !обводка.внутри(px, py);
            if (наКраю || шкала) {
               double угол = Math.atan2((double)px + (double)0.5F - (double)24.0F, -((double)py + (double)0.5F - (double)24.0F));
               if (угол < (double)0.0F) {
                  угол += (Math.PI * 2D);
               }

               список.add(new Точка(px, py, (float)(угол / (Math.PI * 2D)), наКраю));
            }
         }
      }

      return список;
   }

   public void renderBackground(DrawContext g, int mouseX, int mouseY, float partialTick) {
      double q = this.открыт == Long.MIN_VALUE ? (double)1.0F : SkillHover.плавно(Math.max((double)0.0F, Math.min((double)1.0F, (double)(Util.getMeasuringTimeMs() - this.открыт) / (double)300.0F)));
      if (!(q >= (double)1.0F) && this.client.world != null) {
         Framebuffer мир = this.client.getFramebuffer();
         if (this.резкий == null || this.резкий.textureWidth != мир.textureWidth || this.резкий.textureHeight != мир.textureHeight) {
            if (this.резкий != null) {
               this.резкий.delete();
            }

            this.резкий = new SimpleFramebuffer(мир.textureWidth, мир.textureHeight, false, MinecraftClient.IS_SYSTEM_MAC);
         }

         g.draw();
         GlStateManager._glBindFramebuffer(36008, мир.fbo);
         GlStateManager._glBindFramebuffer(36009, this.резкий.fbo);
         GlStateManager._glBlitFrameBuffer(0, 0, мир.textureWidth, мир.textureHeight, 0, 0, мир.textureWidth, мир.textureHeight, 16384, 9728);
         this.резкий.beginWrite(false);
         RenderSystem.colorMask(false, false, false, true);
         RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
         RenderSystem.clear(16384, MinecraftClient.IS_SYSTEM_MAC);
         RenderSystem.colorMask(true, true, true, true);
         this.client.gameRenderer.renderBlur(partialTick);
         мир.beginWrite(false);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
         RenderSystem.setShaderTexture(0, this.резкий.getColorAttachment());
         Matrix4f м = g.getMatrices().peek().getPositionMatrix();
         float a = (float)((double)1.0F - q);
         BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE_COLOR);
         bb.vertex(м, 0.0F, 0.0F, 0.0F).texture(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a);
         bb.vertex(м, 0.0F, (float)this.height, 0.0F).texture(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a);
         bb.vertex(м, (float)this.width, (float)this.height, 0.0F).texture(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a);
         bb.vertex(м, (float)this.width, 0.0F, 0.0F).texture(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a);
         BufferRenderer.drawWithGlobalProgram(bb.end());
         g.setShaderColor(1.0F, 1.0F, 1.0F, (float)q);
         this.renderDarkening(g);
         g.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      } else {
         if (this.резкий != null) {
            this.резкий.delete();
            this.резкий = null;
         }

         super.renderBackground(g, mouseX, mouseY, partialTick);
      }
   }

   public void render(DrawContext g, int mouseX, int mouseY, float partialTick) {
      long now = Util.getMeasuringTimeMs();
      if (this.открыт == Long.MIN_VALUE) {
         this.открыт = now;
      }

      this.renderBackground(g, mouseX, mouseY, partialTick);
      this.масштаб();
      Раскладка L = this.раскладка();
      double[] мышь = this.мышь();
      this.появление.кадр(now);
      double ростБори = this.появление.боря(now);

      for(Место м : L.места()) {
         this.сдвиг.put(м.ветка().id(), this.появление.кружок(м.ветка().id(), now, (double)м.x(), (double)м.y(), (double)L.cx(), (double)L.footY(), L.K() * ростБори, this.взгляд.тело()));
      }

      if (!this.позади) {
         this.повышения.кадр(now, this::старыйЗначок);
      }

      this.замокБоя(now);

      for(Место м : L.места()) {
         SkillHover h = (SkillHover)this.наведение.get(м.ветка().id());
         boolean над = !this.скрыт(м) && this.надВеткой(м, h, мышь[0], мышь[1]);
         if (заперта(м.ветка().id())) {
            if (над && !Boolean.TRUE.equals(this.надЗапертой.get(м.ветка().id()))) {
               h.дёрг = now;
               SkillSounds.звук(SoundEvents.field_14731, 0.35, (double)1.0F);
            }

            this.надЗапертой.put(м.ветка().id(), над);
            над = false;
         }

         this.над.put(м.ветка().id(), над);
         h.кадр(над, now, this.клип);
      }

      this.взгляд.кадр(now, мышь[0], мышь[1], (double)L.cx(), (double)L.footY(), L.K(), this.наведение.values(), this.кукла);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.scale((float)this.f, (float)this.f, 1.0F);
      int свет = (int)Math.round((double)46.0F * L.K());
      g.drawGuiTexture(McFriend.id("skills/glow"), L.cx() - свет, (int)Math.round((double)L.footY() - (double)14.0F * L.K()) - свет, 2 * свет, 2 * свет);
      int тw = (int)Math.round((double)20.0F * L.K() * ростБори);
      int тh = Math.max(2, (int)Math.round(4.4 * L.K() * ростБори));
      if (тw >= 2) {
         g.drawGuiTexture(McFriend.id("skills/shadow"), L.cx() - тw / 2, L.footY() - тh / 2, тw, тh);
      }

      for(Место м : L.места()) {
         this.частицы(pose, м, now);
      }

      for(Место м : L.места()) {
         this.кружок(g, м, now);
      }

      g.draw();

      for(Место м : L.места()) {
         this.значок(pose, м, now, мышь);
      }

      for(Место м : L.места()) {
         this.замокНаКружке(g, м, now);
      }

      for(Место м : L.места()) {
         this.сердцаИЗвёзды(pose, м, now);
      }

      pose.push();
      pose.translate(0.0F, 0.0F, 300.0F);

      for(Место м : L.места()) {
         this.надписи(g, м, now);
      }

      g.drawCenteredTextWithShadow(this.textRenderer, this.title, this.W / 2, 6, 16777215);
      int bx = (this.W - 200) / 2;
      int by = this.H - 27;
      boolean наКнопке = мышь[0] >= (double)bx && мышь[0] < (double)(bx + 200) && мышь[1] >= (double)by && мышь[1] < (double)(by + 20);
      boolean заперто = this.заперто();
      g.drawGuiTexture(заперто ? КНОПКА_НЕЛЬЗЯ : (наКнопке ? КНОПКА_НАД : КНОПКА), bx, by, 200, 20);
      g.drawCenteredTextWithShadow(this.textRenderer, ScreenTexts.DONE, bx + 100, by + 6, заперто ? 10526880 : 16777215);
      pose.pop();
      pose.pop();
      this.боря(g, L, ростБори);
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   public boolean mouseClicked(double mouseX, double mouseY, int кнопка) {
      if (кнопка == 0) {
         this.масштаб();
         double[] мышь = this.мышь();
         int bx = (this.W - 200) / 2;
         int by = this.H - 27;
         if (мышь[0] >= (double)bx && мышь[0] < (double)(bx + 200) && мышь[1] >= (double)by && мышь[1] < (double)(by + 20)) {
            if (this.заперто()) {
               return true;
            }

            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.field_15015, 1.0F));
            this.close();
            return true;
         }

         if (!this.заперто()) {
            if (Boolean.TRUE.equals(this.над.get("fight")) && OpenSkills.бой() && !this.тёмный((SkillHover)this.наведение.get("fight"))) {
               this.позади = true;
               this.client.setScreen(new FightScreen(this));
               return true;
            }

            if (Boolean.TRUE.equals(this.над.get("mine")) && !заперта("mine") && !this.тёмный((SkillHover)this.наведение.get("mine"))) {
               this.позади = true;
               this.client.setScreen(new MineScreen(this));
               return true;
            }

            Branches.Ветка окно = Boolean.TRUE.equals(this.над.get("borya")) ? Branches.БОРЯ : null;
            if (окно != null) {
               this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.field_15015, 1.0F));
               this.client.setScreen(new BranchScreen(this, окно));
               return true;
            }
         }
      }

      return super.mouseClicked(mouseX, mouseY, кнопка);
   }

   private long[] тряска(SkillHover h, long now) {
      long[] т = (long[])this.тряска.computeIfAbsent(h.ветка.id(), (k) -> new long[3]);
      if (now >= h.тряскаДо) {
         т[0] = т[1] = 0L;
      } else if (now >= т[2] || т[2] - now > 17L) {
         т[0] = (long)Math.round(SkillSounds.случ((double)-1.0F, (double)1.0F));
         т[1] = (long)Math.round(SkillSounds.случ((double)-1.0F, (double)1.0F));
         т[2] = now + 17L;
      }

      return т;
   }

   private boolean скрыт(Место м) {
      double[] д = (double[])this.сдвиг.get(м.ветка().id());
      return д != null && д[2] != (double)0.0F;
   }

   private void кружок(DrawContext g, Место м, long now) {
      if (!this.скрыт(м)) {
         double[] д = (double[])this.сдвиг.get(м.ветка().id());
         g.getMatrices().push();
         g.getMatrices().translate(this.поТочкам((double)м.x() + д[0]) - (float)м.x(), this.поТочкам((double)м.y() + д[1]) - (float)м.y(), 0.0F);
         this.кружокНаМесте(g, м, now);
         g.getMatrices().pop();
      }
   }

   private void кружокНаМесте(DrawContext g, Место м, long now) {
      SkillBranches.Ветка в = м.ветка();
      SkillHover h = (SkillHover)this.наведение.get(в.id());
      boolean над = (Boolean)this.над.get(в.id());
      int рост = h.рост(над);
      long[] т = this.тряска(h, now);
      int x0 = м.x() - 24 + (int)т[0];
      int y0 = м.y() - 24 + (int)т[1];

      for(Точка т2 : (List)КОЛЬЦА.get(рост)) {
         int цвет = т2.край() ? (над ? -1 : -1728053248) : (т2.доля() < опыт(в) ? -16777216 | в.цвет() : 1795162112);
         g.fill(x0 + т2.x(), y0 + т2.y(), x0 + т2.x() + 1, y0 + т2.y() + 1, цвет);
      }

      boolean тёмный = this.тёмный(h);
      String var10000 = в.id();
      String медальон = var10000 + "_" + h.видимая() + "_" + рост;
      if (!тёмный && !this.ломка(h, now)) {
         g.drawGuiTexture(McFriend.id("skills/" + медальон), x0, y0, 48, 48);
      } else {
         this.медальонБоя(g, медальон, x0, y0, тёмный, поп(h, now), бел(h, now));
      }

      if (h.пов != null && !h.пов.разбит && now - h.пов.t0 < 690L) {
         SkillArt.Текстура тр = this.трещиныКруга(в.id(), h.пов.старая, рост, стадияТрещин(now - h.пов.t0));
         if (тр != null) {
            SkillArt.квадУмножить(g.getMatrices().peek().getPositionMatrix(), тр, (float)x0, (float)y0, (float)(x0 + 48), (float)(y0 + 48));
         }
      }

      g.drawCenteredTextWithShadow(this.textRenderer, в.название(), м.x(), м.y() + 15 + 7, над ? 16777045 : (тёмный ? 9079434 : 16777215));
      if (заперта(в.id()) && Boolean.TRUE.equals(this.надЗапертой.get(в.id()))) {
         g.drawCenteredTextWithShadow(this.textRenderer, "Откроется позже", м.x(), м.y() + 15 + 18, 11184810);
      }

   }

   private void надписи(DrawContext g, Место м, long now) {
      if (!this.скрыт(м)) {
         double[] д = (double[])this.сдвиг.get(м.ветка().id());
         g.getMatrices().push();
         g.getMatrices().translate(this.поТочкам((double)м.x() + д[0]) - (float)м.x(), this.поТочкам((double)м.y() + д[1]) - (float)м.y(), 0.0F);
         this.надписиНаМесте(g, м, now);
         g.getMatrices().pop();
      }
   }

   private void надписиНаМесте(DrawContext g, Место м, long now) {
      SkillBranches.Ветка в = м.ветка();
      SkillHover h = (SkillHover)this.наведение.get(в.id());
      if (!заперта(в.id())) {
         String ls = String.valueOf(уровень(в));
         int bw = this.textRenderer.getWidth(ls) + 5;
         int bx = м.x() + 5;
         int by = м.y() + 6;
         g.fill(bx - 1, by - 1, bx + bw + 1, by + 11, -16777216 | в.цвет());
         g.fill(bx, by, bx + bw, by + 10, -15987698);
         g.drawText(this.textRenderer, ls, bx + 3, by + 1, 8453920, true);
         if (очки(в) > 0) {
            int прыг = Math.sin((double)now / (double)260.0F) > (double)0.0F ? -1 : 0;
            g.drawGuiTexture(McFriend.id("skills/plus"), м.x() - 4, м.y() - 15 - 13 - h.рост((Boolean)this.над.get(в.id())) + прыг, 8, 8);
         }

      }
   }

   static boolean заперта(String id) {
      boolean var10000;
      switch (id) {
         case "mine":
            var10000 = !OpenSkills.шахта();
            break;
         case "herd":
         case "garden":
         case "friend":
            var10000 = true;
            break;
         default:
            var10000 = false;
      }

      return var10000;
   }

   private static int уровень(SkillBranches.Ветка в) {
      int var10000;
      switch (в.id()) {
         case "fight" -> var10000 = FightProgress.уровень();
         case "mine" -> var10000 = MineProgress.уровень();
         case "borya" -> var10000 = BoryaProgress.заработано();
         default -> var10000 = 0;
      }

      return var10000;
   }

   private static float опыт(SkillBranches.Ветка в) {
      float var10000;
      switch (в.id()) {
         case "fight" -> var10000 = FightProgress.доля();
         case "mine" -> var10000 = MineProgress.доля();
         case "borya" -> var10000 = BoryaProgress.доля();
         default -> var10000 = 0.0F;
      }

      return var10000;
   }

   private static int очки(SkillBranches.Ветка в) {
      int var10000;
      switch (в.id()) {
         case "fight" -> var10000 = FightProgress.очки();
         case "mine" -> var10000 = MineProgress.очки();
         case "borya" -> var10000 = BoryaProgress.очки();
         default -> var10000 = 0;
      }

      return var10000;
   }

   private SkillArt.Картинка картинкаЗначка(SkillBranches.Ступень с, int ступень) {
      if (!с.спрайт()) {
         return this.арт.картинка(Identifier.ofVanilla("textures/item/" + с.текстура() + ".png"));
      } else {
         return с.значок().startsWith("face_") ? this.мордочка(ступень, false) : this.арт.картинка(McFriend.id("textures/gui/sprites/skills/" + с.значок() + ".png"));
      }
   }

   private SkillArt.Картинка мордочка(int ступень, boolean толькоОшейник) {
      return (SkillArt.Картинка)this.мордочки.computeIfAbsent(ступень + (толькоОшейник ? "о" : ""), (k) -> {
         SkillArt.Картинка шкура = this.арт.картинка(McFriend.id("textures/entity/borya2.png"));
         return шкура == null ? null : new SkillArt.Картинка(64, 64, BoryaFace.нарисовать(шкура.p(), шкура.w(), ступень, new double[2][2], (double)0.0F, толькоОшейник));
      });
   }

   private SkillArt.Текстура значокПоТочкам(String ключ, SkillArt.Картинка к) {
      return к == null ? null : this.арт.текстура(ключ + "|т", к, 1, 0, false);
   }

   private SkillArt.Текстура значокКрупно(String ключ, SkillArt.Картинка к) {
      return к == null ? null : this.арт.текстура(ключ + "|к", к, Math.max(1, 128 / к.w()), 8, true);
   }

   private void значок(MatrixStack pose, Место м, long now, double[] мышь) {
      if (!this.скрыт(м)) {
         double[] д = (double[])this.сдвиг.get(м.ветка().id());
         this.значокДx = д[0];
         this.значокДy = д[1];
         pose.push();
         pose.translate((float)д[0], (float)д[1], 0.0F);
         double поп = поп((SkillHover)this.наведение.get(м.ветка().id()), now);
         if (поп != (double)1.0F) {
            pose.translate((float)м.x(), (float)м.y(), 0.0F);
            pose.scale((float)поп, (float)поп, 1.0F);
            pose.translate((float)(-м.x()), (float)(-м.y()), 0.0F);
         }

         this.значокНаМесте(pose, м, now, мышь);
         pose.pop();
      }
   }

   private void значокНаМесте(MatrixStack pose, Место м, long now, double[] мышь) {
      SkillBranches.Ветка в = м.ветка();
      SkillHover h = (SkillHover)this.наведение.get(в.id());
      boolean над = (Boolean)this.над.get(в.id());
      int ступень = h.видимая();
      SkillBranches.Ступень с = (SkillBranches.Ступень)в.ступени().get(ступень - 1);
      double f = h.f(над);
      SkillHover.Повышение пов = h.пов;
      long tп = пов == null ? 2305843009213693951L : now - пов.t0;
      if (h.бой && this.клип != null && пов == null && this.мечКлипом(pose, м, h, с, ступень, над, now)) {
         this.осколкиИВспышка(pose, м, h, now);
      } else {
         boolean трещит = пов != null && tп < 690L;
         double появ = пов != null && !трещит ? Math.min((double)1.0F, (double)(tп - 690L) / (double)420.0F) : (double)1.0F;
         boolean мордаПов = h.мордочка && пов != null && (трещит || появ < (double)1.0F);
         double мас = мордаПов ? (трещит ? (double)1.0F : (double)1.0F - (double)0.25F * Math.pow((double)1.0F - появ, (double)3.0F) + 0.3 * Math.sin(Math.PI * появ) * ((double)1.0F - появ)) : (появ < (double)1.0F ? Math.max((double)0.0F, SkillHover.сПерелётом(появ)) : (double)1.0F);
         double дрожь = трещит ? 1.6 * (double)tп / (double)690.0F : (double)0.0F;
         double векоПов = !мордаПов ? (double)0.0F : (трещит ? 0.6 * SkillHover.плавно((double)tп / (double)690.0F) : (появ < 0.3 ? (double)1.0F : (double)0.0F));
         double sx0 = (double)с.dx();
         double sy0 = (double)с.dy();
         if (мордаПов && !трещит) {
            SkillBranches.Ступень было = (SkillBranches.Ступень)в.ступени().get(пов.старая - 1);
            double q = SkillHover.плавно(появ);
            sx0 = (double)было.dx() + (sx0 - (double)было.dx()) * q;
            sy0 = (double)было.dy() + (sy0 - (double)было.dy()) * q;
         }

         double sx = дрожь > (double)0.0F ? sx0 + (double)SkillSounds.случ(-дрожь, дрожь) : sx0;
         double sy = дрожь > (double)0.0F ? sy0 + (double)SkillSounds.случ(-дрожь, дрожь) : sy0;
         double пр = h.протяжка(над, now);
         double бт = h.биение(над, now);
         double кк = ((double)1.0F + h.н.протяжка() * пр) * ((double)1.0F + 0.16 * бт);
         double cx = (double)м.x() + sx;
         double cy = (double)м.y() + sy - (double)1.5F * f + (double)1.5F * пр;
         double z = (double)32.0F * ((double)1.0F + (double)0.3F * f) * мас * кк;
         double zт = (double)32.0F * ((double)1.0F + 0.1 * f) * мас;
         double сдв = (double)2.0F + (double)2.0F * f;
         double сек = (double)now / (double)1000.0F * h.н.скоростьВигла();
         double сила = h.н.силаВигла() * f;
         double wx = (double)1.2F * сила * SkillHover.шум(сек, 1.37);
         double wy = (double)1.2F * сила * SkillHover.шум(сек, 2.71);
         double dt = h.значокБыло == Long.MIN_VALUE ? (double)0.0F : (double)Math.min(100L, now - h.значокБыло);
         h.значокБыло = now;
         h.уголКирки = над ? h.уголУдара(now) : h.уголКирки * Math.pow(0.8, dt * (double)60.0F / (double)1000.0F);
         double wr = ВИГЛ_ПОВОРОТ * сила * SkillHover.шум(сек, 5.19) + h.уголКирки;
         double р = (double)1.0F + (double)0.3F * f;
         double ox = !h.удар && !h.бой ? (double)0.0F : (double)-10.0F * р;
         double oy = !h.удар && !h.бой ? (double)0.0F : (double)13.0F * р;
         boolean гладко = f > 0.001 || Math.abs(h.уголКирки) > 0.001 || бт > 0.001 || пов != null;
         SkillArt.Текстура т;
         SkillArt.Текстура тк;
         SkillArt.Текстура тень;
         if (трещит && !мордаПов) {
            SkillBranches.Ступень было = (SkillBranches.Ступень)в.ступени().get(пов.старая - 1);
            SkillArt.Картинка старый = this.картинкаЗначка(было, пов.старая);
            т = тк = this.трещиныЗначка(в.id(), в.id() + пов.старая, старый, стадияТрещин(tп));
            тень = this.значокКрупно(в.id() + пов.старая, старый);
         } else if (h.мордочка) {
            int лицо = мордаПов ? 1 : ступень;
            double веко = Math.max(h.живаяМордочка(над, мышь[0], мышь[1], (double)м.x() + this.значокДx + sx, (double)м.y() + this.значокДy + sy, f, now), векоПов);
            boolean живая = веко != (double)0.0F || h.мзр[0][0] != (double)0.0F || h.мзр[0][1] != (double)0.0F || h.мзр[1][0] != (double)0.0F || h.мзр[1][1] != (double)0.0F;
            if (живая && this.живаяМордочка(лицо, h.мзр, веко)) {
               т = this.живаяТ;
               тк = this.живаяК;
            } else {
               т = this.значокПоТочкам("borya" + лицо, this.мордочка(лицо, false));
               тк = this.значокКрупно("borya" + лицо, this.мордочка(лицо, false));
            }

            тень = this.значокКрупно("borya" + лицо, this.мордочка(лицо, false));
         } else {
            boolean тёмный = this.тёмный(h);
            String var10000 = в.id();
            String ключ = var10000 + ступень + (тёмный ? "|тёмный" : "");
            SkillArt.Картинка к = тёмный ? this.тёмныйЗначок(с, ступень) : this.картинкаЗначка(с, ступень);
            т = this.значокПоТочкам(ключ, к);
            тк = тень = this.значокКрупно(ключ, к);
         }

         if (т != null && тк != null && тень != null) {
            if (!гладко) {
               float X = this.поТочкам(cx);
               float Y = this.поТочкам(cy);
               float Xт = this.поТочкам((double)м.x() + sx + (double)2.0F);
               float Yт = this.поТочкам((double)м.y() + sy + (double)2.0F);
               Matrix4f база = pose.peek().getPositionMatrix();
               SkillArt.квад(база, т, Xт - 16.0F, Yт - 16.0F, Xт + 16.0F, Yт + 16.0F, 0.0F, 0.0F, 0.0F, 0.6F, false);
               SkillArt.квад(база, т, X - 16.0F, Y - 16.0F, X + 16.0F, Y + 16.0F, 1.0F, 1.0F, 1.0F, 1.0F, false);
               if (с.блеск() && !this.тёмный(h)) {
                  this.блеск(база, h, с, ступень, X - 16.0F, Y - 16.0F, X + 16.0F, Y + 16.0F, now);
               }

               this.осколкиИВспышка(pose, м, h, now);
            } else {
               float тн = (float)(0.6 - 0.15 * f);
               this.повёрнутый(pose, тень, (double)м.x() + sx + wx + сдв, (double)м.y() + sy + wy + сдв, zт, wr, ox * zт / Math.max(z, 1.0E-6), oy * zт / Math.max(z, 1.0E-6), 0.0F, 0.0F, 0.0F, тн);
               double X = cx + wx;
               double Y = cy + wy;
               if (z > (double)0.0F) {
                  this.повёрнутый(pose, тк, X, Y, z, wr, ox, oy, 1.0F, 1.0F, 1.0F, 1.0F);
                  if (мордаПов) {
                     this.ошейникПовышения(pose, h, tп, X, Y, z, wr);
                  } else if (с.блеск() && !трещит && !this.тёмный(h)) {
                     pose.push();
                     pose.translate((float)(X + ox), (float)(Y + oy), 0.0F);
                     pose.multiply(RotationAxis.POSITIVE_Z.rotation((float)wr));
                     this.блеск(pose.peek().getPositionMatrix(), h, с, ступень, (float)(-z / (double)2.0F - ox), (float)(-z / (double)2.0F - oy), (float)(z / (double)2.0F - ox), (float)(z / (double)2.0F - oy), now);
                     pose.pop();
                  }
               }

               this.осколкиИВспышка(pose, м, h, now);
            }
         }
      }
   }

   private static int стадияТрещин(long tп) {
      return (int)Math.max((double)0.0F, Math.min((double)9.0F, Math.floor((double)10.0F * (double)tп / (double)690.0F)));
   }

   private SkillArt.Картинка старыйЗначок(SkillHover h) {
      int старая = h.пов.старая;
      return h.мордочка ? this.мордочка(старая, true) : this.картинкаЗначка((SkillBranches.Ступень)h.ветка.ступени().get(старая - 1), старая);
   }

   private SkillArt.Текстура трещиныЗначка(String id, String ключ, SkillArt.Картинка значок, int стадия) {
      SkillArt.Картинка ст = this.стадия(стадия);
      if (значок != null && ст != null) {
         String к = ключ + "|" + стадия;
         SkillArt.Текстура т = (SkillArt.Текстура)this.трещины.get(id);
         int крупно = Math.max(1, 128 / значок.w());
         if (т == null) {
            т = this.арт.новая(SkillArt.трещины(значок, ст), крупно, 8, true);
            this.трещины.put(id, т);
         } else if (!к.equals(this.трещиныКлюч.get("з" + id))) {
            this.арт.залить(т, SkillArt.трещины(значок, ст), крупно, 8, true);
         }

         this.трещиныКлюч.put("з" + id, к);
         return т;
      } else {
         return null;
      }
   }

   private SkillArt.Текстура трещиныКруга(String id, int старая, int рост, int стадия) {
      SkillArt.Картинка ст = this.стадия(стадия);
      SkillArt.Картинка медальон = this.арт.картинка(McFriend.id("textures/gui/sprites/skills/" + id + "_" + старая + "_" + рост + ".png"));
      if (ст != null && медальон != null) {
         String к = старая + "|" + рост + "|" + стадия;
         SkillArt.Текстура т = (SkillArt.Текстура)this.трещиныКруга.get(id);
         if (т == null) {
            т = this.арт.новая(SkillArt.трещиныКруга(ст, медальон), 1, 0, false);
            this.трещиныКруга.put(id, т);
         } else if (!к.equals(this.трещиныКлюч.get("к" + id))) {
            this.арт.залить(т, SkillArt.трещиныКруга(ст, медальон), 1, 0, false);
         }

         this.трещиныКлюч.put("к" + id, к);
         return т;
      } else {
         return null;
      }
   }

   private void ошейникПовышения(MatrixStack pose, SkillHover h, long tп, double X, double Y, double z, double wr) {
      SkillHover.Повышение п = h.пов;
      double мас = (double)1.0F;
      SkillArt.Текстура т;
      if (tп < 690L) {
         if (п.старая < 2) {
            return;
         }

         т = this.трещиныЗначка("borya", "ошейник" + п.старая, this.мордочка(п.старая, true), стадияТрещин(tп));
      } else {
         т = this.ошейник(п.в);
         мас = Math.max((double)0.0F, SkillHover.сПерелётом(Math.min((double)1.0F, (double)(tп - 690L) / (double)420.0F)));
      }

      if (т != null) {
         double ox = (double)0.0F * z;
         double oy = (double)0.359375F * z;
         pose.push();
         pose.translate((float)X, (float)Y, 0.0F);
         pose.multiply(RotationAxis.POSITIVE_Z.rotation((float)wr));
         pose.translate((float)ox, (float)oy, 0.0F);
         pose.scale((float)мас, (float)мас, 1.0F);
         SkillArt.квад(pose.peek().getPositionMatrix(), т, (float)(-z / (double)2.0F - ox), (float)(-z / (double)2.0F - oy), (float)(z / (double)2.0F - ox), (float)(z / (double)2.0F - oy), 1.0F, 1.0F, 1.0F, 1.0F, false);
         pose.pop();
      }
   }

   private void осколкиИВспышка(MatrixStack pose, Место м, SkillHover h, long now) {
      Matrix4f база = pose.peek().getPositionMatrix();
      if (h.пов != null && h.пов.разбит) {
         double t = (double)(now - h.пов.t0 - 690L);
         SkillArt.Текстура в = this.вспышка();
         if (t >= (double)0.0F && t < (double)260.0F && в != null) {
            float a = (float)(0.8 * ((double)1.0F - t / (double)260.0F));
            float r = 18.5F;
            SkillArt.квад(база, в, (float)м.x() - r, (float)м.y() - r, (float)м.x() + r, (float)м.y() + r, a, a, a, a, false);
         }
      }

      List<double[]> осколки = h.осколкиКадр(now);
      SkillArt.Текстура белая = осколки.isEmpty() ? null : this.белая();

      for(double[] о : осколки) {
         float a = (float)о[2];
         int c = (int)((long)о[3]);
         float x = this.поТочкам((double)м.x() + о[0]);
         float y = this.поТочкам((double)м.y() + о[1]);
         SkillArt.квад(база, белая, x, y, x + 2.0F, y + 2.0F, (float)(c >> 16 & 255) / 255.0F * a, (float)(c >> 8 & 255) / 255.0F * a, (float)(c & 255) / 255.0F * a, a, false);
      }

   }

   private void повёрнутый(MatrixStack pose, SkillArt.Текстура т, double x, double y, double z, double угол, double ox, double oy, float r, float g, float b, float a) {
      pose.push();
      pose.translate((float)(x + ox), (float)(y + oy), 0.0F);
      pose.multiply(RotationAxis.POSITIVE_Z.rotation((float)угол));
      float h = (float)(z / (double)2.0F);
      SkillArt.квад(pose.peek().getPositionMatrix(), т, (float)((double)(-h) - ox), (float)((double)(-h) - oy), (float)((double)h - ox), (float)((double)h - oy), r * a, g * a, b * a, a, false);
      pose.pop();
   }

   private boolean живаяМордочка(int ступень, double[][] зр, double веко) {
      String ключ = BoryaFace.ключ(ступень, зр, веко);
      if (!ключ.equals(this.живаяКлюч)) {
         SkillArt.Картинка шкура = this.арт.картинка(McFriend.id("textures/entity/borya2.png"));
         if (шкура == null) {
            return false;
         }

         SkillArt.Картинка к = new SkillArt.Картинка(64, 64, BoryaFace.нарисовать(шкура.p(), шкура.w(), ступень, зр, веко, false));
         if (this.живаяТ == null) {
            this.живаяТ = this.арт.новая(к, 1, 0, false);
            this.живаяК = this.арт.новая(к, 2, 8, true);
         } else {
            this.арт.залить(this.живаяТ, к, 1, 0, false);
            this.арт.залить(this.живаяК, к, 2, 8, true);
         }

         this.живаяКлюч = ключ;
      }

      return true;
   }

   private void блеск(Matrix4f м, SkillHover h, SkillBranches.Ступень с, int ступень, float x0, float y0, float x1, float y1, long now) {
      if (this.текстураБлеска == null) {
         SkillArt.Картинка т = this.арт.картинка(Identifier.ofVanilla("textures/misc/enchanted_glint_item.png"));
         if (т == null || т.w() != т.h()) {
            return;
         }

         this.текстураБлеска = SkillArt.подготовитьБлеск(т);
         this.размерБлеска = т.w();
      }

      String var10000 = h.ветка.id();
      String ключ = var10000 + ступень;
      boolean[] маска = (boolean[])this.маски.computeIfAbsent(ключ, (k) -> {
         SkillArt.Картинка к = h.мордочка ? this.мордочка(ступень, true) : this.картинкаЗначка(с, ступень);
         return к == null ? null : SkillArt.маска32(к);
      });
      if (маска != null) {
         SkillArt.блеск(this.текстураБлеска, this.размерБлеска, маска, с.золото() ? ЗОЛОТОЙ_БЛЕСК : null, now, this.пикселиБлеска);
         SkillArt.Картинка кадр = new SkillArt.Картинка(32, 32, this.пикселиБлеска);
         SkillArt.Текстура т = (SkillArt.Текстура)this.блески.get(h.ветка.id());
         if (т == null) {
            т = this.арт.новая(кадр, 1, 0, false);
            this.блески.put(h.ветка.id(), т);
         } else {
            this.арт.залить(т, кадр, 1, 0, false);
         }

         SkillArt.квад(м, т, x0, y0, x1, y1, 1.0F, 1.0F, 1.0F, 1.0F, true);
      }
   }

   private static double[] покойМеча(Место м, SkillBranches.Ступень с) {
      double x = (double)((float)м.x() + с.dx());
      double y = (double)((float)м.y() + с.dy());
      return new double[]{x - (double)16.0F, y - (double)16.0F, x + (double)16.0F, y - (double)16.0F, x - (double)16.0F, y + (double)16.0F};
   }

   private static Matrix4f поУглам(Matrix4f база, double[] т, double dx, double dy) {
      return (new Matrix4f(база)).mul(new Matrix4f((float)(т[2] - т[0]), (float)(т[3] - т[1]), 0.0F, 0.0F, (float)(т[4] - т[0]), (float)(т[5] - т[1]), 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, (float)(т[0] + dx), (float)(т[1] + dy), 0.0F, 1.0F));
   }

   private boolean мечКлипом(MatrixStack pose, Место м, SkillHover h, SkillBranches.Ступень с, int ступень, boolean над, long now) {
      SkillClip к = this.клип;
      SkillHover.МечКадр мк = h.мечКадр(над, now, к, (double)м.x(), (double)м.y(), покойМеча(м, с));
      if (мк == null) {
         return false;
      } else {
         double[] т = мк.т();
         boolean тёмный = this.тёмный(h);
         String var10000 = h.ветка.id();
         String ключ = var10000 + ступень + (тёмный ? "|тёмный" : "");
         SkillArt.Текстура тк = this.значокКрупно(ключ, тёмный ? this.тёмныйЗначок(с, ступень) : this.картинкаЗначка(с, ступень));
         if (тк == null) {
            return false;
         } else {
            double tн = мк.tн();
            double сд = (double)2.0F + (double)2.0F * tн;
            Matrix4f база = pose.peek().getPositionMatrix();
            float тень = (float)((0.6 - 0.15 * tн) * мк.прозр());
            float п = (float)мк.прозр();
            SkillArt.квад(поУглам(база, т, сд, сд), тк, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, тень, false);
            if (к.под) {
               this.эффектКлипа(база, м, h, now);
            }

            Matrix4f мм = поУглам(база, т, (double)0.0F, (double)0.0F);
            SkillArt.квад(мм, тк, 0.0F, 0.0F, 1.0F, 1.0F, п, п, п, п, false);
            if (с.блеск() && !тёмный) {
               this.блеск(мм, h, с, ступень, 0.0F, 0.0F, 1.0F, 1.0F, now);
            }

            return true;
         }
      }
   }

   private void эффектКлипа(Matrix4f база, Место м, SkillHover h, long now) {
      if (h.клипНачало != Long.MIN_VALUE && !h.клипНазад && h.слеш) {
         SkillClip к = this.клип;
         int i = h.кадрКлипа(now, к);
         if (i >= 0 && i < к.кадров && к.эффект[i]) {
            SkillArt.Текстура т = this.слеш(i);
            if (т != null) {
               SkillArt.квад(база, т, (float)м.x() + к.эx, (float)м.y() + к.эy, (float)м.x() + к.эx + к.эw, (float)м.y() + к.эy + к.эh, 1.0F, 1.0F, 1.0F, 1.0F, false);
            }

            h.эффектКадр = now;
         }
      }
   }

   private void замокБоя(long now) {
      SkillHover h = (SkillHover)this.наведение.get("fight");
      if (h != null) {
         if (!OpenSkills.бой()) {
            FightProgress.замокСломан(false);
            h.замок = SkillHover.Замок.ЗАПЕРТ;
            h.сломан = Long.MIN_VALUE;
         } else {
            if (h.сломан != Long.MIN_VALUE && !FightProgress.замокСломан()) {
               FightProgress.замокСломан(true);
            }

            if (FightProgress.замокСломан()) {
               h.замок = SkillHover.Замок.НЕТ;
            } else {
               h.замок = SkillHover.Замок.ЛОМАЕТСЯ;
               if (!h.сам && h.клипНачало == Long.MIN_VALUE && !h.клипНазад && h.пов == null && this.клип != null && !this.повышения.занят() && this.появление.встали(now)) {
                  h.клипСам(now);
               }

            }
         }
      }
   }

   private boolean тёмный(SkillHover h) {
      return h.бой && h.замок != SkillHover.Замок.НЕТ && h.сломан == Long.MIN_VALUE || заперта(h.ветка.id());
   }

   private boolean ломка(SkillHover h, long now) {
      return h.бой && h.сломан != Long.MIN_VALUE && now - h.сломан < 900L;
   }

   private static double поп(SkillHover h, long now) {
      if (h != null && h.бой && h.сломан != Long.MIN_VALUE) {
         double τ = (double)(now - h.сломан);
         double п = τ < (double)70.0F ? (double)1.0F + 0.16 * ((double)1.0F - Math.pow((double)1.0F - τ / (double)70.0F, (double)2.0F)) : (double)1.0F + FightScreen.качание((τ - (double)70.0F) / (double)1000.0F, 0.16, (double)9.0F, 24.1660973353061);
         return Math.abs(п - (double)1.0F) < 0.004 ? (double)1.0F : п;
      } else {
         return (double)1.0F;
      }
   }

   private static double бел(SkillHover h, long now) {
      if (h != null && h.бой && h.сломан != Long.MIN_VALUE) {
         double τ = (double)(now - h.сломан);
         return τ < (double)260.0F ? 0.9 * Math.pow((double)1.0F - τ / (double)260.0F, (double)2.0F) : (double)0.0F;
      } else {
         return (double)0.0F;
      }
   }

   private void медальонБоя(DrawContext g, String имя, int x0, int y0, boolean тёмный, double поп, double бел) {
      SkillArt.Картинка к = this.арт.картинка(McFriend.id("textures/gui/sprites/skills/" + имя + ".png"));
      if (к != null) {
         SkillArt.Текстура т = тёмный ? this.арт.текстура(имя + "|тёмный", (SkillArt.Картинка)this.тусклые.computeIfAbsent(имя, (и) -> SkillArt.тусклее(к, 0.45, 0.35)), 1, 0, false) : this.арт.текстура(имя + "|т", к, 1, 0, false);
         MatrixStack pose = g.getMatrices();
         pose.push();
         float cx = (float)x0 + 24.0F;
         float cy = (float)y0 + 24.0F;
         pose.translate(cx, cy, 0.0F);
         pose.scale((float)поп, (float)поп, 1.0F);
         pose.translate(-cx, -cy, 0.0F);
         SkillArt.квад(pose.peek().getPositionMatrix(), т, (float)x0, (float)y0, (float)(x0 + 48), (float)(y0 + 48), 1.0F, 1.0F, 1.0F, 1.0F, false);
         if (бел > (double)0.0F) {
            SkillArt.Текстура б = this.арт.текстура(имя + "|белый", SkillArt.белая(к), 1, 0, false);
            float a = (float)бел;
            SkillArt.квад(pose.peek().getPositionMatrix(), б, (float)x0, (float)y0, (float)(x0 + 48), (float)(y0 + 48), a, a, a, a, false);
         }

         pose.pop();
      }
   }

   private SkillArt.Картинка тёмныйЗначок(SkillBranches.Ступень с, int ступень) {
      SkillArt.Картинка к = this.картинкаЗначка(с, ступень);
      return к == null ? null : (SkillArt.Картинка)this.тусклые.computeIfAbsent("значок" + с.значок() + ступень, (и) -> SkillArt.тусклее(к, 0.45, 0.45));
   }

   private void замокНаКружке(DrawContext g, Место м, long now) {
      SkillHover h = (SkillHover)this.наведение.get(м.ветка().id());
      boolean замок = this.тёмный(h);
      boolean ломка = this.ломка(h, now);
      if ((замок || ломка) && !this.скрыт(м)) {
         double[] д = (double[])this.сдвиг.get(м.ветка().id());
         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate(this.поТочкам((double)м.x() + д[0]) - (float)м.x(), this.поТочкам((double)м.y() + д[1]) - (float)м.y(), 0.0F);
         int cx = м.x();
         int cy = м.y();
         g.draw();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         if (замок) {
            int dx = 0;
            int dy = 0;
            if (h.дёрг != Long.MIN_VALUE && now - h.дёрг < 300L) {
               double тд = (double)(now - h.дёрг);
               double a = (double)1.5F * ((double)1.0F - тд / (double)300.0F);
               dx = (int)Math.round(a * Math.sin(тд * 0.11));
               dy = (int)Math.round(a * 0.6 * Math.cos(тд * 0.17));
            }

            RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.7F);
            g.drawGuiTexture(ЗАМОК, cx - 4 + dx, cy - 6 + dy, 10, 14);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.drawGuiTexture(ЗАМОК, cx - 5 + dx, cy - 7 + dy, 10, 14);
         }

         if (ломка) {
            double τв = (double)(now - h.сломан);
            double τ = τв / (double)1000.0F;
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)(τв < (double)600.0F ? (double)1.0F : Math.max((double)0.0F, (double)1.0F - (τв - (double)600.0F) / (double)300.0F)));

            for(double[] о : ОСКОЛКИ_ЗАМКА) {
               pose.push();
               pose.translate(this.поТочкам((double)cx + о[2] + о[4] * τ), this.поТочкам((double)cy + о[3] + о[5] * τ + (double)450.0F * τ * τ), 0.0F);
               g.drawGuiTexture(ЗАМОК, 10, 14, (int)о[0], (int)о[1], 0, 0, 2, 2);
               pose.pop();
            }

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            SkillArt.Текстура белая = this.белая();

            for(double[] и : ИСКРЫ_ЗАМКА) {
               if (!(τв > и[4])) {
                  double q = τв / и[4];
                  float a = (float)(q < 0.7 ? (double)1.0F : Math.max((double)0.0F, (double)1.0F - (q - 0.7) / 0.3));
                  float x = this.поТочкам((double)cx + и[0] + и[2] * τ);
                  float y = this.поТочкам((double)cy + и[1] + и[3] * τ + (double)450.0F * τ * τ);
                  int c = (int)и[6];
                  SkillArt.квад(pose.peek().getPositionMatrix(), белая, x, y, x + (float)и[5], y + (float)и[5], (float)(c >> 16 & 255) / 255.0F * a, (float)(c >> 8 & 255) / 255.0F * a, (float)(c & 255) / 255.0F * a, a, false);
               }
            }
         }

         pose.pop();
      }
   }

   private void частицы(MatrixStack pose, Место м, long now) {
      SkillHover h = (SkillHover)this.наведение.get(м.ветка().id());
      Matrix4f база = pose.peek().getPositionMatrix();

      for(SkillHover.Видна в : h.частицыКадр(now)) {
         SkillHover.Частица ч = в.ч();
         float a = (float)в.a();
         SkillArt.Текстура т = ч.куб ? this.кубик(ч.имя) : this.предмет(ч.имя);
         float x = this.поТочкам((double)м.x() + в.x() - (double)8.0F);
         float y = this.поТочкам((double)м.y() + в.y() - (double)8.0F);
         if (т != null) {
            SkillArt.квад(база, т, x, y, x + 16.0F, y + 16.0F, a, a, a, a, false);
         }
      }

   }

   private void сердцаИЗвёзды(MatrixStack pose, Место м, long now) {
      SkillHover h = (SkillHover)this.наведение.get(м.ветка().id());
      Matrix4f база = pose.peek().getPositionMatrix();
      List<double[]> сердца = h.сердцаКадр(now);
      if (!сердца.isEmpty()) {
         SkillArt.Текстура т = this.частицаИгры("heart");

         for(double[] с : сердца) {
            float a = (float)с[2];
            float x = this.поТочкам((double)м.x() + с[0] - (double)4.0F);
            float y = this.поТочкам((double)м.y() + с[1] - (double)4.0F);
            if (т != null) {
               SkillArt.квад(база, т, x, y, x + 8.0F, y + 8.0F, a, a, a, a, false);
            }
         }
      }

      if (h.бой && this.клип != null && h.клипНачало != Long.MIN_VALUE && h.эффектКадр != now) {
         this.эффектКлипа(база, м, h, now);
      }

      List<double[]> звёзды = h.звёздыКадр(now);
      if (!звёзды.isEmpty()) {
         SkillArt.Текстура т = this.частицаИгры("critical_hit");

         for(double[] з : звёзды) {
            float a = (float)з[2];
            float x = this.поТочкам((double)м.x() + з[0] - (double)4.0F);
            float y = this.поТочкам((double)м.y() + з[1] - (double)4.0F);
            if (т != null) {
               SkillArt.квад(база, т, x, y, x + 8.0F, y + 8.0F, a, a, a, a, false);
            }
         }
      }

   }

   private BoryaEntity свойБоря() {
      if (this.боря == null && this.client.world != null) {
         this.боря = (BoryaEntity)ModEntities.BORYA.create(this.client.world);
         if (this.боря != null) {
            this.боря.eyes().кукла(this.кукла);
         }
      }

      if (this.боря != null) {
         this.боря.age = (int)(Util.getMeasuringTimeMs() / 50L);
         float тело = (float)((double)180.0F - this.взгляд.тело());
         float голова = (float)((double)180.0F - this.взгляд.голова());
         float наклон = (float)(-this.взгляд.наклон());
         this.боря.bodyYaw = this.боря.prevBodyYaw = тело;
         this.боря.setYaw(тело);
         this.боря.prevYaw = тело;
         this.боря.headYaw = this.боря.prevHeadYaw = голова;
         this.боря.setPitch(наклон);
         this.боря.prevPitch = наклон;
      }

      return this.боря;
   }

   private void боря(DrawContext g, Раскладка L, double рост) {
      BoryaEntity боря = this.свойБоря();
      if (боря != null && !(L.K() * рост * (double)this.s < 0.05)) {
         float K = (float)L.K();
         float x0 = (float)((double)((float)L.cx() - 13.0F * K) * this.f);
         float x1 = (float)((double)((float)L.cx() + 13.0F * K) * this.f);
         float y0 = (float)((double)((float)L.footY() - 37.0F * K) * this.f);
         float y1 = (float)((double)((float)L.footY() + 3.0F * K) * this.f);
         double масштабИгры = this.client.getWindow().getScaleFactor();
         int tw = Math.max(1, (int)Math.ceil((double)(x1 - x0) * масштабИгры * (double)3.0F));
         int th = Math.max(1, (int)Math.ceil((double)(y1 - y0) * масштабИгры * (double)3.0F));
         if (this.слой == null || this.слой.textureWidth != tw || this.слой.textureHeight != th) {
            if (this.слой != null) {
               this.слой.delete();
            }

            this.слой = new SimpleFramebuffer(tw, th, true, MinecraftClient.IS_SYSTEM_MAC);
         }

         g.draw();
         Matrix4f проекция = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorter сортировка = RenderSystem.getVertexSorting();
         this.слой.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         this.слой.clear(MinecraftClient.IS_SYSTEM_MAC);
         this.слой.beginWrite(true);
         RenderSystem.setProjectionMatrix((new Matrix4f()).setOrtho(x0, x1, y1, y0, 1000.0F, 21000.0F), VertexSorter.BY_Z);
         RenderSystem.defaultBlendFunc();

         try {
            g.getMatrices().push();
            g.getMatrices().scale((float)this.f, (float)this.f, 1.0F);
            InventoryScreen.drawEntity(g, (float)L.cx(), (float)L.footY(), (float)((double)(16.0F * K) * рост), new Vector3f(), (new Quaternionf()).rotateZ((float)Math.PI), new Quaternionf(), боря);
            g.getMatrices().pop();
         } finally {
            this.client.getFramebuffer().beginWrite(true);
            RenderSystem.setProjectionMatrix(проекция, сортировка);
         }

         RenderSystem.bindTexture(this.слой.getColorAttachment());
         GL30.glGenerateMipmap(3553);
         GL11.glTexParameteri(3553, 10241, 9987);
         GL11.glTexParameteri(3553, 10240, 9729);
         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SrcFactor.ONE, DstFactor.ONE_MINUS_SRC_ALPHA);
         RenderSystem.setShader(GameRenderer::getPositionTexProgram);
         RenderSystem.setShaderTexture(0, this.слой.getColorAttachment());
         g.getMatrices().push();
         g.getMatrices().translate(0.0F, 0.0F, 400.0F);
         Matrix4f м = g.getMatrices().peek().getPositionMatrix();
         BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE);
         bb.vertex(м, x0, y0, 0.0F).texture(0.0F, 1.0F);
         bb.vertex(м, x0, y1, 0.0F).texture(0.0F, 0.0F);
         bb.vertex(м, x1, y1, 0.0F).texture(1.0F, 0.0F);
         bb.vertex(м, x1, y0, 0.0F).texture(1.0F, 1.0F);
         BufferRenderer.drawWithGlobalProgram(bb.end());
         g.getMatrices().pop();
         RenderSystem.defaultBlendFunc();
      }
   }

   public void onDisplayed() {
      this.позади = false;
   }

   void отпустить() {
      this.позади = false;
      this.removed();
   }

   public void removed() {
      if (!this.позади) {
         if (this.слой != null) {
            this.слой.delete();
            this.слой = null;
         }

         if (this.резкий != null) {
            this.резкий.delete();
            this.резкий = null;
         }

         if (this.арт != null) {
            this.арт.close();
            this.арт = null;
         }

         this.живаяТ = this.живаяК = null;
         this.живаяКлюч = null;
         this.блески.clear();
         this.трещины.clear();
         this.трещиныКруга.clear();
         this.трещиныКлюч.clear();
         super.removed();
      }
   }

   static {
      FightScreen.Случай с = new FightScreen.Случай((double)12345.0F);

      for(int j = 0; j < 7; ++j) {
         for(int i = 0; i < 5; ++i) {
            if (ЗАМОК_КЛЕТКИ[j].charAt(i) == '#') {
               double xx = (double)(2 * i);
               double y = (double)(2 * j);
               double dx = xx + (double)1.0F - (double)5.0F;
               double dy = y + (double)1.0F - (double)7.0F;
               double дл = Math.hypot(dx, dy);
               double ск = (double)40.0F + (double)50.0F * с.next();
               дл = дл == (double)0.0F ? (double)1.0F : дл;
               ОСКОЛКИ_ЗАМКА.add(new double[]{xx, y, xx - (double)5.0F, y - (double)7.0F, dx / дл * ск + (double)25.0F + (с.next() - (double)0.5F) * (double)30.0F, dy / дл * ск * (double)0.5F - (double)90.0F - (double)60.0F * с.next()});
            }
         }
      }

      int[] ЦВ = new int[]{-1, -7859, -3168};

      for(int i = 0; i < 12; ++i) {
         double у = ((double)-200.0F + (double)220.0F * ((double)i + с.next()) / (double)12.0F) * Math.PI / (double)180.0F;
         double ск = (double)55.0F + (double)50.0F * с.next();
         ИСКРЫ_ЗАМКА.add(new double[]{(double)13.0F * Math.cos(у), (double)13.0F * Math.sin(у), Math.cos(у) * ск, Math.sin(у) * ск - (double)50.0F - (double)60.0F * с.next(), (double)520.0F + (double)240.0F * с.next(), с.next() < 0.7 ? (double)2.0F : (double)1.0F, (double)ЦВ[i % 3]});
      }

   }

   @Environment(EnvType.CLIENT)
   private static record Место(SkillBranches.Ветка ветка, int x, int y) {
   }

   @Environment(EnvType.CLIENT)
   private static record Раскладка(double K, int cx, int footY, List<Место> места) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Круг {
      private final Set<Long> на = new HashSet();
      private final Map<Integer, int[]> ряды = new HashMap();

      Круг(double ρ) {
         int x = 0;

         while(true) {
            int y = (int)Math.round(Math.sqrt(Math.max((double)0.0F, ρ * ρ - ((double)x + (double)0.5F) * ((double)x + (double)0.5F))) - (double)0.5F);
            if (x > y) {
               return;
            }

            for(int[] ab : new int[][]{{x, y}, {y, x}}) {
               this.точка(24 + ab[0], 24 + ab[1]);
               this.точка(23 - ab[0], 24 + ab[1]);
               this.точка(24 + ab[0], 23 - ab[1]);
               this.точка(23 - ab[0], 23 - ab[1]);
            }

            ++x;
         }
      }

      private static long ключ(int x, int y) {
         return (long)x << 32 ^ (long)y & 4294967295L;
      }

      private void точка(int x, int y) {
         this.на.add(ключ(x, y));
         int[] r = (int[])this.ряды.computeIfAbsent(y, (k) -> new int[]{x, x});
         r[0] = Math.min(r[0], x);
         r[1] = Math.max(r[1], x);
      }

      boolean на(int x, int y) {
         return this.на.contains(ключ(x, y));
      }

      boolean внутри(int x, int y) {
         int[] r = (int[])this.ряды.get(y);
         return r != null && x > r[0] && x < r[1] && !this.на(x, y);
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Точка(int x, int y, float доля, boolean край) {
   }
}
