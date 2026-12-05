package net.donila.friend.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import com.mojang.blaze3d.platform.GlStateManager.DstFactor;
import com.mojang.blaze3d.platform.GlStateManager.SrcFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Terrain;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

@Environment(EnvType.CLIENT)
public final class RouteDebugRenderer {
   private static final RenderLayer LINES = RenderLayer.getDebugLineStrip((double)3.0F);
   private static final Map<Long, RouteReport> ROUTES = new HashMap();
   private static int mode;
   private static final float[] HUMAN = new float[]{0.75F, 0.45F, 1.0F};
   private static final float[] START = new float[]{1.0F, 1.0F, 1.0F};
   private static final float[] WALK_THROUGH = new float[]{1.0F, 1.0F, 1.0F};
   private static final float[] DIGGING = new float[]{0.62F, 0.42F, 0.22F};

   private static long key(RouteReport report) {
      return (long)report.entityId() << 8 | (long)(report.channel() & 255);
   }

   private RouteDebugRenderer() {
   }

   public static int cycle() {
      mode = (mode + 1) % 3;
      return mode;
   }

   public static void accept(RouteReport report) {
      if (report.steps().isEmpty()) {
         ROUTES.remove(key(report));
      } else {
         ROUTES.put(key(report), report);
         clock(report);
      }

   }

   private static void clock(RouteReport report) {
      if (mode != 0 && report.cells() > 0) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null) {
            double perCell = (double)report.millis() * (double)1000.0F / (double)report.cells();
            client.player.sendMessage(Text.literal(String.format("%s  %.1f мс · %d клеток · %.0f мкс/клетка", report.channel() == 1 ? "Указка:" : "Ходок:", report.millis(), report.cells(), perCell)), true);
         }
      }
   }

   public static void forget() {
      ROUTES.clear();
   }

   public static void render(WorldRenderContext context) {
      if (mode != 0 && !ROUTES.isEmpty()) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();

            for(Map.Entry<Long, RouteReport> entry : ROUTES.entrySet()) {
               Entity author = client.world.getEntityById((int)((Long)entry.getKey() >> 8));
               if (author != null) {
                  RouteReport report = (RouteReport)entry.getValue();
                  boolean owned = report.step() >= 0;
                  boolean human = report.channel() == 2;
                  stack.push();
                  if (report.goal() != null) {
                     DebugRenderer.drawString(stack, consumers, "ЦЕЛЬ", (double)report.goal().getX() + (double)0.5F, (double)report.goal().getY() + 1.2, (double)report.goal().getZ() + (double)0.5F, -1);
                  }

                  if (mode == 2) {
                     List<BlockPos> steps = report.steps();

                     for(int i = 0; i < steps.size(); ++i) {
                        BlockPos pos = (BlockPos)steps.get(i);
                        DebugRenderer.drawString(stack, consumers, String.valueOf(i), (double)pos.getX() + (double)0.5F, floor(pos) + 0.35, (double)pos.getZ() + (double)0.5F, -1);
                     }
                  }

                  stack.pop();
                  stack.push();
                  stack.translate(-camera.x, -camera.y, -camera.z);
                  BlockPos first = report.steps().isEmpty() ? null : (BlockPos)report.steps().get(0);
                  Vec3d from = !owned && first != null ? new Vec3d((double)first.getX() + (double)0.5F, (double)first.getY() + 0.2, (double)first.getZ() + (double)0.5F) : author.getPos().add((double)0.0F, (double)0.5F, (double)0.0F);
                  draw(stack, consumers, report, from, human, owned);
                  stack.pop();
               }
            }

         }
      }
   }

   private static void draw(MatrixStack stack, VertexConsumerProvider consumers, RouteReport report, Vec3d from, boolean human, boolean owned) {
      List<BlockPos> steps = report.steps();
      List<Ghost> ghosts = new ArrayList();
      List<Vec3d[]> threads = new ArrayList();
      List<BlockPos> cells = new ArrayList(3);
      List<Vec3d> line = new ArrayList(steps.size() + 1);
      line.add(from);

      for(BlockPos pos : steps) {
         line.add(new Vec3d((double)pos.getX() + (double)0.5F, floor(pos) + 0.2, (double)pos.getZ() + (double)0.5F));
      }

      strip(stack, consumers, line);

      for(int i = 0; i < steps.size(); ++i) {
         boolean passed = i <= report.step();
         float[] rgb = human ? HUMAN : (i == 0 ? START : colorOf(kindAt(report, i - 1)));
         BlockPos pos = (BlockPos)steps.get(i);
         Box shape = human ? (new Box(pos)).contract((double)0.25F) : (owned ? tile(pos) : footing(pos));
         DebugRenderer.drawBox(stack, consumers, shape, rgb[0], rgb[1], rgb[2], human ? 0.55F : (passed ? 0.15F : 0.55F));
         if (!human && i > 0) {
            BlockPos was = (BlockPos)steps.get(i - 1);
            cells.clear();
            Moves.broken(MinecraftClient.getInstance().world, was, pos, height(), width(), Move.Kind.values()[kindAt(report, i - 1)], cells);
            if (!cells.isEmpty()) {
               for(BlockPos cell : cells) {
                  ghosts.add(new Ghost((new Box(cell)).expand(0.006), DIGGING));
               }

               ghosts.add(new Ghost(new Box((double)pos.getX() + 0.18, (double)pos.getY() + 0.03, (double)pos.getZ() + 0.18, (double)pos.getX() + 0.82, (double)pos.getY() + 0.09, (double)pos.getZ() + 0.82), WALK_THROUGH));
               threads.add(new Vec3d[]{new Vec3d((double)was.getX() + (double)0.5F, floor(was) + 0.06, (double)was.getZ() + (double)0.5F), new Vec3d((double)pos.getX() + (double)0.5F, (double)pos.getY() + 0.06, (double)pos.getZ() + (double)0.5F)});
            }
         }
      }

      if (report.goal() != null) {
         DebugRenderer.drawBox(stack, consumers, (new Box(report.goal())).contract(0.2), 1.0F, 1.0F, 1.0F, 0.35F);
      }

      if (consumers instanceof VertexConsumerProvider.Immediate source) {
         source.draw();
      }

      outline(stack, ghosts, threads);
   }

   private static int kindAt(RouteReport report, int index) {
      return index >= 0 && index < report.kinds().size() ? (Integer)report.kinds().get(index) : 0;
   }

   private static double floor(BlockPos pos) {
      MinecraftClient client = MinecraftClient.getInstance();
      return client.world == null ? (double)pos.getY() : Terrain.footHeight(client.world, pos);
   }

   private static Box tile(BlockPos pos) {
      double y = floor(pos);
      return new Box((double)pos.getX() + 0.2, y + 0.02, (double)pos.getZ() + 0.2, (double)pos.getX() + 0.8, y + 0.12, (double)pos.getZ() + 0.8);
   }

   private static Box footing(BlockPos pos) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world == null) {
         return tile(pos);
      } else {
         double y = floor(pos);
         double east = Terrain.footingReach(client.world, pos, (double)1.0F, (double)0.0F);
         double west = Terrain.footingReach(client.world, pos, (double)-1.0F, (double)0.0F);
         double south = Terrain.footingReach(client.world, pos, (double)0.0F, (double)1.0F);
         double north = Terrain.footingReach(client.world, pos, (double)0.0F, (double)-1.0F);
         return new Box((double)pos.getX() + (double)0.5F - west, y + 0.02, (double)pos.getZ() + (double)0.5F - north, (double)pos.getX() + (double)0.5F + east, y + 0.14, (double)pos.getZ() + (double)0.5F + south);
      }
   }

   private static float[] colorOf(int kind) {
      float[] var10000;
      switch (kind) {
         case 0 -> var10000 = new float[]{0.25F, 1.0F, 0.35F};
         case 1 -> var10000 = new float[]{0.3F, 0.8F, 1.0F};
         case 2 -> var10000 = new float[]{1.0F, 0.9F, 0.2F};
         case 3 -> var10000 = new float[]{1.0F, 0.55F, 0.15F};
         case 4 -> var10000 = new float[]{1.0F, 0.2F, 0.5F};
         default -> var10000 = new float[]{0.62F, 0.42F, 0.22F};
      }

      return var10000;
   }

   private static double height() {
      return (double)ModEntities.WALKER.getDimensions().comp_2186();
   }

   private static double width() {
      return (double)ModEntities.WALKER.getDimensions().comp_2185();
   }

   private static void outline(MatrixStack stack, List<Ghost> ghosts, List<Vec3d[]> threads) {
      if (!ghosts.isEmpty() || !threads.isEmpty()) {
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SrcFactor.SRC_ALPHA, DstFactor.ONE_MINUS_SRC_ALPHA, SrcFactor.ONE, DstFactor.ZERO);
         RenderSystem.lineWidth(3.0F);
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();
         RenderSystem.setShader(GameRenderer::getRenderTypeLinesProgram);
         BufferBuilder buffer = Tessellator.getInstance().begin(DrawMode.field_27377, VertexFormats.LINES);

         for(Ghost ghost : ghosts) {
            edges(buffer, stack, ghost.box(), ghost.rgb());
         }

         for(Vec3d[] thread : threads) {
            edge(buffer, stack, thread[0].x, thread[0].y, thread[0].z, thread[1].x, thread[1].y, thread[1].z, WALK_THROUGH);
         }

         BufferRenderer.drawWithGlobalProgram(buffer.end());
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
      }
   }

   private static void edges(BufferBuilder buffer, MatrixStack stack, Box b, float[] rgb) {
      double[][] corners = new double[][]{{b.minX, b.minZ}, {b.maxX, b.minZ}, {b.maxX, b.maxZ}, {b.minX, b.maxZ}};

      for(int i = 0; i < 4; ++i) {
         double[] a = corners[i];
         double[] c = corners[(i + 1) % 4];
         edge(buffer, stack, a[0], b.minY, a[1], c[0], b.minY, c[1], rgb);
         edge(buffer, stack, a[0], b.maxY, a[1], c[0], b.maxY, c[1], rgb);
         edge(buffer, stack, a[0], b.minY, a[1], a[0], b.maxY, a[1], rgb);
      }

   }

   private static void edge(BufferBuilder buffer, MatrixStack stack, double x1, double y1, double z1, double x2, double y2, double z2, float[] rgb) {
      double dx = x2 - x1;
      double dy = y2 - y1;
      double dz = z2 - z1;
      double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(len < 1.0E-9)) {
         float nx = (float)(dx / len);
         float ny = (float)(dy / len);
         float nz = (float)(dz / len);
         MatrixStack.Entry pose = stack.peek();
         buffer.vertex(pose, (float)x1, (float)y1, (float)z1).color(rgb[0], rgb[1], rgb[2], 1.0F).normal(pose, nx, ny, nz);
         buffer.vertex(pose, (float)x2, (float)y2, (float)z2).color(rgb[0], rgb[1], rgb[2], 1.0F).normal(pose, nx, ny, nz);
      }
   }

   private static void strip(MatrixStack stack, VertexConsumerProvider consumers, List<Vec3d> points) {
      strip(stack, consumers, points, (float[])null);
   }

   private static void strip(MatrixStack stack, VertexConsumerProvider consumers, List<Vec3d> points, float[] rgb) {
      if (points.size() >= 2) {
         VertexConsumer lines = consumers.getBuffer(LINES);
         MatrixStack.Entry pose = stack.peek();

         for(int i = 0; i < points.size(); ++i) {
            Vec3d point = (Vec3d)points.get(i);
            Vec3d next = (Vec3d)points.get(Math.min(i + 1, points.size() - 1));
            Vec3d normal = next.subtract(point);
            normal = normal.lengthSquared() < 1.0E-6 ? new Vec3d((double)0.0F, (double)1.0F, (double)0.0F) : normal.normalize();
            lines.vertex(pose, (float)point.x, (float)point.y, (float)point.z).color(rgb == null ? 1.0F : rgb[0], rgb == null ? 1.0F : rgb[1], rgb == null ? 1.0F : rgb[2], 0.9F).normal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
         }

         if (consumers instanceof VertexConsumerProvider.Immediate) {
            VertexConsumerProvider.Immediate source = (VertexConsumerProvider.Immediate)consumers;
            source.draw(LINES);
         }

      }
   }

   @Environment(EnvType.CLIENT)
   private static record Ghost(Box box, float[] rgb) {
   }
}
