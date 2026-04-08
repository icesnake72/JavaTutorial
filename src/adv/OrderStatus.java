package adv;

/**
 * 주문 상태를 표현하는 enum.
 *
 * 왜 enum 인가?
 *  - 주문 상태는 "정해진 몇 개 중 하나"여야 한다. String 으로 두면 오타 위험.
 *  - enum 으로 만들면 컴파일 시점에 잘못된 값 사용을 막을 수 있다.
 *  - switch 문에서 모든 케이스 검사 가능 → 누락 방지.
 *
 * 상태 전이:
 *   READY → PROCESSING → DONE
 *                     ↘ FAILED  (재고 부족 등)
 */
public enum OrderStatus {
    READY,        // 생성 직후 (아직 처리 시작 전)
    PROCESSING,   // 처리 중
    DONE,         // 처리 성공
    FAILED        // 처리 실패 (재고 부족, 예외 등)
}
