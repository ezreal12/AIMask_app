// 파일 경로: app/src/main/java/com/siusiu/screenshot/modules/persona/storage/PersonaPreferences.java
package com.siusiu.screenshot.modules.persona.storage;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.siusiu.screenshot.modules.persona.model.UserPersona;
import com.siusiu.screenshot.utils.LogUtil;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 사용자 페르소나 정보를 SharedPreferences에 저장하는 클래스
 */
public class PersonaPreferences {
    private static final String TAG = "PersonaPreferences";
    private static final String PREF_NAME = "persona_preferences";
    private static final String KEY_PERSONA = "user_persona";
    private static final String KEY_HAS_PERSONA = "has_persona";

    private static Context sApplicationContext;
    private static PersonaPreferences sInstance;
    private final SharedPreferences mPreferences;
    private final Gson mGson;

    private PersonaPreferences(Context context) {
        mPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        // GsonBuilder를 사용하여 더 안정적인 Gson 인스턴스 생성
        mGson = new GsonBuilder()
                .serializeNulls()
                .create();
    }

    /**
     * 싱글톤 인스턴스 반환
     */
    public static synchronized PersonaPreferences getInstance(Context context) {
        if (sApplicationContext == null && context != null) {
            sApplicationContext = context.getApplicationContext();
        }

        if (sInstance == null && sApplicationContext != null) {
            sInstance = new PersonaPreferences(sApplicationContext);
        }

        return sInstance;
    }

    /**
     * Context 없이 인스턴스를 가져옵니다. (이미 초기화된 경우에만)
     */
    public static PersonaPreferences getInstanceWithoutContext() {
        if (sApplicationContext != null && sInstance != null) {
            return sInstance;
        }
        LogUtil.e(TAG, "PersonaPreferences가 초기화되지 않았습니다. getInstance(Context)를 먼저 호출해야 합니다.");
        return null;
    }

    /**
     * 사용자 페르소나 저장
     */
    public boolean savePersona(UserPersona persona) {
        if (persona == null) {
            LogUtil.e(TAG, "저장할 페르소나가 null입니다");
            return false;
        }

        try {
            String personaJson = mGson.toJson(persona);
            LogUtil.d(TAG, "페르소나 JSON 생성 성공: " + personaJson.substring(0, Math.min(100, personaJson.length())) + "...");

            boolean success = mPreferences.edit()
                    .putString(KEY_PERSONA, personaJson)
                    .putBoolean(KEY_HAS_PERSONA, true)
                    .commit();

            if (success) {
                LogUtil.d(TAG, "페르소나 SharedPreferences 저장 성공");
            } else {
                LogUtil.e(TAG, "페르소나 SharedPreferences 저장 실패");
            }
            return success;
        } catch (Exception e) {
            LogUtil.e(TAG, "페르소나 저장 중 예외 발생: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * 사용자 페르소나 조회
     */
    public UserPersona getPersona() {
        String personaJson = mPreferences.getString(KEY_PERSONA, null);
        if (personaJson == null) {
            LogUtil.d(TAG, "저장된 페르소나가 없습니다");
            return null;
        }

        try {
            UserPersona persona = mGson.fromJson(personaJson, UserPersona.class);
            LogUtil.d(TAG, "페르소나 로드 성공: " + (persona != null ? "ID: " + persona.getId() : "null"));
            return persona;
        } catch (Exception e) {
            LogUtil.e(TAG, "페르소나 JSON 파싱 중 예외 발생: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * 사용자 페르소나 존재 여부 확인
     */
    public boolean hasPersona() {
        boolean hasPersona = mPreferences.getBoolean(KEY_HAS_PERSONA, false);
        LogUtil.d(TAG, "페르소나 존재 여부: " + hasPersona);

        // KEY_HAS_PERSONA 플래그가 true이지만 실제 데이터가 없는지 추가 확인
        if (hasPersona) {
            String personaJson = mPreferences.getString(KEY_PERSONA, null);
            if (personaJson == null || personaJson.isEmpty()) {
                LogUtil.w(TAG, "페르소나 플래그는 true이나 실제 데이터가 없습니다. 플래그 수정");
                mPreferences.edit().putBoolean(KEY_HAS_PERSONA, false).apply();
                return false;
            }
        }

        return hasPersona;
    }

    /**
     * 사용자 페르소나 삭제
     */
    public boolean clearPersona() {
        boolean success = mPreferences.edit()
                .remove(KEY_PERSONA)
                .putBoolean(KEY_HAS_PERSONA, false)
                .commit();

        LogUtil.d(TAG, "페르소나 삭제 " + (success ? "성공" : "실패"));
        return success;
    }

    /**
     * 문자열 리스트 변환 유틸리티
     */
    public static String listToJson(List<String> list) {
        Gson gson = new Gson();
        return gson.toJson(list);
    }

    /**
     * JSON에서 문자열 리스트 변환 유틸리티
     */
    public static List<String> jsonToList(String json) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }

        Gson gson = new Gson();
        Type type = new TypeToken<List<String>>(){}.getType();
        return gson.fromJson(json, type);
    }

    /**
     * 문자열 맵 변환 유틸리티
     */
    public static String mapToJson(Map<String, String> map) {
        Gson gson = new Gson();
        return gson.toJson(map);
    }

    /**
     * JSON에서 문자열 맵 변환 유틸리티
     */
    public static Map<String, String> jsonToMap(String json) {
        if (json == null || json.isEmpty()) {
            return null;
        }

        Gson gson = new Gson();
        Type type = new TypeToken<Map<String, String>>(){}.getType();
        return gson.fromJson(json, type);
    }

    /**
     * SharedPreferences 디버깅용 모든 키-값 출력
     */
    public void dumpPreferences() {
        Map<String, ?> allPrefs = mPreferences.getAll();
        LogUtil.d(TAG, "=== SharedPreferences 내용 덤프 ===");
        for (Map.Entry<String, ?> entry : allPrefs.entrySet()) {
            LogUtil.d(TAG, entry.getKey() + ": " + entry.getValue());
        }
        LogUtil.d(TAG, "=== 덤프 끝 ===");
    }
}