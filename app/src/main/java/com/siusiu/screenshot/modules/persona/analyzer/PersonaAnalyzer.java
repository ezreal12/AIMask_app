// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/analyzer/PersonaAnalyzer.java
package com.siusiu.screenshot.modules.persona.analyzer;

import android.content.Context;

import com.siusiu.screenshot.modules.network.APIClient;
import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 사용자 응답을 LLM을 통해 분석하여 페르소나를 생성하는 클래스
 */
public class PersonaAnalyzer {
    private static final String TAG = "PersonaAnalyzer";

    private final Context mContext;
    private final APIClient mApiClient;

    // 콜백 인터페이스
    public interface PersonaAnalysisCallback {
        void onAnalysisComplete(UserPersona persona);
        void onAnalysisFailed(String errorMessage);
    }

    // 생성자
    public PersonaAnalyzer(Context context) {
        mContext = context;
        mApiClient = APIClient.getInstance();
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

        // API 호출
        mApiClient.processChatMessage(prompt, new APIClient.APICallback() {
            @Override
            public void onSuccess(String response) {
                try {
                    // JSON 응답 파싱 및 페르소나 객체 생성
                    UserPersona persona = parsePersonaFromResponse(response);

                    // 분석된 페르소나에 원본 데이터 추가
                    persona.setExampleResponses(exampleResponses);

                    LogUtil.d(TAG, "페르소나 분석 완료: " + persona.getPersonaSummary());

                    // 콜백 호출
                    callback.onAnalysisComplete(persona);
                } catch (Exception e) {
                    LogUtil.e(TAG, "페르소나 파싱 오류: " + e.getMessage(), e);
                    callback.onAnalysisFailed("페르소나 분석 결과를 처리하는 중 오류가 발생했습니다: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                LogUtil.e(TAG, "LLM API 오류: " + errorMessage);
                callback.onAnalysisFailed("페르소나 분석 API 호출에 실패했습니다: " + errorMessage);
            }
        });
    }

    /**
     * LLM 분석 요청용 프롬프트 생성
     */
    private String buildPersonaAnalysisPrompt(Map<String, String> questionAnswers,
                                              Map<String, String> exampleResponses) {
        StringBuilder prompt = new StringBuilder();

        // 시스템 프롬프트
        prompt.append("당신은 사용자의 설문 응답과 예시 메시지를 분석하여 메시징 스타일과 성격적 특성을 파악하는 전문가입니다. ");
        prompt.append("사용자가 제공한 정보를 바탕으로 그들의 페르소나를 분석하고, 그들의 커뮤니케이션 스타일과 특성을 자세히 파악해주세요.\n\n");

        // 설문 응답 첨부
        prompt.append("## 사용자 설문 응답:\n");
        for (Map.Entry<String, String> entry : questionAnswers.entrySet()) {
            prompt.append("질문: ").append(entry.getKey()).append("\n");
            prompt.append("응답: ").append(entry.getValue()).append("\n\n");
        }

        // 예시 메시지 응답 첨부
        prompt.append("## 사용자의 예시 메시지 응답:\n");
        for (Map.Entry<String, String> entry : exampleResponses.entrySet()) {
            prompt.append("상황: ").append(entry.getKey()).append("\n");
            prompt.append("사용자 응답: ").append(entry.getValue()).append("\n\n");
        }

        // 분석 요청
        prompt.append("## 분석 요청:\n");
        prompt.append("위 정보를 바탕으로 다음 형식으로 JSON 응답을 제공해주세요:\n");
        prompt.append("```json\n");
        prompt.append("{\n");
        prompt.append("  \"personalityTraits\": { // 성격 특성 분석\n");
        prompt.append("    \"socialAttitude\": \"\", // 사회적 태도(내향적/외향적)\n");
        prompt.append("    \"responseStyle\": \"\", // 응답 스타일(공감적/분석적/직설적 등)\n");
        prompt.append("    \"emotionalExpression\": \"\", // 감정 표현 정도\n");
        prompt.append("    \"humorUsage\": \"\", // 유머 사용 정도\n");
        prompt.append("    \"decisiveness\": \"\" // 결정성(명확함/모호함)\n");
        prompt.append("  },\n");
        prompt.append("  \"writingPatterns\": { // 글쓰기 패턴 분석\n");
        prompt.append("    \"messageLength\": \"\", // 메시지 길이(짧음/보통/긺)\n");
        prompt.append("    \"formalityLevel\": \"\", // 격식 수준(존댓말/반말/혼합)\n");
        prompt.append("    \"punctuationUsage\": \"\", // 문장부호 사용 경향\n");
        prompt.append("    \"emoticonUsage\": \"\", // 이모티콘 사용 빈도\n");
        prompt.append("    \"abbreviationStyle\": \"\" // 줄임말 사용 경향\n");
        prompt.append("  },\n");
        prompt.append("  \"responsePatterns\": { // 응답 패턴 분석\n");
        prompt.append("    \"responseTime\": \"\", // 응답 시간 경향(빠름/보통/느림)\n");
        prompt.append("    \"detailLevel\": \"\", // 상세 수준(간결/보통/상세)\n");
        prompt.append("    \"questionStyle\": \"\", // 질문 방식(직접적/간접적)\n");
        prompt.append("    \"initiationFrequency\": \"\" // 대화 시작 빈도(높음/중간/낮음)\n");
        prompt.append("  },\n");
        prompt.append("  \"commonPhrases\": [], // 자주 사용하는 구문이나 표현(배열)\n");
        prompt.append("  \"personaSummary\": \"\" // 전체 페르소나에 대한 간결한 요약(500자 내외)\n");
        prompt.append("}\n");
        prompt.append("```\n");
        prompt.append("분석은 한국어로 작성해주세요. 앞뒤 설명 없이 JSON 형식으로만 응답해주세요.");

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
}