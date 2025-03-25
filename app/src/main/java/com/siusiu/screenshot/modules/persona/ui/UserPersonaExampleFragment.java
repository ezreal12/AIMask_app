// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/ui/UserPersonaExampleFragment.java
package com.siusiu.screenshot.modules.persona.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;
import com.siusiu.screenshot.R;

public class UserPersonaExampleFragment extends Fragment {

    private TextView tvExampleTitle;
    private TextView tvInstructions;
    private TextView tvExampleSituation;
    private TextView tvExampleMessage;
    private TextInputEditText etExampleResponse;

    private String situation;
    private String message;

    public static UserPersonaExampleFragment newInstance(String situation, String message) {
        UserPersonaExampleFragment fragment = new UserPersonaExampleFragment();
        Bundle args = new Bundle();
        args.putString("situation", situation);
        args.putString("message", message);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            situation = getArguments().getString("situation", "");
            message = getArguments().getString("message", "");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_persona_example, container, false);

        tvExampleTitle = view.findViewById(R.id.tvExampleTitle);
        tvInstructions = view.findViewById(R.id.tvInstructions);
        tvExampleSituation = view.findViewById(R.id.tvExampleSituation);
        tvExampleMessage = view.findViewById(R.id.tvExampleMessage);
        etExampleResponse = view.findViewById(R.id.etExampleResponse);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvExampleSituation.setText("상황: " + situation);
        tvExampleMessage.setText(message);
    }

    public String getUserResponse() {
        return etExampleResponse.getText() != null ? etExampleResponse.getText().toString() : "";
    }

    public boolean isAnswered() {
        return etExampleResponse.getText() != null &&
                !etExampleResponse.getText().toString().trim().isEmpty();
    }

    public String getSituation() {
        return situation;
    }

    public String getMessage() {
        return message;
    }
}