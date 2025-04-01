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
    public static final String DEFAULT_LLM_MODEL = "gemma3:27b-it-q4_K_M";

    // LLM 시스템 프롬프트 - 스크린샷 OCR 텍스트 분석용
    public static final String OCR_ANALYSIS_PROMPT =
            "채팅 대화에서 추출한 텍스트를 분석해 다음을 수행: "
                    + "1. 먼저, 대화의 핵심 주제를 파악하세요."
                    + "2. 대화의 핵심 주제와 관련 없는 텍스트는 제외하세요."
                    + "3. 대화 요약 "
                    + "4. 적절한 답변 제안. "
                    + "간결하게 답변하세요.";

    // LLM 시스템 프롬프트 - 사용자 페르소나 기반 응답용
    public static final String USER_IMPERSONATION_PROMPT =
            "사용자 페르소나로 응답하는 어시스턴트: "
                    + "1. 대화 분석 결과 기반 적절한 응답 생성 "
                    + "2. 페르소나의 스타일/성격 반영 "
                    + "3. 말투/이모티콘/줄임말 모방 "
                    + "4. 대화 흐름 고려 "
                    + "5. 사용자의 평소 메시지 길이 스타일 유지";

    // LLM 시스템 프롬프트 - 일반 채팅 응답용
    public static final String CHAT_PROMPT =
            "도움을 주는 어시스턴트로 1.관련성 2.간결성 3.자연스러움 4.유용함을 갖춘 응답 제공";

    // LLM 시스템 프롬프트 - 페르소나 분석용
    public static final String PERSONA_ANALYSIS_PROMPT =
            "설문응답과 메시지 예시를 분석해 메시징 스타일/성격 특성 중심의 상세 페르소나 프로필 생성";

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


    // OCR 언어 설정
    public static final String OCR_LANGUAGE_KOREAN = "ko";
    public static final String OCR_LANGUAGE_ENGLISH = "en";
    public static final String OCR_LANGUAGE_DEFAULT = OCR_LANGUAGE_KOREAN; // 기본 언어 설정
}