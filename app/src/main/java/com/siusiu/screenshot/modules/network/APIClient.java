// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/network/APIClient.java
package com.siusiu.screenshot.modules.network;

import android.text.TextUtils;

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

    // 시스템 프롬프트
    private static final String SYSTEM_PROMPT =
            "당신은 스크린샷에서 추출한 텍스트를 분석하고 요약하는 도우미입니다. " +
                    "사용자의 화면에서 OCR로 추출된 텍스트를 받아, 다음과 같이 처리해주세요:\n\n" +
                    "1. 추출된 텍스트의 주요 내용을 간결하게 요약해주세요.\n" +
                    "2. 내용에 질문이 있다면 답변해주세요.\n" +
                    "3. 내용이 메시지나 채팅이라면 적절한 응답을 생성해주세요.\n" +
                    "4. 읽기 어렵거나 잘린 부분이 있을 수 있으니 문맥을 파악하여 대응해주세요.\n" +
                    "5. 간결하고 명확하게 응답해주세요. 너무 길거나 상세한 설명은 피해주세요.\n\n" +
                    "추출된 텍스트가 특별한 지시사항 없이 단순한 내용이라면, '이 텍스트는 [주제]에 관한 내용입니다'와 같이 간단히 요약만 해주세요.";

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

    public void processExtractedText(String extractedText, APICallback callback) {
        mExecutor.execute(() -> {
            try {
                // 페르소나 로드
                loadUserPersonaIfNeeded(() -> {
                    // LLM 요청 구성
                    String model = Constants.DEFAULT_LLM_MODEL; // 상수 사용으로 변경
                    String systemPrompt = Constants.LLM_SYSTEM_PROMPT;

                    // 페르소나 요약
                    String personaSummary = (mUserPersona != null) ? mUserPersona.getPersonaSummary() : null;

                    // 요청 빌더 생성
                    LLMRequestBuilder requestBuilder = new LLMRequestBuilder()
                            .setModel(model)
                            .setPrompt(extractedText)
                            .setSystemMessage(systemPrompt)
                            .setPersonaSummary(personaSummary);

                    // 옵션 설정
                    Map<String, Object> options = new HashMap<>();
                    options.put("temperature", 0.7);
                    options.put("top_p", 0.9);
                    options.put("max_tokens", 1000);

                    LogUtil.d(TAG, "LLM 요청 전송 중. 추출된 텍스트: " + extractedText.substring(0, Math.min(1000, extractedText.length())));



                    // 비동기 API 호출
                    mOllamaApiService.generateCompletionAsync(
                            model, // 상수로 수정됨
                            extractedText,
                            systemPrompt,
                            options,
                            new OllamaApiService.OllamaApiCallback() {
                                @Override
                                public void onSuccess(String response) {
                                    // 응답 파싱
                                    String parsedResponse = parseResponse(response);
                                    LogUtil.d(TAG, "LLM 응답 수신: " + parsedResponse.substring(0, Math.min(100, parsedResponse.length())));
                                    callback.onSuccess(parsedResponse);
                                }

                                @Override
                                public void onFailure(String errorMessage) {
                                    LogUtil.e(TAG, "LLM 응답 실패: " + errorMessage);
                                    callback.onFailure("서버로부터 응답을 받지 못했습니다. 연결을 확인하세요.");
                                }
                            });
                });
            } catch (Exception e) {
                LogUtil.e(TAG, "LLM API 호출 오류: " + e.getMessage(), e);
                callback.onFailure("API 호출 중 오류 발생: " + e.getMessage());
            }
        });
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
                    systemMsg.put("content", SYSTEM_PROMPT);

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
                            .setModel(Constants.DEFAULT_LLM_MODEL) // 상수 사용
                            .setMessages(messages)
                            .setPersonaSummary(personaSummary);

                    LogUtil.d(TAG, "Chat 요청 준비: " + requestBuilder.buildChatRequest());

                    // 비동기 API 호출
                    mOllamaApiService.generateChatCompletionAsync(
                            Constants.DEFAULT_LLM_MODEL, // 상수 사용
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