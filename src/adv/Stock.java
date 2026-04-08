package adv;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 제네릭 재고 박스 — 어떤 종류의 Product 든 담을 수 있다.
 *
 * <T extends Product> 의 의미:
 *   "T 는 Product 또는 그 하위 타입이어야 한다" 는 제한.
 *   → Stock<Book>, Stock<Electronics> 는 OK
 *   → Stock<String> 은 컴파일 에러
 *   이를 "bounded type parameter" 라 부른다.
 *
 * 왜 AtomicInteger 인가?
 *   여러 스레드가 동시에 decrease() 를 호출할 수 있다.
 *   일반 int 라면:
 *     int cur = quantity;     // 스레드 A 가 5 를 읽음
 *     // 그 사이 스레드 B 도 5 를 읽음
 *     quantity = cur - 1;     // A 가 4 로 만듦
 *     quantity = cur - 1;     // B 도 4 로 만듦 → 1개가 증발!
 *   AtomicInteger 의 compareAndSet 으로 이런 race condition 을 막는다.
 */
public class Stock<T extends Product> {

    /** 이 박스가 보관하는 상품 (생성 후 변경 불가) */
    private final T product;

    /** 현재 수량 — 멀티스레드 안전한 카운터 */
    private final AtomicInteger quantity;

    public Stock(T product, int quantity) {
        this.product = product;
        // 초기 수량을 AtomicInteger 로 감싼다.
        this.quantity = new AtomicInteger(quantity);
    }

    public T   getProduct()  { return product; }
    public int getQuantity() { return quantity.get(); }

    /**
     * 수량 1 차감. 재고가 없으면 OutOfStockException.
     *
     * CAS (Compare-And-Set) 패턴:
     *   1. 현재 값을 읽는다 (cur).
     *   2. cur 이 여전히 quantity 의 값이라면 cur-1 로 바꾼다. (원자적)
     *   3. 그 사이 다른 스레드가 값을 바꿨다면 compareAndSet 이 false 반환 → 다시 시도.
     *
     * 이 방식은 락을 걸지 않으므로 synchronized 보다 가볍고 빠르다 (lock-free).
     */
    public void decrease() {
        while (true) {
            int cur = quantity.get();
            if (cur <= 0) {
                throw new OutOfStockException(product.getName() + " 재고 부족");
            }
            // "현재 값이 cur 이면 cur-1 로 교체" 를 원자적으로 시도
            if (quantity.compareAndSet(cur, cur - 1)) return;
            // 실패했다면 누군가 먼저 값을 바꿨다는 뜻 → while 로 재시도
        }
    }
}
