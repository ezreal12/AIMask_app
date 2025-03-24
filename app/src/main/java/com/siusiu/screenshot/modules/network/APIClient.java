package com.siusiu.screenshot.modules.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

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
     * 스크린샷에서 추출한 텍스트를 LLM 서버로 전송합니다.
     *
     * @param extractedText OCR로 추출한 텍스트
     * @param callback 결과 콜백
     */
    public void processExtractedText(@NonNull String extractedText, @NonNull APICallback callback) {
        mExecutor.execute(() -> {
            try {
                // LLM 요청 구성
                String model = "llama3"; // 기본 모델 이름
                String system = SYSTEM_PROMPT;
                
                // 옵션 설정
                Map<String, Object> options = new HashMap<>();
                options.put("temperature", 0.7);
                options.put("top_p", 0.9);
                options.put("max_tokens", 1000);
                
                // API 호출
                String response = mOllamaApiService.generateCompletion(model, extractedText, system, options);
                
                if (response != null) {
                    // 응답 파싱
                    String parsedResponse = parseResponse(response);
                    callback.onSuccess(parsedResponse);
                } else {
                    callback.onFailure(Constants.ERROR_NETWORK_FAILED);
                }
            } catch (Exception e) {
                LogUtil.e(TAG, "LLM API 호출 오류: " + e.getMessage(), e);
                
                // 오류 메시지 생성 (사용자 친화적인 메시지)
                String errorMessage;
                if (e.getMessage() != null && e.getMessage().contains("network security policy")) {
                    errorMessage = "네트워크 보안 정책 오류: HTTP 연결이 허용되지 않습니다. 앱 설정을 확인하세요.";
                } else if (e.getMessage() != null && e.getMessage().contains("Failed to connect")) {
                    errorMessage = "서버 연결 실패: 서버가 실행 중인지 확인하세요.";
                } else {
                    errorMessage = "네트워크 연결에 실패했습니다: " + e.getMessage();
                }
                
                callback.onFailure(errorMessage);
            }
        });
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
                
                // API 호출
                String response = mOllamaApiService.generateChatCompletion("llama3", messages, options);
                
                if (response != null) {
                    // 응답 파싱
                    String parsedResponse = parseChatResponse(response);
                    callback.onSuccess(parsedResponse);
                } else {
                    callback.onFailure(Constants.ERROR_NETWORK_FAILED);
                }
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