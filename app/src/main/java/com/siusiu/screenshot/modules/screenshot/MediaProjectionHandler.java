package com.siusiu.screenshot.modules.screenshot;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import com.siusiu.screenshot.utils.LogUtil;

/**
 * 미디어 프로젝션 권한 및 설정을 처리하는 클래스
 */
public class MediaProjectionHandler {
    private static final String TAG = "MediaProjectionHandler";
    
    private Context mContext;
    private MediaProjectionManager mProjectionManager;
    private MediaProjection mMediaProjection;
    private VirtualDisplay mVirtualDisplay;
    private int mScreenDensity;
    private int mScreenWidth;
    private int mScreenHeight;
    
    /**
     * 생성자
     * @param context 컨텍스트
     */
    public MediaProjectionHandler(Context context) {
        mContext = context;
        
        // 화면 정보 초기화
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        DisplayMetrics metrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(metrics);
        mScreenDensity = metrics.densityDpi;
        mScreenWidth = metrics.widthPixels;
        mScreenHeight = metrics.heightPixels;
        
        LogUtil.d(TAG, "화면 정보: " + mScreenWidth + "x" + mScreenHeight + ", 밀도: " + mScreenDensity);
        
        // 미디어 프로젝션 매니저 초기화
        mProjectionManager = (MediaProjectionManager) context.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
    }
    
    /**
     * 미디어 프로젝션을 위한 인텐트 생성
     * @return 미디어 프로젝션 요청 인텐트
     */
    public Intent createScreenCaptureIntent() {
        return mProjectionManager.createScreenCaptureIntent();
    }
    
    /**
     * 미디어 프로젝션 결과 처리
     * @param resultCode 결과 코드
     * @param data 인텐트 데이터
     * @return 성공 여부
     */
    public boolean setUpMediaProjection(int resultCode, Intent data) {
        try {
            LogUtil.d(TAG, "미디어 프로젝션 권한 처리 중...");
            
            if (resultCode != Activity.RESULT_OK || data == null) {
                LogUtil.e(TAG, "미디어 프로젝션 권한 거부됨: resultCode=" + resultCode);
                return false;
            }
            
            mMediaProjection = mProjectionManager.getMediaProjection(resultCode, data);
            
            if (mMediaProjection == null) {
                LogUtil.e(TAG, "미디어 프로젝션 객체 생성 실패");
                return false;
            }
            
            LogUtil.d(TAG, "미디어 프로젝션 설정 성공");
            return true;
        } catch (Exception e) {
            LogUtil.e(TAG, "미디어 프로젝션 설정 실패: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * 가상 디스플레이 생성
     * @param name 가상 디스플레이 이름
     * @param surface 표면
     * @return 생성된 가상 디스플레이 또는 null
     */
    public VirtualDisplay createVirtualDisplay(String name, android.view.Surface surface) {
        if (mMediaProjection == null) {
            LogUtil.e(TAG, "미디어 프로젝션이 초기화되지 않았습니다");
            return null;
        }

        // 표면 유효성 검사
        if (surface == null || !surface.isValid()) {
            LogUtil.e(TAG, "유효하지 않은 Surface입니다");
            return null;
        }

        // 기존 가상 디스플레이 해제
        if (mVirtualDisplay != null) {
            try {
                mVirtualDisplay.release();
                mVirtualDisplay = null;
                LogUtil.d(TAG, "기존 가상 디스플레이 해제됨");
            } catch (Exception e) {
                LogUtil.e(TAG, "가상 디스플레이 해제 중 오류: " + e.getMessage(), e);
            }
        }

        try {
            LogUtil.d(TAG, "가상 디스플레이 생성 시도: " + mScreenWidth + "x" + mScreenHeight);

            mVirtualDisplay = mMediaProjection.createVirtualDisplay(
                    name,
                    mScreenWidth, mScreenHeight, mScreenDensity,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    surface, null, null);

            if (mVirtualDisplay == null) {
                LogUtil.e(TAG, "가상 디스플레이 생성 실패: mVirtualDisplay는 null입니다");
                return null;
            }

            LogUtil.d(TAG, "가상 디스플레이 생성 성공");
            return mVirtualDisplay;
        } catch (SecurityException e) {
            LogUtil.e(TAG, "가상 디스플레이 생성 권한 오류: " + e.getMessage(), e);
            return null;
        } catch (Exception e) {
            LogUtil.e(TAG, "가상 디스플레이 생성 중 예외 발생: " + e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * 화면 너비 반환
     */
    public int getScreenWidth() {
        return mScreenWidth;
    }
    
    /**
     * 화면 높이 반환
     */
    public int getScreenHeight() {
        return mScreenHeight;
    }
    
    /**
     * 리소스 정리
     */
    public void release() {
        LogUtil.d(TAG, "미디어 프로젝션 리소스 정리 시작");
        
        if (mVirtualDisplay != null) {
            mVirtualDisplay.release();
            mVirtualDisplay = null;
            LogUtil.d(TAG, "가상 디스플레이 릴리스 완료");
        }
        
        if (mMediaProjection != null) {
            mMediaProjection.stop();
            mMediaProjection = null;
            LogUtil.d(TAG, "미디어 프로젝션 중지 완료");
        }
        
        LogUtil.d(TAG, "미디어 프로젝션 리소스 정리 완료");
    }
}