// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.cdi;

import java.util.concurrent.atomic.AtomicBoolean;

import com.appslandia.common.utils.Arguments;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.context.RequestScoped;
import jakarta.enterprise.context.SessionScoped;
import jakarta.enterprise.context.spi.CreationalContext;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.inject.Singleton;

/**
 *
 * @author Loc Ha
 *
 */
public class BeanReference<T> {

  private final Bean<T> bean;
  private final T reference;
  private final CreationalContext<T> creationalContext;

  private final AtomicBoolean destroyed = new AtomicBoolean();

  public BeanReference(Bean<T> bean, T reference, CreationalContext<T> creationalContext) {
    this.bean = Arguments.notNull(bean);
    this.reference = Arguments.notNull(reference);

    this.creationalContext = creationalContext;
  }

  public T get() {
    if (destroyed.get()) {
      throw new IllegalStateException("Bean reference has already been destroyed.");
    }
    return reference;
  }

  /**
   * Destroys this reference.
   *
   * For a {@link Dependent}-scoped bean, destroys the bean instance together with its associated
   * {@link CreationalContext}.
   *
   * For normal-scoped beans and {@link Singleton} beans, no bean destruction is performed because their lifecycle is
   * managed by the CDI container.
   */
  public void destroy() {
    if (destroyed.compareAndSet(false, true)) {

      if (bean.getScope() == Dependent.class) {
        bean.destroy(reference, creationalContext);
      }
    }
  }

  public Bean<T> getBean() {
    return bean;
  }

  public boolean isDependent() {
    return bean.getScope() == Dependent.class;
  }

  public boolean isApplicationScoped() {
    return bean.getScope() == ApplicationScoped.class;
  }

  public boolean isSingleton() {
    return bean.getScope() == Singleton.class;
  }

  public boolean isSessionScoped() {
    return bean.getScope() == SessionScoped.class;
  }

  public boolean isRequestScoped() {
    return bean.getScope() == RequestScoped.class;
  }
}
