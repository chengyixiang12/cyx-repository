package com.soft.sys.core.captcha;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 滑块验证码自定义背景图池
 *
 * <p>支持两种配置方式：</p>
 * <ul>
 *     <li>classpath 资源目录，如 {@code classpath:captcha-images}（对应 {@code src/main/resources/captcha-images}，兼容 jar 打包）</li>
 *     <li>服务器文件目录，如 {@code ./captcha-images}</li>
 * </ul>
 *
 * <p>只读取 jpg/jpeg/png 图片，居中裁切缩放为画布尺寸后缓存到内存。
 * 目录不存在、为空、无可用图片或读取失败时返回 {@code null}，由调用方回退到程序化生成。</p>
 *
 * @author cyx
 */
final class SliderImagePool {

    private static final Logger log = LoggerFactory.getLogger(SliderImagePool.class);

    /** 支持的图片扩展名（ImageIO 原生可解码格式，出于安全考虑不接收 svg） */
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    /** 已归一化的图片缓存，key 为资源描述；文件变化（修改时间/大小）时自动重新加载 */
    private static final Map<String, CachedImage> CACHE = new ConcurrentHashMap<>();

    private static final PathMatchingResourcePatternResolver RESOLVER = new PathMatchingResourcePatternResolver();

    private static final SecureRandom RANDOM = new SecureRandom();

    private SliderImagePool() {
    }

    private record CachedImage(long lastModified, long size, BufferedImage image) {
    }

    /**
     * 从配置位置随机取一张已归一化为画布尺寸的背景图
     *
     * @param location 图片位置，支持 {@code classpath:} 前缀或普通文件目录
     * @return 背景图；无可用图片或读取异常时返回 null
     */
    static BufferedImage pick(String location) {
        if (location == null || location.isBlank()) {
            return null;
        }
        String pattern = toPattern(location);
        Resource[] resources;
        try {
            resources = RESOLVER.getResources(pattern);
        } catch (IOException e) {
            log.warn("读取滑块验证码图片失败，回退到程序化生成: {}", pattern, e);
            return null;
        }

        List<Resource> candidates = new ArrayList<>();
        Set<String> activeKeys = new HashSet<>();
        for (Resource resource : resources) {
            if (resource.isReadable() && isSupported(resource.getFilename())) {
                candidates.add(resource);
                activeKeys.add(resource.getDescription());
            }
        }
        // 清理已删除文件的缓存（同一时间只使用一个配置位置）
        CACHE.keySet().removeIf(key -> !activeKeys.contains(key));

        if (candidates.isEmpty()) {
            return null;
        }

        // 随机顺序尝试，遇到损坏图片跳过，避免单张坏图影响出题
        Collections.shuffle(candidates, RANDOM);
        for (Resource resource : candidates) {
            BufferedImage image = load(resource);
            if (image != null) {
                return image;
            }
        }
        return null;
    }

    /**
     * 配置位置转为 Spring 资源通配模式：classpath 资源或 file 目录均匹配其下的直接子文件
     */
    private static String toPattern(String location) {
        String trimmed = location.trim();
        if (trimmed.startsWith("classpath:") || trimmed.startsWith("classpath*:")) {
            if (trimmed.endsWith("/*") || trimmed.endsWith("/**")) {
                return trimmed;
            }
            return trimmed.replaceAll("/+$", "") + "/*";
        }
        Path dir = Paths.get(trimmed).toAbsolutePath().normalize();
        String uri = dir.toUri().toString();
        if (!uri.endsWith("/")) {
            uri += "/";
        }
        return uri + "*";
    }

    private static BufferedImage load(Resource resource) {
        String key = resource.getDescription();
        try {
            long lastModified = resource.lastModified();
            long size = resource.contentLength();
            CachedImage cached = CACHE.get(key);
            if (cached != null && cached.lastModified() == lastModified && cached.size() == size) {
                return cached.image();
            }
            BufferedImage source;
            try (InputStream in = resource.getInputStream()) {
                source = ImageIO.read(in);
            }
            if (source == null) {
                log.warn("滑块验证码图片无法解析，已跳过: {}", key);
                CACHE.remove(key);
                return null;
            }
            BufferedImage normalized = normalize(source);
            CACHE.put(key, new CachedImage(lastModified, size, normalized));
            return normalized;
        } catch (IOException e) {
            log.warn("读取滑块验证码图片失败，已跳过: {}", key, e);
            CACHE.remove(key);
            return null;
        }
    }

    /**
     * 居中裁切缩放（等价 CSS object-fit: cover）到统一画布尺寸，透明区域铺白底
     */
    private static BufferedImage normalize(BufferedImage source) {
        int targetWidth = SliderCaptchaGenerator.CANVAS_WIDTH;
        int targetHeight = SliderCaptchaGenerator.CANVAS_HEIGHT;
        BufferedImage result = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 透明 PNG 铺浅色底，避免透明区域透出黑色
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, targetWidth, targetHeight);

        double scale = Math.max((double) targetWidth / source.getWidth(), (double) targetHeight / source.getHeight());
        int drawWidth = (int) Math.round(source.getWidth() * scale);
        int drawHeight = (int) Math.round(source.getHeight() * scale);
        int drawX = (targetWidth - drawWidth) / 2;
        int drawY = (targetHeight - drawHeight) / 2;
        g.drawImage(source, drawX, drawY, drawWidth, drawHeight, null);
        g.dispose();
        return result;
    }

    private static boolean isSupported(String filename) {
        if (filename == null) {
            return false;
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        return SUPPORTED_EXTENSIONS.contains(filename.substring(dot + 1).toLowerCase(Locale.ROOT));
    }
}
