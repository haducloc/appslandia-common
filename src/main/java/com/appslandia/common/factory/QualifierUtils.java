// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.factory;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Default;
import jakarta.inject.Qualifier;

/**
 *
 * @author Loc Ha
 *
 */
public class QualifierUtils {

  public static boolean matchesQualifiers(Annotation[] beanQualifiers, Annotation[] injectQualifiers) {
    // Default injection
    if ((injectQualifiers.length == 0)
        || ((injectQualifiers.length == 1) && Default.Literal.INSTANCE.equals(injectQualifiers[0]))) {

      return (beanQualifiers.length == 0)
          || ((beanQualifiers.length == 1) && Default.Literal.INSTANCE.equals(beanQualifiers[0]));
    }

    // Match any bean
    if ((injectQualifiers.length == 1) && Any.Literal.INSTANCE.equals(injectQualifiers[0])) {
      return true;
    }

    // All injection qualifiers must match bean qualifiers
    return Arrays.stream(injectQualifiers).filter(q -> !Any.Literal.INSTANCE.equals(q))
        .allMatch(injectQ -> Arrays.stream(beanQualifiers).anyMatch(beanQ -> beanQ.equals(injectQ)));
  }

  public static boolean matchesEventQualifiers(Annotation[] eventQualifiers, Annotation[] listenerQualifiers) {
    // Default listener
    if ((listenerQualifiers.length == 0)
        || ((listenerQualifiers.length == 1) && Default.Literal.INSTANCE.equals(listenerQualifiers[0]))) {

      return (eventQualifiers.length == 0)
          || ((eventQualifiers.length == 1) && Default.Literal.INSTANCE.equals(eventQualifiers[0]));
    }

    // Listen to any event
    if ((listenerQualifiers.length == 1) && Any.Literal.INSTANCE.equals(listenerQualifiers[0])) {
      return true;
    }

    // All listener qualifiers must match event qualifiers
    return Arrays.stream(listenerQualifiers).filter(q -> !Any.Literal.INSTANCE.equals(q))
        .allMatch(listenerQ -> Arrays.stream(eventQualifiers).anyMatch(eventQ -> eventQ.equals(listenerQ)));
  }

  public static Annotation[] parseQualifiers(Annotation[] annotations) {
    List<Annotation> qualifiers = new ArrayList<>(3);

    for (Annotation ann : annotations) {
      if (ann.annotationType().getDeclaredAnnotation(Qualifier.class) != null) {
        qualifiers.add(ann);
      }
    }

    return qualifiers.toArray(new Annotation[qualifiers.size()]);
  }

  public static Annotation[] parseQualifiers(AnnotatedElement element) {
    return parseQualifiers(element.getDeclaredAnnotations());
  }
}
