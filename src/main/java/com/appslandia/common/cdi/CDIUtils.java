// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.cdi;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.ObjectUtils;
import com.appslandia.common.utils.ReflectionUtils;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.context.spi.CreationalContext;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.util.TypeLiteral;
import jakarta.inject.Singleton;

/**
 * @author Loc Ha
 */
public class CDIUtils {

  public static <T> BeanReference<T> getReference(BeanManager beanManager, Class<T> type, Annotation... qualifiers) {
    var beans = beanManager.getBeans(type, qualifiers);

    Bean<T> bean = ObjectUtils.cast(beanManager.resolve(beans));
    if (bean == null) {
      throw new IllegalArgumentException("No CDI bean found: " + type.getName());
    }

    return createReference(beanManager, bean, type);
  }

  public static <T> BeanReference<T> getReference(BeanManager beanManager, String name, Class<T> type) {
    var beans = beanManager.getBeans(name);
    Bean<T> bean = ObjectUtils.cast(beanManager.resolve(beans));

    if (bean == null) {
      throw new IllegalArgumentException("No CDI bean found: " + name);
    }

    return createReference(beanManager, bean, type);
  }

  private static <T> BeanReference<T> createReference(BeanManager beanManager, Bean<T> bean, Type type) {
    var scope = bean.getScope();

    var isDependent = scope == Dependent.class;
    var isSingleton = scope == Singleton.class;

    if (!beanManager.isNormalScope(scope) && !isDependent && !isSingleton) {
      throw new IllegalStateException(
          "Unsupported scope: " + bean.getBeanClass().getName() + " [scope=" + scope.getName() + "]");
    }

    CreationalContext<T> ctx = ObjectUtils.cast(beanManager.createCreationalContext(bean));
    var referenceCreated = false;

    try {
      T reference = ObjectUtils.cast(beanManager.getReference(bean, type, ctx));
      referenceCreated = true;

      if (isDependent) {
        return new BeanReference<>(bean, reference, ctx);
      } else {
        return new BeanReference<>(bean, reference, null);
      }

    } finally {

      if (!referenceCreated || (!isDependent && !isSingleton)) {
        ctx.release();
      }
    }
  }

  public static <T> void consumeReferences(BeanManager beanManager, Type type, Annotation[] qualifiers,
      BiConsumer<Class<?>, BeanReference<T>> consumer) {

    Set<Bean<T>> beans = ObjectUtils.cast(beanManager.getBeans(type, qualifiers));
    for (var bean : beans) {
      var scope = bean.getScope();

      var isDependent = scope == Dependent.class;
      var isSingleton = scope == Singleton.class;

      if (!beanManager.isNormalScope(scope) && !isDependent && !isSingleton) {
        throw new IllegalStateException(
            "Unsupported scope: " + bean.getBeanClass().getName() + " [scope=" + scope.getName() + "]");
      }

      CreationalContext<T> ctx = ObjectUtils.cast(beanManager.createCreationalContext(bean));
      BeanReference<T> beanRef = null;
      var referenceCreated = false;

      try {
        T reference = ObjectUtils.cast(beanManager.getReference(bean, type, ctx));
        referenceCreated = true;

        if (isDependent) {
          beanRef = new BeanReference<>(bean, reference, ctx);
        } else {
          beanRef = new BeanReference<>(bean, reference, null);
        }

        consumer.accept(bean.getBeanClass(), beanRef);

      } finally {
        if (beanRef != null) {
          beanRef.destroy();
        }

        if (!referenceCreated || (!isDependent && !isSingleton)) {
          ctx.release();
        }
      }
    }
  }

  public static <T> void consumeSuppliers(BeanManager beanManager, Class<?> markerType, Consumer<T> consumer) {
    Arguments.notNull(beanManager);
    Arguments.notNull(markerType);
    Arguments.notNull(consumer);

    var type = new TypeLiteral<CDISupplier<T>>() {
    }.getType();

    CDIUtils.consumeReferences(beanManager, type, ReflectionUtils.EMPTY_ANNOTATIONS, (bc, br) -> {

      var supplier = bc.getDeclaredAnnotation(Supplier.class);
      if (supplier != null && supplier.value() == markerType) {
        Asserts.isTrue(br.isDependent() || br.isApplicationScoped() || br.isSingleton());

        CDISupplier<T> cdiSupplier = ObjectUtils.cast(br.get());
        consumer.accept(cdiSupplier.get());
      }
    });
  }
}
