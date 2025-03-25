// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/ui/UserPersonaQuestionFragment.java
package com.siusiu.screenshot.modules.persona.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.siusiu.screenshot.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserPersonaQuestionFragment extends Fragment {

    private TextView tvQuestionTitle;
    private TextView tvQuestion;
    private RadioGroup radioGroup;
    private TextInputLayout textInputLayout;
    private TextInputEditText etAnswer;
    private ChipGroup chipGroup;

    private String sectionTitle;
    private String question;
    private List<String> options;
    private boolean isMultiChoice;
    private boolean isFreeText;

    private Set<String> selectedChips = new HashSet<>();
    private String userAnswer = "";

    public static UserPersonaQuestionFragment newInstance(String sectionTitle, String question,
                                                          String[] options, boolean isMultiChoice,
                                                          boolean isFreeText) {
        UserPersonaQuestionFragment fragment = new UserPersonaQuestionFragment();
        Bundle args = new Bundle();
        args.putString("sectionTitle", sectionTitle);
        args.putString("question", question);
        args.putStringArray("options", options);
        args.putBoolean("isMultiChoice", isMultiChoice);
        args.putBoolean("isFreeText", isFreeText);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            sectionTitle = getArguments().getString("sectionTitle", "");
            question = getArguments().getString("question", "");
            String[] optionsArray = getArguments().getStringArray("options");
            options = optionsArray != null ? Arrays.asList(optionsArray) : new ArrayList<>();
            isMultiChoice = getArguments().getBoolean("isMultiChoice", false);
            isFreeText = getArguments().getBoolean("isFreeText", false);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_persona_question, container, false);

        tvQuestionTitle = view.findViewById(R.id.tvQuestionTitle);
        tvQuestion = view.findViewById(R.id.tvQuestion);
        radioGroup = view.findViewById(R.id.radioGroup);
        textInputLayout = view.findViewById(R.id.textInputLayout);
        etAnswer = view.findViewById(R.id.etAnswer);
        chipGroup = view.findViewById(R.id.chipGroup);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 설정 업데이트
        tvQuestionTitle.setText(sectionTitle);
        tvQuestion.setText(question);

        // 타입에 따라 적절한 UI 표시
        if (isFreeText) {
            textInputLayout.setVisibility(View.VISIBLE);
        } else if (isMultiChoice) {
            chipGroup.setVisibility(View.VISIBLE);
            setupChips();
        } else {
            radioGroup.setVisibility(View.VISIBLE);
            setupRadioButtons();
        }
    }

    private void setupRadioButtons() {
        radioGroup.removeAllViews();
        for (String option : options) {
            RadioButton radioButton = new RadioButton(getContext());
            radioButton.setText(option);
            radioButton.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    userAnswer = option;
                }
            });
            radioGroup.addView(radioButton);
        }
    }

    private void setupChips() {
        chipGroup.removeAllViews();
        for (String option : options) {
            Chip chip = new Chip(getContext());
            chip.setText(option);
            chip.setCheckable(true);
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedChips.add(option);
                } else {
                    selectedChips.remove(option);
                }
            });
            chipGroup.addView(chip);
        }
    }

    public String getUserAnswer() {
        if (isFreeText) {
            return etAnswer.getText() != null ? etAnswer.getText().toString() : "";
        } else if (isMultiChoice) {
            return String.join(", ", selectedChips);
        } else {
            return userAnswer;
        }
    }

    public boolean isAnswered() {
        if (isFreeText) {
            return etAnswer.getText() != null && !etAnswer.getText().toString().trim().isEmpty();
        } else if (isMultiChoice) {
            return !selectedChips.isEmpty();
        } else {
            return !userAnswer.isEmpty();
        }
    }
}