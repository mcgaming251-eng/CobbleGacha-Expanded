package com.cobbleserverutils.economy;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.*;

/** Preserve existing banner editor and scheduler file entry points in shared mode. */
public final class NetworkFiles {
    public static Path write(Path path, Iterable<? extends CharSequence> lines, Charset charset, OpenOption... options)
            throws IOException {
        if (!NetworkSettings.managed(path)) return Files.write(path, lines, charset, options);
        var text = new StringBuilder();
        lines.forEach(line -> text.append(line).append(System.lineSeparator()));
        shared(path, text.toString().getBytes(charset));
        return path;
    }

    public static Path move(Path source, Path target, CopyOption... options) throws IOException {
        if (!NetworkSettings.managed(target)) return Files.move(source, target, options);
        shared(target, Files.readAllBytes(source));
        Files.deleteIfExists(source);
        return target;
    }

    public static OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
        if (!NetworkSettings.managed(path)) return Files.newOutputStream(path, options);
        return new ByteArrayOutputStream() {
            private boolean closed;
            public void close() throws IOException {
                if (closed) return;
                closed = true;
                shared(path, toByteArray());
            }
        };
    }

    private static void shared(Path path, byte[] bytes) throws IOException {
        try { NetworkSettings.write(path, bytes); }
        catch (IOException e) { throw e; }
        catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new IOException("Could not save network settings", e); }
    }
}
