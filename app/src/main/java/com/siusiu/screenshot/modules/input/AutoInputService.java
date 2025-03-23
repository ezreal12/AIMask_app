package com.siusiu.screenshot.modules.input;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.siusiu.screenshot.MainActivity;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * 접근성 서비스를 확장하여 자동 입력 기능을 제공하는 서비스
 */
public class AutoInputService extends AccessibilityService
        implements InputFieldDetector.OnInputFieldListener {
    private static final String TAG = "AutoInputService";

    // 서비스 상태 플래그
    private boolean mIsServiceRunning = false;

    // 입력 필드 감지기
    private InputFieldDetector mInputFieldDetector;

    // 현재 감지된 입력 필드 정보
    private AccessibilityNodeInfo mCurrentInputField;
    private String mCurrentInputText;

    // 입력 콜백 리스너
    private AutoInputCallback mCallback;

    // 메인 스레드 핸들러
    private Handler mMainHandler;

    // 백그라운드 작업 실행기
    private Executor mExecutor;

    /**
     * 자동 입력 결과 콜백 인터페이스
     */
    public interface AutoInputCallback {
        /**
         * 입력 성공 시 호출
         * @param text 입력한 텍스트
         */
        void onInputSuccess(String text);

        /**
         * 입력 실패 시 호출
         * @param errorMessage 에러 메시지
         */
        void onInputFailure(String errorMessage);
    }

    // 서비스 인스턴스 저장을 위한 정적 참조
    private static AutoInputService sInstance;

    /**
     * 서비스 인스턴스 가져오기
     * @return 서비스 인스턴스 (실행 중이 아니면 null)
     */
    public static AutoInputService getInstance() {
        return sInstance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        LogUtil.d(TAG, "AutoInputService 생성됨");

        sInstance = this;
        mMainHandler = new Handler(Looper.getMainLooper());
        mExecutor = Executors.newSingleThreadExecutor();

        // 입력 필드 감지기 초기화
        mInputFieldDetector = InputFieldDetector.getInstance();
        mInputFieldDetector.setInputFieldListener(this);
    }

    @Override
    public void onDestroy() {
        LogUtil.d(TAG, "AutoInputService 종료됨");

        // 리소스 정리
        if (mInputFieldDetector != null) {
            mInputFieldDetector.cleanup();
        }

        if (mCurrentInputField != null) {
            mCurrentInputField.recycle();
            mCurrentInputField = null;
        }

        mIsServiceRunning = false;
        sInstance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!mIsServiceRunning) {
            return;
        }

        // 이벤트 처리를 입력 필드 감지기에 위임
        mInputFieldDetector.processAccessibilityEvent(this, event);
    }

    @Override
    public void onInterrupt() {
        LogUtil.d(TAG, "AutoInputService 중단됨");
        mIsServiceRunning = false;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        LogUtil.i(TAG, "AutoInputService 연결됨");

        // 서비스 설정
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED |
                AccessibilityEvent.TYPE_VIEW_FOCUSED |
                AccessibilityEvent.TYPE_VIEW_CLICKED |
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED |
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;

        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.notificationTimeout = 100; // 이벤트 처리 간격 (밀리초)
        info.flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS |
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        }

        setServiceInfo(info);
        mIsServiceRunning = true;

        // 포그라운드 서비스로 실행
        startForeground();

        // 서비스 시작 알림
        showToast("자동 입력 서비스가 활성화되었습니다");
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
            channel.setDescription("자동 입력 서비스 상태 알림");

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
                .setContentTitle("자동 입력 서비스")
                .setContentText("자동 입력 서비스가 실행 중입니다")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW);

        // Android 12 (API 31) 이상에서는 FOREGROUND_SERVICE_DATA_SYNC 권한 필요
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        }

        startForeground(Constants.NOTIFICATION_ID, builder.build());
    }

    /**
     * 텍스트를 현재 입력 필드에 자동 입력
     * @param text 입력할 텍스트
     * @param callback 결과 콜백
     */
    public void inputText(final String text, AutoInputCallback callback) {
        mCallback = callback;

        if (text == null || text.isEmpty()) {
            notifyInputFailure("입력할 텍스트가 비어 있습니다");
            return;
        }

        // 현재 감지된 입력 필드가 없지만 InputFieldDetector에 저장된 필드가 있는지 확인
        if (mCurrentInputField == null) {
            AccessibilityNodeInfo savedNode = mInputFieldDetector.getLastDetectedInputNode();
            if (savedNode != null) {
                mCurrentInputField = savedNode;
                mCurrentInputText = mInputFieldDetector.getLastDetectedInputText();
                LogUtil.d(TAG, "저장된 입력 필드 사용");
            } else {
                notifyInputFailure("활성화된 입력 필드가 없습니다");
                return;
            }
        }

        // 백그라운드 작업으로 텍스트 입력 수행
        mExecutor.execute(() -> {
            // 약간의 지연 후 입력 (UI 안정화를 위해)
            try {
                Thread.sleep(Constants.INPUT_METHOD_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // 입력 수행
            final boolean success = mInputFieldDetector.insertTextIntoField(text);

            // UI 스레드에서 결과 알림
            mMainHandler.post(() -> {
                if (success) {
                    showToast("텍스트가 입력되었습니다");
                    if (mCallback != null) {
                        mCallback.onInputSuccess(text);
                    }
                } else {
                    notifyInputFailure("텍스트 입력에 실패했습니다");
                }
            });
        });
    }

    /**
     * 텍스트를 현재 입력 필드에 추가 (기존 텍스트 뒤에 추가)
     * @param text 추가할 텍스트
     * @param callback 결과 콜백
     */
    public void appendText(final String text, AutoInputCallback callback) {
        mCallback = callback;

        if (text == null || text.isEmpty()) {
            notifyInputFailure("추가할 텍스트가 비어 있습니다");
            return;
        }

        // 현재 감지된 입력 필드가 없지만 InputFieldDetector에 저장된 필드가 있는지 확인
        if (mCurrentInputField == null) {
            AccessibilityNodeInfo savedNode = mInputFieldDetector.getLastDetectedInputNode();
            if (savedNode != null) {
                mCurrentInputField = savedNode;
                mCurrentInputText = mInputFieldDetector.getLastDetectedInputText();
                LogUtil.d(TAG, "저장된 입력 필드 사용");
            } else {
                notifyInputFailure("활성화된 입력 필드가 없습니다");
                return;
            }
        }

        // 백그라운드 작업으로 텍스트 추가 수행
        mExecutor.execute(() -> {
            // 약간의 지연 후 입력 (UI 안정화를 위해)
            try {
                Thread.sleep(Constants.INPUT_METHOD_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // 입력 수행
            final boolean success = mInputFieldDetector.appendTextToField(text);

            // UI 스레드에서 결과 알림
            mMainHandler.post(() -> {
                if (success) {
                    showToast("텍스트가 추가되었습니다");
                    if (mCallback != null) {
                        mCallback.onInputSuccess(mCurrentInputText + text);
                    }
                } else {
                    notifyInputFailure("텍스트 추가에 실패했습니다");
                }
            });
        });
    }

    /**
     * 서비스가 실행 중인지 확인
     * @return 실행 중 여부
     */
    public boolean isRunning() {
        return mIsServiceRunning;
    }

    /**
     * 현재 입력 필드 정보 가져오기
     * @return 현재 입력 필드에 입력된 텍스트
     */
    public String getCurrentInputText() {
        return mCurrentInputText != null ? mCurrentInputText : "";
    }

    /**
     * 입력 실패 알림
     * @param errorMessage 에러 메시지
     */
    private void notifyInputFailure(String errorMessage) {
        LogUtil.e(TAG, errorMessage);
        showToast(errorMessage);

        if (mCallback != null) {
            mCallback.onInputFailure(errorMessage);
        }
    }

    /**
     * 토스트 메시지 표시
     * @param message 표시할 메시지
     */
    private void showToast(final String message) {
        mMainHandler.post(() -> Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show());
    }

    /**
     * 서비스가 활성화되어 있는지 확인
     * @param context 컨텍스트
     * @return 활성화 여부
     */
    public static boolean isServiceEnabled(Context context) {
        return InputFieldDetector.isAccessibilityServiceEnabled(context, AutoInputService.class);
    }

    /**
     * 입력 필드 감지 콜백 (InputFieldDetector.OnInputFieldListener 구현)
     */
    @Override
    public void onInputFieldDetected(AccessibilityNodeInfo nodeInfo, String currentText) {
        // 이전 필드 정보 해제
        if (mCurrentInputField != null) {
            mCurrentInputField.recycle();
        }

        // 새 필드 정보 저장
        mCurrentInputField = AccessibilityNodeInfo.obtain(nodeInfo);
        mCurrentInputText = currentText;

        LogUtil.d(TAG, "입력 필드 감지됨. 현재 텍스트: " +
                (currentText.length() > 20 ? currentText.substring(0, 20) + "..." : currentText));
    }

    @Override
    public void onInputFieldLost() {
        if (mCurrentInputField != null) {
            mCurrentInputField.recycle();
            mCurrentInputField = null;
        }

        mCurrentInputText = null;
        LogUtil.d(TAG, "입력 필드 포커스 해제됨");
    }
}