package vn.thiep_tet_cung_vanh.checkout.service.impl;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutException;
import vn.thiep_tet_cung_vanh.checkout.service.PortraitVerifier;

final class CheckoutPortrait {
    private CheckoutPortrait() {}

    static byte[] verify(byte[] bytes, PortraitVerifier verifier) {
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                String format = reader.getFormatName();
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (!(format.equalsIgnoreCase("JPEG") || format.equalsIgnoreCase("PNG"))
                        || Math.min(width, height) < 120 || Math.max(width, height) > 4096) {
                    throw invalidImage();
                }
                BufferedImage image = reader.read(0);
                if (!verifier.accepts(image)) {
                    throw new CheckoutException(CheckoutException.Kind.INVALID_INPUT,
                            "Cần ảnh rõ nét, đủ sáng và có đúng một khuôn mặt nhìn thẳng.");
                }
                var sanitized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                var graphics = sanitized.createGraphics();
                try {
                    graphics.drawImage(image, 0, 0, null);
                } finally {
                    graphics.dispose();
                }
                var output = new ByteArrayOutputStream();
                if (!ImageIO.write(sanitized, "jpeg", output)) throw new IllegalStateException("JPEG encoder unavailable");
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException invalid) {
            throw invalidImage();
        }
    }

    static CheckoutException invalidImage() {
        return new CheckoutException(CheckoutException.Kind.INVALID_INPUT, "Chọn ảnh JPG hoặc PNG hợp lệ, tối đa 5 MB.");
    }
}
