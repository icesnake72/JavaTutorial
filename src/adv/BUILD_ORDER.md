# 클래스 작성 순서 — 의존성 기반 빌드업

핵심 원칙: **"누구에게도 의존하지 않는 것부터 → 점점 더 많은 것에 의존하는 것 순서로"** 만들어야 합니다. 그래야 작성 도중 컴파일 에러 없이 한 단계씩 검증하며 진행할 수 있습니다.

---

## 의존성 그래프

```
Level 0 (독립)
├─ OrderStatus           (enum)
├─ DiscountPolicy        (인터페이스)
└─ OutOfStockException   (예외)

Level 1 (Level 0만 사용)
└─ Product               (추상 클래스)

Level 2 (Product 필요)
├─ Book          extends Product
├─ Electronics   extends Product
├─ Stock<T extends Product>   (Product + OutOfStockException 사용)
└─ Order         (Product + OrderStatus 사용)

Level 3 (Level 2 전부 사용)
└─ OrderProcessor   (Stock, Order, Product, OrderStatus, OutOfStockException)

Level 4 (전부 사용)
└─ ShopSimulation (main)
```

---

## 작성 순서 (단계별 가이드)

### 1단계 — 가장 단순한 것부터 (의존성 0)

| 순서 | 파일 | 이유 |
|---|---|---|
| 1 | [OrderStatus.java](OrderStatus.java) | enum, 외부 클래스 참조 없음 |
| 2 | [DiscountPolicy.java](DiscountPolicy.java) | 함수형 인터페이스, `int` 만 사용 |
| 3 | [OutOfStockException.java](OutOfStockException.java) | `RuntimeException` 만 상속 |

> 이 셋은 서로 독립적이라 어떤 순서로 만들어도 됩니다.

### 2단계 — 도메인의 뿌리 클래스

| 순서 | 파일 | 이유 |
|---|---|---|
| 4 | [Product.java](Product.java) | 모든 상품의 부모. 다른 도메인 클래스가 이걸 필요로 함 |

> Product가 없으면 Book/Electronics/Stock/Order 모두 만들 수 없습니다.

### 3단계 — Product를 사용하는 것들

| 순서 | 파일 | 이유 |
|---|---|---|
| 5 | [Book.java](Book.java) | Product 상속 |
| 6 | [Electronics.java](Electronics.java) | Product 상속 |
| 7 | [Stock.java](Stock.java) | `<T extends Product>`, `OutOfStockException` 사용 → 1·2단계 완료 후 가능 |
| 8 | [Order.java](Order.java) | `Product`, `OrderStatus` 사용 |

> Book/Electronics 먼저, 그다음 Stock과 Order. Stock은 Book/Electronics가 없어도 컴파일은 되지만, 테스트하려면 구체 상품이 필요합니다.

### 4단계 — 앞의 것들을 모두 조합

| 순서 | 파일 | 이유 |
|---|---|---|
| 9 | [OrderProcessor.java](OrderProcessor.java) | Stock, Order, Product, OrderStatus, OutOfStockException 전부 사용 |

### 5단계 — 최종 진입점

| 순서 | 파일 | 이유 |
|---|---|---|
| 10 | [ShopSimulation.java](ShopSimulation.java) | 모든 클래스를 조립해 시나리오를 실행 |

---

## 한눈에 보기

```
1. OrderStatus          ┐
2. DiscountPolicy       ├─ 독립 (어떤 순서든 OK)
3. OutOfStockException  ┘
        ↓
4. Product              ← 도메인의 뿌리
        ↓
5. Book
6. Electronics
7. Stock<T>
8. Order
        ↓
9. OrderProcessor       ← 비즈니스 로직
        ↓
10. ShopSimulation      ← 실행
```

---

## 왜 이 순서가 중요한가?

1. **컴파일 에러 없이 점진적 진행** — 각 단계마다 코드가 정상 컴파일되므로 즉시 검증 가능
2. **테스트 가능 시점이 빠름** — 4단계까지만 만들어도 `new Book("자바", 30000)` 같은 코드로 동작 확인 가능
3. **TDD / Bottom-up 설계 연습** — 작은 부품 → 조립 → 완성품 순서가 OOP의 기본 사고방식
4. **의존성 역전을 자연스럽게 학습** — 상위 레벨일수록 더 많은 추상화에 의존한다는 점을 체감

---

## 실전 팁

- **막히면 인터페이스 / 추상 클래스부터** 만들어라: 구현체가 여럿일 때(Book, Electronics) 부모를 먼저 정의하면 자식 작성이 쉬워집니다.
- **enum과 예외는 거의 항상 가장 먼저**: 도메인 어휘를 먼저 확정하면 이후 클래스 설계가 명확해집니다.
- **main(실행 진입점)은 항상 마지막**: 부품이 다 준비된 뒤 조립 코드를 짜야 시나리오가 명확해집니다.
