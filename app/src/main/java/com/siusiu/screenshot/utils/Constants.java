// 파일 경로: app/src/main/java/com/siusiu/screenshot/utils/Constants.java
package com.siusiu.screenshot.utils;

public class Constants {
    // 앱 전역 상수
    public static final String APP_NAME = "ScreenshotOCR";
    public static final boolean DEBUG_MODE = true; // 개발 단계에서는 true, 출시 시 false로 변경

    // 로깅 관련 상수
    public static final String LOG_TAG = "ScreenshotOCR";
    public static final int LOG_LEVEL_VERBOSE = 0;
    public static final int LOG_LEVEL_DEBUG = 1;
    public static final int LOG_LEVEL_INFO = 2;
    public static final int LOG_LEVEL_WARN = 3;
    public static final int LOG_LEVEL_ERROR = 4;
    public static final int DEFAULT_LOG_LEVEL = LOG_LEVEL_DEBUG;

    // 파일 관련 상수
    public static final String SCREENSHOT_DIR_NAME = "Screenshots";
    public static final String SCREENSHOT_FILE_PREFIX = "screenshot_";
    public static final String SCREENSHOT_FILE_EXTENSION = ".png";
    public static final int SCREENSHOT_QUALITY = 100;
    public static final int SCREENSHOT_MAX_WIDTH = 1080;

    // OCR 관련 상수
    public static final int OCR_IMAGE_MAX_SIZE = 1280;
    public static final float OCR_TEXT_CONFIDENCE_THRESHOLD = 0.65f;


    // LLM 모델 관련 상수
    public static final String DEFAULT_LLM_MODEL = "gemma2:27b-instruct-q6_K";

    // 플로팅 버튼 관련 상수
    public static final int FLOATING_BUTTON_SIZE_DP = 60;
    public static final int FLOATING_BUTTON_ALPHA = 180; // 0-255
    public static final int FLOATING_BUTTON_EDGE_PADDING_DP = 16;

    // 서비스 관련 상수
    public static final int NOTIFICATION_ID = 1001;
    public static final String NOTIFICATION_CHANNEL_ID = "screenshot_service_channel";
    public static final String NOTIFICATION_CHANNEL_NAME = "Screenshot Service";


    // 접근성 서비스 관련 상수
    public static final int INPUT_METHOD_DELAY_MS = 300;
    public static final int MAX_TEXT_LENGTH = 5000;

    // 에러 메시지
    public static final String ERROR_PERMISSION_DENIED = "필요한 권한이 거부되었습니다.";
    public static final String ERROR_SCREENSHOT_FAILED = "스크린샷 촬영에 실패했습니다.";
    public static final String ERROR_OCR_FAILED = "텍스트 인식에 실패했습니다.";
    public static final String ERROR_NETWORK_FAILED = "네트워크 연결에 실패했습니다.";
    public static final String ERROR_INPUT_FAILED = "자동 입력에 실패했습니다.";


    // LLM 관련 상수 추가
    public static final String LLM_SYSTEM_PROMPT =
            "당신은 스크린샷에서 추출한 텍스트를 분석하고 요약하는 도우미입니다. " +
                    "사용자의 화면에서 OCR로 추출된 텍스트를 받아, 다음과 같이 처리해주세요:\n\n" +
                    "1. 추출된 텍스트의 주요 내용을 간결하게 요약해주세요.\n" +
                    "2. 내용에 질문이 있다면 답변해주세요.\n" +
                    "3. 내용이 메시지나 채팅이라면 적절한 응답을 생성해주세요.\n" +
                    "4. 읽기 어렵거나 잘린 부분이 있을 수 있으니 문맥을 파악하여 대응해주세요.\n" +
                    "5. 간결하고 명확하게 응답해주세요. 너무 길거나 상세한 설명은 피해주세요.";


    // OCR 언어 설정
    public static final String OCR_LANGUAGE_KOREAN = "ko";
    public static final String OCR_LANGUAGE_ENGLISH = "en";
    public static final String OCR_LANGUAGE_DEFAULT = OCR_LANGUAGE_KOREAN; // 기본 언어 설정
}