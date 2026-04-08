package adv;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 주문 처리기 — 여러 스레드가 동시에 process() 를 호출한다.
 *
 * 동시성 설계:
 *  - 재고 차감은 Stock 내부의 AtomicInteger 가 보호 → 별도 락 불필요.
 *  - 결과 리스트(processed) 는 ArrayList 로 thread-safe 하지 않음 →
 *    add 하는 짧은 구간만 synchronized 로 보호.
 *  - process() 전체를 synchronized 로 잠그면 모든 주문이 한 줄로 줄을 서서
 *    멀티스레드의 의미가 사라진다 → 필요한 곳만 잠그는 것이 핵심.
 *
 * Map<String, Stock<? extends Product>> 의 의미:
 *  - 키: 상품 이름
 *  - 값: 어떤 Product 의 자식이든 담은 Stock (와일드카드 ?)
 *  - 이렇게 하면 Stock<Book>, Stock<Electronics> 를 한 Map 에 같이 담을 수 있다.
 */
public class OrderProcessor {
    /** 상품명 → 재고. 외부에서 주입받는다 (의존성 주입의 기본 형태). */
    private final Map<String, Stock<? extends Product>> stockMap;

    /** 처리된 주문이 누적되는 리스트. 여러 스레드가 동시에 add 하므로 보호 필요. */
    private final List<Order> processed = new ArrayList<>();

    public OrderProcessor(Map<String, Stock<? extends Product>> stockMap) {
        this.stockMap = stockMap;
    }

    /**
     * 주문 1건 처리. ExecutorService 의 worker 스레드들이 동시에 호출한다.
     *
     * 처리 흐름:
     *   1. 해당 상품의 Stock 을 찾는다 (없으면 예외)
     *   2. 상태를 PROCESSING 으로 변경
     *   3. 처리 시간 흉내 (Thread.sleep)
     *   4. 재고 차감 시도 → 실패하면 OutOfStockException
     *   5. 성공 시 DONE, 실패 시 FAILED
     *   6. finally 에서 결과 리스트에 항상 추가
     */
    public void process(Order order) {
        try {
            Stock<?> stock = stockMap.get(order.getProduct().getName());
            if (stock == null) throw new OutOfStockException("상품 없음");

            order.setStatus(OrderStatus.PROCESSING);
            Thread.sleep(100); // 처리 시간 흉내 (실제 환경에서는 DB 작업 등)

            stock.decrease();  // 재고 차감 (Stock 내부 AtomicInteger 가 동시성 보호)
            order.setStatus(OrderStatus.DONE);

        } catch (OutOfStockException e) {
            // 재고 부족 → 비즈니스 실패
            order.setStatus(OrderStatus.FAILED);
            System.out.println("  ✗ " + order + " - " + e.getMessage());

        } catch (InterruptedException e) {
            // sleep 중 인터럽트 → 스레드 종료 신호 복원이 매너
            // Thread.currentThread().interrupt() 를 호출해 인터럽트 상태를 보존한다.
            Thread.currentThread().interrupt();
            order.setStatus(OrderStatus.FAILED);

        } finally {
            // 성공/실패 여부와 무관하게 결과를 누적
            addProcessed(order);
        }
    }

    /**
     * 공용 리스트 보호 — 임계 영역(critical section).
     *
     * synchronized 메서드는 "이 인스턴스에 대한 락" 을 획득해야 진입 가능.
     * → 동시에 여러 스레드가 add 해서 ArrayList 가 깨지는 것을 방지.
     *
     * 이 메서드만 잠그고 process() 본문은 잠그지 않는 이유:
     *   "락은 정말 필요한 짧은 구간에만" 거는 것이 동시성 성능의 핵심이기 때문.
     */
    private synchronized void addProcessed(Order order) {
        processed.add(order);
    }

    public List<Order> getProcessed() { return processed; }
}
