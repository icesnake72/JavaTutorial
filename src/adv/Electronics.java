package adv;

/**
 * 전자제품 상품 — Product 의 또 다른 구체 구현체.
 *
 * Book 과 구조는 같지만 카테고리만 다르다.
 * → 다형성(polymorphism)의 좋은 예: 같은 Product 타입으로 다루지만
 *   category() 호출 시 각자 다른 값을 반환한다.
 */
public class Electronics extends Product {

    public Electronics(String name, int price) {
        super(name, price);
    }

    @Override
    public String category() {
        return "ELEC";
    }
}
