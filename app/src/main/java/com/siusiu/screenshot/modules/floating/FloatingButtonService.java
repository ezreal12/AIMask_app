package com.siusiu.screenshot.modules.floating;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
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
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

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

    // 테스트 입력 텍스트
    private static final String TEST_PROMPT = "다음 텍스트를 최대한 간결하게 요약해주세요: " +
            "오늘 회의에서는 신규 프로젝트의 진행 상황을 검토했습니다. 개발팀은 기본 기능 구현을 완료했으나 " +
            "몇 가지 UI 개선이 필요하다고 보고했습니다. 마케팅팀은 출시 일정이 다음 달로 예정되어 있으며, " +
            "프로모션 준비가 진행 중이라고 밝혔습니다. 모든 부서는 예산 내에서 작업을 진행하고 있으며, " +
            "다음 회의는 2주 후로 예정되어 있습니다.";

    /**
     * 스크린샷 요청 리스너 인터페이스
     */
    public interface OnScreenshotRequestListener {
        void onScreenshotRequested();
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

        // 메인 핸들러 초기화
        mMainHandler = new Handler(Looper.getMainLooper());

        // 버튼 레이아웃 관리자 초기화
        mButtonLayoutManager = new ButtonLayoutManager(this);
        mButtonLayoutManager.setOnButtonClickListener(this);

        // API 클라이언트 초기화
        mApiClient = APIClient.getInstance();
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
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW);

        // Android 12 (API 31) 이상에서는 foregroundServiceType 지정
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }

        startForeground(Constants.NOTIFICATION_ID, builder.build());
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public void onDestroy() {
        LogUtil.d(TAG, "FloatingButtonService 종료됨");

        // 버튼 정리
        if (mButtonLayoutManager != null) {
            mButtonLayoutManager.cleanup();
            mButtonLayoutManager = null;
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
        showToast("LLM 요청 처리 중...");

        // 약간의 지연 후 LLM 요청 처리 실행 (포커스 회복 위해)
        mMainHandler.postDelayed(() -> {
            processLlmRequest();
        }, 100); // 짧은 지연으로 UI 스레드 처리 완료 대기
    }

    /**
     * LLM 요청 처리 및 자동 입력 실행
     */
    private void processLlmRequest() {
        // 자동 입력 서비스 인스턴스 얻기
        mAutoInputService = AutoInputService.getInstance();

        // 자동 입력 서비스 실행 중인지 확인
        if (mAutoInputService == null || !mAutoInputService.isRunning()) {
            showToast("자동 입력 서비스가 실행 중이 아닙니다");
            LogUtil.e(TAG, "자동 입력 서비스가 실행 중이 아닙니다");

            // 스크린샷 리스너가 설정되어 있으면 대체 동작으로 스크린샷 요청
            if (mScreenshotListener != null) {
                mScreenshotListener.onScreenshotRequested();
                showToast("자동 입력 서비스가 실행 중이 아니어서 스크린샷 모드로 전환됩니다");
            }
            return;
        }

        // API 클라이언트가 초기화되지 않았으면 초기화
        if (mApiClient == null) {
            mApiClient = APIClient.getInstance();
        }

        // LLM API 호출
        showToast("LLM 요청 전송 중...");
        LogUtil.d(TAG, "LLM 요청 전송: " + TEST_PROMPT);

        mApiClient.processExtractedText(TEST_PROMPT, new APIClient.APICallback() {
            @Override
            public void onSuccess(String response) {
                LogUtil.d(TAG, "LLM 응답 수신: " + response);

                // 응답 텍스트를 자동 입력 서비스에 전달
                mAutoInputService.inputText(response, new AutoInputService.AutoInputCallback() {
                    @Override
                    public void onInputSuccess(String text) {
                        showToast("AI 응답이 입력되었습니다");
                        LogUtil.d(TAG, "자동 입력 성공: " + text);
                    }

                    @Override
                    public void onInputFailure(String errorMessage) {
                        showToast("입력 실패: " + errorMessage);
                        LogUtil.e(TAG, "자동 입력 실패: " + errorMessage);
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                showToast("LLM API 오류: " + errorMessage);
                LogUtil.e(TAG, "LLM API 오류: " + errorMessage);

                // 오류 발생 시 스크린샷 리스너로 폴백
                if (mScreenshotListener != null) {
                    mMainHandler.post(() -> {
                        mScreenshotListener.onScreenshotRequested();
                    });
                }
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