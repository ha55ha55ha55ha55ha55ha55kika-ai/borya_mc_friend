package net.donila.friend.task;

import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Request;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ДелаетВещи implements Task, Мастерит {
   static final int RANK = 1;
   static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
   static final int У_СУНДУКА = 10;
   static final int ДОЙТИ = 1200;
   static final int ЖДАТЬ_ОТВЕТ = 1200;
   static final double К_ТЕБЕ = (double)3.5F;
   private Шаг решено;
   private Шаг шаг;
   private boolean кончил;
   private BlockPos сундук;
   private ДеревянныеВещи.Вещь вещь;
   private ДеревянныеВещи.Ступень ступень;
   private BlockPos верстак;
   private boolean временный;
   private final List<ДеревянныеВещи.Заказ> делать = new ArrayList();
   private int камняНадо;
   private Мастерская мастерская;
   private final List<ЖелезныеВещи.Доспех> доспехи = new ArrayList();
   private Плавильня плавильня;
   private BlockPos печка;
   private int железаНадо;
   private boolean ставитПечку;
   private boolean просилВернуть;
   private boolean сказалСломал;
   private Ставит ставит;
   private BlockPos куда;
   private boolean уТебя;
   private long ждётДо;
   private PlayerEntity ты;
   private int trip = -1;
   private BlockPos послан;
   private long идтиНеРаньше;
   private int неВышло;
   private long шагС;
   private boolean уСундука;
   private BlockPos открыт;
   private long паузаДо;
   private boolean переложил;
   private Vec3d тыСтоял;
   static final double ТЫ_СДВИНУЛСЯ = (double)3.0F;

   public String name() {
      if (this.шаг == null) {
         return "делает себе вещи";
      } else {
         String var10000;
         switch (this.шаг.ordinal()) {
            case 0 -> var10000 = "берёт инструмент из сундука";
            case 1 -> var10000 = "берёт дерево из сундука";
            case 2 -> var10000 = "ставит верстак";
            case 3 -> var10000 = this.мастерская != null && this.мастерская.сейчас() != null ? this.мастерская.сейчас().дело() : "делает себе вещи";
            case 4 -> var10000 = "кладёт дерево в сундук";
            case 5 -> var10000 = "идёт за деревом";
            case 6 -> var10000 = "просит дерево";
            case 7 -> var10000 = "забирает свой верстак";
            case 8 -> var10000 = "берёт булыжник из сундука";
            case 9 -> var10000 = "просит булыжник";
            case 10 -> var10000 = "делает себе вещи";
            case 11 -> var10000 = "идёт за камнем";
            case 12 -> var10000 = "берёт железо из сундука";
            case 13 -> var10000 = "берёт топливо из сундука";
            case 14 -> var10000 = "просит железо";
            case 15 -> var10000 = "ставит печку";
            case 16 -> var10000 = "плавит железо";
            case 17 -> var10000 = "просит вернуть";
            case 18 -> var10000 = "подбирает своё у печки";
            case 19 -> var10000 = "забирает свою печку";
            case 20 -> var10000 = "просит булыжник";
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }
   }

   public ItemStack мастерит() {
      return this.шаг == ДелаетВещи.Шаг.ДЕЛАЕТ && this.мастерская != null ? this.мастерская.мастерит() : ItemStack.EMPTY;
   }

   static boolean делаетРядомСТобой(BoryaEntity who) {
      Task var2 = who.tasks().current();
      boolean var10000;
      if (var2 instanceof ДелаетВещи д) {
         if (д.тыСтоял != null) {
            var10000 = true;
            return var10000;
         }
      }

      var10000 = false;
      return var10000;
   }

   static boolean тыУшёл(BoryaEntity who) {
      Task var2 = who.tasks().current();
      if (var2 instanceof ДелаетВещи д) {
         if (д.тыСтоял != null) {
            PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
            return ты == null || ты.getPos().distanceTo(д.тыСтоял) > (double)3.0F;
         }
      }

      return false;
   }

   public String doing() {
      String var10000 = this.шаг == null ? "" : this.шаг.name().toLowerCase();
      return var10000 + (this.делать.isEmpty() ? "" : " " + String.valueOf(this.делать)) + (this.доспехи.isEmpty() ? "" : " " + String.valueOf(this.доспехи)) + (this.ставит == null ? "" : ", верстак: " + this.ставит.name().toLowerCase());
   }

   public int rank() {
      return 1;
   }

   public boolean claims(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (ДеревянныеВещи.добыча() && !who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.вОбмороке() && (!who.злится() || who.злитсяЗаПечку()) && who.дрова() == null) {
            Task сейчас = who.tasks().current();
            if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода)) {
               return false;
            }

            if (who.age % 40 != 0) {
               return false;
            }

            this.решено = this.решить(who, мир);
            return this.решено != null;
         }
      }

      return false;
   }

   private Шаг решить(BoryaEntity who, ServerWorld мир) {
      ЗапасДерева з = who.запасДерева();
      HomeMemory.Дом дом = who.дом().дом();
      List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.нужны(who);
      this.делать.clear();
      this.сундук = null;
      this.вещь = null;
      this.ступень = null;
      this.верстак = null;
      this.камняНадо = 0;
      this.доспехи.clear();
      this.печка = null;
      this.железаНадо = 0;
      ЖелезныеВещи.Расклад жр = null;
      if (ЖелезныеВещи.делает()) {
         who.запасЖелеза().пересчитать();
         жр = who.запасЖелеза().расклад(who, мир);
         Шаг срочно = this.железоСрочно(who, мир);
         if (срочно != null) {
            return срочно;
         }
      }

      BlockPos уличный = з.уличныйВерстак();
      if (уличный != null) {
         if (мир.canSetBlock(уличный) && мир.getBlockState(уличный).isOf(Blocks.field_9980)) {
            if ((дом == null || верстакДома(who, мир, дом, уличный)) && уличный.getSquaredDistance(who.getBlockPos()) <= (double)1024.0F) {
               this.верстак = уличный;
               return ДелаетВещи.Шаг.УЛИЧНЫЙ;
            }
         } else {
            з.уличныйВерстак((BlockPos)null);
         }
      }

      if (дом == null && ДеревянныеВещи.тыРядом(who) == null) {
         return null;
      } else {
         ДеревянныеВещи.Дерево вМешке = ДеревянныеВещи.вМешке(who);
         if (нужны.isEmpty()) {
            Шаг железный = жр == null ? null : this.железо(who, мир, жр, дом);
            if (железный != null) {
               return железный;
            } else if (жр != null && !жр.доспехиСейчас.isEmpty()) {
               this.доспехи.addAll(жр.доспехиСейчас);
               return this.дерево(who, мир, з, дом, вМешке);
            } else if (!ДеревянныеВещи.наборПолон(who)) {
               return вМешке.вДосках() >= ДеревянныеВещи.досокНаНабор(who) ? ДелаетВещи.Шаг.НАБОР : this.дерево(who, мир, з, дом, вМешке);
            } else if (дом != null && who.запасБлоков().уСвоегоДома(who) && лишнееДерево(who) > 0) {
               this.сундук = ДеревянныеВещи.сундукКуда(who, мир, ДеревянныеВещи::дерево);
               return this.сундук != null ? ДелаетВещи.Шаг.ЛИШНЕЕ : null;
            } else {
               return жр == null ? null : this.железоПотом(who, мир, жр, дом);
            }
         } else {
            if (дом != null) {
               for(ДеревянныеВещи.Заказ з1 : нужны) {
                  ДеревянныеВещи.Вещь в = з1.вещь();
                  List<ItemStack> мои = ДеревянныеВещи.мои(who, в);

                  for(BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
                     Inventory ящик = Box.at(мир, p);
                     if (ящик != null && !ДеревянныеВещи.готоваяВ(ящик, в, мои, з1.ступень()).isEmpty()) {
                        this.сундук = p;
                        this.вещь = в;
                        this.ступень = з1.ступень();
                        return ДелаетВещи.Шаг.ГОТОВОЕ;
                     }
                  }
               }
            }

            Шаг железный = жр == null ? null : this.железо(who, мир, жр, дом);
            if (железный != null) {
               return железный;
            } else {
               int камняУНего = ДеревянныеВещи.камняУНего(who);
               int камняНаВсе = ДеревянныеВещи.камняНа(ДеревянныеВещи.каменные(нужны));
               if (дом != null && камняНаВсе > камняУНего) {
                  BlockPos сКамнем = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::камень);
                  if (сКамнем != null) {
                     Inventory сам = who.bag();
                     if (сам instanceof МешокБори) {
                        МешокБори мешок = (МешокБори)сам;
                        if (мешок.canInsert(new ItemStack(Items.COBBLESTONE))) {
                           this.сундук = сКамнем;
                           this.камняНадо = камняНаВсе - камняУНего;
                           return ДелаетВещи.Шаг.КАМЕНЬ;
                        }
                     }
                  }
               }

               List<ДеревянныеВещи.Заказ> ждутЕщё = ДеревянныеВещи.ждутКамня(нужны, камняУНего);
               if (!ждутЕщё.isEmpty() && дом != null && з.лесенка() != null && who.getBlockPos().getSquaredDistance(з.лесенка()) < (double)256.0F && Кирка.ступеньКирки() >= 1 && who.естьКирка() && ЗапасБлоков.днём(мир) && !Sleep.тыЛёг(мир, who) && who.meters().value("энергия") >= (double)5.0F) {
                  this.камняНадо = ДеревянныеВещи.камняНа(ждутЕщё);
                  return ДелаетВещи.Шаг.КОПАТЬ_КАМЕНЬ;
               } else {
                  this.делать.addAll(ДеревянныеВещи.сделаетИз(who, мир, нужны, камняУНего));
                  if (жр != null) {
                     this.доспехи.addAll(жр.доспехиСейчас);
                  }

                  if (!this.пусто()) {
                     return this.дерево(who, мир, з, дом, вМешке);
                  } else {
                     List<ДеревянныеВещи.Заказ> ждут = ДеревянныеВещи.ждутКамня(нужны, камняУНего);
                     if (!ждут.isEmpty()) {
                        boolean сам = ДеревянныеВещи.добудетСам(who, мир, ДеревянныеВещи.Ступень.КАМЕНЬ);
                        if (!сам && !з.камняПросил() && ДеревянныеВещи.тыРядом(who) != null) {
                           return ДелаетВещи.Шаг.КАМЕНЬ_ДАЙ;
                        } else if (дом != null && сам && who.естьКирка() && ЗапасБлоков.днём(мир) && !Wood.дождь(мир, who) && !Sleep.тыЛёг(мир, who) && who.meters().value("энергия") >= (double)5.0F) {
                           this.камняНадо = ДеревянныеВещи.камняНа(ждут);
                           return ДелаетВещи.Шаг.КОПАТЬ_КАМЕНЬ;
                        } else if (!ДеревянныеВещи.наборПолон(who)) {
                           return вМешке.вДосках() >= ДеревянныеВещи.досокНаНабор(who) ? ДелаетВещи.Шаг.НАБОР : this.дерево(who, мир, з, дом, вМешке);
                        } else {
                           return жр == null ? null : this.железоПотом(who, мир, жр, дом);
                        }
                     } else {
                        return жр == null ? null : this.железоПотом(who, мир, жр, дом);
                     }
                  }
               }
            }
         }
      }
   }

   private Шаг дерево(BoryaEntity who, ServerWorld мир, ЗапасДерева з, HomeMemory.Дом дом, ДеревянныеВещи.Дерево вМешке) {
      BlockPos рядом = верстакДома(who, мир, дом);
      boolean верстакЕсть = рядом != null || ДеревянныеВещи.верстакВМешке(who);
      ДеревянныеВещи.Дерево всего = дом == null ? вМешке : вМешке.плюс(ДеревянныеВещи.вСундуках(who, мир));
      int набор = this.пусто() ? ДеревянныеВещи.досокНаНабор(who) : 0;
      int надо = ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), всего.палок()) + набор + this.досокСверх();
      if (всего.вДосках() >= надо) {
         if (вМешке.вДосках() < ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), вМешке.палок()) + набор + this.досокСверх()) {
            this.сундук = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::дерево);
            return this.сундук != null ? ДелаетВещи.Шаг.ДЕРЕВО : null;
         } else if (this.пусто()) {
            return ДелаетВещи.Шаг.НАБОР;
         } else if (рядом != null) {
            this.верстак = рядом;
            return ДелаетВещи.Шаг.ДЕЛАЕТ;
         } else {
            return ДелаетВещи.Шаг.ВЕРСТАК;
         }
      } else if (!з.деревьевНет(мир)) {
         if (ЗапасБлоков.днём(мир) && !Wood.дождь(мир, who) && !Sleep.тыЛёг(мир, who) && !(who.meters().value("энергия") < (double)5.0F)) {
            return дом == null && ДеревянныеВещи.тыРядом(who) == null ? null : ДелаетВещи.Шаг.ПОХОД;
         } else {
            return null;
         }
      } else {
         return !з.просилДерево() && ДеревянныеВещи.тыРядом(who) != null ? ДелаетВещи.Шаг.ПРОСИТ : null;
      }
   }

   private static BlockPos верстакДома(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
      return ДеревянныеВещи.верстакРядом(мир, дом == null ? who.getBlockPos() : BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z()));
   }

   private static int лишнееДерево(BoryaEntity who) {
      ДеревянныеВещи.Дерево д = ДеревянныеВещи.вМешке(who);
      int держит = ДеревянныеВещи.наборСДосками() ? Math.min(д.досок(), 3) : 0;
      return Math.max(0, д.вДосках() - держит);
   }

   private static boolean верстакДома(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом, BlockPos кроме) {
      BlockPos центр = BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z());
      BlockPos в = ДеревянныеВещи.верстакРядом(мир, центр);
      return в != null && !в.equals(кроме) && BoryaBed.вДоме(дом, в);
   }

   public void begin(BoryaEntity who) {
      this.шаг = this.решено;
      this.решено = null;
      this.кончил = false;
      this.мастерская = null;
      this.временный = false;
      this.ставит = this.шаг != ДелаетВещи.Шаг.ВЕРСТАК && this.шаг != ДелаетВещи.Шаг.ПЕЧКА ? null : ДелаетВещи.Ставит.СДЕЛАТЬ;
      this.ставитПечку = this.шаг == ДелаетВещи.Шаг.ПЕЧКА;
      who.запасЖелеза().ставитПечку = this.ставитПечку;
      this.плавильня = this.шаг == ДелаетВещи.Шаг.ПЛАВИТ && this.печка != null ? new Плавильня(this.печка) : null;
      this.просилВернуть = false;
      this.сказалСломал = false;
      this.куда = null;
      this.уТебя = false;
      this.ты = null;
      this.trip = -1;
      this.послан = null;
      this.неВышло = 0;
      this.шагС = who.getWorld().getTime();
      this.уСундука = false;
      this.открыт = null;
      this.переложил = false;
      this.паузаДо = 0L;
      PlayerEntity тыТут = who.дом().дом() == null ? ДеревянныеВещи.тыРядом(who) : null;
      this.тыСтоял = тыТут == null ? null : тыТут.getPos();
      McFriend.LOGGER.info("Боря: добыча — {} {}{}{}", new Object[]{this.шаг, this.делать, this.доспехи.isEmpty() ? "" : " " + String.valueOf(this.доспехи), this.шаг == ДелаетВещи.Шаг.КАМЕНЬ ? " (камня взять " + this.камняНадо + ")" : ""});
      if (this.шаг == ДелаетВещи.Шаг.ДЕЛАЕТ && this.верстак != null) {
         this.мастерская = new Мастерская(this.верстак, this.очередь());
      }

   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   public void end(BoryaEntity who) {
      if (this.мастерская != null) {
         this.мастерская.бросить(who);
      }

      if (this.плавильня != null) {
         this.плавильня.бросить(who);
         this.плавильня = null;
      }

      who.запасЖелеза().ставитПечку = false;
      if (this.открыт != null) {
         World var3 = who.getWorld();
         if (var3 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var3;
            Box.close(мир, this.открыт);
            this.открыт = null;
         }
      }

      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.trip = -1;
      who.вплавь(false);
      ЗапасДерева з = who.запасДерева();
      if (з.ждётОтвета() || this.ставит == ДелаетВещи.Ставит.ЖДЁТ_ПОКАЗ) {
         з.вопрос = "";
         з.ответ = "";
         з.показКончен();
         if (this.ставит == ДелаетВещи.Ставит.ЖДЁТ_ПОКАЗ) {
            this.показ(this.ты, false);
         }
      }

      if (this.временный && this.верстак != null) {
         World var4 = who.getWorld();
         if (var4 instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)var4;
            if (мир.getBlockState(this.верстак).isOf(Blocks.field_9980)) {
               if (this.верстак.getSquaredDistance(who.getPos()) <= (double)25.0F) {
                  ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
               } else {
                  з.уличныйВерстак(this.верстак);
               }
            }
         }
      }

      this.временный = false;
      this.мастерская = null;
      this.шаг = null;
      this.тыСтоял = null;
   }

   public void tick(BoryaEntity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         if (this.шаг != null) {
            long сейчас = мир.getTime();
            if (who.отвечает()) {
               return;
            }

            switch (this.шаг.ordinal()) {
               case 0:
               case 1:
               case 4:
               case 8:
               case 12:
               case 13:
                  this.уСундука(who, мир, сейчас);
                  break;
               case 2:
               case 15:
                  this.верстак(who, мир, сейчас);
                  break;
               case 3:
                  this.делает(who, мир);
                  break;
               case 5:
                  this.поход(who, мир);
                  break;
               case 6:
                  this.просит(who, мир, сейчас);
                  break;
               case 7:
                  this.уличный(who, мир, сейчас);
                  break;
               case 9:
                  this.проситКамень(who, мир, сейчас);
                  break;
               case 10:
                  boolean полон = ДеревянныеВещи.собратьНабор(who, мир);
                  McFriend.LOGGER.info("Боря: добыча — набор с собой {}: верстак {}, палок {}, досок {}", new Object[]{полон ? "собран" : "собран не весь", ДеревянныеВещи.верстакВМешке(who), Box.count(who.bag(), ДеревянныеВещи::палка), Box.count(who.bag(), ДеревянныеВещи::доска)});
                  this.кончил = true;
                  break;
               case 11:
                  who.запасДерева().копатьКамня(this.камняНадо);
                  McFriend.LOGGER.info("Боря: добыча — камня не хватает на {}: иду копать себе {} камня", ДеревянныеВещи.ждутКамня(ДеревянныеВещи.нужны(who), ДеревянныеВещи.камняУНего(who)), this.камняНадо);
                  this.кончил = true;
                  break;
               case 14:
                  Identifier var7 = Lines.ЖЕЛЕЗО_ДАЙ;
                  ЗапасЖелеза var8 = who.запасЖелеза();
                  Objects.requireNonNull(var8);
                  this.попросить(who, мир, сейчас, var7, var8::попросил, "железо");
                  break;
               case 16:
                  this.плавит(who, мир);
                  break;
               case 17:
                  this.верни(who, мир, сейчас);
                  break;
               case 18:
                  this.подобрать(who, мир, сейчас);
                  break;
               case 19:
                  this.уличнаяПечка(who, мир, сейчас);
                  break;
               case 20:
                  Identifier var10004 = Lines.ПЕЧКА_КАМЕНЬ_ДАЙ;
                  ЗапасЖелеза var10005 = who.запасЖелеза();
                  Objects.requireNonNull(var10005);
                  this.попросить(who, мир, сейчас, var10004, var10005::попросилКамень, "булыжник на печку");
            }

            return;
         }
      }

      this.кончил = true;
   }

   private void уСундука(BoryaEntity who, ServerWorld мир, long сейчас) {
      if (this.сундук != null && мир.getBlockState(this.сундук).getBlock() instanceof ChestBlock) {
         if (!this.уСундука) {
            if (this.подойти(who, мир, this.сундук, 1.8)) {
               who.stop();
               this.trip = -1;
               Box.open(мир, this.сундук);
               this.открыт = this.сундук;
               Gaze.глазами(who, Vec3d.ofCenter(this.сундук));
               this.уСундука = true;
               this.паузаДо = сейчас + 10L;
            } else {
               if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
                  McFriend.LOGGER.info("Боря: добыча — до сундука {} не дошёл", this.сундук.toShortString());
                  this.кончил = true;
               }

            }
         } else {
            Gaze.глазами(who, Vec3d.ofCenter(this.сундук));
            if (сейчас >= this.паузаДо) {
               if (!this.переложил) {
                  Inventory ящик = Box.at(мир, this.сундук);
                  if (ящик != null) {
                     switch (this.шаг.ordinal()) {
                        case 0:
                           this.взятьГотовое(who, ящик);
                           break;
                        case 1:
                           this.взятьДерево(who, ящик);
                        case 2:
                        case 3:
                        case 5:
                        case 6:
                        case 7:
                        case 9:
                        case 10:
                        case 11:
                        default:
                           break;
                        case 4:
                           this.положитьДерево(who, ящик);
                           break;
                        case 8:
                           this.взятьКамень(who, ящик);
                           break;
                        case 12:
                           this.взятьЖелезо(who, ящик);
                           break;
                        case 13:
                           this.взятьТопливо(who, ящик);
                     }

                     ящик.markDirty();
                  }

                  who.swingHand(Hand.field_5808);
                  this.переложил = true;
                  this.паузаДо = сейчас + 10L;
               } else {
                  Box.close(мир, this.сундук);
                  this.открыт = null;
                  this.кончил = true;
               }
            }
         }
      } else {
         this.кончил = true;
      }
   }

   private void взятьГотовое(BoryaEntity who, Inventory ящик) {
      ItemStack готовая = ДеревянныеВещи.готоваяВ(ящик, this.вещь, ДеревянныеВещи.мои(who, this.вещь), this.ступень);
      if (!готовая.isEmpty()) {
         ItemStack взял = готовая.split(1);
         ItemStack остаток = who.stow(взял);
         if (!остаток.isEmpty()) {
            готовая.increment(остаток.getCount());
         } else {
            McFriend.LOGGER.info("Боря: добыча — взял из сундука {}", взял.getItem());
         }
      }
   }

   private void взятьДерево(BoryaEntity who, Inventory ящик) {
      boolean верстакЕсть = верстакДома(who, (ServerWorld)who.getWorld(), who.дом().дом()) != null || ДеревянныеВещи.верстакВМешке(who);
      int взял = 0;

      while(ДеревянныеВещи.вМешке(who).вДосках() < ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), ДеревянныеВещи.вМешке(who).палок()) + (this.пусто() ? ДеревянныеВещи.досокНаНабор(who) : 0) + this.досокСверх()) {
         int было = взял;

         for(int i = 0; i < ящик.size(); ++i) {
            ItemStack s = ящик.getStack(i);
            if (ДеревянныеВещи.дерево(s)) {
               ItemStack одно = s.split(1);
               ItemStack остаток = who.stow(одно);
               if (остаток.isEmpty()) {
                  ++взял;
                  break;
               }

               s.increment(остаток.getCount());
            }
         }

         if (взял == было) {
            break;
         }
      }

      McFriend.LOGGER.info("Боря: добыча — взял из сундука дерева {} шт., в мешке {}", взял, ДеревянныеВещи.вМешке(who));
   }

   private void положитьДерево(BoryaEntity who, Inventory ящик) {
      int палокОставить = ДеревянныеВещи.наборНужен() ? 2 : 0;
      int досокОставить = ДеревянныеВещи.наборСДосками() ? 3 : 0;
      int сколько = Box.move(who.bag(), ящик, ДеревянныеВещи::бревно, Integer.MAX_VALUE);
      сколько += Box.move(who.bag(), ящик, ДеревянныеВещи::доска, Math.max(0, Box.count(who.bag(), ДеревянныеВещи::доска) - досокОставить));
      сколько += Box.move(who.bag(), ящик, ДеревянныеВещи::палка, Math.max(0, Box.count(who.bag(), ДеревянныеВещи::палка) - палокОставить));
      McFriend.LOGGER.info("Боря: добыча — положил в сундук дерева {} шт.", сколько);
   }

   private void взятьКамень(BoryaEntity who, Inventory ящик) {
      int взял = 0;

      for(int i = 0; i < ящик.size() && взял < this.камняНадо; ++i) {
         ItemStack s = ящик.getStack(i);
         if (ДеревянныеВещи.камень(s)) {
            int n = Math.min(s.getCount(), this.камняНадо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (!остаток.isEmpty()) {
               s.increment(остаток.getCount());
               break;
            }
         }
      }

      McFriend.LOGGER.info("Боря: добыча — взял из сундука камня {} (нужно было {}), у меня {}", new Object[]{взял, this.камняНадо, ДеревянныеВещи.камняУНего(who)});
   }

   private void верстак(BoryaEntity who, ServerWorld мир, long сейчас) {
      ЗапасДерева з = who.запасДерева();
      HomeMemory.Дом дом = who.дом().дом();
      switch (this.ставит.ordinal()) {
         case 0:
            label267: {
               if (this.ставитПечку) {
                  if (Печка.вМешке(who) || Печка.сделать(who, мир)) {
                     break label267;
                  }
               } else if (ДеревянныеВещи.верстакВМешке(who) || ДеревянныеВещи.сделатьВерстак(who, мир)) {
                  break label267;
               }

               McFriend.LOGGER.info("Боря: добыча — {}", this.ставитПечку ? "на печку не хватило булыжника" : "на верстак не хватило досок");
               this.кончил = true;
               return;
            }

            this.ставит = ДелаетВещи.Ставит.РЕШИТЬ;
            break;
         case 1:
            if (дом == null) {
               this.куда = ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
               this.временный = true;
               this.ставит = ДелаетВещи.Ставит.ПОСТАВИТЬ;
            } else if ((this.ты = ДеревянныеВещи.тыРядом(who)) != null) {
               this.ставит = ДелаетВещи.Ставит.К_ТЕБЕ;
               this.шагС = сейчас;
            } else {
               this.куда = this.наУлице(who, мир, дом);
               this.ставит = ДелаетВещи.Ставит.ИДТИ;
               this.шагС = сейчас;
            }

            if (this.ставит != ДелаетВещи.Ставит.К_ТЕБЕ && this.куда == null) {
               McFriend.LOGGER.info("Боря: добыча — некуда поставить верстак");
               this.кончил = true;
            }
            break;
         case 2:
            if (this.ты != null && this.ты.isAlive() && !((double)this.ты.distanceTo(who) > (double)32.0F)) {
               if (!this.подойти(who, мир, this.ты.getBlockPos(), (double)3.5F)) {
                  if (сейчас - this.шагС > 1200L) {
                     this.кончил = true;
                  }

                  return;
               }

               who.stop();
               this.trip = -1;
               з.вопрос = "верстак";
               з.ответ = "";
               this.ждётДо = сейчас + 1200L;
               Remark.сказать(who, this.ставитПечку ? Lines.ПЕЧКА_ГДЕ : Lines.ВЕРСТАК_ГДЕ, this);
               McFriend.LOGGER.info("Боря: добыча — спрашиваю, где поставить {}", this.ставитПечку ? "печку" : "верстак");
               this.ставит = ДелаетВещи.Ставит.ЖДЁТ_ОТВЕТ;
               break;
            }

            this.ставит = ДелаетВещи.Ставит.РЕШИТЬ;
            this.ты = null;
            this.куда = this.наУлице(who, мир, дом);
            this.ставит = this.куда != null ? ДелаетВещи.Ставит.ИДТИ : ДелаетВещи.Ставит.РЕШИТЬ;
            if (this.куда == null) {
               this.кончил = true;
            }

            return;
         case 3:
            if (this.ты != null) {
               Gaze.глазами(who, this.ты.getEyePos());
            }

            if ("покажу".equals(з.ответ) && this.ты != null) {
               з.вопрос = "";
               з.ответ = "";
               з.ждатьПоказа(this.ты.getUuid());
               this.показ(this.ты, true);
               this.ждётДо = сейчас + 1200L;
               who.ответить(this.ставитПечку ? Lines.ПЕЧКА_ПОКАЖУ : Lines.ВЕРСТАК_ПОКАЖУ, this.ты);
               this.ты.sendMessage(Text.translatable(this.ставитПечку ? "mcfriend.furnace.show" : "mcfriend.table.show"), true);
               this.ставит = ДелаетВещи.Ставит.ЖДЁТ_ПОКАЗ;
               McFriend.LOGGER.info("Боря: добыча — «Сейчас покажу»: жду твой щелчок по блоку");
               return;
            }

            boolean где = "где хочешь".equals(з.ответ);
            if (где || сейчас > this.ждётДо) {
               з.вопрос = "";
               з.ответ = "";
               if (где && this.ты != null) {
                  who.ответить(this.ставитПечку ? Lines.ПЕЧКА_ГДЕ_ХОЧЕШЬ : Lines.ВЕРСТАК_ГДЕ_ХОЧЕШЬ, this.ты);
               }

               this.куда = this.уСебя(who, мир, дом);
               this.уТебя = this.ты != null;
               this.ставит = this.куда != null ? ДелаетВещи.Ставит.ИДТИ : ДелаетВещи.Ставит.РЕШИТЬ;
               this.шагС = сейчас;
               McFriend.LOGGER.info("Боря: добыча — {}: ставлю у себя {}", где ? "«Ставь где хочешь»" : "ответа нет", this.куда);
               if (this.куда == null) {
                  this.кончил = true;
               }
            }
            break;
         case 4:
            BlockPos показано = з.показано();
            if (this.ты != null) {
               Gaze.глазами(who, this.ты.getEyePos());
            }

            if (показано != null) {
               з.показКончен();
               this.показ(this.ты, false);
               this.куда = показано;
               this.уТебя = true;
               this.ставит = ДелаетВещи.Ставит.ИДТИ;
               this.шагС = сейчас;
               McFriend.LOGGER.info("Боря: добыча — ты показал место верстаку {}", показано.toShortString());
            } else if (сейчас > this.ждётДо) {
               з.показКончен();
               this.показ(this.ты, false);
               this.куда = this.уСебя(who, мир, дом);
               this.уТебя = this.ты != null;
               this.ставит = this.куда != null ? ДелаетВещи.Ставит.ИДТИ : ДелаетВещи.Ставит.РЕШИТЬ;
               this.шагС = сейчас;
               if (this.куда == null) {
                  this.кончил = true;
               }
            }
            break;
         case 5:
            if (this.подойти(who, мир, this.куда, (double)2.5F)) {
               who.stop();
               this.trip = -1;
               this.ставит = ДелаетВещи.Ставит.ПОСТАВИТЬ;
            } else if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
               McFriend.LOGGER.info("Боря: добыча — до места верстака {} не дошёл", this.куда.toShortString());
               this.кончил = true;
            }
            break;
         case 6:
            if (this.куда == null || !ДеревянныеВещи.можноПоставить(мир, who, this.куда)) {
               this.куда = ДеревянныеВещи.гдеПоставить(мир, who, this.куда != null ? this.куда : who.getBlockPos());
            }

            Gaze.глазами(who, this.куда == null ? who.getEyePos() : Vec3d.ofCenter(this.куда));
            if (this.ставитПечку) {
               if (this.куда != null && Печка.поставить(who, мир, this.куда)) {
                  who.запасЖелеза().печка(this.куда, дом != null && !BoryaBed.вДоме(дом, this.куда));
                  McFriend.LOGGER.info("Боря: добыча — поставил печку {}{}", this.куда.toShortString(), who.запасЖелеза().уличная() ? " на улице" : "");
                  if (this.уТебя && this.ты != null && (double)this.ты.distanceTo(who) <= (double)16.0F) {
                     who.ответить(Lines.ПЕЧКА_ПОСТАВИЛ, this.ты);
                  }

                  this.кончил = true;
                  return;
               }

               McFriend.LOGGER.info("Боря: добыча — печку поставить не вышло");
               this.кончил = true;
               return;
            }

            if (this.куда == null || !ДеревянныеВещи.поставитьВерстак(who, мир, this.куда)) {
               McFriend.LOGGER.info("Боря: добыча — верстак поставить не вышло");
               this.кончил = true;
               return;
            }

            this.верстак = this.куда;
            McFriend.LOGGER.info("Боря: добыча — поставил верстак {}{}", this.куда.toShortString(), this.временный ? " на время" : "");
            if (дом != null && !BoryaBed.вДоме(дом, this.куда)) {
               з.уличныйВерстак(this.куда);
            }

            if (!this.временный && this.уТебя && this.ты != null && (double)this.ты.distanceTo(who) <= (double)16.0F) {
               who.ответить(Lines.ВЕРСТАК_ПОСТАВИЛ, this.ты);
            }

            this.шаг = ДелаетВещи.Шаг.ДЕЛАЕТ;
            this.мастерская = new Мастерская(this.верстак, this.очередь());
      }

   }

   private void показ(PlayerEntity ты, boolean on) {
      if (ты instanceof ServerPlayerEntity игрок) {
         if (ServerPlayNetworking.canSend(игрок, ВерстакПоказ.TYPE)) {
            ServerPlayNetworking.send(игрок, new ВерстакПоказ(on, this.ставитПечку));
         }
      }

   }

   private BlockPos уСебя(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
      BlockPos кровать = who.кровать().где();
      if (кровать != null) {
         BlockPos у = ДеревянныеВещи.гдеПоставить(мир, who, кровать);
         if (у != null && (дом == null || BoryaBed.вДоме(дом, у))) {
            return у;
         }
      }

      return ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
   }

   private BlockPos наУлице(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
      if (дом == null) {
         return ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
      } else {
         BlockPos лучшее = null;
         double лучше = Double.MAX_VALUE;
         int cx = (int)Math.floor(дом.x());
         int cz = (int)Math.floor(дом.z());

         for(int dx = -16; dx <= 16; ++dx) {
            for(int dz = -16; dz <= 16; ++dz) {
               double отКрая = ЗапасБлоков.отКраяДома(дом, (double)(cx + dx) + (double)0.5F, (double)(cz + dz) + (double)0.5F);
               if (!(отКрая < (double)2.0F) && !(отКрая > (double)6.0F)) {
                  for(int y = дом.низ() - 2; y <= дом.низ() + 2; ++y) {
                     BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                     double д = p.getSquaredDistance(who.getPos());
                     if (д < лучше && !BoryaBed.вДоме(дом, p) && ДеревянныеВещи.можноПоставить(мир, who, p) && мир.isSkyVisible(p)) {
                        лучше = д;
                        лучшее = p.toImmutable();
                     }
                  }
               }
            }
         }

         return лучшее;
      }
   }

   public static ActionResult щелчок(PlayerEntity игрок, World level, Hand рука, BlockHitResult куда) {
      if (!level.isClient() && level instanceof ServerWorld мир) {
         if (рука == Hand.field_5808) {
            for(BoryaEntity б : мир.getNonSpectatingEntities(BoryaEntity.class, игрок.getBoundingBox().expand((double)64.0F))) {
               if (б.запасДерева().ждётПоказа(игрок.getUuid())) {
                  BlockPos клетка = мир.getBlockState(куда.getBlockPos()).isReplaceable() ? куда.getBlockPos() : куда.getBlockPos().method_10093(куда.getSide());
                  if (!ДеревянныеВещи.можноПоставить(мир, б, клетка)) {
                     игрок.sendMessage(Text.translatable(б.запасЖелеза().ставитПечку ? "mcfriend.furnace.cant" : "mcfriend.table.cant"), true);
                     return ActionResult.field_5812;
                  }

                  б.запасДерева().показал(клетка);
                  игрок.sendMessage(Text.translatable(б.запасЖелеза().ставитПечку ? "mcfriend.furnace.shown" : "mcfriend.table.shown"), true);
                  return ActionResult.field_5812;
               }
            }

            return ActionResult.field_5811;
         }
      }

      return ActionResult.field_5811;
   }

   private boolean пусто() {
      return this.делать.isEmpty() && this.доспехи.isEmpty();
   }

   private int досокСверх() {
      return this.доспехи.stream().mapToInt(ЖелезныеВещи.Доспех::досокСверх).sum();
   }

   private List<ДеревянныеВещи.Изделие> очередь() {
      List<ДеревянныеВещи.Изделие> всё = new ArrayList();

      for(ДеревянныеВещи.Заказ з : this.делать) {
         if (з.вещь() != ДеревянныеВещи.Вещь.ЛОПАТА && з.вещь() != ДеревянныеВещи.Вещь.МОТЫГА) {
            всё.add(з);
         }
      }

      всё.addAll(this.доспехи);

      for(ДеревянныеВещи.Заказ з : this.делать) {
         if (з.вещь() == ДеревянныеВещи.Вещь.ЛОПАТА || з.вещь() == ДеревянныеВещи.Вещь.МОТЫГА) {
            всё.add(з);
         }
      }

      return всё;
   }

   private Шаг железоСрочно(BoryaEntity who, ServerWorld мир) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.долг() > 0) {
         PlayerEntity кто = ж.должник(мир);
         if (кто != null && кто.isAlive() && (double)кто.distanceTo(who) <= (double)16.0F && who.canSee(кто)) {
            return ДелаетВещи.Шаг.ВЕРНИ;
         }
      }

      BlockPos сломана = ж.сломана();
      return сломана != null && мир.canSetBlock(сломана) && сломана.getSquaredDistance(who.getBlockPos()) <= (double)2304.0F ? ДелаетВещи.Шаг.ПОДОБРАТЬ : null;
   }

   private static boolean топливо(ItemStack s) {
      return ЖелезныеВещи.уголь(s) || ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s);
   }

   private static boolean подДождём(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом, BlockPos печка) {
      return Wood.дождь(мир, who) && !BoryaBed.вДоме(дом, печка) && мир.isSkyVisible(печка.up());
   }

   static int плавить(ЖелезныеВещи.Расклад р) {
      return Math.min(Math.max(0, р.наЦель - р.слитков - р.вПечке), р.сырья);
   }

   private Шаг железо(BoryaEntity who, ServerWorld мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом) {
      if (дом == null) {
         return null;
      } else {
         int приНём = р.слитков + р.сырья + р.вПечке;
         if (р.вСундуках > 0 && приНём < р.наЦель) {
            BlockPos с = ДеревянныеВещи.сундукС(who, мир, ЖелезныеВещи::железо);
            if (с != null) {
               this.сундук = с;
               this.железаНадо = р.наЦель - приНём;
               return ДелаетВещи.Шаг.ЖЕЛЕЗО;
            }
         }

         int плавить = плавить(р);
         if (плавить <= 0) {
            return null;
         } else {
            BlockPos печка = Печка.выбрать(who, мир, BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z()));
            if (печка == null) {
               return this.печкуСтавить(who, мир);
            } else if (подДождём(who, мир, дом, печка)) {
               return null;
            } else {
               AbstractFurnaceBlockEntity печь = Печка.тут(мир, печка);
               if (печь != null && Печка.огня(мир, печь) < (Печка.руды(печь) + плавить) * 200 && !Печка.естьЧемТопить(who)) {
                  BlockPos с = ДеревянныеВещи.сундукС(who, мир, ДелаетВещи::топливо);
                  if (с == null) {
                     return null;
                  } else {
                     this.сундук = с;
                     this.железаНадо = плавить;
                     return ДелаетВещи.Шаг.ТОПЛИВО;
                  }
               } else {
                  this.печка = печка;
                  return ДелаетВещи.Шаг.ПЛАВИТ;
               }
            }
         }
      }
   }

   private Шаг печкуСтавить(BoryaEntity who, ServerWorld мир) {
      if (!Печка.вМешке(who) && ДеревянныеВещи.камняУНего(who) < 8) {
         BlockPos сКамнем = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::камень);
         if (сКамнем != null) {
            this.сундук = сКамнем;
            this.камняНадо = 8 - ДеревянныеВещи.камняУНего(who);
            return ДелаетВещи.Шаг.КАМЕНЬ;
         } else {
            PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
            return !who.запасЖелеза().просилКамень() && ты != null && who.canSee(ты) ? ДелаетВещи.Шаг.ПЕЧКА_КАМЕНЬ : null;
         }
      } else {
         return ДелаетВещи.Шаг.ПЕЧКА;
      }
   }

   private Шаг железоПотом(BoryaEntity who, ServerWorld мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.плавит() != null && дом != null && мир.canSetBlock(ж.плавит())) {
         AbstractFurnaceBlockEntity печь = Печка.тут(мир, ж.плавит());
         if (печь != null && !подДождём(who, мир, дом, ж.плавит())) {
            boolean готовое = Math.min(Печка.слитков(печь), ж.моёВПечке()) > 0;
            if (готовое || Печка.огня(мир, печь) > 0 || Печка.естьЧемТопить(who) || ж.топливаЗабрали() > 0) {
               this.печка = ж.плавит();
               return ДелаетВещи.Шаг.ПЛАВИТ;
            }

            BlockPos с = ДеревянныеВещи.сундукС(who, мир, ДелаетВещи::топливо);
            if (с != null) {
               this.сундук = с;
               this.железаНадо = Math.max(1, Печка.руды(печь));
               return ДелаетВещи.Шаг.ТОПЛИВО;
            }
         }
      }

      if (ж.уличная() && ж.плавит() == null && дом != null) {
         BlockPos своя = ж.печка();
         if (мир.canSetBlock(своя) && Печка.тут(мир, своя) != null && своя.getSquaredDistance(who.getBlockPos()) <= (double)1024.0F) {
            BlockPos другая = Печка.свободнаяРядом(мир, BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z()), своя);
            if (другая != null && BoryaBed.вДоме(дом, другая)) {
               this.печка = своя;
               return ДелаетВещи.Шаг.УЛИЧНАЯ;
            }
         }
      }

      if (р.неХватает() > 0 && !ж.просил()) {
         PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
         if (ты != null && who.canSee(ты)) {
            return ДелаетВещи.Шаг.ЖЕЛЕЗО_ДАЙ;
         }
      }

      return null;
   }

   private void плавит(BoryaEntity who, ServerWorld мир) {
      if (this.плавильня == null || this.плавильня.тик(who, мир, this)) {
         this.плавильня = null;
         who.запасЖелеза().проверить(who, мир);
         Шаг срочно = this.железоСрочно(who, мир);
         if (срочно != null) {
            this.шаг = срочно;
            this.просилВернуть = false;
            this.сказалСломал = false;
            this.шагС = мир.getTime();
            this.trip = -1;
            this.послан = null;
            this.неВышло = 0;
            McFriend.LOGGER.info("Боря: добыча — {} сразу, от печки", срочно);
            return;
         }

         this.кончил = true;
      }

   }

   private void попросить(BoryaEntity who, ServerWorld мир, long сейчас, Identifier вид, Runnable отметить, String что) {
      PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
      if (ты != null && who.canSee(ты)) {
         if (!this.подойти(who, мир, ты.getBlockPos(), (double)3.5F)) {
            if (сейчас - this.шагС > 1200L) {
               this.кончил = true;
            }

         } else {
            who.stop();
            this.trip = -1;
            ЖелезныеВещи.Расклад р = вид.equals(Lines.ЖЕЛЕЗО_ДАЙ) ? ЖелезныеВещи.посчитать(who, мир) : null;
            who.ответить(вид, ты, р != null && р.всего() <= 0 ? Set.of("железа нет") : Set.of());
            отметить.run();
            McFriend.LOGGER.info("Боря: железо — попросил у тебя {}{}", что, р == null ? "" : ", своего железа " + р.всего() + ", нужно " + р.нужно);
            this.кончил = true;
         }
      } else {
         this.кончил = true;
      }
   }

   private void верни(BoryaEntity who, ServerWorld мир, long сейчас) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (ж.долг() <= 0) {
         if (this.просилВернуть && this.ты != null) {
            who.ответить(Lines.ПЕЧКА_ВЕРНУЛ, this.ты);
            McFriend.LOGGER.info("Боря: железо — ты вернул, спасибо");
         }

         this.кончил = true;
      } else {
         PlayerEntity кто = ж.должник(мир);
         if (кто != null && кто.isAlive()) {
            if (this.просилВернуть) {
               Gaze.глазами(who, кто.getEyePos());
               if (сейчас > this.ждётДо) {
                  ServerPlayerEntity var10003;
                  if (кто instanceof ServerPlayerEntity) {
                     ServerPlayerEntity игрок = (ServerPlayerEntity)кто;
                     var10003 = игрок;
                  } else {
                     var10003 = null;
                  }

                  ж.наказать(who, мир, var10003);
                  this.кончил = true;
               }

            } else {
               boolean рядом = (double)кто.distanceTo(who) <= (double)6.0F && who.canSee(кто);
               if (!рядом && !this.подойти(who, мир, кто.getBlockPos(), (double)3.5F)) {
                  if (сейчас - this.шагС > 1200L || (double)кто.distanceTo(who) > (double)32.0F) {
                     this.кончил = true;
                  }

               } else {
                  who.stop();
                  this.trip = -1;
                  this.ты = кто;
                  this.просилВернуть = true;
                  this.ждётДо = сейчас + 200L;
                  who.ответить(ж.фразаВерни(), кто);
                  McFriend.LOGGER.info("Боря: железо — прошу вернуть: {} {}, жду {} с", new Object[]{ж.долг(), ж.долгЧто(), 10});
               }
            }
         } else {
            this.кончил = true;
         }
      }
   }

   private void подобрать(BoryaEntity who, ServerWorld мир, long сейчас) {
      ЗапасЖелеза ж = who.запасЖелеза();
      BlockPos где = ж.сломана();
      if (где == null) {
         this.кончил = true;
      } else if (this.подойти(who, мир, ДеревянныеВещи.гдеВстать(мир, who, где), 1.6)) {
         who.stop();
         this.trip = -1;
         if (!this.сказалСломал) {
            this.сказалСломал = true;
            PlayerEntity кто = ж.сломалКто(мир);
            if (кто != null && кто.isAlive() && (double)кто.distanceTo(who) <= (double)16.0F && who.canSee(кто)) {
               who.ответить(Lines.ПЕЧКА_СЛОМАЛ, кто);
               return;
            }
         }

         Gaze.глазами(who, Vec3d.ofCenter(где));
         who.swingHand(Hand.field_5808);
         ж.подобратьСЗемли(who, мир);
         this.кончил = true;
      } else {
         if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
            McFriend.LOGGER.info("Боря: железо — до сломанной печки {} не дошёл", где.toShortString());
            ж.сломануЗабыть();
            this.кончил = true;
         }

      }
   }

   private void уличнаяПечка(BoryaEntity who, ServerWorld мир, long сейчас) {
      ЗапасЖелеза ж = who.запасЖелеза();
      if (this.печка != null && Печка.тут(мир, this.печка) != null) {
         if (this.подойти(who, мир, this.печка, (double)2.5F)) {
            who.stop();
            this.trip = -1;
            Gaze.глазами(who, Vec3d.ofCenter(this.печка));
            if (Печка.забрать(who, мир, this.печка)) {
               McFriend.LOGGER.info("Боря: железо — забрал свою печку с улицы {}", this.печка.toShortString());
            }

            ж.печка((BlockPos)null, false);
            this.кончил = true;
         } else {
            if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
               this.кончил = true;
            }

         }
      } else {
         ж.печка((BlockPos)null, false);
         this.кончил = true;
      }
   }

   private void взятьЖелезо(BoryaEntity who, Inventory ящик) {
      int взял = 0;

      for(int круг = 0; круг < 2 && взял < this.железаНадо; ++круг) {
         for(int i = 0; i < ящик.size() && взял < this.железаНадо; ++i) {
            ItemStack s = ящик.getStack(i);
            if (круг == 0) {
               if (!ЖелезныеВещи.слиток(s)) {
                  continue;
               }
            } else if (!ЖелезныеВещи.сырьё(s)) {
               continue;
            }

            int n = Math.min(s.getCount(), this.железаНадо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (!остаток.isEmpty()) {
               s.increment(остаток.getCount());
               круг = 2;
               break;
            }
         }
      }

      int угля = this.взятьУголь(who, ящик, ЖелезныеВещи.угляНа(ЖелезныеВещи.сырьяУНего(who)) - ЖелезныеВещи.угляУНего(who));
      who.запасЖелеза().пересчитать();
      McFriend.LOGGER.info("Боря: железо — взял из сундука железа {} (нужно было {}), угля {}; у меня слитков {}, сырья {}", new Object[]{взял, this.железаНадо, угля, ЖелезныеВещи.слитковУНего(who), ЖелезныеВещи.сырьяУНего(who)});
   }

   private int взятьУголь(BoryaEntity who, Inventory ящик, int надо) {
      int взял = 0;

      for(int i = 0; i < ящик.size() && взял < надо; ++i) {
         ItemStack s = ящик.getStack(i);
         if (ЖелезныеВещи.уголь(s)) {
            int n = Math.min(s.getCount(), надо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (!остаток.isEmpty()) {
               s.increment(остаток.getCount());
               break;
            }
         }
      }

      return взял;
   }

   private void взятьТопливо(BoryaEntity who, Inventory ящик) {
      int угля = this.взятьУголь(who, ящик, ЖелезныеВещи.угляНа(this.железаНадо) - ЖелезныеВещи.угляУНего(who));
      int дерева = 0;
      if (ЖелезныеВещи.угляУНего(who) <= 0) {
         int досок = ЖелезныеВещи.досокНаПлавку(this.железаНадо);

         for(int i = 0; i < ящик.size() && ДеревянныеВещи.вМешке(who).вДосках() < досок; ++i) {
            for(ItemStack s = ящик.getStack(i); !s.isEmpty() && (ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s)) && ДеревянныеВещи.вМешке(who).вДосках() < досок; ++дерева) {
               ItemStack остаток = who.stow(s.split(1));
               if (!остаток.isEmpty()) {
                  s.increment(остаток.getCount());
                  i = ящик.size();
                  break;
               }
            }
         }
      }

      McFriend.LOGGER.info("Боря: железо — взял из сундука топливо: угля {}, дерева {} (на {} руды)", new Object[]{угля, дерева, this.железаНадо});
   }

   private void делает(BoryaEntity who, ServerWorld мир) {
      if (this.мастерская == null) {
         this.кончил = true;
      } else if (this.мастерская.тик(who, мир, this)) {
         McFriend.LOGGER.info("Боря: добыча — за верстаком {}: сделал {}{}", new Object[]{this.мастерская.шаг(), this.мастерская.сделал, this.мастерская.почему.isEmpty() ? "" : ", " + this.мастерская.почему});
         if (this.временный && this.верстак != null) {
            ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
            this.временный = false;
         }

         this.мастерская = null;
         this.кончил = true;
      }
   }

   private void поход(BoryaEntity who, ServerWorld мир) {
      HomeMemory.Дом дом = who.дом().дом();
      List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
      ДеревянныеВещи.Дерево есть = ДеревянныеВещи.своё(who, мир, 0);
      int брёвен = Math.max(1, ДеревянныеВещи.брёвенСебе(who, мир, нужны, 0));
      BlockPos откуда = дом == null ? who.getBlockPos() : BlockPos.ofFloored(дом.x(), (double)дом.низ(), дом.z());
      Request р = new Request(who.getUuid(), откуда);
      р.себе = true;
      р.сколько = брёвен;
      р.переменБыло = who.запасДерева().перемен();
      who.дрова(р);
      р.идуОткуда = who.getPos();
      McFriend.LOGGER.info("Боря: добыча — иду за деревом себе: {} брёвен (нужно {}, есть досок {})", new Object[]{брёвен, нужны, есть.вДосках()});
      this.кончил = true;
   }

   private void просит(BoryaEntity who, ServerWorld мир, long сейчас) {
      PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
      if (ты == null) {
         this.кончил = true;
      } else if (!this.подойти(who, мир, ты.getBlockPos(), (double)3.5F)) {
         if (сейчас - this.шагС > 1200L) {
            this.кончил = true;
         }

      } else {
         who.stop();
         this.trip = -1;
         who.ответить(Lines.ИНСТР_ДЕРЕВА_НЕТ, ты);
         who.запасДерева().попросилДерево();
         McFriend.LOGGER.info("Боря: добыча — деревьев нет, попросил у тебя дерево");
         this.кончил = true;
      }
   }

   private void проситКамень(BoryaEntity who, ServerWorld мир, long сейчас) {
      PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
      if (ты != null && who.canSee(ты)) {
         if (!this.подойти(who, мир, ты.getBlockPos(), (double)3.5F)) {
            if (сейчас - this.шагС > 1200L) {
               this.кончил = true;
            }

         } else {
            who.stop();
            this.trip = -1;
            who.ответить(Lines.КАМЕНЬ_ДАЙ, ты);
            who.запасДерева().попросилКамень();
            McFriend.LOGGER.info("Боря: добыча — {}: попросил у тебя булыжник", Кирка.ступеньКирки() < 1 ? "навыка кирки нет" : "камня рядом нет");
            this.кончил = true;
         }
      } else {
         this.кончил = true;
      }
   }

   private void уличный(BoryaEntity who, ServerWorld мир, long сейчас) {
      if (this.верстак != null && мир.getBlockState(this.верстак).isOf(Blocks.field_9980)) {
         if (this.подойти(who, мир, this.верстак, (double)2.5F)) {
            who.stop();
            this.trip = -1;
            Gaze.глазами(who, Vec3d.ofCenter(this.верстак));
            ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
            who.запасДерева().уличныйВерстак((BlockPos)null);
            McFriend.LOGGER.info("Боря: добыча — забрал свой верстак с улицы {}", this.верстак.toShortString());
            this.кончил = true;
         } else {
            if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
               this.кончил = true;
            }

         }
      } else {
         who.запасДерева().уличныйВерстак((BlockPos)null);
         this.кончил = true;
      }
   }

   private boolean подойти(BoryaEntity who, ServerWorld мир, BlockPos куда, double близко) {
      double dx = who.getX() - ((double)куда.getX() + (double)0.5F);
      double dz = who.getZ() - ((double)куда.getZ() + (double)0.5F);
      if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - (double)куда.getY()) < (double)2.5F) {
         return true;
      } else {
         long сейчас = мир.getTime();
         boolean идёт = this.trip >= 0 && who.trip() == this.trip;
         boolean ушла = this.послан == null || this.послан.getSquaredDistance(куда) > (double)9.0F;
         if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            who.вплавь(true);
            if (who.sendTo(куда)) {
               this.trip = who.trip();
               this.послан = куда;
            } else {
               ++this.неВышло;
            }

            this.идтиНеРаньше = сейчас + 20L;
         }

         return false;
      }
   }

   static enum Шаг {
      ГОТОВОЕ,
      ДЕРЕВО,
      ВЕРСТАК,
      ДЕЛАЕТ,
      ЛИШНЕЕ,
      ПОХОД,
      ПРОСИТ,
      УЛИЧНЫЙ,
      КАМЕНЬ,
      КАМЕНЬ_ДАЙ,
      НАБОР,
      КОПАТЬ_КАМЕНЬ,
      ЖЕЛЕЗО,
      ТОПЛИВО,
      ЖЕЛЕЗО_ДАЙ,
      ПЕЧКА,
      ПЛАВИТ,
      ВЕРНИ,
      ПОДОБРАТЬ,
      УЛИЧНАЯ,
      ПЕЧКА_КАМЕНЬ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ГОТОВОЕ, ДЕРЕВО, ВЕРСТАК, ДЕЛАЕТ, ЛИШНЕЕ, ПОХОД, ПРОСИТ, УЛИЧНЫЙ, КАМЕНЬ, КАМЕНЬ_ДАЙ, НАБОР, КОПАТЬ_КАМЕНЬ, ЖЕЛЕЗО, ТОПЛИВО, ЖЕЛЕЗО_ДАЙ, ПЕЧКА, ПЛАВИТ, ВЕРНИ, ПОДОБРАТЬ, УЛИЧНАЯ, ПЕЧКА_КАМЕНЬ};
      }
   }

   private static enum Ставит {
      СДЕЛАТЬ,
      РЕШИТЬ,
      К_ТЕБЕ,
      ЖДЁТ_ОТВЕТ,
      ЖДЁТ_ПОКАЗ,
      ИДТИ,
      ПОСТАВИТЬ;

      // $FF: synthetic method
      private static Ставит[] $values() {
         return new Ставит[]{СДЕЛАТЬ, РЕШИТЬ, К_ТЕБЕ, ЖДЁТ_ОТВЕТ, ЖДЁТ_ПОКАЗ, ИДТИ, ПОСТАВИТЬ};
      }
   }
}
