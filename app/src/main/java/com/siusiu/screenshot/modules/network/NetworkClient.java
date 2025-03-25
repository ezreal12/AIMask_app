package com.siusiu.screenshot.modules.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.siusiu.screenshot.utils.LogUtil;

import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 네트워크 요청을 처리하는 유틸리티 클래스입니다.
 * HTTP GET과 POST 요청을 실행하고 응답을 처리하는 기능을 제공합니다.
 */
public class NetworkClient {
    private static final String TAG = "NetworkClient";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    // 싱글톤 인스턴스
    private static NetworkClient sInstance;

    // 타임아웃 설정을 포함한 OkHttpClient 인스턴스
    private final OkHttpClient mClient;

    // 백그라운드 스레드 실행기
    private final Executor mExecutor;

    /**
     * 네트워크 응답 콜백 인터페이스
     */
    public interface NetworkCallback {
        void onSuccess(String response);
        void onFailure(String errorMessage);
    }

    /**
     * 싱글톤 인스턴스를 반환합니다.
     */
    public static synchronized NetworkClient getInstance() {
        if (sInstance == null) {
            sInstance = new NetworkClient();
        }
        return sInstance;
    }

    /**
     * 생성자
     */
    private NetworkClient() {
        mClient = new OkHttpClient.Builder()
                .connectTimeout(240, TimeUnit.SECONDS) // 연결 타임아웃
                .readTimeout(240, TimeUnit.SECONDS)    // 응답 읽기 타임아웃
                .writeTimeout(240, TimeUnit.SECONDS)   // 요청 쓰기 타임아웃
                .build();

        // 백그라운드 스레드 실행기 초기화
        mExecutor = Executors.newCachedThreadPool();
    }

    /**
     * GET 요청을 수행합니다. (비동기)
     *
     * @param url 요청 URL
     * @param callback 응답 콜백
     */
    public void getAsync(@NonNull String url, @NonNull NetworkCallback callback) {
        LogUtil.d(TAG, "비동기 GET 요청: " + url);

        mExecutor.execute(() -> {
            try {
                Request request = new Request.Builder()
                        .url(url)
                        .build();

                try (Response response = mClient.newCall(request).execute()) {
                    String result = handleResponse(response);
                    if (result != null) {
                        callback.onSuccess(result);
                    } else {
                        callback.onFailure("응답 데이터가 없습니다");
                    }
                }
            } catch (IOException e) {
                LogUtil.e(TAG, "GET 요청 실패: " + e.getMessage(), e);
                callback.onFailure("GET 요청 실패: " + e.getMessage());
            } catch (Exception e) {
                LogUtil.e(TAG, "GET 요청 중 예외 발생: " + e.getMessage(), e);
                callback.onFailure("요청 중 예외 발생: " + e.getMessage());
            }
        });
    }

    /**
     * POST 요청을 수행합니다. (비동기)
     *
     * @param url 요청 URL
     * @param jsonBody JSON 형식의 요청 본문
     * @param callback 응답 콜백
     */
    public void postAsync(@NonNull String url, @NonNull String jsonBody, @NonNull NetworkCallback callback) {
        LogUtil.d(TAG, "비동기 POST 요청: " + url);
        LogUtil.d(TAG, "요청 본문: " + jsonBody);

        mExecutor.execute(() -> {
            try {
                RequestBody requestBody = RequestBody.create(jsonBody, JSON_MEDIA_TYPE);
                Request request = new Request.Builder()
                        .url(url)
                        .post(requestBody)
                        .build();

                try (Response response = mClient.newCall(request).execute()) {
                    String result = handleResponse(response);
                    if (result != null) {
                        callback.onSuccess(result);
                    } else {
                        callback.onFailure("응답 데이터가 없습니다");
                    }
                }
            } catch (IOException e) {
                LogUtil.e(TAG, "POST 요청 실패: " + e.getMessage(), e);
                callback.onFailure("POST 요청 실패: " + e.getMessage());
            } catch (Exception e) {
                LogUtil.e(TAG, "POST 요청 중 예외 발생: " + e.getMessage(), e);
                callback.onFailure("요청 중 예외 발생: " + e.getMessage());
            }
        });
    }

    /**
     * 응답을 처리합니다.
     *
     * @param response OkHttp 응답 객체
     * @return 응답 본문 문자열 또는 null
     * @throws IOException 응답 처리 오류 발생시
     */
    @Nullable
    private String handleResponse(@NonNull Response response) throws IOException {
        if (!response.isSuccessful()) {
            String errorMsg = "네트워크 오류: " + response.code();
            LogUtil.e(TAG, errorMsg);
            throw new IOException(errorMsg);
        }

        if (response.body() != null) {
            String responseBody = response.body().string();
            LogUtil.d(TAG, "응답 수신: " + responseBody.substring(0, Math.min(500, responseBody.length())) +
                    (responseBody.length() > 500 ? "..." : ""));
            return responseBody;
        }

        return null;
    }

    /**
     * GET 요청을 수행합니다. (동기)
     * 주의: 이 메소드는 백그라운드 스레드에서만 호출해야 합니다!
     *
     * @param url 요청 URL
     * @return 서버 응답 문자열 또는 null
     * @throws IOException 네트워크 오류 발생시
     */
    @Nullable
    public String get(@NonNull String url) throws IOException {
        LogUtil.d(TAG, "GET 요청: " + url);

        // 현재 스레드가 메인 스레드인지 확인
        if (Thread.currentThread() == android.os.Looper.getMainLooper().getThread()) {
            LogUtil.e(TAG, "메인 스레드에서 동기 네트워크 요청이 발생했습니다! 대신 getAsync()를 사용하세요.");
            throw new IllegalStateException("메인 스레드에서 네트워크 작업을 수행할 수 없습니다");
        }

        Request request = new Request.Builder()
                .url(url)
                .build();

        try (Response response = mClient.newCall(request).execute()) {
            return handleResponse(response);
        } catch (IOException e) {
            LogUtil.e(TAG, "GET 요청 실패: " + e.getMessage(), e);
            throw e;
        }
    }

    /**
     * POST 요청을 수행합니다. (동기)
     * 주의: 이 메소드는 백그라운드 스레드에서만 호출해야 합니다!
     *
     * @param url 요청 URL
     * @param jsonBody JSON 형식의 요청 본문
     * @return 서버 응답 문자열 또는 null
     * @throws IOException 네트워크 오류 발생시
     */
    @Nullable
    public String post(@NonNull String url, @NonNull String jsonBody) throws IOException {
        LogUtil.d(TAG, "POST 요청: " + url);
        LogUtil.d(TAG, "요청 본문: " + jsonBody);

        // 현재 스레드가 메인 스레드인지 확인
        if (Thread.currentThread() == android.os.Looper.getMainLooper().getThread()) {
            LogUtil.e(TAG, "메인 스레드에서 동기 네트워크 요청이 발생했습니다! 대신 postAsync()를 사용하세요.");
            throw new IllegalStateException("메인 스레드에서 네트워크 작업을 수행할 수 없습니다");
        }

        RequestBody requestBody = RequestBody.create(jsonBody, JSON_MEDIA_TYPE);
        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .build();

        try (Response response = mClient.newCall(request).execute()) {
            return handleResponse(response);
        } catch (IOException e) {
            LogUtil.e(TAG, "POST 요청 실패: " + e.getMessage(), e);
            throw e;
        }
    }
}