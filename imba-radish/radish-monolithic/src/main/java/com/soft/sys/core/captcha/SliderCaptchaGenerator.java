package com.soft.sys.core.captcha;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 滑块拼图验证码生成器
 *
 * <p>纯 Java2D 绘制：程序化渐变背景 + 拼图凸起/凹槽 + 缺口阴影，不依赖任何第三方验证码库。
 * 服务端只返回背景图、拼图切片图和切片纵向位置，缺口横向坐标仅保存到 Redis，由前端拖动后提交校验。</p>
 *
 * @author cyx
 */
public final class SliderCaptchaGenerator {

    /** 画布宽度，与前端滑块容器等宽 */
    public static final int CANVAS_WIDTH = 320;

    /** 画布高度 */
    public static final int CANVAS_HEIGHT = 160;

    /** 拼图主体边长 */
    public static final int PIECE_SIZE = 46;

    /** 拼图右侧凸起 / 顶部凹槽半径 */
    public static final int KNOB_RADIUS = 10;

    /** 拼图切片的透明留白（凸起部分需要额外空间，避免被裁掉） */
    public static final int PIECE_PADDING = 10;

    /** 缺口最小横向坐标，保证拼图起点在左侧、缺口在右侧 */
    private static final int MIN_TARGET_X = 110;

    /** 画布边缘留白 */
    private static final int MARGIN = 12;

    private static final SecureRandom RANDOM = new SecureRandom();

    private SliderCaptchaGenerator() {
    }

    /**
     * 生成结果
     *
     * @param bgImage      背景图（含缺口）data URI
     * @param pieceImage   拼图切片 data URI
     * @param targetX      缺口横向坐标（校验用，不下发给前端）
     * @param targetY      缺口纵向坐标（前端定位拼图用）
     * @param piecePadding 拼图切片透明留白
     * @param pieceWidth   拼图切片宽度
     * @param pieceHeight  拼图切片高度
     * @param canvasWidth  画布宽度
     * @param canvasHeight 画布高度
     */
    public record Result(String bgImage, String pieceImage, int targetX, int targetY,
                         int piecePadding, int pieceWidth, int pieceHeight,
                         int canvasWidth, int canvasHeight) {
    }

    /**
     * 生成一张滑块验证码
     *
     * @param imageDir 自定义背景图目录；为空、不存在或目录内无可用图片时回退到程序化生成
     */
    public static Result generate(String imageDir) throws IOException {
        int bodyWidth = PIECE_SIZE + KNOB_RADIUS;
        int maxTargetX = CANVAS_WIDTH - bodyWidth - MARGIN;
        int targetX = MIN_TARGET_X + RANDOM.nextInt(maxTargetX - MIN_TARGET_X + 1);
        int targetY = MARGIN + RANDOM.nextInt(CANVAS_HEIGHT - PIECE_SIZE - MARGIN * 2 + 1);

        // 优先使用目录中的自定义图片，无可用图片时回退到程序化生成
        BufferedImage bg = SliderImagePool.pick(imageDir);
        if (bg == null) {
            bg = drawBackground();
        }
        Area shapeAtTarget = transform(createPieceShape(), targetX, targetY);

        // 先从完整背景中裁剪拼图切片，再在背景上挖出缺口，避免切片带上缺口阴影
        BufferedImage piece = extractPiece(bg, shapeAtTarget, targetX, targetY);
        drawHole(bg, shapeAtTarget);

        int pieceWidth = PIECE_SIZE + KNOB_RADIUS + PIECE_PADDING * 2;
        int pieceHeight = PIECE_SIZE + PIECE_PADDING * 2;
        return new Result(toDataUri(bg), toDataUri(piece), targetX, targetY,
                PIECE_PADDING, pieceWidth, pieceHeight, CANVAS_WIDTH, CANVAS_HEIGHT);
    }

    /**
     * 拼图形状：圆角方块 + 右侧半圆凸起 + 顶部半圆凹槽
     */
    private static Area createPieceShape() {
        double size = PIECE_SIZE;
        double radius = KNOB_RADIUS;
        Area area = new Area(new RoundRectangle2D.Double(0, 0, size, size, 12, 12));
        // 右侧凸起
        area.add(new Area(new Ellipse2D.Double(size - radius, size / 2 - radius, radius * 2, radius * 2)));
        // 顶部凹槽（圆心上移半个半径，使其只在顶边咬出半圆缺口）
        area.subtract(new Area(new Ellipse2D.Double(size / 2 - radius, -radius, radius * 2, radius * 2)));
        return area;
    }

    private static Area transform(Area source, int dx, int dy) {
        return source.createTransformedArea(AffineTransform.getTranslateInstance(dx, dy));
    }

    /**
     * 程序化绘制现代感渐变背景：柔和渐变 + 光斑 + 曲线 + 细噪点
     */
    private static BufferedImage drawBackground() {
        BufferedImage image = new BufferedImage(CANVAS_WIDTH, CANVAS_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = createGraphics(image);

        int baseHue = 205 + RANDOM.nextInt(70);
        Color from = Color.getHSBColor(baseHue / 360f, 0.55f + RANDOM.nextFloat() * 0.15f, 0.92f);
        Color mid = Color.getHSBColor(((baseHue + 45) % 360) / 360f, 0.62f + RANDOM.nextFloat() * 0.12f, 0.78f);
        Color to = Color.getHSBColor(((baseHue - 40 + 360) % 360) / 360f, 0.5f + RANDOM.nextFloat() * 0.15f, 0.95f);
        g.setPaint(new LinearGradientPaint(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT,
                new float[]{0f, 0.55f, 1f}, new Color[]{from, mid, to}));
        g.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        // 柔和径向光斑，形成类似 mesh gradient 的层次
        for (int i = 0; i < 7; i++) {
            float cx = RANDOM.nextFloat() * CANVAS_WIDTH;
            float cy = RANDOM.nextFloat() * CANVAS_HEIGHT;
            float radius = 55 + RANDOM.nextFloat() * 85;
            int hue = (baseHue + RANDOM.nextInt(140) - 70 + 360) % 360;
            Color center = Color.getHSBColor(hue / 360f, 0.5f + RANDOM.nextFloat() * 0.3f, 0.8f + RANDOM.nextFloat() * 0.2f);
            int alpha = 70 + RANDOM.nextInt(70);
            RadialGradientPaint paint = new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
                    new float[]{0f, 1f},
                    new Color[]{withAlpha(center, alpha), withAlpha(center, 0)});
            g.setPaint(paint);
            g.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
        }

        // 半透明几何圆，增加画面细节但不干扰拼图辨识
        for (int i = 0; i < 5; i++) {
            int diameter = 28 + RANDOM.nextInt(70);
            int x = RANDOM.nextInt(CANVAS_WIDTH) - diameter / 2;
            int y = RANDOM.nextInt(CANVAS_HEIGHT) - diameter / 2;
            g.setColor(new Color(255, 255, 255, 16 + RANDOM.nextInt(22)));
            g.fillOval(x, y, diameter, diameter);
        }

        // 流动曲线
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 5; i++) {
            Path2D path = new Path2D.Double();
            path.moveTo(-10 + RANDOM.nextInt(CANVAS_WIDTH), RANDOM.nextInt(CANVAS_HEIGHT));
            path.quadTo(RANDOM.nextInt(CANVAS_WIDTH), RANDOM.nextInt(CANVAS_HEIGHT),
                    RANDOM.nextInt(CANVAS_WIDTH + 20), RANDOM.nextInt(CANVAS_HEIGHT));
            g.setColor(new Color(255, 255, 255, 22 + RANDOM.nextInt(28)));
            g.draw(path);
        }

        // 细微噪点
        for (int i = 0; i < 240; i++) {
            int x = RANDOM.nextInt(CANVAS_WIDTH);
            int y = RANDOM.nextInt(CANVAS_HEIGHT);
            g.setColor(RANDOM.nextBoolean()
                    ? new Color(255, 255, 255, 16 + RANDOM.nextInt(26))
                    : new Color(0, 0, 0, 10 + RANDOM.nextInt(18)));
            g.fillRect(x, y, 1, 1);
        }
        g.dispose();
        return image;
    }

    /**
     * 从背景中抠出拼图切片，加投影和白色描边
     */
    private static BufferedImage extractPiece(BufferedImage bg, Area shapeAtTarget, int targetX, int targetY) {
        int width = PIECE_SIZE + KNOB_RADIUS + PIECE_PADDING * 2;
        int height = PIECE_SIZE + PIECE_PADDING * 2;
        BufferedImage piece = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = createGraphics(piece);

        Area localShape = transform(shapeAtTarget, -targetX + PIECE_PADDING, -targetY + PIECE_PADDING);

        // 投影
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(transform(localShape, 0, 2));

        // 按形状裁剪并绘制背景对应区域，保证拼图与缺口纹理完全一致
        g.setComposite(AlphaComposite.SrcOver);
        Shape oldClip = g.getClip();
        g.setClip(localShape);
        g.drawImage(bg, PIECE_PADDING - targetX, PIECE_PADDING - targetY, null);
        g.setClip(oldClip);

        // 白色描边，让拼图在任意背景上都清晰可辨
        g.setColor(new Color(255, 255, 255, 235));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(localShape);
        g.dispose();
        return piece;
    }

    /**
     * 在背景上绘制缺口
     */
    private static void drawHole(BufferedImage bg, Area shape) {
        Graphics2D g = createGraphics(bg);
        g.setColor(new Color(0, 0, 0, 115));
        g.fill(shape);
        g.setColor(new Color(255, 255, 255, 130));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.dispose();
    }

    private static Graphics2D createGraphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_DITHERING, RenderingHints.VALUE_DITHER_ENABLE);
        return g;
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static String toDataUri(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
    }
}
