// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.validators;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.appslandia.common.base.CodeGroup;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.CaseUtils;
import com.appslandia.common.utils.ReflectionUtils;
import com.appslandia.common.utils.SplitUtils;
import com.appslandia.common.utils.SplittingBehavior;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 *
 * @author Loc Ha
 *
 */
@Target({ ElementType.METHOD, ElementType.FIELD, ElementType.ANNOTATION_TYPE, ElementType.CONSTRUCTOR,
    ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = { MultiCodes.ConstraintValidatorImpl.class })
@Documented
public @interface MultiCodes {

  String message() default "{com.appslandia.common.validators.MultiCodes.message}";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  Class<?> source();

  String codeGroup();

  public static class ConstraintValidatorImpl implements ConstraintValidator<MultiCodes, String> {

    private Set<String> validValues;

    @Override
    public void initialize(MultiCodes annotation) {
      var codeClass = annotation.source();
      var codeGroup = annotation.codeGroup();
      var defCodeGroup = CaseUtils.toSnakeCase(codeClass.getSimpleName());

      var codes = new HashSet<String>();
      try {
        for (Field field : codeClass.getDeclaredFields()) {
          if (!ReflectionUtils.isPublicStaticFinal(field.getModifiers())) {
            continue;
          }

          var codeGroupAnn = field.getDeclaredAnnotation(CodeGroup.class);
          if (codeGroupAnn == null) {
            continue;
          }

          var parsedGroup = codeGroupAnn.value().isEmpty() ? defCodeGroup : codeGroupAnn.value();
          if (codeGroup.equals(parsedGroup)) {

            var code = field.get(null);
            Asserts.notNull(code);

            codes.add(code.toString().toLowerCase(Locale.ROOT));
          }
        }

      } catch (Exception ex) {
        throw new InitializingException(ex);
      }

      if (codes.isEmpty()) {
        throw new InitializingException("No code values found for group '" + codeGroup + "' in " + codeClass.getName());
      }

      validValues = Collections.unmodifiableSet(codes);
    }

    @Override
    public boolean isValid(String values, ConstraintValidatorContext context) {
      if (values == null) {
        return true;
      }
      var vals = SplitUtils.splitByComma(values, SplittingBehavior.SKIP_NULL);
      return Arrays.stream(vals).allMatch(val -> validValues.contains(val.toLowerCase(Locale.ROOT)));
    }
  }
}
