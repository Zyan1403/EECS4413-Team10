package ca.yorku.eecs4413.payment;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** A payment is either a saved card (token) or a typed card (number, expiry, cvv), never both and never neither. */
@Documented
@Constraint(validatedBy = ValidAuthorizeRequest.Validator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidAuthorizeRequest {

    String message() default "invalid payment request";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidAuthorizeRequest, AuthorizeRequest> {

        @Override
        public boolean isValid(AuthorizeRequest r, ConstraintValidatorContext ctx) {
            ctx.disableDefaultConstraintViolation();
            boolean ok = true;
            if (r.usesToken()) {
                if (present(r.cardNumber()) || present(r.expiry()) || present(r.cvv())) {
                    ok = fail(ctx, "token", "send either a token or card details, not both");
                }
            } else {
                // Typed card: all three are needed. (Format is checked by the field patterns.)
                if (!present(r.cardNumber())) ok = fail(ctx, "cardNumber", "must not be blank");
                if (!present(r.expiry())) ok = fail(ctx, "expiry", "must not be blank");
                if (!present(r.cvv())) ok = fail(ctx, "cvv", "must not be blank");
            }
            return ok;
        }

        private static boolean present(String s) {
            return s != null && !s.isBlank();
        }

        private static boolean fail(ConstraintValidatorContext ctx, String field, String message) {
            ctx.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
            return false;
        }
    }
}
