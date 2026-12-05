package net.donila.friend.face;

import java.util.ArrayList;
import java.util.List;

public final class Clip {
   public static final double CANVAS_W = (double)900.0F;
   public static final double CANVAS_H = (double)420.0F;

   private Clip() {
   }

   public static Rect eye(boolean left, double eyeW, double eyeH, double gap) {
      double x = left ? (double)450.0F - gap / (double)2.0F - eyeW : (double)450.0F + gap / (double)2.0F;
      return new Rect(x, (double)210.0F - eyeH / (double)2.0F, eyeW, eyeH);
   }

   public static List<Point> window(Rect eye, double upShare, double upTilt, double downShare, double downTilt) {
      return window(eye, eye, upShare, upTilt, downShare, downTilt);
   }

   public static List<Point> window(Rect shape, Rect lidsFrom, double upShare, double upTilt, double downShare, double downTilt) {
      List<Point> poly = new ArrayList(6);
      poly.add(new Point(shape.x(), shape.y()));
      poly.add(new Point(shape.right(), shape.y()));
      poly.add(new Point(shape.right(), shape.bottom()));
      poly.add(new Point(shape.x(), shape.bottom()));
      List<Point> var11 = cut(poly, lid(lidsFrom, upShare, upTilt, true));
      if (var11.size() < 3) {
         return List.of();
      } else {
         var11 = cut(var11, lid(lidsFrom, (double)100.0F - downShare, downTilt, false));
         return var11.size() < 3 ? List.of() : var11;
      }
   }

   public static List<Point> inside(List<Point> window, Rect pupil) {
      if (window.size() < 3) {
         return List.of();
      } else {
         List<Point> poly = cut(window, new double[]{(double)1.0F, (double)0.0F, -pupil.x()});
         poly = cut(poly, new double[]{(double)-1.0F, (double)0.0F, pupil.right()});
         poly = cut(poly, new double[]{(double)0.0F, (double)1.0F, -pupil.y()});
         poly = cut(poly, new double[]{(double)0.0F, (double)-1.0F, pupil.bottom()});
         return poly.size() < 3 ? List.of() : poly;
      }
   }

   public static List<Point> above(List<Point> poly, double y) {
      if (poly.size() < 3) {
         return List.of();
      } else {
         List<Point> out = cut(poly, new double[]{(double)0.0F, (double)-1.0F, y});
         return out.size() < 3 ? List.of() : out;
      }
   }

   public static List<Point> below(List<Point> poly, double y) {
      if (poly.size() < 3) {
         return List.of();
      } else {
         List<Point> out = cut(poly, new double[]{(double)0.0F, (double)1.0F, -y});
         return out.size() < 3 ? List.of() : out;
      }
   }

   public static List<Point> strip(List<Point> poly, double top, double bottom) {
      return above(below(poly, top), bottom);
   }

   public static Rect pupil(Rect eye, double px, double py, double pw, double ph) {
      return pupil(eye, px, py, pw, ph, (double)0.0F, true);
   }

   public static Rect pupil(Rect eye, double px, double py, double pw, double ph, double outward, boolean left) {
      double limit = (eye.w() - pw) / (double)2.0F;
      double влево = left ? limit + Math.max((double)0.0F, outward) : limit;
      double вправо = left ? limit : limit + Math.max((double)0.0F, outward);
      double sx = Math.max(-влево, Math.min(вправо, px));
      double sy = Math.max(-eye.h(), Math.min(eye.h(), -py));
      return new Rect(eye.midX() + sx - pw / (double)2.0F, eye.midY() + sy - ph / (double)2.0F, pw, ph);
   }

   public static double[] onSegment(Point a, Point b, Rect r) {
      double dx = b.x() - a.x();
      double dy = b.y() - a.y();
      double[] п = new double[]{-dx, dx, -dy, dy};
      double[] к = new double[]{a.x() - r.x(), r.right() - a.x(), a.y() - r.y(), r.bottom() - a.y()};
      double от = (double)0.0F;
      double до = (double)1.0F;

      for(int i = 0; i < 4; ++i) {
         if (Math.abs(п[i]) < 1.0E-9) {
            if (к[i] < (double)0.0F) {
               return null;
            }
         } else {
            double t = к[i] / п[i];
            if (п[i] < (double)0.0F) {
               if (t > до) {
                  return null;
               }

               if (t > от) {
                  от = t;
               }
            } else {
               if (t < от) {
                  return null;
               }

               if (t < до) {
                  до = t;
               }
            }
         }
      }

      return до - от > 1.0E-6 ? new double[]{от, до} : null;
   }

   public static double[] band(Point a, Point b, double верх, double низ) {
      double dy = b.y() - a.y();
      if (!(Math.abs(dy) < 1.0E-6)) {
         double д1 = (верх - a.y()) / dy;
         double д2 = (низ - a.y()) / dy;
         return new double[]{Math.max((double)0.0F, Math.min(д1, д2)), Math.min((double)1.0F, Math.max(д1, д2))};
      } else {
         return a.y() > верх && a.y() < низ ? new double[]{(double)0.0F, (double)1.0F} : new double[]{(double)0.0F, (double)0.0F};
      }
   }

   public static boolean wholeOn(Point a, Point b, Rect r) {
      double[] к = onSegment(a, b, r);
      return к != null && к[0] <= 1.0E-6 && к[1] >= 0.999999;
   }

   public static Point along(Point a, Point b, double доля) {
      return new Point(a.x() + (b.x() - a.x()) * доля, a.y() + (b.y() - a.y()) * доля);
   }

   private static double[] lid(Rect eye, double share, double tiltDeg, boolean keepBelow) {
      double mid = eye.y() + eye.h() * share / (double)100.0F;
      double skew = Math.tan(Math.toRadians(tiltDeg)) * eye.w() / (double)2.0F;
      double left = mid - skew;
      double right = mid + skew;
      double slope = (right - left) / eye.w();
      double[] plane = new double[]{-slope, (double)1.0F, slope * eye.x() - left};
      if (!keepBelow) {
         plane[0] = -plane[0];
         plane[1] = -plane[1];
         plane[2] = -plane[2];
      }

      return plane;
   }

   private static List<Point> cut(List<Point> poly, double[] plane) {
      List<Point> out = new ArrayList(poly.size() + 2);

      for(int i = 0; i < poly.size(); ++i) {
         Point a = (Point)poly.get(i);
         Point b = (Point)poly.get((i + 1) % poly.size());
         double da = plane[0] * a.x() + plane[1] * a.y() + plane[2];
         double db = plane[0] * b.x() + plane[1] * b.y() + plane[2];
         if (da >= (double)0.0F) {
            out.add(a);
         }

         if (da >= (double)0.0F != db >= (double)0.0F) {
            double t = da / (da - db);
            out.add(new Point(a.x() + (b.x() - a.x()) * t, a.y() + (b.y() - a.y()) * t));
         }
      }

      return out;
   }

   public static record Point(double x, double y) {
   }

   public static record Rect(double x, double y, double w, double h) {
      public double right() {
         return this.x + this.w;
      }

      public double bottom() {
         return this.y + this.h;
      }

      public double midX() {
         return this.x + this.w / (double)2.0F;
      }

      public double midY() {
         return this.y + this.h / (double)2.0F;
      }
   }
}
