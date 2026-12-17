package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.BackgroundStore39;
import com.cobbleserverutils.banner.Backgrounds39;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** Brings a picture from this computer into the banner editor, made small enough for the server on the way. */
final class PictureImport {
    /** Choosing or preparing a picture. */
    static boolean busy;
    static String problem = "";

    private PictureImport() {}

    private static void work(Runnable job) {
        Thread thread = new Thread(job, "CobbleGacha-picture");
        thread.setDaemon(true);
        thread.start();
    }

    /** Opens the system's own window for choosing a file. */
    static void choose() {
        if (busy) return;
        busy = true;
        problem = "";
        work(() -> {
            String chosen = null;
            boolean failed = false;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                var kinds = stack.mallocPointer(3);
                for (String kind : new String[] {"*.png", "*.jpg", "*.jpeg"}) kinds.put(stack.UTF8(kind));
                chosen = TinyFileDialogs.tinyfd_openFileDialog("Choose a picture for this banner", "", kinds.flip(), "Pictures (PNG or JPEG)", false);
            } catch (Throwable unavailable) {
                failed = true;
                System.err.println("[CobbleGacha] The file window is unavailable: " + unavailable);
            }
            if (chosen != null) prepare(Path.of(chosen));
            else done(failed ? "The file window could not open. Drop a picture onto this window instead." : "");
        });
    }

    static void take(Path file) {
        if (busy) return;
        busy = true;
        problem = "";
        work(() -> prepare(file));
    }

    private static void done(String message) {
        Minecraft.getInstance().execute(() -> {
            busy = false;
            problem = message;
        });
    }

    private static void prepare(Path file) {
        try {
            if (!Files.isRegularFile(file)) throw new IOException("That is not a picture file.");
            byte[] png = fit(read(file));
            String name = file.getFileName().toString().replaceFirst("\\.[A-Za-z0-9]+$", "").replaceAll("[^\\p{L}\\p{N} ._-]", "_").trim();
            Path folder = Files.createTempDirectory("cobblegacha"), copy = folder.resolve((name.isBlank() ? "Picture" : name.length() > 48 ? name.substring(0, 48) : name) + ".png");
            folder.toFile().deleteOnExit();
            copy.toFile().deleteOnExit();
            Files.write(copy, png);
            Minecraft.getInstance().execute(() -> {
                busy = false;
                BackgroundClient39.importPath(copy.toString());
            });
        } catch (Exception | OutOfMemoryError failure) {
            done(failure instanceof IOException && failure.getMessage() != null ? failure.getMessage() : "This picture could not be read.");
        }
    }

    private static BufferedImage read(Path file) throws IOException {
        try (var input = ImageIO.createImageInputStream(file.toFile())) {
            var readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) throw new IOException("Choose a PNG or JPEG picture.");
            var reader = readers.next();
            try {
                if (!reader.getFormatName().toLowerCase(Locale.ROOT).matches("png|jpe?g")) throw new IOException("Choose a PNG or JPEG picture.");
                reader.setInput(input, true, true);
                // Very large photos are read at a lower resolution straight away.
                int step = Math.max(1, Math.max(reader.getWidth(0), reader.getHeight(0)) / 4096);
                var how = reader.getDefaultReadParam();
                how.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, how);
            } finally {
                reader.dispose();
            }
        }
    }

    /** The picture as a PNG the server accepts: at most 2048 pixels wide or high and 2 MiB. */
    static byte[] fit(BufferedImage source) throws IOException {
        double scale = Math.min(1, 2048.0 / Math.max(source.getWidth(), source.getHeight()));
        for (int tries = 0; tries < 12; tries++) {
            var sized = scaled(source, Math.max(1, (int) Math.round(source.getWidth() * scale)), Math.max(1, (int) Math.round(source.getHeight() * scale)));
            var out = new ByteArrayOutputStream();
            ImageIO.write(sized, "png", out);
            if (out.size() <= Backgrounds39.MAX_BYTES) return BackgroundStore39.normalize(out.toByteArray()).png();
            scale *= Math.clamp(Math.sqrt(Backgrounds39.MAX_BYTES / (double) out.size()) * .98, .5, .95);
        }
        throw new IOException("This picture is too detailed. Make it smaller first.");
    }

    private static BufferedImage scaled(BufferedImage source, int width, int height) {
        var image = source;
        // Halving first keeps fine detail from turning into noise.
        while (image.getWidth() / 2 >= width && image.getHeight() / 2 >= height) image = draw(image, image.getWidth() / 2, image.getHeight() / 2);
        return draw(image, width, height);
    }

    private static BufferedImage draw(BufferedImage source, int width, int height) {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return image;
    }
}
