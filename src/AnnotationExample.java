import java.lang.annotation.*;
import java.lang.reflect.Field;

public class AnnotationExample {

  // ─── 1. 커스텀 Annotation 정의 ───

  /** 필수 입력 필드 검증 */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.FIELD)
  @interface NotEmpty {
    String message() default "값이 비어있습니다";
  }

  /** 숫자 범위 검증 */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.FIELD)
  @interface Range {
    int min() default 0;
    int max() default Integer.MAX_VALUE;
    String message() default "범위를 벗어났습니다";
  }

  /** 메서드 실행 시 로그 출력 */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.METHOD)
  @interface LogExecution {
  }

  // ─── 2. Annotation을 적용한 도메인 클래스 ───

  static class User {
    @NotEmpty(message = "이름은 필수입니다")
    String name;

    @NotEmpty(message = "이메일은 필수입니다")
    String email;

    @Range(min = 1, max = 150, message = "나이는 1~150 사이여야 합니다")
    int age;

    User(String name, String email, int age) {
      this.name = name;
      this.email = email;
      this.age = age;
    }

    @Override
    public String toString() {
      return String.format("User{name='%s', email='%s', age=%d}", name, email, age);
    }
  }

  // ─── 3. Annotation Processor (Reflection 기반) ───

  static class Validator {

    static void validate(Object obj) throws Exception {
      Class<?> clazz = obj.getClass();

      for (Field field : clazz.getDeclaredFields()) {
        field.setAccessible(true);

        // @NotEmpty 처리
        if (field.isAnnotationPresent(NotEmpty.class)) {
          NotEmpty ann = field.getAnnotation(NotEmpty.class);
          Object value = field.get(obj);
          if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(
                String.format("[%s] %s", field.getName(), ann.message()));
          }
        }

        // @Range 처리
        if (field.isAnnotationPresent(Range.class)) {
          Range ann = field.getAnnotation(Range.class);
          int value = field.getInt(obj);
          if (value < ann.min() || value > ann.max()) {
            throw new IllegalArgumentException(
                String.format("[%s] %s (값: %d, 허용: %d~%d)",
                    field.getName(), ann.message(), value, ann.min(), ann.max()));
          }
        }
      }
    }
  }

  // ─── 4. @LogExecution 처리 (간이 AOP) ───

  static class Service {

    @LogExecution
    void createUser(User user) throws Exception {
      Validator.validate(user);
      System.out.println("  사용자 생성 완료: " + user);
    }
  }

  static void invokeWithLog(Object target, String methodName, Object... args) throws Exception {
    var method = target.getClass().getDeclaredMethod(methodName, User.class);

    if (method.isAnnotationPresent(LogExecution.class)) {
      System.out.printf("▶ [LOG] %s.%s() 호출%n",
          target.getClass().getSimpleName(), methodName);
      long start = System.nanoTime();

      try {
        method.invoke(target, args);
      } catch (Exception e) {
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        System.out.printf("▶ [LOG] 예외 발생: %s%n", cause.getMessage());
        throw (Exception) cause;
      }

      long elapsed = (System.nanoTime() - start) / 1_000_000;
      System.out.printf("▶ [LOG] 실행 완료 (%dms)%n", elapsed);
    } else {
      method.invoke(target, args);
    }
  }

  // ─── 5. 실행 ───

  public static void main(String[] args) {
    Service service = new Service();

    // 정상 케이스
    System.out.println("=== 정상 케이스 ===");
    try {
      invokeWithLog(service, "createUser", new User("홍길동", "hong@test.com", 30));
    } catch (Exception e) {
      System.err.println("실패: " + e.getMessage());
    }

    // @NotEmpty 위반
    System.out.println("\n=== @NotEmpty 위반 ===");
    try {
      invokeWithLog(service, "createUser", new User("", "hong@test.com", 25));
    } catch (Exception e) {
      System.err.println("실패: " + e.getMessage());
    }

    // @Range 위반
    System.out.println("\n=== @Range 위반 ===");
    try {
      invokeWithLog(service, "createUser", new User("김철수", "kim@test.com", 200));
    } catch (Exception e) {
      System.err.println("실패: " + e.getMessage());
    }
  }
}
