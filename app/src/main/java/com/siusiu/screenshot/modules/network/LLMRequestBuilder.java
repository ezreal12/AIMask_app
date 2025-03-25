// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/network/LLMRequestBuilder.java (수정)
package com.siusiu.screenshot.modules.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;

/**
 * LLM API 요청 구성을 담당하는 클래스입니다.
 */
public class LLMRequestBuilder {
    private static final String TAG = "LLMRequestBuilder";

    // 기본 모델 이름
    private static final String DEFAULT_MODEL = Constants.DEFAULT_LLM_MODEL;

    // 기본 시스템 메시지
    private static final String DEFAULT_SYSTEM_MESSAGE =
            "당신은 유용한 어시스턴트입니다. 사용자의 요청을 분석하고 명확하고 간결하게 응답하세요.";

    // 기본 온도 값
    private static final double DEFAULT_TEMPERATURE = 0.7;

    // 요청 파라미터
    private String mModel;
    private String mPrompt;
    private String mSystemMessage;
    private double mTemperature;
    private int mMaxTokens;
    private boolean mStream;
    private List<Map<String, Object>> mMessages;
    private String mPersonaSummary;

    /**
     * 생성자
     */
    public LLMRequestBuilder() {
        mModel = DEFAULT_MODEL;
        mSystemMessage = DEFAULT_SYSTEM_MESSAGE;
        mTemperature = DEFAULT_TEMPERATURE;
        mMaxTokens = 1000;
        mStream = false;
    }

    /**
     * 모델 이름을 설정합니다.
     *
     * @param model 모델 이름
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setModel(@NonNull String model) {
        mModel = model;
        return this;
    }

    /**
     * 프롬프트를 설정합니다.
     *
     * @param prompt 프롬프트 텍스트
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setPrompt(@NonNull String prompt) {
        mPrompt = prompt;
        return this;
    }

    /**
     * 시스템 메시지를 설정합니다.
     *
     * @param systemMessage 시스템 메시지
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setSystemMessage(@NonNull String systemMessage) {
        mSystemMessage = systemMessage;
        return this;
    }

    /**
     * 온도 값을 설정합니다.
     *
     * @param temperature 온도 값 (0.0 ~ 1.0)
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setTemperature(double temperature) {
        mTemperature = Math.max(0.0, Math.min(1.0, temperature));
        return this;
    }

    /**
     * 최대 토큰 수를 설정합니다.
     *
     * @param maxTokens 최대 토큰 수
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setMaxTokens(int maxTokens) {
        mMaxTokens = maxTokens;
        return this;
    }

    /**
     * 스트리밍 모드를 설정합니다.
     *
     * @param stream 스트리밍 사용 여부
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setStream(boolean stream) {
        mStream = stream;
        return this;
    }

    /**
     * 메시지 리스트를 설정합니다 (채팅 모드).
     *
     * @param messages 메시지 리스트
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setMessages(@NonNull List<Map<String, Object>> messages) {
        mMessages = messages;
        return this;
    }

    /**
     * 사용자 페르소나 요약을 설정합니다.
     *
     * @param personaSummary 페르소나 요약
     * @return LLMRequestBuilder 인스턴스
     */
    public LLMRequestBuilder setPersonaSummary(@Nullable String personaSummary) {
        mPersonaSummary = personaSummary;
        return this;
    }

    /**
     * 단일 텍스트 생성 요청 JSON을 생성합니다.
     *
     * @return JSON 형식의 요청 문자열
     */
    @NonNull
    public String buildCompletionRequest() {
        try {
            JSONObject request = new JSONObject();
            request.put("model", mModel);

            if (mPrompt != null) {
                request.put("prompt", mPrompt);
            }

            // 시스템 메시지 설정
            if (mSystemMessage != null) {
                // 페르소나가 있으면 시스템 메시지에 추가
                if (mPersonaSummary != null && !mPersonaSummary.isEmpty()) {
                    String enhancedSystemMessage = mSystemMessage + "\n\n사용자 페르소나: " + mPersonaSummary;
                    request.put("system", enhancedSystemMessage);
                } else {
                    request.put("system", mSystemMessage);
                }
            }

            // 옵션 객체 생성
            JSONObject options = new JSONObject();
            options.put("temperature", mTemperature);
            options.put("max_tokens", mMaxTokens);
            request.put("options", options);

            // 스트리밍 설정
            request.put("stream", mStream);

            return request.toString();
        } catch (JSONException e) {
            LogUtil.e(TAG, "JSON 생성 오류", e);
            return "{}";
        }
    }

    /**
     * 채팅 요청 JSON을 생성합니다.
     *
     * @return JSON 형식의 요청 문자열
     */
    @NonNull
    public String buildChatRequest() {
        try {
            JSONObject request = new JSONObject();
            request.put("model", mModel);

            // 메시지가 없으면 기본 메시지 추가
            if (mMessages == null || mMessages.isEmpty()) {
                JSONArray messages = new JSONArray();

                // 시스템 메시지 추가
                JSONObject systemMsg = new JSONObject();
                systemMsg.put("role", "system");

                // 페르소나가 있으면 시스템 메시지에 추가
                if (mPersonaSummary != null && !mPersonaSummary.isEmpty()) {
                    String enhancedSystemMessage = mSystemMessage + "\n\n사용자 페르소나: " + mPersonaSummary;
                    systemMsg.put("content", enhancedSystemMessage);
                } else {
                    systemMsg.put("content", mSystemMessage);
                }

                messages.put(systemMsg);

                // 사용자 메시지 추가 (프롬프트가 있는 경우)
                if (mPrompt != null && !mPrompt.isEmpty()) {
                    JSONObject userMsg = new JSONObject();
                    userMsg.put("role", "user");
                    userMsg.put("content", mPrompt);
                    messages.put(userMsg);
                }

                request.put("messages", messages);
            } else {
                // 사용자 제공 메시지 사용
                JSONArray messages = new JSONArray();

                // 시스템 메시지가 있는지 확인하고 페르소나 추가
                boolean hasSystemMessage = false;

                for (Map<String, Object> message : mMessages) {
                    JSONObject msgObj = new JSONObject();

                    // 시스템 메시지이고 페르소나가 있으면 추가
                    if (message.containsKey("role") && "system".equals(message.get("role"))) {
                        hasSystemMessage = true;

                        for (Map.Entry<String, Object> entry : message.entrySet()) {
                            // content에 페르소나 추가
                            if ("content".equals(entry.getKey()) && entry.getValue() instanceof String) {
                                String content = (String) entry.getValue();

                                if (mPersonaSummary != null && !mPersonaSummary.isEmpty()) {
                                    content += "\n\n사용자 페르소나: " + mPersonaSummary;
                                }

                                msgObj.put(entry.getKey(), content);
                            } else {
                                msgObj.put(entry.getKey(), entry.getValue());
                            }
                        }
                    } else {
                        // 일반 메시지는 그대로 추가
                        for (Map.Entry<String, Object> entry : message.entrySet()) {
                            msgObj.put(entry.getKey(), entry.getValue());
                        }
                    }

                    messages.put(msgObj);
                }

                // 시스템 메시지가 없으면 추가
                if (!hasSystemMessage) {
                    JSONObject systemMsg = new JSONObject();
                    systemMsg.put("role", "system");

                    // 페르소나가 있으면 시스템 메시지에 추가
                    if (mPersonaSummary != null && !mPersonaSummary.isEmpty()) {
                        String enhancedSystemMessage = mSystemMessage + "\n\n사용자 페르소나: " + mPersonaSummary;
                        systemMsg.put("content", enhancedSystemMessage);
                    } else {
                        systemMsg.put("content", mSystemMessage);
                    }

                    // 시스템 메시지를 맨 앞에 추가
                    messages.put(0, systemMsg);
                }

                request.put("messages", messages);
            }

            // 옵션 객체 생성
            JSONObject options = new JSONObject();
            options.put("temperature", mTemperature);
            request.put("options", options);

            // 스트리밍 설정
            request.put("stream", mStream);

            return request.toString();
        } catch (JSONException e) {
            LogUtil.e(TAG, "JSON 생성 오류", e);
            return "{}";
        }
    }
}