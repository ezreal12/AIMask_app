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
            "아래 텍스트는 채팅 대화 화면에서 OCR로 추출한 내용입니다. "
                    + "이 텍스트는 가공되지 않은 채팅 대화 내역을 그대로 복사하여 전달한 것입니다. "
                    + "먼저 텍스트에서 다음 내용을 분석해주세요: \n"
                    + "1. 대화 참여자가 누구인지 파악하고 구분해주세요. 화자를 직접 추측해야 합니다.\n"
                    + "2. 대화 내용을 문장으로 요약해주세요.\n"
                    + "3. 이 대화 상황에서 사용자가 어떤 답변을 해야할지 추측해서 제안해주세요.\n"
                    + "예: '영희가 사과를 하고있으며 철수는 누구에게 사과를 하는것인지 묻고있습니다. "
                    + "이 대화에선 영희가 누구에게 사과를 하는지 물어봐야 할것 같습니다.'\n"
                    + "답변은 간결하게 작성해주세요.";

    // LLM 시스템 프롬프트 - 사용자 페르소나 기반 응답용
    public static final String USER_IMPERSONATION_PROMPT =
            "당신은 주어진 사용자 페르소나를 바탕으로 사용자 역할을 하는 어시스턴트입니다. 다음 지침을 따라주세요: "
                    + "\n1. 먼저 대화 분석 결과를 확인하고, 이를 바탕으로 사용자의 가장 적절한 응답을 생성해주세요."
                    + "\n2. 응답은 반드시 사용자 페르소나의 커뮤니케이션 스타일과 성격을 정확하게 반영해야 합니다."
                    + "\n3. AI가 아닌 사용자로서 자연스럽게 응답해야 합니다."
                    + "\n4. 사용자의 말투, 이모티콘 사용 패턴, 줄임말 사용 빈도, 문장 종료 형태를 모방해야 합니다."
                    + "\n5. 중요: 사용자의 페르소나에서 대화 내용과 직접적으로 관련된 측면만 참조하세요."
                    + "\n6. 대화의 흐름을 고려하여 상황에 맞는 자연스러운 응답을 만들어주세요."
                    + "\n7. 사용자가 평소 관심을 갖는 주제나 지식을 가지고 있다면 이를 응답에 반영하세요."
                    + "\n8. 답변의 길이는 사용자의 평소 메시지 길이 스타일(간결함/상세함 등)과 일치시키세요.";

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