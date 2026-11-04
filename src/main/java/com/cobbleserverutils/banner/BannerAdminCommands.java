package com.cobbleserverutils.banner;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
public final class BannerAdminCommands {
   private static final long HOUR = 3600000L;
   private static final long DAY = 86400000L;
   private static volatile CommandDispatcher<net.minecraft.commands.CommandSourceStack> liveDispatcher;

   private BannerAdminCommands() {
   }

   public static void register(CommandDispatcher<net.minecraft.commands.CommandSourceStack> var0) {
      liveDispatcher = var0;
      BannerTestRuntime.reload();
      var0.register(buildRoot(true));
      System.out.println("[CobbleBanner] Registered multi-active /gachabanner commands for " + BannerTestRuntime.configuredIds());
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildRoot(boolean var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)literal("gachabanner").requires(BannerAdminCommands::hasAdmin);
      if (var0) {
         var1.then(literal("status").executes(var0x -> {
            reply(var0x.getSource(), "[GachaBanner] " + BannerTestRuntime.statusText());
            return 1;
         }));
         var1.then(literal("list").executes(var0x -> {
            reply(var0x.getSource(), "[GachaBanner] Configured: " + BannerTestRuntime.configuredIds());
            return 1;
         }));
         var1.then(literal("standard").executes(var0x -> {
            BannerTestRuntime.stopAllLimited();
            reply(var0x.getSource(), "[GachaBanner] All limited banners stopped; Standard remains active.");
            return 1;
         }));
         var1.then(
            literal("next")
               .executes(
                  var0x -> {
                     boolean var1x = BannerTestRuntime.activateNext();
                     reply(
                        var0x.getSource(),
                        var1x
                           ? "[GachaBanner] Started next inactive limited banner. " + BannerTestRuntime.statusText()
                           : "[GachaBanner] Could not start another banner (all configured are active or 3/3 slots are full)."
                     );
                     return var1x ? 1 : 0;
                  }
               )
         );
         var1.then(
            literal("reload")
               .executes(
                  var0x -> {
                     BannerTestRuntime.reload();
                     refreshDynamicCommands();
                     resendCommands(var0x.getSource());
                     reply(
                        var0x.getSource(),
                        "[GachaBanner] Config + command tree reloaded. " + BannerTestRuntime.statusText() + " Configured: " + BannerTestRuntime.configuredIds()
                     );
                     return 1;
                  }
               )
         );
      }

      var1.then(buildStartNode());
      var1.then(buildStopNode());
      var1.then(buildExtendNode());
      var1.then(buildStatusNode());
      var1.then(buildScheduleNode());
      var1.then(buildUnscheduleNode());
      BannerEditorCommand.addTo(var1);
      return var1;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildStartNode() {
      LiteralArgumentBuilder var0 = literal("start");

      for (BannerTestRuntime.BannerDef var2 : BannerTestRuntime.allBanners()) {
         if (!var2.permanent) {
            LiteralArgumentBuilder var3 = (LiteralArgumentBuilder)literal(var2.id)
               .executes(
                  var1 -> {
                     boolean var2x = BannerTestRuntime.startBannerDefault(var2.id);
                     reply(
                        var1.getSource(),
                        var2x
                           ? "[GachaBanner] Started "
                              + var2.name
                              + " for "
                              + BannerTestRuntime.formatDuration(var2.defaultDurationMs)
                              + ". "
                              + BannerTestRuntime.statusText()
                           : "[GachaBanner] Could not start " + var2.id + ". Max 3 limited banners may be active."
                     );
                     return var2x ? 1 : 0;
                  }
               );
            var3.then(startDuration(var2, "1h", 3600000L));
            var3.then(startDuration(var2, "6h", 21600000L));
            var3.then(startDuration(var2, "12h", 43200000L));
            var3.then(startDuration(var2, "1d", 86400000L));
            var3.then(startDuration(var2, "3d", 259200000L));
            var3.then(startDuration(var2, "7d", 604800000L));
            var0.then(var3);
         }
      }

      return var0;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildStopNode() {
      LiteralArgumentBuilder var0 = literal("stop");
      var0.then(literal("all").executes(var0x -> {
         BannerTestRuntime.stopAllLimited();
         reply(var0x.getSource(), "[GachaBanner] All limited banners stopped. Standard remains active.");
         return 1;
      }));

      for (BannerTestRuntime.BannerDef var2 : BannerTestRuntime.allBanners()) {
         if (!var2.permanent) {
            var0.then(
               literal(var2.id)
                  .executes(
                     var1 -> {
                        boolean var2x = BannerTestRuntime.stopBanner(var2.id);
                        reply(
                           var1.getSource(),
                           var2x
                              ? "[GachaBanner] Stopped " + var2.name + ". " + BannerTestRuntime.statusText()
                              : "[GachaBanner] " + var2.name + " was not active."
                        );
                        return var2x ? 1 : 0;
                     }
                  )
            );
         }
      }

      return var0;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildExtendNode() {
      LiteralArgumentBuilder var0 = literal("extend");
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)var0.then(
                        soleDuration("1h", 3600000L)
                     ))
                     .then(soleDuration("6h", 21600000L)))
                  .then(soleDuration("12h", 43200000L)))
               .then(soleDuration("1d", 86400000L)))
            .then(soleDuration("3d", 259200000L)))
         .then(soleDuration("7d", 604800000L));

      for (BannerTestRuntime.BannerDef var2 : BannerTestRuntime.allBanners()) {
         if (!var2.permanent) {
            LiteralArgumentBuilder var3 = literal(var2.id);
            var3.then(extendDuration(var2, "1h", 3600000L));
            var3.then(extendDuration(var2, "6h", 21600000L));
            var3.then(extendDuration(var2, "12h", 43200000L));
            var3.then(extendDuration(var2, "1d", 86400000L));
            var3.then(extendDuration(var2, "3d", 259200000L));
            var3.then(extendDuration(var2, "7d", 604800000L));
            var0.then(var3);
         }
      }

      return var0;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildScheduleNode() {
      LiteralArgumentBuilder var0 = literal("schedule");

      for (BannerTestRuntime.BannerDef var2 : BannerTestRuntime.allBanners()) {
         if (!var2.permanent) {
            LiteralArgumentBuilder var3 = literal(var2.id);
            var3.then(scheduleDelay(var2, "10m", 600000L));
            var3.then(scheduleDelay(var2, "1h", 3600000L));
            var3.then(scheduleDelay(var2, "6h", 21600000L));
            var3.then(scheduleDelay(var2, "12h", 43200000L));
            var3.then(scheduleDelay(var2, "1d", 86400000L));
            var3.then(scheduleDelay(var2, "3d", 259200000L));
            var3.then(scheduleDelay(var2, "7d", 604800000L));
            var0.then(var3);
         }
      }

      return var0;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildUnscheduleNode() {
      LiteralArgumentBuilder var0 = literal("unschedule");

      for (BannerTestRuntime.BannerDef var2 : BannerTestRuntime.allBanners()) {
         if (!var2.permanent) {
            var0.then(literal(var2.id).executes(var1 -> {
               boolean var2x = BannerTestRuntime.unscheduleBanner(var2.id);
               reply(var1.getSource(), var2x ? "[GachaBanner] Removed upcoming schedule for " + var2.name : "[GachaBanner] " + var2.name + " had no schedule.");
               return var2x ? 1 : 0;
            }));
         }
      }

      return var0;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> scheduleDelay(BannerTestRuntime.BannerDef var0, String var1, long var2) {
      LiteralArgumentBuilder var4 = (LiteralArgumentBuilder)literal(var1)
         .executes(
            var4x -> {
               boolean var5 = BannerTestRuntime.scheduleBanner(var0.id, var2, var0.defaultDurationMs);
               reply(
                  var4x.getSource(),
                  var5
                     ? "[GachaBanner] Scheduled " + var0.name + " in " + var1 + " for " + BannerTestRuntime.formatDuration(var0.defaultDurationMs) + "."
                     : "[GachaBanner] Could not schedule " + var0.name
               );
               return var5 ? 1 : 0;
            }
         );
      var4.then(scheduleDuration(var0, var1, var2, "1h", 3600000L));
      var4.then(scheduleDuration(var0, var1, var2, "6h", 21600000L));
      var4.then(scheduleDuration(var0, var1, var2, "12h", 43200000L));
      var4.then(scheduleDuration(var0, var1, var2, "1d", 86400000L));
      var4.then(scheduleDuration(var0, var1, var2, "3d", 259200000L));
      var4.then(scheduleDuration(var0, var1, var2, "7d", 604800000L));
      return var4;
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> scheduleDuration(BannerTestRuntime.BannerDef var0, String var1, long var2, String var4, long var5) {
      return (LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack>)literal(var4)
         .executes(
            var7 -> {
               boolean var8 = BannerTestRuntime.scheduleBanner(var0.id, var2, var5);
               reply(
                  var7.getSource(),
                  var8 ? "[GachaBanner] Scheduled " + var0.name + " in " + var1 + " for " + var4 + "." : "[GachaBanner] Could not schedule " + var0.name
               );
               return var8 ? 1 : 0;
            }
         );
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> buildStatusNode() {
      LiteralArgumentBuilder var0 = literal("status");

      for (BannerTestRuntime.BannerDef var2 : BannerTestRuntime.allBanners()) {
         var0.then(literal(var2.id).executes(var1 -> {
            reply(var1.getSource(), "[GachaBanner] " + BannerTestRuntime.statusText(var2.id));
            return 1;
         }));
      }

      return var0;
   }

   private static void refreshDynamicCommands() {
      CommandDispatcher var0 = liveDispatcher;
      if (var0 != null) {
         var0.register(buildRoot(false));
         System.out.println("[CobbleBanner] Refreshed dynamic banner literals for " + BannerTestRuntime.configuredIds());
      }
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> startDuration(BannerTestRuntime.BannerDef var0, String var1, long var2) {
      return (LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack>)literal(var1)
         .executes(
            var4 -> {
               boolean var5 = BannerTestRuntime.startBanner(var0.id, var2);
               reply(
                  var4.getSource(),
                  var5
                     ? "[GachaBanner] Started " + var0.name + " for " + var1 + ". " + BannerTestRuntime.statusText()
                     : "[GachaBanner] Could not start " + var0.name + ". Max 3 limited banners may be active."
               );
               return var5 ? 1 : 0;
            }
         );
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> extendDuration(BannerTestRuntime.BannerDef var0, String var1, long var2) {
      return (LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack>)literal(var1)
         .executes(
            var4 -> {
               boolean var5 = BannerTestRuntime.extendBanner(var0.id, var2);
               reply(
                  var4.getSource(),
                  var5
                     ? "[GachaBanner] Extended " + var0.name + " by " + var1 + ". " + BannerTestRuntime.statusText(var0.id)
                     : "[GachaBanner] " + var0.name + " is not active."
               );
               return var5 ? 1 : 0;
            }
         );
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> soleDuration(String var0, long var1) {
      return (LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack>)literal(var0)
         .executes(
            var3 -> {
               boolean var4 = BannerTestRuntime.extendSoleActive(var1);
               reply(
                  var3.getSource(),
                  var4
                     ? "[GachaBanner] Extended the active limited banner by " + var0 + ". " + BannerTestRuntime.statusText()
                     : "[GachaBanner] Shorthand only works when exactly one limited banner is active. Use /gachabanner extend <banner> " + var0
               );
               return var4 ? 1 : 0;
            }
         );
   }

   private static LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> literal(String var0) {
      return net.minecraft.commands.Commands.literal(var0);
   }

   private static void resendCommands(Object var0) {
      try {
         Object var1 = null;

         for (Method var5 : var0.getClass().getMethods()) {
            if (var5.getParameterCount() == 0) {
               String var6 = var5.getReturnType().getName();
               String var7 = var5.getName().toLowerCase();
               if (var6.contains("MinecraftServer") || var6.endsWith("class_3176") || var7.equals("getserver") || var7.equals("getLevel")) {
                  try {
                     var1 = var5.invoke(var0);
                     if (var1 != null) {
                        break;
                     }
                  } catch (Throwable var14) {
                  }
               }
            }
         }

         if (var1 == null) {
            return;
         }

         Object var18 = null;
         Object var19 = null;

         for (Method var28 : var1.getClass().getMethods()) {
            if (var28.getParameterCount() == 0) {
               String var8 = var28.getReturnType().getName();
               String var9 = var28.getName().toLowerCase();

               try {
                  if (var18 == null && (var8.contains(".commands.Commands") || var8.endsWith("class_2170") || var9.equals("getcommands"))) {
                     var18 = var28.invoke(var1);
                  }

                  if (var19 == null && (var8.contains("PlayerList") || var8.endsWith("class_3324") || var9.equals("getplayerlist"))) {
                     var19 = var28.invoke(var1);
                  }
               } catch (Throwable var15) {
               }
            }
         }

         if (var18 == null || var19 == null) {
            return;
         }

         List var21 = null;

         for (Method var32 : var19.getClass().getMethods()) {
            if (var32.getParameterCount() == 0 && List.class.isAssignableFrom(var32.getReturnType())) {
               try {
                  if (var32.invoke(var19) instanceof List var10 && !var10.isEmpty()) {
                     var21 = var10;
                     break;
                  }
               } catch (Throwable var16) {
               }
            }
         }

         if (var21 == null || var21.isEmpty()) {
            return;
         }

         Object var24 = var21.get(0);
         Method var27 = null;

         for (Method var37 : var18.getClass().getMethods()) {
            Class[] var11 = var37.getParameterTypes();
            if (var11.length == 1 && var11[0].isAssignableFrom(var24.getClass()) && var37.getReturnType() == void.class) {
               String var12 = var37.getName().toLowerCase();
               if (var12.contains("send") && var12.contains("command") || var37.getName().equals("getDispatcher")) {
                  var27 = var37;
                  break;
               }
            }
         }

         if (var27 == null) {
            return;
         }

         for (Object var34 : var21) {
            try {
               var27.invoke(var18, var34);
            } catch (Throwable var13) {
            }
         }

         System.out.println("[CobbleBanner] Re-sent command tree to " + var21.size() + " connected player(s).");
      } catch (Throwable var17) {
      }
   }

   private static boolean hasAdmin(net.minecraft.commands.CommandSourceStack var0) {
      if (var0 == null) {
         return false;
      } else {
         try {
            Method var1 = Arrays.stream(var0.getClass().getMethods())
               .filter(var0x -> var0x.getReturnType() == boolean.class)
               .filter(var0x -> var0x.getParameterCount() == 1 && var0x.getParameterTypes()[0] == int.class)
               .filter(var0x -> var0x.getName().toLowerCase().contains("permission") || var0x.getName().equals("hasPermission"))
               .findFirst()
               .orElse(null);
            if (var1 != null) {
               return Boolean.TRUE.equals(var1.invoke(var0, 2));
            }

            for (Method var5 : var0.getClass().getMethods()) {
               if (var5.getReturnType() == boolean.class && var5.getParameterCount() == 1 && var5.getParameterTypes()[0] == int.class) {
                  try {
                     if (Boolean.TRUE.equals(var5.invoke(var0, 2))) {
                        return true;
                     }
                  } catch (Throwable var7) {
                  }
               }
            }
         } catch (Throwable var8) {
         }

         String var9 = var0.toString().toLowerCase();
         return var9.contains("server") || var9.contains("console");
      }
   }

   private static void reply(Object var0, String var1) {
      System.out.println(var1);

      try {
         Object var2 = createLiteralComponent(var1);
         if (var2 == null) {
            return;
         }

         for (Method var6 : var0.getClass().getMethods()) {
            Class[] var7 = var6.getParameterTypes();
            if (var7.length == 2 && Supplier.class.isAssignableFrom(var7[0]) && var7[1] == boolean.class) {
               Supplier var8 = () -> var2;

               try {
                  var6.invoke(var0, var8, false);
                  return;
               } catch (Throwable var10) {
               }
            }
         }

         for (Method var16 : var0.getClass().getMethods()) {
            Class[] var17 = var16.getParameterTypes();
            if (var17.length == 1 && var17[0].isInstance(var2)) {
               try {
                  var16.invoke(var0, var2);
                  return;
               } catch (Throwable var11) {
               }
            }
         }
      } catch (Throwable var12) {
      }
   }

   private static Object createLiteralComponent(String var0) {
      for (String var4 : new String[]{"net.minecraft.network.chat.Component", "net.minecraft.network.chat.Component"}) {
         try {
            Class var5 = Class.forName(var4);

            for (Method var9 : var5.getMethods()) {
               if (Modifier.isStatic(var9.getModifiers())
                  && var9.getParameterCount() == 1
                  && var9.getParameterTypes()[0] == String.class
                  && var5.isAssignableFrom(var9.getReturnType())
                  && (var9.getName().equals("literal") || var9.getName().equals("literal") || var9.getName().toLowerCase().contains("literal"))) {
                  return var9.invoke(null, var0);
               }
            }
         } catch (Throwable var10) {
         }
      }

      return null;
   }
}
