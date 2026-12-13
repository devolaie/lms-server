package ovh.devolaie.lms.security.configuration;

import org.springframework.security.test.context.support.WithSecurityContext;
import ovh.devolaie.lms.util.user.WithMockCustomUserSecurityContextFactory;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithMockCustomUserSecurityContextFactory.class)
public @interface WithMockCustomUser {
    String value() default "test_instr_uid";

    String[] roles() default {"INSTRUCTOR"};
}
