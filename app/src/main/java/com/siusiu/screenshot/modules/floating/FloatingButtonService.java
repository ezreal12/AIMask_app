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
import android.animation.ObjectAnimator;
import android.graphics.drawable.Drawable;
import android.widget.ProgressBar;
import android.view.View;
import androidx.core.app.NotificationManagerCompat;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.PackageManagerCompat;
import android.content.pm.PackageManager;

import com.siusiu.screenshot.MainActivity;
import com.siusiu.screenshot.R;
import com.siusiu.screenshot.modules.input.AutoInputService;
import com.siusiu.screenshot.modules.network.APIClient;
import com.siusiu.screenshot.modules.ocr.TextExtractionUtil;
import com.siusiu.screenshot.modules.screenshot.ScreenshotManager;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;
import android.Manifest;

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
    
    // 마지막 캡처 요청 시간
    private long mLastCaptureRequestTime = 0;
    
    // 캡처 요청 제한 시간 (밀리초)
    private static final long CAPTURE_REQUEST_LIMIT_MS = 5000; // 5초
    
    // 알림 매니저
    private NotificationManager mNotificationManager;
    
    // 프로그레스 표시를 위한 알림 빌더
    private NotificationCompat.Builder mProgressNotificationBuilder;

    private static final int STATUS_NOTIFICATION_ID = 3;
    private NotificationCompat.Builder mStatusNotificationBuilder;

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
        
        // 알림 매니저 초기화
        mNotificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        
        // 알림 채널 생성
        createNotificationChannel();
        
        // 상태 알림 빌더 초기화
        initStatusNotification();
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
     * 알림 채널 생성
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    Constants.NOTIFICATION_CHANNEL_ID,
                    Constants.NOTIFICATION_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW);
            serviceChannel.setDescription("플로팅 버튼 서비스 상태 알림");
            
            NotificationChannel progressChannel = new NotificationChannel(
                    "progress_channel",
                    "진행 상태 알림",
                    NotificationManager.IMPORTANCE_LOW);
            progressChannel.setDescription("OCR 및 LLM 처리 진행 상태 알림");
            
            NotificationChannel statusChannel = new NotificationChannel(
                    "status_channel",
                    "상태 메시지",
                    NotificationManager.IMPORTANCE_DEFAULT);
            statusChannel.setDescription("작업 상태 및 오류 메시지");
            
            if (mNotificationManager != null) {
                mNotificationManager.createNotificationChannel(serviceChannel);
                mNotificationManager.createNotificationChannel(progressChannel);
                mNotificationManager.createNotificationChannel(statusChannel);
            }
        }
    }

    /**
     * 상태 알림 초기화
     */
    private void initStatusNotification() {
        // 앱으로 돌아가는 인텐트
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        mStatusNotificationBuilder = new NotificationCompat.Builder(this, "status_channel")
                .setSmallIcon(R.drawable.ic_floating_button)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);
    }

    /**
     * 상태 메시지 표시
     */
    private void showStatusMessage(String title, String message, boolean isError) {
        if (!hasNotificationPermission()) {
            LogUtil.e(TAG, "알림 권한이 없습니다: " + message);
            return;
        }

        if (mStatusNotificationBuilder != null && mNotificationManager != null) {
            mStatusNotificationBuilder
                    .setContentTitle(title)
                    .setContentText(message)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                    .setPriority(isError ? NotificationCompat.PRIORITY_HIGH : NotificationCompat.PRIORITY_DEFAULT)
                    .setCategory(isError ? NotificationCompat.CATEGORY_ERROR : NotificationCompat.CATEGORY_STATUS);

            mNotificationManager.notify(STATUS_NOTIFICATION_ID, mStatusNotificationBuilder.build());
            
            // 에러가 아닌 일반 상태 메시지는 3초 후 자동으로 제거
            if (!isError) {
                mMainHandler.postDelayed(() -> {
                    mNotificationManager.cancel(STATUS_NOTIFICATION_ID);
                }, 3000);
            }
        }
    }

    /**
     * 포그라운드 서비스 시작
     */
    private void startForeground() {
        if (!hasNotificationPermission()) {
            LogUtil.e(TAG, "알림 권한이 없어 포그라운드 서비스를 시작할 수 없습니다");
            stopSelf();
            return;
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
        
        // 진행 상태 알림 빌더 초기화
        mProgressNotificationBuilder = new NotificationCompat.Builder(this, "progress_channel")
                .setContentTitle("처리 중")
                .setContentText("작업 준비 중...")
                .setSmallIcon(R.drawable.ic_floating_button)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setProgress(100, 0, true);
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
     * 서비스 재시작
     */
    private void restartService() {
        LogUtil.d(TAG, "서비스 재시작 중...");
        
        try {
            // 진행 중인 작업 상태 초기화
            mIsProcessingCapture = false;
            
            // 서비스 재시작
            stopSelf();
            Intent intent = new Intent(this, FloatingButtonService.class);
            startService(intent);
            
            // 플로팅 버튼 다시 표시
            if (mButtonLayoutManager != null) {
                mButtonLayoutManager.showButton();
            }
            
            // 캡처 요청 타임스탬프 초기화
            mLastCaptureRequestTime = 0;
            
            showStatusMessage("서비스 재시작", "서비스가 재시작되었습니다", false);
        } catch (Exception e) {
            LogUtil.e(TAG, "서비스 재시작 실패: " + e.getMessage());
            showStatusMessage("오류", "서비스 재시작 실패: " + e.getMessage(), true);
        }
    }

    /**
     * 버튼 클릭 이벤트 처리 (ButtonLayoutManager.OnButtonClickListener 구현)
     */
    @Override
    public void onButtonClick() {
        LogUtil.d(TAG, "Floating button clicked");
        
        // 이미 처리 중인 경우 중복 실행 방지
        if (mIsProcessingCapture) {
            showStatusMessage("처리 중", "이미 처리 중입니다. 잠시만 기다려주세요.", false);
            return;
        }
        
        // 5초 이내 중복 요청 방지
        long currentTime = System.currentTimeMillis();
        if (currentTime - mLastCaptureRequestTime < CAPTURE_REQUEST_LIMIT_MS) {
            showStatusMessage("대기 필요", "잠시 기다려 주세요", false);
            return;
        }
        
        // 타임스탬프 갱신
        mLastCaptureRequestTime = currentTime;

        // 버튼 클릭 피드백
        showStatusMessage("준비 중", "캡처 준비 중입니다...", false);

        // 미디어 프로젝션 권한이 있는지 확인
        if (!mHasMediaProjectionPermission) {
            LogUtil.d(TAG, "미디어 프로젝션 권한 필요");
            // 미디어 프로젝션 권한 요청
            if (mMediaProjectionListener != null) {
                showStatusMessage("권한 필요", "화면 캡처 권한이 필요합니다", true);
                mMediaProjectionListener.onRequestMediaProjection();
            } else {
                showStatusMessage("오류", "화면 캡처 권한을 요청할 수 없습니다", true);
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
            showStatusMessage("오류", "이미 처리 중입니다. 잠시만 기다려주세요.", true);
            return;
        }

        mIsProcessingCapture = true;
        
        // 버튼 UI를 프로그레스 모드로 변경
        updateFloatingButtonToProgressMode(true);
        
        // 진행 상태 알림 표시 (0%)
        updateProgressNotification("스크린샷 촬영 중...", 0);

        // 스크린샷 촬영
        mScreenshotManager.takeScreenshot(new ScreenshotManager.ScreenshotCallback() {
            @Override
            public void onSuccess(Bitmap screenshot, File screenshotFile) {
                LogUtil.d(TAG, "스크린샷 촬영 성공: " + screenshotFile.getAbsolutePath());

                if (screenshot == null || !isServiceRunning()) {
                    mIsProcessingCapture = false;
                    updateFloatingButtonToProgressMode(false);
                    cancelProgressNotification();
                    return;
                }
                
                // 진행 상태 알림 업데이트 (20%)
                updateProgressNotification("OCR 처리 중...", 20);

                // OCR 처리
                mTextExtractionUtil.extractTextFromImage(screenshot, new TextExtractionUtil.TextExtractionCallback() {
                    @Override
                    public void onTextExtracted(String extractedText) {
                        if (!isServiceRunning()) {
                            mIsProcessingCapture = false;
                            updateFloatingButtonToProgressMode(false);
                            cancelProgressNotification();
                            return;
                        }

                        if (extractedText.isEmpty()) {
                            showStatusMessage("오류", "추출된 텍스트가 없습니다", true);
                            LogUtil.w(TAG, "추출된 텍스트가 없습니다");
                            mIsProcessingCapture = false;
                            updateFloatingButtonToProgressMode(false);
                            cancelProgressNotification();
                            return;
                        }

                        LogUtil.d(TAG, "텍스트 추출 성공: " + extractedText);
                        
                        // 진행 상태 알림 업데이트 (40%)
                        updateProgressNotification("LLM 처리 중...", 40);

                        // 네트워크 연결 확인
                        if (!isNetworkAvailable()) {
                            showStatusMessage("오류", "네트워크 연결이 없습니다. 인터넷 연결을 확인하세요.", true);
                            mIsProcessingCapture = false;
                            updateFloatingButtonToProgressMode(false);
                            cancelProgressNotification();
                            return;
                        }

                        // LLM 처리
                        processWithLLM(extractedText);
                    }

                    @Override
                    public void onExtractionFailed(String errorMessage) {
                        LogUtil.e(TAG, "텍스트 추출 실패: " + errorMessage);
                        showStatusMessage("오류", "텍스트 추출 실패: " + errorMessage, true);
                        mIsProcessingCapture = false;
                        updateFloatingButtonToProgressMode(false);
                        cancelProgressNotification();
                        
                        // 오류 발생 시 서비스 재시작
                        restartService();
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                LogUtil.e(TAG, "스크린샷 촬영 실패: " + errorMessage);
                showStatusMessage("오류", "스크린샷 촬영 실패: " + errorMessage, true);
                mIsProcessingCapture = false;
                updateFloatingButtonToProgressMode(false);
                cancelProgressNotification();
                
                // 오류 발생 시 서비스 재시작
                restartService();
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
            showStatusMessage("오류", "자동 입력 서비스가 실행 중이 아닙니다", true);
            LogUtil.e(TAG, "자동 입력 서비스가 실행 중이 아닙니다");
            mIsProcessingCapture = false;
            updateFloatingButtonToProgressMode(false);
            cancelProgressNotification();
            return;
        }

        // API 클라이언트가 초기화되지 않았으면 초기화
        if (mApiClient == null) {
            mApiClient = APIClient.getInstance();
        }

        // LLM API 호출
        // 진행 상태 알림 업데이트 (60%)
        updateProgressNotification("내용 분석 중...", 60);
        LogUtil.d(TAG, "LLM 요청 전송 중...");

        mApiClient.processExtractedText(extractedText, new APIClient.APICallback() {
            @Override
            public void onSuccess(String response) {
                LogUtil.d(TAG, "사용자 연기 응답 수신: " + response);

                if (!isServiceRunning()) {
                    mIsProcessingCapture = false;
                    updateFloatingButtonToProgressMode(false);
                    cancelProgressNotification();
                    return;
                }
                
                // 진행 상태 알림 업데이트 (80%)
                updateProgressNotification("답변 입력 준비 중...", 80);

                // 응답 텍스트를 자동 입력 서비스에 전달
                mAutoInputService.inputText(response, new AutoInputService.AutoInputCallback() {
                    @Override
                    public void onInputSuccess(String text) {
                        // 진행 상태 알림 업데이트 (100% - 완료)
                        updateProgressNotification("답변 입력 완료", 100);
                        showStatusMessage("완료", "내 페르소나 스타일로 답변이 입력되었습니다", false);
                        LogUtil.d(TAG, "자동 입력 성공: " + text);
                        
                        // 진행 상태 초기화 및 UI 원복
                        mMainHandler.postDelayed(() -> {
                            mIsProcessingCapture = false;
                            updateFloatingButtonToProgressMode(false);
                            cancelProgressNotification();
                        }, 1000);
                    }

                    @Override
                    public void onInputFailure(String errorMessage) {
                        showStatusMessage("오류", "입력 실패: " + errorMessage, true);
                        LogUtil.e(TAG, "자동 입력 실패: " + errorMessage);
                        mIsProcessingCapture = false;
                        updateFloatingButtonToProgressMode(false);
                        cancelProgressNotification();
                        
                        // 오류 발생 시 서비스 재시작
                        restartService();
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                showStatusMessage("오류", "답변 생성 오류: " + errorMessage, true);
                LogUtil.e(TAG, "LLM API 오류: " + errorMessage);
                mIsProcessingCapture = false;
                updateFloatingButtonToProgressMode(false);
                cancelProgressNotification();
                
                // 오류 발생 시 서비스 재시작
                restartService();
            }
        });
    }
    
    /**
     * 플로팅 버튼을 프로그레스 모드로 업데이트
     */
    private void updateFloatingButtonToProgressMode(boolean showProgress) {
        if (mButtonLayoutManager != null) {
            mButtonLayoutManager.setProgressMode(showProgress);
        }
    }
    
    /**
     * 진행 상태 알림 업데이트
     */
    private void updateProgressNotification(String status, int progress) {
        if (!hasNotificationPermission()) {
            LogUtil.e(TAG, "알림 권한이 없습니다: " + status);
            return;
        }

        if (mProgressNotificationBuilder != null && mNotificationManager != null) {
            // 진행 상태에 따라 알림 업데이트
            mProgressNotificationBuilder
                    .setContentTitle("처리 중")
                    .setContentText(status)
                    .setProgress(100, progress, progress == 0)
                    .setOngoing(true);
                    
            // 알림 표시
            mNotificationManager.notify(2, mProgressNotificationBuilder.build());
        }
    }
    
    /**
     * 진행 상태 알림 취소
     */
    private void cancelProgressNotification() {
        if (mNotificationManager != null) {
            mNotificationManager.cancel(2);
        }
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
            showStatusMessage("권한 획득", "화면 캡처 권한 획득 성공", false);

            // 권한 획득 성공 시 스크린샷 촬영
            mMainHandler.postDelayed(this::captureScreenAndProcess, 500);
        } else {
            mHasMediaProjectionPermission = false;
            showStatusMessage("오류", "미디어 프로젝션 권한을 얻지 못했습니다", true);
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

    /**
     * 알림 권한 확인
     */
    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }
}