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
     * @return 서버 응답 문자열 또는 null
     */
    @Nullable
    public String generateCompletion(
            @NonNull String model,
            @Nullable String prompt,
            @Nullable String system,
            @Nullable Map<String, Object> options) {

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
        } catch (JSONException e) {
            LogUtil.e(TAG, "텍스트 생성 요청 실패: JSON 오류 - " + e.getMessage(), e);
            return null;
        } catch (IOException e) {
            LogUtil.e(TAG, "텍스트 생성 요청 실패: " + e.getMessage(), e);
            return null;
        } catch (Exception e) {
            LogUtil.e(TAG, "텍스트 생성 요청 실패 (알 수 없는 오류): " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * /api/chat 엔드포인트를 호출하여 채팅 응답을 생성합니다.
     *
     * @param model    사용할 모델 이름
     * @param messages 채팅 메시지 리스트 (role, content 등 포함)
     * @param options  추가 모델 파라미터
     * @return 서버 응답 문자열 또는 null
     */
    @Nullable
    public String generateChatCompletion(
            @NonNull String model,
            @Nullable List<Map<String, Object>> messages,
            @Nullable Map<String, Object> options) {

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
        } catch (JSONException | IOException e) {
            LogUtil.e(TAG, "채팅 생성 요청 실패: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * /api/pull 엔드포인트를 호출하여 모델을 다운로드합니다.
     *
     * @param model 다운로드할 모델 이름
     * @return 서버 응답 문자열 또는 null
     */
    @Nullable
    public String pullModel(@NonNull String model) {
        try {
            String url = BASE_URL + "/api/pull";
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model);
            requestBody.put("stream", false);

            return mNetworkClient.post(url, requestBody.toString());
        } catch (JSONException | IOException e) {
            LogUtil.e(TAG, "모델 다운로드 요청 실패: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * /api/tags 엔드포인트를 호출하여 로컬에 존재하는 모델 목록을 가져옵니다.
     *
     * @return 서버 응답 문자열 또는 null
     */
    @Nullable
    public String listLocalModels() {
        try {
            String url = BASE_URL + "/api/tags";
            return mNetworkClient.get(url);
        } catch (IOException e) {
            LogUtil.e(TAG, "모델 목록 조회 실패: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * /api/version 엔드포인트를 호출하여 Ollama 버전 정보를 조회합니다.
     *
     * @return 서버 응답 문자열 또는 null
     */
    @Nullable
    public String getVersion() {
        try {
            String url = BASE_URL + "/api/version";
            return mNetworkClient.get(url);
        } catch (IOException e) {
            LogUtil.e(TAG, "버전 정보 조회 실패: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * /api/embed 엔드포인트를 호출하여 문장 임베딩을 생성합니다.
     *
     * @param model  사용할 모델 이름 (예: "all-minilm")
     * @param input  텍스트(문자열) 또는 텍스트 배열
     * @return 서버 응답 문자열 또는 null
     */
    @Nullable
    public String generateEmbeddings(@NonNull String model, @NonNull Object input) {
        try {
            String url = BASE_URL + "/api/embed";
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model);

            if (input instanceof String) {
                requestBody.put("input", input);
            } else if (input instanceof List) {
                JSONArray inputArray = new JSONArray();
                for (Object item : (List<?>) input) {
                    inputArray.put(item.toString());
                }
                requestBody.put("input", inputArray);
            } else {
                requestBody.put("input", input.toString());
            }

            return mNetworkClient.post(url, requestBody.toString());
        } catch (JSONException | IOException e) {
            LogUtil.e(TAG, "임베딩 생성 요청 실패: " + e.getMessage(), e);
            return null;
        }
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
}