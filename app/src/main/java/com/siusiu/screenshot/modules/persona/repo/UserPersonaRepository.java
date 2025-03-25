// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/repo/UserPersonaRepository.java
package com.siusiu.screenshot.modules.persona.repo;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.modules.persona.storage.PersonaPreferences;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class UserPersonaRepository {

    private final PersonaPreferences mPersonaPreferences;
    private final Executor mExecutor;
    private final Handler mMainHandler;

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

    public void getPersona(PersonaCallback callback) {
        mExecutor.execute(() -> {
            UserPersona persona = mPersonaPreferences.getPersona();
            if (callback != null) {
                mMainHandler.post(() -> callback.onResult(persona));
            }
        });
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