package com.cobbleserverutils.platform.loader;
import java.nio.file.*;import java.util.*;import net.neoforged.fml.ModList;import net.neoforged.fml.loading.FMLPaths;
public final class PlatformLoader {private static final PlatformLoader INSTANCE=new PlatformLoader();public static PlatformLoader getInstance(){return INSTANCE;}
 public Path getConfigDir(){return com.cobbleserverutils.ConfigFiles56.prepare(FMLPaths.CONFIGDIR.get());}public Path getGameDir(){return FMLPaths.GAMEDIR.get();}
 public boolean isModLoaded(String id){return ModList.get().isLoaded(id);}public Collection<ModContainer> getAllMods(){return ModList.get().getMods().stream().map(ModContainer::new).toList();}
 public Optional<ModContainer> getModContainer(String id){return ModList.get().getMods().stream().filter(m->m.getModId().equals(id)).findFirst().map(ModContainer::new);}
}