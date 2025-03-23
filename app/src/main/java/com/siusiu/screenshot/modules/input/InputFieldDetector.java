package com.siusiu.screenshot.modules.input;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.EditText;

import com.siusiu.screenshot.utils.LogUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 접근성 서비스를 통해 현재 포커스된 입력 필드를 감지하고 관리하는 클래스
 */
public class InputFieldDetector {
    private static final String TAG = "InputFieldDetector";

    // 입력 필드로 인식할 클래스 이름 목록
    private static final List<String> INPUT_FIELD_CLASSES = new ArrayList<String>() {{
        add("android.widget.EditText");
        add("android.widget.AutoCompleteTextView");
        add("android.widget.MultiAutoCompleteTextView");
        add("android.widget.TextInputEditText");
        add("androidx.appcompat.widget.AppCompatEditText");
        add("com.google.android.material.textfield.TextInputEditText");
        // 웹뷰 관련
        add("android.webkit.WebView");
        // 메시징 앱에서 흔히 사용하는 커스텀 입력 필드
        add("com.whatsapp.conversation.conversationrow.message.MessageTextView");
        add("com.facebook.messenger.input.InputView");
        add("com.twitter.composer.ComposerEditText");
        add("com.slack.input.ComposerEditText");
    }};

    // 입력 필드로 취급하지 않을 패키지 이름 필터
    private static final List<String> PACKAGE_BLACKLIST = new ArrayList<String>() {{
        add("com.android.systemui");
        add("com.android.launcher");
    }};

    // 입력 필드 후보군 형태로 감지된 노드를 저장
    private AccessibilityNodeInfo mLastDetectedInputNode;
    private String mLastDetectedInputText;
    private long mLastDetectedTimestamp;
    private String mLastDetectedPackageName;

    // 싱글톤 인스턴스
    private static InputFieldDetector sInstance;

    // 입력 필드 감지 리스너
    private OnInputFieldListener mListener;

    // 메인 스레드 핸들러
    private Handler mMainHandler;

    /**
     * 입력 필드 감지 콜백 인터페이스
     */
    public interface OnInputFieldListener {
        /**
         * 입력 필드가 감지되었을 때 호출
         * @param nodeInfo 감지된 입력 필드의 노드 정보
         * @param currentText 현재 입력 필드에 입력된 텍스트
         */
        void onInputFieldDetected(AccessibilityNodeInfo nodeInfo, String currentText);

        /**
         * 입력 필드 포커스가 해제되었을 때 호출
         */
        void onInputFieldLost();
    }

    /**
     * 싱글톤 인스턴스 가져오기
     */
    public static InputFieldDetector getInstance() {
        if (sInstance == null) {
            sInstance = new InputFieldDetector();
        }
        return sInstance;
    }

    /**
     * 생성자 (private, 싱글톤)
     */
    private InputFieldDetector() {
        mLastDetectedInputNode = null;
        mLastDetectedInputText = "";
        mLastDetectedTimestamp = 0;
        mMainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * 입력 필드 감지 리스너 설정
     * @param listener 리스너 인스턴스
     */
    public void setInputFieldListener(OnInputFieldListener listener) {
        mListener = listener;
    }

    /**
     * 접근성 이벤트 처리
     * @param service 접근성 서비스 인스턴스
     * @param event 접근성 이벤트
     */
    public void processAccessibilityEvent(AccessibilityService service, AccessibilityEvent event) {
        if (event == null || service == null) {
            return;
        }

        // 이벤트 소스 패키지가 블랙리스트에 있는지 확인
        String packageName = event.getPackageName() != null ? event.getPackageName().toString() : "";
        if (isPackageBlacklisted(packageName)) {
            return;
        }

        switch (event.getEventType()) {
            case AccessibilityEvent.TYPE_VIEW_FOCUSED:
            case AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED:
            case AccessibilityEvent.TYPE_VIEW_CLICKED:
            case AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED:
            case AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED:
                // 현재 패키지 이름 저장
                if (event.getPackageName() != null) {
                    mLastDetectedPackageName = event.getPackageName().toString();
                }

                // 루트 노드로부터 시작해서 입력 필드 검색
                AccessibilityNodeInfo rootNode = service.getRootInActiveWindow();
                if (rootNode != null) {
                    findAndProcessInputField(rootNode);
                    rootNode.recycle();
                }
                break;
        }
    }

    /**
     * 노드 트리에서 입력 필드 찾기
     * @param node 검색 시작 노드
     */
    private void findAndProcessInputField(AccessibilityNodeInfo node) {
        if (node == null) return;

        // 현재 노드가 입력 필드인지 확인
        if (isInputField(node)) {
            processInputNode(node);
            return;
        }

        // 자식 노드 검색
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo childNode = node.getChild(i);
            if (childNode != null) {
                findAndProcessInputField(childNode);
                childNode.recycle();
            }
        }
    }

    /**
     * 노드가 입력 필드인지 확인
     * @param node 확인할 노드
     * @return 입력 필드 여부
     */
    private boolean isInputField(AccessibilityNodeInfo node) {
        if (node == null) {
            return false;
        }

        // 편집 가능한지 확인
        if (node.isEditable()) {
            return true;
        }

        // 클래스 이름 확인
        CharSequence className = node.getClassName();
        if (className != null) {
            String classNameStr = className.toString();
            for (String inputClass : INPUT_FIELD_CLASSES) {
                if (classNameStr.equals(inputClass)) {
                    return true;
                }
            }
        }

        // 컨텐트 설명이 포함된 입력 힌트가 있는지 확인
        CharSequence contentDesc = node.getContentDescription();
        if (contentDesc != null && contentDesc.toString().toLowerCase().contains("input")) {
            return true;
        }

        return false;
    }

    /**
     * 감지된 입력 노드 처리
     * @param node 입력 노드
     */
    private void processInputNode(AccessibilityNodeInfo node) {
        if (node == null) {
            return;
        }

        // 포커스 확인
        boolean isFocused = node.isFocused();

        // 현재 텍스트 추출
        CharSequence text = node.getText();
        String currentText = text != null ? text.toString() : "";

        // 새로운 입력 필드이거나 텍스트가 변경되었을 때만 리스너 호출
        boolean isNewNode = (mLastDetectedInputNode == null ||
                !areNodesEqual(mLastDetectedInputNode, node));
        boolean isTextChanged = !TextUtils.equals(mLastDetectedInputText, currentText);

        // 포커스된 필드 또는 새로운 편집 가능 필드 감지
        if ((isFocused || node.isEditable()) && (isNewNode || isTextChanged)) {
            LogUtil.d(TAG, "입력 필드 감지: " +
                    (node.getClassName() != null ? node.getClassName() : "Unknown") +
                    ", Text: " + (currentText.length() > 20 ?
                    currentText.substring(0, 20) + "..." : currentText));

            // 이전 노드 재활용
            if (mLastDetectedInputNode != null) {
                mLastDetectedInputNode.recycle();
            }

            // 새 노드 저장
            mLastDetectedInputNode = AccessibilityNodeInfo.obtain(node);
            mLastDetectedInputText = currentText;
            mLastDetectedTimestamp = System.currentTimeMillis();

            // 리스너 호출
            if (mListener != null) {
                mListener.onInputFieldDetected(node, currentText);
            }
        }
    }

    /**
     * 두 접근성 노드가 같은지 비교
     * @param node1 첫 번째 노드
     * @param node2 두 번째 노드
     * @return 동일 여부
     */
    private boolean areNodesEqual(AccessibilityNodeInfo node1, AccessibilityNodeInfo node2) {
        if (node1 == null || node2 == null) {
            return false;
        }

        // 해시코드 비교
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return node1.hashCode() == node2.hashCode();
        }

        // 하위 버전에서는 기본 속성을 비교
        boolean sameClass = TextUtils.equals(node1.getClassName(), node2.getClassName());
        boolean samePackage = TextUtils.equals(node1.getPackageName(), node2.getPackageName());
        boolean sameId = TextUtils.equals(node1.getViewIdResourceName(), node2.getViewIdResourceName());

        return sameClass && samePackage && sameId;
    }

    /**
     * 패키지가 블랙리스트에 포함되어 있는지 확인
     * @param packageName 확인할 패키지 이름
     * @return 블랙리스트 포함 여부
     */
    private boolean isPackageBlacklisted(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }

        for (String blacklistedPackage : PACKAGE_BLACKLIST) {
            if (packageName.startsWith(blacklistedPackage)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 마지막으로 감지된 입력 필드에 텍스트 입력 전 포커스 확보 시도
     * @param text 입력할 텍스트
     * @return 성공 여부
     */
    public boolean insertTextIntoField(String text) {
        if (mLastDetectedInputNode == null || text == null) {
            LogUtil.e(TAG, "입력 필드가 없거나 텍스트가 null입니다.");
            return false;
        }

        if (!mLastDetectedInputNode.isEditable()) {
            LogUtil.e(TAG, "현재 필드는 편집 가능하지 않습니다");
            return false;
        }

        // 포커스 확보 시도
        ensureFocus();

        boolean result = false;

        // API 레벨에 따라 다른 메서드 사용
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Bundle arguments = new Bundle();
            arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            result = mLastDetectedInputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments);

            // 실패한 경우 대체 방법 시도
            if (!result) {
                // 텍스트 선택 - ACTION_SELECT_ALL은 API 18(Jelly Bean MR2)부터 사용 가능
                mLastDetectedInputNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS);

                // API 레벨에 따라 다른 방식 사용
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                    // ACTION_SELECT_ALL 상수 값은 0x00020000
                    mLastDetectedInputNode.performAction(0x00020000);
                }

                // 텍스트 설정 재시도
                result = mLastDetectedInputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments);
            }

            if (result) {
                mLastDetectedInputText = text;
                LogUtil.d(TAG, "텍스트 입력 성공: " + (text.length() > 20 ? text.substring(0, 20) + "..." : text));
            } else {
                LogUtil.e(TAG, "텍스트 입력 실패");
            }
        } else {
            LogUtil.e(TAG, "현재 기기는 텍스트 직접 입력을 지원하지 않습니다 (API 레벨 21 미만)");
        }

        return result;
    }

    /**
     * 포커스 확보 시도
     * 플로팅 버튼 클릭 등으로 포커스를 잃었을 때 복구 시도
     */
    private void ensureFocus() {
        if (mLastDetectedInputNode == null) {
            return;
        }

        // 이미 포커스가 있으면 아무 것도 하지 않음
        if (mLastDetectedInputNode.isFocused()) {
            return;
        }

        LogUtil.d(TAG, "포커스 복구 시도 중...");

        // 포커스 액션 수행
        boolean focusResult = mLastDetectedInputNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS);

        if (focusResult) {
            LogUtil.d(TAG, "포커스 복구 성공");
        } else {
            LogUtil.w(TAG, "포커스 복구 실패");
        }
    }

    /**
     * 마지막으로 감지된 입력 필드에 텍스트 추가 (기존 텍스트 뒤에 추가)
     * @param textToAppend 추가할 텍스트
     * @return 성공 여부
     */
    public boolean appendTextToField(String textToAppend) {
        if (mLastDetectedInputNode == null || textToAppend == null) {
            LogUtil.e(TAG, "입력 필드가 없거나 텍스트가 null입니다");
            return false;
        }

        String newText = mLastDetectedInputText + textToAppend;
        return insertTextIntoField(newText);
    }

    /**
     * 현재 감지된 입력 필드 포커스 해제
     * @return 성공 여부
     */
    public boolean clearCurrentInputField() {
        if (mLastDetectedInputNode != null) {
            mLastDetectedInputNode.recycle();
            mLastDetectedInputNode = null;
        }

        mLastDetectedInputText = "";

        if (mListener != null) {
            mListener.onInputFieldLost();
        }

        return true;
    }

    /**
     * 접근성 서비스가 활성화되어 있는지 확인
     * @param context 컨텍스트
     * @param serviceClass 확인할 서비스 클래스
     * @return 활성화 여부
     */
    public static boolean isAccessibilityServiceEnabled(Context context, Class<?> serviceClass) {
        if (context == null || serviceClass == null) {
            return false;
        }

        String expectedServiceName = context.getPackageName() + "/" + serviceClass.getName();
        String enabledServicesSetting = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);

        return enabledServicesSetting != null && enabledServicesSetting.contains(expectedServiceName);
    }

    /**
     * 마지막으로 감지된 입력 필드 정보 가져오기
     * @return 현재 감지된 입력 필드 인스턴스 또는 null
     */
    public AccessibilityNodeInfo getLastDetectedInputNode() {
        if (mLastDetectedInputNode != null) {
            return AccessibilityNodeInfo.obtain(mLastDetectedInputNode);
        }
        return null;
    }

    /**
     * 마지막으로 감지된 입력 필드 텍스트 가져오기
     * @return 마지막으로 감지된 텍스트
     */
    public String getLastDetectedInputText() {
        return mLastDetectedInputText;
    }

    /**
     * 마지막으로 감지된 패키지 이름 가져오기
     * @return 패키지 이름
     */
    public String getLastDetectedPackageName() {
        return mLastDetectedPackageName;
    }

    /**
     * 리소스 정리
     */
    public void cleanup() {
        if (mLastDetectedInputNode != null) {
            mLastDetectedInputNode.recycle();
            mLastDetectedInputNode = null;
        }

        mLastDetectedInputText = "";
        mListener = null;
    }
}