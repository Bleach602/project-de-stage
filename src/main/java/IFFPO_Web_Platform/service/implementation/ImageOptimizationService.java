package IFFPO_Web_Platform.service.implementation;

import org.springframework.stereotype.Service;
import javax.imageio.*;
import javax.imageio.stream.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.Iterator;
import java.util.concurrent.Semaphore;

@Service
public class ImageOptimizationService {
    private static final int MAX_DIMENSION = 1920;
    private static final long MAX_PIXELS = 20_000_000L;
    private static final Semaphore SLOTS = new Semaphore(2, true);

    public OptimizedImage optimize(Path source) throws IOException {
        boolean acquired = false;
        Path output = null;
        try {
            SLOTS.acquire();
            acquired = true;
            try (ImageInputStream input = ImageIO.createImageInputStream(source.toFile())) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw new IOException("Format image non pris en charge.");
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    int width = reader.getWidth(0), height = reader.getHeight(0);
                    if (width <= 0 || height <= 0 || (long) width * height > MAX_PIXELS)
                        throw new IllegalArgumentException("Dimensions image trop importantes.");
                    BufferedImage original = reader.read(0);
                    boolean alpha = original.getColorModel().hasAlpha();
                    double scale = Math.min(1d, (double) MAX_DIMENSION / Math.max(width, height));
                    int w = Math.max(1, (int) Math.round(width * scale));
                    int h = Math.max(1, (int) Math.round(height * scale));
                    BufferedImage resized = new BufferedImage(w, h, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = resized.createGraphics();
                    try {
                        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        if (!alpha) { g.setColor(Color.WHITE); g.fillRect(0, 0, w, h); }
                        g.drawImage(original, 0, 0, w, h, null);
                    } finally { g.dispose(); original.flush(); }
                    output = Files.createTempFile("iffpo-optimized-", alpha ? ".png" : ".jpg");
                    if (alpha) {
                        if (!ImageIO.write(resized, "png", output.toFile())) throw new IOException("Encodeur PNG indisponible.");
                    } else {
                        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
                        if (!writers.hasNext()) throw new IOException("Encodeur JPEG indisponible.");
                        ImageWriter writer = writers.next();
                        try (ImageOutputStream out = ImageIO.createImageOutputStream(output.toFile())) {
                            writer.setOutput(out);
                            ImageWriteParam param = writer.getDefaultWriteParam();
                            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                            param.setCompressionQuality(0.84f);
                            writer.write(null, new IIOImage(resized, null, null), param);
                        } finally { writer.dispose(); }
                    }
                    resized.flush();
                    return new OptimizedImage(output, alpha ? "image/png" : "image/jpeg", alpha ? ".png" : ".jpg");
                } finally { reader.dispose(); }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Optimisation interrompue.", e);
        } catch (IOException | RuntimeException e) {
            if (output != null) Files.deleteIfExists(output);
            throw e;
        } finally { if (acquired) SLOTS.release(); }
    }

    public record OptimizedImage(Path path, String contentType, String extension) implements AutoCloseable {
        @Override public void close() throws IOException { Files.deleteIfExists(path); }
    }
}