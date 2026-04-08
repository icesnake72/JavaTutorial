package anno;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/*
@Target(ElementType.METHOD)   // 메서드에만 붙일 수 있음
@Target(ElementType.TYPE)     // 클래스/인터페이스에만
@Target(ElementType.FIELD)    // 필드에만

======================================================================================

@Retention — 언제까지 살아있는가?

@Retention(RetentionPolicy.SOURCE)   // 컴파일하면 사라짐 (예: @Override)
@Retention(RetentionPolicy.CLASS)    // .class 파일엔 있지만 런타임엔 못 읽음 (기본값)
@Retention(RetentionPolicy.RUNTIME)  // 런타임에 리플렉션으로 읽을 수 있음 ⭐
 */


@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface MyMarker {

}
