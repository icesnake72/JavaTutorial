package adv;

/**
 * 도서 상품 — Product 의 구체 구현체.
 *
 * 학습 포인트:
 *  - extends 키워드로 상속
 *  - super(name, price) 로 부모 생성자 호출 (반드시 첫 줄)
 *  - @Override 로 부모의 abstract 메서드 구현
 */
public class Book extends Product {

    public Book(String name, int price) {
        // 부모(Product)의 생성자를 호출해서 name/price 를 초기화한다.
        // super(...) 호출은 생성자의 "첫 줄"에 와야 한다.
        super(name, price);
    }

    /** 부모의 abstract category() 를 구현. */
    @Override
    public String category() {
        return "BOOK";
    }
}
