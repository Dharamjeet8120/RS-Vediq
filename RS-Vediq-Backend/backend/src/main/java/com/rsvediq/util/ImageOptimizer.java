package com.rsvediq.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Makes uploaded photos web-friendly: very large photos are scaled down to
 * 1800 px and JPEGs are re-compressed. If anything goes wrong (or the result
 * would not be smaller) the original file is kept unchanged.
 */
public final class ImageOptimizer {

    private static final Logger log = LoggerFactory.getLogger(ImageOptimizer.class);
    private static final int MAX_SIDE = 1800;
    private static final long SMALL_ENOUGH = 350 * 1024;
    private static final float JPEG_QUALITY = 0.85f;

    private ImageOptimizer() {
    }

    /** @param type detected content type (image/jpeg or image/png are optimised; others pass through) */
    public static byte[] optimise(byte[] original, String type) {
        if (!"image/jpeg".equals(type) && !"image/png".equals(type)) {
            return original;
        }
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(original));
            if (img == null) {
                return original;
            }
            int w = img.getWidth();
            int h = img.getHeight();
            boolean tooBig = Math.max(w, h) > MAX_SIDE;
            if (!tooBig && original.length <= SMALL_ENOUGH) {
                return original;
            }
            if (tooBig) {
                double f = (double) MAX_SIDE / Math.max(w, h);
                img = scale(img, (int) Math.round(w * f), (int) Math.round(h * f));
            }
            byte[] out = "image/png".equals(type) ? writePng(img) : writeJpeg(img);
            return out != null && out.length < original.length ? out : original;
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            log.debug("Image kept as uploaded: {}", e.getMessage());
            return original;
        }
    }

    private static BufferedImage scale(BufferedImage src, int w, int h) {
        int t = src.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage dst = new BufferedImage(w, h, t);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }

    private static byte[] writePng(BufferedImage img) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        return ImageIO.write(img, "png", bos) ? bos.toByteArray() : null;
    }

    private static byte[] writeJpeg(BufferedImage img) throws IOException {
        if (img.getColorModel().hasAlpha() || img.getType() != BufferedImage.TYPE_INT_RGB) {
            BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            g.drawImage(img, 0, 0, null);
            g.dispose();
            img = rgb;
        }
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            return null;
        }
        ImageWriter writer = writers.next();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(bos)) {
            writer.setOutput(ios);
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(JPEG_QUALITY);
            p.setProgressiveMode(ImageWriteParam.MODE_DEFAULT);
            writer.write(null, new IIOImage(img, null, null), p);
        } finally {
            writer.dispose();
        }
        return bos.toByteArray();
    }
}
