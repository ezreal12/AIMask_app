package com.siusiu.screenshot.modules.ocr;

import android.content.Context;
import android.graphics.Bitmap;

import com.siusiu.screenshot.utils.LogUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 텍스트 추출 유틸리티 클래스
 */
public class TextExtractionUtil {
    private static final String TAG = "TextExtractionUtil";
    
    // 싱글톤 인스턴스
    private static TextExtractionUtil sInstance;
    
    // OCR 프로세서
    private OCRProcessor mOCRProcessor;
    
    /**
     * 텍스트 추출 결과 콜백 인터페이스
     */
    public interface TextExtractionCallback {
        void onTextExtracted(String extractedText);
        void onExtractionFailed(String errorMessage);
    }
    
    /**
     * 싱글톤 인스턴스 가져오기
     * @param context 컨텍스트
     * @return TextExtractionUtil 인스턴스
     */
    public static synchronized TextExtractionUtil getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new TextExtractionUtil(context.getApplicationContext());
        }
        return sInstance;
    }
    
    /**
     * 생성자
     * @param context 컨텍스트
     */
    private TextExtractionUtil(Context context) {
        mOCRProcessor = new OCRProcessor(context);
    }
    
    /**
     * 이미지에서 텍스트 추출
     * @param bitmap 이미지 비트맵
     * @param callback 결과 콜백
     */
    public void extractTextFromImage(Bitmap bitmap, TextExtractionCallback callback) {
        if (bitmap == null) {
            callback.onExtractionFailed("이미지가 없습니다");
            return;
        }
        
        LogUtil.d(TAG, "이미지에서 텍스트 추출 시작");
        
        mOCRProcessor.recognizeText(bitmap, new OCRProcessor.OCRCallback() {
            @Override
            public void onSuccess(String extractedText) {
                LogUtil.d(TAG, "텍스트 추출 성공");
                
                // 추출된 텍스트 후처리
                String processedText = processExtractedText(extractedText);
                callback.onTextExtracted(processedText);
            }
            
            @Override
            public void onFailure(String errorMessage) {
                LogUtil.e(TAG, "텍스트 추출 실패: " + errorMessage);
                callback.onExtractionFailed(errorMessage);
            }
        });
    }
    
    /**
     * 이미지 파일에서 텍스트 추출
     * @param imageFile 이미지 파일
     * @param callback 결과 콜백
     */
    public void extractTextFromImage(File imageFile, TextExtractionCallback callback) {
        if (imageFile == null || !imageFile.exists()) {
            callback.onExtractionFailed("이미지 파일이 없습니다");
            return;
        }
        
        LogUtil.d(TAG, "이미지 파일에서 텍스트 추출 시작: " + imageFile.getAbsolutePath());
        
        mOCRProcessor.recognizeText(imageFile, new OCRProcessor.OCRCallback() {
            @Override
            public void onSuccess(String extractedText) {
                LogUtil.d(TAG, "텍스트 추출 성공");
                
                // 추출된 텍스트 후처리
                String processedText = processExtractedText(extractedText);
                callback.onTextExtracted(processedText);
            }
            
            @Override
            public void onFailure(String errorMessage) {
                LogUtil.e(TAG, "텍스트 추출 실패: " + errorMessage);
                callback.onExtractionFailed(errorMessage);
            }
        });
    }

    /**
     * 추출된 텍스트 후처리
     * @param text 원본 추출 텍스트
     * @return 처리된 텍스트
     */
    private String processExtractedText(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        // 중복 텍스트 제거 (라틴 문자 인식기와 한국어 인식기가 같은 텍스트를 인식할 수 있음)
        String[] lines = text.split("\n");
        List<String> uniqueLines = new ArrayList<>();

        for (String line : lines) {
            String trimmedLine = line.trim();
            if (!trimmedLine.isEmpty() && !uniqueLines.contains(trimmedLine)) {
                uniqueLines.add(trimmedLine);
            }
        }

        // 라인 결합
        StringBuilder processed = new StringBuilder();
        for (String line : uniqueLines) {
            processed.append(line).append("\n");
        }

        // 여러 줄의 공백 제거
        String result = processed.toString().replaceAll("\\n\\s*\\n", "\n").trim();

        return result;
    }
    
    /**
     * 리소스 정리
     */
    public void cleanup() {
        if (mOCRProcessor != null) {
            mOCRProcessor.cleanup();
        }
    }
}