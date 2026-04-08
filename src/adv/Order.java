package adv;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 주문 객체 — 한 건의 구매 의도를 표현.
 *
 * 학습 포인트:
 *  - static 필드 SEQ 로 모든 Order 가 공유하는 ID 카운터를 만든다.
 *  - AtomicInteger.getAndIncrement() 로 멀티스레드에서도 안전하게 ID 발급.
 *  - id, product 는 final → 한 번 정해지면 변경 불가
 *  - status 만 mutable → 처리 중 상태가 바뀐다 (READY → PROCESSING → DONE/FAILED)
 */
public class Order {

    /**
     * 모든 Order 인스턴스가 공유하는 시퀀스 카운터.
     * static 이므로 클래스당 하나만 존재.
     * 멀티스레드에서 동시에 new Order() 가 호출돼도 ID 가 겹치지 않도록 AtomicInteger 사용.
     */
    private static final AtomicInteger SEQ = new AtomicInteger(1);

    private final int id;            // 주문 고유 번호
    private final Product product;   // 주문 대상 상품
    private OrderStatus status;      // 현재 상태 (변경 가능)

    public Order(Product product) {
        // 1, 2, 3, ... 순으로 ID 발급 (원자적)
        this.id = SEQ.getAndIncrement();
        this.product = product;
        this.status = OrderStatus.READY;  // 초기 상태
    }

    public int         getId()      { return id; }
    public Product     getProduct() { return product; }
    public OrderStatus getStatus()  { return status; }
    public void        setStatus(OrderStatus s) { this.status = s; }

    @Override
    public String toString() {
        return String.format("주문#%d %s [%s]", id, product.getName(), status);
    }
}
