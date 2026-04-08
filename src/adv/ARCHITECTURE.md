# ShopSimulation 아키텍처 문서

미니 쇼핑몰 주문 처리 시뮬레이션의 전체 구조와 설계 의도를 설명합니다.
이 프로젝트는 **Java 초급 ~ 중급 (스레드 포함)** 의 핵심 개념을 하나의 시나리오로 묶기 위해 만들어졌습니다.

---

## 1. 한 줄 요약

> "여러 손님이 동시에 주문을 넣을 때, 한정된 재고를 안전하게 차감하면서 주문을 처리하는 시스템"

---

## 2. 전체 구조 다이어그램

```
┌────────────────────────────────────────────────────────────┐
│                      ShopSimulation                       │
│                       (main 진입점)                         │
│                                                            │
│   ① 재고 데이터 준비    ② 할인 정책 람다 정의                  │
│   ③ Stream 으로 통계   ④ 스레드 풀로 주문 동시 처리            │
└──────────────┬─────────────────────────────────────────────┘
               │ 사용
               ▼
┌────────────────────────────────┐    ┌─────────────────────┐
│       OrderProcessor           │───▶│       Stock<T>      │
│  - process(Order) 멀티스레드 호출 │    │  - AtomicInteger 수량 │
│  - synchronized 결과 누적       │    │  - decrease() CAS    │
└──────────┬─────────────────────┘    └──────────┬──────────┘
           │                                      │
           ▼                                      ▼
     ┌──────────┐                          ┌──────────────┐
     │  Order   │─────uses────▶ Product ◀──│   Stock<T>   │
     │ (id,상태) │             (추상 클래스)  │ <T extends   │
     └────┬─────┘                  ▲        │   Product>   │
          │                        │        └──────────────┘
          ▼                        │
   ┌─────────────┐         ┌───────┴────────┐
   │ OrderStatus │         │ Book   Electronics │
   │   (enum)    │         └────────────────┘
   └─────────────┘

   ┌──────────────────┐    ┌────────────────────────┐
   │ DiscountPolicy   │    │ OutOfStockException    │
   │ (함수형 인터페이스) │    │ (사용자 정의 RuntimeEx) │
   └──────────────────┘    └────────────────────────┘
```

---

## 3. 레이어별 책임

| 레이어 | 클래스 | 책임 |
|---|---|---|
| **타입 / 어휘** | `OrderStatus`, `OutOfStockException`, `DiscountPolicy` | 도메인의 기본 어휘를 정의. 다른 클래스에 의존하지 않음 |
| **도메인 모델** | `Product` (추상), `Book`, `Electronics` | 상품의 추상 구조와 구체 구현체 |
| **상태 관리** | `Stock<T>` | 상품 1종에 대한 수량을 **스레드 안전하게** 관리 |
| **트랜잭션** | `Order` | 한 건의 구매 의도를 표현. 상태(Status)를 가짐 |
| **비즈니스 로직** | `OrderProcessor` | 주문을 받아서 재고를 차감하고 결과를 누적 |
| **진입점 / 시나리오** | `ShopSimulation` | 위의 모든 부품을 조립하여 시뮬레이션을 실행 |

---

## 4. 핵심 설계 결정과 그 이유

### 4-1. 왜 `Product`를 추상 클래스로 만들었나?

- 모든 상품은 **이름, 가격, 카테고리**를 갖지만 카테고리 값은 종류마다 다릅니다.
- 공통 부분은 부모가 구현하고(`name`, `price`, `getName()`, `toString()`), 카테고리만 자식에게 강제(`abstract category()`) 하기 위해 추상 클래스를 사용했습니다.
- 인터페이스가 아닌 이유: **상태(필드)** 를 공유해야 하기 때문입니다.

### 4-2. 왜 `DiscountPolicy`는 인터페이스인가?

- 할인 정책은 "가격을 받아서 새 가격을 돌려주는 함수"일 뿐, 상태가 없습니다.
- 함수형 인터페이스로 만들면 `price -> price * 0.9` 처럼 **람다 한 줄**로 정책을 정의할 수 있습니다.
- 새로운 정책 추가 시 클래스를 만들 필요 없이 람다만 작성하면 됩니다 → **개방-폐쇄 원칙(OCP)**.

### 4-3. 왜 `Stock<T extends Product>` 처럼 제네릭인가?

- `Stock` 자체는 상품 종류와 무관하게 "수량을 관리하는 박스" 일 뿐입니다.
- 그러나 박스 안에 무엇이든 들어갈 순 없고 **반드시 Product 의 자식**이어야 의미가 있습니다.
- → `<T extends Product>` 라는 **제한된 제네릭(bounded generic)** 으로 표현했습니다.
- 덕분에 `Stock<Book>`, `Stock<Electronics>` 처럼 타입 안전하게 사용할 수 있습니다.

### 4-4. 왜 `AtomicInteger` 와 CAS 패턴인가?

- 여러 스레드가 동시에 `decrease()` 를 호출하면 일반 `int` 는 race condition 발생 → 음수 재고가 될 수 있습니다.
- `synchronized` 도 가능하지만, 더 가벼운 **CAS(compare-and-set)** 를 사용했습니다:
  ```java
  while (true) {
      int cur = quantity.get();
      if (cur <= 0) throw new OutOfStockException(...);
      if (quantity.compareAndSet(cur, cur - 1)) return;
  }
  ```
- "현재 값이 cur 일 때만 cur-1 로 바꾼다" 를 원자적으로 시도하고, 실패하면 다시 시도합니다.

### 4-5. 왜 `OrderProcessor.addProcessed()` 만 `synchronized` 인가?

- `process()` 전체를 synchronized 로 잠그면 **모든 주문이 한 줄로 줄을 서서** 처리되어 멀티스레드의 의미가 사라집니다.
- 대신, 진짜 공유 자원인 `processed` 리스트에 add 하는 짧은 구간만 잠갑니다 → **임계 영역 최소화**.
- 재고 차감은 이미 `Stock` 내부의 `AtomicInteger` 가 보호하므로 별도의 락이 필요 없습니다.

### 4-6. 왜 `ExecutorService` 를 쓰나? `new Thread()` 는 안 되나?

- `new Thread()` 는 매번 OS 스레드를 만들고 버려서 비효율적입니다.
- `Executors.newFixedThreadPool(4)` 는 **스레드 4개를 재사용**하면서 작업 큐를 처리합니다.
- 주문 20건을 4개 스레드가 나눠 처리 → 실제 서버 환경과 유사한 패턴입니다.

### 4-7. 왜 `OutOfStockException` 은 `RuntimeException` 인가?

- 체크 예외(Checked)였다면 모든 호출 지점에 `throws` 를 강제해야 합니다.
- 재고 부족은 비즈니스 로직 오류이므로, 호출자가 잡고 싶을 때만 잡도록 **언체크 예외**로 만들었습니다.
- `OrderProcessor` 가 한 곳에서 try-catch 로 처리해 주문 상태를 `FAILED` 로 바꿉니다.

---

## 5. 실행 흐름

```
1. main() 시작
   │
   ├─ stockMap 생성 (Map.of)
   │     └─ Book/Electronics 4종 + Stock 래핑
   │
   ├─ 할인 정책 람다 3개 정의
   │
   ├─ Stream 으로 상품 출력 / 그룹핑 / 합계
   │
   ├─ Order 20건 생성
   │
   ├─ ExecutorService(4 threads) 시작
   │     └─ pool.submit(() -> processor.process(order)) × 20
   │           │
   │           ▼
   │      [worker 스레드들]
   │           │
   │           ├─ stock.decrease()  ← AtomicInteger CAS
   │           ├─ order.setStatus(DONE/FAILED)
   │           └─ processor.addProcessed(order)  ← synchronized
   │
   ├─ pool.shutdown() + awaitTermination()
   │
   └─ 결과 집계 (Stream groupingBy + counting)
        └─ 남은 재고 출력
```

---

## 6. 학습 포인트 매핑

| 학습 주제 | 코드 위치 |
|---|---|
| 캡슐화 / 생성자 | `Product` 의 private 필드 + getter |
| 상속 / 다형성 | `Book`, `Electronics` extends `Product` |
| 추상 메서드 | `Product.category()` |
| 함수형 인터페이스 | `DiscountPolicy` |
| 람다식 | `ShopSimulation` 의 정책 정의 |
| 제네릭 (bounded) | `Stock<T extends Product>` |
| 컬렉션 (Map, List) | `stockMap`, `orders`, `processed` |
| 사용자 정의 예외 | `OutOfStockException` |
| enum | `OrderStatus` |
| Stream API | `ShopSimulation` 의 정렬/그룹핑/집계 |
| 멀티스레드 | `ExecutorService` + `pool.submit` |
| 동기화 (low-level) | `Stock.decrease()` 의 CAS |
| 동기화 (synchronized) | `OrderProcessor.addProcessed()` |
| try-catch-finally | `OrderProcessor.process()` |

---

## 7. 확장 아이디어 (자기 학습용)

- `Order` 에 수량 필드를 추가하고 `Stock.decrease(int n)` 으로 일괄 차감
- `DiscountPolicy` 를 `Order` 가 보유하도록 바꿔서 주문별 할인 적용
- `Product` 에 `Clothes`(의류) 같은 새 카테고리 추가
- `OrderProcessor` 를 인터페이스로 추출하고 동기/비동기 두 구현체 만들기
- 결과를 파일로 저장 (`Files.write`, try-with-resources 학습)

---

함께 읽어볼 문서: [BUILD_ORDER.md](BUILD_ORDER.md) — 이 클래스들을 **어떤 순서로 만들어야 하는지** 정리되어 있습니다.
