package com.cobbleserverutils.banner;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;

/** World-owned, content-addressed image library and paired pack exports. */
public final class BackgroundStore39 {
    private final Path root, world;
    private final LinkedHashMap<String, Backgrounds39.Image> images = new LinkedHashMap<>();
    public record Normalized(byte[] png, int width, int height) {}
    public BackgroundStore39(Path world) throws IOException {
        this.world = world; root = world.resolve("data/cobblegacha-backgrounds");
        Files.createDirectories(root.resolve("images"));
        Path catalog = root.resolve("library.json");
        if (Files.exists(catalog)) {
            Backgrounds39.Image[] loaded = Backgrounds39.JSON.fromJson(Files.readString(catalog), Backgrounds39.Image[].class);
            if (loaded != null) for (var image : loaded) {
                if (image != null && validId(image.id()) && Files.isRegularFile(path(image.id()))) images.put(image.id(), image);
            }
        }
    }
    public static boolean validId(String id) { return id != null && id.matches("[a-f0-9]{64}"); }
    public static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }
    public static Normalized normalize(byte[] bytes) throws IOException {
        if (bytes.length == 0 || bytes.length > Backgrounds39.MAX_BYTES) throw new IOException("Images must be at most 2 MiB.");
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Choose a PNG or JPEG image.");
            ImageReader reader = readers.next();
            try {
                if (!Set.of("png","jpeg","jpg").contains(reader.getFormatName().toLowerCase(Locale.ROOT))) throw new IOException("Choose a PNG or JPEG image.");
                reader.setInput(input, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > 2048 || height > 2048 || (long)width*height > 4194304)
                    throw new IOException("Maximum image dimensions are 2048 x 2048.");
                BufferedImage source = reader.read(0);
                BufferedImage rgba = new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
                var graphics = rgba.createGraphics(); try { graphics.drawImage(source,0,0,null); } finally { graphics.dispose(); }
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                if (!ImageIO.write(rgba,"png",output)) throw new IOException("Could not encode the image.");
                byte[] png = output.toByteArray();
                if (png.length > Backgrounds39.MAX_BYTES) throw new IOException("Converted PNG exceeds 2 MiB. Resize the image first.");
                return new Normalized(png,width,height);
            } finally { reader.dispose(); }
        }
    }
    public Backgrounds39.Image add(String name, byte[] bytes) throws IOException {
        Normalized normalized = normalize(bytes); String id = digest(normalized.png());
        synchronized(this) {
        if (images.containsKey(id)) return images.get(id);
        if (images.size() >= 128 || images.values().stream().mapToLong(Backgrounds39.Image::bytes).sum()+normalized.png().length > 128L*1024*1024)
            throw new IOException("The background library is full (128 images / 128 MiB).");
        String clean = name == null ? "Custom background" : name.replaceAll("[\\p{Cntrl}]", "").trim();
        if (clean.isBlank()) clean = "Custom background"; if (clean.length() > 64) clean = clean.substring(0,64);
        var image = new Backgrounds39.Image(id,clean,normalized.width(),normalized.height(),normalized.png().length);
        atomic(path(id),normalized.png()); images.put(id,image);
        try { atomic(root.resolve("library.json"),Backgrounds39.JSON.toJson(images.values()).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
        catch (IOException e) { images.remove(id); throw e; }
        return image;
        }
    }
    public synchronized List<Backgrounds39.Image> catalog() { return List.copyOf(images.values()); }
    public byte[] bytes(String id) throws IOException {
        synchronized(this) { if (!validId(id) || !images.containsKey(id)) throw new IOException("Background is not in this server's library."); }
        byte[] bytes = Files.readAllBytes(path(id));
        if (bytes.length > Backgrounds39.MAX_BYTES || !digest(bytes).equals(id)) throw new IOException("Stored image failed its integrity check.");
        return bytes;
    }
    public synchronized boolean contains(String id) { return validId(id) && images.containsKey(id); }
    private Path path(String id) {
        if (!validId(id)) throw new IllegalArgumentException("Invalid image identifier.");
        return root.resolve("images").resolve(id+".png");
    }
    public void export() throws IOException {
        Path exports = root.resolve("exports"); Files.createDirectories(exports);
        List<Backgrounds39.Image> snapshot=catalog();String library = Backgrounds39.JSON.toJson(snapshot);
        Path resource = exports.resolve("cobblegacha-backgrounds-resourcepack.zip");
        pack(resource,34,library,true,snapshot);
        // Not in the world's datapacks folder: Minecraft keeps those files open, so Windows would refuse every later export.
        pack(world.resolve("data/cobblegacha-backgrounds/exports/cobblegacha-background-library.zip"),48,library,false,snapshot);
    }
    private void pack(Path target,int format,String library,boolean resources,List<Backgrounds39.Image> snapshot) throws IOException {
        Path temporary = Files.createTempFile(target.getParent(),"background-pack-",".tmp");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temporary))) {
                entry(zip,"pack.mcmeta",("{\"pack\":{\"pack_format\":"+format+",\"description\":\"CobbleGacha server background library\"}}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                entry(zip,(resources?"cobblegacha-library.json":"data/cobbleserverutils/banner_backgrounds/library.json"),library.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                if (resources) for (var image : snapshot) entry(zip,"assets/cobbleserverutils/textures/gui/uploaded39/"+image.id()+".png",bytes(image.id()));
            }
            move(temporary,target);
        } finally { Files.deleteIfExists(temporary); }
    }
    private static void entry(ZipOutputStream zip,String name,byte[] bytes) throws IOException { zip.putNextEntry(new ZipEntry(name));zip.write(bytes);zip.closeEntry(); }
    public static void atomic(Path target,byte[] bytes) throws IOException {
        Files.createDirectories(target.getParent()); Path temporary=Files.createTempFile(target.getParent(),"background-",".tmp");
        try { Files.write(temporary,bytes);move(temporary,target); } finally { Files.deleteIfExists(temporary); }
    }
    private static void move(Path from,Path to) throws IOException {
        try { Files.move(from,to,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException e) { Files.move(from,to,StandardCopyOption.REPLACE_EXISTING); }
    }
}
