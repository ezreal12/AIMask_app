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
     * 추출된 텍스트 처리
     */
    public void processExtractedText(String extractedText, APICallback callback) {
        // 텍스트가 비어있는 경우 처리하지 않음
        if (extractedText == null || extractedText.trim().isEmpty()) {
            callback.onFailure("텍스트가 비어 있습니다");
            return;
        }

        LogUtil.d(TAG, "추출된 텍스트 처리 시작: " + extractedText.substring(0, Math.min(100, extractedText.length())) + "...");

        mExecutor.execute(() -> {
            try {
                // 1단계: OCR 텍스트 분석 (채팅 분석)
                analyzeOCRText(extractedText, new APICallback() {
                    @Override
                    public void onSuccess(String analysisResult) {
                        LogUtil.d(TAG, "OCR 텍스트 분석 완료: " + analysisResult.substring(0, Math.min(100, analysisResult.length())) + "...");
                        
                        // 2단계: 분석 결과와 페르소나를 바탕으로 사용자 응답 생성
                        generatePersonaBasedResponse(analysisResult, callback);
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        LogUtil.e(TAG, "OCR 텍스트 분석 실패: " + errorMessage);
                        callback.onFailure("텍스트 분석에 실패했습니다: " + errorMessage);
                    }
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "텍스트 처리 중 예외 발생", e);
                callback.onFailure("처리 중 오류 발생: " + e.getMessage());
            }
        });
    }
    
    /**
     * 1단계: OCR 텍스트 분석 (채팅 분석)
     */
    private void analyzeOCRText(String extractedText, APICallback callback) {
        String model = Constants.DEFAULT_LLM_MODEL;
        String systemPrompt = Constants.OCR_ANALYSIS_PROMPT;
        String enhancedPrompt = "다음은 채팅 화면에서 추출한 OCR 텍스트입니다:\n\n" + extractedText;
        
        mOllamaApiService.generateCompletionAsync(
                model,
                enhancedPrompt,
                systemPrompt,
                getDefaultOptions(),
                new OllamaApiService.OllamaApiCallback() {
                    @Override
                    public void onSuccess(String response) {
                        String parsedResponse = parseResponse(response);
                        callback.onSuccess(parsedResponse);
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        callback.onFailure("OCR 분석 요청 실패: " + errorMessage);
                    }
                });
    }
    
    /**
     * 2단계: 분석 결과와 페르소나를 바탕으로 사용자 응답 생성
     */
    private void generatePersonaBasedResponse(String analysisResult, APICallback callback) {
        // 페르소나 로드
        loadUserPersonaIfNeeded(() -> {
            try {
                String model = Constants.DEFAULT_LLM_MODEL;
                String systemPrompt = Constants.USER_IMPERSONATION_PROMPT;
                String enhancedPrompt = "채팅 분석 결과:\n" + analysisResult + "\n\n이 분석 결과를 바탕으로 사용자 페르소나에 맞는 응답을 생성해주세요.";
                
                // 페르소나가 있는 경우 시스템 프롬프트에 추가
                if (mUserPersona != null && mUserPersona.getPersonaSummary() != null && !mUserPersona.getPersonaSummary().isEmpty()) {
                    // 페르소나 정보 추출
                    String personaSummary = mUserPersona.getPersonaSummary();
                    
                    // 최종 시스템 프롬프트 구성
                    String finalSystemPrompt = systemPrompt + "\n\n사용자 페르소나:\n" + personaSummary;
                    
                    LogUtil.d(TAG, "페르소나 기반 응답 생성 요청 준비 완료");
                    
                    // LLM API 호출
                    mOllamaApiService.generateCompletionAsync(
                            model,
                            enhancedPrompt,
                            finalSystemPrompt,
                            getDefaultOptions(),
                            new OllamaApiService.OllamaApiCallback() {
                                @Override
                                public void onSuccess(String response) {
                                    String parsedResponse = parseResponse(response);
                                    LogUtil.d(TAG, "페르소나 기반 응답 생성 완료: " + parsedResponse.substring(0, Math.min(100, parsedResponse.length())) + "...");
                                    callback.onSuccess(parsedResponse);
                                }

                                @Override
                                public void onFailure(String errorMessage) {
                                    LogUtil.e(TAG, "응답 생성 실패: " + errorMessage);
                                    callback.onFailure("응답 생성에 실패했습니다: " + errorMessage);
                                }
                            });
                } else {
                    // 페르소나가 없는 경우 기본 응답 생성
                    LogUtil.w(TAG, "사용자 페르소나가 없습니다. 기본 응답을 생성합니다.");
                    processWithoutPersona(analysisResult, callback);
                }
            } catch (Exception e) {
                LogUtil.e(TAG, "페르소나 기반 응답 생성 중 오류: " + e.getMessage(), e);
                callback.onFailure("응답 생성 중 오류 발생: " + e.getMessage());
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