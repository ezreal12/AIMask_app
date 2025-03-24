package com.siusiu.screenshot.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.text.TextUtils;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StorageUtil {
    private static final String TAG = "StorageUtil";
    private static Context sAppContext;

    /**
     * 초기화 메서드
     * @param context 애플리케이션 컨텍스트
     */
    public static void init(Context context) {
        sAppContext = context.getApplicationContext();
    }

    /**
     * 내부 저장소 캐시 디렉토리 반환
     * @return 캐시 디렉토리
     */
    public static File getCacheDirectory() {
        if (sAppContext == null) {
            LogUtil.e("StorageUtil not initialized");
            return null;
        }

        return sAppContext.getCacheDir();
    }

    /**
     * 내부 저장소 파일 디렉토리 반환
     * @return 파일 디렉토리
     */
    public static File getFilesDirectory() {
        if (sAppContext == null) {
            LogUtil.e("StorageUtil not initialized");
            return null;
        }

        return sAppContext.getFilesDir();
    }

    /**
     * 앱 전용 디렉토리 반환
     * @return 앱 디렉토리
     */
    public static File getAppDirectory() {
        if (sAppContext == null) {
            LogUtil.e("StorageUtil not initialized");
            return null;
        }

        File directory;
        if (isExternalStorageWritable()) {
            // 외부 저장소 사용 가능
            directory = new File(sAppContext.getExternalFilesDir(null), Constants.APP_NAME);
        } else {
            // 내부 저장소 사용
            directory = new File(sAppContext.getFilesDir(), Constants.APP_NAME);
        }

        if (!directory.exists()) {
            if (!directory.mkdirs()) {
                LogUtil.e("Failed to create app directory");
                return null;
            }
        }

        return directory;
    }

    /**
     * 스크린샷 저장 디렉토리 반환
     * @return 스크린샷 디렉토리
     */
    public static File getScreenshotDirectory() {
        File baseDir = getAppDirectory();
        if (baseDir == null) {
            return null;
        }

        File screenshotDir = new File(baseDir, Constants.SCREENSHOT_DIR_NAME);
        if (!screenshotDir.exists()) {
            if (!screenshotDir.mkdirs()) {
                LogUtil.e("Failed to create screenshot directory");
                return null;
            }
        }

        return screenshotDir;
    }

    /**
 * 스크린샷 저장 (내부 저장소)
 * @param bitmap 저장할 비트맵 이미지
 * @return 저장된 파일 경로
 */
public static File saveScreenshot(Bitmap bitmap) {
    File screenshotDir = getScreenshotDirectory();
    if (screenshotDir == null) {
        LogUtil.e(TAG, "Screenshot directory is null");
        return null;
    }
    
    LogUtil.d(TAG, "스크린샷 디렉토리: " + screenshotDir.getAbsolutePath());
    LogUtil.d(TAG, "디렉토리 존재 여부: " + screenshotDir.exists());
    LogUtil.d(TAG, "디렉토리 쓰기 가능 여부: " + screenshotDir.canWrite());

    String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
    String fileName = Constants.SCREENSHOT_FILE_PREFIX + timeStamp + Constants.SCREENSHOT_FILE_EXTENSION;
    File file = new File(screenshotDir, fileName);
    
    LogUtil.d(TAG, "스크린샷 파일 경로: " + file.getAbsolutePath());

    try {
        FileOutputStream fos = new FileOutputStream(file);
        bitmap.compress(Bitmap.CompressFormat.PNG, Constants.SCREENSHOT_QUALITY, fos);
        fos.flush();
        fos.close();

        // 미디어 스캐너에 파일 등록
        scanFile(file);

        LogUtil.d(TAG, "Screenshot saved: " + file.getAbsolutePath());
        return file;
    } catch (IOException e) {
        LogUtil.e(TAG, "Failed to save screenshot: " + e.getMessage(), e);
        return null;
    }
}

    /**
     * 임시 파일 생성
     * @param prefix 파일명 접두사
     * @param suffix 파일명 접미사
     * @return 생성된 임시 파일
     */
    public static File createTempFile(String prefix, String suffix) {
        try {
            File cacheDir = getCacheDirectory();
            if (cacheDir == null) {
                LogUtil.e("Cache directory is null");
                return null;
            }

            return File.createTempFile(prefix, suffix, cacheDir);
        } catch (IOException e) {
            LogUtil.e("Failed to create temp file", e);
            return null;
        }
    }

    /**
     * 파일 확장자 추출
     * @param fileName 파일명
     * @return 파일 확장자
     */
    public static String getFileExtension(String fileName) {
        if (TextUtils.isEmpty(fileName)) {
            return "";
        }

        int lastDot = fileName.lastIndexOf('.');
        if (lastDot < 0) {
            return "";
        }

        return fileName.substring(lastDot + 1);
    }

    /**
     * 파일 MIME 타입 가져오기
     * @param file 파일
     * @return MIME 타입
     */
    public static String getMimeType(File file) {
        String extension = getFileExtension(file.getName());
        if (TextUtils.isEmpty(extension)) {
            return "application/octet-stream";
        }

        String mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.toLowerCase(Locale.US));
        if (mimeType == null) {
            return "application/octet-stream";
        }

        return mimeType;
    }

    /**
     * 외부 저장소 읽기 가능 여부 확인
     * @return 읽기 가능 여부
     */
    public static boolean isExternalStorageReadable() {
        String state = Environment.getExternalStorageState();
        return Environment.MEDIA_MOUNTED.equals(state) ||
                Environment.MEDIA_MOUNTED_READ_ONLY.equals(state);
    }

    /**
     * 외부 저장소 쓰기 가능 여부 확인
     * @return 쓰기 가능 여부
     */
    public static boolean isExternalStorageWritable() {
        String state = Environment.getExternalStorageState();
        return Environment.MEDIA_MOUNTED.equals(state);
    }

    /**
     * 캐시 디렉토리 비우기
     * @return 성공 여부
     */
    public static boolean clearCache() {
        File cacheDir = getCacheDirectory();
        if (cacheDir == null) {
            return false;
        }

        return deleteDirectory(cacheDir);
    }

    /**
     * 디렉토리 내용 삭제
     * @param directory 삭제할 디렉토리
     * @return 성공 여부
     */
    public static boolean deleteDirectory(File directory) {
        if (directory == null || !directory.exists()) {
            return false;
        }

        boolean success = true;
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    success &= deleteDirectory(file);
                } else {
                    success &= file.delete();
                }
            }
        }

        // 캐시 디렉토리 자체는 삭제하지 않고 내용만 비움
        if (!directory.equals(getCacheDirectory())) {
            success &= directory.delete();
        }

        return success;
    }

    /**
     * 미디어 스캐너에 파일 등록
     * @param file 등록할 파일
     */
    public static void scanFile(final File file) {
        if (sAppContext == null || file == null || !file.exists()) {
            return;
        }

        MediaScannerConnection.scanFile(
                sAppContext,
                new String[]{file.getAbsolutePath()},
                null,
                new MediaScannerConnection.OnScanCompletedListener() {
                    @Override
                    public void onScanCompleted(String path, Uri uri) {
                        LogUtil.d("Media scan completed: " + path);
                    }
                }
        );
    }

    /**
     * 파일 크기 포맷팅
     * @param size 바이트 단위 크기
     * @return 포맷팅된 크기 문자열
     */
    public static String formatFileSize(long size) {
        if (size <= 0) return "0 B";

        final String[] units = new String[] {"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));

        return String.format(Locale.US, "%.1f %s",
                size / Math.pow(1024, digitGroups),
                units[digitGroups]);
    }

    /**
     * 파일 이름 중복 방지
     * @param directory 디렉토리
     * @param fileName 원본 파일명
     * @return 중복되지 않는 파일명
     */
    public static String getNonDuplicateFileName(File directory, String fileName) {
        if (directory == null || !directory.exists() || !directory.isDirectory()) {
            return fileName;
        }

        File file = new File(directory, fileName);
        if (!file.exists()) {
            return fileName;
        }

        String name;
        String extension;
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0) {
            name = fileName.substring(0, dotIndex);
            extension = fileName.substring(dotIndex);
        } else {
            name = fileName;
            extension = "";
        }

        int count = 1;
        String newFileName;
        do {
            newFileName = name + "_" + count + extension;
            file = new File(directory, newFileName);
            count++;
        } while (file.exists());

        return newFileName;
    }
}