package net.donila.friend.nodes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.task.Task;

public final class Tree {
   final String name;
   final int rank;
   final String source;
   final Sheet main;

   public static Builder builder(String name, int rank, String source) {
      return new Builder(name, rank, source);
   }

   private Tree(String name, int rank, String source, Sheet main) {
      this.name = name;
      this.rank = rank;
      this.source = source;
      this.main = main;
   }

   static enum Kind {
      TASK,
      TAKE,
      ASK,
      ACT,
      END,
      ANSWER,
      CALL;

      // $FF: synthetic method
      private static Kind[] $values() {
         return new Kind[]{TASK, TAKE, ASK, ACT, END, ANSWER, CALL};
      }
   }

   static final class Node {
      final Sheet sheet;
      final int id;
      final String text;
      final Kind kind;
      Question question;
      Action action;
      String answer;
      String call;
      Sheet target;
      final Map<String, Node> on = new LinkedHashMap();

      Node(Sheet sheet, int id, String text, Kind kind) {
         this.sheet = sheet;
         this.id = id;
         this.text = text;
         this.kind = kind;
      }

      String where() {
         return "лист «" + this.sheet.name + "», нода " + this.id + " («" + this.text + "»)";
      }
   }

   private static record Arrow(int from, String answer, int to) {
   }

   public static final class Sheet {
      final String name;
      final Map<Integer, Node> nodes = new LinkedHashMap();
      private final List<Arrow> arrows = new ArrayList();
      Node start;

      private Sheet(String name) {
         this.name = name;
      }

      private Node add(int id, String text, Kind kind) {
         Node node = new Node(this, id, text, kind);
         if (this.nodes.putIfAbsent(id, node) != null) {
            throw new IllegalStateException("лист «" + this.name + "»: нода " + id + " записана дважды");
         } else {
            if (this.start == null) {
               this.start = node;
            }

            return node;
         }
      }

      public void task(int id, String text) {
         this.add(id, text, Tree.Kind.TASK);
      }

      public void take(int id, String text) {
         this.add(id, text, Tree.Kind.TAKE);
      }

      public void ask(int id, String text, Question question) {
         this.add(id, text, Tree.Kind.ASK).question = question;
      }

      public void act(int id, String text, Action action) {
         this.add(id, text, Tree.Kind.ACT).action = action;
      }

      public void end(int id, String text) {
         this.add(id, text, Tree.Kind.END);
      }

      public void answer(int id, String text, String answer) {
         this.add(id, text, Tree.Kind.ANSWER).answer = answer;
      }

      public void call(int id, String text, String sheet) {
         this.add(id, text, Tree.Kind.CALL).call = sheet;
      }

      public void arrow(int from, int to) {
         this.arrows.add(new Arrow(from, "", to));
      }

      public void arrow(int from, String answer, int to) {
         this.arrows.add(new Arrow(from, answer, to));
      }
   }

   public static final class Builder {
      private final String name;
      private final int rank;
      private final String source;
      private final Map<String, Sheet> sheets = new LinkedHashMap();

      private Builder(String name, int rank, String source) {
         this.name = name;
         this.rank = rank;
         this.source = source;
      }

      public Sheet sheet(String name) {
         Sheet sheet = new Sheet(name);
         if (this.sheets.putIfAbsent(name, sheet) != null) {
            throw new IllegalStateException("дело «" + this.name + "»: лист «" + name + "» записан дважды");
         } else {
            return sheet;
         }
      }

      public Task build() {
         if (this.sheets.isEmpty()) {
            throw new IllegalStateException("дело «" + this.name + "»: ни одного листа");
         } else {
            for(Sheet sheet : this.sheets.values()) {
               for(Arrow arrow : sheet.arrows) {
                  Node from = (Node)sheet.nodes.get(arrow.from());
                  Node to = (Node)sheet.nodes.get(arrow.to());
                  if (from == null || to == null) {
                     String var11 = sheet.name;
                     throw new IllegalStateException("лист «" + var11 + "»: стрелка " + arrow.from() + " → " + arrow.to() + " ведёт мимо нод");
                  }

                  if (from.on.putIfAbsent(arrow.answer(), to) != null) {
                     String var10002 = from.where();
                     throw new IllegalStateException(var10002 + ": две стрелки «" + arrow.answer() + "»");
                  }
               }

               for(Node node : sheet.nodes.values()) {
                  if (node.kind == Tree.Kind.CALL) {
                     node.target = (Sheet)this.sheets.get(node.call);
                     if (node.target == null) {
                        String var13 = node.where();
                        throw new IllegalStateException(var13 + ": зовёт лист «" + node.call + "», а его нет");
                     }
                  }

                  boolean ends = node.kind == Tree.Kind.END || node.kind == Tree.Kind.ANSWER;
                  if (ends != node.on.isEmpty()) {
                     String var12 = node.where();
                     throw new IllegalStateException(var12 + (ends ? ": из конца выходит стрелка" : ": из ноды никуда не идёт"));
                  }
               }
            }

            Sheet main = (Sheet)this.sheets.values().iterator().next();
            if (main.start != null && main.start.kind == Tree.Kind.TASK) {
               return new TreeTask(new Tree(this.name, this.rank, this.source, main));
            } else {
               throw new IllegalStateException("дело «" + this.name + "»: главный лист начинается не с «дело»");
            }
         }
      }
   }
}
