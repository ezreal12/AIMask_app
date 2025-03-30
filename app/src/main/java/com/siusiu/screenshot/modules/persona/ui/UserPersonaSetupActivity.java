// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/ui/UserPersonaSetupActivity.java
package com.siusiu.screenshot.modules.persona.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.siusiu.screenshot.MainActivity;
import com.siusiu.screenshot.R;
import com.siusiu.screenshot.modules.persona.analyzer.PersonaAnalyzer;
import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.modules.persona.repo.UserPersonaRepository;
import com.siusiu.screenshot.utils.LogUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserPersonaSetupActivity extends AppCompatActivity {
    private static final String TAG = "UserPersonaSetupActivity";

    // 단계 상수
    private static final int STEP_QUESTIONS_BASIC = 0;
    private static final int STEP_QUESTIONS_COMMUNICATION = 1;
    private static final int STEP_QUESTIONS_PERSONALITY = 2;
    private static final int STEP_EXAMPLES = 3;
    private static final int STEP_ANALYZING = 4;
    private static final int STEP_RESULT = 5;

    // 뷰 요소
    private Toolbar toolbar;
    private TextView tvProgress;
    private Button btnNext;

    // 현재 단계
    private int currentStep = STEP_QUESTIONS_BASIC;

    // 저장된 응답
    private Map<String, String> questionAnswers = new HashMap<>();
    private Map<String, String> exampleResponses = new HashMap<>();

    // 질문 리스트
    private List<QuestionData> basicQuestions = new ArrayList<>();
    private List<QuestionData> communicationQuestions = new ArrayList<>();
    private List<QuestionData> personalityQuestions = new ArrayList<>();

    // 예시 메시지 리스트
    private List<ExampleData> exampleMessages = new ArrayList<>();

    // 현재 질문 인덱스
    private int currentQuestionIndex = 0;

    // 페르소나 분석기 및 리포지토리
    private PersonaAnalyzer personaAnalyzer;
    private UserPersonaRepository personaRepository;

    // 결과 페르소나
    private UserPersona resultPersona;

    // 현재 질문/예시 프래그먼트
    private Fragment currentFragment;

    // 저장 진행 중 플래그
    private boolean isSaving = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_persona_setup);

        // 뷰 초기화
        toolbar = findViewById(R.id.toolbar);
        tvProgress = findViewById(R.id.tvProgress);
        btnNext = findViewById(R.id.btnNext);

        // 툴바 설정
        setSupportActionBar(toolbar);

        // 리포지토리 및 분석기 초기화
        personaRepository = UserPersonaRepository.getInstance(this);
        personaAnalyzer = new PersonaAnalyzer(this);

        // 질문 및 예시 초기화
        initQuestions();
        initExamples();

        // 버튼 클릭 리스너
        btnNext.setOnClickListener(v -> onNextButtonClicked());

        // 첫 질문 표시
        showQuestion(0);
    }

    /**
     * 질문 데이터 초기화
     */
    private void initQuestions() {
        // 기본 정보 질문
        basicQuestions.add(new QuestionData(
                "기본 정보",
                "연령대를 알려주세요.",
                new String[]{"10대", "20대", "30대", "40대", "50대 이상"},
                false,
                false
        ));

        basicQuestions.add(new QuestionData(
                "기본 정보",
                "성별을 알려주세요.",
                new String[]{"남성", "여성", "기타", "응답하지 않음"},
                false,
                false
        ));

        basicQuestions.add(new QuestionData(
                "기본 정보",
                "직업이나 학업 분야를 알려주세요.",
                null,
                false,
                true
        ));

        basicQuestions.add(new QuestionData(
                "기본 정보",
                "주로 사용하는 메신저나 채팅 앱은 무엇인가요?",
                new String[]{"카카오톡", "라인", "텔레그램", "페이스북 메신저", "인스타그램 DM", "기타"},
                true,
                false
        ));

        basicQuestions.add(new QuestionData(
                "기본 정보",
                "하루에 메시지를 얼마나 자주 보내시나요?",
                new String[]{"거의 보내지 않음", "가끔 (5-10개)", "자주 (10-30개)", "매우 자주 (30개 이상)"},
                false,
                false
        ));

        // 커뮤니케이션 스타일 질문
        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "메시지 작성 시 주로 어떤 스타일을 선호하시나요?",
                new String[]{"짧고 간결하게", "자세하고 구체적으로", "상황에 따라 다름"},
                false,
                false
        ));

        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "이모티콘이나 이모지를 얼마나 자주 사용하시나요?",
                new String[]{"거의 사용하지 않음", "가끔 사용", "자주 사용", "매우 자주 사용"},
                false,
                false
        ));

        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "문장을 마칠 때 주로 어떤 표현을 사용하시나요?",
                new String[]{"말줄임표(...)", "느낌표(!)", "물음표(?)", "특별한 것 없음"},
                true,
                false
        ));

        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "메시지에서 존댓말과 반말 중 주로 어떤 것을 사용하시나요?",
                new String[]{"주로 존댓말", "주로 반말", "상대방에 따라 다름"},
                false,
                false
        ));

        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "메시지에 줄임말(ㅇㅇ, ㄱㄱ 등)을 얼마나 자주 사용하시나요?",
                new String[]{"거의 사용하지 않음", "가끔 사용", "자주 사용", "매우 자주 사용"},
                false,
                false
        ));

        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "영어나 외국어 표현을 메시지에 얼마나 자주 섞어 쓰시나요?",
                new String[]{"거의 사용하지 않음", "가끔 사용", "자주 사용", "매우 자주 사용"},
                false,
                false
        ));

        communicationQuestions.add(new QuestionData(
                "커뮤니케이션 스타일",
                "맞춤법을 얼마나 신경 쓰시나요?",
                new String[]{"매우 신경 씀", "어느 정도 신경 씀", "거의 신경 쓰지 않음"},
                false,
                false
        ));

        // 성격 및 관심사 질문
        personalityQuestions.add(new QuestionData(
                "성격 및 관심사",
                "새로운 사람과 대화할 때 주로 어떤 태도를 보이시나요?",
                new String[]{"적극적이고 활발함", "조용하고 신중함", "상황에 따라 다름"},
                false,
                false
        ));

        personalityQuestions.add(new QuestionData(
                "성격 및 관심사",
                "대화에서 유머나 농담을 얼마나 자주 사용하시나요?",
                new String[]{"거의 사용하지 않음", "가끔 사용", "자주 사용", "매우 자주 사용"},
                false,
                false
        ));

        personalityQuestions.add(new QuestionData(
                "성격 및 관심사",
                "주로 관심을 갖는 주제나 분야는 무엇인가요?",
                null,
                false,
                true
        ));

        personalityQuestions.add(new QuestionData(
                "성격 및 관심사",
                "온라인에서 정보나 뉴스를 주로 어디서 얻으시나요?",
                new String[]{"SNS", "뉴스 앱", "포털사이트", "유튜브", "블로그", "기타"},
                true,
                false
        ));

        personalityQuestions.add(new QuestionData(
                "성격 및 관심사",
                "대화 중 갈등이나 의견 차이가 있을 때 주로 어떻게 반응하시나요?",
                new String[]{"솔직하게 의견을 표현", "상대방 의견 존중", "주제 전환", "대화 회피"},
                false,
                false
        ));
    }

    /**
     * 예시 메시지 초기화
     */
    private void initExamples() {
        exampleMessages.add(new ExampleData(
                "친구의 약속 요청",
                "이번 주말에 시간 있어? 우리 오랜만에 만나서 밥 먹자!"
        ));

        exampleMessages.add(new ExampleData(
                "업무/학업 관련 질문",
                "프로젝트 자료 언제까지 보내주실 수 있을까요? 내일 회의 전까지 필요합니다."
        ));

        exampleMessages.add(new ExampleData(
                "의견 요청",
                "요즘 넷플릭스에서 인기 있는 '더 글로리'라는 드라마 봤어? 어땠어?"
        ));

        exampleMessages.add(new ExampleData(
                "감정적 상황",
                "오늘 발표 정말 잘했어! 완전 대박이었어. 준비 많이 했나봐."
        ));

        exampleMessages.add(new ExampleData(
                "불만 상황",
                "죄송합니다만, 주문하신 상품이 품절되어 배송이 3일 정도 지연될 예정입니다."
        ));

        exampleMessages.add(new ExampleData(
                "일상적인 질문",
                "오늘 점심 뭐 먹었어?"
        ));

        exampleMessages.add(new ExampleData(
                "도움 요청",
                "이 엑셀 파일 어떻게 여는지 알려줄 수 있어? 자꾸 오류가 나서..."
        ));
    }

    /**
     * 다음 버튼 클릭 이벤트 처리
     */
    private void onNextButtonClicked() {
        switch (currentStep) {
            case STEP_QUESTIONS_BASIC:
            case STEP_QUESTIONS_COMMUNICATION:
            case STEP_QUESTIONS_PERSONALITY:
                handleQuestionNext();
                break;

            case STEP_EXAMPLES:
                handleExampleNext();
                break;

            case STEP_ANALYZING:
                // 분석 중에는 아무것도 하지 않음
                break;

            case STEP_RESULT:
                // 결과 화면에서는 완료하고 메인 화면으로 이동
                navigateToMainActivity();
                break;
        }
    }

    /**
     * 메인 액티비티로 이동
     */
    private void navigateToMainActivity() {
        // 완료 버튼 중복 클릭 방지
        btnNext.setEnabled(false);
        
        // 정상적으로 저장되었는지 확인
        personaRepository.hasPersona(hasPersona -> {
            if (hasPersona) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            } else {
                // 저장 실패 시 재시도
                LogUtil.w(TAG, "페르소나가 저장되지 않았습니다. 다시 저장을 시도합니다.");
                savePersona();
                Toast.makeText(this, "설정 저장 중입니다. 잠시만 기다려주세요.", Toast.LENGTH_SHORT).show();
                
                // 버튼 다시 활성화
                new Handler().postDelayed(() -> {
                    btnNext.setEnabled(true);
                }, 1500);
            }
        });
    }

    /**
     * 질문 단계에서 다음 버튼 처리
     */
    private void handleQuestionNext() {
        // 현재 프래그먼트가 UserPersonaQuestionFragment인지 확인
        if (currentFragment instanceof UserPersonaQuestionFragment) {
            UserPersonaQuestionFragment fragment = (UserPersonaQuestionFragment) currentFragment;

            // 응답 확인
            if (!fragment.isAnswered()) {
                Toast.makeText(this, "질문에 답변해주세요.", Toast.LENGTH_SHORT).show();
                return;
            }

            // 응답 저장
            List<QuestionData> currentQuestions = getCurrentQuestionList();
            QuestionData currentQuestion = currentQuestions.get(currentQuestionIndex);
            questionAnswers.put(currentQuestion.question, fragment.getUserAnswer());

            // 다음 질문 또는 다음 단계로 이동
            currentQuestionIndex++;
            if (currentQuestionIndex < currentQuestions.size()) {
                // 같은 카테고리 내 다음 질문
                showQuestion(currentQuestionIndex);
            } else {
                // 다음 단계로
                currentQuestionIndex = 0;
                currentStep++;

                if (currentStep <= STEP_QUESTIONS_PERSONALITY) {
                    showQuestion(0);
                } else {
                    // 예시 단계로 이동
                    showExample(0);
                }
            }
        }
    }

    /**
     * 예시 단계에서 다음 버튼 처리
     */
    private void handleExampleNext() {
        // 현재 프래그먼트가 UserPersonaExampleFragment인지 확인
        if (currentFragment instanceof UserPersonaExampleFragment) {
            UserPersonaExampleFragment fragment = (UserPersonaExampleFragment) currentFragment;

            // 응답 확인
            if (!fragment.isAnswered()) {
                Toast.makeText(this, "예시 메시지에 답변해주세요.", Toast.LENGTH_SHORT).show();
                return;
            }

            // 응답 저장
            exampleResponses.put(fragment.getSituation(), fragment.getUserResponse());

            // 다음 예시 또는 분석 단계로 이동
            currentQuestionIndex++;
            if (currentQuestionIndex < exampleMessages.size()) {
                // 다음 예시
                showExample(currentQuestionIndex);
            } else {
                // 분석 단계로
                startPersonaAnalysis();
            }
        }
    }

    /**
     * 현재 단계에 따른 질문 리스트 반환
     */
    private List<QuestionData> getCurrentQuestionList() {
        switch (currentStep) {
            case STEP_QUESTIONS_BASIC:
                return basicQuestions;
            case STEP_QUESTIONS_COMMUNICATION:
                return communicationQuestions;
            case STEP_QUESTIONS_PERSONALITY:
                return personalityQuestions;
            default:
                return new ArrayList<>();
        }
    }

    /**
     * 질문 표시
     */
    private void showQuestion(int index) {
        List<QuestionData> questions = getCurrentQuestionList();
        if (index < questions.size()) {
            QuestionData questionData = questions.get(index);

            UserPersonaQuestionFragment fragment = UserPersonaQuestionFragment.newInstance(
                    questionData.sectionTitle,
                    questionData.question,
                    questionData.options,
                    questionData.isMultiChoice,
                    questionData.isFreeText
            );

            currentFragment = fragment;
            replaceFragment(fragment);

            // 진행 상황 업데이트
            updateProgress();
        }
    }

    /**
     * 예시 메시지 표시
     */
    private void showExample(int index) {
        if (index < exampleMessages.size()) {
            ExampleData exampleData = exampleMessages.get(index);

            UserPersonaExampleFragment fragment = UserPersonaExampleFragment.newInstance(
                    exampleData.situation,
                    exampleData.message
            );

            currentFragment = fragment;
            replaceFragment(fragment);

            // 진행 상황 업데이트
            currentStep = STEP_EXAMPLES;
            updateProgress();
        }
    }

    /**
     * 페르소나 분석 시작
     */
    private void startPersonaAnalysis() {
        // 분석 중 화면 표시
        currentStep = STEP_ANALYZING;
        showAnalyzingScreen();

        // 버튼 비활성화
        btnNext.setEnabled(false);

        // 페르소나 분석 요청
        personaAnalyzer.analyzePersona(questionAnswers, exampleResponses, new PersonaAnalyzer.PersonaAnalysisCallback() {
            @Override
            public void onAnalysisComplete(UserPersona persona) {
                // UI 스레드에서 결과 처리
                runOnUiThread(() -> {
                    resultPersona = persona;
                    savePersona();
                    showResultScreen();
                    btnNext.setEnabled(true);
                    btnNext.setText("완료");
                });
            }

            @Override
            public void onAnalysisFailed(String errorMessage) {
                // UI 스레드에서 오류 처리
                runOnUiThread(() -> {
                    Toast.makeText(UserPersonaSetupActivity.this,
                            "페르소나 분석 실패: " + errorMessage, Toast.LENGTH_LONG).show();
                    // 기본 페르소나 생성 및 저장
                    resultPersona = createDefaultPersona();
                    savePersona();
                    showResultScreen();
                    btnNext.setEnabled(true);
                    btnNext.setText("완료");
                });
            }
        });
    }

    /**
     * 분석 중 화면 표시
     */
    private void showAnalyzingScreen() {
        Fragment fragment = new Fragment(R.layout.fragment_persona_analyzing);
        currentFragment = fragment;
        replaceFragment(fragment);

        // 진행 상황 업데이트
        updateProgress();
    }


    /**
     * 결과 화면 표시
     */
    private void showResultScreen() {
        Fragment fragment = new Fragment(R.layout.fragment_persona_result);
        currentFragment = fragment;
        replaceFragment(fragment);

        // 진행 상황 업데이트
        currentStep = STEP_RESULT;
        updateProgress();
        
        // 버튼 텍스트 업데이트
        btnNext.setText("완료");
        btnNext.setEnabled(true);

        // 프래그먼트 뷰가 생성된 후에 결과 표시를 위해 post 사용
        View fragmentView = fragment.getView();
        if (fragmentView != null) {
            fragmentView.post(() -> updateResultView(fragmentView));
        } else {
            // 뷰가 아직 생성되지 않은 경우를 대비해 지연 처리
            new Handler().postDelayed(() -> {
                View view = fragment.getView();
                if (view != null) {
                    updateResultView(view);
                } else {
                    LogUtil.e(TAG, "결과 화면 표시 오류: 프래그먼트 뷰가 null입니다");
                    Toast.makeText(this, "페르소나 분석이 완료되었습니다.", Toast.LENGTH_SHORT).show();
                }
            }, 300);
        }
    }

    private void updateResultView(View view) {
        if (resultPersona != null) {
            try {
                TextView tvPersonaSummary = view.findViewById(R.id.tvPersonaSummary);
                TextView tvCommunicationStyle = view.findViewById(R.id.tvCommunicationStyle);

                if (tvPersonaSummary != null) {
                    String summary = resultPersona.getPersonaSummary();
                    if (summary != null && !summary.isEmpty()) {
                        tvPersonaSummary.setText(summary);
                    } else {
                        tvPersonaSummary.setText("기본 페르소나: 설문 응답을 바탕으로 생성되었습니다.");
                    }
                }

                // 커뮤니케이션 스타일 요약
                if (tvCommunicationStyle != null) {
                    StringBuilder styleBuilder = new StringBuilder();
                    styleBuilder.append("• 메시지 스타일: ")
                            .append(questionAnswers.getOrDefault("메시지 작성 시 주로 어떤 스타일을 선호하시나요?", "상황에 따라 다름"))
                            .append("\n");

                    styleBuilder.append("• 이모티콘 사용: ")
                            .append(questionAnswers.getOrDefault("이모티콘이나 이모지를 얼마나 자주 사용하시나요?", "가끔 사용"))
                            .append("\n");

                    styleBuilder.append("• 문체: ")
                            .append(questionAnswers.getOrDefault("메시지에서 존댓말과 반말 중 주로 어떤 것을 사용하시나요?", "상대방에 따라 다름"))
                            .append("\n");

                    styleBuilder.append("• 줄임말 사용: ")
                            .append(questionAnswers.getOrDefault("메시지에 줄임말(ㅇㅇ, ㄱㄱ 등)을 얼마나 자주 사용하시나요?", "가끔 사용"));

                    tvCommunicationStyle.setText(styleBuilder.toString());
                }
            } catch (Exception e) {
                LogUtil.e(TAG, "결과 화면 UI 갱신 중 오류: " + e.getMessage(), e);
            }
        }
    }

    /**
     * 기본 페르소나 생성 (분석 실패 시)
     */
    private UserPersona createDefaultPersona() {
        UserPersona persona = new UserPersona();
        persona.setId(1);
        persona.setPersonaSummary("기본 페르소나입니다. 설문 응답을 바탕으로 생성되었으나, 세부 분석은 실패했습니다.");

        // 기본 데이터 설정
        if (questionAnswers.containsKey("연령대를 알려주세요.")) {
            persona.setAgeGroup(questionAnswers.get("연령대를 알려주세요."));
        }

        if (questionAnswers.containsKey("성별을 알려주세요.")) {
            persona.setGender(questionAnswers.get("성별을 알려주세요."));
        }

        if (questionAnswers.containsKey("직업이나 학업 분야를 알려주세요.")) {
            persona.setOccupation(questionAnswers.get("직업이나 학업 분야를 알려주세요."));
        }

        // 예시 응답 저장
        persona.setExampleResponses(exampleResponses);

        return persona;
    }

    /**
     * 페르소나 저장
     */
    private void savePersona() {
        if (resultPersona != null && !isSaving) {
            isSaving = true; // 저장 진행 중 플래그 설정

            UserPersonaRepository repository = UserPersonaRepository.getInstance(this);
            repository.insert(resultPersona, success -> {
                isSaving = false; // 저장 완료 플래그 해제
                if (success) {
                    LogUtil.d(TAG, "페르소나 저장 성공");
                    runOnUiThread(() -> {
                        Toast.makeText(UserPersonaSetupActivity.this,
                                "페르소나 설정이 완료되었습니다.", Toast.LENGTH_SHORT).show();
                    });
                } else {
                    LogUtil.e(TAG, "페르소나 저장 실패");
                    runOnUiThread(() -> {
                        Toast.makeText(UserPersonaSetupActivity.this,
                                "페르소나 저장에 실패했습니다. 다시 시도해주세요.", Toast.LENGTH_LONG).show();
                    });
                }
            });
        }
    }

    /**
     * 프래그먼트 교체
     */
    private void replaceFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
    }

    /**
     * 진행 상황 업데이트
     */
    private void updateProgress() {
        String progressText;

        switch (currentStep) {
            case STEP_QUESTIONS_BASIC:
                progressText = "기본 정보 (" + (currentQuestionIndex + 1) + "/" + basicQuestions.size() + ")";
                break;
            case STEP_QUESTIONS_COMMUNICATION:
                progressText = "커뮤니케이션 스타일 (" + (currentQuestionIndex + 1) + "/" + communicationQuestions.size() + ")";
                break;
            case STEP_QUESTIONS_PERSONALITY:
                progressText = "성격 및 관심사 (" + (currentQuestionIndex + 1) + "/" + personalityQuestions.size() + ")";
                break;
            case STEP_EXAMPLES:
                progressText = "예시 응답 (" + (currentQuestionIndex + 1) + "/" + exampleMessages.size() + ")";
                break;
            case STEP_ANALYZING:
                progressText = "분석 중...";
                break;
            case STEP_RESULT:
                progressText = "설정 완료!";
                break;
            default:
                progressText = "";
                break;
        }

        tvProgress.setText(progressText);
    }

    @Override
    public void onBackPressed() {
        // 설문 진행 중이면 취소 확인 다이얼로그 표시
        if (currentStep != STEP_RESULT) {
            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
            builder.setTitle("설정 취소")
                    .setMessage("페르소나 설정을 취소하시겠습니까? 입력한 정보가 저장되지 않습니다.")
                    .setPositiveButton("확인", (dialog, which) -> {
                        super.onBackPressed();
                    })
                    .setNegativeButton("취소", (dialog, which) -> {
                        dialog.dismiss();
                    })
                    .show();
        } else {
            // 결과 화면에서는 저장 후 메인 액티비티로 이동
            navigateToMainActivity();
        }
    }

    /**
     * 액티비티 시작 헬퍼 메서드
     */
    public static void start(Context context) {
        Intent intent = new Intent(context, UserPersonaSetupActivity.class);
        context.startActivity(intent);
    }

    /**
     * 질문 데이터 클래스
     */
    private static class QuestionData {
        String sectionTitle;
        String question;
        String[] options;
        boolean isMultiChoice;
        boolean isFreeText;

        QuestionData(String sectionTitle, String question, String[] options,
                     boolean isMultiChoice, boolean isFreeText) {
            this.sectionTitle = sectionTitle;
            this.question = question;
            this.options = options;
            this.isMultiChoice = isMultiChoice;
            this.isFreeText = isFreeText;
        }
    }

    /**
     * 예시 데이터 클래스
     */
    private static class ExampleData {
        String situation;
        String message;

        ExampleData(String situation, String message) {
            this.situation = situation;
            this.message = message;
        }
    }
}