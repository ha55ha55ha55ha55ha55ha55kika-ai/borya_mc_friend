package net.donila.friend.client.skills;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.GuiAtlasManager;
import net.minecraft.client.texture.Scaling;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class MineScreen extends Screen {
   static final int ОШ = 376;
   static final int ОВ = 250;
   static final int F = 12;
   static final int ШП = 40;
   static final int КОЛ = 70;
   static final int ШАГ = 46;
   static final int IW = 352;
   static final int IH = 226;
   static final int ЗАПАС = 128;
   static final int ВЕРХ = 52;
   static final int ДХ = 13;
   static final int НИЗ = 238;
   static final int ТАБЛ_Ш = 144;
   static final int ТАБЛ_В = 26;
   static final int УГОЛОК = 30;
   static final int СЖАТО = 14;
   static final int ЦЕПЬ_ПОДНЯТА = 16;
   static final int СКОБА = 7;
   static final int ВЫСТУП_ВЕРХ = 6;
   static final int ПОЛКА = 25;
   static final int РЕЛЬСЫ_СВЕРХУ = 4;
   static final int РЕЛЬСЫ_ПОЛЕ = 4;
   static final int РЕЛЬСЫ_ОТ_КРАЯ = 74;
   static final double РЕЛЬСЫ_ТЕНЬ_ДХ = (double)1.0F;
   static final float CX = 188.0F;
   static final float CY = 125.0F;
   private static final Map<String, Identifier> КАРТИНКИ = new HashMap();
   static final Identifier РАМКА = т("frame");
   static final Identifier РАМКА_ШИРЕ = т("frame_wide");
   static final Identifier ТАБЛ = т("plaque");
   static final Identifier ТАБЛ_БУКВЫ = т("plaque_letters");
   static final Identifier ТАБЛ_ТЕНЬ = т("plaque_shadow");
   static final Identifier ШАПКА = т("header");
   static final Identifier СТУПЕНИ = т("steps");
   static final Identifier ТЕНЬ_ОКНА = т("window_shadow");
   static final Identifier СКОБА_СТОЙКА = т("bracket_post");
   static final Identifier СКОБА_БАЛКА = т("bracket_beam");
   static final Identifier РЕЛЬСЫ_Л = т("rails_left");
   static final Identifier РЕЛЬСЫ_П = т("rails_right");
   static final Identifier ТЕНЬ_РЕЛЬСОВ_Л = т("rails_shadow_left");
   static final Identifier ТЕНЬ_РЕЛЬСОВ_П = т("rails_shadow_right");
   static final Identifier ВЫСТУП_НИЗ = т("ledge_low");
   static final Identifier ВЫСТУП_ДОСКА = т("ledge_top");
   static final Identifier ФОНАРЬ = т("lantern");
   static final Identifier РУЧКА = т("lantern_handle");
   static final Identifier КОРПУС = т("lantern_body");
   static final Identifier КРЮК_Л = т("hook_left");
   static final Identifier КРЮК_П = т("hook_right");
   static final Identifier ЗВЕНО = т("chain_link");
   static final Identifier РЕБРО = т("chain_edge");
   static final Identifier СВЕТ = т("lantern_light");
   static final Identifier ЯДРО = т("lantern_core");
   static final Identifier ЦЕПЬ = бой("chain");
   static final Identifier ТРОЛЛЬ = бой("troll");
   static final Identifier ЗАТЕМНЕНИЕ = бой("backdrop");
   static final Identifier ЗАМОК_НОЛЬ = бой("lock_wall_0");
   private static final Identifier[] УГОЛКИ = new Identifier[]{т("corner_tl"), т("corner_tr"), т("corner_bl"), т("corner_br")};
   private static final Identifier ЗАМОК = Identifier.ofVanilla("container/cartography_table/locked");
   private static final Identifier ТЕНЬ_КРУЖКА = McFriend.id("skills/branch_shadow");
   private static final Identifier ОПЫТ_ФОН = Identifier.ofVanilla("hud/experience_bar_background");
   private static final Identifier ОПЫТ = Identifier.ofVanilla("hud/experience_bar_progress");
   private static final int ТЕНЬ_Ш = 832;
   private static final int ТЕНЬ_В = 580;
   static final List<Узел> УЗЛЫ = List.of(кирка("к1", 1, "wooden_pickaxe", List.of(), "Деревянная кирка", "Старая кирка ведьмы так и лежала у Бори без дела. Боря посмотрел, как ты копаешь, и решил попробовать сам!", "Боря научится пользоваться деревянной киркой."), кирка("к2", 2, "stone_pickaxe", List.of(new Веер("golden_pickaxe", -32.0F)), "Каменная и золотая кирка", "Каменная кирка крепче старой и берёт уже железо! Золотая копает быстрее всех, но ломается почти сразу.", "Боря научится пользоваться каменной и золотой киркой."), кирка("к3", 3, "iron_pickaxe", List.of(), "Железная кирка", "Настоящая кирка шахтёра! С ней Боре по силам и золото, и алмазы. Главное, не кричать от радости на всю пещеру, когда увидишь эти самые алмазы.", "Боря научится пользоваться железной киркой."), кирка("к4", 4, "diamond_pickaxe", List.of(), "Алмазная кирка", "Кирка из алмазов, чтобы добывать алмазы! Боря так и не понял, как это работает. Но копать ей одно удовольствие.", "Боря научится пользоваться алмазной киркой."), кирка("к5", 5, "netherite_pickaxe", List.of(), "Незеритовая кирка", "Самая крепкая кирка на свете, её не берёт даже лава! Сам Боря такую никогда не скрафтит. Только если ты подаришь.", "Боря научится пользоваться незеритовой киркой."), вещь("сам", 2, 3, "lantern", "к3", "Сам ходит в шахту", "Боря больше не боится темноты! Теперь он сам ходит в шахту, когда ему нужна руда. Или когда ты очень попросишь.", "Боря научится ходить в шахту без тебя, сам или по твоей просьбе."), вещь("удача1", 0, 3, "rabbit_foot", "Удача I", "Зачарование «Удача» на Борю почему-то не работает. Но Боря кот, поэтому у него есть своя удача. Не спрашивай, как это работает.", "Боря научится иногда добывать с блока больше руды."), вещь("удача2", 0, 4, "rabbit_foot", "Удача II", "Удача Бори растёт! Руда будто сама просится к нему в лапы.", "Боря будет чаще добывать с блока больше руды."), вещь("удача3", 0, 5, "rabbit_foot", "Удача III", "Самый везучий кот во всей шахте! Руда у него выпадает двойной так часто, что Боря перестал удивляться.", "Боря будет ещё чаще добывать с блока больше руды."), вещь("находки", 2, 4, "enchanted_book", "Находки", "Все коты носят друзьям подарки. Только Боря вместо мышей тащит из шахты кое-что поинтереснее!", "Боря научится приносить из шахты находки: зачарованные книги, золотые яблоки и пластинки."));
   private static final Set<Integer> БЕЗ_СВЯЗЕЙ = Set.of(3);
   private final Set<Integer> показСтенки = new HashSet();
   private final Set<String> показУзлы = new HashSet();
   private boolean киркаВспышка;
   private static final double ФОН_МС = (double)300.0F;
   private static final double УГОЛКИ_МС = (double)320.0F;
   private static final double ПЕРЕЛЁТ = 1.4;
   private static final double ТАБЛ_С = (double)250.0F;
   private static final double ТАБЛ_МС = (double)420.0F;
   private static final double СТУП_С = (double)330.0F;
   private static final double СТУП_МЕЖДУ = (double)70.0F;
   private static final double СТУП_МС = (double)180.0F;
   private static final double КРУЖКИ_С = (double)420.0F;
   private static final double КРУЖКИ_МЕЖДУ = (double)80.0F;
   private static final double РЯДЫ_МЕЖДУ = (double)30.0F;
   private static final double КРУЖКИ_МС = (double)600.0F;
   private static final double УПРУГОСТЬ = (double)1.25F;
   private static final double ПЕРИОД = 0.8;
   private static final double ГРОМ_УГОЛКИ = (double)0.25F;
   private static final double ГРОМ_ТАБЛ = (double)0.25F;
   private static final double ГРОМ_КРУЖКИ = 0.1;
   private static final double ГРОМ_ЗАМОК = (double)0.25F;
   private static final double ТРЯСКА_МС = (double)450.0F;
   private static final double ТРЯСКА_СИЛА = (double)1.5F;
   private static final double ЛОМКА_МС = (double)900.0F;
   private static final double ПОДЪЁМ_МС = (double)900.0F;
   private static final double ЦЕПЬ_РАЗГОН = 0.45;
   private static final double ЦЕПЬ_УПРУГОСТЬ = (double)1.0F;
   private static final double ЦЕПЬ_ПЕРИОД = 0.45;
   private static final double СВЕТЛЕЕТ_МС = (double)400.0F;
   private static final double ПОДЪЁМ_С = (double)530.0F;
   private static final double СВЕТ_С = (double)750.0F;
   private static final double УЗЛЫ_С = (double)1150.0F;
   private static final double ТРЯСКА_УЗЛА = (double)250.0F;
   private static final double МЕЖДУ_ЗАМКАМИ = (double)300.0F;
   private static final double МЕЖДУ_ВЗЯТЫМ = (double)150.0F;
   private static final double ТЯЖЕСТЬ = (double)900.0F;
   private static final double[] ТЕМНЕЕ = new double[]{(double)0.0F, 0.45, 0.65, 0.8, 0.9};
   private static final double ВСПЫШКА_МС = (double)760.0F;
   private static final String[] ЗАМОК_КЛЕТКИ = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};
   private static final List<List<Осколок>> ОСКОЛКИ_СТЕНОК = new ArrayList();
   private static final List<List<Осколок>> ОСКОЛКИ_УЗЛА = new ArrayList();
   private final SkillsScreen родитель;
   private static final long НАЧАТЬ = Long.MIN_VALUE;
   private long откр = Long.MIN_VALUE;
   private final Set<String> былоОткр = new HashSet();
   private boolean назад;
   private Отпир отпир;
   private Взятие взятие;
   private float k = 1.0F;
   private float x0;
   private float y0;
   private double п = (double)1.0F;
   private double мышьX = (double)-1.0F;
   private double мышьY = (double)-1.0F;
   private static final int ВЫЕЗД = 160;
   private static final int ВОЗВРАТ = 120;
   private static final int ПОДСКАЗКА_МС = 160;
   private final Map<String, Ход> ход = new HashMap();
   private Узел под;
   private long подсказкаС = -1L;
   private SimpleFramebuffer резкий;
   private static final double ВНУТРЬ = (double)0.015625F;
   private final Deque<int[]> ножницы = new ArrayDeque();
   private static List<Связь> связиВсе;
   private static final double РОСТ_ЗНАЧКА = 0.12;
   private static final Звено[] ЗВЕНЬЯ_ВЕРХ;
   private static final Звено[] ЗВЕНЬЯ_БОК;
   private static final double ФОНАРЬ_У_УГЛА = (double)36.0F;
   private static final double ФОНАРЬ_G = (double)1000.0F;
   private static final double ФОНАРЬ_ЗАТУХ = 1.4;
   private static final double ФОНАРЬ_ОТ_ОКНА = 0.12;
   private static final int ФОНАРЬ_ПРОХОДОВ = 12;
   private static final double РУКА_ПРЕДЕЛ = 1.7453292519943295;
   private static final double БРОСОК_ПРЕДЕЛ = 2.0943951023931953;
   private static final double ХВОСТ_ОТ = (double)1.5F;
   private static final double ХВОСТ_ЗАТУХ = (double)7.0F;
   private final Фонарь[] фонари = new Фонарь[]{new Фонарь(), new Фонарь(), new Фонарь(), new Фонарь()};
   private long фонариT = -1L;
   private int хват = -1;
   private static final int ПЕРЕНОС = 190;

   private static Identifier т(String имя) {
      return (Identifier)КАРТИНКИ.computeIfAbsent(имя, (и) -> McFriend.id("textures/gui/skills/mine/" + и + ".png"));
   }

   private static Identifier бой(String имя) {
      return McFriend.id("textures/gui/skills/fight/" + имя + ".png");
   }

   private static Узел кирка(String id, int ст, String значок, List<Веер> веер, String имя, String шутка, String даёт) {
      return new Узел(id, 1, ст, значок, -1, -2, -11.0F, 13.0F, веер, (String)null, имя, шутка, даёт);
   }

   private static Узел вещь(String id, int ряд, int ст, String значок, String имя, String шутка, String даёт) {
      return вещь(id, ряд, ст, значок, (String)null, имя, шутка, даёт);
   }

   private static Узел вещь(String id, int ряд, int ст, String значок, String нужен, String имя, String шутка, String даёт) {
      return new Узел(id, ряд, ст, значок, 0, 0, 0.0F, 13.0F, List.of(), нужен, имя, шутка, даёт);
   }

   private static boolean кирка(Узел n) {
      return "к1".equals(n.id());
   }

   private static Узел узел(String id) {
      for(Узел n : УЗЛЫ) {
         if (n.id().equals(id)) {
            return n;
         }
      }

      return null;
   }

   private static Узел предыдущий(Узел n) {
      if (n.нужен() != null) {
         return узел(n.нужен());
      } else if (БЕЗ_СВЯЗЕЙ.contains(n.ряд())) {
         return null;
      } else {
         for(Узел m : УЗЛЫ) {
            if (m.ряд() == n.ряд() && m.ст() == n.ст() - 1) {
               return m;
            }
         }

         return null;
      }
   }

   private static boolean толькоСтенка(Узел n) {
      Узел п = предыдущий(n);
      return п == null || MineProgress.взят(п.id());
   }

   private static int взятоДо(int ст) {
      int k = 0;

      for(Узел n : УЗЛЫ) {
         if (n.ст() <= ст && MineProgress.взят(n.id())) {
            ++k;
         }
      }

      return k;
   }

   private static int осталось(int после) {
      return Math.max(0, MineProgress.НУЖНО[после - 1] - взятоДо(после));
   }

   private static boolean стенкаОткрыта(int после) {
      return осталось(после) == 0;
   }

   private static boolean доступен(Узел n) {
      if (MineProgress.взят(n.id())) {
         return false;
      } else {
         for(int с = 1; с < n.ст(); ++с) {
            if (!стенкаОткрыта(с)) {
               return false;
            }
         }

         return толькоСтенка(n);
      }
   }

   private boolean закрыта(int после) {
      return !this.показСтенки.contains(после);
   }

   private boolean заСтенкой(int ст) {
      for(int с = 1; с < ст; ++с) {
         if (this.закрыта(с)) {
            return true;
         }
      }

      return false;
   }

   private Вид вид(Узел n) {
      if (this.взятие != null && this.взятие.n == n && !this.взятие.вспыхнул) {
         return MineScreen.Вид.МОЖНО;
      } else if (this.киркаВспышка && кирка(n)) {
         return MineScreen.Вид.МОЖНО;
      } else if (MineProgress.взят(n.id())) {
         return MineScreen.Вид.ЕСТЬ;
      } else {
         return this.показУзлы.contains(n.id()) ? MineScreen.Вид.МОЖНО : MineScreen.Вид.НЕТ;
      }
   }

   private boolean открыт(Узел n) {
      return this.вид(n) != MineScreen.Вид.НЕТ;
   }

   private void запомнитьПоказ() {
      MineProgress.показать(new ArrayList(this.показСтенки), new ArrayList(this.показУзлы));
   }

   private static double зажать(double x, double a, double b) {
      return Math.max(a, Math.min(b, x));
   }

   private static double сПерелётом(double t, double c1) {
      double c3 = c1 + (double)1.0F;
      return (double)1.0F + c3 * Math.pow(t - (double)1.0F, (double)3.0F) + c1 * Math.pow(t - (double)1.0F, (double)2.0F);
   }

   private static double сПерелётом(double t) {
      return сПерелётом(t, 1.70158);
   }

   private static double плавно(double t) {
      return t * t * ((double)3.0F - (double)2.0F * t);
   }

   private static double упруго(double t, double a, double п) {
      if (t <= (double)0.0F) {
         return (double)0.0F;
      } else if (t >= (double)1.0F) {
         return (double)1.0F;
      } else {
         a = Math.max((double)1.0F, a);
         double s = п / (Math.PI * 2D) * Math.asin((double)1.0F / a);
         return a * Math.pow((double)2.0F, (double)-10.0F * t) * Math.sin((t - s) * (double)2.0F * Math.PI / п) + (double)1.0F;
      }
   }

   private static double ход(double t, double t0, double t1) {
      double p = зажать((t - t0) / Math.max((double)1.0F, t1 - t0), (double)0.0F, (double)1.0F);
      return p >= (double)1.0F ? (double)1.0F : сПерелётом(p, 1.4);
   }

   private static double[] размерОкна(double t) {
      double ex = ход(t, (double)0.0F, (double)192.0F);
      double ey = ход(t, (double)128.0F, (double)320.0F);
      return new double[]{(double)14.0F + (double)174.0F * ex, (double)14.0F + (double)111.0F * ey};
   }

   private static double началоКружка(int ст, int ряд) {
      return (double)420.0F + (double)(ст - 1) * (double)80.0F + (double)ряд * (double)30.0F;
   }

   private static double конецОткрытия() {
      double t = Math.max(Math.max((double)300.0F, (double)320.0F), Math.max((double)670.0F, (double)790.0F));
      t = Math.max(t, (double)530.0F);

      for(Узел n : УЗЛЫ) {
         t = Math.max(t, началоКружка(n.ст(), n.ряд()) + (double)600.0F);
      }

      return t;
   }

   private static double цепьХод(double p) {
      if (p <= (double)0.0F) {
         return (double)0.0F;
      } else if (p >= (double)1.0F) {
         return (double)1.0F;
      } else {
         double a = зажать(0.45, 0.05, 0.95);
         if (p < a) {
            double q = p / a;
            return q * q;
         } else {
            double τ = (p - a) / ((double)1.0F - a);
            double ω = (Math.PI * 2D) / Math.max(0.05, 0.45);
            double v0 = (double)2.0F * ((double)1.0F - a) / a;
            return (double)1.0F + (double)1.0F * v0 / ω * Math.exp((double)-5.0F * τ) * Math.sin(ω * τ);
         }
      }
   }

   private static List<Осколок> осколки(int кус, long зерно) {
      FightScreen.Случай с = new FightScreen.Случай((double)зерно);
      List<Осколок> out = new ArrayList();
      double Ш = (double)(5 * кус);
      double В = (double)(7 * кус);

      for(int j = 0; j < ЗАМОК_КЛЕТКИ.length; ++j) {
         for(int i = 0; i < 5; ++i) {
            if (ЗАМОК_КЛЕТКИ[j].charAt(i) == '#') {
               double xx = (double)(i * кус);
               double y = (double)(j * кус);
               double dx = xx + (double)кус / (double)2.0F - Ш / (double)2.0F;
               double dy = y + (double)кус / (double)2.0F - В / (double)2.0F;
               double дл = Math.hypot(dx, dy);
               if (дл == (double)0.0F) {
                  дл = (double)1.0F;
               }

               double ск = (double)(кус == 4 ? 45 : 35) + (double)50.0F * с.next();
               out.add(new Осколок(i * кус, j * кус, xx - Ш / (double)2.0F, y - В / (double)2.0F, dx / дл * ск + (с.next() - (double)0.5F) * (double)30.0F, dy / дл * ск * (double)0.5F - (double)90.0F - (double)60.0F * с.next()));
            }
         }
      }

      return out;
   }

   private static List<Искра> искры(Узел n) {
      double h = (double)7.0F;

      for(char c : n.id().toCharArray()) {
         h = (h * (double)31.0F + (double)c) % (double)Integer.MAX_VALUE;
      }

      FightScreen.Случай с = new FightScreen.Случай(h);
      int[] ЦВ = new int[]{-1, -7859, -3168};
      List<Искра> out = new ArrayList();

      for(int i = 0; i < 12; ++i) {
         double у = ((double)-200.0F + (double)220.0F * ((double)i + с.next()) / (double)12.0F) * Math.PI / (double)180.0F;
         double ск = (double)55.0F + (double)50.0F * с.next();
         out.add(new Искра((double)13.0F * Math.cos(у), (double)13.0F * Math.sin(у), Math.cos(у) * ск, Math.sin(у) * ск - (double)50.0F - (double)60.0F * с.next(), (double)520.0F + (double)240.0F * с.next(), с.next() < 0.7 ? 2 : 1, ЦВ[i % 3]));
      }

      return out;
   }

   public MineScreen(SkillsScreen родитель) {
      super(Text.literal("Шахта"));
      this.родитель = родитель;
      List<Integer> с = MineProgress.показСтенки();
      List<String> у = MineProgress.показУзлы();
      if (с != null && у != null) {
         this.показСтенки.addAll(с);
         this.показУзлы.addAll(у);
      } else {
         for(int i = 1; i <= 4; ++i) {
            if (стенкаОткрыта(i)) {
               this.показСтенки.add(i);
            }
         }

         for(Узел n : УЗЛЫ) {
            if (доступен(n)) {
               this.показУзлы.add(n.id());
            }
         }

         this.запомнитьПоказ();
      }

      this.киркаВспышка = MineProgress.взят("к1") && !MineProgress.киркаПоказана();
      MineProgress.окноШахтыОткрылось();
   }

   public void resize(MinecraftClient mc, int w, int h) {
      this.родитель.resize(mc, w, h);
      super.resize(mc, w, h);
   }

   public void close() {
      this.назад = true;
      this.client.setScreen(this.родитель);
   }

   public void removed() {
      this.засчитатьВсё();
      if (this.резкий != null) {
         this.резкий.delete();
         this.резкий = null;
      }

      if (!this.назад) {
         this.родитель.отпустить();
      }

   }

   public boolean shouldPause() {
      return false;
   }

   private void засчитатьВсё() {
      for(int i = 1; i <= 4; ++i) {
         if (стенкаОткрыта(i)) {
            this.показСтенки.add(i);
         }
      }

      for(Узел n : УЗЛЫ) {
         if (доступен(n) || MineProgress.взят(n.id())) {
            this.показУзлы.add(n.id());
         }
      }

      this.отпир = null;
      this.запомнитьПоказ();
      if (MineProgress.взят("к1")) {
         MineProgress.показатьКирку();
         this.киркаВспышка = false;
      }

   }

   private void раскладка() {
      Window окно = this.client.getWindow();
      int p = FightScreen.пикселейНаТочку(окно, 376, 250);
      double gs = окно.getScaleFactor();
      this.k = (float)((double)p / gs);
      this.x0 = (float)(Math.floor((double)(окно.getFramebufferWidth() - 376 * p) / (double)2.0F) / gs);
      this.y0 = (float)(Math.floor((double)(окно.getFramebufferHeight() - 250 * p) / (double)2.0F + (double)(3 * p)) / gs);
      this.п = (double)p;
   }

   private double пкс(double v) {
      return (double)Math.round(v * this.п) / this.п;
   }

   private Ход ход(Узел n) {
      return (Ход)this.ход.computeIfAbsent(n.id(), (id) -> new Ход());
   }

   private static int рост(double v) {
      return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
   }

   private void навести(Узел над, long now) {
      for(Узел n : УЗЛЫ) {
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

   private Узел найти() {
      if (this.откр == -1L && this.отпир == null && this.хват < 0) {
         if (this.под != null && Math.hypot(this.мышьX + (double)0.5F - (double)this.под.cx(), this.мышьY + (double)0.5F - (double)this.под.cy()) <= (double)19.0F) {
            return this.под;
         } else {
            for(Узел n : УЗЛЫ) {
               if (Math.hypot(this.мышьX + (double)0.5F - (double)n.cx(), this.мышьY + (double)0.5F - (double)n.cy()) <= (double)16.0F) {
                  return n;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private void мышь(double mouseX, double mouseY) {
      this.раскладка();
      this.мышьX = Math.floor((mouseX - (double)this.x0) / (double)this.k);
      this.мышьY = Math.floor((mouseY - (double)this.y0) / (double)this.k);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int кнопка) {
      if (кнопка == 0) {
         this.мышь(mouseX, mouseY);
         if (this.откр == -1L && this.отпир == null) {
            int i = this.фонарьПодМышью();
            if (i >= 0) {
               this.хват = i;
               this.под = null;
               this.навести((Узел)null, Util.getMeasuringTimeMs());
               return true;
            }
         }

         Узел n = this.найти();
         if (n != null) {
            this.взять(n);
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, кнопка);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int кнопка, double dx, double dy) {
      if (this.хват >= 0) {
         this.мышь(mouseX, mouseY);
         return true;
      } else {
         return super.mouseDragged(mouseX, mouseY, кнопка, dx, dy);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int кнопка) {
      if (кнопка == 0 && this.хват >= 0) {
         this.хват = -1;
         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, кнопка);
      }
   }

   private void взять(Узел n) {
      if (this.откр == -1L && this.отпир == null && this.взятие == null && this.вид(n) == MineScreen.Вид.МОЖНО) {
         if (!кирка(n) && MineProgress.взять(n.id())) {
            this.взятие = new Взятие(n, Util.getMeasuringTimeMs());
         } else {
            з((SoundEvent)SoundEvents.field_14624.comp_349(), 0.35, 0.7);
         }
      }
   }

   private void следующее() {
      if (this.откр == -1L && this.отпир == null) {
         int с = 0;

         for(int i = 1; i <= 4; ++i) {
            if (this.закрыта(i) && стенкаОткрыта(i)) {
               с = i;
               break;
            }
         }

         List<Узел> кто = new ArrayList();

         for(Узел n : УЗЛЫ) {
            if (!this.показУзлы.contains(n.id()) && доступен(n)) {
               if (с > 0) {
                  if (n.ст() != с + 1) {
                     continue;
                  }
               } else if (this.заСтенкой(n.ст())) {
                  continue;
               }

               кто.add(n);
            }
         }

         if (с > 0) {
            кто.sort(Comparator.comparingInt(Узел::ряд));
         } else {
            if (кто.isEmpty()) {
               return;
            }

            кто.sort(Comparator.comparingInt(Узел::ст).thenComparingInt(Узел::ряд));
         }

         List<Ломается> ломаются = new ArrayList();

         for(int j = 0; j < кто.size(); ++j) {
            ломаются.add(new Ломается((Узел)кто.get(j), (с > 0 ? (double)1150.0F : (double)150.0F) + (double)j * (double)300.0F));
         }

         this.под = null;
         this.навести((Узел)null, Util.getMeasuringTimeMs());
         this.отпир = new Отпир(с, ломаются);
      }
   }

   private double конецОтпирания() {
      double t = this.отпир.с > 0 ? Math.max((double)1350.0F, Math.max((double)1430.0F, (double)1150.0F)) : (double)0.0F;

      for(Ломается л : this.отпир.ломаются) {
         t = Math.max(t, л.t() + (double)250.0F + (double)900.0F);
      }

      return t;
   }

   private void отперто() {
      Отпир о = this.отпир;
      this.отпир = null;
      if (о.с > 0 && стенкаОткрыта(о.с)) {
         this.показСтенки.add(о.с);
      }

      for(Ломается л : о.ломаются) {
         if (доступен(л.n()) || MineProgress.взят(л.n().id())) {
            this.показУзлы.add(л.n().id());
         }
      }

      this.запомнитьПоказ();
      this.следующее();
   }

   private static void раз(Set<String> было, String ключ, double когда, double t, Runnable что) {
      if (t >= когда && было.add(ключ)) {
         что.run();
      }

   }

   private static void з(SoundEvent з, double громкость, double высота) {
      SkillSounds.звук(з, громкость, высота);
   }

   private static double разброс(double k) {
      return (double)1.0F + (double)SkillSounds.разброс() * k;
   }

   private void звукЗахода() {
      з((SoundEvent)SoundEvents.field_15204.comp_349(), 0.15, 1.6 * разброс(0.05));
   }

   private void звукиОткрытия(double t) {
      раз(this.былоОткр, "уголки", (double)0.0F, t, () -> з(SoundEvents.field_48793, (double)0.25F, (double)1.0F));
      раз(this.былоОткр, "табличка", (double)250.0F, t, () -> з(SoundEvents.field_15197, 0.15, 0.8));

      for(int i = 0; i < 5; ++i) {
         раз(this.былоОткр, "кружки" + i, (double)420.0F + (double)i * (double)80.0F, t, () -> з(SoundEvents.field_15197, 0.05, (double)1.0F + 0.1 * (double)i));
      }

   }

   private void звукиОтпирания(double тз) {
      Отпир о = this.отпир;
      if (о.с > 0) {
         раз(о.было, "тряска", (double)0.0F, тз, () -> з((SoundEvent)SoundEvents.field_15191.comp_349(), (double)0.25F, разброс(0.05)));
         раз(о.было, "поломка", (double)450.0F, тз, () -> з(SoundEvents.field_15075, (double)0.25F, 0.9));
         раз(о.было, "цепь", (double)530.0F, тз, () -> з(SoundEvents.field_48793, (double)0.25F, (double)1.0F));
      }

      for(int j = 0; j < о.ломаются.size(); ++j) {
         Ломается л = (Ломается)о.ломаются.get(j);
         раз(о.было, "узел-тряска" + j, л.t(), тз, () -> з((SoundEvent)SoundEvents.field_15191.comp_349(), (double)0.125F, (double)1.25F));
         раз(о.было, "узел-ломка" + j, л.t() + (double)250.0F, тз, () -> з(SoundEvents.field_15075, 0.15, 1.15 + 0.1 * (double)j));
      }

   }

   private void звукиВзятия(double т) {
      Взятие в = this.взятие;
      раз(в.было, "взял", (double)0.0F, т, () -> з(SoundEvents.field_22463, 0.4, разброс(0.05)));
      раз(в.было, "очко", (double)30.0F, т, () -> з(SoundEvents.field_14627, 0.22, 1.1));
   }

   private void часы(long now) {
      if (this.откр == Long.MIN_VALUE) {
         this.откр = now;
      }

      if (this.откр != -1L) {
         double t = (double)(now - this.откр);
         this.звукиОткрытия(t);
         if (t >= конецОткрытия()) {
            this.откр = -1L;
            if (this.киркаВспышка) {
               this.киркаВспышка = false;
               MineProgress.показатьКирку();
               this.взятие = new Взятие(узел("к1"), now);
            } else {
               this.следующее();
            }
         }
      } else if (this.взятие != null) {
         double т = (double)(now - this.взятие.t0);
         this.звукиВзятия(т);
         this.взятие.вспыхнул = true;
         if (т >= (double)760.0F) {
            this.взятие = null;
            this.следующее();
         }
      } else if (this.отпир != null) {
         if (this.отпир.t0 < 0L) {
            this.отпир.t0 = now;
         }

         double тз = (double)(now - this.отпир.t0);
         this.звукиОтпирания(тз);
         if (тз >= this.конецОтпирания()) {
            this.отперто();
         }
      }

      Узел н = this.найти();
      if (н != this.под) {
         this.под = н;
         this.навести(н, now);
         if (н != null) {
            this.звукЗахода();
            this.подсказкаС = now;
         }
      }

      this.шаг(now);
   }

   public void render(DrawContext g, int mouseX, int mouseY, float partialTick) {
      long now = Util.getMeasuringTimeMs();
      this.раскладка();
      if (this.хват < 0) {
         this.мышьX = Math.floor((double)(((float)mouseX - this.x0) / this.k));
         this.мышьY = Math.floor((double)(((float)mouseY - this.y0) / this.k));
      }

      this.часы(now);
      this.фонариШаг(now);
      double t = this.откр == -1L ? Double.POSITIVE_INFINITY : (double)(now - this.откр);
      double тз = this.отпир != null && this.отпир.t0 >= 0L ? (double)(now - this.отпир.t0) : (double)-1.0F;
      double аф = Double.isInfinite(t) ? (double)1.0F : плавно(зажать(t / (double)300.0F, (double)0.0F, (double)1.0F));
      this.фон(g, partialTick, аф);
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(this.x0, this.y0, 0.0F);
      pose.scale(this.k, this.k, 1.0F);
      this.сцена(g, t, тз, now);
      if (Double.isInfinite(t) && this.отпир == null && this.под != null) {
         this.подсказка(g, this.под, now, ((float)this.width - this.x0) / this.k, -this.y0 / this.k);
      }

      pose.pop();
      сброситьЦвет();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   private void фон(DrawContext g, float partialTick, double аф) {
      this.родитель.render(g, -10000, -10000, partialTick);
      g.draw();
      Framebuffer мир = this.client.getFramebuffer();
      boolean таять = аф < (double)1.0F;
      if (таять) {
         if (this.резкий == null || this.резкий.textureWidth != мир.textureWidth || this.резкий.textureHeight != мир.textureHeight) {
            if (this.резкий != null) {
               this.резкий.delete();
            }

            this.резкий = new SimpleFramebuffer(мир.textureWidth, мир.textureHeight, false, MinecraftClient.IS_SYSTEM_MAC);
         }

         GlStateManager._glBindFramebuffer(36008, мир.fbo);
         GlStateManager._glBindFramebuffer(36009, this.резкий.fbo);
         GlStateManager._glBlitFrameBuffer(0, 0, мир.textureWidth, мир.textureHeight, 0, 0, мир.textureWidth, мир.textureHeight, 16384, 9728);
         this.резкий.beginWrite(false);
         RenderSystem.colorMask(false, false, false, true);
         RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
         RenderSystem.clear(16384, MinecraftClient.IS_SYSTEM_MAC);
         RenderSystem.colorMask(true, true, true, true);
      } else if (this.резкий != null) {
         this.резкий.delete();
         this.резкий = null;
      }

      this.client.gameRenderer.renderBlur(partialTick);
      мир.beginWrite(false);
      картинка(g, ЗАТЕМНЕНИЕ, (double)0.0F, (double)0.0F, (double)this.width, (double)this.height, 0, 0, 512, 288, 512, 288);
      if (таять) {
         смешать();
         RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
         RenderSystem.setShaderTexture(0, this.резкий.getColorAttachment());
         Matrix4f м = g.getMatrices().peek().getPositionMatrix();
         float a = (float)((double)1.0F - аф);
         BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE_COLOR);
         bb.vertex(м, 0.0F, 0.0F, 0.0F).texture(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a);
         bb.vertex(м, 0.0F, (float)this.height, 0.0F).texture(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a);
         bb.vertex(м, (float)this.width, (float)this.height, 0.0F).texture(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a);
         bb.vertex(м, (float)this.width, 0.0F, 0.0F).texture(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a);
         BufferRenderer.drawWithGlobalProgram(bb.end());
      }

   }

   private static void смешать() {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
   }

   private static void кусок(DrawContext g, Identifier tex, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1, int tw, int th) {
      if (!(x1 <= x0) && !(y1 <= y0)) {
         смешать();
         RenderSystem.setShaderTexture(0, tex);
         RenderSystem.setShader(GameRenderer::getPositionTexProgram);
         квадрат(g, x0, y0, x1, y1, (float)(u0 / (double)tw), (float)(v0 / (double)th), (float)(u1 / (double)tw), (float)(v1 / (double)th));
      }
   }

   private static void квадрат(DrawContext g, double x0, double y0, double x1, double y1, float a0, float b0, float a1, float b1) {
      Matrix4f м = g.getMatrices().peek().getPositionMatrix();
      BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE);
      bb.vertex(м, (float)x0, (float)y0, 0.0F).texture(a0, b0);
      bb.vertex(м, (float)x0, (float)y1, 0.0F).texture(a0, b1);
      bb.vertex(м, (float)x1, (float)y1, 0.0F).texture(a1, b1);
      bb.vertex(м, (float)x1, (float)y0, 0.0F).texture(a1, b0);
      BufferRenderer.drawWithGlobalProgram(bb.end());
   }

   private static void картинка(DrawContext g, Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
      кусок(g, tex, x, y, x + w, y + h, (double)u, (double)v, (double)(u + uw), (double)(v + vh), tw, th);
   }

   private static void целиком(DrawContext g, Identifier tex, double x, double y, int w, int h) {
      картинка(g, tex, x, y, (double)w, (double)h, 0, 0, w, h, w, h);
   }

   private static void свет(DrawContext g, Identifier tex, double x0, double y0, double x1, double y1) {
      RenderSystem.enableBlend();
      RenderSystem.setShaderTexture(0, tex);
      RenderSystem.setShader(GameRenderer::getPositionTexProgram);
      RenderSystem.blendFuncSeparate(SrcFactor.ONE, DstFactor.ONE_MINUS_SRC_COLOR, SrcFactor.ZERO, DstFactor.ONE);
      квадрат(g, x0, y0, x1, y1, 0.0F, 0.0F, 1.0F, 1.0F);
      RenderSystem.defaultBlendFunc();
   }

   private static void спрайт(DrawContext g, Identifier s, int x, int y, int w, int h) {
      GuiAtlasManager атлас = MinecraftClient.getInstance().getGuiAtlasManager();
      Sprite sp = атлас.getSprite(s);
      if (!(атлас.getScaling(sp) instanceof Scaling.Stretch)) {
         смешать();
         g.drawGuiTexture(s, x, y, w, h);
      } else {
         double du = (double)((sp.getMaxU() - sp.getMinU()) / (float)sp.getContents().getWidth()) * (double)0.015625F;
         double dv = (double)((sp.getMaxV() - sp.getMinV()) / (float)sp.getContents().getHeight()) * (double)0.015625F;
         кусок(g, sp.getAtlasId(), (double)x, (double)y, (double)(x + w), (double)(y + h), (double)sp.getMinU() + du, (double)sp.getMinV() + dv, (double)sp.getMaxU() - du, (double)sp.getMaxV() - dv, 1, 1);
      }
   }

   private static void спрайтСлева(DrawContext g, Identifier s, int x, int y, int w, int h, int часть) {
      Sprite sp = MinecraftClient.getInstance().getGuiAtlasManager().getSprite(s);
      double du = (double)((sp.getMaxU() - sp.getMinU()) / (float)sp.getContents().getWidth()) * (double)0.015625F;
      double dv = (double)((sp.getMaxV() - sp.getMinV()) / (float)sp.getContents().getHeight()) * (double)0.015625F;
      double u1 = часть >= w ? (double)sp.getMaxU() - du : (double)(sp.getMinU() + (sp.getMaxU() - sp.getMinU()) * (float)часть / (float)w);
      кусок(g, sp.getAtlasId(), (double)x, (double)y, (double)(x + Math.min(часть, w)), (double)(y + h), (double)sp.getMinU() + du, (double)sp.getMinV() + dv, u1, (double)sp.getMaxV() - dv, 1, 1);
   }

   private static void заливка(DrawContext g, double x0, double y0, double x1, double y1, int argb) {
      if (!(x1 <= x0) && !(y1 <= y0)) {
         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate(x0, y0, (double)0.0F);
         pose.scale((float)(x1 - x0), (float)(y1 - y0), 1.0F);
         g.fill(0, 0, 1, 1, argb);
         pose.pop();
      }
   }

   private static int сАльфой(int argb, double a) {
      int aa = (int)Math.round((double)(argb >>> 24 & 255) * зажать(a, (double)0.0F, (double)1.0F));
      return aa << 24 | argb & 16777215;
   }

   private static void цвет(double r, double gg, double b, double a) {
      RenderSystem.setShaderColor((float)r, (float)gg, (float)b, (float)a);
   }

   private static void сброситьЦвет() {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private void ножницы(DrawContext g, double x0, double y0, double x1, double y1) {
      g.draw();
      Matrix4f м = g.getMatrices().peek().getPositionMatrix();
      Vector3f a = м.transformPosition((float)x0, (float)y0, 0.0F, new Vector3f());
      Vector3f b = м.transformPosition((float)x1, (float)y1, 0.0F, new Vector3f());
      double s = this.client.getWindow().getScaleFactor();
      int[] r = new int[]{(int)Math.round((double)Math.min(a.x, b.x) * s), (int)Math.round((double)Math.min(a.y, b.y) * s), (int)Math.round((double)Math.max(a.x, b.x) * s), (int)Math.round((double)Math.max(a.y, b.y) * s)};
      int[] над = (int[])this.ножницы.peek();
      if (над != null) {
         r = new int[]{Math.max(r[0], над[0]), Math.max(r[1], над[1]), Math.min(r[2], над[2]), Math.min(r[3], над[3])};
      }

      this.ножницы.push(r);
      this.ножницы(r);
   }

   private void безНожниц(DrawContext g) {
      g.draw();
      this.ножницы.pop();
      int[] над = (int[])this.ножницы.peek();
      if (над == null) {
         RenderSystem.disableScissor();
      } else {
         this.ножницы(над);
      }

   }

   private void ножницы(int[] r) {
      int H = this.client.getWindow().getFramebufferHeight();
      RenderSystem.enableScissor(r[0], H - r[3], Math.max(0, r[2] - r[0]), Math.max(0, r[3] - r[1]));
   }

   private void текст(DrawContext g, String s, double x, double y, int argb, boolean тень) {
      if (argb >>> 24 >= 4) {
         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate(x, y, (double)0.0F);
         g.drawText(this.textRenderer, s, 0, 0, argb, тень);
         pose.pop();
      }
   }

   private void обвести(DrawContext g, String s, double x, double y, int argb, double a) {
      int чёрный = сАльфой(-16777216, a);
      this.текст(g, s, x + (double)1.0F, y, чёрный, false);
      this.текст(g, s, x - (double)1.0F, y, чёрный, false);
      this.текст(g, s, x, y + (double)1.0F, чёрный, false);
      this.текст(g, s, x, y - (double)1.0F, чёрный, false);
      this.текст(g, s, x, y, сАльфой(argb, a), false);
   }

   private void сцена(DrawContext g, double t, double тз, long now) {
      boolean открыто = Double.isInfinite(t);
      double[] пол = открыто ? new double[]{(double)188.0F, (double)125.0F} : размерОкна(t);
      double X = (double)188.0F - пол[0];
      double Y = (double)125.0F - пол[1];
      double w = (double)2.0F * пол[0];
      double h = (double)2.0F * пол[1];
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(188.0F, 125.0F, 0.0F);
      pose.scale((float)(пол[0] / (double)188.0F), (float)(пол[1] / (double)125.0F), 1.0F);
      картинка(g, ТЕНЬ_ОКНА, (double)-208.0F, (double)-145.0F, (double)416.0F, (double)290.0F, 0, 0, 832, 580, 832, 580);
      pose.pop();
      double вx = X + (double)12.0F;
      double вy = Y + (double)12.0F;
      double вw = w - (double)24.0F;
      double вh = h - (double)24.0F;
      if (вw > (double)0.0F && вh > (double)0.0F) {
         заливка(g, this.пкс(вx), this.пкс(вy), this.пкс(вx + вw), this.пкс(вy + вh), -15856624);
         this.ножницы(g, вx, вy, вx + вw, вy + вh);
         картинка(g, ШАПКА, (double)-116.0F, this.пкс(вy), (double)608.0F, (double)40.0F, 0, 0, 608, 40, 608, 40);
         this.рельсыВШапке(g, X, w, вx, вy, вw, Math.min(вh, (double)40.0F));
         this.выступыШапки(g, вy);

         for(int i = 0; i < 5; ++i) {
            double а = плавно(зажать((t - (double)330.0F - (double)i * (double)70.0F) / (double)180.0F, (double)0.0F, (double)1.0F));
            if (!(а <= (double)0.0F)) {
               int xa = i == 0 ? 0 : 1 + i * 70;
               int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
               цвет((double)1.0F, (double)1.0F, (double)1.0F, а);
               картинка(g, СТУПЕНИ, (double)(12 + xa), (double)52.0F, (double)(xb - xa), (double)186.0F, xa * 4, 0, (xb - xa) * 4, 744, 1408, 744);
               сброситьЦвет();
            }
         }

         this.безНожниц(g);
      }

      if (w == (double)376.0F && h == (double)250.0F) {
         картинка(g, РАМКА, this.пкс(X - (double)2.0F), this.пкс(Y - (double)2.0F), (double)380.0F, (double)254.0F, 0, 0, 380, 254, 380, 254);
      } else {
         double РШ = (double)632.0F;
         double РВ = (double)506.0F;
         double Б = (double)14.0F;
         double Бт = Б + (double)2.0F;
         double дw = Math.min(w + (double)2.0F, РШ + (double)2.0F);
         double дh = Math.min(h + (double)2.0F, РВ + (double)2.0F);
         this.полоса(g, (double)1.0F, (double)2.0F + РВ / (double)2.0F - дh / (double)2.0F, Бт, дh, X - (double)1.0F, (double)125.0F - дh / (double)2.0F);
         this.полоса(g, (double)2.0F + РШ - (double)12.0F - (double)1.0F, (double)2.0F + РВ / (double)2.0F - дh / (double)2.0F, Б, дh, X + w - (double)12.0F - (double)1.0F, (double)125.0F - дh / (double)2.0F);
         this.полоса(g, (double)2.0F + РШ / (double)2.0F - дw / (double)2.0F, (double)1.0F, дw, Бт, (double)188.0F - дw / (double)2.0F, Y - (double)1.0F);
         this.полоса(g, (double)2.0F + РШ / (double)2.0F - дw / (double)2.0F, (double)2.0F + РВ - (double)12.0F - (double)1.0F, дw, Б, (double)188.0F - дw / (double)2.0F, Y + h - (double)12.0F - (double)1.0F);
      }

      this.скобы(g, X, Y, w, h);
      this.уголок(g, 0, X - (double)2.0F, Y - (double)2.0F);
      this.уголок(g, 1, X + w + (double)2.0F - (double)30.0F, Y - (double)2.0F);
      this.уголок(g, 2, X - (double)2.0F, Y + h + (double)2.0F - (double)30.0F);
      this.уголок(g, 3, X + w + (double)2.0F - (double)30.0F, Y + h + (double)2.0F - (double)30.0F);
      double ао = плавно(зажать((t - (double)330.0F) / (double)200.0F, (double)0.0F, (double)1.0F));
      if (ао > (double)0.0F) {
         this.опыт(g, ао);
      }

      this.связи(g, t);
      List<Узел> видны = new ArrayList();
      Map<Узел, double[]> мера = new HashMap();

      for(Узел n : УЗЛЫ) {
         double q = открыто ? (double)1.0F : (t - началоКружка(n.ст(), n.ряд())) / (double)600.0F;
         double м = q <= (double)0.0F ? (double)0.0F : (q >= (double)1.0F ? (double)1.0F : упруго(q, (double)1.25F, 0.8));
         if (Math.abs(м - (double)1.0F) < 0.005) {
            м = (double)1.0F;
         }

         if (м > 0.001) {
            видны.add(n);
            мера.put(n, new double[]{м, зажать(q * (double)4.0F, (double)0.0F, (double)1.0F)});
         }
      }

      Узел берётся = this.взятие != null && открыто ? this.взятие.n : null;

      for(Узел n : видны) {
         if (n != берётся) {
            double[] ма = (double[])мера.get(n);
            pose.push();
            pose.translate(n.cx(), n.cy() + 2.0F, 0.0F);
            pose.scale((float)ма[0], (float)ма[0], 1.0F);
            цвет((double)1.0F, (double)1.0F, (double)1.0F, ма[1]);
            спрайт(g, ТЕНЬ_КРУЖКА, -26, -26, 52, 52);
            сброситьЦвет();
            pose.pop();
         }
      }

      for(Узел n : видны) {
         if (n != берётся) {
            double м = ((double[])мера.get(n))[0];
            pose.push();
            pose.translate(n.cx(), n.cy(), 0.0F);
            pose.scale((float)м, (float)м, 1.0F);
            спрайт(g, this.кольцо(n, открыто ? рост(this.ход(n).v) : 0, false), -24, -24, 48, 48);
            pose.pop();
         }
      }

      List<Узел> поПорядку = new ArrayList(видны);
      поПорядку.sort(Comparator.comparingDouble((nx) -> this.ход(nx).v));
      int слой = 0;

      for(Узел n : поПорядку) {
         pose.push();
         pose.translate(0.0F, 0.0F, (float)(30 + 30 * слой++));
         double м = ((double[])мера.get(n))[0];
         if (n == берётся) {
            this.взятиеКадр(g, n, now);
         } else if (м < (double)1.0F) {
            pose.push();
            pose.translate(n.cx(), n.cy(), 0.0F);
            pose.scale((float)м, (float)м, 1.0F);
            pose.translate(-n.cx(), -n.cy(), 0.0F);
            this.значокВПокое(g, n);
            this.замок(g, n, тз);
            pose.pop();
         } else {
            this.инструменты(g, n, открыто ? this.ход(n).v : (double)0.0F);
            this.замок(g, n, тз);
         }

         pose.pop();
      }

      pose.push();
      pose.translate(0.0F, 0.0F, 600.0F);
      this.завеса(g, t, тз, X, Y, w, h);
      g.draw();
      this.рисоватьФонари(g, X, Y, w, h);
      double pt = открыто ? (double)1.0F : (t - (double)250.0F) / (double)420.0F;
      if (pt > (double)0.0F) {
         double м = pt >= (double)1.0F ? (double)1.0F : упруго(pt, (double)1.25F, 0.8);
         if (Math.abs(м - (double)1.0F) < 0.005) {
            м = (double)1.0F;
         }

         double тx = (double)116.0F;
         double тy = Y - (double)7.0F;
         if (м == (double)1.0F) {
            this.табличка(g, this.пкс(тx), this.пкс(тy));
         } else if (м > 0.001) {
            pose.push();
            pose.translate(тx + (double)72.0F, тy + (double)13.0F, (double)0.0F);
            pose.scale((float)м, (float)м, 1.0F);
            this.табличка(g, (double)-72.0F, (double)-13.0F);
            pose.pop();
         }
      }

      if (тз >= (double)0.0F) {
         this.осколкиЗамка(g, тз);
      }

      pose.pop();
   }

   private void полоса(DrawContext g, double sx, double sy, double sw, double sh, double dx, double dy) {
      if (sw > (double)0.0F && sh > (double)0.0F) {
         кусок(g, РАМКА_ШИРЕ, this.пкс(dx), this.пкс(dy), this.пкс(dx + sw), this.пкс(dy + sh), sx, sy, sx + sw, sy + sh, 636, 510);
      }

   }

   private void уголок(DrawContext g, int i, double x, double y) {
      картинка(g, УГОЛКИ[i], this.пкс(x), this.пкс(y), (double)30.0F, (double)30.0F, 0, 0, 30, 30, 30, 30);
   }

   private void скобы(DrawContext g, double X, double Y, double w, double h) {
      int пол = 3;

      for(double sy : new double[]{Y + (double)12.0F + (double)40.0F - (double)пол, Y + (double)12.0F + (double)40.0F + Math.floor((h - (double)24.0F - (double)40.0F) / (double)2.0F) - (double)пол}) {
         if (sy > Y + (double)30.0F && sy + (double)7.0F < Y + h - (double)30.0F) {
            целиком(g, СКОБА_СТОЙКА, this.пкс(X - (double)2.0F), this.пкс(sy - (double)1.0F), 16, 9);
            целиком(g, СКОБА_СТОЙКА, this.пкс(X + w - (double)12.0F - (double)2.0F), this.пкс(sy - (double)1.0F), 16, 9);
         }
      }

      for(double sx : new double[]{X + Math.floor(w / (double)4.0F) - (double)пол, X + Math.floor((double)3.0F * w / (double)4.0F) - (double)пол}) {
         if (sx > X + (double)30.0F && sx + (double)7.0F < X + w - (double)30.0F) {
            целиком(g, СКОБА_БАЛКА, this.пкс(sx - (double)1.0F), this.пкс(Y - (double)2.0F), 9, 16);
            целиком(g, СКОБА_БАЛКА, this.пкс(sx - (double)1.0F), this.пкс(Y + h - (double)12.0F - (double)2.0F), 9, 16);
         }
      }

   }

   private void рельсыВШапке(DrawContext g, double X, double w, double вx, double вy, double вw, double шh) {
      if (!(шh <= (double)0.0F)) {
         this.ножницы(g, вx, вy, вx + вw, вy + шh);
         double тw = (double)64.0F;
         double тh = (double)34.0F;
         double y = вy + (double)4.0F;

         for(int сторона = 0; сторона < 2; ++сторона) {
            double cx = сторона == 0 ? X + (double)74.0F : X + w - (double)74.0F;
            double x = (double)Math.round(cx - (double)28.0F);
            double тx = сторона == 0 ? x - (double)4.0F : x - (double)4.0F + (double)2.0F;
            картинка(g, сторона == 0 ? ТЕНЬ_РЕЛЬСОВ_Л : ТЕНЬ_РЕЛЬСОВ_П, тx, y - (double)4.0F, тw, тh, 0, 0, 256, 136, 256, 136);
            целиком(g, сторона == 0 ? РЕЛЬСЫ_Л : РЕЛЬСЫ_П, this.пкс(x), this.пкс(y), 56, 26);
         }

         this.безНожниц(g);
      }
   }

   private void выступыШапки(DrawContext g, double вy) {
      картинка(g, ВЫСТУП_НИЗ, (double)-116.0F, this.пкс(вy + (double)25.0F), (double)608.0F, (double)13.0F, 0, 0, 608, 13, 608, 13);
      картинка(g, ВЫСТУП_ДОСКА, (double)-116.0F, this.пкс(вy), (double)608.0F, (double)9.0F, 0, 0, 608, 9, 608, 9);
   }

   private void табличка(DrawContext g, double x, double y) {
      картинка(g, ТАБЛ, x, y, (double)144.0F, (double)26.0F, 0, 0, 144, 26, 144, 26);
      картинка(g, ТАБЛ_ТЕНЬ, x, y, (double)144.0F, (double)26.0F, 0, 0, 576, 104, 576, 104);
      картинка(g, ТАБЛ_БУКВЫ, x, y, (double)144.0F, (double)26.0F, 0, 0, 144, 26, 144, 26);
   }

   private void опыт(DrawContext g, double а) {
      int ox = 188;
      int oy = 43;
      цвет((double)1.0F, (double)1.0F, (double)1.0F, а);
      спрайт(g, ОПЫТ_ФОН, ox - 91, oy, 182, 5);
      int пw = (int)Math.floor((double)(182.0F * MineProgress.доля()));
      if (пw > 0) {
         спрайтСлева(g, ОПЫТ, ox - 91, oy, 182, 5, пw);
      }

      сброситьЦвет();
      String ур = String.valueOf(MineProgress.уровень());
      this.обвести(g, ур, (double)(ox - this.textRenderer.getWidth(ур) / 2 + 1), (double)(oy - 9), -8323296, а);
      int очки = MineProgress.очки();
      if (очки > 0) {
         String тк = "Очки: " + очки;
         this.текст(g, тк, (double)(356 - this.textRenderer.getWidth(тк)), (double)(oy - 2), сАльфой(-8323296, а), true);
      }

   }

   private static List<int[]> точкиПути(int[][] p) {
      List<int[]> out = new ArrayList();

      for(int k = 1; k < p.length; ++k) {
         int x0 = p[k - 1][0];
         int y0 = p[k - 1][1];
         int x1 = p[k][0];
         int y1 = p[k][1];
         int dx = Integer.signum(x1 - x0);
         int dy = Integer.signum(y1 - y0);
         int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));

         for(int i = k == 1 ? 0 : 1; i <= n; ++i) {
            out.add(new int[]{x0 + dx * i, y0 + dy * i});
         }
      }

      return out;
   }

   private static List<Связь> связи() {
      if (связиВсе != null) {
         return связиВсе;
      } else {
         List<Связь> все = new ArrayList();

         for(int r = 0; r < 4; ++r) {
            if (!БЕЗ_СВЯЗЕЙ.contains(r)) {
               List<Узел> ряд = new ArrayList();

               for(Узел n : УЗЛЫ) {
                  if (n.ряд() == r) {
                     ряд.add(n);
                  }
               }

               ряд.sort(Comparator.comparingInt(Узел::ст));

               for(int k = 1; k < ряд.size(); ++k) {
                  Узел a = (Узел)ряд.get(k - 1);
                  Узел b = (Узел)ряд.get(k);
                  все.add(new Связь(a, b, точкиПути(new int[][]{{(int)a.cx(), (int)a.cy()}, {(int)b.cx(), (int)b.cy()}})));
               }
            }
         }

         for(Узел n : УЗЛЫ) {
            if (n.нужен() != null) {
               Узел a = узел(n.нужен());
               int ax = (int)a.cx();
               int ay = (int)a.cy();
               int bx = (int)n.cx();
               int by = (int)n.cy();
               int d = 4;
               int x = ax - 26;
               int вн = by == ay ? 1 : Integer.signum(by - ay);
               все.add(new Связь(a, n, точкиПути(new int[][]{{ax, ay}, {x + d, ay}, {x, ay + вн * d}, {x, by - вн * d}, {x + d, by}, {bx, by}})));
            }
         }

         связиВсе = все;
         return все;
      }
   }

   private void связи(DrawContext g, double t) {
      boolean открыто = Double.isInfinite(t);
      List<Связь> все = связи();
      int[] сколько = new int[все.size()];

      for(int i = 0; i < все.size(); ++i) {
         Связь с = (Связь)все.get(i);
         double доля = (double)1.0F;
         if (!открыто) {
            double t0 = началоКружка(с.a().ст(), с.a().ряд()) + (double)150.0F;
            double t1 = началоКружка(с.b().ст(), с.b().ряд()) + (double)150.0F;
            доля = зажать((t - t0) / Math.max((double)1.0F, t1 - t0), (double)0.0F, (double)1.0F);
         }

         сколько[i] = (int)Math.ceil((double)с.точки().size() * доля);
      }

      g.draw(() -> {
         for(int i = 0; i < все.size(); ++i) {
            for(int j = 0; j < сколько[i]; ++j) {
               int[] p = (int[])((Связь)все.get(i)).точки().get(j);
               g.fill(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, -956301312);
            }
         }

         for(int i = 0; i < все.size(); ++i) {
            Связь с = (Связь)все.get(i);
            int c = this.открыт(с.a()) && this.открыт(с.b()) ? -1 : -8224120;

            for(int j = 0; j < сколько[i]; ++j) {
               int[] p = (int[])с.точки().get(j);
               g.fill(p[0], p[1], p[0] + 1, p[1] + 1, c);
            }
         }

      });
   }

   private Identifier кольцо(Узел n, int рост, boolean белое) {
      int var10000 = n.ст();
      return McFriend.id("skills/fight/ring_" + var10000 + "_" + рост + (белое ? "_white" : (this.вид(n) == MineScreen.Вид.ЕСТЬ ? "" : "_dark")));
   }

   private void предмет(DrawContext g, String имя, float рукX, float рукY, double x, double y, double мас, double угол, boolean тёмный, double тень, double a) {
      if (!(a <= 0.001)) {
         MatrixStack pose = g.getMatrices();
         pose.push();
         double px = (double)рукX * мас;
         double py = (double)рукY * мас;
         pose.translate(x + px, y + py, (double)0.0F);
         if (угол != (double)0.0F) {
            pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)угол));
         }

         pose.translate((double)-16.0F * мас - px, (double)-16.0F * мас - py, (double)0.0F);
         Identifier tex = т("icon_" + имя + (тёмный && тень <= (double)0.0F ? "_dark" : ""));
         if (тень > (double)0.0F) {
            цвет((double)0.0F, (double)0.0F, (double)0.0F, тень * a);
         } else {
            цвет((double)1.0F, (double)1.0F, (double)1.0F, a);
         }

         картинка(g, tex, (double)0.0F, (double)0.0F, (double)32.0F * мас, (double)32.0F * мас, 0, 0, 128, 128, 128, 128);
         сброситьЦвет();
         pose.pop();
      }
   }

   private void значокВПокое(DrawContext g, Узел n) {
      boolean тёмный = this.вид(n) != MineScreen.Вид.ЕСТЬ;
      double x = (double)(n.cx() + (float)n.sx());
      double y = (double)(n.cy() + (float)n.sy());
      this.предмет(g, n.значок(), n.рукX(), n.рукY(), x, y + (double)2.0F, (double)1.0F, (double)0.0F, false, 0.6, (double)1.0F);
      this.предмет(g, n.значок(), n.рукX(), n.рукY(), x, y, (double)1.0F, (double)0.0F, тёмный, (double)0.0F, (double)1.0F);
   }

   private void инструменты(DrawContext g, Узел n, double f) {
      if (f <= 0.001) {
         this.значокВПокое(g, n);
      } else {
         Вид в = this.вид(n);
         boolean тёмный = в != MineScreen.Вид.ЕСТЬ;
         double свет = в == MineScreen.Вид.МОЖНО ? Math.min((double)1.0F, Math.max((double)0.0F, f)) : (double)0.0F;
         double cx = (double)(n.cx() + (float)n.sx());
         double cy = (double)(n.cy() + (float)n.sy()) - f;
         double к = (double)1.0F + 0.12 * f;
         double кт = (double)1.0F + 0.04 * f;
         double сдв = (double)2.0F + f;
         double ал = Math.min((double)1.0F, Math.max((double)0.0F, f * (double)4.0F));
         double тень = 0.6 - 0.1 * f;
         boolean пара = n.веер().size() == 1;
         double своё = пара ? (double)(-((Веер)n.веер().get(0)).угол() / 2.0F) : (double)0.0F;

         for(Веер вр : n.веер()) {
            double угол = (double)(пара ? вр.угол() / 2.0F : вр.угол()) * f;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy + сдв, кт, угол, false, тень, ал);
         }

         this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy + сдв, кт, своё * f, false, тень, (double)1.0F);

         for(Веер вр : n.веер()) {
            double угол = (double)(пара ? вр.угол() / 2.0F : вр.угол()) * f;
            this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy, к, угол, тёмный, (double)0.0F, ал);
            if (свет > (double)0.0F) {
               this.предмет(g, вр.значок(), n.рукX(), n.рукY(), cx, cy, к, угол, false, (double)0.0F, ал * свет);
            }
         }

         this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy, к, своё * f, тёмный, (double)0.0F, (double)1.0F);
         if (свет > (double)0.0F) {
            this.предмет(g, n.значок(), n.рукX(), n.рукY(), cx, cy, к, своё * f, false, (double)0.0F, свет);
         }

      }
   }

   private void замок(DrawContext g, Узел n, double тз) {
      if (this.вид(n) == MineScreen.Вид.НЕТ) {
         double dx = (double)0.0F;
         double dy = (double)0.0F;
         if (this.отпир != null && тз >= (double)0.0F) {
            for(Ломается л : this.отпир.ломаются) {
               if (л.n() == n) {
                  if (тз >= л.t() + (double)250.0F) {
                     return;
                  }

                  if (тз >= л.t()) {
                     double τ = тз - л.t();
                     dx = 0.8 * Math.sin(τ / (double)40.0F * (double)2.0F * Math.PI);
                     dy = 0.3 * Math.sin(τ / (double)33.0F * (double)2.0F * Math.PI);
                  }
               }
            }
         }

         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate((double)(n.cx() - 5.0F) + dx, (double)(n.cy() - 7.0F) + dy, (double)0.0F);
         цвет((double)0.0F, (double)0.0F, (double)0.0F, 0.7);
         спрайт(g, ЗАМОК, 1, 1, 10, 14);
         сброситьЦвет();
         спрайт(g, ЗАМОК, 0, 0, 10, 14);
         pose.pop();
      }
   }

   private double тусклость(int ст, double тз) {
      int k = 0;
      boolean сОтпиром = false;

      for(int с = 1; с < ст; ++с) {
         if (this.закрыта(с)) {
            ++k;
            if (this.отпир != null && this.отпир.с == с) {
               сОтпиром = true;
            }
         }
      }

      if (k == 0) {
         return (double)0.0F;
      } else if (сОтпиром && тз >= (double)0.0F) {
         double p = плавно(зажать((тз - (double)750.0F) / (double)400.0F, (double)0.0F, (double)1.0F));
         return ТЕМНЕЕ[k] + (ТЕМНЕЕ[k - 1] - ТЕМНЕЕ[k]) * p;
      } else {
         return ТЕМНЕЕ[k];
      }
   }

   private void завеса(DrawContext g, double t, double тз, double X, double Y, double w, double h) {
      boolean открыто = Double.isInfinite(t);
      double x0 = (double)12.0F;
      double y0 = (double)12.0F;
      double x1 = (double)364.0F;
      double y1 = (double)238.0F;
      if (!открыто) {
         x0 = Math.max(x0, X + (double)12.0F);
         x1 = Math.max(x0, Math.min(x1, X + w - (double)12.0F));
         y0 = Math.max(y0, Y + (double)12.0F);
         y1 = Math.max(y0, Math.min(y1, Y + h - (double)12.0F));
      }

      this.ножницы(g, x0, y0, x1, y1);

      for(int i = 1; i < 5; ++i) {
         double тс = this.тусклость(i + 1, тз);
         if (!(тс <= (double)0.0F)) {
            double а = открыто ? (double)1.0F : плавно(зажать((t - (double)330.0F - (double)i * (double)70.0F) / (double)180.0F, (double)0.0F, (double)1.0F));
            if (!(а <= (double)0.0F)) {
               int xa = 1 + i * 70;
               int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
               g.fill(12 + xa, 52, 12 + xb, 238, сАльфой(-16251382, тс));
            }
         }
      }

      this.стенки(g, t, тз);
      this.безНожниц(g);
      this.замкиСтенок(g, t, тз);
   }

   private void стенки(DrawContext g, double t, double тз) {
      boolean открыто = Double.isInfinite(t);
      int поднята = 68;
      int вц = (int)Math.ceil((double)19.5F) * 12;

      for(int с = 1; с <= 4; ++с) {
         double а = открыто ? (double)1.0F : плавно(зажать((t - (double)330.0F - (double)с * (double)70.0F) / (double)180.0F, (double)0.0F, (double)1.0F));
         if (!(а <= (double)0.0F)) {
            double конец = this.закрыта(с) ? (double)238.0F : (double)поднята;
            if (this.отпир != null && тз >= (double)0.0F && this.отпир.с == с) {
               конец = (double)238.0F - (double)(238 - поднята) * цепьХод((тз - (double)530.0F) / (double)900.0F);
            }

            double вид = конец - (double)52.0F;
            if (!(вид <= (double)0.0F)) {
               int шов = 13 + с * 70;
               double ys = (double)52.0F - ((double)вц - вид) % (double)12.0F;

               for(int тень = 1; тень >= 0; --тень) {
                  this.ножницы(g, (double)(шов - 3 + тень), (double)(52 + тень), (double)(шов + 3 + тень), (double)(52 + тень) + вид);
                  if (тень == 1) {
                     цвет((double)0.0F, (double)0.0F, (double)0.0F, (double)0.5F * а);
                  } else {
                     цвет((double)1.0F, (double)1.0F, (double)1.0F, а);
                  }

                  for(double y = ys; y < (double)52.0F + вид; y += (double)12.0F) {
                     картинка(g, ЦЕПЬ, (double)(шов - 3 + тень), y + (double)тень, (double)6.0F, (double)12.0F, 0, 0, 6, 12, 6, 12);
                  }

                  сброситьЦвет();
                  this.безНожниц(g);
               }
            }
         }
      }

   }

   private void замкиСтенок(DrawContext g, double t, double тз) {
      boolean открыто = Double.isInfinite(t);
      double сер = (double)145.0F;
      MatrixStack pose = g.getMatrices();

      for(int с = 1; с <= 4; ++с) {
         boolean отпир = this.отпир != null && тз >= (double)0.0F && this.отпир.с == с;
         if ((this.закрыта(с) || отпир) && (!отпир || !(тз >= (double)450.0F))) {
            double q = открыто ? (double)1.0F : (t - началоКружка(с + 1, 0)) / (double)600.0F;
            double м = q <= (double)0.0F ? (double)0.0F : (q >= (double)1.0F ? (double)1.0F : упруго(q, (double)1.25F, 0.8));
            if (Math.abs(м - (double)1.0F) < 0.005) {
               м = (double)1.0F;
            }

            if (!(м <= 0.001)) {
               double dx = (double)0.0F;
               double dy = (double)0.0F;
               if (отпир) {
                  double сила = (double)1.5F * Math.min((double)1.0F, 0.35 + тз / (double)450.0F);
                  dx = сила * Math.sin(тз / (double)45.0F * (double)2.0F * Math.PI);
                  dy = 0.35 * сила * Math.sin(тз / (double)37.0F * (double)2.0F * Math.PI);
               }

               String число = String.valueOf(отпир ? 0 : осталось(с));
               pose.push();
               pose.translate((double)(13 + с * 70) + dx, сер + dy, (double)0.0F);
               pose.scale((float)м, (float)м, 1.0F);
               pose.translate(-10.0F, -14.0F, 0.0F);
               pose.push();
               pose.scale(2.0F, 2.0F, 1.0F);
               цвет((double)0.0F, (double)0.0F, (double)0.0F, 0.48999999999999994);
               спрайт(g, ЗАМОК, 1, 1, 10, 14);
               сброситьЦвет();
               спрайт(g, ЗАМОК, 0, 0, 10, 14);
               pose.pop();
               this.обвести(g, число, (double)Math.round((double)10.0F - (double)(this.textRenderer.getWidth(число) - 1) / (double)2.0F), (double)17.0F, -1, (double)1.0F);
               pose.pop();
            }
         }
      }

   }

   private void осколкиЗамка(DrawContext g, double тз) {
      if (this.отпир != null) {
         double T = 0.9;
         this.ножницы(g, (double)12.0F, (double)12.0F, (double)364.0F, (double)238.0F);
         if (this.отпир.с > 0) {
            this.груда(g, (List)ОСКОЛКИ_СТЕНОК.get(this.отпир.с - 1), (double)(13 + this.отпир.с * 70), (double)145.0F, (тз - (double)450.0F) / (double)1000.0F, 4, T);
         }

         for(int j = 0; j < this.отпир.ломаются.size(); ++j) {
            Ломается л = (Ломается)this.отпир.ломаются.get(j);
            this.груда(g, (List)ОСКОЛКИ_УЗЛА.get(j % ОСКОЛКИ_УЗЛА.size()), (double)л.n().cx(), (double)л.n().cy(), (тз - л.t() - (double)250.0F) / (double)1000.0F, 2, T);
         }

         this.безНожниц(g);
      }
   }

   private void груда(DrawContext g, List<Осколок> куски, double x0, double y0, double τ, int кус, double T) {
      if (!(τ < (double)0.0F) && !(τ > T)) {
         double а = τ < T * 0.66 ? (double)1.0F : Math.max((double)0.0F, (double)1.0F - (τ - T * 0.66) / (T * 0.34));
         MatrixStack pose = g.getMatrices();
         цвет((double)1.0F, (double)1.0F, (double)1.0F, а);

         for(Осколок о : куски) {
            double x = this.пкс(x0 + о.x0() + о.vx() * τ);
            double y = this.пкс(y0 + о.y0() + о.vy() * τ + (double)450.0F * τ * τ);
            if (кус == 4) {
               картинка(g, ЗАМОК_НОЛЬ, x, y, (double)4.0F, (double)4.0F, о.u(), о.v(), 4, 4, 20, 28);
            } else {
               pose.push();
               pose.translate(x, y, (double)0.0F);
               смешать();
               g.drawGuiTexture(ЗАМОК, 10, 14, о.u(), о.v(), 0, 0, 2, 2);
               pose.pop();
            }
         }

         сброситьЦвет();
      }
   }

   private void взятиеКадр(DrawContext g, Узел n, long now) {
      double т = (double)(now - this.взятие.t0);
      double s = т < (double)70.0F ? (double)1.0F + 0.16 * ((double)1.0F - Math.pow((double)1.0F - т / (double)70.0F, (double)2.0F)) : (double)1.0F + FightScreen.качание((т - (double)70.0F) / (double)1000.0F, 0.16, (double)9.0F, 24.1660973353061);
      if (Math.abs(s - (double)1.0F) < 0.004) {
         s = (double)1.0F;
      }

      double бел = т < (double)260.0F ? 0.9 * Math.pow((double)1.0F - т / (double)260.0F, (double)2.0F) : (double)0.0F;
      double f = this.ход(n).v;
      int р = рост(f);
      float cx = n.cx();
      float cy = n.cy();
      MatrixStack pose = g.getMatrices();
      pose.push();
      pose.translate(cx, cy, 0.0F);
      pose.scale((float)s, (float)s, 1.0F);
      pose.translate(-cx, -cy, 0.0F);
      спрайт(g, ТЕНЬ_КРУЖКА, (int)cx - 26, (int)cy - 24, 52, 52);
      спрайт(g, this.кольцо(n, р, false), (int)cx - 24, (int)cy - 24, 48, 48);
      if (бел > (double)0.0F) {
         цвет((double)1.0F, (double)1.0F, (double)1.0F, бел);
         спрайт(g, this.кольцо(n, р, true), (int)cx - 24, (int)cy - 24, 48, 48);
         сброситьЦвет();
      }

      this.инструменты(g, n, f);
      pose.pop();
      this.ножницы(g, (double)12.0F, (double)12.0F, (double)364.0F, (double)238.0F);

      for(Искра и : this.взятие.искры) {
         if (!(т > и.жизнь())) {
            double τ = т / (double)1000.0F;
            double q = т / и.жизнь();
            double x = this.пкс((double)cx + и.x0() + и.vx() * τ);
            double y = this.пкс((double)cy + и.y0() + и.vy() * τ + (double)450.0F * τ * τ);
            double а = q < 0.7 ? (double)1.0F : Math.max((double)0.0F, (double)1.0F - (q - 0.7) / 0.3);
            заливка(g, x, y, x + (double)и.р(), y + (double)и.р(), сАльфой(и.цв(), а));
         }
      }

      this.безНожниц(g);
   }

   private static Место[] местаФонарей(double X, double Y, double w, double h) {
      Место[] все = new Место[4];
      int пол = 3;
      if (w >= (double)104.0F && h >= (double)64.0F) {
         double пy = Y + (double)12.0F + (double)1.0F + (double)6.0F;
         все[0] = new Место(X + (double)36.0F, пy, 0, ЗВЕНЬЯ_ВЕРХ, 1, (Identifier)null, (double)0.0F, (double)0.0F);
         все[1] = new Место(X + w - (double)36.0F, пy, 0, ЗВЕНЬЯ_ВЕРХ, 1, (Identifier)null, (double)0.0F, (double)0.0F);
      }

      double sy = Y + (double)12.0F + (double)40.0F + Math.floor((h - (double)24.0F - (double)40.0F) / (double)2.0F) - (double)пол;
      if (sy > Y + (double)30.0F && sy + (double)50.0F < Y + h - (double)30.0F) {
         int цепь = 12;
         все[2] = new Место(X + (double)12.0F + (double)7.0F, sy + (double)7.0F, цепь, ЗВЕНЬЯ_БОК, 2, КРЮК_Л, X + (double)12.0F - (double)1.0F, sy);
         все[3] = new Место(X + w - (double)12.0F - (double)8.0F, sy + (double)7.0F, цепь, ЗВЕНЬЯ_БОК, 2, КРЮК_П, X + w - (double)12.0F - (double)10.0F, sy);
      }

      return все;
   }

   private static double длина(Место м) {
      double s = (double)0.0F;

      for(Звено з : м.звенья()) {
         s += з.L();
      }

      return s;
   }

   private static double[][] точкиФонаря(Место м, double[] углы) {
      int n = м.звенья().length;
      double[] xs = new double[n];
      double[] ys = new double[n];
      double x = м.px();
      double y = м.py();

      for(int k = 0; k < n; ++k) {
         double а = углы != null ? углы[k] : (double)0.0F;
         x += м.звенья()[k].L() * Math.sin(а);
         y += м.звенья()[k].L() * Math.cos(а);
         xs[k] = x;
         ys[k] = y;
      }

      return new double[][]{xs, ys};
   }

   private static double[] углыФонаря(Место м, Фонарь ф) {
      int n = м.звенья().length;
      double[] out = new double[n];
      double x = м.px();
      double y = м.py();

      for(int k = 0; k < n; ++k) {
         out[k] = Math.atan2(ф.x[k] - x, ф.y[k] - y);
         x = ф.x[k];
         y = ф.y[k];
      }

      return out;
   }

   private static double[] стеклоФонаря(Место м, Фонарь ф) {
      double[][] т = ф != null && ф.x != null && ф.x.length == м.звенья().length ? точкиФонаря(м, углыФонаря(м, ф)) : точкиФонаря(м, (double[])null);
      int n = т[0].length;
      return new double[]{т[0][n - 1], т[1][n - 1]};
   }

   private double[] цельРуки(Место м, Фонарь ф) {
      double R = (double)0.0F;

      for(int k = 0; k <= м.хватЗа(); ++k) {
         R += м.звенья()[k].L();
      }

      double смX = ф.смещение ? ф.смX : (double)0.0F;
      double смY = ф.смещение ? ф.смY : (double)0.0F;
      double x = this.мышьX + (double)0.5F + смX - м.px();
      double y = this.мышьY + (double)0.5F + смY - м.py();
      double а = Math.max(-1.7453292519943295, Math.min(1.7453292519943295, Math.atan2(x, y)));
      double r = Math.max((double)3.0F, Math.min(R - 0.05, Math.hypot(x, y)));
      return new double[]{м.px() + r * Math.sin(а), м.py() + r * Math.cos(а)};
   }

   private double[] окноСейчас(long now) {
      if (this.откр != -1L && this.откр != Long.MIN_VALUE) {
         double[] пол = размерОкна((double)(now - this.откр));
         return new double[]{(double)188.0F - пол[0], (double)125.0F - пол[1], (double)2.0F * пол[0], (double)2.0F * пол[1]};
      } else {
         return new double[]{(double)0.0F, (double)0.0F, (double)376.0F, (double)250.0F};
      }
   }

   private void фонариШаг(long now) {
      double dt = this.фонариT < 0L ? (double)0.0F : Math.min((double)(now - this.фонариT) / (double)1000.0F, 0.03333333333333333);
      this.фонариT = now;
      double[] о = this.окноСейчас(now);
      Место[] места = местаФонарей(о[0], о[1], о[2], о[3]);

      for(int i = 0; i < 4; ++i) {
         Место м = места[i];
         Фонарь ф = this.фонари[i];
         if (м == null) {
            ф.x = null;
         } else {
            Звено[] зв = м.звенья();
            int n = зв.length;
            int с = n - 1;
            double R = длина(м);
            boolean схвачен = this.хват == i;
            if (ф.x == null || ф.x.length != n) {
               double[][] т = точкиФонаря(м, (double[])null);
               ф.x = т[0];
               ф.y = т[1];
               ф.хп = (double[])т[0].clone();
               ф.уп = (double[])т[1].clone();
               ф.x0 = м.px();
               ф.y0 = м.py();
               ф.покой = true;
               ф.держали = false;
               ф.размах = (double)0.0F;
               if (this.откр != -1L && м.крюк() != null) {
                  for(int k = 0; k < n; ++k) {
                     double д = (ф.y[k] - м.py()) / R;
                     double[] var10000 = ф.хп;
                     var10000[k] += (double)(i == 2 ? 1 : -1) * 0.8 * д * д;
                  }

                  ф.покой = false;
               }
            }

            if (!ф.покой || схвачен || м.px() != ф.x0 || м.py() != ф.y0) {
               double нос = 0.88;
               double dx = (м.px() - ф.x0) * нос;
               double dy = (м.py() - ф.y0) * нос;
               ф.x0 = м.px();
               ф.y0 = м.py();

               for(int k = 0; k < n; ++k) {
                  double[] var69 = ф.x;
                  var69[k] += dx;
                  var69 = ф.y;
                  var69[k] += dy;
                  var69 = ф.хп;
                  var69[k] += dx;
                  var69 = ф.уп;
                  var69[k] += dy;
               }

               if (dt > (double)0.0F) {
                  if (ф.держали && !схвачен) {
                     double запас = Math.max((double)0.0F, ф.y[с] - (м.py() + R * Math.cos(2.0943951023931953)));
                     double можно = dt * Math.sqrt((double)2000.0F * запас);
                     double v = Math.hypot(ф.x[с] - ф.хп[с], ф.y[с] - ф.уп[с]);
                     if (v > можно) {
                        double к = можно / v;

                        for(int k = 0; k < n; ++k) {
                           ф.хп[k] = ф.x[k] - (ф.x[k] - ф.хп[k]) * к;
                           ф.уп[k] = ф.y[k] - (ф.y[k] - ф.уп[k]) * к;
                        }
                     }
                  }

                  double хвост = !схвачен && this.откр == -1L ? Math.max((double)0.0F, (double)1.0F - ф.размах / (double)1.5F) : (double)0.0F;
                  double зат = Math.exp(-(1.4 + (double)7.0F * хвост) * dt);
                  double gg = (double)1000.0F * dt * dt;

                  for(int k = 0; k < n; ++k) {
                     double vx = (ф.x[k] - ф.хп[k]) * зат;
                     double vy = (ф.y[k] - ф.уп[k]) * зат;
                     ф.хп[k] = ф.x[k];
                     ф.уп[k] = ф.y[k];
                     double[] var73 = ф.x;
                     var73[k] += vx;
                     var73 = ф.y;
                     var73[k] += vy + gg;
                  }

                  int h = м.хватЗа();
                  if (схвачен && !ф.держали) {
                     double[][] по = точкиФонаря(м, углыФонаря(м, ф));
                     ф.смещение = h != n - 1;
                     if (ф.смещение) {
                        ф.смX = по[0][h] - this.мышьX - (double)0.5F;
                        ф.смY = по[1][h] - this.мышьY - (double)0.5F;
                     }
                  }

                  if (схвачен) {
                     double[] р = this.цельРуки(м, ф);
                     ф.x[h] = р[0];
                     ф.y[h] = р[1];
                  }

                  double[] обр = new double[n];

                  for(int k = 0; k < n; ++k) {
                     обр[k] = схвачен && k == h ? (double)0.0F : (double)1.0F / зв[k].m();
                  }

                  for(int проход = 0; проход < 12; ++проход) {
                     for(int j = 0; j < n; ++j) {
                        int k = проход % 2 == 1 ? n - 1 - j : j;
                        double ax = k > 0 ? ф.x[k - 1] : м.px();
                        double ay = k > 0 ? ф.y[k - 1] : м.py();
                        double wa = k > 0 ? обр[k - 1] : (double)0.0F;
                        double wb = обр[k];
                        if (wa + wb != (double)0.0F) {
                           double ex = ф.x[k] - ax;
                           double ey = ф.y[k] - ay;
                           double d = Math.hypot(ex, ey);
                           if (d == (double)0.0F) {
                              d = 1.0E-6;
                           }

                           double разн = (d - зв[k].L()) / d / (wa + wb);
                           if (k > 0) {
                              double[] var75 = ф.x;
                              var75[k - 1] += ex * разн * wa;
                              var75 = ф.y;
                              var75[k - 1] += ey * разн * wa;
                           }

                           double[] var77 = ф.x;
                           var77[k] -= ex * разн * wb;
                           var77 = ф.y;
                           var77[k] -= ey * разн * wb;
                        }
                     }
                  }
               }

               double[][] т = точкиФонаря(м, (double[])null);
               double[][] по = точкиФонаря(м, углыФонаря(м, ф));
               double откл = (double)0.0F;
               double скор = (double)0.0F;

               for(int k = 0; k < n; ++k) {
                  откл = Math.max(откл, Math.hypot(по[0][k] - т[0][k], по[1][k] - т[1][k]));
                  скор = Math.max(скор, Math.hypot(ф.x[k] - ф.хп[k], ф.y[k] - ф.уп[k]));
               }

               ф.держали = схвачен;
               if (!схвачен && откл < 0.1 && скор < 0.02) {
                  ф.x = т[0];
                  ф.y = т[1];
                  ф.хп = (double[])т[0].clone();
                  ф.уп = (double[])т[1].clone();
                  ф.покой = true;
                  ф.размах = (double)0.0F;
               } else {
                  ф.покой = false;
                  if (dt > (double)0.0F) {
                     double v = Math.hypot(ф.x[с] - ф.хп[с], ф.y[с] - ф.уп[с]) / dt;
                     double H = Math.max((double)0.0F, т[1][с] - ф.y[с]) + v * v / (double)2000.0F;
                     ф.размах = Math.sqrt((double)2.0F * R * H);
                  }
               }
            }
         }
      }

   }

   private void рисоватьФонари(DrawContext g, double X, double Y, double w, double h) {
      Место[] места = местаФонарей(X, Y, w, h);

      for(int i = 0; i < 4; ++i) {
         Место м = места[i];
         if (м != null) {
            double[] с = стеклоФонаря(м, this.фонари[i]);
            свет(g, СВЕТ, с[0] - (double)26.0F, с[1] - (double)26.0F, с[0] + (double)26.0F, с[1] + (double)26.0F);
            свет(g, ЯДРО, с[0] - (double)9.0F, с[1] - (double)9.0F, с[0] + (double)9.0F, с[1] + (double)9.0F);
         }
      }

      MatrixStack pose = g.getMatrices();

      for(int i = 0; i < 4; ++i) {
         Место м = места[i];
         if (м != null) {
            Фонарь ф = this.фонари[i];
            if (м.крюк() != null) {
               целиком(g, м.крюк(), this.пкс(м.кx()), this.пкс(м.кy()), 11, 8);
            }

            if (ф.x != null && !ф.покой && ф.x.length == м.звенья().length) {
               double[] углы = углыФонаря(м, ф);
               double x = м.px();
               double y = м.py();

               for(int k = 0; k < м.звенья().length; ++k) {
                  Звено з = м.звенья()[k];
                  pose.push();
                  pose.translate(x, y, (double)0.0F);
                  pose.multiply(RotationAxis.POSITIVE_Z.rotation((float)(-углы[k])));
                  картинка(g, з.tex(), (double)з.ox(), (double)з.oy(), (double)з.w(), (double)з.h(), 0, 0, з.w(), з.h(), з.w(), з.h());
                  pose.pop();
                  x += з.L() * Math.sin(углы[k]);
                  y += з.L() * Math.cos(углы[k]);
               }
            } else {
               if (м.цепь() > 0) {
                  целиком(g, ЦЕПЬ, this.пкс(м.px() - (double)3.0F), this.пкс(м.py()), 6, 12);
               }

               целиком(g, ФОНАРЬ, this.пкс(м.px() - (double)16.0F), this.пкс(м.py() + (double)м.цепь() - (double)2.0F), 32, 32);
            }
         }
      }

   }

   private int фонарьПодМышью() {
      if (this.откр == -1L && this.отпир == null) {
         Место[] места = местаФонарей((double)0.0F, (double)0.0F, (double)376.0F, (double)250.0F);

         for(int i = 0; i < 4; ++i) {
            Место м = места[i];
            if (м != null) {
               double[] с = стеклоФонаря(м, this.фонари[i]);
               if (Math.hypot(this.мышьX + (double)0.5F - с[0], this.мышьY + (double)0.5F - с[1]) <= (double)11.0F) {
                  return i;
               }
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private List<String> перенос(String текст) {
      List<String> вышло = new ArrayList();
      String т = "";

      for(String слово : текст.split(" ")) {
         String н = т.isEmpty() ? слово : т + " " + слово;
         if (!т.isEmpty() && this.textRenderer.getWidth(н) > 190) {
            вышло.add(т);
            т = слово;
         } else {
            т = н;
         }
      }

      if (!т.isEmpty()) {
         вышло.add(т);
      }

      return вышло;
   }

   private List<FightScreen.Строка> строки(Узел n) {
      List<FightScreen.Строка> стр = new ArrayList();
      стр.add(new FightScreen.Строка(n.имя(), 16777215));

      for(String s : this.перенос(n.шутка())) {
         стр.add(new FightScreen.Строка(s, 11184810));
      }

      for(String s : this.перенос(n.даёт())) {
         стр.add(new FightScreen.Строка(s, 5636095));
      }

      if ("сам".equals(n.id())) {
         стр.add(new FightScreen.Строка("Пока очень забаговано", 16733525));
      }

      Вид в = this.вид(n);
      if (в != MineScreen.Вид.ЕСТЬ && (this.взятие == null || this.взятие.n != n)) {
         if (кирка(n)) {
            стр.add(new FightScreen.Строка("Откроется сама, в шахте с тобой", 9079434));
         } else if (MineProgress.скоро(n.id())) {
            стр.add(new FightScreen.Строка("Скоро", 9079434));
         } else if (в == MineScreen.Вид.МОЖНО) {
            FightScreen.Строка s = new FightScreen.Строка("Можно взять — нужно очко", 16755200);
            s.хвост = "твое";
            s.хвост2 = ". Нагибайся";
            стр.add(s);
         } else {
            if (this.заСтенкой(n.ст())) {
               стр.add(new FightScreen.Строка("Откроется позже", 9079434));
            }

            Узел п = предыдущий(n);
            if (п != null && !MineProgress.взят(п.id())) {
               стр.add(new FightScreen.Строка("Требуется навык: «" + п.имя() + "»", 9079434));
            }
         }
      } else {
         стр.add(new FightScreen.Строка("Взято", 5635925));
      }

      return стр;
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

   private void подсказка(DrawContext g, Узел n, long now, float справа, float сверху) {
      List<FightScreen.Строка> строки = this.строки(n);
      double τ = this.подсказкаС < 0L ? (double)-1.0F : (double)(now - this.подсказкаС) - (double)6000.0F;

      for(FightScreen.Строка s : строки) {
         if (s.хвост != null) {
            s.шире = зажать(τ / (double)300.0F, (double)0.0F, (double)1.0F);
            s.хвостА = плавно(зажать((τ - (double)300.0F) / (double)2500.0F, (double)0.0F, (double)1.0F));
            double τ2 = τ - (double)7800.0F;
            s.шире2 = зажать(τ2 / (double)300.0F, (double)0.0F, (double)1.0F);
            s.хвост2А = плавно(зажать((τ2 - (double)300.0F) / (double)2500.0F, (double)0.0F, (double)1.0F));
         }
      }

      int w = 0;

      for(FightScreen.Строка s : строки) {
         w = Math.max(w, this.ширина(s));
      }

      int h = строки.size() == 1 ? 8 : строки.size() * 10;
      int cx = (int)n.cx();
      int cy = (int)n.cy();
      boolean вниз = (float)(cy - 12 - h - 4) < сверху + 4.0F;
      int ay = вниз ? cy + 12 : cy - 12;
      boolean вправо = (float)(cx + 12 + w + 8) <= справа;
      int ox = вправо ? cx + 12 : cx - 12;
      int x = вправо ? ox + 4 : ox - w - 4;
      int y = вниз ? ay + 4 : ay - h - 4;
      double p = Math.min((double)1.0F, (double)(now - this.подсказкаС) / (double)160.0F);
      double м = Math.max((double)0.0F, сПерелётом(p));
      if (!(м <= 0.01)) {
         MatrixStack pose = g.getMatrices();
         pose.push();
         pose.translate((float)ox, (float)ay, 700.0F);
         pose.scale((float)м, (float)м, 1.0F);
         pose.translate((float)(-ox), (float)(-ay), 0.0F);
         TooltipBackgroundRenderer.render(g, x, y, w, h, 0);
         int yy = y;

         for(int i = 0; i < строки.size(); ++i) {
            FightScreen.Строка s = (FightScreen.Строка)строки.get(i);
            int c = -16777216 | s.c;
            this.текст(g, s.t, (double)x, (double)yy, c, true);
            if (s.хвост != null) {
               this.текст(g, s.хвост, (double)(x + this.textRenderer.getWidth(s.t) + 4), (double)yy, сАльфой(c, s.хвостА), true);
            }

            if (s.хвост2 != null && s.хвост2А > (double)0.0F) {
               int x2 = x + this.textRenderer.getWidth(s.t) + 4 + this.textRenderer.getWidth(s.хвост);
               this.текст(g, s.хвост2, (double)x2, (double)yy, сАльфой(c, s.хвост2А), true);
               цвет((double)1.0F, (double)1.0F, (double)1.0F, s.хвост2А);
               картинка(g, ТРОЛЛЬ, (double)(x2 + this.textRenderer.getWidth(s.хвост2) + 4), (double)(yy + 4) - (double)6.0F, (double)FightScreen.КАРТИНКА_Ш, (double)12.0F, 0, 0, 68, 64, 68, 64);
               сброситьЦвет();
            }

            yy += 10 + (i == 0 ? 2 : 0);
         }

         pose.pop();
      }
   }

   static {
      for(int i = 0; i < 4; ++i) {
         ОСКОЛКИ_СТЕНОК.add(осколки(4, (long)(7 + 13 * i)));
         ОСКОЛКИ_УЗЛА.add(осколки(2, (long)(101 + 17 * i)));
      }

      ЗВЕНЬЯ_ВЕРХ = new Звено[]{new Звено((double)8.0F, (double)1.0F, РУЧКА, 32, 10, -16, -2), new Звено((double)10.0F, (double)4.0F, КОРПУС, 32, 22, -16, 0)};
      ЗВЕНЬЯ_БОК = new Звено[]{new Звено((double)8.0F, (double)1.0F, ЗВЕНО, 6, 8, -3, 0), new Звено((double)4.0F, (double)1.0F, РЕБРО, 6, 4, -3, 0), new Звено((double)8.0F, (double)1.0F, РУЧКА, 32, 10, -16, -2), new Звено((double)10.0F, (double)2.0F, КОРПУС, 32, 22, -16, 0)};
   }

   @Environment(EnvType.CLIENT)
   static record Веер(String значок, float угол) {
   }

   @Environment(EnvType.CLIENT)
   static record Узел(String id, int ряд, int ст, String значок, int sx, int sy, float рукX, float рукY, List<Веер> веер, String нужен, String имя, String шутка, String даёт) {
      float cx() {
         return (float)(13 + this.ст * 70) - 35.0F;
      }

      float cy() {
         return 75.0F + (float)(this.ряд * 46);
      }
   }

   @Environment(EnvType.CLIENT)
   static enum Вид {
      ЕСТЬ,
      МОЖНО,
      НЕТ;

      // $FF: synthetic method
      private static Вид[] $values() {
         return new Вид[]{ЕСТЬ, МОЖНО, НЕТ};
      }
   }

   @Environment(EnvType.CLIENT)
   private static record Осколок(int u, int v, double x0, double y0, double vx, double vy) {
   }

   @Environment(EnvType.CLIENT)
   private static record Искра(double x0, double y0, double vx, double vy, double жизнь, int р, int цв) {
   }

   @Environment(EnvType.CLIENT)
   private static record Ломается(Узел n, double t) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Отпир {
      final int с;
      final List<Ломается> ломаются;
      long t0 = -1L;
      final Set<String> было = new HashSet();

      Отпир(int с, List<Ломается> ломаются) {
         this.с = с;
         this.ломаются = ломаются;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Взятие {
      final Узел n;
      final long t0;
      boolean вспыхнул;
      final Set<String> было = new HashSet();
      final List<Искра> искры;

      Взятие(Узел n, long t0) {
         this.n = n;
         this.t0 = t0;
         this.искры = MineScreen.искры(n);
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Ход {
      int цель;
      double от;
      double v;
      long t0;
      boolean идёт;
   }

   @Environment(EnvType.CLIENT)
   private static record Связь(Узел a, Узел b, List<int[]> точки) {
   }

   @Environment(EnvType.CLIENT)
   private static record Звено(double L, double m, Identifier tex, int w, int h, int ox, int oy) {
   }

   @Environment(EnvType.CLIENT)
   private static record Место(double px, double py, int цепь, Звено[] звенья, int хватЗа, Identifier крюк, double кx, double кy) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Фонарь {
      double[] x;
      double[] y;
      double[] хп;
      double[] уп;
      double x0;
      double y0;
      double размах;
      double смX;
      double смY;
      boolean покой = true;
      boolean держали;
      boolean смещение;
   }
}
