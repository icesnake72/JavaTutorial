package adv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * ============================================================
 * Java 초급 ~ 중급 종합 예제: 미니 쇼핑몰 주문 처리 시뮬레이션
 * ============================================================
 * 다루는 개념:
 *  1) 클래스 / 캡슐화 / 생성자
 *  2) 상속 / 추상 클래스 / 다형성
 *  3) 인터페이스 / 함수형 인터페이스
 *  4) 제네릭 (Generic)
 *  5) 컬렉션 (List, Map)
 *  6) 예외 처리 (사용자 정의 예외 포함)
 *  7) enum
 *  8) 람다식 / Stream API
 *  9) 멀티스레드 (Thread, Runnable, ExecutorService)
 * 10) 동기화 (synchronized, AtomicInteger)
 */
public class ShopSimulation {

    // ────────────────────────────────────────────────────────
    // [7] enum — 주문 상태
    // ────────────────────────────────────────────────────────
    enum OrderStatus { READY, PROCESSING, DONE, FAILED }

    // ────────────────────────────────────────────────────────
    // [2] 추상 클래스 — 모든 상품의 공통 부모
    // ────────────────────────────────────────────────────────
    static abstract class Product {
        // [1] 캡슐화: 필드는 private, 접근은 메서드로
        private final String name;
        private final int price;

        public Product(String name, int price) {
            this.name = name;
            this.price = price;
        }

        public String getName() { return name; }
        public int getPrice() { return price; }

        // [2] 추상 메서드 — 자식이 반드시 구현
        public abstract String category();

        @Override
        public String toString() {
            return String.format("[%s] %s (%,d원)", category(), name, price);
        }
    }

    // [2] 상속 — 구체 상품들
    static class Book extends Product {
        public Book(String name, int price) { super(name, price); }
        @Override public String category() { return "BOOK"; }
    }

    static class Electronics extends Product {
        public Electronics(String name, int price) { super(name, price); }
        @Override public String category() { return "ELEC"; }
    }

    // ────────────────────────────────────────────────────────
    // [3] 인터페이스 — 할인 정책 (전략 패턴)
    //     함수형 인터페이스라서 람다로 구현 가능
    // ────────────────────────────────────────────────────────
    @FunctionalInterface
    interface DiscountPolicy {
        int apply(int price);
    }

    // ────────────────────────────────────────────────────────
    // [6] 사용자 정의 예외
    // ────────────────────────────────────────────────────────
    static class OutOfStockException extends RuntimeException {
        public OutOfStockException(String msg) { super(msg); }
    }

    // ────────────────────────────────────────────────────────
    // [4] 제네릭 클래스 — 어떤 타입의 상품이든 담을 수 있는 재고 박스
    // ────────────────────────────────────────────────────────
    static class Stock<T extends Product> {
        private final T product;
        // [10] AtomicInteger — 멀티스레드 환경에서 안전한 카운터
        private final AtomicInteger quantity;

        public Stock(T product, int quantity) {
            this.product = product;
            this.quantity = new AtomicInteger(quantity);
        }

        public T getProduct() { return product; }
        public int getQuantity() { return quantity.get(); }

        /** 1개 차감. 재고가 없으면 예외. */
        public void decrease() {
            // CAS(compare-and-set) 패턴: 동시성 안전
            while (true) {
                int cur = quantity.get();
                if (cur <= 0) {
                    throw new OutOfStockException(product.getName() + " 재고 부족");
                }
                if (quantity.compareAndSet(cur, cur - 1)) return;
            }
        }
    }

    // ────────────────────────────────────────────────────────
    // 주문 객체
    // ────────────────────────────────────────────────────────
    static class Order {
        private static final AtomicInteger SEQ = new AtomicInteger(1);
        private final int id;
        private final Product product;
        private OrderStatus status;

        public Order(Product product) {
            this.id = SEQ.getAndIncrement();
            this.product = product;
            this.status = OrderStatus.READY;
        }

        public int getId() { return id; }
        public Product getProduct() { return product; }
        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus s) { this.status = s; }

        @Override
        public String toString() {
            return String.format("주문#%d %s [%s]", id, product.getName(), status);
        }
    }

    // ────────────────────────────────────────────────────────
    // [9][10] 주문 처리기 — 멀티스레드로 주문을 동시 처리
    // ────────────────────────────────────────────────────────
    static class OrderProcessor {
        private final Map<String, Stock<? extends Product>> stockMap;
        // synchronized 로 보호되는 공용 결과 리스트
        private final List<Order> processed = new ArrayList<>();

        public OrderProcessor(Map<String, Stock<? extends Product>> stockMap) {
            this.stockMap = stockMap;
        }

        /** 주문 1건 처리. 여러 스레드가 동시에 호출함. */
        public void process(Order order) {
            try {
                Stock<?> stock = stockMap.get(order.getProduct().getName());
                if (stock == null) throw new OutOfStockException("상품 없음");

                order.setStatus(OrderStatus.PROCESSING);
                Thread.sleep(100); // 처리 시간 흉내

                stock.decrease();   // 재고 차감 (동시성 안전)
                order.setStatus(OrderStatus.DONE);
            } catch (OutOfStockException e) {
                order.setStatus(OrderStatus.FAILED);
                System.out.println("  ✗ " + order + " - " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                order.setStatus(OrderStatus.FAILED);
            } finally {
                addProcessed(order);
            }
        }

        // [10] synchronized — 여러 스레드가 동시에 list 에 add 하지 못하도록 보호
        private synchronized void addProcessed(Order order) {
            processed.add(order);
        }

        public List<Order> getProcessed() { return processed; }
    }

    // ============================================================
    //                       메인 실행부
    // ============================================================
    public static void main(String[] args) throws InterruptedException {

        // [5] 컬렉션 — Map 으로 재고 관리
        Map<String, Stock<? extends Product>> stockMap = Map.of(
            "자바의 정석", new Stock<>(new Book("자바의 정석", 30000), 5),
            "이펙티브 자바", new Stock<>(new Book("이펙티브 자바", 36000), 3),
            "노트북",        new Stock<>(new Electronics("노트북", 1500000), 2),
            "마우스",        new Stock<>(new Electronics("마우스", 25000), 10)
        );

        // [3] 람다로 인터페이스 구현 — 다양한 할인 정책
        DiscountPolicy noDiscount  = price -> price;
        DiscountPolicy tenPercent  = price -> (int)(price * 0.9);
        DiscountPolicy fixed5000   = price -> Math.max(0, price - 5000);

        // 정책별 샘플 출력 (모든 정책을 실제로 사용)
        int sample = 30000;
        System.out.printf("할인 정책 비교 (원가 %,d원) → 무할인:%,d / 10%%:%,d / 5천원할인:%,d%n%n",
                sample, noDiscount.apply(sample), tenPercent.apply(sample), fixed5000.apply(sample));

        // 전체 상품 목록 (Stream 으로 추출)
        List<Product> allProducts = stockMap.values().stream()
                .map(Stock::getProduct)
                .collect(Collectors.toList());

        // [8] Stream — 가격 내림차순 정렬 + 출력
        System.out.println("===== 상품 목록 (가격 높은 순) =====");
        allProducts.stream()
                .sorted(Comparator.comparingInt(Product::getPrice).reversed())
                .forEach(System.out::println);

        // [8] Stream — 카테고리별 그룹핑
        Map<String, List<Product>> byCategory = allProducts.stream()
                .collect(Collectors.groupingBy(Product::category));
        System.out.println("\n===== 카테고리별 분류 =====");
        byCategory.forEach((k, v) -> System.out.println(k + " → " + v));

        // [8] Stream + 람다 — 할인 적용 후 합계
        int total = allProducts.stream()
                .mapToInt(p -> tenPercent.apply(p.getPrice()))
                .sum();
        System.out.printf("%n10%% 할인 적용 시 전 상품 합계: %,d원%n", total);

        // ────────────────────────────────────────────────────────
        // [9] 멀티스레드로 주문 폭주 시뮬레이션
        // ────────────────────────────────────────────────────────
        System.out.println("\n===== 주문 처리 시뮬레이션 시작 =====");

        OrderProcessor processor = new OrderProcessor(stockMap);

        // 20건의 주문 생성 (재고보다 많아서 일부는 실패함)
        List<Order> orders = new ArrayList<>();
        String[] target = { "자바의 정석", "이펙티브 자바", "노트북", "마우스" };
        for (int i = 0; i < 20; i++) {
            String name = target[i % target.length];
            orders.add(new Order(stockMap.get(name).getProduct()));
        }

        // [9] ExecutorService — 스레드 풀 4개로 병렬 처리
        ExecutorService pool = Executors.newFixedThreadPool(4);
        for (Order o : orders) {
            pool.submit(() -> processor.process(o));
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        // ────────────────────────────────────────────────────────
        // 결과 집계
        // ────────────────────────────────────────────────────────
        System.out.println("\n===== 처리 결과 =====");
        Map<OrderStatus, Long> stats = processor.getProcessed().stream()
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
        stats.forEach((k, v) -> System.out.println(k + " : " + v + "건"));

        System.out.println("\n===== 남은 재고 =====");
        stockMap.forEach((name, stock) ->
            System.out.printf("  %s : %d개%n", name, stock.getQuantity()));

        System.out.println("\n시뮬레이션 종료.");
    }
}
