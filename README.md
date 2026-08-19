# 🥬 냉장고 세이버 (Fridge Cleanout)

> 냉장고 속 식재료를 관리하고, 유통기한 임박 알림과 AI 레시피 추천을 제공하는 웹 애플리케이션입니다.

---

## 기술 스택

| 분류 | 기술 |
|------|------|
| **Frontend** | Vue.js 3 · Composition API · Pinia · Axios · Vue Router 4 |
| **Backend** | Java 25 · Spring Boot 4 · Spring Data JPA · Spring Security |
| **AI 연동** | Spring AI · OpenAI GPT-4o · Claude 3.5 Sonnet |
| **Database** | MySQL 8 · Flyway · HikariCP |
| **인증** | JWT (Access Token + Refresh Token) |
| **실시간 알림** | SSE (Server-Sent Events) |
| **빌드 도구** | Gradle · npm |

---

## 아키텍처

단일 Spring Boot 애플리케이션 내에 도메인별 패키지를 엄격하게 분리한 **모듈형 모놀리스(Modular Monolith)** 구조입니다.  
서비스 간 통신은 Kafka 없이 Spring 내장 `ApplicationEventPublisher`를 사용하며, 모든 도메인이 단일 MySQL을 공유합니다.

```
Vue.js 3 (SPA)
     │  HTTP / REST · SSE Push
     ▼
Spring Boot 단일 애플리케이션
 ┌─────────────────────────────────────────────────┐
 │  ┌───────────────┐   ┌───────────────┐          │
 │  │  Inventory    │   │  AI Module    │          │
 │  │  Module       │◄─►│               │          │
 │  └───────┬───────┘   └───────────────┘          │
 │          │ ApplicationEvent                      │
 │  ┌───────▼───────┐   ┌───────────────┐          │
 │  │  Commerce     │──►│  Notification │──► SSE   │
 │  │  Module       │   │  Module       │          │
 │  └───────────────┘   └───────────────┘          │
 │                                                 │
 │  공통: Spring Security · AOP · ExceptionHandler │
 └─────────────────────────────────────────────────┘
     │
     ▼
MySQL + 외부 LLM API
```

### 모듈 구성

| 모듈 | 역할 |
|------|------|
| **Inventory** | 식재료 CRUD, 유통기한 관리, 냉장고 구역 분류 |
| **AI** | 영수증 이미지 OCR 분석, 냉장고 재고 기반 레시피 추천 |
| **Commerce** | 마트 세일 정보 수집, 사용자 재고와 교차 매칭 |
| **Notification** | 내부 이벤트 수신 → SSE Push 알림 발송 |
| **Common** | JWT 인증, 전역 예외 처리, AOP 로깅, 비동기 설정 |

---

## 패키지 구조

```
com.fridge
├── FridgeApplication.java
│
├── inventory/
│   ├── domain/
│   │   ├── FridgeItem.java               # @Entity
│   │   └── FridgeItemRepository.java     # JpaRepository
│   ├── service/
│   │   └── InventoryService.java         # @Service · 유통기한 스캔 · 이벤트 발행
│   ├── controller/
│   │   └── InventoryController.java      # @RestController
│   └── event/
│       └── ItemExpiringEvent.java        # 내부 이벤트 DTO
│
├── ai/
│   ├── service/
│   │   ├── ReceiptAnalysisService.java   # 영수증 OCR (@Async)
│   │   └── RecipeService.java           # 레시피 추천 (@Async)
│   └── controller/
│       └── AiController.java
│
├── commerce/
│   ├── domain/
│   │   └── SaleProduct.java             # @Entity
│   ├── service/
│   │   └── SaleMatchingService.java     # @Scheduled · 세일-재고 매칭
│   └── controller/
│       └── CommerceController.java
│
├── notification/
│   ├── service/
│   │   └── NotificationService.java     # @EventListener · SseEmitter 관리
│   └── controller/
│       └── SseController.java           # SSE 연결 엔드포인트
│
└── common/
    ├── GlobalExceptionHandler.java      # @ControllerAdvice
    ├── SecurityConfig.java              # Spring Security · JWT 필터
    ├── JwtTokenProvider.java
    └── AsyncConfig.java                 # ThreadPoolTaskExecutor
```

---

## 주요 기능

### 식재료 관리
- 냉장고 대시보드에서 식재료 추가 / 수정 / 삭제
- 냉장고 구역(냉장 / 냉동 / 문짝) 분류
- 유통기한 D-3 이하 항목 자동 감지 및 알림

### 영수증 자동 인식
- 영수증 이미지 업로드 → OpenAI GPT-4o Vision으로 식재료명 / 수량 자동 추출
- 인식 결과를 냉장고에 일괄 등록

### AI 레시피 추천
- 냉장고 재고 + 유통기한 정보를 기반으로 레시피 생성
- 임박 재료 우선 사용 Prompt 전략 적용
- OpenAI 장애 시 Claude 3.5 Sonnet으로 자동 Fallback (Resilience4j)

### 마감 세일 알림
- 마트 세일 상품과 사용자 재고 부족 항목 교차 매칭
- 매칭 시 SSE를 통해 실시간 Push 알림 발송

---

## 시작하기

### 사전 요구사항

- Java 17+
- Node.js 18+
- MySQL 8+

### 환경 변수 설정

`src/main/resources/application.yml`

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/fridge_db?serverTimezone=Asia/Seoul&characterEncoding=UTF-8
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
    anthropic:
      api-key: ${ANTHROPIC_API_KEY}

jwt:
  secret: ${JWT_SECRET}
  expiration: 3600000       # 1시간
  refresh-expiration: 604800000  # 7일
```

### 백엔드 실행

```bash
# 의존성 설치 및 빌드
./gradlew clean build

# 실행
./gradlew bootRun
```

서버 기본 포트: `http://localhost:8080`

### 프론트엔드 실행

```bash
cd frontend

# 의존성 설치
npm install

# 개발 서버 실행
npm run dev
```

개발 서버 기본 포트: `http://localhost:5173`

### 데이터베이스 초기화

Flyway가 애플리케이션 시작 시 `src/main/resources/db/migration/` 하위의 마이그레이션 파일을 자동으로 실행합니다.

```bash
# MySQL 데이터베이스 생성
mysql -u root -p -e "CREATE DATABASE fridge_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

---

## API 엔드포인트

### 인증

| 메서드 | 경로 | 설명 |
|--------|------|------|
| `POST` | `/api/auth/signup` | 회원가입 |
| `POST` | `/api/auth/login` | 로그인 · JWT 발급 |
| `POST` | `/api/auth/refresh` | Access Token 갱신 |

### 식재료

| 메서드 | 경로 | 설명 |
|--------|------|------|
| `GET` | `/api/inventory/items` | 냉장고 전체 조회 |
| `POST` | `/api/inventory/items` | 식재료 추가 |
| `PATCH` | `/api/inventory/items/{id}` | 식재료 수정 |
| `DELETE` | `/api/inventory/items/{id}` | 식재료 삭제 |

### AI 기능(영수증 분석/레시피 추천)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| `POST` | `/api/ai/receipt` | 영수증 이미지 분석 |
| `GET` | `/api/ai/recipe` | 레시피 추천 (SSE 스트리밍) |

### 알림

| 메서드 | 경로 | 설명 |
|--------|------|------|
| `GET` | `/api/notification/subscribe` | SSE 구독 연결 |

---

## 설계 결정 사항

### 모듈형 모놀리스를 선택한 이유

| 항목 | 모놀리스 선택 이유 |
|------|-----------------|
| **개발 속도** | API Gateway, Eureka, Config Server 없이 단일 앱으로 빠른 개발 가능 |
| **운영 단순화** | 배포 단위가 최소화 및 인프라 복잡도 최소화 |
| **트랜잭션 일관성** | 단일 MySQL DB로 분산 트랜잭션 없이 ACID 보장 |
| **향후 확장성** | 향후 MSA 전환 시 서비스 분리 단위로 재활용 가능 |

### 내부 이벤트 방식

도메인 간 의존성 제거를 위해 직접 호출 대신 `ApplicationEventPublisher`를 사용합니다.  
트래픽 증가로 비동기 처리가 필요해지면 해당 이벤트를 Kafka 토픽으로 교체하는 방식으로 점진적으로 MSA 전환이 가능합니다.

```java
// Inventory → Notification 이벤트 발행 예시
@Service
@RequiredArgsConstructor
public class InventoryService {
    private final ApplicationEventPublisher eventPublisher;

    @Scheduled(cron = "0 0 9 * * *")
    public void checkExpiringItems() {
        List<FridgeItem> expiring = repository.findByExpiresAtBefore(LocalDate.now().plusDays(3));
        expiring.forEach(item ->
            eventPublisher.publishEvent(new ItemExpiringEvent(item))
        );
    }
}
```
