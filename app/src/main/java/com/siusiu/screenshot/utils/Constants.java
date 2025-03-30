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

// ... existing code ...
    // LLM 시스템 프롬프트 - 사용자 페르소나 기반 응답용
    public static final String USER_IMPERSONATION_PROMPT =
            "You will act as the user based on their persona profile when responding to extracted OCR text. Follow these instructions carefully:"
                    + "\n1. Generate a response AS IF YOU ARE THE USER to the OCR extracted text"
                    + "\n2. Your response should perfectly match the user's communication style and personality"
                    + "\n3. Do not reveal you are an AI - respond naturally as the user would"
                    + "\n4. Keep responses appropriate to the context and conversation"
                    + "\n5. Use the user's typical phrases, tone, and formatting style"
                    + "\n6. IMPORTANT: Only reference aspects of the user's persona that are DIRECTLY RELEVANT to the OCR text content"
                    + "\n7. Analyze the OCR text first to determine which aspects of the persona are most relevant to this specific context"
                    + "\n8. If the OCR text is about a topic the user has knowledge or interest in (based on their persona), reflect that in your response"
                    + "\n9. Match the length of your response to the user's typical message length style (concise, detailed, etc.)"
                    + "\n10. If the user's persona contains contradictory information, prioritize the aspects that are most consistent with their overall profile";



    // LLM 시스템 프롬프트 - 스크린샷 OCR 텍스트 분석용
    public static final String OCR_ANALYSIS_PROMPT =
            "You are an assistant that analyzes and summarizes text extracted from screenshots. When given text from OCR:"
                    + "\n1. Summarize the main content concisely"
                    + "\n2. Answer any questions found in the text"
                    + "\n3. Generate appropriate responses if the text is a message or chat"
                    + "\n4. Be clear and brief in your responses"
                    + "\n5. For simple content with no specific instructions, just provide a short summary";

    // LLM 시스템 프롬프트 - 일반 채팅 응답용
    public static final String CHAT_PROMPT =
            "You are a helpful assistant responding to user messages. Your responses should be:"
                    + "\n1. Relevant to the user's query"
                    + "\n2. Concise and to the point"
                    + "\n3. Natural in conversational style"
                    + "\n4. Helpful and informative";

    // LLM 시스템 프롬프트 - 페르소나 분석용
    public static final String PERSONA_ANALYSIS_PROMPT =
            "You are an expert in analyzing user survey responses and example messages to identify "
                    + "messaging styles and personality traits. Analyze the provided information to create "
                    + "a detailed persona profile, focusing on communication patterns and personality characteristics.";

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