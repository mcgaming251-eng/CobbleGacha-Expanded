package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigPathHooks {
   private static final String FOLDER = "cobblegacha";
   private static volatile boolean loggedMigration;

   private ConfigPathHooks() {
   }

   public static Path relocate(Path var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Path var1 = var0.getFileName();
            Path var2 = var0.getParent();
            if (var1 != null && var2 != null) {
               Path var3 = var2.getFileName();
               if (var3 != null && "cobblegacha".equals(var3.toString())) {
                  return var0;
               } else {
                  Path var4 = ConfigFiles56.relocate(var2.resolve("cobblegacha"));
                  Files.createDirectories(var4);
                  Path var5 = ConfigFiles56.relocate(var4.resolve(var1.toString()));
                  if (!Files.exists(var5) && Files.exists(var0)) {
                     try {
                        Files.move(var0, var5, StandardCopyOption.ATOMIC_MOVE);
                     } catch (Throwable var7) {
                        Files.move(var0, var5);
                     }

                     if (!loggedMigration) {
                        loggedMigration = true;
                        System.out.println("[CobbleGacha] Moved config files into config/cobblegacha/");
                     }
                  }

                  upgradeBannerConfig(var5);
                  return var5;
               }
            } else {
               return var0;
            }
         } catch (Throwable var8) {
            System.err.println("[CobbleGacha] Could not relocate config path " + var0 + ": " + var8);
            return var0;
         }
      }
   }

   private static void upgradeBannerConfig(Path var0) {
      if (var0 != null && var0.getFileName() != null) {
         if ("cobbleserverutils-banners.properties".equals(var0.getFileName().toString())) {
            if (Files.exists(var0)) {
               try {
                  String var1 = Files.readString(var0);
                  String var2 = var1.replace(
                     "banner.super_duper.texture=cobbleserverutils:textures/gui/banners/truth_ideals.png",
                     "banner.super_duper.texture=cobbleserverutils:textures/gui/banners/super_duper.png"
                  );
                  if (!var2.equals(var1)) {
                     Files.writeString(var0, var2);
                     System.out.println("[CobbleGacha] Updated duplicate legacy banner texture mapping.");
                  }
               } catch (Throwable var3) {
                  System.err.println("[CobbleGacha] Could not upgrade banner config " + var0 + ": " + var3);
               }
            }
         }
      }
   }

   public static void installDefaultBanners(Path var0) throws IOException {
      if (var0 != null && !Files.exists(var0)) {
         Path var1 = var0.getParent();
         if (var1 != null) {
            Files.createDirectories(var1);
         }

         String var2 = com.cobbleserverutils.mode.GachaProfiles.usesPokemon()
            ? "/defaults/cobblegacha/cobbleserverutils-banners.properties"
            : "/defaults/cobblegacha/item-banners.properties";

         try (InputStream var3 = ConfigPathHooks.class.getResourceAsStream(var2)) {
            if (var3 == null) {
               throw new IOException("Missing bundled default banner config: " + var2);
            }

            // Only the standard banner; the others come with the default sets once the server runs.
            java.util.List<String> lines = new java.util.ArrayList<>(java.util.List.of("banner.order=standard"));
            for (String line : new String(var3.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) if (line.startsWith("banner.standard.")) lines.add(line);
            Files.write(var0, lines);
         }

         System.out.println("[CobbleGacha] Installed bundled default banner configuration at " + var0);
      }
   }
}
