package adv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * ============================================================
 * Java 초급 ~ 중급 종합 예제: 미니 쇼핑몰 주문 처리 시뮬레이션
 * ============================================================
 * 분리된 구성 요소:
 *   - OrderStatus      : enum
 *   - Product          : 추상 클래스
 *   - Book / Electronics : 상속 구현체
 *   - DiscountPolicy   : 함수형 인터페이스
 *   - OutOfStockException : 사용자 정의 예외
 *   - Stock<T>         : 제네릭 클래스
 *   - Order            : 도메인 객체
 *   - OrderProcessor   : 멀티스레드 처리기
 *
 * 다루는 개념:
 *  1) 클래스 / 캡슐화 / 생성자
 *  2) 상속 / 추상 클래스 / 다형성
 *  3) 인터페이스 / 함수형 인터페이스
 *  4) 제네릭
 *  5) 컬렉션 (List, Map)
 *  6) 예외 처리 (사용자 정의 예외)
 *  7) enum
 *  8) 람다식 / Stream API
 *  9) 멀티스레드 (ExecutorService)
 * 10) 동기화 (synchronized, AtomicInteger)
 */
public class ShopSimulation {

    /**
     * 시뮬레이션 진입점.
     * throws InterruptedException — pool.awaitTermination 이 던질 수 있어서 위임.
     *
     * 전체 흐름:
     *   1) 재고 데이터 준비 (Map.of)
     *   2) 할인 정책 람다 정의 + 비교 출력
     *   3) Stream 으로 상품 정렬 / 그룹핑 / 합계
     *   4) 주문 20건 생성
     *   5) ExecutorService 4개 스레드로 병렬 처리
     *   6) 결과 집계 + 남은 재고 출력
     */
    public static void main(String[] args) throws InterruptedException {

        // ─────────────────────────────────────────────────────
        // [1] 재고 준비 — 컬렉션(Map) 사용
        //   Map.of() 는 Java 9+ 의 immutable Map 생성 메서드.
        //   키는 상품명, 값은 Stock<상품종류>.
        //   와일드카드 ? 덕분에 Stock<Book>, Stock<Electronics> 를 한 Map 에 같이 담을 수 있다.
        // ─────────────────────────────────────────────────────
        Map<String, Stock<? extends Product>> stockMap = Map.of(
            "자바의 정석",   new Stock<>(new Book("자바의 정석", 30000), 5),
            "이펙티브 자바", new Stock<>(new Book("이펙티브 자바", 36000), 3),
            "노트북",        new Stock<>(new Electronics("노트북", 1500000), 2),
            "마우스",        new Stock<>(new Electronics("마우스", 25000), 10)
        );

        // ─────────────────────────────────────────────────────
        // [2] 할인 정책 — 함수형 인터페이스 + 람다
        //   DiscountPolicy 의 추상 메서드 apply(int) 가 하나뿐이므로
        //   람다 한 줄로 구현체를 만들 수 있다.
        //   각 람다는 익명의 DiscountPolicy 인스턴스로 동작한다.
        // ─────────────────────────────────────────────────────
        DiscountPolicy noDiscount = price -> price;                       // 할인 없음
        DiscountPolicy tenPercent = price -> (int)(price * 0.9);          // 10% 할인
        DiscountPolicy fixed5000  = price -> Math.max(0, price - 5000);   // 정액 5000원 할인

        int sample = 30000;
        System.out.printf("할인 정책 비교 (원가 %,d원) → 무할인:%,d / 10%%:%,d / 5천원할인:%,d%n%n",
                sample, noDiscount.apply(sample), tenPercent.apply(sample), fixed5000.apply(sample));

        // ─────────────────────────────────────────────────────
        // [3] Stream API — 컬렉션을 함수형으로 가공
        //   stream() 으로 파이프라인 시작 → 중간 연산(map/filter/sorted) → 종료 연산(collect/forEach/sum)
        // ─────────────────────────────────────────────────────

        // Stock 들로부터 Product 만 추출 (메서드 레퍼런스 Stock::getProduct 사용)
        List<Product> allProducts = stockMap.values().stream()
                .map(Stock::getProduct)            // Stock<?> → Product 변환
                .collect(Collectors.toList());     // 다시 List 로 모으기

        // 가격 내림차순 정렬 후 출력
        System.out.println("===== 상품 목록 (가격 높은 순) =====");
        allProducts.stream()
                .sorted(Comparator.comparingInt(Product::getPrice).reversed()) // 가격 기준 내림차순
                .forEach(System.out::println);     // 메서드 레퍼런스로 출력

        // 카테고리별 그룹핑 — Collectors.groupingBy 가 Map<카테고리, List<Product>> 생성
        Map<String, List<Product>> byCategory = allProducts.stream()
                .collect(Collectors.groupingBy(Product::category));
        System.out.println("\n===== 카테고리별 분류 =====");
        byCategory.forEach((k, v) -> System.out.println(k + " → " + v));

        // 할인 적용 후 가격 합계 — mapToInt 로 IntStream 변환 후 sum()
        int total = allProducts.stream()
                .mapToInt(p -> tenPercent.apply(p.getPrice()))  // 람다로 가격 변환
                .sum();
        System.out.printf("%n10%% 할인 적용 시 전 상품 합계: %,d원%n", total);

        // ─────────────────────────────────────────────────────
        // [4] 멀티스레드 주문 폭주 시뮬레이션
        //   재고 합계(20개)와 주문 수(20건)는 거의 같지만,
        //   상품별 분배 때문에 일부 주문은 재고 부족으로 실패한다.
        //   (예: 노트북은 2개뿐인데 5건 주문 → 3건 실패)
        // ─────────────────────────────────────────────────────
        System.out.println("\n===== 주문 처리 시뮬레이션 시작 =====");

        OrderProcessor processor = new OrderProcessor(stockMap);

        // 주문 20건 생성 — 4종 상품을 라운드 로빈 방식으로 배정
        List<Order> orders = new ArrayList<>();
        String[] target = { "자바의 정석", "이펙티브 자바", "노트북", "마우스" };
        for (int i = 0; i < 20; i++) {
            String name = target[i % target.length];
            orders.add(new Order(stockMap.get(name).getProduct()));
        }

        // ExecutorService — 스레드 풀 4개를 만들어 작업을 분배한다.
        //   new Thread() 를 직접 만들지 않는 이유:
        //     · 스레드 생성 비용을 매번 치르지 않음 (재사용)
        //     · 생성 개수를 제어할 수 있음 (자원 보호)
        //     · submit / shutdown / awaitTermination 같은 생명주기 API 제공
        ExecutorService pool = Executors.newFixedThreadPool(4);

        // 각 주문을 스레드 풀에 작업으로 제출
        // 람다 () -> processor.process(o) 는 Runnable 로 변환되어 워커가 실행
        for (Order o : orders) {
            pool.submit(() -> processor.process(o));
        }

        // shutdown() : 새 작업 받지 않음. 단, 이미 제출된 작업은 끝까지 실행.
        pool.shutdown();
        // awaitTermination() : 모든 작업이 끝날 때까지 최대 10초 대기.
        pool.awaitTermination(10, TimeUnit.SECONDS);

        // ─────────────────────────────────────────────────────
        // [5] 결과 집계 — Stream 의 groupingBy + counting
        //   상태별로 몇 건씩 처리됐는지 한 줄로 집계.
        // ─────────────────────────────────────────────────────
        System.out.println("\n===== 처리 결과 =====");
        Map<OrderStatus, Long> stats = processor.getProcessed().stream()
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
        stats.forEach((k, v) -> System.out.println(k + " : " + v + "건"));

        // 남은 재고 출력 — Map.forEach 에 BiConsumer 람다
        System.out.println("\n===== 남은 재고 =====");
        stockMap.forEach((name, stock) ->
            System.out.printf("  %s : %d개%n", name, stock.getQuantity()));

        System.out.println("\n시뮬레이션 종료.");
    }
}
