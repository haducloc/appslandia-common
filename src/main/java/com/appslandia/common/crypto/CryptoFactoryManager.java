// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.util.Collections;
import java.util.Map;

import com.appslandia.common.base.CaseInsensitiveMap;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.TextBuilder;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.ObjectUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class CryptoFactoryManager<T> extends InitializingObject {

  protected String currentFamily;
  protected Map<String, CryptoFactory<T>> factories = new CaseInsensitiveMap<>();

  @Override
  protected void init() throws Exception {
    if (currentFamily == null && factories.size() == 1) {
      currentFamily = factories.keySet().iterator().next();
    }

    Asserts.notNull(currentFamily);
    Asserts.hasEntries(factories);

    this.factories = Collections.unmodifiableMap(factories);
  }

  public CryptoFactoryManager<T> registerFactory(CryptoFactory<T> factory) {
    assertNotInitialized();

    factories.put(factory.getFamily(), factory);
    return this;
  }

  public CryptoFactoryManager<T> setCurrentFamily(String currentFamily) {
    assertNotInitialized();

    this.currentFamily = currentFamily;
    return this;
  }

  public CryptoFactory<T> getFactory(String family) throws IllegalArgumentException {
    Arguments.notNull(family);
    initialize();

    var factory = factories.get(family);
    return Arguments.notNull(factory, "No CryptoFactory is registered for family '{}'.", family);
  }

  public CryptoFactory<T> getCurrentFactory() {
    initialize();
    return getFactory(currentFamily);
  }

  // @formatter:off
  @Override
  public String toString() {
    initialize();

    var desc = new TextBuilder(512);
    desc.append(ObjectUtils.toIdHash(this)).append("[").appendln();

    for (var impl : factories.entrySet()) {
      var isCurrent = impl.getKey().equalsIgnoreCase(currentFamily);

      desc.appendsp(2)
          .append(isCurrent ? "* " : "  ")
          .append(ObjectUtils.toIdHash(impl.getValue())).append("(").appendln()
          .appendsp(4).append("family: ").append(impl.getKey()).appendln()
          .appendsp(4).append("factory: ").append(impl.getValue()).appendln()
          .appendsp(2).appendln(")");
    }
    desc.append("]").appendln();
    return desc.toString();
  }
  // @formatter:on
}
