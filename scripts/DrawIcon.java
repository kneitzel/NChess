import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Draws the original NChess knight and writes standalone platform resources. */
final class DrawIcon {
    /** Utility class. */
    private DrawIcon() {}

    /**
     * Renders directly from the 128-unit construction at each resolution.
     *
     * @param size square side in pixels
     * @return encoded RGBA image
     * @throws IOException if the PNG cannot be written
     */
    private static byte[] draw(int size) throws IOException {
        var image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(size / 128.0, size / 128.0);
            Color sea = new Color(0x103B44);
            Color amber = new Color(0xFFBB55);
            g.setColor(sea);
            g.fillRoundRect(4, 4, 120, 120, 32, 32);
            g.setColor(amber);
            var mane = new Path2D.Double();
            mane.moveTo(72, 29);
            mane.curveTo(102, 39, 107, 62, 100, 91);
            mane.lineTo(86, 91);
            mane.curveTo(91, 62, 85, 46, 72, 29);
            g.fill(mane);
            g.fillRoundRect(29, 98, 73, 10, 7, 7);
            g.setColor(new Color(0xFFF4D9));
            var horse = new Path2D.Double();
            horse.moveTo(44, 91);
            horse.curveTo(44, 78, 64, 72, 61, 55);
            horse.lineTo(39, 70);
            horse.lineTo(27, 62);
            horse.lineTo(49, 32);
            horse.lineTo(48, 18);
            horse.lineTo(62, 28);
            horse.lineTo(70, 18);
            horse.lineTo(67, 33);
            horse.curveTo(83, 49, 84, 72, 79, 91);
            g.fill(horse);
            g.setColor(sea);
            g.fillOval(48, 40, 8, 8);
        } finally {
            g.dispose();
        }
        var png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        return png.toByteArray();
    }

    /**
     * Writes the JavaFX and Linux PNG, multi-resolution ICO and ICNS.
     *
     * @param args unused, run from the project directory
     * @throws IOException if a resource cannot be created
     */
    public static void main(String[] args) throws IOException {
        Path icons = Files.createDirectories(Path.of("icons"));
        Files.write(Path.of("src/main/resources/de/neitzel/nchess/NChess.png"), draw(256));
        Files.write(icons.resolve("NChess.png"), draw(512));
        int[] sizes = {16, 24, 32, 48, 64, 128, 256};
        ByteBuffer ico = ByteBuffer.allocate(1 << 20).order(ByteOrder.LITTLE_ENDIAN);
        ico.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        int offset = 6 + 16 * sizes.length;
        for (int size : sizes) {
            byte[] png = draw(size);
            ico.put((byte) size).put((byte) size).putShort((short) 0);
            ico.putShort((short) 1).putShort((short) 32).putInt(png.length).putInt(offset);
            ico.put(offset, png);
            offset += png.length;
        }
        Files.write(icons.resolve("NChess.ico"), java.util.Arrays.copyOf(ico.array(), offset));
        ByteBuffer icns = ByteBuffer.allocate(2 << 20);
        icns.putInt(0x69636e73).putInt(0);
        int[] pixels = {16, 32, 64, 128, 256, 512, 1024, 32, 64, 256, 512};
        String tags = "icp4icp5icp6ic07ic08ic09ic10ic11ic12ic13ic14";
        for (int i = 0; i < pixels.length; i++) {
            byte[] png = draw(pixels[i]);
            icns.put(tags.substring(i * 4, i * 4 + 4).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            icns.putInt(png.length + 8).put(png);
        }
        icns.putInt(4, icns.position());
        Files.write(icons.resolve("NChess.icns"), java.util.Arrays.copyOf(icns.array(), icns.position()));
    }
}
