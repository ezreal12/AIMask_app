// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/analyzer/PersonaAnalyzer.java
package com.siusiu.screenshot.modules.persona.analyzer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.siusiu.screenshot.modules.network.APIClient;
import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 사용자 응답을 LLM을 통해 분석하여 페르소나를 생성하는 클래스
 */
public class PersonaAnalyzer {
    private static final String TAG = "PersonaAnalyzer";

    private final Context mContext;
    private final APIClient mApiClient;
    private final Handler mMainHandler;
    private final Executor mExecutor;

    // 콜백 인터페이스
    public interface PersonaAnalysisCallback {
        void onAnalysisComplete(UserPersona persona);
        void onAnalysisFailed(String errorMessage);
    }

    // 생성자
    public PersonaAnalyzer(Context context) {
        mContext = context;
        mApiClient = APIClient.getInstance();
        mMainHandler = new Handler(Looper.getMainLooper());
        mExecutor = Executors.newSingleThreadExecutor();
    }

    /**
     * 사용자 응답을 기반으로 페르소나 분석 요청
     */
    public void analyzePersona(Map<String, String> questionAnswers,
                               Map<String, String> exampleResponses,
                               PersonaAnalysisCallback callback) {

        LogUtil.d(TAG, "페르소나 분석 시작");

        // LLM 요청용 프롬프트 생성
        String prompt = buildPersonaAnalysisPrompt(questionAnswers, exampleResponses);

        // API 호출 (백그라운드에서 처리됨)
        mApiClient.processChatMessage(prompt, new APIClient.APICallback() {
            @Override
            public void onSuccess(String response) {
                mExecutor.execute(() -> {
                    try {
                        // JSON 응답 파싱 및 페르소나 객체 생성
                        UserPersona persona = parsePersonaFromResponse(response);

                        // 분석된 페르소나에 원본 데이터 추가
                        persona.setExampleResponses(exampleResponses);

                        LogUtil.d(TAG, "페르소나 분석 완료: " + persona.getPersonaSummary());

                        // 메인 스레드에서 콜백 호출
                        mMainHandler.post(() -> callback.onAnalysisComplete(persona));
                    } catch (Exception e) {
                        LogUtil.e(TAG, "페르소나 파싱 오류: " + e.getMessage(), e);

                        // 파싱 오류 발생 시 복구 시도
                        try {
                            LogUtil.d(TAG, "JSON 복구 시도 중...");
                            UserPersona recoveredPersona = attemptJsonRecovery(response);

                            if (recoveredPersona != null) {
                                // 복구된 페르소나에 원본 데이터 추가
                                recoveredPersona.setExampleResponses(exampleResponses);
                                LogUtil.d(TAG, "복구 성공: " + recoveredPersona.getPersonaSummary());

                                // 메인 스레드에서 콜백 호출
                                mMainHandler.post(() -> callback.onAnalysisComplete(recoveredPersona));
                                return;
                            }
                        } catch (Exception recoveryEx) {
                            LogUtil.e(TAG, "JSON 복구 실패: " + recoveryEx.getMessage(), recoveryEx);
                        }

                        mMainHandler.post(() -> callback.onAnalysisFailed("페르소나 분석 결과를 처리하는 중 오류가 발생했습니다: " + e.getMessage()));
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                LogUtil.e(TAG, "LLM API 오류: " + errorMessage);
                mMainHandler.post(() -> callback.onAnalysisFailed("페르소나 분석 API 호출에 실패했습니다: " + errorMessage));
            }
        });
    }

    /**
     * LLM 분석 요청용 프롬프트 생성
     */
    private String buildPersonaAnalysisPrompt(Map<String, String> questionAnswers,
                                              Map<String, String> exampleResponses) {
        StringBuilder prompt = new StringBuilder();

        // 시스템 프롬프트 - 영문으로 변경 및 간결화
        prompt.append(Constants.PERSONA_ANALYSIS_PROMPT);
        prompt.append("\n\n");

        // 설문 응답 첨부
        prompt.append("## User Survey Responses:\n");
        for (Map.Entry<String, String> entry : questionAnswers.entrySet()) {
            prompt.append("Question: ").append(entry.getKey()).append("\n");
            prompt.append("Response: ").append(entry.getValue()).append("\n\n");
        }

        // 예시 메시지 응답 첨부
        prompt.append("## User Example Message Responses:\n");
        for (Map.Entry<String, String> entry : exampleResponses.entrySet()) {
            prompt.append("Scenario: ").append(entry.getKey()).append("\n");
            prompt.append("User Response: ").append(entry.getValue()).append("\n\n");
        }

        // 분석 요청
        prompt.append("## Analysis Request:\n");
        prompt.append("Please provide your analysis in the following JSON format:\n");
        prompt.append("```json\n");
        prompt.append("{\n");
        prompt.append("  \"personalityTraits\": { // Personality traits analysis\n");
        prompt.append("    \"socialAttitude\": \"\", // Social attitude (introverted/extroverted)\n");
        prompt.append("    \"responseStyle\": \"\", // Response style (empathetic/analytical/direct etc.)\n");
        prompt.append("    \"emotionalExpression\": \"\", // Level of emotional expression\n");
        prompt.append("    \"humorUsage\": \"\", // Frequency of humor usage\n");
        prompt.append("    \"decisiveness\": \"\" // Decisiveness (clear/ambiguous)\n");
        prompt.append("  },\n");
        prompt.append("  \"writingPatterns\": { // Writing pattern analysis\n");
        prompt.append("    \"messageLength\": \"\", // Message length (short/medium/long)\n");
        prompt.append("    \"formalityLevel\": \"\", // Formality level (formal/informal/mixed)\n");
        prompt.append("    \"punctuationUsage\": \"\", // Punctuation usage patterns\n");
        prompt.append("    \"emoticonUsage\": \"\", // Emoticon usage frequency\n");
        prompt.append("    \"abbreviationStyle\": \"\" // Abbreviation usage patterns\n");
        prompt.append("  },\n");
        prompt.append("  \"responsePatterns\": { // Response pattern analysis\n");
        prompt.append("    \"responseTime\": \"\", // Response time tendency (fast/average/slow)\n");
        prompt.append("    \"detailLevel\": \"\", // Detail level (concise/average/detailed)\n");
        prompt.append("    \"questionStyle\": \"\", // Question style (direct/indirect)\n");
        prompt.append("    \"initiationFrequency\": \"\" // Conversation initiation frequency (high/medium/low)\n");
        prompt.append("  },\n");
        prompt.append("  \"commonPhrases\": [], // Frequently used phrases or expressions (array)\n");
        prompt.append("  \"personaSummary\": \"\" // Concise summary of the overall persona (around 500 characters)\n");
        prompt.append("}\n");
        prompt.append("```\n");
        prompt.append("Respond in Korean. Provide only the JSON with no additional explanations. Escape double quotes in personaSummary.");

        return prompt.toString();
    }

    /**
     * LLM 응답에서 페르소나 정보 추출하여 UserPersona 객체 생성
     */
    private UserPersona parsePersonaFromResponse(String response) throws JSONException {
        // JSON 응답 파싱
        String jsonStr = extractJsonFromResponse(response);
        JSONObject jsonResponse = new JSONObject(jsonStr);

        // UserPersona 객체 생성
        UserPersona persona = new UserPersona();

        // ID 설정 (기본값 1)
        persona.setId(1);

        // 성격 특성 저장
        if (jsonResponse.has("personalityTraits")) {
            persona.setPersonalityTraits(jsonResponse.getJSONObject("personalityTraits").toString());
        }

        // 글쓰기 패턴 저장
        if (jsonResponse.has("writingPatterns")) {
            persona.setWritingPatterns(jsonResponse.getJSONObject("writingPatterns").toString());
        }

        // 응답 패턴 저장
        if (jsonResponse.has("responsePatterns")) {
            persona.setResponsePatterns(jsonResponse.getJSONObject("responsePatterns").toString());
        }

        // 자주 사용하는 구문 저장
        if (jsonResponse.has("commonPhrases")) {
            List<String> phrases = new ArrayList<>();
            JSONArray phrasesArray = jsonResponse.getJSONArray("commonPhrases");
            for (int i = 0; i < phrasesArray.length(); i++) {
                phrases.add(phrasesArray.getString(i));
            }
            persona.setCommonPhrases(phrases);
        }

        // 페르소나 요약 저장
        if (jsonResponse.has("personaSummary")) {
            persona.setPersonaSummary(jsonResponse.getString("personaSummary"));
        }

        return persona;
    }

    /**
     * 응답에서 JSON 부분만 추출
     */
    private String extractJsonFromResponse(String response) {
        // 응답에서 JSON 부분만 추출
        int startIndex = response.indexOf("{");
        int endIndex = response.lastIndexOf("}") + 1;

        if (startIndex >= 0 && endIndex > startIndex) {
            return response.substring(startIndex, endIndex);
        }

        // JSON을 찾을 수 없는 경우 빈 JSON 객체 반환
        return "{}";
    }

    /**
     * JSON 파싱 실패 시 복구 시도
     */
    private UserPersona attemptJsonRecovery(String response) throws JSONException {
        // 1. JSON 문자열 추출
        String jsonStr = extractJsonFromResponse(response);

        // 2. 흔한 JSON 오류 수정
        jsonStr = fixCommonJsonErrors(jsonStr);

        // 3. 수정된 JSON으로 파싱 시도
        JSONObject jsonResponse = new JSONObject(jsonStr);

        // 4. UserPersona 객체 생성
        UserPersona persona = new UserPersona();
        persona.setId(1);

        // 5. 안전하게 필드 설정
        try {
            if (jsonResponse.has("personalityTraits")) {
                persona.setPersonalityTraits(jsonResponse.getJSONObject("personalityTraits").toString());
            } else {
                persona.setPersonalityTraits("{}");
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "personalityTraits 복구 실패: " + e.getMessage());
            persona.setPersonalityTraits("{}");
        }

        try {
            if (jsonResponse.has("writingPatterns")) {
                persona.setWritingPatterns(jsonResponse.getJSONObject("writingPatterns").toString());
            } else {
                persona.setWritingPatterns("{}");
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "writingPatterns 복구 실패: " + e.getMessage());
            persona.setWritingPatterns("{}");
        }

        try {
            if (jsonResponse.has("responsePatterns")) {
                persona.setResponsePatterns(jsonResponse.getJSONObject("responsePatterns").toString());
            } else {
                persona.setResponsePatterns("{}");
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "responsePatterns 복구 실패: " + e.getMessage());
            persona.setResponsePatterns("{}");
        }

        try {
            if (jsonResponse.has("commonPhrases")) {
                List<String> phrases = new ArrayList<>();
                JSONArray phrasesArray = jsonResponse.getJSONArray("commonPhrases");
                for (int i = 0; i < phrasesArray.length(); i++) {
                    phrases.add(phrasesArray.getString(i));
                }
                persona.setCommonPhrases(phrases);
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "commonPhrases 복구 실패: " + e.getMessage());
            persona.setCommonPhrases(new ArrayList<>());
        }

        try {
            if (jsonResponse.has("personaSummary")) {
                String summary = jsonResponse.getString("personaSummary");
                // 따옴표 관련 문제 수정
                summary = cleanupSummaryText(summary);
                persona.setPersonaSummary(summary);
            } else {
                // 기본 요약 설정
                persona.setPersonaSummary("사용자 분석 결과");
            }
        } catch (Exception e) {
            LogUtil.e(TAG, "personaSummary 복구 실패: " + e.getMessage());
            persona.setPersonaSummary("사용자 분석 결과");
        }

        return persona;
    }

    /**
     * 요약 텍스트의 따옴표 문제 수정
     */
    private String cleanupSummaryText(String summary) {
        if (summary == null) return "";

        // 앞뒤 따옴표 제거
        if (summary.startsWith("\"") && summary.endsWith("\"")) {
            summary = summary.substring(1, summary.length() - 1);
        }

        // 연속된 따옴표 처리
        summary = summary.replace("\"\"", "\"");

        // 이스케이프된 따옴표 복원
        summary = summary.replace("\\\"", "\"");

        return summary;
    }

    /**
     * 일반적인 JSON 오류 수정
     */
    private String fixCommonJsonErrors(String json) {
        if (json == null || json.isEmpty()) return "{}";

        // 1. personaSummary 필드의 따옴표 문제 해결
        Pattern pattern = Pattern.compile("\"personaSummary\"\\s*:\\s*\"([^\"]*)");
        Matcher matcher = pattern.matcher(json);

        if (matcher.find()) {
            // 닫는 따옴표 찾기
            int start = matcher.start(1);
            int searchStart = start + matcher.group(1).length();

            // 닫는 따옴표 추가 위치 찾기
            int lastBrace = json.lastIndexOf('}');
            if (lastBrace > searchStart) {
                StringBuilder fixedJson = new StringBuilder(json);
                fixedJson.insert(lastBrace, '"');
                json = fixedJson.toString();
            }
        }

        // 2. 마지막 괄호 누락 수정
        int countOpenBraces = countChar(json, '{');
        int countCloseBraces = countChar(json, '}');

        if (countOpenBraces > countCloseBraces) {
            // 닫는 중괄호 추가
            for (int i = 0; i < countOpenBraces - countCloseBraces; i++) {
                json += "}";
            }
        }

        // 3. 따옴표 이스케이프 처리
        json = json.replace("\"{", "{")
                .replace("}\"", "}")
                .replace("\\\"", "'");

        return json;
    }

    /**
     * 문자열에서 특정 문자 수 카운트
     */
    private int countChar(String str, char c) {
        int count = 0;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == c) {
                count++;
            }
        }
        return count;
    }
}