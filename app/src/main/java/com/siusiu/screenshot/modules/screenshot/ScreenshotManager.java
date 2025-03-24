package com.siusiu.screenshot.modules.screenshot;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.Looper;

import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.ImageUtil;
import com.siusiu.screenshot.utils.LogUtil;
import com.siusiu.screenshot.utils.StorageUtil;

import java.io.File;
import java.nio.ByteBuffer;

/**
 * 스크린샷 촬영 및 저장 기능을 관리하는 클래스
 */
public class ScreenshotManager {
    private static final String TAG = "ScreenshotManager";
    
    private Context mContext;
    private MediaProjectionHandler mMediaProjectionHandler;
    private ImageReader mImageReader;
    private Handler mHandler;
    
    // 스크린샷 콜백 인터페이스
    public interface ScreenshotCallback {
        void onSuccess(Bitmap screenshot, File screenshotFile);
        void onFailure(String errorMessage);
    }
    
    /**
     * 생성자
     * @param context 컨텍스트
     */
    public ScreenshotManager(Context context) {
        mContext = context;
        mMediaProjectionHandler = new MediaProjectionHandler(context);
        mHandler = new Handler(Looper.getMainLooper());
    }
    
    /**
     * 미디어 프로젝션 요청 인텐트 생성
     * @return 인텐트
     */
    public Intent createScreenCaptureIntent() {
        return mMediaProjectionHandler.createScreenCaptureIntent();
    }
    
    /**
     * 미디어 프로젝션 권한 결과 처리
     * @param resultCode 결과 코드
     * @param data 인텐트 데이터
     * @return 성공 여부
     */
    public boolean handlePermissionResult(int resultCode, Intent data) {
        return mMediaProjectionHandler.setUpMediaProjection(resultCode, data);
    }
    
    /**
     * 스크린샷 촬영
     * @param callback 콜백 리스너
     */
    public void takeScreenshot(final ScreenshotCallback callback) {
        try {
            LogUtil.d(TAG, "스크린샷 촬영 시작");
            
            // 화면 정보 가져오기
            int width = mMediaProjectionHandler.getScreenWidth();
            int height = mMediaProjectionHandler.getScreenHeight();
            
            LogUtil.d(TAG, "화면 크기: " + width + "x" + height);
            
            // ImageReader 생성
            mImageReader = ImageReader.newInstance(
                    width, height, PixelFormat.RGBA_8888, 2);
            
            // 가상 디스플레이 생성
            VirtualDisplay virtualDisplay = mMediaProjectionHandler.createVirtualDisplay(
                    "ScreenCapture", mImageReader.getSurface());
            
            if (virtualDisplay == null) {
                LogUtil.e(TAG, "가상 디스플레이 생성 실패");
                callback.onFailure("가상 디스플레이 생성에 실패했습니다");
                return;
            }
            
            LogUtil.d(TAG, "가상 디스플레이 생성 성공");
            
            // 이미지 캡처 리스너
            mImageReader.setOnImageAvailableListener(reader -> {
                Image image = null;
                Bitmap bitmap = null;
                
                try {
                    // 이미지 가져오기
                    image = reader.acquireLatestImage();
                    if (image == null) {
                        LogUtil.e(TAG, "이미지 캡처 실패 - 이미지가 null입니다");
                        callback.onFailure("이미지 캡처에 실패했습니다");
                        return;
                    }
                    
                    LogUtil.d(TAG, "이미지 캡처 성공");
                    
                    // 이미지를 비트맵으로 변환
                    Image.Plane[] planes = image.getPlanes();
                    ByteBuffer buffer = planes[0].getBuffer();
                    int pixelStride = planes[0].getPixelStride();
                    int rowStride = planes[0].getRowStride();
                    int rowPadding = rowStride - pixelStride * width;
                    
                    LogUtil.d(TAG, "이미지 변환 시작: pixelStride=" + pixelStride + ", rowStride=" + rowStride);
                    
                    bitmap = Bitmap.createBitmap(
                            width + rowPadding / pixelStride,
                            height,
                            Bitmap.Config.ARGB_8888
                    );
                    bitmap.copyPixelsFromBuffer(buffer);
                    
                    LogUtil.d(TAG, "비트맵 생성 성공: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                    
                    // 크기가 너무 큰 경우 리사이징
                    if (bitmap.getWidth() > Constants.SCREENSHOT_MAX_WIDTH) {
                        LogUtil.d(TAG, "비트맵 리사이징 시작");
                        bitmap = ImageUtil.resizeBitmap(
                                bitmap,
                                Constants.SCREENSHOT_MAX_WIDTH,
                                height * Constants.SCREENSHOT_MAX_WIDTH / width,
                                true
                        );
                        LogUtil.d(TAG, "비트맵 리사이징 완료: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                    }
                    
                    // 스크린샷 저장
                    final Bitmap finalBitmap = bitmap;
                    final File screenshotFile = StorageUtil.saveScreenshot(bitmap);
                    
                    if (screenshotFile != null) {
                        LogUtil.d(TAG, "스크린샷 저장 성공: " + screenshotFile.getAbsolutePath());
                        mHandler.post(() -> callback.onSuccess(finalBitmap, screenshotFile));
                    } else {
                        LogUtil.e(TAG, "스크린샷 저장 실패");
                        mHandler.post(() -> callback.onFailure("스크린샷 저장에 실패했습니다"));
                    }
                } catch (Exception e) {
                    LogUtil.e(TAG, "스크린샷 처리 중 오류 발생: " + e.getMessage(), e);
                    mHandler.post(() -> callback.onFailure("스크린샷 처리 중 오류 발생: " + e.getMessage()));
                } finally {
                    if (image != null) {
                        image.close();
                    }
                    
                    // 리소스 정리
                    cleanupScreenCapture();
                }
            }, mHandler);
            
            // 약간의 지연 후 이미지 캡처 (화면이 완전히 준비되도록)
            mHandler.postDelayed(() -> {
                if (mImageReader == null) {
                    LogUtil.e(TAG, "이미지 리더가 초기화되지 않음");
                    callback.onFailure("이미지 리더가 초기화되지 않았습니다");
                    return;
                }
                
                LogUtil.d(TAG, "이미지 캡처 대기 중...");
                
                // 이미지가 없으면 타임아웃 처리
                mHandler.postDelayed(() -> {
                    if (mImageReader != null) {
                        LogUtil.w(TAG, "스크린샷 캡처 타임아웃");
                        callback.onFailure("스크린샷 캡처 타임아웃");
                        cleanupScreenCapture();
                    }
                }, 3000);
            }, 100);
            
        } catch (Exception e) {
            LogUtil.e(TAG, "스크린샷 촬영 중 오류 발생: " + e.getMessage(), e);
            callback.onFailure("스크린샷 촬영 중 오류 발생: " + e.getMessage());
            cleanupScreenCapture();
        }
    }
    
    /**
     * 스크린샷 캡처 리소스 정리
     */
    private void cleanupScreenCapture() {
        if (mImageReader != null) {
            mImageReader.setOnImageAvailableListener(null, null);
            mImageReader.close();
            mImageReader = null;
        }
    }
    
    /**
     * 모든 리소스 정리
     */
    public void release() {
        cleanupScreenCapture();
        if (mMediaProjectionHandler != null) {
            mMediaProjectionHandler.release();
        }
    }
}