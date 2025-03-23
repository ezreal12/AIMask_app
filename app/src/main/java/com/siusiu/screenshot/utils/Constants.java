/*
 * 1. Constants.java - 앱 전체에서 사용되는 상수 정의
 */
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
}