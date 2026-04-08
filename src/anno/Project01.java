package anno;

import java.lang.reflect.Method;

public class Project01 {
    public static void main(String[] args) throws Exception {
        System.out.println();
        System.out.printf("%d", 10);
        Person p1 = new Person("홍길동", 20);
        Person p2 = Person.builder()
                    .age(30)
                    .name("아이유")
                    .build();

        System.out.println(p1);
        System.out.println(p2);

        // [1] Person 클래스의 "메타정보(Class 객체)"를 가져온다.
        //     - Person.class 는 "Person 이라는 클래스 자체"를 표현하는 Class 객체이다.
        //     - 이 Class 객체를 통해 생성자, 메서드, 필드, 어노테이션 등의
        //       모든 정보를 런타임에 조회/조작할 수 있다 (이것을 '리플렉션'이라 한다).
        //     - 변수 타입을 Class<?> 로 선언한 이유:
        //         · <?> 는 와일드카드로 "어떤 타입의 Class 든 담을 수 있다"는 의미.
        //         · Class<Person> 으로 한정하지 않았기 때문에 나중에 다른 클래스로
        //           바꿔도 같은 코드 구조를 재사용할 수 있다.
        Class<?> clazz = Person.class;

        // [2] Class 객체로부터 "기본 생성자(파라미터 없는 생성자)"를 찾아서
        //     새로운 Person 인스턴스를 만든다. 즉, 아래 두 줄과 동일한 효과:
        //         Constructor<?> ctor = clazz.getDeclaredConstructor();
        //         Object instance = ctor.newInstance();
        //
        //     - getDeclaredConstructor()  : 인자 목록에 해당하는 생성자를 찾는다.
        //                                   인자를 비워두었으므로 "기본 생성자"를 찾는다.
        //                                   → Person 에 @NoArgsConstructor 가 있어야 동작한다.
        //                                   없으면 NoSuchMethodException 발생.
        //     - newInstance()             : 찾은 생성자를 실제로 호출해서 객체를 생성한다.
        //                                   → new Person() 과 같은 효과.
        //
        //     반환 타입이 Object 인 이유:
        //       Class<?> 에서 만든 객체이므로 컴파일러는 정확한 타입을 알 수 없다.
        //       그래서 가장 상위 타입인 Object 로 받는다.
        //       (특정 타입으로 쓰고 싶다면 (Person) instance 처럼 캐스팅 필요)
        //
        //     이 한 줄에서 발생할 수 있는 체크 예외들:
        //       · NoSuchMethodException     : 해당 생성자가 없을 때
        //       · InstantiationException    : 추상 클래스/인터페이스라 인스턴스화 불가
        //       · IllegalAccessException    : 생성자가 private 등으로 접근 불가
        //       · InvocationTargetException : 생성자 내부에서 예외가 발생한 경우
        //     → 위 예외들은 모두 ReflectiveOperationException 의 하위 클래스이며,
        //       현재는 main 메서드의 throws Exception 으로 일괄 위임 처리하고 있다.
        Object instance = clazz.getDeclaredConstructor().newInstance();

        // 클래스의 모든 메서드를 순회
        for (Method method : clazz.getDeclaredMethods()) {
            // @MyTest 어노테이션이 붙은 메서드만 실행
            if (method.isAnnotationPresent(MyMarker.class)) {
                System.out.println(">>> " + method.getName() + " 호출");
                method.invoke(instance);
            }
        }

        // ============================================================
        // 추가 예제: 이미 만들어둔 p1 인스턴스를 대상으로
        //          @MyMarker 가 달린 메서드만 골라서 호출하기
        // ------------------------------------------------------------
        // 위쪽 예제와의 차이:
        //   · 위쪽: newInstance() 로 "새로 만든 빈 Person" 을 사용 → name 이 null
        //   · 아래: 이미 "홍길동" 으로 초기화된 p1 을 그대로 사용 → 실제 이름 출력
        // 핵심 포인트:
        //   · Class 객체는 p1.getClass() 로도 얻을 수 있다 (Person.class 와 동일).
        //   · invoke() 의 첫 번째 인자로 "메서드를 호출할 대상 인스턴스"를 넘긴다.
        // ============================================================
        System.out.println("----- p1 인스턴스로 @MyMarker 메서드 호출 -----");

        // p1 의 실제 클래스 정보를 가져온다 (= Person.class 와 같음)
        Class<?> clazz2 = p1.getClass();

        // p1 클래스의 모든 메서드를 순회
        for (Method method : clazz2.getDeclaredMethods()) {
            // @MyMarker 어노테이션이 붙은 메서드만 실행
            if (method.isAnnotationPresent(MyMarker.class)) {
                System.out.println(">>> " + method.getName() + " 호출");
                // 첫 번째 인자에 p1 을 넘기면, 그 메서드는 p1 의 필드(name="홍길동")를
                // 사용하면서 실행된다.
                method.invoke(p1);
            }
        }

    }
}
