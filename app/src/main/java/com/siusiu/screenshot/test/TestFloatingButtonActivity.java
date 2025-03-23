package com.siusiu.screenshot.test;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.siusiu.screenshot.R;
import com.siusiu.screenshot.modules.floating.FloatingButtonService;
import com.siusiu.screenshot.utils.LogUtil;

/**
 * 플로팅 버튼 테스트 액티비티
 */
public class TestFloatingButtonActivity extends AppCompatActivity
        implements FloatingButtonService.OnScreenshotRequestListener {
    private static final String TAG = "TestFloatingButton";
    private static final int OVERLAY_PERMISSION_REQUEST_CODE = 1000;

    // 뷰 요소
    private Button btnCheckPermission;
    private Button btnRequestPermission;
    private Button btnStartService;
    private Button btnStopService;
    private Button btnShowButton;
    private Button btnHideButton;
    private TextView tvStatus;

    // 서비스 관련
    private FloatingButtonService mFloatingButtonService;
    private boolean mIsBound = false;

    // 오버레이 권한 콜백 (ActivityResultContracts 사용)
    private ActivityResultLauncher<Intent> overlayPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> checkRequiredPermissions()
    );

    /**
     * 서비스 연결을 관리하는 ServiceConnection 구현
     */
    private ServiceConnection mServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            FloatingButtonService.LocalBinder binder =
                    (FloatingButtonService.LocalBinder) service;
            mFloatingButtonService = binder.getService();
            mFloatingButtonService.setOnScreenshotRequestListener(TestFloatingButtonActivity.this);
            mIsBound = true;

            updateUIState();
            LogUtil.d(TAG, "Service connected");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            mFloatingButtonService = null;
            mIsBound = false;

            updateUIState();
            LogUtil.d(TAG, "Service disconnected");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_floating_button);

        // 뷰 초기화
        initViews();

        // 권한 확인
        checkRequiredPermissions();
    }

    /**
     * 뷰 초기화
     */
    private void initViews() {
        btnCheckPermission = findViewById(R.id.btnCheckPermission);
        btnRequestPermission = findViewById(R.id.btnRequestPermission);
        btnStartService = findViewById(R.id.btnStartService);
        btnStopService = findViewById(R.id.btnStopService);
        btnShowButton = findViewById(R.id.btnShowButton);
        btnHideButton = findViewById(R.id.btnHideButton);
        tvStatus = findViewById(R.id.tvStatus);

        // 버튼 클릭 리스너 설정
        btnCheckPermission.setOnClickListener(v -> checkRequiredPermissions());
        btnRequestPermission.setOnClickListener(v -> requestOverlayPermission());
        btnStartService.setOnClickListener(v -> startFloatingButtonService());
        btnStopService.setOnClickListener(v -> stopFloatingButtonService());
        btnShowButton.setOnClickListener(v -> showFloatingButton());
        btnHideButton.setOnClickListener(v -> hideFloatingButton());
    }

    /**
     * 필요한 권한 확인
     */
    private void checkRequiredPermissions() {
        boolean hasOverlayPermission = checkOverlayPermission();

        if (hasOverlayPermission) {
            tvStatus.setText("화면 오버레이 권한: 허용됨");
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            btnRequestPermission.setEnabled(false);
            btnStartService.setEnabled(true);
        } else {
            tvStatus.setText("화면 오버레이 권한: 거부됨");
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            btnRequestPermission.setEnabled(true);
            btnStartService.setEnabled(false);
        }

        // 서비스 연결 상태에 따라 UI 업데이트
        updateUIState();
    }

    /**
     * 오버레이 권한 확인
     * @return 권한 부여 여부
     */
    private boolean checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    /**
     * 오버레이 권한 요청
     */
    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            overlayPermissionLauncher.launch(intent);
        }
    }

    /**
     * UI 상태 업데이트
     */
    private void updateUIState() {
        if (mIsBound && mFloatingButtonService != null) {
            btnShowButton.setEnabled(true);
            btnHideButton.setEnabled(true);
            btnStopService.setEnabled(true);
        } else {
            btnShowButton.setEnabled(false);
            btnHideButton.setEnabled(false);

            // 오버레이 권한이 있을 때만 서비스 시작 버튼 활성화
            btnStopService.setEnabled(false);
            btnStartService.setEnabled(checkOverlayPermission());
        }
    }

    /**
     * 플로팅 버튼 서비스 시작
     */
    private void startFloatingButtonService() {
        Intent intent = new Intent(this, FloatingButtonService.class);
        startService(intent);
        bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);

        Toast.makeText(this, "서비스 시작됨", Toast.LENGTH_SHORT).show();
    }

    /**
     * 플로팅 버튼 서비스 종료
     */
    private void stopFloatingButtonService() {
        if (mIsBound) {
            unbindService(mServiceConnection);
            mIsBound = false;
        }

        Intent intent = new Intent(this, FloatingButtonService.class);
        stopService(intent);

        mFloatingButtonService = null;
        updateUIState();

        Toast.makeText(this, "서비스 종료됨", Toast.LENGTH_SHORT).show();
    }

    /**
     * 플로팅 버튼 표시
     */
    private void showFloatingButton() {
        if (mIsBound && mFloatingButtonService != null) {
            mFloatingButtonService.showButton();
            Toast.makeText(this, "버튼 표시됨", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 플로팅 버튼 숨기기
     */
    private void hideFloatingButton() {
        if (mIsBound && mFloatingButtonService != null) {
            mFloatingButtonService.hideButton();
            Toast.makeText(this, "버튼 숨겨짐", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * OnScreenshotRequestListener 인터페이스 구현
     */
    @Override
    public void onScreenshotRequested() {
        runOnUiThread(() -> {
            Toast.makeText(this, "스크린샷 요청됨! 여기서 캡처 로직 구현", Toast.LENGTH_LONG).show();
            LogUtil.d(TAG, "Screenshot requested");
        });
    }

    @Override
    protected void onDestroy() {
        // 서비스 연결 해제
        if (mIsBound) {
            unbindService(mServiceConnection);
            mIsBound = false;
        }

        super.onDestroy();
    }
}