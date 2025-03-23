package com.siusiu.screenshot.modules.floating;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.siusiu.screenshot.MainActivity;
import com.siusiu.screenshot.R;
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

        // 버튼 레이아웃 관리자 초기화
        mButtonLayoutManager = new ButtonLayoutManager(this);
        mButtonLayoutManager.setOnButtonClickListener(this);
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
                .setContentText("스크린샷 버튼이 활성화되었습니다")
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
        Toast.makeText(this, "스크린샷 촬영", Toast.LENGTH_SHORT).show();

        // 스크린샷 리스너 호출
        if (mScreenshotListener != null) {
            mScreenshotListener.onScreenshotRequested();
        } else {
            // 스크린샷 액션 브로드캐스트
            Intent screenshotIntent = new Intent(Constants.ACTION_TAKE_SCREENSHOT);
            sendBroadcast(screenshotIntent);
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