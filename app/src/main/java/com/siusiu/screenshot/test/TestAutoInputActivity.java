package com.siusiu.screenshot.test;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.siusiu.screenshot.R;
import com.siusiu.screenshot.modules.input.AutoInputService;
import com.siusiu.screenshot.utils.LogUtil;

public class TestAutoInputActivity extends AppCompatActivity {
    private static final String TAG = "TestAutoInputActivity";

    private EditText etTestInput;
    private Button btnCheckService;
    private Button btnEnableService;
    private Button btnTestAutoInput;
    private TextView tvStatus;

    // 접근성 설정 호출 결과 처리기
    private ActivityResultLauncher<Intent> accessibilitySettingsLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_auto_input);

        // 뷰 초기화
        etTestInput = findViewById(R.id.etTestInput);
        btnCheckService = findViewById(R.id.btnCheckService);
        btnEnableService = findViewById(R.id.btnEnableService);
        btnTestAutoInput = findViewById(R.id.btnTestAutoInput);
        tvStatus = findViewById(R.id.tvStatus);

        // 접근성 설정 실행 결과 처리기 초기화
        accessibilitySettingsLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> updateServiceStatus()
        );

        // 버튼 클릭 이벤트 설정
        btnCheckService.setOnClickListener(v -> updateServiceStatus());

        btnEnableService.setOnClickListener(v -> openAccessibilitySettings());

        btnTestAutoInput.setOnClickListener(v -> testAutoInput());

        // 초기 상태 업데이트
        updateServiceStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateServiceStatus();
    }

    /**
     * 서비스 활성화 상태 업데이트
     */
    private void updateServiceStatus() {
        boolean isServiceEnabled = AutoInputService.isServiceEnabled(this);

        if (isServiceEnabled) {
            tvStatus.setText("자동 입력 서비스 상태: 활성화됨");
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            btnEnableService.setEnabled(false);
            btnTestAutoInput.setEnabled(true);
        } else {
            tvStatus.setText("자동 입력 서비스 상태: 비활성화됨");
            tvStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            btnEnableService.setEnabled(true);
            btnTestAutoInput.setEnabled(false);
        }
    }

    /**
     * 접근성 설정 화면 열기
     */
    private void openAccessibilitySettings() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        accessibilitySettingsLauncher.launch(intent);

        Toast.makeText(this,
                "설정에서 '자동 입력 서비스'를 찾아 활성화해주세요",
                Toast.LENGTH_LONG).show();
    }

    /**
     * 자동 입력 테스트
     */
    private void testAutoInput() {
        // 서비스 인스턴스 가져오기
        AutoInputService service = AutoInputService.getInstance();

        if (service == null || !service.isRunning()) {
            Toast.makeText(this, "자동 입력 서비스가 실행 중이지 않습니다.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 테스트 텍스트 설정
        String testText = "이것은 자동 입력 테스트입니다. " + System.currentTimeMillis();

        // 콜백 리스너
        AutoInputService.AutoInputCallback callback = new AutoInputService.AutoInputCallback() {
            @Override
            public void onInputSuccess(String text) {
                runOnUiThread(() -> {
                    Toast.makeText(TestAutoInputActivity.this,
                            "자동 입력 성공: " + text, Toast.LENGTH_SHORT).show();
                    LogUtil.d(TAG, "자동 입력 성공: " + text);
                });
            }

            @Override
            public void onInputFailure(String errorMessage) {
                runOnUiThread(() -> {
                    Toast.makeText(TestAutoInputActivity.this,
                            "자동 입력 실패: " + errorMessage, Toast.LENGTH_SHORT).show();
                    LogUtil.e(TAG, "자동 입력 실패: " + errorMessage);
                });
            }
        };

        // 실제 테스트 입력 수행
        if (etTestInput.isFocused()) {
            // 현재 앱 내부의 EditText에 포커스가 있으면 서비스를 통해 입력 시도
            service.inputText(testText, callback);

            Toast.makeText(this,
                    "포커스된 필드로 텍스트 입력을 시도합니다",
                    Toast.LENGTH_SHORT).show();
        } else {
            // 다른 앱으로 전환하여 입력 테스트 안내
            Toast.makeText(this,
                    "다른 앱의 입력 필드를 선택한 후 이 화면으로 돌아와서 테스트 버튼을 눌러주세요",
                    Toast.LENGTH_LONG).show();
        }
    }
}