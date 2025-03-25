package com.siusiu.screenshot.modules.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Ollama API 호출을 담당하는 서비스 클래스입니다.
 * /api/generate, /api/chat, /api/create 등 각 엔드포인트별 함수를 제공합니다.
 */
public class OllamaApiService {
    private static final String TAG = "OllamaApiService";
    private static final String BASE_URL = "http://125.246.247.248:11434";

    // 싱글톤 인스턴스
    private static OllamaApiService sInstance;

    private final NetworkClient mNetworkClient;

    /**
     * API 응답 콜백 인터페이스
     */
    public interface OllamaApiCallback {
        void onSuccess(String response);
        void onFailure(String errorMessage);
    }

    /**
     * 싱글톤 인스턴스를 반환합니다.
     */
    public static synchronized OllamaApiService getInstance() {
        if (sInstance == null) {
            sInstance = new OllamaApiService();
        }
        return sInstance;
    }

    /**
     * 생성자
     */
    private OllamaApiService() {
        mNetworkClient = NetworkClient.getInstance();
    }

    /**
     * /api/generate 엔드포인트를 호출하여 텍스트 생성을 수행합니다.
     *
     * @param model    사용할 모델 이름 (예: "llama3.2")
     * @param prompt   모델에 전달할 프롬프트
     * @param system   시스템 메시지
     * @param options  추가 모델 파라미터
     * @param callback 응답 콜백
     */
    public void generateCompletionAsync(
            @NonNull String model,
            @Nullable String prompt,
            @Nullable String system,
            @Nullable Map<String, Object> options,
            @NonNull OllamaApiCallback callback) {

        try {
            String url = BASE_URL + "/api/generate";
            JSONObject requestBody = new JSONObject();

            requestBody.put("model", model);

            if (prompt != null) requestBody.put("prompt", prompt);
            if (system != null) requestBody.put("system", system);
            if (options != null) {
                JSONObject optionsJson = mapToJsonObject(options);
                requestBody.put("options", optionsJson);
            }

            requestBody.put("stream", false);

            LogUtil.d(TAG, "LLM 요청 URL: " + url);
            LogUtil.d(TAG, "LLM 요청 본문: " + requestBody.toString());

            mNetworkClient.postAsync(url, requestBody.toString(), new NetworkClient.NetworkCallback() {
                @Override
                public void onSuccess(String response) {
                    callback.onSuccess(response);
                }

                @Override
                public void onFailure(String errorMessage) {
                    callback.onFailure("텍스트 생성 요청 실패: " + errorMessage);
                }
            });
        } catch (JSONException e) {
            LogUtil.e(TAG, "텍스트 생성 요청 실패: JSON 오류 - " + e.getMessage(), e);
            callback.onFailure("JSON 생성 오류: " + e.getMessage());
        } catch (Exception e) {
            LogUtil.e(TAG, "텍스트 생성 요청 실패 (알 수 없는 오류): " + e.getMessage(), e);
            callback.onFailure("알 수 없는 오류: " + e.getMessage());
        }
    }

    /**
     * /api/chat 엔드포인트를 호출하여 채팅 응답을 생성합니다.
     *
     * @param model    사용할 모델 이름
     * @param messages 채팅 메시지 리스트 (role, content 등 포함)
     * @param options  추가 모델 파라미터
     * @param callback 응답 콜백
     */
    public void generateChatCompletionAsync(
            @NonNull String model,
            @Nullable List<Map<String, Object>> messages,
            @Nullable Map<String, Object> options,
            @NonNull OllamaApiCallback callback) {

        try {
            String url = BASE_URL + "/api/chat";
            JSONObject requestBody = new JSONObject();

            // 필수 파라미터
            requestBody.put("model", model);

            // 선택 파라미터
            if (messages != null) {
                JSONArray messagesJson = new JSONArray();
                for (Map<String, Object> message : messages) {
                    messagesJson.put(mapToJsonObject(message));
                }
                requestBody.put("messages", messagesJson);
            }

            if (options != null) {
                JSONObject optionsJson = mapToJsonObject(options);
                requestBody.put("options", optionsJson);
            }

            // stream 파라미터 (현재 구현에서는 스트리밍 비활성화)
            requestBody.put("stream", false);

            mNetworkClient.postAsync(url, requestBody.toString(), new NetworkClient.NetworkCallback() {
                @Override
                public void onSuccess(String response) {
                    callback.onSuccess(response);
                }

                @Override
                public void onFailure(String errorMessage) {
                    callback.onFailure("채팅 생성 요청 실패: " + errorMessage);
                }
            });
        } catch (JSONException e) {
            LogUtil.e(TAG, "채팅 생성 JSON 오류: " + e.getMessage(), e);
            callback.onFailure("JSON 생성 오류: " + e.getMessage());
        } catch (Exception e) {
            LogUtil.e(TAG, "채팅 생성 요청 실패 (알 수 없는 오류): " + e.getMessage(), e);
            callback.onFailure("알 수 없는 오류: " + e.getMessage());
        }
    }

    /**
     * /api/version 엔드포인트를 호출하여 Ollama 버전 정보를 조회합니다.
     *
     * @param callback 응답 콜백
     */
    public void getVersionAsync(@NonNull OllamaApiCallback callback) {
        String url = BASE_URL + "/api/version";
        mNetworkClient.getAsync(url, new NetworkClient.NetworkCallback() {
            @Override
            public void onSuccess(String response) {
                callback.onSuccess(response);
            }

            @Override
            public void onFailure(String errorMessage) {
                callback.onFailure("버전 정보 조회 실패: " + errorMessage);
            }
        });
    }

    /**
     * /api/tags 엔드포인트를 호출하여 로컬에 존재하는 모델 목록을 가져옵니다.
     *
     * @param callback 응답 콜백
     */
    public void listLocalModelsAsync(@NonNull OllamaApiCallback callback) {
        String url = BASE_URL + "/api/tags";
        mNetworkClient.getAsync(url, new NetworkClient.NetworkCallback() {
            @Override
            public void onSuccess(String response) {
                callback.onSuccess(response);
            }

            @Override
            public void onFailure(String errorMessage) {
                callback.onFailure("모델 목록 조회 실패: " + errorMessage);
            }
        });
    }

    /**
     * Map 객체를 JSONObject로 변환합니다.
     *
     * @param map 변환할 Map 객체
     * @return 변환된 JSONObject
     * @throws JSONException JSON 변환 오류 발생시
     */
    private JSONObject mapToJsonObject(Map<String, Object> map) throws JSONException {
        JSONObject jsonObject = new JSONObject();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            if (value instanceof Map) {
                jsonObject.put(key, mapToJsonObject((Map<String, Object>) value));
            } else if (value instanceof List) {
                jsonObject.put(key, listToJsonArray((List<?>) value));
            } else {
                jsonObject.put(key, value);
            }
        }
        return jsonObject;
    }

    /**
     * List 객체를 JSONArray로 변환합니다.
     *
     * @param list 변환할 List 객체
     * @return 변환된 JSONArray
     * @throws JSONException JSON 변환 오류 발생시
     */
    private JSONArray listToJsonArray(List<?> list) throws JSONException {
        JSONArray jsonArray = new JSONArray();
        for (Object item : list) {
            if (item instanceof Map) {
                jsonArray.put(mapToJsonObject((Map<String, Object>) item));
            } else if (item instanceof List) {
                jsonArray.put(listToJsonArray((List<?>) item));
            } else {
                jsonArray.put(item);
            }
        }
        return jsonArray;
    }

    /**
     * 이 메소드들은 기존 호환성을 위해 유지하지만 더 이상 권장되지 않습니다.
     * 반드시 백그라운드 스레드에서만 호출하세요!
     * 새 코드에서는 Async 메소드를 사용하세요.
     */
    @Deprecated
    @Nullable
    public String generateCompletion(
            @NonNull String model,
            @Nullable String prompt,
            @Nullable String system,
            @Nullable Map<String, Object> options) {

        // 경고: 백그라운드 스레드에서만 호출해야 함
        if (Thread.currentThread() == android.os.Looper.getMainLooper().getThread()) {
            LogUtil.e(TAG, "메인 스레드에서 동기 API 호출이 발생했습니다! 대신 generateCompletionAsync()를 사용하세요.");
            return null;
        }

        try {
            String url = BASE_URL + "/api/generate";
            JSONObject requestBody = new JSONObject();

            requestBody.put("model", model);

            if (prompt != null) requestBody.put("prompt", prompt);
            if (system != null) requestBody.put("system", system);
            if (options != null) {
                JSONObject optionsJson = mapToJsonObject(options);
                requestBody.put("options", optionsJson);
            }

            requestBody.put("stream", false);

            LogUtil.d(TAG, "LLM 요청 URL: " + url);
            LogUtil.d(TAG, "LLM 요청 본문: " + requestBody.toString());

            return mNetworkClient.post(url, requestBody.toString());
        } catch (Exception e) {
            LogUtil.e(TAG, "텍스트 생성 요청 실패: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * @deprecated 새 코드에서는 generateChatCompletionAsync()를 사용하세요.
     */
    @Deprecated
    @Nullable
    public String generateChatCompletion(
            @NonNull String model,
            @Nullable List<Map<String, Object>> messages,
            @Nullable Map<String, Object> options) {

        // 경고: 백그라운드 스레드에서만 호출해야 함
        if (Thread.currentThread() == android.os.Looper.getMainLooper().getThread()) {
            LogUtil.e(TAG, "메인 스레드에서 동기 API 호출이 발생했습니다! 대신 generateChatCompletionAsync()를 사용하세요.");
            return null;
        }

        try {
            String url = BASE_URL + "/api/chat";
            JSONObject requestBody = new JSONObject();

            // 필수 파라미터
            requestBody.put("model", model);

            // 선택 파라미터
            if (messages != null) {
                JSONArray messagesJson = new JSONArray();
                for (Map<String, Object> message : messages) {
                    messagesJson.put(mapToJsonObject(message));
                }
                requestBody.put("messages", messagesJson);
            }

            if (options != null) {
                JSONObject optionsJson = mapToJsonObject(options);
                requestBody.put("options", optionsJson);
            }

            // stream 파라미터 (현재 구현에서는 스트리밍 비활성화)
            requestBody.put("stream", false);

            return mNetworkClient.post(url, requestBody.toString());
        } catch (Exception e) {
            LogUtil.e(TAG, "채팅 생성 요청 실패: " + e.getMessage(), e);
            return null;
        }
    }
}