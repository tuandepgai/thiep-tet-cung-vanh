package vn.thiep_tet_cung_vanh.checkout.service;

import java.awt.image.BufferedImage;

/** Kiểm tra ảnh có đúng một khuôn mặt rõ và đáp ứng chính sách trước khi thu tiền. */
public interface PortraitVerifier {
    boolean accepts(BufferedImage portrait);
}
