package vn.thiep_tet_cung_vanh.checkout.service.impl;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import nu.pattern.OpenCV;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfDouble;
import org.opencv.core.MatOfRect;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import vn.thiep_tet_cung_vanh.checkout.service.PortraitVerifier;

/** Kiểm tra chất lượng chân dung để thử thanh toán ví trên máy phát triển. */
@Service
@Profile("!preview")
@ConditionalOnProperty(name = "app.checkout.local-portrait-verification", havingValue = "true")
class LocalOpenCvPortraitVerifier implements PortraitVerifier {
    private static final int SCAN_SIZE = 960;
    private final CascadeClassifier classifier;

    LocalOpenCvPortraitVerifier(@Value("${server.address:}") String bindAddress) throws IOException {
        if (!"127.0.0.1".equals(bindAddress) && !"::1".equals(bindAddress)) {
            throw new IllegalStateException("Bộ kiểm tra chân dung dùng thử cần server.address là địa chỉ loopback.");
        }
        OpenCV.loadLocally();
        var modelPath = Files.createTempFile("thieptet-face-", ".xml");
        try (var model = new ClassPathResource("checkout/haarcascade_frontalface_default.xml").getInputStream()) {
            Files.copy(model, modelPath, StandardCopyOption.REPLACE_EXISTING);
            classifier = new CascadeClassifier(modelPath.toString());
            if (classifier.empty()) throw new IllegalStateException("Không tải được bộ phát hiện khuôn mặt.");
        } finally {
            Files.deleteIfExists(modelPath);
        }
    }

    @Override
    public boolean accepts(BufferedImage portrait) {
        double scale = Math.min(1d, (double) SCAN_SIZE / Math.max(portrait.getWidth(), portrait.getHeight()));
        int width = Math.max(1, (int) Math.round(portrait.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(portrait.getHeight() * scale));
        var grayscale = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        var painter = grayscale.createGraphics();
        try {
            painter.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            painter.drawImage(portrait, 0, 0, width, height, null);
        } finally {
            painter.dispose();
        }

        var gray = new Mat(height, width, CvType.CV_8UC1);
        var equalized = new Mat();
        var detections = new MatOfRect();
        try {
            gray.put(0, 0, ((DataBufferByte) grayscale.getRaster().getDataBuffer()).getData());
            Imgproc.equalizeHist(gray, equalized);
            synchronized (classifier) {
                classifier.detectMultiScale(equalized, detections, 1.1, 4, 0, new Size(30, 30), new Size());
            }
            var faces = detections.toArray();
            if (faces.length != 1 || Math.min(faces[0].width, faces[0].height) < 55) return false;
            var face = gray.submat(faces[0]);
            try {
                return hasClearDetail(face);
            } finally {
                face.release();
            }
        } finally {
            detections.release();
            equalized.release();
            gray.release();
        }
    }

    private static boolean hasClearDetail(Mat face) {
        double light = Core.mean(face).val[0];
        if (light < 35 || light > 235) return false;
        var normalized = new Mat();
        var edges = new Mat();
        var mean = new MatOfDouble();
        var spread = new MatOfDouble();
        try {
            Imgproc.resize(face, normalized, new Size(128, 128));
            Imgproc.Laplacian(normalized, edges, CvType.CV_64F);
            Core.meanStdDev(edges, mean, spread);
            double deviation = spread.get(0, 0)[0];
            return deviation * deviation >= 25;
        } finally {
            spread.release();
            mean.release();
            edges.release();
            normalized.release();
        }
    }
}
