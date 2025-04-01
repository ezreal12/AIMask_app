// 파일 경로: app/src/main/java/com/siusiu/screenshot/MainActivity.java
package com.siusiu.screenshot;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.components.BuildConfig;
import com.siusiu.screenshot.modules.floating.FloatingButtonService;
import com.siusiu.screenshot.modules.input.AutoInputService;
import com.siusiu.screenshot.modules.persona.repo.UserPersonaRepository;
import com.siusiu.screenshot.modules.persona.ui.UserPersonaSetupActivity;
import com.siusiu.screenshot.test.TestAutoInputActivity;
import com.siusiu.screenshot.test.TestFloatingButtonActivity;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.ImageUtil;
import com.siusiu.screenshot.utils.LogUtil;
import com.siusiu.screenshot.utils.StorageUtil;

/**
 * 앱의 메인 액티비티
 * 앱의 진입점 및 메인 인터페이스 제공
 */
public class MainActivity extends AppCompatActivity implements FloatingButtonService.OnRequestMediaProjectionListener {
    private static final String TAG = "MainActivity";
    private static final int MEDIA_PROJECTION_REQUEST_CODE = 1000;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 1001;
    private static final int REQUEST_OVERLAY_PERMISSION = 1002;

    // 디버그 모드에서만 표시되는 테스트 버튼
    private Button btnTestAutoInput;
    private Button btnTestFloatingButton;
    private Button btnStartService;

    // 서비스 관련 변수
    private FloatingButtonService mFloatingButtonService;
    private boolean mIsBound = false;
    private boolean mServiceStarted = false;  // 서비스 시작 여부 추적

    // 페르소나 리포지토리
    private UserPersonaRepository mPersonaRepository;

    // 미디어 프로젝션 결과 처리기
    private ActivityResultLauncher<Intent> mMediaProjectionLauncher;

    // 페르소나 설정 진행 중 여부 플래그
    private boolean mIsPersonaSetupInProgress = false;

    // 알림 권한 요청을 위한 ActivityResultLauncher
    private final ActivityResultLauncher<String> requestNotificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    LogUtil.d(TAG, "알림 권한이 승인되었습니다");
                    initializeApp();
                } else {
                    LogUtil.d(TAG, "알림 권한이 거부되었습니다");
                    showNotificationPermissionDialog();
                }
            });

    /**
     * 서비스 연결을 관리하는 ServiceConnection 구현
     */
    private ServiceConnection mServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            LogUtil.d(TAG, "FloatingButtonService 연결됨");

            FloatingButtonService.LocalBinder binder =
                    (FloatingButtonService.LocalBinder) service;
            mFloatingButtonService = binder.getService();

            // 중요: 미디어 프로젝션 리스너 설정
            mFloatingButtonService.setOnRequestMediaProjectionListener(MainActivity.this);
            mIsBound = true;

            Toast.makeText(MainActivity.this,
                    "플로팅 버튼 서비스가 연결되었습니다", Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            LogUtil.d(TAG, "FloatingButtonService 연결 해제됨");
            mFloatingButtonService = null;
            mIsBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        LogUtil.i(TAG, "MainActivity 생성됨");

        // 유틸리티 초기화
        initializeUtils();

        // 뷰 초기화
        initViews();

        // 디버그 모드에 따른 테스트 버튼 표시 여부 설정
        setupDebugFeatures();

        // 미디어 프로젝션 결과 처리기 등록
        registerMediaProjectionLauncher();

        // 페르소나 리포지토리 초기화
        mPersonaRepository = new UserPersonaRepository(this);

        // 사용자 페르소나 확인
        checkUserPersona();

        // 권한 확인 및 초기화
        checkAndRequestPermissions();
    }

    /**
     * 사용자 페르소나 확인
     */
    private void checkUserPersona() {
        mPersonaRepository.hasPersona(hasPersona -> {
            // UI 스레드에서 결과 처리
            runOnUiThread(() -> {
                if (!hasPersona && !mIsPersonaSetupInProgress) {
                    // 페르소나가 없고 설정 중이 아니면 설정 화면으로 이동
                    LogUtil.d(TAG, "페르소나가 없어 설정 화면으로 이동합니다");
                    Toast.makeText(MainActivity.this,
                            "사용자 페르소나 설정이 필요합니다", Toast.LENGTH_LONG).show();
                    mIsPersonaSetupInProgress = true;
                    UserPersonaSetupActivity.start(MainActivity.this);
                } else if (hasPersona) {
                    // 페르소나가 있으면 기본 시작 로직
                    LogUtil.d(TAG, "페르소나가 있습니다. 서비스 시작을 확인합니다");
                    mIsPersonaSetupInProgress = false;
                    checkAndStartService();
                }
            });
        });
    }

    /**
     * 유틸리티 초기화
     */
    private void initializeUtils() {
        // LogUtil 초기화
        LogUtil.setLogLevel(Constants.DEFAULT_LOG_LEVEL);

        // ImageUtil 초기화
        ImageUtil.init(getApplicationContext());

        // StorageUtil 초기화
        StorageUtil.init(getApplicationContext());
    }

    /**
     * 뷰 초기화
     */
    private void initViews() {
        // 테스트 버튼 초기화
        btnTestAutoInput = findViewById(R.id.btnTestAutoInput);
        btnTestFloatingButton = findViewById(R.id.btnTestFloatingButton);
        btnStartService = findViewById(R.id.btnStartService);

        // 서비스 시작 버튼 설정
        if (btnStartService != null) {
            btnStartService.setOnClickListener(v -> startFloatingButtonService());
        }
    }

    /**
     * 미디어 프로젝션 결과 처리기 등록
     */
    private void registerMediaProjectionLauncher() {
        mMediaProjectionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        LogUtil.d(TAG, "미디어 프로젝션 권한 획득 성공");
                        if (mFloatingButtonService != null) {
                            mFloatingButtonService.handleMediaProjectionResult(result.getResultCode(), result.getData());
                        } else {
                            LogUtil.e(TAG, "FloatingButtonService가 null입니다 - 서비스를 재시작해주세요");
                            Toast.makeText(this, "서비스가 연결되지 않았습니다. 앱을 재시작해주세요.", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        LogUtil.e(TAG, "미디어 프로젝션 권한 획득 실패");
                        Toast.makeText(this, "화면 캡처 권한이 거부되었습니다", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * 플로팅 버튼 서비스 필요한 권한 확인 및 시작
     */
    private void checkAndStartService() {
        // 접근성 서비스 실행 여부 확인
        boolean isAutoInputServiceEnabled = AutoInputService.isServiceEnabled(this);

        if (!isAutoInputServiceEnabled) {
            Toast.makeText(this, "자동 입력 서비스를 활성화해주세요", Toast.LENGTH_LONG).show();
            openAccessibilitySettings();
            return;
        }

        // 오버레이 권한 확인
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "화면 오버레이 권한이 필요합니다", Toast.LENGTH_LONG).show();
            openOverlaySettings();
            return;
        }

        // 저장소 권한 확인
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    100);
            return;
        }

        // 모든 권한이 있으면 서비스 시작
        startFloatingButtonService();
    }

    /**
     * 접근성 설정 화면 열기
     */
    private void openAccessibilitySettings() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        startActivity(intent);
    }

    /**
     * 오버레이 설정 화면 열기
     */
    private void openOverlaySettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
        startActivity(intent);
    }

    /**
     * 플로팅 버튼 서비스 시작
     */
    private void startFloatingButtonService() {
        LogUtil.d(TAG, "플로팅 버튼 서비스 시작 시도");

        // 서비스가 이미 바인딩되어 있는지 확인
        if (mIsBound && mFloatingButtonService != null) {
            LogUtil.d(TAG, "서비스가 이미 바인딩되어 있습니다");
            Toast.makeText(this, "서비스가 이미 실행 중입니다", Toast.LENGTH_SHORT).show();
            return;
        }

        // 서비스 시작
        Intent intent = new Intent(this, FloatingButtonService.class);

        // 서비스가 아직 시작되지 않았으면 시작
        if (!mServiceStarted) {
            LogUtil.d(TAG, "서비스 시작");
            startService(intent);
            mServiceStarted = true;
        }

        // 서비스 바인딩
        LogUtil.d(TAG, "서비스 바인딩 시도");
        boolean bindSuccess = bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);

        if (bindSuccess) {
            LogUtil.d(TAG, "서비스 바인딩 성공");
            Toast.makeText(this, "플로팅 버튼 서비스 바인딩 중...", Toast.LENGTH_SHORT).show();
        } else {
            LogUtil.e(TAG, "서비스 바인딩 실패");
            Toast.makeText(this, "서비스 바인딩에 실패했습니다", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 디버그 모드 기능 설정
     */
    private void setupDebugFeatures() {
        // 디버그 모드에서만 테스트 버튼 표시
        if (Constants.DEBUG_MODE) {
            // 자동 입력 테스트 버튼 설정
            btnTestAutoInput.setVisibility(View.VISIBLE);
            btnTestAutoInput.setOnClickListener(v -> {
                LogUtil.d(TAG, "자동 입력 테스트 화면으로 이동");
                Intent intent = new Intent(MainActivity.this, TestAutoInputActivity.class);
                startActivity(intent);
            });

            // 플로팅 버튼 테스트 버튼 설정
            btnTestFloatingButton.setVisibility(View.VISIBLE);
            btnTestFloatingButton.setOnClickListener(v -> {
                LogUtil.d(TAG, "플로팅 버튼 테스트 화면으로 이동");
                Intent intent = new Intent(MainActivity.this, TestFloatingButtonActivity.class);
                startActivity(intent);
            });
        } else {
            btnTestAutoInput.setVisibility(View.GONE);
            btnTestFloatingButton.setVisibility(View.GONE);
        }
    }

    /**
     * 미디어 프로젝션 권한 요청 (OnRequestMediaProjectionListener 구현)
     */
    @Override
    public void onRequestMediaProjection() {
        LogUtil.d(TAG, "미디어 프로젝션 권한 요청");

        if (mFloatingButtonService == null) {
            LogUtil.e(TAG, "FloatingButtonService가 바인딩되지 않았습니다");
            Toast.makeText(this, "서비스가 연결되지 않았습니다. 서비스를 다시 시작해주세요.", Toast.LENGTH_SHORT).show();

            // 서비스 재연결 시도
            startFloatingButtonService();
            return;
        }

        // 미디어 프로젝션 매니저 초기화
        MediaProjectionManager projectionManager =
                (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);

        // 미디어 프로젝션 요청 인텐트
        Intent intent = projectionManager.createScreenCaptureIntent();

        // 결과 처리기로 권한 요청
        mMediaProjectionLauncher.launch(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        LogUtil.d(TAG, "MainActivity 화면에 표시됨");

        // 액티비티가 재개될 때 서비스 연결 상태 확인
        if (mServiceStarted && !mIsBound) {
            LogUtil.d(TAG, "서비스가 시작되었지만 바인딩되지 않음 - 재바인딩 시도");
            Intent intent = new Intent(this, FloatingButtonService.class);
            bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);
        }

        // 페르소나 설정 활동이 완료되었는지 확인
        if (mIsPersonaSetupInProgress) {
            mPersonaRepository.hasPersona(hasPersona -> {
                if (hasPersona) {
                    // 페르소나 설정이 완료된 경우
                    LogUtil.d(TAG, "페르소나 설정이 완료되었습니다");
                    mIsPersonaSetupInProgress = false;
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this,
                                "페르소나 설정이 완료되었습니다. 서비스를 시작합니다.", Toast.LENGTH_SHORT).show();
                        checkAndStartService();
                    });
                } else {
                    // 페르소나가 여전히 없는 경우 - 아마도 사용자가 설정을 완료하지 않음
                    LogUtil.d(TAG, "페르소나 설정이 완료되지 않았습니다");
                    // 다시 확인하지 않도록 플래그를 유지
                }
            });
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        LogUtil.d(TAG, "MainActivity 일시 중지됨");
    }

    @Override
    protected void onDestroy() {
        LogUtil.d(TAG, "MainActivity 종료됨");

        // 서비스 연결 해제
        if (mIsBound) {
            LogUtil.d(TAG, "서비스 바인딩 해제");
            unbindService(mServiceConnection);
            mIsBound = false;
        }

        super.onDestroy();
    }

    private void checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13 이상에서는 알림 권한 필요
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    showNotificationPermissionDialog();
                } else {
                    requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
                return;
            }
        }

        // 알림 권한이 있거나 Android 13 미만인 경우 앱 초기화 진행
        initializeApp();
    }

    private void showNotificationPermissionDialog() {
        new AlertDialog.Builder(this)
                .setTitle("알림 권한 필요")
                .setMessage("앱의 정상적인 동작을 위해서는 알림 권한이 필요합니다. 설정에서 알림 권한을 활성화해주세요.")
                .setPositiveButton("설정", (dialog, which) -> {
                    Intent intent = new Intent();
                    intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    Uri uri = Uri.fromParts("package", getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                })
                .setNegativeButton("취소", (dialog, which) -> {
                    dialog.dismiss();
                    showPermissionRequiredToast();
                })
                .setCancelable(false)
                .show();
    }

    private void showPermissionRequiredToast() {
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "permission_required",
                    "권한 알림",
                    NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        androidx.core.app.NotificationCompat.Builder builder =
                new androidx.core.app.NotificationCompat.Builder(this, "permission_required")
                        .setSmallIcon(R.drawable.ic_floating_button)
                        .setContentTitle("권한 필요")
                        .setContentText("앱 사용을 위해 알림 권한이 필요합니다. 설정에서 권한을 활성화해주세요.")
                        .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true);

        notificationManager.notify(REQUEST_NOTIFICATION_PERMISSION, builder.build());
    }

    private void initializeApp() {
        // 서비스 시작 버튼 리스너 설정
        btnStartService.setOnClickListener(v -> startFloatingButtonService());

        // 테스트 버튼 설정
        if (BuildConfig.DEBUG) {
            btnTestFloatingButton.setVisibility(View.VISIBLE);
            btnTestFloatingButton.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, TestFloatingButtonActivity.class);
                startActivity(intent);
            });
        } else {
            btnTestFloatingButton.setVisibility(View.GONE);
        }

        // 오버레이 권한 확인
        checkOverlayPermission();
    }

    private void checkOverlayPermission() {
        // 오버레이 권한 확인
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "화면 오버레이 권한이 필요합니다", Toast.LENGTH_LONG).show();
            openOverlaySettings();
        }
    }
}