package adv;

/**
 * 재고 부족 시 발생하는 사용자 정의 예외.
 *
 * 왜 RuntimeException 을 상속했는가? (Unchecked Exception)
 *  - Checked 로 만들면 호출하는 모든 메서드에 throws 를 강제하게 되어
 *    코드가 지저분해진다.
 *  - 재고 부족은 "비즈니스 규칙 위반" 이지 "복구 가능한 시스템 오류"가 아니므로
 *    호출자가 잡고 싶을 때만 잡도록 Unchecked 로 설계했다.
 *  - OrderProcessor 가 한 곳에서 try-catch 로 처리하여 주문 상태를 FAILED 로 변경.
 *
 * 사용자 정의 예외의 장점:
 *  - 일반 RuntimeException 보다 의미가 명확하다.
 *  - catch 절에서 다른 예외와 구분해서 처리 가능.
 */
public class OutOfStockException extends RuntimeException {
    public OutOfStockException(String msg) {
        super(msg);
    }
}
