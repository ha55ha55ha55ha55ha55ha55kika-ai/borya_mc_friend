package net.donila.friend.client.skills;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage.Format;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
final class SkillArt implements AutoCloseable {
   private final List<Integer> мои = new ArrayList();
   private final Map<String, Текстура> текстуры = new HashMap();
   private final Map<String, Картинка> картинки = new HashMap();
   private static final double КОС = Math.cos(0.17453292);
   private static final double СИН = Math.sin(0.17453292);

   Картинка картинка(Identifier где) {
      String ключ = где.toString();
      if (this.картинки.containsKey(ключ)) {
         return (Картинка)this.картинки.get(ключ);
      } else {
         Картинка к = null;
         Optional<Resource> r = MinecraftClient.getInstance().getResourceManager().getResource(где);
         if (r.isPresent()) {
            try {
               InputStream in = ((Resource)r.get()).getInputStream();

               try {
                  NativeImage im = NativeImage.read(Format.RGBA, in);

                  try {
                     int w = im.getWidth();
                     int h = im.getHeight();
                     int[] p = new int[w * h];

                     for(int y = 0; y < h; ++y) {
                        for(int x = 0; x < w; ++x) {
                           int c = im.getColor(x, y);
                           p[y * w + x] = c & -16711936 | (c & 255) << 16 | c >>> 16 & 255;
                        }
                     }

                     к = new Картинка(w, h, p);
                  } catch (Throwable var15) {
                     if (im != null) {
                        try {
                           im.close();
                        } catch (Throwable var14) {
                           var15.addSuppressed(var14);
                        }
                     }

                     throw var15;
                  }

                  if (im != null) {
                     im.close();
                  }
               } catch (Throwable var16) {
                  if (in != null) {
                     try {
                        in.close();
                     } catch (Throwable var13) {
                        var16.addSuppressed(var13);
                     }
                  }

                  throw var16;
               }

               if (in != null) {
                  in.close();
               }
            } catch (IOException var17) {
               к = null;
            }
         }

         this.картинки.put(ключ, к);
         return к;
      }
   }

   Текстура текстура(String ключ, Картинка к, int крупно, int поле, boolean гладко) {
      Текстура т = (Текстура)this.текстуры.get(ключ);
      if (т == null && к != null) {
         т = this.новая(к, крупно, поле, гладко);
         this.текстуры.put(ключ, т);
      }

      return т;
   }

   Текстура новая(Картинка к, int крупно, int поле, boolean гладко) {
      int id = TextureUtil.generateTextureId();
      this.мои.add(id);
      int w = к.w() * крупно + 2 * поле;
      int h = к.h() * крупно + 2 * поле;
      TextureUtil.prepareImage(id, гладко ? уровней(Math.min(w, h)) : 0, w, h);
      this.залить(id, к, крупно, поле, гладко);
      return new Текстура(id, (float)поле / (float)(к.w() * крупно));
   }

   private static int уровней(int n) {
      int k;
      for(k = 0; n >> k + 1 > 0; ++k) {
      }

      return k;
   }

   void залить(Текстура т, Картинка к, int крупно, int поле, boolean гладко) {
      GlStateManager._bindTexture(т.id());
      this.залить(т.id(), к, крупно, поле, гладко);
   }

   private void залить(int id, Картинка к, int крупно, int поле, boolean гладко) {
      int w = к.w() * крупно + 2 * поле;
      int h = к.h() * крупно + 2 * поле;
      NativeImage im = new NativeImage(w, h, true);

      try {
         for(int y = 0; y < к.h(); ++y) {
            for(int x = 0; x < к.w(); ++x) {
               int c = к.p()[y * к.w() + x];
               int a = c >>> 24;
               if (a != 0) {
                  int r = (c >> 16 & 255) * a / 255;
                  int g = (c >> 8 & 255) * a / 255;
                  int b = (c & 255) * a / 255;
                  int abgr = a << 24 | b << 16 | g << 8 | r;

                  for(int j = 0; j < крупно; ++j) {
                     for(int i = 0; i < крупно; ++i) {
                        im.setColor(поле + x * крупно + i, поле + y * крупно + j, abgr);
                     }
                  }
               }
            }
         }

         im.upload(0, 0, 0, 0, 0, w, h, гладко, true, гладко, false);
      } catch (Throwable var20) {
         try {
            im.close();
         } catch (Throwable var19) {
            var20.addSuppressed(var19);
         }

         throw var20;
      }

      im.close();
      if (гладко) {
         GL30.glGenerateMipmap(3553);
      }

   }

   static void квад(Matrix4f м, Текстура т, float x0, float y0, float x1, float y1, float r, float g, float b, float a, boolean сложить) {
      квад(м, т, x0, y0, x1, y1, r, g, b, a, сложить ? 1 : 0);
   }

   static void квадУмножить(Matrix4f м, Текстура т, float x0, float y0, float x1, float y1) {
      квад(м, т, x0, y0, x1, y1, 1.0F, 1.0F, 1.0F, 1.0F, 2);
   }

   private static void квад(Matrix4f м, Текстура т, float x0, float y0, float x1, float y1, float r, float g, float b, float a, int смесь) {
      float пx = (x1 - x0) * т.поле();
      float пy = (y1 - y0) * т.поле();
      x0 -= пx;
      x1 += пx;
      y0 -= пy;
      y1 += пy;
      RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
      RenderSystem.setShaderTexture(0, т.id());
      RenderSystem.enableBlend();
      if (смесь == 1) {
         RenderSystem.blendFunc(SrcFactor.ONE, DstFactor.ONE);
      } else if (смесь == 2) {
         RenderSystem.blendFuncSeparate(SrcFactor.DST_COLOR, DstFactor.ONE_MINUS_SRC_ALPHA, SrcFactor.ZERO, DstFactor.ONE);
      } else {
         RenderSystem.blendFunc(SrcFactor.ONE, DstFactor.ONE_MINUS_SRC_ALPHA);
      }

      BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE_COLOR);
      bb.vertex(м, x0, y0, 0.0F).texture(0.0F, 0.0F).color(r, g, b, a);
      bb.vertex(м, x0, y1, 0.0F).texture(0.0F, 1.0F).color(r, g, b, a);
      bb.vertex(м, x1, y1, 0.0F).texture(1.0F, 1.0F).color(r, g, b, a);
      bb.vertex(м, x1, y0, 0.0F).texture(1.0F, 0.0F).color(r, g, b, a);
      BufferRenderer.drawWithGlobalProgram(bb.end());
      RenderSystem.defaultBlendFunc();
   }

   static Картинка тусклее(Картинка к, double k, double серость) {
      int[] p = new int[к.p().length];

      for(int i = 0; i < p.length; ++i) {
         int c = к.p()[i];
         int r = c >> 16 & 255;
         int g = c >> 8 & 255;
         int b = c & 255;
         double m = (double)(r + g + b) / (double)3.0F;
         p[i] = c & -16777216 | (int)(((double)r + (m - (double)r) * серость) * k) << 16 | (int)(((double)g + (m - (double)g) * серость) * k) << 8 | (int)(((double)b + (m - (double)b) * серость) * k);
      }

      return new Картинка(к.w(), к.h(), p);
   }

   static Картинка белая(Картинка к) {
      int[] p = new int[к.p().length];

      for(int i = 0; i < p.length; ++i) {
         p[i] = к.p()[i] & -16777216 | 16777215;
      }

      return new Картинка(к.w(), к.h(), p);
   }

   public void close() {
      for(int id : this.мои) {
         TextureUtil.releaseTextureId(id);
      }

      this.мои.clear();
      this.текстуры.clear();
      this.картинки.clear();
   }

   static int[] подготовитьБлеск(Картинка т) {
      int[] out = new int[т.w() * т.h()];

      for(int i = 0; i < out.length; ++i) {
         int c = т.p()[i];
         int r = (int)(Math.pow((double)(c >> 16 & 255) * (double)0.75F, (double)2.0F) / (double)255.0F);
         int g = (int)(Math.pow((double)(c >> 8 & 255) * (double)0.75F, (double)2.0F) / (double)255.0F);
         int b = (int)(Math.pow((double)(c & 255) * (double)0.75F, (double)2.0F) / (double)255.0F);
         out[i] = -16777216 | r << 16 | g << 8 | b;
      }

      return out;
   }

   static void блеск(int[] текстура, int T, boolean[] маска, float[] цвет, long now, int[] out) {
      long l = now * 4L;
      double ox = (double)(-T) * ((double)(l % 110000L) / (double)110000.0F);
      double oy = (double)T * ((double)(l % 30000L) / (double)30000.0F);
      int j = 0;

      for(int i = 0; j < 32; ++j) {
         for(int k = 0; k < 32; ++i) {
            if (!маска[i]) {
               out[i] = 0;
            } else {
               double px = ((double)k + (double)0.5F) / (double)2.0F;
               double py = ((double)j + (double)0.5F) / (double)2.0F;
               double u = КОС * px - СИН * py + ox - (double)0.5F;
               double v = СИН * px + КОС * py + oy - (double)0.5F;
               int u0 = (int)Math.floor(u);
               int v0 = (int)Math.floor(v);
               double fu = u - (double)u0;
               double fv = v - (double)v0;
               int x0 = Math.floorMod(u0, T);
               int y0 = Math.floorMod(v0, T);
               int x1 = (x0 + 1) % T;
               int y1 = (y0 + 1) % T;
               int[] к = new int[3];
               int c = 0;

               for(int сдв = 16; c < 3; сдв -= 8) {
                  double a = (double)(текстура[y0 * T + x0] >> сдв & 255);
                  double b1 = (double)(текстура[y0 * T + x1] >> сдв & 255);
                  double c1 = (double)(текстура[y1 * T + x0] >> сдв & 255);
                  double d1 = (double)(текстура[y1 * T + x1] >> сдв & 255);
                  к[c] = байт((a * ((double)1.0F - fu) + b1 * fu) * ((double)1.0F - fv) + (c1 * ((double)1.0F - fu) + d1 * fu) * fv);
                  ++c;
               }

               if (цвет != null) {
                  double y = (double)(к[0] + к[1] + к[2]) / (double)3.0F;

                  for(int c = 0; c < 3; ++c) {
                     к[c] = байт(y * (double)цвет[c]);
                  }
               }

               out[i] = -16777216 | к[0] << 16 | к[1] << 8 | к[2];
            }

            ++k;
         }
      }

   }

   private static int байт(double v) {
      return (int)Math.max((double)0.0F, Math.min((double)255.0F, Math.rint(v)));
   }

   static Картинка трещины(Картинка значок, Картинка стадия) {
      int w = значок.w();
      int h = значок.h();
      int[] p = new int[w * h];

      for(int y = 0; y < h; ++y) {
         for(int x = 0; x < w; ++x) {
            int c = значок.p()[y * w + x];
            int a = c >>> 24;
            if (a != 0) {
               int t = стадия.p()[y * стадия.h() / h * стадия.w() + x * стадия.w() / w];
               double ta = (double)(t >>> 24) / (double)255.0F * 0.9;
               int r = (int)Math.round((double)(t >> 16 & 255) * ta + (double)(c >> 16 & 255) * ((double)1.0F - ta));
               int g = (int)Math.round((double)(t >> 8 & 255) * ta + (double)(c >> 8 & 255) * ((double)1.0F - ta));
               int b = (int)Math.round((double)(t & 255) * ta + (double)(c & 255) * ((double)1.0F - ta));
               p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
            }
         }
      }

      return new Картинка(w, h, p);
   }

   static Картинка трещиныКруга(Картинка стадия, Картинка медальон) {
      int w = медальон.w();
      int h = медальон.h();
      int[] p = new int[w * h];

      for(int y = 0; y < h; ++y) {
         for(int x = 0; x < w; ++x) {
            int t = стадия.p()[y % стадия.h() * стадия.w() + x % стадия.w()];
            int a = (t >>> 24) * (медальон.p()[y * w + x] >>> 24) / 255;
            if (a != 0) {
               int r = Math.min(255, 2 * (t >> 16 & 255));
               int g = Math.min(255, 2 * (t >> 8 & 255));
               int b = Math.min(255, 2 * (t & 255));
               p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
            }
         }
      }

      return new Картинка(w, h, p);
   }

   static Картинка круг(int n) {
      int[] p = new int[n * n];
      double r = (double)n / (double)2.0F;

      for(int y = 0; y < n; ++y) {
         for(int x = 0; x < n; ++x) {
            double d = Math.hypot((double)x + (double)0.5F - r, (double)y + (double)0.5F - r);
            double a = Math.max((double)0.0F, Math.min((double)1.0F, r - d + (double)0.5F));
            p[y * n + x] = (int)Math.round(a * (double)255.0F) << 24 | 16777215;
         }
      }

      return new Картинка(n, n, p);
   }

   static boolean[] маска32(Картинка к) {
      boolean[] м = new boolean[1024];

      for(int j = 0; j < 32; ++j) {
         for(int k = 0; k < 32; ++k) {
            м[j * 32 + k] = к.p()[j * к.h() / 32 * к.w() + k * к.w() / 32] >>> 24 > 127;
         }
      }

      return м;
   }

   @Environment(EnvType.CLIENT)
   static record Картинка(int w, int h, int[] p) {
   }

   @Environment(EnvType.CLIENT)
   static record Текстура(int id, float поле) {
   }
}
