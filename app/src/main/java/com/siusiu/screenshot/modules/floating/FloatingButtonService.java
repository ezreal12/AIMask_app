package com.siusiu.screenshot.modules.floating;

import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.text.TextUtils;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.siusiu.screenshot.MainActivity;
import com.siusiu.screenshot.R;
import com.siusiu.screenshot.modules.input.AutoInputService;
import com.siusiu.screenshot.modules.network.APIClient;
import com.siusiu.screenshot.modules.ocr.TextExtractionUtil;
import com.siusiu.screenshot.modules.screenshot.ScreenshotManager;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import java.io.File;

/**
 * 플로팅 버튼을 화면에 표시하는 서비스
 */
public class FloatingButtonService extends Service implements ButtonLayoutManager.OnButtonClickListener {
    private static final String TAG = "FloatingButtonService";

    // 버튼 레이아웃 관리자
    private ButtonLayoutManager mButtonLayoutManager;

    // 로컬 바인더
    private final IBinder mBinder = new LocalBinder();

    // 스크린샷 버튼 클릭 리스너
    private OnScreenshotRequestListener mScreenshotListener;

    // 자동 입력 서비스 관련 변수
    private AutoInputService mAutoInputService;

    // 메인 스레드 핸들러
    private Handler mMainHandler;

    // API 클라이언트
    private APIClient mApiClient;

    // 스크린샷 매니저
    private ScreenshotManager mScreenshotManager;

    // 텍스트 추출 유틸리티
    private TextExtractionUtil mTextExtractionUtil;

    // 미디어 프로젝션 권한 요청 리스너
    private OnRequestMediaProjectionListener mMediaProjectionListener;

    // 미디어 프로젝션 권한 획득 여부
    private boolean mHasMediaProjectionPermission = false;

    // 서비스 활성 상태 플래그
    private boolean mIsServiceActive = false;

    // 캡처 처리 진행 중 플래그
    private boolean mIsProcessingCapture = false;

    /**
     * 스크린샷 요청 리스너 인터페이스
     */
    public interface OnScreenshotRequestListener {
        void onScreenshotRequested();
    }

    /**
     * 미디어 프로젝션 권한 요청 리스너 인터페이스
     */
    public interface OnRequestMediaProjectionListener {
        void onRequestMediaProjection();
    }

    /**
     * 로컬 바인더 클래스
     */
    public class LocalBinder extends Binder {
        public FloatingButtonService getService() {
            return FloatingButtonService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        LogUtil.d(TAG, "FloatingButtonService 생성됨");

        // 서비스 활성화 플래그 설정
        mIsServiceActive = true;

        // 메인 핸들러 초기화
        mMainHandler = new Handler(Looper.getMainLooper());

        // 버튼 레이아웃 관리자 초기화
        mButtonLayoutManager = new ButtonLayoutManager(this);
        mButtonLayoutManager.setOnButtonClickListener(this);

        // API 클라이언트 초기화
        mApiClient = APIClient.getInstance();

        // 스크린샷 매니저 초기화
        mScreenshotManager = new ScreenshotManager(this);

        // 텍스트 추출 유틸리티 초기화
        mTextExtractionUtil = TextExtractionUtil.getInstance(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        LogUtil.d(TAG, "FloatingButtonService 시작됨");

        // 플로팅 버튼 표시
        mButtonLayoutManager.showButton();

        // 포그라운드 서비스로 실행
        startForeground();

        // 서비스 중단되어도 자동 재시작
        return START_STICKY;
    }

    /**
     * 포그라운드 서비스 시작
     */
    private void startForeground() {
        // 알림 채널 생성 (Android O 이상)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    Constants.NOTIFICATION_CHANNEL_ID,
                    Constants.NOTIFICATION_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("플로팅 버튼 서비스 상태 알림");

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        // 앱으로 돌아가는 인텐트
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // 알림 생성
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
                .setContentTitle("스크린샷 버튼 서비스")
                .setContentText("자동 입력 기능이 활성화되었습니다")
                .setSmallIcon(R.drawable.ic_floating_button)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW);

        // 포그라운드 서비스 타입 설정
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(Constants.NOTIFICATION_ID, builder.build(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION |
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(Constants.NOTIFICATION_ID, builder.build());
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public void onDestroy() {
        LogUtil.d(TAG, "FloatingButtonService 종료됨");

        // 서비스 상태 플래그 업데이트
        mIsServiceActive = false;

        // 진행 중인 캡처 취소
        if (mScreenshotManager != null) {
            mScreenshotManager.cancelCapture();
        }

        // 버튼 정리
        if (mButtonLayoutManager != null) {
            mButtonLayoutManager.cleanup();
            mButtonLayoutManager = null;
        }

        // 스크린샷 매니저 정리
        if (mScreenshotManager != null) {
            mScreenshotManager.release();
            mScreenshotManager = null;
        }

        // 텍스트 추출 유틸리티 정리
        if (mTextExtractionUtil != null) {
            mTextExtractionUtil.cleanup();
            mTextExtractionUtil = null;
        }

        super.onDestroy();
    }

    /**
     * 버튼 클릭 이벤트 처리 (ButtonLayoutManager.OnButtonClickListener 구현)
     */
    @Override
    public void onButtonClick() {
        LogUtil.d(TAG, "Floating button clicked");

        // 버튼 클릭 피드백
        showToast("준비 중...");

        // 미디어 프로젝션 권한이 있는지 확인
        if (!mHasMediaProjectionPermission) {
            LogUtil.d(TAG, "미디어 프로젝션 권한 필요");
            // 미디어 프로젝션 권한 요청
            if (mMediaProjectionListener != null) {
                showToast("화면 캡처 권한이 필요합니다");
                mMediaProjectionListener.onRequestMediaProjection();
            } else {
                showToast("화면 캡처 권한을 요청할 수 없습니다");
                LogUtil.e(TAG, "미디어 프로젝션 권한 리스너가 설정되지 않음");
            }
            return;
        }

        // 권한이 있으면 스크린샷 촬영
        mMainHandler.postDelayed(this::captureScreenAndProcess, 100);
    }

    /**
     * 스크린샷 촬영 및 처리
     */
    private void captureScreenAndProcess() {
        // 이미 처리 중인지 확인
        if (mIsProcessingCapture) {
            showToast("이미 처리 중입니다. 잠시만 기다려주세요.");
            return;
        }

        mIsProcessingCapture = true;

        // 스크린샷을 찍기 전에 사용자에게 알림
        showToast("스크린샷 촬영 중...");

        // 스크린샷 촬영
        mScreenshotManager.takeScreenshot(new ScreenshotManager.ScreenshotCallback() {
            @Override
            public void onSuccess(Bitmap screenshot, File screenshotFile) {
                LogUtil.d(TAG, "스크린샷 촬영 성공: " + screenshotFile.getAbsolutePath());

                if (screenshot == null || !isServiceRunning()) {
                    mIsProcessingCapture = false;
                    return;
                }

                showToast("OCR 처리 중...");

                // OCR 처리
                mTextExtractionUtil.extractTextFromImage(screenshot, new TextExtractionUtil.TextExtractionCallback() {
                    @Override
                    public void onTextExtracted(String extractedText) {
                        if (!isServiceRunning()) {
                            mIsProcessingCapture = false;
                            return;
                        }

                        if (extractedText.isEmpty()) {
                            showToast("추출된 텍스트가 없습니다");
                            LogUtil.w(TAG, "추출된 텍스트가 없습니다");
                            mIsProcessingCapture = false;
                            return;
                        }

                        LogUtil.d(TAG, "텍스트 추출 성공: " + extractedText.substring(0, Math.min(100, extractedText.length())) + "...");
                        showToast("LLM 처리 중...");

                        // 네트워크 연결 확인
                        if (!isNetworkAvailable()) {
                            showToast("네트워크 연결이 없습니다. 인터넷 연결을 확인하세요.");
                            mIsProcessingCapture = false;
                            return;
                        }

                        // LLM 처리
                        processWithLLM(extractedText);
                    }

                    @Override
                    public void onExtractionFailed(String errorMessage) {
                        LogUtil.e(TAG, "텍스트 추출 실패: " + errorMessage);
                        showToast("텍스트 추출 실패: " + errorMessage);
                        mIsProcessingCapture = false;
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                LogUtil.e(TAG, "스크린샷 촬영 실패: " + errorMessage);
                showToast("스크린샷 촬영 실패: " + errorMessage);
                mIsProcessingCapture = false;
            }
        });
    }

    /**
     * 네트워크 연결 상태 확인
     */
    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network network = connectivityManager.getActiveNetwork();
                if (network != null) {
                    NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
                    return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
                }
            } else {
                NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
                return activeNetworkInfo != null && activeNetworkInfo.isConnected();
            }
        }
        return false;
    }

    /**
     * 서비스 실행 상태 확인
     */
    private boolean isServiceRunning() {
        return mIsServiceActive;
    }

    /**
     * LLM으로 텍스트 처리
     * @param extractedText 추출된 텍스트
     */
    private void processWithLLM(String extractedText) {
        // 자동 입력 서비스 인스턴스 얻기
        mAutoInputService = AutoInputService.getInstance();

        // 자동 입력 서비스 실행 중인지 확인
        if (mAutoInputService == null || !mAutoInputService.isRunning()) {
            showToast("자동 입력 서비스가 실행 중이 아닙니다");
            LogUtil.e(TAG, "자동 입력 서비스가 실행 중이 아닙니다");
            mIsProcessingCapture = false;
            return;
        }

        // API 클라이언트가 초기화되지 않았으면 초기화
        if (mApiClient == null) {
            mApiClient = APIClient.getInstance();
        }

        // LLM API 호출
        showToast("내용 분석 중...");
        LogUtil.d(TAG, "LLM 요청 전송 중...");

        mApiClient.processExtractedText(extractedText, new APIClient.APICallback() {
            @Override
            public void onSuccess(String response) {
                LogUtil.d(TAG, "사용자 연기 응답 수신: " + response);

                if (!isServiceRunning()) {
                    mIsProcessingCapture = false;
                    return;
                }

                // 응답 텍스트를 자동 입력 서비스에 전달
                showToast("페르소나 기반 답변 생성 완료");

                mAutoInputService.inputText(response, new AutoInputService.AutoInputCallback() {
                    @Override
                    public void onInputSuccess(String text) {
                        showToast("내 페르소나 스타일로 답변이 입력되었습니다");
                        LogUtil.d(TAG, "자동 입력 성공: " + text);
                        mIsProcessingCapture = false;
                    }

                    @Override
                    public void onInputFailure(String errorMessage) {
                        showToast("입력 실패: " + errorMessage);
                        LogUtil.e(TAG, "자동 입력 실패: " + errorMessage);
                        mIsProcessingCapture = false;
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                showToast("답변 생성 오류: " + errorMessage);
                LogUtil.e(TAG, "LLM API 오류: " + errorMessage);

                // 오류 발생 시 스크린샷 리스너로 폴백
                if (mScreenshotListener != null && isServiceRunning()) {
                    mMainHandler.post(() -> {
                        mScreenshotListener.onScreenshotRequested();
                    });
                }

                mIsProcessingCapture = false;
            }
        });
    }

    /**
     * 토스트 메시지 표시
     */
    private void showToast(String message) {
        mMainHandler.post(() -> {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }

    /**
     * 스크린샷 요청 리스너 설정
     * @param listener 리스너
     */
    public void setOnScreenshotRequestListener(OnScreenshotRequestListener listener) {
        mScreenshotListener = listener;
    }

    /**
     * 미디어 프로젝션 권한 요청 리스너 설정
     * @param listener 리스너
     */
    public void setOnRequestMediaProjectionListener(OnRequestMediaProjectionListener listener) {
        mMediaProjectionListener = listener;
    }

    /**
     * 미디어 프로젝션 권한 결과 처리
     * @param resultCode 결과 코드
     * @param data 인텐트 데이터
     * @return 성공 여부
     */
    public boolean handleMediaProjectionResult(int resultCode, Intent data) {
        boolean result = mScreenshotManager.handlePermissionResult(resultCode, data);

        if (result) {
            // 권한 획득 성공 표시
            mHasMediaProjectionPermission = true;
            LogUtil.d(TAG, "미디어 프로젝션 권한 획득 성공");
            showToast("화면 캡처 권한 획득 성공");

            // 권한 획득 성공 시 스크린샷 촬영
            mMainHandler.postDelayed(this::captureScreenAndProcess, 500);
        } else {
            mHasMediaProjectionPermission = false;
            showToast("미디어 프로젝션 권한을 얻지 못했습니다");
            LogUtil.e(TAG, "미디어 프로젝션 권한 획득 실패");
        }

        return result;
    }

    /**
     * 미디어 프로젝션 요청 인텐트 생성
     * @return 인텐트
     */
    public Intent createScreenCaptureIntent() {
        return mScreenshotManager.createScreenCaptureIntent();
    }

    /**
     * 버튼 표시
     */
    public void showButton() {
        if (mButtonLayoutManager != null) {
            mButtonLayoutManager.showButton();
        }
    }

    /**
     * 버튼 숨기기
     */
    public void hideButton() {
        if (mButtonLayoutManager != null) {
            mButtonLayoutManager.hideButton();
        }
    }

    /**
     * 버튼 위치 설정
     * @param x X 좌표
     * @param y Y 좌표
     */
    public void setButtonPosition(int x, int y) {
        if (mButtonLayoutManager != null) {
            mButtonLayoutManager.setButtonPosition(x, y);
        }
    }
}