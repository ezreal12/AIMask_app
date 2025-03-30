// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/repo/UserPersonaRepository.java
package com.siusiu.screenshot.modules.persona.repo;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.modules.persona.storage.PersonaPreferences;
import com.siusiu.screenshot.utils.LogUtil;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class UserPersonaRepository {

    private final PersonaPreferences mPersonaPreferences;
    private final Executor mExecutor;
    private final Handler mMainHandler;
    private static final String TAG = "UserPersonaRepository";

    // 싱글톤 인스턴스 (애플리케이션 컨텍스트 사용)
    private static UserPersonaRepository sInstance;

    public UserPersonaRepository(Context context) {
        mPersonaPreferences = PersonaPreferences.getInstance(context);
        mExecutor = Executors.newSingleThreadExecutor();
        mMainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Context 없이 인스턴스를 가져옵니다. (이미 초기화된 경우에만)
     */
    public static UserPersonaRepository getInstanceWithoutContext() {
        if (sInstance != null) {
            return sInstance;
        }

        PersonaPreferences prefs = PersonaPreferences.getInstanceWithoutContext();
        if (prefs != null) {
            UserPersonaRepository repo = new UserPersonaRepository(prefs);
            return repo;
        }

        return null;
    }

    /**
     * PersonaPreferences를 직접 받는 생성자 (Context 없이 인스턴스 생성 시 사용)
     */
    private UserPersonaRepository(PersonaPreferences preferences) {
        mPersonaPreferences = preferences;
        mExecutor = Executors.newSingleThreadExecutor();
        mMainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * 싱글톤 인스턴스 반환
     */
    public static synchronized UserPersonaRepository getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new UserPersonaRepository(context);
        }
        return sInstance;
    }

    public interface PersonaCallback {
        void onResult(UserPersona persona);
    }

    public interface BooleanCallback {
        void onResult(boolean result);
    }

    public void insert(UserPersona persona, BooleanCallback callback) {
        mExecutor.execute(() -> {
            boolean success = mPersonaPreferences.savePersona(persona);
            if (callback != null) {
                mMainHandler.post(() -> callback.onResult(success));
            }
        });
    }

    public void update(UserPersona persona) {
        mExecutor.execute(() -> mPersonaPreferences.savePersona(persona));
    }

    /**
     * 페르소나 정보를 비동기적으로 가져옵니다.
     */
    public void getPersona(PersonaCallback callback) {
        mExecutor.execute(() -> {
            UserPersona persona = mPersonaPreferences.getPersona();
            if (callback != null) {
                mMainHandler.post(() -> callback.onResult(persona));
            }
        });
    }

    /**
     * 페르소나 정보를 동기적으로 가져옵니다.
     * 메인 스레드에서 호출하지 않도록 주의해야 합니다.
     * 
     * @return 저장된 UserPersona 객체, 없으면 null
     */
    public UserPersona getPersonaSync() {
        // 이미 백그라운드 스레드에서 실행 중인지 확인
        if (Looper.myLooper() == Looper.getMainLooper()) {
            LogUtil.w(TAG, "getPersonaSync가 메인 스레드에서 호출되었습니다. 동기 블로킹이 발생할 수 있습니다.");
            // 실제 앱에서는 여기서 Exception을 던지는 것이 좋지만, 예외 상황을 위해 계속 진행
        }
        
        return mPersonaPreferences.getPersona();
    }

    public void hasPersona(BooleanCallback callback) {
        mExecutor.execute(() -> {
            boolean hasPersona = mPersonaPreferences.hasPersona();
            if (callback != null) {
                mMainHandler.post(() -> callback.onResult(hasPersona));
            }
        });
    }

    public void deleteAll() {
        mExecutor.execute(() -> mPersonaPreferences.clearPersona());
    }
}