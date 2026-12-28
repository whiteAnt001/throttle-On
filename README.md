# throttle-on

처음 보는 사람들과 일회성으로 타는 바이크 벙 모집 서비스입니다.
크루에 가입하지 않아도 오늘 열린 벙을 둘러보고, 마음에 들면 참여해서 한 번 같이 탑니다.

| 오늘 열린 벙 | 벙 상세 | 같이 탄 사람 평가 |
|---|---|---|
| <img src="docs/screenshots/home.png" width="240" alt="추천 벙과 오늘 열린 벙 목록이 있는 홈 화면"> | <img src="docs/screenshots/ride.png" width="240" alt="여는 사람의 평가와 집결지, 참여 버튼이 있는 벙 상세 화면"> | <img src="docs/screenshots/review.png" width="240" alt="약속 시간, 안전 운전, 매너 별점을 매기는 평가 화면"> |

화면 속 회원과 벙은 예시 데이터입니다.

## 기능

- **벙 둘러보기**: 오늘 출발하는 벙을 지역(서울, 경기, 인천)과 종류(카페, 야경, 와인딩, 맛집)로 찾습니다. 로그인하지 않아도 볼 수 있고, 자세한 집결지는 로그인해야 보입니다.
- **벙 만들기**: 목적지, 출발 시간, 집결지, 배기량, 페이스, 인원을 정해 엽니다.
- **참여와 취소**: 출발 전까지 참여하거나 빠질 수 있고, 연 사람은 벙을 취소할 수 있습니다.
- **프로필**: 닉네임, 바이크, 한 줄 소개와 받은 평가를 보여줍니다.
- **평가**: 출발 시간이 지나면 같이 탄 사람에게 약속 시간, 안전 운전, 매너 별점과 한줄평을 남깁니다.
- **벙 채팅**: 참여한 사람끼리 대화하고, 출발하고 하루가 지나면 닫힙니다.
- **알림**: 벙 취소, 새 메시지, 참여와 취소, 출발 한 시간 전을 알림 목록과 폰 푸시로 알립니다.
- **신고**: 한줄평, 회원, 벙, 메시지를 신고할 수 있고, 세 명이 신고한 한줄평, 벙, 메시지는 숨깁니다.
- **차단**: 차단하면 서로가 만든 벙이 보이지 않고, 차단당한 사람은 내가 먼저 참여한 벙에 들어올 수 없습니다.
- **운영자 화면**: 운영자는 신고를 보고 한줄평 숨기기, 벙 취소, 회원 이용 정지를 할 수 있습니다.
- **회원 탈퇴**: 카카오 회원번호와 프로필을 지우고, 다녀온 벙과 평가는 이름 없이 남깁니다.
- **카카오 로그인**: 카카오에서는 회원번호만 받습니다.

## 기술 스택

| 구분 | 사용 기술 |
|---|---|
| 서버 | Java 25, Spring Boot 4.2, Spring Security, JPA, Gradle |
| DB | H2 (로컬), MySQL (운영) |
| 앱 | Expo SDK 58, React Native, TypeScript, Expo Router |

앱 코드 하나로 iOS, Android, 웹을 함께 지원합니다.

## 구조

```
throttle-on/
├─ src/main/java/org/whiteant/throttleon/
│  ├─ auth/      카카오 로그인, 토큰 발급
│  ├─ config/    보안, 시간 설정
│  ├─ member/    회원, 프로필
│  ├─ notification/  알림 목록, 폰 푸시
│  ├─ review/    평가
│  └─ ride/      벙
└─ app/src/
   ├─ api/         서버 호출
   ├─ app/         화면 (파일 경로가 곧 주소)
   ├─ components/  공용 컴포넌트
   └─ theme.ts     색, 글자 크기
```

## 실행

JDK 25와 Node.js가 필요합니다.

### 1. 설정 파일

`src/main/resources/application*.yaml`은 저장소에 없으므로 따로 준비해야 합니다. 비밀값은 환경변수로 넣습니다.

| 환경변수 | 설명 | 필요한 곳 |
|---|---|---|
| `KAKAO_CLIENT_ID` | 카카오 REST API 키 | 운영, 로컬(카카오 로그인을 쓸 때) |
| `KAKAO_CLIENT_SECRET` | 카카오 Client Secret | 운영, 로컬(카카오 로그인을 쓸 때) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL 접속 정보 | 운영 |
| `APP_WEB_ORIGINS` | API를 호출할 웹 주소 | 운영 |
| `APP_LOGIN_REDIRECT_URIS` | 로그인 후 돌아갈 앱 주소 | 운영 |
| `APP_ADMIN_IDS` | 운영자의 회원 번호. 여러 명이면 쉼표로 구분 | 운영자 화면을 쓸 때 |

카카오 디벨로퍼스에는 Redirect URI로 `http://localhost:8080/login/oauth2/code/kakao`를 등록합니다.

### 2. 서버

```
./gradlew bootRun
```

`http://localhost:8080`에서 실행됩니다.

### 3. 앱

```
cd app
npm install
npm run web
```

`http://localhost:8081`로 접속합니다. 폰에서 보려면 `npm start`를 실행하고, PC와 같은 와이파이에서 Expo Go로 QR을 찍습니다. 폰에서 카카오 로그인을 하려면 `localhost` 대신 PC의 IP를 넣은 Redirect URI도 등록해야 합니다.

### 테스트 로그인

로컬에서는 카카오 키가 없어도 로그인 화면의 테스트1~5 버튼으로 로그인할 수 있습니다. 서버의 `local` 프로필과 앱의 개발 모드에서만 동작합니다.

### 폰 푸시

알림 목록은 어디서나 볼 수 있지만, 폰 푸시는 웹과 Expo Go에서 받을 수 없습니다. Expo 프로젝트를 연결한 전용 앱을 빌드해야 하고, Android는 Firebase(FCM) 키, iOS는 유료 Apple 개발자 계정이 필요합니다.

## 테스트

```
./gradlew test
```

## 글꼴

앱에 포함된 [Pretendard](https://github.com/orioncactus/pretendard)는 SIL Open Font License를 따릅니다. 라이선스 전문은 `app/assets/fonts/LICENSE.txt`에 있습니다.
