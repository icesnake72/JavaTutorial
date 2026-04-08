package adv;

/**
 * 할인 정책 — 함수형 인터페이스 (전략 패턴, Strategy Pattern).
 *
 * "추상 메서드가 단 하나"인 인터페이스를 함수형 인터페이스라 한다.
 * → 람다식으로 구현체를 즉석에서 만들 수 있다.
 *
 * 사용 예:
 *   DiscountPolicy noDiscount = price -> price;
 *   DiscountPolicy tenPercent = price -> (int)(price * 0.9);
 *   DiscountPolicy fixed5000  = price -> Math.max(0, price - 5000);
 *
 * 새로운 정책을 만들고 싶다면 클래스를 따로 만들 필요 없이
 * 람다 한 줄만 작성하면 된다 → 개방-폐쇄 원칙(OCP) 충실.
 *
 * @FunctionalInterface 어노테이션은 "이 인터페이스는 함수형이어야 한다"고
 * 컴파일러에게 알려주는 표식이다. 추상 메서드를 2개 이상 만들면 컴파일 에러.
 */
@FunctionalInterface
public interface DiscountPolicy {
    /** 원가를 받아서 할인 적용된 가격을 반환한다. */
    int apply(int price);
}
