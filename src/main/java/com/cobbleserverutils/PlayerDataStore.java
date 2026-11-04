package com.cobbleserverutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.io.CloseableKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PlayerDataStore {
   @NotNull
   public static final PlayerDataStore INSTANCE = new PlayerDataStore();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   @Nullable
   private static Path dir;
   @NotNull
   private static final ConcurrentHashMap<UUID, PlayerData> cache = new ConcurrentHashMap<>();

   private PlayerDataStore() {
   }

   public final void init(@NotNull MinecraftServer server) {
      Intrinsics.checkNotNullParameter(server, "server");
      dir = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("cobbleserverutils");
      Path var10000 = dir;
      Intrinsics.checkNotNull(dir);
      try { Files.createDirectories(var10000); } catch (java.io.IOException e) { PlayerDataStore.<RuntimeException>rethrow(e); }
      cache.clear();
   }

   @NotNull
   public final PlayerData get(@NotNull net.minecraft.server.level.ServerPlayer player) {
      Intrinsics.checkNotNullParameter(player, "player");
      Object var10000 = cache.computeIfAbsent(player.getUUID(), uuid -> this.load(uuid));
      Intrinsics.checkNotNullExpressionValue(var10000, "computeIfAbsent(...)");
      return (PlayerData)var10000;
   }

   public final void save(@NotNull net.minecraft.server.level.ServerPlayer player) {
      Intrinsics.checkNotNullParameter(player, "player");
      PlayerData var10000 = cache.get(player.getUUID());
      if (var10000 != null) {
         PlayerData data = var10000;
         if (PlayerDataStore.dir != null) {
            Path dir = PlayerDataStore.dir;

            try {
               var e = Files.newBufferedWriter(dir.resolve(player.getUUID() + ".json"));
               Throwable var5 = null;

               try {
                  BufferedWriter it = e;
                  int $i$a$_use_PlayerDataStore$save$1 = 0;
                  GSON.toJson(data, it);
                  Unit var14 = Unit.INSTANCE;
               } catch (Throwable var11) {
                  var5 = var11;
                  throw var11;
               } finally {
                  CloseableKt.closeFinally(e, var5);
               }
            } catch (Exception var13) {
               ServerUtils.INSTANCE.getLOGGER().error("Falha ao salvar dados do jogador {}", player.getGameProfile().getName(), var13);
            }
         }
      }
   }

   private final PlayerData load(UUID uuid) {
      if (dir != null) {
         Path var10000 = dir.resolve(uuid + ".json");
         if (var10000 != null) {
            Path file = var10000;
            if (!Files.exists(file)) {
               return new PlayerData();
            }

            PlayerData var3;
            try {
               var e = Files.newBufferedReader(file);
               Throwable var5 = null;

               PlayerData var14;
               try {
                  BufferedReader it = e;
                  int $i$a$_use_PlayerDataStore$load$1 = 0;
                  var14 = (PlayerData)GSON.fromJson(it, PlayerData.class);
               } catch (Throwable var11) {
                  var5 = var11;
                  throw var11;
               } finally {
                  CloseableKt.closeFinally(e, var5);
               }

               PlayerData var15 = var14;
               if (var14 == null) {
                  var15 = new PlayerData();
               }

               var3 = var15;
            } catch (Exception var13) {
               ServerUtils.INSTANCE.getLOGGER().error("Dados corrompidos de {}, comeÃ§ando do zero", uuid, var13);
               var3 = new PlayerData();
            }

            return var3;
         }
      }

      return new PlayerData();
   }

   private static final PlayerData get$lambda$0(UUID it) {
      Intrinsics.checkNotNullParameter(it, "it");
      return INSTANCE.load(it);
   }

   private static final PlayerData get$lambda$1(Function1 $tmp0, Object p0) {
      return (PlayerData)$tmp0.invoke(p0);
   }

   @SuppressWarnings("unchecked") private static <E extends Throwable> void rethrow(Throwable e) throws E { throw (E)e; }
}
