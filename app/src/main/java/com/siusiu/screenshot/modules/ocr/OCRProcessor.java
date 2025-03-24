package com.siusiu.screenshot.modules.ocr;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.siusiu.screenshot.utils.Constants;
import com.siusiu.screenshot.utils.LogUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * OCR 텍스트 인식 처리를 담당하는 클래스
 */
public class OCRProcessor {
    private static final String TAG = "OCRProcessor";

    private Context mContext;
    private TextRecognizer mLatinTextRecognizer;
    private TextRecognizer mKoreanTextRecognizer;
    private Executor mExecutor;

    // OCR 결과 콜백 인터페이스
    public interface OCRCallback {
        void onSuccess(String extractedText);
        void onFailure(String errorMessage);
    }

    /**
     * 생성자
     * @param context 컨텍스트
     */
    public OCRProcessor(Context context) {
        mContext = context;
        // 라틴 문자용 인식기 (영어 등)
        mLatinTextRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        // 한국어용 인식기
        mKoreanTextRecognizer = TextRecognition.getClient(new KoreanTextRecognizerOptions.Builder().build());
        mExecutor = Executors.newSingleThreadExecutor();
    }

    /**
     * 비트맵 이미지에서 텍스트 추출
     * @param bitmap 이미지 비트맵
     * @param callback 콜백 리스너
     */
    public void recognizeText(Bitmap bitmap, OCRCallback callback) {
        if (bitmap == null) {
            callback.onFailure("이미지가 없습니다");
            return;
        }

        mExecutor.execute(() -> {
            try {
                InputImage image = InputImage.fromBitmap(bitmap, 0);
                // 한국어와 영어를 모두 인식하기 위해 두 인식기 모두 사용
                processMultiLanguageOCR(image, callback);
            } catch (Exception e) {
                LogUtil.e(TAG, "이미지 처리 중 오류 발생", e);
                callback.onFailure("이미지 처리 중 오류 발생: " + e.getMessage());
            }
        });
    }

    /**
     * 이미지 파일에서 텍스트 추출
     * @param imageFile 이미지 파일
     * @param callback 콜백 리스너
     */
    public void recognizeText(File imageFile, OCRCallback callback) {
        if (imageFile == null || !imageFile.exists()) {
            callback.onFailure("이미지 파일이 없습니다");
            return;
        }

        mExecutor.execute(() -> {
            try {
                InputImage image = InputImage.fromFilePath(mContext, Uri.fromFile(imageFile));
                // 한국어와 영어를 모두 인식하기 위해 두 인식기 모두 사용
                processMultiLanguageOCR(image, callback);
            } catch (Exception e) {
                LogUtil.e(TAG, "이미지 파일 처리 중 오류 발생", e);
                callback.onFailure("이미지 파일 처리 중 오류 발생: " + e.getMessage());
            }
        });
    }

    /**
     * 다중 언어 OCR 처리
     * 한국어와 라틴 문자를 모두 인식하는 메서드
     * @param image 입력 이미지
     * @param callback 콜백 리스너
     */
    private void processMultiLanguageOCR(InputImage image, OCRCallback callback) {
        List<Text> textResults = new ArrayList<>();
        final int[] completionCount = {0};

        // 라틴 문자 인식
        mLatinTextRecognizer.process(image)
                .addOnSuccessListener(latinText -> {
                    textResults.add(latinText);
                    completionCount[0]++;
                    checkAllComplete(textResults, completionCount[0], callback);
                })
                .addOnFailureListener(e -> {
                    LogUtil.e(TAG, "라틴 문자 OCR 처리 실패", e);
                    completionCount[0]++;
                    checkAllComplete(textResults, completionCount[0], callback);
                });

        // 한국어 인식
        mKoreanTextRecognizer.process(image)
                .addOnSuccessListener(koreanText -> {
                    textResults.add(koreanText);
                    completionCount[0]++;
                    checkAllComplete(textResults, completionCount[0], callback);
                })
                .addOnFailureListener(e -> {
                    LogUtil.e(TAG, "한국어 OCR 처리 실패", e);
                    completionCount[0]++;
                    checkAllComplete(textResults, completionCount[0], callback);
                });
    }

    /**
     * 모든 OCR 처리 완료 확인 및 결과 병합
     */
    private void checkAllComplete(List<Text> textResults, int completionCount, OCRCallback callback) {
        // 두 인식기 모두 완료된 경우
        if (completionCount >= 2) {
            // 결과가 없는 경우
            if (textResults.isEmpty()) {
                callback.onFailure("텍스트를 찾을 수 없습니다");
                return;
            }

            // 결과 병합
            StringBuilder combinedText = new StringBuilder();
            for (Text text : textResults) {
                String processedText = processTextBlocks(text);
                if (!processedText.isEmpty()) {
                    combinedText.append(processedText).append("\n");
                }
            }

            String finalText = combinedText.toString().trim();
            if (finalText.isEmpty()) {
                callback.onFailure("텍스트를 찾을 수 없습니다");
            } else {
                callback.onSuccess(finalText);
            }
        }
    }

    /**
     * 인식된 텍스트 블록 처리
     * @param text 인식된 텍스트 객체
     * @return 추출된 텍스트 문자열
     */
    @NonNull
    private String processTextBlocks(Text text) {
        StringBuilder result = new StringBuilder();

        for (Text.TextBlock block : text.getTextBlocks()) {
            float confidence = 1.0f; // ML Kit은 블록 단위 정확도를 제공하지 않음

            // 정확도가 임계값 이상인 경우에만 처리
            if (confidence >= Constants.OCR_TEXT_CONFIDENCE_THRESHOLD) {
                result.append(block.getText()).append("\n");

                // 행 단위 텍스트 처리
                for (Text.Line line : block.getLines()) {
                    LogUtil.v(TAG, "텍스트 줄: " + line.getText());

                    // 요소 단위 텍스트 처리 (디버깅용)
                    for (Text.Element element : line.getElements()) {
                        LogUtil.v(TAG, "텍스트 요소: " + element.getText());
                    }
                }
            }
        }

        // 최대 길이 제한
        String extractedText = result.toString().trim();
        if (extractedText.length() > Constants.MAX_TEXT_LENGTH) {
            extractedText = extractedText.substring(0, Constants.MAX_TEXT_LENGTH);
        }

        LogUtil.d(TAG, "추출된 텍스트 (일부): " +
                (extractedText.length() > 100 ? extractedText.substring(0, 100) + "..." : extractedText));

        return extractedText;
    }

    /**
     * 리소스 정리
     */
    public void cleanup() {
        if (mLatinTextRecognizer != null) {
            mLatinTextRecognizer.close();
            mLatinTextRecognizer = null;
        }

        if (mKoreanTextRecognizer != null) {
            mKoreanTextRecognizer.close();
            mKoreanTextRecognizer = null;
        }
    }
}