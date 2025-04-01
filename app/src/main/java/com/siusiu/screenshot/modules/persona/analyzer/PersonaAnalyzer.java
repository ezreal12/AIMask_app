// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/analyzer/PersonaAnalyzer.java
package com.siusiu.screenshot.modules.persona.analyzer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.siusiu.screenshot.modules.network.APIClient;
import com.siusiu.screenshot.modules.network.OllamaApiService;
import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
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
    private final Handler mMainHandler;
    private final Executor mExecutor;
    private final OllamaApiService mOllamaApiService;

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
        mOllamaApiService = OllamaApiService.getInstance();
    }

    /**
     * 사용자 응답을 기반으로 페르소나 분석
     */
    public void analyzePersona(Map<String, String> questionAnswers,
                               Map<String, String> exampleResponses,
                               PersonaAnalysisCallback callback) {

        LogUtil.d(TAG, "페르소나 분석 시작 (LLM 처리)");

        mExecutor.execute(() -> {
            try {
                // JSON 형태로 압축한 데이터 준비
                JSONObject personaData = compressPersonaData(questionAnswers, exampleResponses);
                String compressedData = personaData.toString();
                
                LogUtil.d(TAG, "압축된 페르소나 데이터 준비 완료: " + compressedData.substring(0, Math.min(100, compressedData.length())) + "...");
                
                // LLM 시스템 프롬프트 준비
                String systemPrompt = "당신은 사용자의 메시징 스타일을 분석하여 자연어로 된 페르소나를 생성하는 전문가입니다. "
                        + "압축된 JSON 형태의 사용자 설문 응답과 예시 메시지를 분석하여 사용자의 말투, 성격, 커뮤니케이션 스타일을 자연어 텍스트로 설명해주세요. "
                        + "다음 항목을 반드시 포함해야 합니다: 연령대와 성별에 따른 말투 특징, 메시지 길이, 이모티콘 사용 패턴, 존댓말/반말 사용 경향, "
                        + "줄임말 사용 빈도, 주로 사용하는 표현, 성격적 특성, 관심사, 응답 패턴. "
                        + "JSON 형식이 아닌 자연어 텍스트로 작성해주세요.";
                
                // LLM에 전송할 프롬프트 준비
                String prompt = "다음은 사용자의 설문 응답과 예시 메시지를 압축한 JSON 데이터입니다. "
                        + "이 데이터를 분석하여 사용자의 페르소나를 자연어 텍스트로 설명해주세요:\n\n" 
                        + compressedData;
                
                // LLM API 호출
                mOllamaApiService.generateCompletionAsync(
                        Constants.DEFAULT_LLM_MODEL,
                        prompt,
                        systemPrompt,
                        getDefaultOptions(),
                        new OllamaApiService.OllamaApiCallback() {
                            @Override
                            public void onSuccess(String response) {
                                try {
                                    // LLM 응답 파싱
                                    String personaText = parseResponse(response);
                                    LogUtil.d(TAG, "LLM 페르소나 분석 결과: " + personaText.substring(0, Math.min(100, personaText.length())) + "...");
                                    
                                    // UserPersona 객체 생성
                                    UserPersona persona = createPersonaFromText(personaText, questionAnswers, exampleResponses);
                                    
                                    // 메인 스레드에서 콜백 호출
                                    mMainHandler.post(() -> callback.onAnalysisComplete(persona));
                                } catch (Exception e) {
                                    LogUtil.e(TAG, "LLM 응답 처리 중 오류: " + e.getMessage(), e);
                                    mMainHandler.post(() -> callback.onAnalysisFailed("LLM 응답 처리 중 오류가 발생했습니다: " + e.getMessage()));
                                }
                            }

                            @Override
                            public void onFailure(String errorMessage) {
                                LogUtil.e(TAG, "LLM 요청 실패: " + errorMessage);
                                
                                // 실패 시 로컬에서 처리하는 방식으로 폴백
                                try {
                                    UserPersona fallbackPersona = createFallbackPersona(questionAnswers, exampleResponses);
                                    mMainHandler.post(() -> callback.onAnalysisComplete(fallbackPersona));
                                } catch (Exception e) {
                                    mMainHandler.post(() -> callback.onAnalysisFailed("페르소나 생성에 실패했습니다: " + errorMessage));
                                }
                            }
                        });
                
            } catch (Exception e) {
                LogUtil.e(TAG, "페르소나 분석 요청 준비 중 오류: " + e.getMessage(), e);
                mMainHandler.post(() -> callback.onAnalysisFailed("페르소나 분석 준비 중 오류가 발생했습니다: " + e.getMessage()));
            }
        });
    }
    
    /**
     * 페르소나 데이터를 압축된 JSON 형태로 변환
     */
    private JSONObject compressPersonaData(Map<String, String> questionAnswers,
                                          Map<String, String> exampleResponses) throws JSONException {
        JSONObject data = new JSONObject();
        
        // 설문 응답 추가
        JSONObject answers = new JSONObject();
        for (Map.Entry<String, String> entry : questionAnswers.entrySet()) {
            answers.put(entry.getKey(), entry.getValue());
        }
        data.put("questionAnswers", answers);
        
        // 예시 응답 추가
        JSONObject examples = new JSONObject();
        for (Map.Entry<String, String> entry : exampleResponses.entrySet()) {
            examples.put(entry.getKey(), entry.getValue());
        }
        data.put("exampleResponses", examples);
        
        return data;
    }
    
    /**
     * LLM 응답에서 페르소나 텍스트 추출
     */
    private String parseResponse(String jsonResponse) {
        try {
            JSONObject response = new JSONObject(jsonResponse);
            return response.getString("response");
        } catch (JSONException e) {
            LogUtil.e(TAG, "JSON 파싱 오류, 원본 텍스트 반환: " + e.getMessage());
            return jsonResponse; // 파싱 실패 시 원본 텍스트 반환
        }
    }
    
    /**
     * LLM 생성 텍스트로부터 페르소나 객체 생성
     */
    private UserPersona createPersonaFromText(String personaText, 
                                             Map<String, String> questionAnswers,
                                             Map<String, String> exampleResponses) {
        UserPersona persona = new UserPersona();
        
        // ID 설정
        persona.setId(1);
        
        // 텍스트 정리
        personaText = cleanupText(personaText);
        
        // 주요 인구통계학적 정보 설정
        persona.setAgeGroup(getOrDefault(questionAnswers, "연령대를 알려주세요.", ""));
        persona.setGender(getOrDefault(questionAnswers, "성별을 알려주세요.", ""));
        persona.setOccupation(getOrDefault(questionAnswers, "직업이나 학업 분야를 알려주세요.", ""));
        
        // 예시 응답 저장
        persona.setExampleResponses(exampleResponses);
        
        // 페르소나 텍스트 저장
        persona.setPersonaSummary(personaText);
        
        // 타임스탬프 업데이트
        persona.setCreatedAt(System.currentTimeMillis());
        persona.setUpdatedAt(System.currentTimeMillis());
        
        return persona;
    }
    
    /**
     * LLM 요청 실패 시 사용할 폴백 페르소나 생성
     */
    private UserPersona createFallbackPersona(Map<String, String> questionAnswers,
                                             Map<String, String> exampleResponses) {
        UserPersona persona = new UserPersona();
        
        // ID 설정
        persona.setId(1);
        
        // 기본 데이터 설정
        persona.setAgeGroup(getOrDefault(questionAnswers, "연령대를 알려주세요.", ""));
        persona.setGender(getOrDefault(questionAnswers, "성별을 알려주세요.", ""));
        persona.setOccupation(getOrDefault(questionAnswers, "직업이나 학업 분야를 알려주세요.", ""));
        
        // 예시 응답 저장
        persona.setExampleResponses(exampleResponses);
        
        // 기본 페르소나 요약 생성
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
        summaryBuilder.append(" 사용합니다. 이 페르소나는 LLM 분석 실패로 인해 기본 정보만 포함합니다.");
        
        persona.setPersonaSummary(summaryBuilder.toString());
        
        return persona;
    }
    
    /**
     * LLM 요청 기본 옵션 설정
     */
    private Map<String, Object> getDefaultOptions() {
        Map<String, Object> options = new HashMap<>();
        options.put("temperature", 0.7);  // 적절한 창의성
        options.put("top_p", 0.95);       // 다양한 표현 허용
        options.put("max_tokens", 1000);  // 충분한 응답 길이
        return options;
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
     * 텍스트 정리
     */
    private String cleanupText(String text) {
        if (text == null) {
            return "";
        }
        
        // 여러 줄 줄바꿈 제거, 앞뒤 공백 제거
        return text.replaceAll("\\n{2,}", "\n")
                .trim();
    }
}