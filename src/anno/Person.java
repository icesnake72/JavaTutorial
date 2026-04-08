package anno;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Person {
    private String name;
    private int age;

    @MyMarker
    public void go() {
        System.out.println(name + "이(가) 갑니다");        
    }

    @MyMarker
    public void sleep() {
        System.out.println(name + "이(가) 잡니다");        
    }

    public void eat() {
        System.out.println(name + "이(가) 밥을 먹습니다.");
    }
}
