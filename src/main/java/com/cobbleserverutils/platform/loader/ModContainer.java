package com.cobbleserverutils.platform.loader;
import java.nio.file.*;import java.util.*;import net.neoforged.neoforgespi.language.IModInfo;
public final class ModContainer {private final IModInfo info;public ModContainer(IModInfo info){this.info=info;}
 public Metadata getMetadata(){return new Metadata(info);}public Path getRootPath(){return info.getOwningFile().getFile().findResource("");}
 public List<Path> getRootPaths(){return List.of(getRootPath());}public Optional<Path> findPath(String path){Path p=info.getOwningFile().getFile().findResource(path);return Files.exists(p)?Optional.of(p):Optional.empty();}
 public record Metadata(IModInfo info){public String getId(){return info.getModId();}public String getName(){return info.getDisplayName();}public Version getVersion(){return new Version(info.getVersion().toString());}}
 public record Version(String getFriendlyString){}
}