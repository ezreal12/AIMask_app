package com.siusiu.screenshot.modules.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.modules.persona.repo.UserPersonaRepository;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * API 통신을 담당하는 클라이언트 클래스입니다.
 * LLM 서버와의 통신을 처리합니다.
 */
public class APIClient {
    private static final String TAG = "APIClient";

    // 싱글톤 인스턴스
    private static APIClient sInstance;

    // 네트워크 클라이언트
    private final NetworkClient mNetworkClient;

    // Ollama API 서비스
    private final OllamaApiService mOllamaApiService;

    // 백그라운드 스레드 실행기
    private final Executor mExecutor;

    // 사용자 페르소나 정보
    private UserPersona mUserPersona;
    private boolean mIsPersonaLoaded = false;

    /**
     * API 호출 결과 콜백 인터페이스
     */
    public interface APICallback {
        /**
         * API 호출 성공 시 호출
         * @param response 응답 데이터
         */
        void onSuccess(String response);

        /**
         * API 호출 실패 시 호출
         * @param errorMessage 오류 메시지
         */
        void onFailure(String errorMessage);
    }

    /**
     * 싱글톤 인스턴스를 반환합니다.
     */
    public static synchronized APIClient getInstance() {
        if (sInstance == null) {
            sInstance = new APIClient();
        }
        return sInstance;
    }

    /**
     * 생성자
     */
    private APIClient() {
        mNetworkClient = NetworkClient.getInstance();
        mOllamaApiService = OllamaApiService.getInstance();
        mExecutor = Executors.newCachedThreadPool();
    }

    /**
     * OCR로 추출된 텍스트에 대해 사용자 페르소나 기반으로 사용자처럼 응답을 생성합니다.
     *
     * @param extractedText OCR 추출 텍스트 (메시지나 질문)
     * @param callback 결과 콜백
     */
    public void processExtractedText(String extractedText, APICallback callback) {
        mExecutor.execute(() -> {
            try {
                // 페르소나 즉시 로드 (매번 새로 로드하여 최신 상태 유지)
                UserPersonaRepository repository = UserPersonaRepository.getInstanceWithoutContext();
                if (repository == null) {
                    LogUtil.w(TAG, "페르소나 리포지토리를 사용할 수 없습니다. 페르소나 없이 진행합니다.");
                    processWithoutPersona(extractedText, callback);
                    return;
                }
                
                // 동기적으로 페르소나 로드
                UserPersona persona = repository.getPersonaSync();
                if (persona == null) {
                    LogUtil.w(TAG, "페르소나 정보가 없습니다. 페르소나 없이 진행합니다.");
                    processWithoutPersona(extractedText, callback);
                    return;
                }
                
                LogUtil.d(TAG, "로컬에서 페르소나 정보를 로드했습니다.");

                // LLM 요청 구성
                String model = Constants.DEFAULT_LLM_MODEL;

                // 사용자 연기를 위한 시스템 프롬프트 사용
                String systemPrompt = Constants.USER_IMPERSONATION_PROMPT;

                // 페르소나 요약 및 상세 정보
                String personaSummary = persona.getPersonaSummary();
                if (personaSummary == null || personaSummary.isEmpty()) {
                    personaSummary = "일반적인 사용자";
                }

                // 프롬프트 준비 - 추출된 텍스트가 질문/메시지임을 명확히 하기
                String enhancedPrompt = "The following is a message or question that needs a response:\n\n" + extractedText;

                // 페르소나 정보를 OCR 텍스트와 관련성 있게 구성
                StringBuilder personaInfo = new StringBuilder();
                personaInfo.append(personaSummary);
                
                // OCR 텍스트와 관련된 페르소나 정보를 선별하여 추가
                personaInfo.append("\n\n### 기본 정보 ###");
                
                // 인구통계학적 정보는 매우 간결하게만 포함
                if (persona.getAgeGroup() != null && !persona.getAgeGroup().isEmpty()) {
                    personaInfo.append("\n연령대: ").append(persona.getAgeGroup());
                }
                
                if (persona.getOccupation() != null && !persona.getOccupation().isEmpty()) {
                    personaInfo.append("\n직업: ").append(persona.getOccupation());
                }
                
                // 핵심 커뮤니케이션 스타일 정보 추가
                personaInfo.append("\n\n### 커뮤니케이션 스타일 ###");
                
                if (persona.getMessageStyle() != null && !persona.getMessageStyle().isEmpty()) {
                    personaInfo.append("\n메시지 스타일: ").append(persona.getMessageStyle());
                }
                
                if (persona.getFormality() != null && !persona.getFormality().isEmpty()) {
                    personaInfo.append("\n격식 수준: ").append(persona.getFormality());
                }
                
                if (persona.getWritingPatterns() != null && !persona.getWritingPatterns().isEmpty()) {
                    personaInfo.append("\n글쓰기 패턴: ").append(persona.getWritingPatterns());
                }
                
                // 자주 사용하는 구문과 이모티콘
                if (persona.getCommonPhrases() != null && !persona.getCommonPhrases().isEmpty()) {
                    personaInfo.append("\n자주 사용하는 표현: ")
                            .append(String.join(", ", persona.getCommonPhrases()));
                }
                
                if (persona.getFavoriteEmoticons() != null && !persona.getFavoriteEmoticons().isEmpty()) {
                    personaInfo.append("\n선호 이모티콘: ")
                            .append(String.join(" ", persona.getFavoriteEmoticons()));
                }
                
                // 성격 특성 및 관심사는 선별적으로 추가
                personaInfo.append("\n\n### 성격 및 관심사 ###");
                
                if (persona.getPersonalityTraits() != null && !persona.getPersonalityTraits().isEmpty()) {
                    personaInfo.append("\n성격 특성: ").append(persona.getPersonalityTraits());
                }
                
                if (persona.getInterestTopics() != null && !persona.getInterestTopics().isEmpty()) {
                    personaInfo.append("\n관심 주제: ")
                            .append(String.join(", ", persona.getInterestTopics()));
                }
                
                if (persona.getHumorUsage() != null && !persona.getHumorUsage().isEmpty()) {
                    personaInfo.append("\n유머 사용: ").append(persona.getHumorUsage());
                }

                // 최종 시스템 프롬프트 구성
                String finalSystemPrompt = systemPrompt + "\n\nUser Persona:\n" + personaInfo.toString() + 
                        "\n\nNote: Focus only on persona aspects that are relevant to the OCR text content.";

                LogUtil.d(TAG, "LLM 요청 전송 중. 압축된 페르소나 정보 사용.");

                // 비동기 API 호출
                mOllamaApiService.generateCompletionAsync(
                        model,
                        enhancedPrompt,
                        finalSystemPrompt,
                        getDefaultOptions(),
                        new OllamaApiService.OllamaApiCallback() {
                            @Override
                            public void onSuccess(String response) {
                                // 응답 파싱
                                String parsedResponse = parseResponse(response);
                                LogUtil.d(TAG, "LLM 사용자 연기 응답: " + parsedResponse.substring(0, Math.min(100, parsedResponse.length())));
                                callback.onSuccess(parsedResponse);
                            }

                            @Override
                            public void onFailure(String errorMessage) {
                                LogUtil.e(TAG, "LLM 응답 실패: " + errorMessage);
                                callback.onFailure("서버로부터 응답을 받지 못했습니다. 연결을 확인하세요.");
                            }
                        });
            } catch (Exception e) {
                LogUtil.e(TAG, "LLM API 호출 오류: " + e.getMessage(), e);
                callback.onFailure("API 호출 중 오류 발생: " + e.getMessage());
            }
        });
    }
    
    /**
     * 페르소나 없이 요청 처리
     */
    private void processWithoutPersona(String extractedText, APICallback callback) {
        String model = Constants.DEFAULT_LLM_MODEL;
        String systemPrompt = Constants.USER_IMPERSONATION_PROMPT;
        String enhancedPrompt = "The following is a message or question that needs a response:\n\n" + extractedText;
        
        mOllamaApiService.generateCompletionAsync(
                model,
                enhancedPrompt,
                systemPrompt,
                getDefaultOptions(),
                new OllamaApiService.OllamaApiCallback() {
                    @Override
                    public void onSuccess(String response) {
                        callback.onSuccess(parseResponse(response));
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        callback.onFailure("서버로부터 응답을 받지 못했습니다: " + errorMessage);
                    }
                });
    }
    
    /**
     * 기본 LLM 옵션 반환
     */
    private Map<String, Object> getDefaultOptions() {
        Map<String, Object> options = new HashMap<>();
        options.put("temperature", 0.8);  // 약간 더 창의적인 응답을 위해 온도 상향
        options.put("top_p", 0.95);       // 더 다양한 표현 허용
        options.put("max_tokens", 800);   // 응답 길이 적절히 제한
        return options;
    }

    /**
     * 사용자 페르소나를 로드합니다 (필요한 경우).
     * @param onComplete 로드 완료 시 호출할 콜백
     */
    private void loadUserPersonaIfNeeded(Runnable onComplete) {
        if (mIsPersonaLoaded) {
            // 페르소나가 이미 로드되어 있으면 바로 콜백 호출
            onComplete.run();
            return;
        }

        // SharedPreferences 기반 리포지토리 사용
        UserPersonaRepository repository = UserPersonaRepository.getInstanceWithoutContext();

        if (repository != null) {
            repository.getPersona(persona -> {
                mUserPersona = persona;
                mIsPersonaLoaded = true;

                mExecutor.execute(() -> {
                    onComplete.run();
                });
            });
        } else {
            // 리포지토리를 가져올 수 없는 경우
            LogUtil.w(TAG, "페르소나 리포지토리를 가져올 수 없습니다. 페르소나 없이 계속합니다.");
            mIsPersonaLoaded = true;
            onComplete.run();
        }
    }

    /**
     * 챗 형식으로 텍스트를 처리합니다.
     *
     * @param userMessage 사용자 메시지
     * @param callback 결과 콜백
     */
    public void processChatMessage(@NonNull String userMessage, @NonNull APICallback callback) {
        mExecutor.execute(() -> {
            try {
                // 페르소나 로드
                loadUserPersonaIfNeeded(() -> {
                    // 메시지 구성
                    Map<String, Object> userMsg = new HashMap<>();
                    userMsg.put("role", "user");
                    userMsg.put("content", userMessage);

                    Map<String, Object> systemMsg = new HashMap<>();
                    systemMsg.put("role", "system");
                    // 채팅 응답용 시스템 프롬프트 사용
                    systemMsg.put("content", Constants.CHAT_PROMPT);

                    // 메시지 리스트 생성
                    java.util.List<Map<String, Object>> messages = new java.util.ArrayList<>();
                    messages.add(systemMsg);
                    messages.add(userMsg);

                    // 옵션 설정
                    Map<String, Object> options = new HashMap<>();
                    options.put("temperature", 0.7);

                    // 페르소나 요약
                    String personaSummary = (mUserPersona != null) ? mUserPersona.getPersonaSummary() : null;

                    // 요청 빌더 생성 - 로그용
                    LLMRequestBuilder requestBuilder = new LLMRequestBuilder()
                            .setModel(Constants.DEFAULT_LLM_MODEL)
                            .setMessages(messages)
                            .setPersonaSummary(personaSummary);

                    LogUtil.d(TAG, "Chat 요청 준비: " + requestBuilder.buildChatRequest());

                    // 비동기 API 호출
                    mOllamaApiService.generateChatCompletionAsync(
                            Constants.DEFAULT_LLM_MODEL,
                            messages,
                            options,
                            new OllamaApiService.OllamaApiCallback() {
                                @Override
                                public void onSuccess(String response) {
                                    // 응답 파싱
                                    String parsedResponse = parseChatResponse(response);
                                    callback.onSuccess(parsedResponse);
                                }

                                @Override
                                public void onFailure(String errorMessage) {
                                    callback.onFailure(Constants.ERROR_NETWORK_FAILED + ": " + errorMessage);
                                }
                            });
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "Chat API 호출 오류", e);
                callback.onFailure(e.getMessage());
            }
        });
    }
    /**
     * API 응답을 파싱합니다.
     *
     * @param jsonResponse JSON 형식의 응답 문자열
     * @return 파싱된 텍스트 응답
     */
    @NonNull
    private String parseResponse(@NonNull String jsonResponse) {
        try {
            JSONObject responseJson = new JSONObject(jsonResponse);
            if (responseJson.has("response")) {
                return responseJson.getString("response");
            }
            return jsonResponse;
        } catch (JSONException e) {
            LogUtil.e(TAG, "JSON 파싱 오류", e);
            return jsonResponse;
        }
    }

    /**
     * 채팅 API 응답을 파싱합니다.
     *
     * @param jsonResponse JSON 형식의 응답 문자열
     * @return 파싱된 텍스트 응답
     */
    @NonNull
    private String parseChatResponse(@NonNull String jsonResponse) {
        try {
            JSONObject responseJson = new JSONObject(jsonResponse);
            if (responseJson.has("message")) {
                JSONObject messageObj = responseJson.getJSONObject("message");
                if (messageObj.has("content")) {
                    return messageObj.getString("content");
                }
            }
            return jsonResponse;
        } catch (JSONException e) {
            LogUtil.e(TAG, "JSON 파싱 오류", e);
            return jsonResponse;
        }
    }
}