# AIMask

화면 스크린샷에서 OCR로 텍스트를 추출하고, 사용자 페르소나와 LLM(Ollama API)을 이용해 응답을 생성한 뒤 접근성 서비스로 입력창에 자동 입력하는 Android 앱입니다.

Last updated: 2026-12-20

## 주요 기능

- **페르소나 설정**: 앱 첫 실행 시 설문(기본 정보, 커뮤니케이션 스타일, 성격, 메시지 예시)을 받아 사용자 페르소나를 생성·저장합니다.
- **플로팅 버튼**: 화면 위에 플로팅 버튼을 표시하고, 버튼을 누르면 `MediaProjection` API로 화면을 캡처합니다.
- **OCR**: ML Kit 텍스트 인식(라틴 문자·한국어)으로 캡처 이미지에서 텍스트를 추출합니다.
- **LLM 응답 생성**: Ollama API(`/api/generate`, `/api/chat`)로 대화 내용 분석 및 페르소나 기반 응답을 생성합니다.
- **자동 입력**: 접근성 서비스(`AutoInputService`)로 현재 포커스된 입력 필드를 감지하고 생성된 응답을 자동 입력합니다.
- **테스트 화면**: 자동 입력 테스트(`TestAutoInputActivity`), 플로팅 버튼 테스트(`TestFloatingButtonActivity`) 액티비티가 포함되어 있습니다.

## 사용법

1. Android Studio에서 프로젝트를 열고 빌드·설치합니다. Gradle Wrapper(`gradlew`, Gradle 8.1.1)가 포함되어 있습니다.
2. 앱을 실행하면 페르소나 설정 화면(`UserPersonaSetupActivity`)으로 이동합니다. 설문과 예시 작성을 마치면 페르소나 분석이 진행됩니다.
3. 접근성 서비스(`AIMask`)와 화면 오버레이(SYSTEM_ALERT_WINDOW), 알림(Android 13+), 화면 캡처(MediaProjection) 권한을 허용합니다.
4. 메인 화면의 시작 버튼으로 플로팅 버튼 서비스를 시작하고, 플로팅 버튼을 눌러 스크린샷 캡처 → OCR → LLM 응답 → 자동 입력 흐름을 사용합니다.

## 요구사항 및 주의사항

- **빌드 설정**: `compileSdk`/`targetSdk` 33, `minSdk` 29, Java 11, Android Gradle Plugin 8.0.0 (`app/build.gradle.kts`, `build.gradle.kts`).
- **주요 의존성**: OkHttp 4.10.0, Gson 2.10.1, ML Kit text-recognition 16.0.0 및 text-recognition-korean 16.0.0, AndroidX AppCompat/ConstraintLayout/Material.
- **Ollama 서버**: `OllamaApiService`에 서버 주소(`http://125.246.247.248:11434`)가 하드코딩되어 있으며, 기본 모델은 `Constants.DEFAULT_LLM_MODEL`(`gemma3:27b-it-q4_K_M`)입니다. 다른 서버를 쓰려면 이 값을 수정해야 합니다.
- **네트워크**: `res/xml/network_security_config.xml`에서 위 서버 도메인에 한해 cleartext HTTP를 허용합니다.
- **권한**: 접근성 서비스, 오버레이, 포그라운드 서비스, 미디어 프로젝션, 인터넷, 알림 권한을 사용합니다(`AndroidManifest.xml`).
- **디버그 플래그**: `Constants.DEBUG_MODE`가 현재 `true`로 설정되어 있어 테스트 버튼이 표시됩니다. 배포 시 `false`로 변경하도록 주석에 명시되어 있습니다.

## 저장소 구조

```
app/src/main/java/com/siusiu/screenshot/
├─ MainActivity.java              # 메인 액티비티(권한 확인, 서비스 연결, 페르소나 확인)
├─ modules/
│  ├─ floating/                   # 플로팅 버튼 서비스 및 레이아웃 관리
│  ├─ screenshot/                 # MediaProjection 기반 스크린샷 캡처
│  ├─ ocr/                        # ML Kit OCR 처리 및 텍스트 추출 유틸
│  ├─ network/                    # Ollama API 클라이언트, 요청 빌더, 응답 파서
│  ├─ input/                      # 접근성 기반 자동 입력 서비스, 입력 필드 감지
│  └─ persona/                    # 페르소나 모델, 저장소, 분석기, 설정 UI
├─ test/                          # 자동 입력/플로팅 버튼 테스트 액티비티
└─ utils/                         # 상수, 이미지/저장소/로그 유틸

app/src/main/res/
├─ layout/                        # 액티비티·프래그먼트·플로팅 버튼 레이아웃
├─ drawable/ · mipmap-*/          # 아이콘 및 리소스
├─ values/ · values-night/        # 문자열, 색상, 테마
└─ xml/                           # 접근성 서비스 설정, 네트워크 보안 설정, 백업 규칙

gradle/                           # Gradle Wrapper
build.gradle.kts                  # 루트 Gradle 빌드 설정
settings.gradle.kts               # 프로젝트 이름(AIMask), 모듈(:app)
```
