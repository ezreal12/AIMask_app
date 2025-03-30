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
 * 수정됨: LLM 호출 없이 직접 JSON으로 변환
 */
public class PersonaAnalyzer {
    private static final String TAG = "PersonaAnalyzer";

    private final Context mContext;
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
        mMainHandler = new Handler(Looper.getMainLooper());
        mExecutor = Executors.newSingleThreadExecutor();
    }

    /**
     * 사용자 응답을 기반으로 페르소나 분석
     * 수정됨: LLM 호출 없이 직접 JSON으로 변환
     */
    public void analyzePersona(Map<String, String> questionAnswers,
                               Map<String, String> exampleResponses,
                               PersonaAnalysisCallback callback) {

        LogUtil.d(TAG, "페르소나 분석 시작 (로컬 처리)");

        mExecutor.execute(() -> {
            try {
                // 사용자 페르소나 직접 생성
                UserPersona persona = createPersonaDirectly(questionAnswers, exampleResponses);
                
                // 분석된 페르소나에 원본 데이터 추가
                persona.setExampleResponses(exampleResponses);

                LogUtil.d(TAG, "페르소나 생성 완료: " + persona.getPersonaSummary());

                // 메인 스레드에서 콜백 호출
                mMainHandler.post(() -> callback.onAnalysisComplete(persona));
            } catch (Exception e) {
                LogUtil.e(TAG, "페르소나 생성 오류: " + e.getMessage(), e);
                mMainHandler.post(() -> callback.onAnalysisFailed("페르소나 생성 중 오류가 발생했습니다: " + e.getMessage()));
            }
        });
    }

    /**
     * 사용자 응답을 직접 분석하여 페르소나 생성
     */
    private UserPersona createPersonaDirectly(Map<String, String> questionAnswers,
                                             Map<String, String> exampleResponses) throws JSONException {
        // UserPersona 객체 생성
        UserPersona persona = new UserPersona();

        // ID 설정 (기본값 1)
        persona.setId(1);

        // 성격 특성 JSON 생성
        JSONObject personalityTraits = new JSONObject();
        personalityTraits.put("socialAttitude", getOrDefault(questionAnswers, "당신은 외향적인 성격인가요, 내향적인 성격인가요?", "보통"));
        personalityTraits.put("responseStyle", "공감적이고 친절함");
        personalityTraits.put("emotionalExpression", "적당히 감정을 표현함");
        personalityTraits.put("humorUsage", getOrDefault(questionAnswers, "농담이나 유머를 자주 사용하시나요?", "가끔"));
        personalityTraits.put("decisiveness", "대체로 명확함");
        persona.setPersonalityTraits(personalityTraits.toString());

        // 글쓰기 패턴 JSON 생성
        JSONObject writingPatterns = new JSONObject();
        writingPatterns.put("messageLength", getOrDefault(questionAnswers, "메시지를 작성할 때 주로 어느 정도 길이로 작성하시나요?", "중간"));
        writingPatterns.put("formalityLevel", getOrDefault(questionAnswers, "주로 존댓말을 사용하시나요, 반말을 사용하시나요?", "상황에 따라 다름"));
        writingPatterns.put("punctuationUsage", "적절히 사용");
        writingPatterns.put("emoticonUsage", getOrDefault(questionAnswers, "이모티콘을 얼마나 자주 사용하시나요?", "가끔"));
        writingPatterns.put("abbreviationStyle", getOrDefault(questionAnswers, "줄임말(예: ㅇㅇ, ㄱㄱ)을 자주 사용하시나요?", "가끔"));
        persona.setWritingPatterns(writingPatterns.toString());

        // 응답 패턴 JSON 생성
        JSONObject responsePatterns = new JSONObject();
        responsePatterns.put("responseTime", "보통");
        responsePatterns.put("detailLevel", getOrDefault(questionAnswers, "메시지에 상세한 내용을 담는 편인가요, 간결하게 표현하는 편인가요?", "상황에 따라 다름"));
        responsePatterns.put("questionStyle", "직접적");
        responsePatterns.put("initiationFrequency", "보통");
        persona.setResponsePatterns(responsePatterns.toString());

        // 자주 사용하는 구문 추출 (예시 응답에서 추출)
        List<String> commonPhrases = extractCommonPhrases(exampleResponses);
        persona.setCommonPhrases(commonPhrases);

        // 페르소나 요약 생성
        StringBuilder summaryBuilder = new StringBuilder();
        summaryBuilder.append("이 사용자는 ");
        summaryBuilder.append(getOrDefault(questionAnswers, "당신은 외향적인 성격인가요, 내향적인 성격인가요?", "보통의 성격을 가진"));
        summaryBuilder.append(" 성격이며, ");
        summaryBuilder.append(getOrDefault(questionAnswers, "메시지를 작성할 때 주로 어느 정도 길이로 작성하시나요?", "중간 길이의"));
        summaryBuilder.append(" 메시지를 선호합니다. ");
        summaryBuilder.append("이모티콘은 ");
        summaryBuilder.append(getOrDefault(questionAnswers, "이모티콘을 얼마나 자주 사용하시나요?", "가끔"));
        summaryBuilder.append(" 사용하며, ");
        summaryBuilder.append(getOrDefault(questionAnswers, "주로 존댓말을 사용하시나요, 반말을 사용하시나요?", "상황에 따라 다른 말투를"));
        summaryBuilder.append(" 사용합니다.");
        
        String personaSummary = summaryBuilder.toString();
        persona.setPersonaSummary(personaSummary);

        return persona;
    }

    /**
     * 질문에 대한 답변을 가져오거나 기본값 반환
     */
    private String getOrDefault(Map<String, String> questionAnswers, String question, String defaultValue) {
        for (Map.Entry<String, String> entry : questionAnswers.entrySet()) {
            if (entry.getKey().contains(question) || question.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return defaultValue;
    }

    /**
     * 예시 응답에서 자주 사용하는 구문 추출
     */
    private List<String> extractCommonPhrases(Map<String, String> exampleResponses) {
        List<String> phrases = new ArrayList<>();
        
        if (exampleResponses != null && !exampleResponses.isEmpty()) {
            for (String response : exampleResponses.values()) {
                if (response != null && !response.isEmpty()) {
                    // 종료 구문 추출 (마지막 문장 또는 인사말)
                    String[] sentences = response.split("[.!?]");
                    if (sentences.length > 0) {
                        String lastSentence = sentences[sentences.length - 1].trim();
                        if (!lastSentence.isEmpty() && lastSentence.length() < 15 && !phrases.contains(lastSentence)) {
                            phrases.add(lastSentence);
                        }
                    }
                }
            }
        }
        
        return phrases;
    }

    /**
     * 요약 텍스트 정리
     */
    private String cleanupSummaryText(String summary) {
        if (summary == null) {
            return "";
        }
        
        // 따옴표 이스케이프 및 줄바꿈 제거
        return summary.replace("\"", "\\\"")
                .replace("\n", " ")
                .replace("\r", " ")
                .trim();
    }
}