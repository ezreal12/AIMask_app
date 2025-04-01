package com.siusiu.screenshot.modules.floating;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.ProgressBar;
import android.animation.ObjectAnimator;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

import com.siusiu.screenshot.R;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

/**
 * 플로팅 버튼의 레이아웃과 UI를 관리하는 클래스
 */
public class ButtonLayoutManager {
    private static final String TAG = "ButtonLayoutManager";

    // 컨텍스트
    private Context mContext;

    // 윈도우 매니저 및 레이아웃 파라미터
    private WindowManager mWindowManager;
    private WindowManager.LayoutParams mLayoutParams;

    // 버튼 뷰와 컨테이너
    private View mButtonView;
    private ImageView mButtonIcon;
    
    // 프로그레스 관련 뷰
    private ProgressBar mProgressBar;
    private Drawable mOriginalButtonDrawable;
    private boolean mIsProgressMode = false;

    // 드래그 관련 변수
    private float mTouchStartX;
    private float mTouchStartY;
    private int mStartPositionX;
    private int mStartPositionY;
    private boolean mIsMoving = false;
    private int mTouchSlop;

    // 버튼 클릭 리스너
    private OnButtonClickListener mClickListener;

    /**
     * 버튼 클릭 리스너 인터페이스
     */
    public interface OnButtonClickListener {
        void onButtonClick();
    }

    /**
     * 생성자
     * @param context 컨텍스트
     */
    public ButtonLayoutManager(Context context) {
        mContext = context;
        mWindowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        initLayoutParams();
        createButtonView();
    }

    /**
     * 레이아웃 파라미터 초기화
     */
    private void initLayoutParams() {
        mLayoutParams = new WindowManager.LayoutParams();

        // Android 버전에 따른 타입 설정
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mLayoutParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            mLayoutParams.type = WindowManager.LayoutParams.TYPE_PHONE;
        }

        // 플래그 설정
        mLayoutParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        // 포맷 및 크기, 위치 설정
        mLayoutParams.format = PixelFormat.TRANSLUCENT;
        mLayoutParams.width = WindowManager.LayoutParams.WRAP_CONTENT;
        mLayoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
        mLayoutParams.gravity = Gravity.TOP | Gravity.LEFT;

        // 기본 위치 설정
        int screenWidth = mContext.getResources().getDisplayMetrics().widthPixels;
        mLayoutParams.x = screenWidth - dpToPx(Constants.FLOATING_BUTTON_SIZE_DP + Constants.FLOATING_BUTTON_EDGE_PADDING_DP);
        mLayoutParams.y = dpToPx(100); // 기본 Y 위치
    }

    /**
     * 버튼 뷰 생성
     */
    private void createButtonView() {
        LayoutInflater inflater = LayoutInflater.from(mContext);
        mButtonView = inflater.inflate(R.layout.layout_floating_button, null);
        mButtonIcon = mButtonView.findViewById(R.id.ivFloatingButton);
        
        // 프로그레스바 초기화
        try {
            mProgressBar = mButtonView.findViewById(R.id.progressBar);
            if (mProgressBar == null) {
                LogUtil.w(TAG, "progressBar ID가 레이아웃에 없습니다. 업데이트가 필요할 수 있습니다.");
            } else {
                mProgressBar.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "프로그레스바 초기화 실패: " + e.getMessage());
        }
        
        // 원본 버튼 이미지 저장
        mOriginalButtonDrawable = mButtonIcon.getDrawable();

        // 버튼 이미지 설정
        mButtonIcon.setImageResource(R.drawable.ic_floating_button);

        // 알파 값 설정
        mButtonIcon.setAlpha(Constants.FLOATING_BUTTON_ALPHA / 255f);

        // 터치 리스너 설정
        mButtonView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                // 프로그레스 모드일 때는 터치 이벤트 무시
                if (mIsProgressMode) {
                    return true;
                }
                
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        // 드래그 시작점 저장
                        mTouchStartX = event.getRawX();
                        mTouchStartY = event.getRawY();
                        mStartPositionX = mLayoutParams.x;
                        mStartPositionY = mLayoutParams.y;
                        mIsMoving = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        // 드래그 거리 계산
                        float dx = event.getRawX() - mTouchStartX;
                        float dy = event.getRawY() - mTouchStartY;

                        // 드래그 인식 여부 확인
                        if (!mIsMoving && Math.sqrt(dx * dx + dy * dy) > mTouchSlop) {
                            mIsMoving = true;
                        }

                        // 드래그 중일 때 위치 업데이트
                        if (mIsMoving) {
                            mLayoutParams.x = mStartPositionX + (int) dx;
                            mLayoutParams.y = mStartPositionY + (int) dy;
                            updateButtonPosition();
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        // 드래그 움직임이 적으면 클릭으로 처리
                        if (!mIsMoving) {
                            if (mClickListener != null) {
                                mClickListener.onButtonClick();
                            }
                        }

                        // 화면 가장자리로 스냅
                        snapToEdge();
                        return true;
                }
                return false;
            }
        });
    }

    /**
     * 프로그레스 모드 설정
     * @param showProgress 프로그레스 표시 여부
     */
    public void setProgressMode(boolean showProgress) {
        mIsProgressMode = showProgress;
        
        try {
            if (showProgress) {
                // 버튼 아이콘 숨기고 프로그레스 표시
                if (mButtonIcon != null) {
                    mButtonIcon.setVisibility(View.GONE);
                }
                
                // 프로그레스바가 레이아웃에 있는 경우
                if (mProgressBar != null) {
                    mProgressBar.setVisibility(View.VISIBLE);
                    mProgressBar.setIndeterminate(true);
                } else {
                    // 프로그레스바가 없는 경우 버튼 아이콘을 회전 애니메이션으로 대체
                    mButtonIcon.setVisibility(View.VISIBLE);
                    ObjectAnimator rotation = ObjectAnimator.ofFloat(mButtonIcon, "rotation", 0f, 360f);
                    rotation.setDuration(1500);
                    rotation.setRepeatCount(ObjectAnimator.INFINITE);
                    rotation.setInterpolator(new LinearInterpolator());
                    rotation.start();
                }
            } else {
                // 원래 상태로 복원
                if (mButtonIcon != null) {
                    mButtonIcon.clearAnimation();
                    mButtonIcon.setVisibility(View.VISIBLE);
                    mButtonIcon.setRotation(0);
                }
                
                if (mProgressBar != null) {
                    mProgressBar.setVisibility(View.GONE);
                }
            }
            
            // 레이아웃 업데이트
            if (mButtonView != null && mButtonView.isAttachedToWindow()) {
                updateButtonPosition();
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "프로그레스 모드 변경 중 오류: " + e.getMessage());
        }
    }

    /**
     * 버튼을 화면 가장자리로 스냅
     */
    private void snapToEdge() {
        int screenWidth = mContext.getResources().getDisplayMetrics().widthPixels;
        int halfButtonSize = dpToPx(Constants.FLOATING_BUTTON_SIZE_DP) / 2;

        // X 좌표가 화면 중앙보다 왼쪽이면 왼쪽 가장자리로, 그렇지 않으면 오른쪽 가장자리로 스냅
        if (mLayoutParams.x + halfButtonSize < screenWidth / 2) {
            mLayoutParams.x = dpToPx(Constants.FLOATING_BUTTON_EDGE_PADDING_DP);
        } else {
            mLayoutParams.x = screenWidth - dpToPx(Constants.FLOATING_BUTTON_SIZE_DP + Constants.FLOATING_BUTTON_EDGE_PADDING_DP);
        }

        updateButtonPosition();
        saveButtonPosition();
    }

    /**
     * 버튼 위치 업데이트
     */
    private void updateButtonPosition() {
        if (mButtonView != null && mButtonView.isAttachedToWindow()) {
            try {
                mWindowManager.updateViewLayout(mButtonView, mLayoutParams);
            } catch (IllegalArgumentException e) {
                LogUtil.e(TAG, "Failed to update button position", e);
            }
        }
    }

    /**
     * 버튼 위치 저장 (설정에 저장)
     */
    private void saveButtonPosition() {
        // 구현 예정: SharedPreferences에 버튼 위치 저장
        LogUtil.d(TAG, "Button position saved: x=" + mLayoutParams.x + ", y=" + mLayoutParams.y);
    }

    /**
     * 버튼 표시
     */
    public void showButton() {
        if (mButtonView != null && !mButtonView.isAttachedToWindow()) {
            try {
                mWindowManager.addView(mButtonView, mLayoutParams);
                LogUtil.d(TAG, "Floating button displayed");
            } catch (Exception e) {
                LogUtil.e(TAG, "Failed to display floating button", e);
            }
        }
    }

    /**
     * 버튼 숨기기
     */
    public void hideButton() {
        if (mButtonView != null && mButtonView.isAttachedToWindow()) {
            try {
                mWindowManager.removeView(mButtonView);
                LogUtil.d(TAG, "Floating button hidden");
            } catch (Exception e) {
                LogUtil.e(TAG, "Failed to hide floating button", e);
            }
        }
    }

    /**
     * 버튼 클릭 리스너 설정
     * @param listener 클릭 리스너
     */
    public void setOnButtonClickListener(OnButtonClickListener listener) {
        mClickListener = listener;
    }

    /**
     * 버튼 위치 설정
     * @param x X 좌표
     * @param y Y 좌표
     */
    public void setButtonPosition(int x, int y) {
        mLayoutParams.x = x;
        mLayoutParams.y = y;
        updateButtonPosition();
    }

    /**
     * dp를 픽셀로 변환
     * @param dp DP 값
     * @return 픽셀 값
     */
    private int dpToPx(int dp) {
        float density = mContext.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    /**
     * 정리
     */
    public void cleanup() {
        hideButton();
        mButtonView = null;
        mButtonIcon = null;
        mProgressBar = null;
        mOriginalButtonDrawable = null;
        mContext = null;
    }
}