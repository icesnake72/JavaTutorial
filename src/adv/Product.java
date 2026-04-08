package adv;

/**
 * 모든 상품의 공통 부모 (추상 클래스).
 *
 * 왜 인터페이스가 아니라 추상 클래스인가?
 *  - name, price 같은 "공통 상태(필드)"를 자식들이 공유해야 하기 때문.
 *  - 인터페이스는 상태를 가질 수 없다 (Java 8 이후 default 메서드는 가능하지만 필드는 불가).
 *  - 자식 간에 동작은 다르지만 골격은 같다 → 추상 클래스로 골격을 잡고
 *    달라지는 부분만 abstract 로 위임 (Template Method 패턴의 기초).
 *
 * 학습 포인트:
 *  - private final 필드 → 캡슐화 + 불변성
 *  - getter 만 제공, setter 없음 → 외부에서 가격을 임의로 바꿀 수 없음
 *  - abstract 메서드 → 자식이 반드시 구현해야 함 (강제)
 *  - toString() 오버라이드 → System.out.println(product) 로 보기 좋게 출력
 */
public abstract class Product {
    // [캡슐화] 필드는 private 으로 외부 접근 차단
    // [불변성] final 로 한 번 정해지면 바꿀 수 없게 보호
    private final String name;
    private final int price;

    /**
     * 생성자에서 모든 final 필드를 초기화한다.
     * → 한 번 만들어진 상품 정보는 절대 바뀌지 않는다.
     */
    public Product(String name, int price) {
        this.name = name;
        this.price = price;
    }

    public String getName()  { return name; }
    public int    getPrice() { return price; }

    /**
     * 카테고리는 상품 종류마다 다르므로 자식이 결정한다.
     * abstract 키워드는 "이 메서드는 비워두고, 자식이 반드시 구현하라"는 의미.
     * → abstract 메서드가 하나라도 있으면 클래스도 abstract 여야 한다.
     */
    public abstract String category();

    /**
     * Object.toString() 을 오버라이드하여 사람이 읽기 쉬운 형태로 출력.
     * println 이나 문자열 결합 시 자동 호출된다.
     */
    @Override
    public String toString() {
        return String.format("[%s] %s (%,d원)", category(), name, price);
    }
}
