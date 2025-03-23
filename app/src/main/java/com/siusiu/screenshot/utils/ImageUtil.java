/*
 * 4. ImageUtil.java - 이미지 처리 유틸리티
 */
package com.siusiu.screenshot.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.renderscript.Allocation;
import android.renderscript.Element;
import android.renderscript.RenderScript;
import android.renderscript.ScriptIntrinsicBlur;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ImageUtil {
    private static Context sAppContext;

    /**
     * 초기화 메서드
     * @param context 애플리케이션 컨텍스트
     */
    public static void init(Context context) {
        sAppContext = context.getApplicationContext();
    }

    /**
     * 비트맵 크기 조정
     * @param bitmap 원본 비트맵
     * @param maxWidth 최대 너비
     * @param maxHeight 최대 높이
     * @param keepRatio 비율 유지 여부
     * @return 크기가 조정된 비트맵
     */
    public static Bitmap resizeBitmap(Bitmap bitmap, int maxWidth, int maxHeight, boolean keepRatio) {
        if (bitmap == null) {
            return null;
        }

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        if (width <= maxWidth && height <= maxHeight) {
            return bitmap;
        }

        float ratioBitmap = (float) width / height;
        float ratioMax = (float) maxWidth / maxHeight;

        int finalWidth = maxWidth;
        int finalHeight = maxHeight;

        if (keepRatio) {
            if (ratioMax > ratioBitmap) {
                finalWidth = (int) ((float) maxHeight * ratioBitmap);
            } else {
                finalHeight = (int) ((float) maxWidth / ratioBitmap);
            }
        }

        return Bitmap.createScaledBitmap(bitmap, finalWidth, finalHeight, true);
    }

    /**
     * 비트맵 회전
     * @param bitmap 원본 비트맵
     * @param degrees 회전 각도
     * @return 회전된 비트맵
     */
    public static Bitmap rotateBitmap(Bitmap bitmap, float degrees) {
        if (bitmap == null) {
            return null;
        }

        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    /**
     * 비트맵 자르기
     * @param bitmap 원본 비트맵
     * @param x 시작 X 좌표
     * @param y 시작 Y 좌표
     * @param width 너비
     * @param height 높이
     * @return 잘린 비트맵
     */
    public static Bitmap cropBitmap(Bitmap bitmap, int x, int y, int width, int height) {
        if (bitmap == null) {
            return null;
        }

        if (x < 0) x = 0;
        if (y < 0) y = 0;

        if (x + width > bitmap.getWidth()) {
            width = bitmap.getWidth() - x;
        }

        if (y + height > bitmap.getHeight()) {
            height = bitmap.getHeight() - y;
        }

        return Bitmap.createBitmap(bitmap, x, y, width, height);
    }

    /**
     * 비트맵 파일로 저장
     * @param bitmap 저장할 비트맵
     * @param file 저장할 파일
     * @param format 이미지 포맷
     * @param quality 이미지 품질 (0-100)
     * @return 성공 여부
     */
    public static boolean saveBitmapToFile(Bitmap bitmap, File file, Bitmap.CompressFormat format, int quality) {
        if (bitmap == null || file == null) {
            return false;
        }

        try {
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(format, quality, fos);
            fos.flush();
            fos.close();
            return true;
        } catch (IOException e) {
            LogUtil.e("Failed to save bitmap to file", e);
            return false;
        }
    }

    /**
     * 파일에서 비트맵 로드
     * @param file 이미지 파일
     * @return 로드된 비트맵
     */
    public static Bitmap loadBitmapFromFile(File file) {
        if (file == null || !file.exists()) {
            return null;
        }

        try {
            return BitmapFactory.decodeFile(file.getAbsolutePath());
        } catch (Exception e) {
            LogUtil.e("Failed to load bitmap from file", e);
            return null;
        }
    }

    /**
     * 파일에서 비트맵 로드 (메모리 효율적)
     * @param file 이미지 파일
     * @param reqWidth 요청 너비
     * @param reqHeight 요청 높이
     * @return 로드된 비트맵
     */
    public static Bitmap loadBitmapFromFile(File file, int reqWidth, int reqHeight) {
        if (file == null || !file.exists()) {
            return null;
        }

        try {
            // 이미지 크기 확인
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), options);

            // 샘플 크기 계산
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);

            // 실제 비트맵 디코딩
            options.inJustDecodeBounds = false;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (Exception e) {
            LogUtil.e("Failed to load bitmap from file", e);
            return null;
        }
    }

    /**
     * URI에서 비트맵 로드
     * @param uri 이미지 URI
     * @return 로드된 비트맵
     */
    public static Bitmap loadBitmapFromUri(Uri uri) {
        if (sAppContext == null || uri == null) {
            return null;
        }

        try {
            InputStream inputStream = sAppContext.getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) {
                inputStream.close();
            }
            return bitmap;
        } catch (Exception e) {
            LogUtil.e("Failed to load bitmap from URI", e);
            return null;
        }
    }

    /**
     * 비트맵을 Base64 문자열로 변환
     * @param bitmap 변환할 비트맵
     * @param format 이미지 포맷
     * @param quality 이미지 품질 (0-100)
     * @return Base64 인코딩된 문자열
     */
    public static String bitmapToBase64(Bitmap bitmap, Bitmap.CompressFormat format, int quality) {
        if (bitmap == null) {
            return null;
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(format, quality, baos);
        byte[] bytes = baos.toByteArray();
        return Base64.encodeToString(bytes, Base64.DEFAULT);
    }

    /**
     * Base64 문자열을 비트맵으로 변환
     * @param base64String Base64 인코딩된 문자열
     * @return 변환된 비트맵
     */
    public static Bitmap base64ToBitmap(String base64String) {
        if (base64String == null || base64String.isEmpty()) {
            return null;
        }

        try {
            byte[] decodedBytes = Base64.decode(base64String, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
        } catch (Exception e) {
            LogUtil.e("Failed to convert base64 to bitmap", e);
            return null;
        }
    }

    /**
     * 비트맵 블러 효과 적용
     * @param bitmap 원본 비트맵
     * @param radius 블러 반경 (0.0f ~ 25.0f)
     * @return 블러 처리된 비트맵
     */
    public static Bitmap blurBitmap(Bitmap bitmap, float radius) {
        if (sAppContext == null || bitmap == null) {
            return null;
        }

        if (radius <= 0) {
            return bitmap;
        }

        Bitmap outputBitmap = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), bitmap.getConfig());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            RenderScript rs = RenderScript.create(sAppContext);
            ScriptIntrinsicBlur blur = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs));

            Allocation inputAllocation = Allocation.createFromBitmap(rs, bitmap);
            Allocation outputAllocation = Allocation.createFromBitmap(rs, outputBitmap);

            blur.setRadius(radius);
            blur.setInput(inputAllocation);
            blur.forEach(outputAllocation);

            outputAllocation.copyTo(outputBitmap);

            inputAllocation.destroy();
            outputAllocation.destroy();
            blur.destroy();
            rs.destroy();
        } else {
            // 하위 버전에서는 간단한 블러 구현
            return fastBlur(bitmap, (int)radius);
        }

        return outputBitmap;
    }

    /**
     * 빠른 블러 알고리즘 (하위 버전 지원용)
     * @param bitmap 원본 비트맵
     * @param radius 블러 반경
     * @return 블러 처리된 비트맵
     */
    private static Bitmap fastBlur(Bitmap bitmap, int radius) {
        if (bitmap == null) {
            return null;
        }

        if (radius < 1) {
            return null;
        }

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];

        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        int w = width;
        int h = height;
        int wm = w - 1;
        int hm = h - 1;
        int div = radius + radius + 1;

        int r[] = new int[pixels.length];
        int g[] = new int[pixels.length];
        int b[] = new int[pixels.length];
        int rsum, gsum, bsum, x, y, i, p, yp, yi, yw;
        int vmin[] = new int[Math.max(w, h)];

        int divsum = (div + 1) >> 1;
        divsum *= divsum;
        int dv[] = new int[256 * divsum];
        for (i = 0; i < 256 * divsum; i++) {
            dv[i] = (i / divsum);
        }

        yw = yi = 0;

        for (y = 0; y < h; y++) {
            rsum = gsum = bsum = 0;
            for (i = -radius; i <= radius; i++) {
                p = pixels[yi + Math.min(wm, Math.max(i, 0))];
                rsum += (p & 0xff0000) >> 16;
                gsum += (p & 0x00ff00) >> 8;
                bsum += p & 0x0000ff;
            }
            for (x = 0; x < w; x++) {
                r[yi] = dv[rsum];
                g[yi] = dv[gsum];
                b[yi] = dv[bsum];

                if (y == 0) {
                    vmin[x] = Math.min(x + radius + 1, wm);
                }
                p = pixels[yw + vmin[x]];

                rsum += ((p & 0xff0000) >> 16) - ((pixels[yw + Math.max(0, x - radius)] & 0xff0000) >> 16);
                gsum += ((p & 0x00ff00) >> 8) - ((pixels[yw + Math.max(0, x - radius)] & 0x00ff00) >> 8);
                bsum += (p & 0x0000ff) - (pixels[yw + Math.max(0, x - radius)] & 0x0000ff);

                yi++;
            }
            yw += w;
        }

        for (x = 0; x < w; x++) {
            rsum = gsum = bsum = 0;
            yp = -radius * w;
            for (i = -radius; i <= radius; i++) {
                yi = Math.max(0, yp) + x;
                rsum += r[yi];
                gsum += g[yi];
                bsum += b[yi];
                yp += w;
            }
            yi = x;
            for (y = 0; y < h; y++) {
                pixels[yi] = 0xff000000 | (dv[rsum] << 16) | (dv[gsum] << 8) | dv[bsum];
                if (x == 0) {
                    vmin[y] = Math.min(y + radius + 1, hm) * w;
                }
                p = x + vmin[y];

                rsum += r[p] - r[Math.max(0, yi - radius * w)];
                gsum += g[p] - g[Math.max(0, yi - radius * w)];
                bsum += b[p] - b[Math.max(0, yi - radius * w)];

                yi += w;
            }
        }

        Bitmap blurredBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        blurredBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return blurredBitmap;
    }

    /**
     * 이미지 그레이스케일 변환
     * @param bitmap 원본 비트맵
     * @return 그레이스케일 비트맵
     */
    public static Bitmap toGrayscale(Bitmap bitmap) {
        if (bitmap == null) {
            return null;
        }

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        Bitmap bmpGrayscale = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmpGrayscale);
        Paint paint = new Paint();

        // 컬러 매트릭스로 그레이스케일 변환
        canvas.drawBitmap(bitmap, 0, 0, paint);

        int[] pixels = new int[width * height];
        bmpGrayscale.getPixels(pixels, 0, width, 0, 0, width, height);

        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            int r = Color.red(pixel);
            int g = Color.green(pixel);
            int b = Color.blue(pixel);

            // 그레이스케일 변환 공식
            int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);
            pixels[i] = Color.rgb(gray, gray, gray);
        }

        bmpGrayscale.setPixels(pixels, 0, width, 0, 0, width, height);
        return bmpGrayscale;
    }

    /**
     * 이미지 이진화 (흑백)
     * @param bitmap 원본 비트맵
     * @param threshold 임계값 (0-255)
     * @return 이진화된 비트맵
     */
    public static Bitmap toBinary(Bitmap bitmap, int threshold) {
        if (bitmap == null) {
            return null;
        }

        // 먼저 그레이스케일로 변환
        Bitmap grayBitmap = toGrayscale(bitmap);

        int width = grayBitmap.getWidth();
        int height = grayBitmap.getHeight();

        Bitmap binaryBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[width * height];
        grayBitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            int gray = Color.red(pixel); // 그레이스케일이므로 R=G=B

            // 임계값 적용
            if (gray > threshold) {
                pixels[i] = Color.WHITE;
            } else {
                pixels[i] = Color.BLACK;
            }
        }

        binaryBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return binaryBitmap;
    }

    /**
     * 적응형 이진화 (지역적 임계값 적용)
     * @param bitmap 원본 비트맵
     * @param blockSize 블록 크기
     * @param c 상수 (일반적으로 2~10 사이 값)
     * @return 이진화된 비트맵
     */
    public static Bitmap toAdaptiveThreshold(Bitmap bitmap, int blockSize, int c) {
        if (bitmap == null) {
            return null;
        }

        // 그레이스케일로 변환
        Bitmap grayBitmap = toGrayscale(bitmap);

        int width = grayBitmap.getWidth();
        int height = grayBitmap.getHeight();

        if (blockSize % 2 == 0) blockSize++; // 블록 크기는 홀수여야 함
        int halfBlock = blockSize / 2;

        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[width * height];
        grayBitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        int[] outPixels = new int[width * height];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int sum = 0;
                int count = 0;

                // 주변 픽셀 평균 계산
                for (int ky = -halfBlock; ky <= halfBlock; ky++) {
                    for (int kx = -halfBlock; kx <= halfBlock; kx++) {
                        int px = x + kx;
                        int py = y + ky;

                        if (px >= 0 && px < width && py >= 0 && py < height) {
                            sum += Color.red(pixels[py * width + px]);
                            count++;
                        }
                    }
                }

                // 임계값 = 평균 - c
                int threshold = sum / count - c;
                int gray = Color.red(pixels[y * width + x]);

                if (gray > threshold) {
                    outPixels[y * width + x] = Color.WHITE;
                } else {
                    outPixels[y * width + x] = Color.BLACK;
                }
            }
        }

        output.setPixels(outPixels, 0, width, 0, 0, width, height);
        return output;
    }

    /**
     * 이미지 디스크 캐시에서 로드
     * @param cacheKey 캐시 키
     * @return 캐시에서 로드한 비트맵 (없으면 null)
     */
    public static Bitmap loadFromDiskCache(String cacheKey) {
        if (sAppContext == null || cacheKey == null || cacheKey.isEmpty()) {
            return null;
        }

        File cacheDir = sAppContext.getCacheDir();
        File cacheFile = new File(cacheDir, "image_" + cacheKey.hashCode());

        if (!cacheFile.exists()) {
            return null;
        }

        try {
            FileInputStream fis = new FileInputStream(cacheFile);
            Bitmap bitmap = BitmapFactory.decodeStream(fis);
            fis.close();
            return bitmap;
        } catch (IOException e) {
            LogUtil.e("Failed to load bitmap from disk cache", e);
            return null;
        }
    }

    /**
     * 이미지 디스크 캐시에 저장
     * @param cacheKey 캐시 키
     * @param bitmap 저장할 비트맵
     * @return 성공 여부
     */
    public static boolean saveToDiskCache(String cacheKey, Bitmap bitmap) {
        if (sAppContext == null || cacheKey == null || cacheKey.isEmpty() || bitmap == null) {
            return false;
        }

        File cacheDir = sAppContext.getCacheDir();
        File cacheFile = new File(cacheDir, "image_" + cacheKey.hashCode());

        try {
            FileOutputStream fos = new FileOutputStream(cacheFile);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            fos.close();
            return true;
        } catch (IOException e) {
            LogUtil.e("Failed to save bitmap to disk cache", e);
            return false;
        }
    }

    /**
     * BitmapFactory.Options의 inSampleSize 계산
     * @param options BitmapFactory.Options
     * @param reqWidth 요청 너비
     * @param reqHeight 요청 높이
     * @return 계산된 샘플 크기
     */
    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }

        return inSampleSize;
    }
}