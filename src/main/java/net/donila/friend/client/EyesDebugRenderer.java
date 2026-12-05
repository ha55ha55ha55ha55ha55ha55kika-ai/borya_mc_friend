package net.donila.friend.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.entity.FriendEntity;
import net.donila.friend.perception.Eyes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

@Environment(EnvType.CLIENT)
public final class EyesDebugRenderer {
   private static final double MAX_DISTANCE = (double)48.0F;
   private static final long RECOUNT_EVERY_MS = 100L;
   private static final double FIELD_OF_VIEW = (double)0.5F;
   private static final double CONE_LENGTH = (double)3.0F;
   private static final double AXIS_LENGTH = (double)4.5F;
   private static final int CONE_SEGMENTS = 16;
   private static final RenderLayer LINES = RenderLayer.getDebugLineStrip((double)2.0F);
   private static boolean enabled = false;
   private static final Map<Integer, List<Eyes.Sighting>> CACHE = new HashMap();
   private static long lastRecount = 0L;

   private EyesDebugRenderer() {
   }

   public static void toggle() {
      enabled = !enabled;
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static void render(WorldRenderContext context) {
      if (enabled) {
         MinecraftClient client = MinecraftClient.getInstance();
         MatrixStack stack = context.matrixStack();
         if (client.world != null && stack != null) {
            Vec3d camera = context.camera().getPos();
            VertexConsumerProvider consumers = context.consumers();
            if (System.currentTimeMillis() - lastRecount >= 100L) {
               lastRecount = System.currentTimeMillis();
               CACHE.clear();
            }

            stack.push();
            stack.translate(-camera.x, -camera.y, -camera.z);

            for(Entity entity : client.world.getEntities()) {
               if (entity instanceof FriendEntity) {
                  FriendEntity friend = (FriendEntity)entity;
                  if (!(friend.squaredDistanceTo(camera) > (double)2304.0F)) {
                     for(Eyes.Sighting sighting : (List)CACHE.computeIfAbsent(friend.getId(), (id) -> Eyes.inspect(friend))) {
                        float[] rgb = colorOf(sighting.verdict());
                        Box box = (new Box(sighting.pos())).expand(0.002);
                        DebugRenderer.drawBox(stack, consumers, box, rgb[0], rgb[1], rgb[2], 0.35F);
                     }

                     drawViewCone(stack, consumers, friend.getEyePos(), Eyes.gaze(friend));
                  }
               }
            }

            stack.pop();
         }
      }
   }

   private static void drawViewCone(MatrixStack stack, VertexConsumerProvider consumers, Vec3d eye, Vec3d look) {
      Vec3d axis = look.normalize();
      Vec3d helper = Math.abs(axis.y) > 0.99 ? new Vec3d((double)1.0F, (double)0.0F, (double)0.0F) : new Vec3d((double)0.0F, (double)1.0F, (double)0.0F);
      Vec3d right = axis.crossProduct(helper).normalize();
      Vec3d up = axis.crossProduct(right).normalize();
      double cos = (double)0.5F;
      double sin = Math.sqrt((double)1.0F - cos * cos);
      List<Vec3d> rim = new ArrayList(16);

      for(int i = 0; i < 16; ++i) {
         double angle = (Math.PI * 2D) * (double)i / (double)16.0F;
         Vec3d direction = axis.multiply(cos).add(right.multiply(sin * Math.cos(angle))).add(up.multiply(sin * Math.sin(angle)));
         rim.add(eye.add(direction.multiply((double)3.0F)));
      }

      List<Vec3d> path = new ArrayList();

      for(Vec3d point : rim) {
         path.add(eye);
         path.add(point);
      }

      path.add(eye);
      path.add(eye.add(axis.multiply((double)4.5F)));
      path.add(eye);
      path.addAll(rim);
      path.add((Vec3d)rim.get(0));
      VertexConsumer lines = consumers.getBuffer(LINES);
      MatrixStack.Entry pose = stack.peek();

      for(int i = 0; i < path.size(); ++i) {
         Vec3d point = (Vec3d)path.get(i);
         Vec3d next = (Vec3d)path.get(Math.min(i + 1, path.size() - 1));
         Vec3d normal = next.subtract(point);
         if (normal.lengthSquared() < 1.0E-6) {
            normal = axis;
         } else {
            normal = normal.normalize();
         }

         lines.vertex(pose, (float)point.x, (float)point.y, (float)point.z).color(1.0F, 0.95F, 0.35F, 0.85F).normal(pose, (float)normal.x, (float)normal.y, (float)normal.z);
      }

      if (consumers instanceof VertexConsumerProvider.Immediate source) {
         source.draw(LINES);
      }

   }

   private static float[] colorOf(Eyes.Verdict verdict) {
      float[] var10000;
      switch (verdict) {
         case SEEN -> var10000 = new float[]{0.2F, 1.0F, 0.3F};
         case BURIED -> var10000 = new float[]{0.5F, 0.5F, 0.5F};
         case OUT_OF_VIEW -> var10000 = new float[]{0.25F, 0.6F, 1.0F};
         case BLOCKED -> var10000 = new float[]{1.0F, 0.55F, 0.1F};
         case TOO_DARK -> var10000 = new float[]{0.7F, 0.25F, 0.95F};
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }
}
