package com.siusiu.screenshot.utils;

public class Constants {
    // 앱 전역 상수
    public static final String APP_NAME = "ScreenshotOCR";
    public static final String APP_VERSION = "1.0.0";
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

    // 네트워크 관련 상수
    public static final String API_BASE_URL = "https://api.openai.com/v1";
    public static final String DEFAULT_MODEL = "gpt-3.5-turbo";
    public static final int API_TIMEOUT_SECONDS = 30;
    public static final int API_RETRY_COUNT = 3;
    public static final int API_RETRY_DELAY_MS = 1000;

    // 플로팅 버튼 관련 상수
    public static final int FLOATING_BUTTON_SIZE_DP = 60;
    public static final int FLOATING_BUTTON_ALPHA = 180; // 0-255
    public static final int FLOATING_BUTTON_EDGE_PADDING_DP = 16;

    // 서비스 관련 상수
    public static final int NOTIFICATION_ID = 1001;
    public static final String NOTIFICATION_CHANNEL_ID = "screenshot_service_channel";
    public static final String NOTIFICATION_CHANNEL_NAME = "Screenshot Service";

    // Intent 액션 및 키
    public static final String ACTION_START_SERVICE = "com.siusiu.screenshot.START_SERVICE";
    public static final String ACTION_STOP_SERVICE = "com.siusiu.screenshot.STOP_SERVICE";
    public static final String ACTION_TAKE_SCREENSHOT = "com.siusiu.screenshot.TAKE_SCREENSHOT";
    public static final String KEY_MEDIA_PROJECTION_DATA = "media_projection_data";
    public static final String KEY_RESULT_CODE = "result_code";

    // 접근성 서비스 관련 상수
    public static final int INPUT_METHOD_DELAY_MS = 300;
    public static final int MAX_TEXT_LENGTH = 5000;

    // 에러 메시지
    public static final String ERROR_PERMISSION_DENIED = "필요한 권한이 거부되었습니다.";
    public static final String ERROR_SCREENSHOT_FAILED = "스크린샷 촬영에 실패했습니다.";
    public static final String ERROR_OCR_FAILED = "텍스트 인식에 실패했습니다.";
    public static final String ERROR_NETWORK_FAILED = "네트워크 연결에 실패했습니다.";
    public static final String ERROR_INPUT_FAILED = "자동 입력에 실패했습니다.";

    // 설정 키
    public static final String PREF_API_KEY = "api_key";
    public static final String PREF_SERVER_URL = "server_url";
    public static final String PREF_BUTTON_POSITION_X = "button_position_x";
    public static final String PREF_BUTTON_POSITION_Y = "button_position_y";
    public static final String PREF_USE_INTERNAL_STORAGE = "use_internal_storage";
    public static final String PREF_OCR_LANGUAGE = "ocr_language";
    public static final String PREF_FIRST_RUN = "first_run";
    // LLM 관련 상수 추가
    public static final String LLM_SYSTEM_PROMPT =
            "당신은 스크린샷에서 추출한 텍스트를 분석하고 요약하는 도우미입니다. " +
                    "사용자의 화면에서 OCR로 추출된 텍스트를 받아, 다음과 같이 처리해주세요:\n\n" +
                    "1. 추출된 텍스트의 주요 내용을 간결하게 요약해주세요.\n" +
                    "2. 내용에 질문이 있다면 답변해주세요.\n" +
                    "3. 내용이 메시지나 채팅이라면 적절한 응답을 생성해주세요.\n" +
                    "4. 읽기 어렵거나 잘린 부분이 있을 수 있으니 문맥을 파악하여 대응해주세요.\n" +
                    "5. 간결하고 명확하게 응답해주세요. 너무 길거나 상세한 설명은 피해주세요.";

    // 서버 연결 상태 확인 URL
    public static final String API_TEST_URL = "http://125.246.247.248:11434/api/version";
    // OCR 언어 설정
    public static final String OCR_LANGUAGE_KOREAN = "ko";
    public static final String OCR_LANGUAGE_ENGLISH = "en";
    public static final String OCR_LANGUAGE_DEFAULT = OCR_LANGUAGE_KOREAN; // 기본 언어 설정
}