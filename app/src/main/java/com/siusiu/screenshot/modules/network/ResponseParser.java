package com.siusiu.screenshot.modules.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * LLM API 응답을 파싱하는 클래스입니다.
 */
public class ResponseParser {
    private static final String TAG = "ResponseParser";

    /**
     * 응답 유형 열거형
     */
    public enum ResponseType {
        COMPLETION,  // 단일 텍스트 생성 응답
        CHAT,        // 채팅 응답
        ERROR,       // 에러 응답
        UNKNOWN      // 알 수 없는 형식
    }

    /**
     * 응답 객체 클래스
     */
    public static class Response {
        private final ResponseType type;
        private final String text;
        private final String error;

        /**
         * 생성자
         *
         * @param type 응답 유형
         * @param text 응답 텍스트
         * @param error 에러 메시지
         */
        public Response(ResponseType type, String text, String error) {
            this.type = type;
            this.text = text;
            this.error = error;
        }

        /**
         * 응답 유형을 반환합니다.
         */
        public ResponseType getType() {
            return type;
        }

        /**
         * 응답 텍스트를 반환합니다.
         */
        public String getText() {
            return text;
        }

        /**
         * 에러 메시지를 반환합니다.
         */
        public String getError() {
            return error;
        }

        /**
         * 응답이 성공적인지 확인합니다.
         */
        public boolean isSuccess() {
            return type != ResponseType.ERROR;
        }
    }

    /**
     * 응답 JSON을 파싱합니다.
     *
     * @param jsonResponse JSON 형식의 응답 문자열
     * @return 파싱된 응답 객체
     */
    @NonNull
    public static Response parse(@Nullable String jsonResponse) {
        if (jsonResponse == null || jsonResponse.isEmpty()) {
            return new Response(ResponseType.ERROR, "", "Empty response");
        }

        try {
            JSONObject json = new JSONObject(jsonResponse);

            // 에러 체크
            if (json.has("error")) {
                String errorMessage = json.getString("error");
                return new Response(ResponseType.ERROR, "", errorMessage);
            }

            // 응답 유형 확인 및 파싱
            if (json.has("response")) {
                // 텍스트 완성 응답
                String text = json.getString("response");
                return new Response(ResponseType.COMPLETION, text, "");
            } else if (json.has("message")) {
                // 채팅 응답
                JSONObject message = json.getJSONObject("message");
                if (message.has("content")) {
                    String text = message.getString("content");
                    return new Response(ResponseType.CHAT, text, "");
                }
            }

            // 알 수 없는 형식
            LogUtil.w(TAG, "Unknown response format: " + jsonResponse);
            return new Response(ResponseType.UNKNOWN, jsonResponse, "");

        } catch (JSONException e) {
            LogUtil.e(TAG, "JSON 파싱 오류", e);
            return new Response(ResponseType.ERROR, "", "JSON parsing error: " + e.getMessage());
        }
    }

    /**
     * 스트리밍 응답 라인을 파싱합니다.
     *
     * @param line JSON 형식의 응답 라인
     * @return 파싱된 텍스트 또는 null
     */
    @Nullable
    public static String parseStreamLine(@Nullable String line) {
        if (line == null || line.isEmpty()) {
            return null;
        }

        try {
            JSONObject json = new JSONObject(line);

            // 에러 체크
            if (json.has("error")) {
                LogUtil.e(TAG, "Stream error: " + json.getString("error"));
                return null;
            }

            // 응답 확인
            if (json.has("response")) {
                return json.getString("response");
            } else if (json.has("message")) {
                JSONObject message = json.getJSONObject("message");
                if (message.has("content")) {
                    return message.getString("content");
                }
            }

            return null;
        } catch (JSONException e) {
            LogUtil.e(TAG, "Stream 라인 파싱 오류", e);
            return null;
        }
    }
}