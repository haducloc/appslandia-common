// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class CryptoFactory<T> extends InitializingObject {

  protected static final String PARAM_FAMILY = "family";
  protected static final String PARAM_FAMILY_TYPE = "familyType";

  protected String family;

  @Override
  protected void init() throws Exception {
    Asserts.notNull(family, "family is required.");
  }

  public abstract String getFamilyType();

  public ValueMap createSpec() {
    initialize();

    var spec = new ValueMap();
    spec.set(PARAM_FAMILY, family);

    var type = Asserts.notNull(getFamilyType());
    spec.set(PARAM_FAMILY_TYPE, type);

    configureSpec(spec);
    return spec;
  }

  protected abstract void configureSpec(ValueMap spec);

  public T create(ValueMap spec) throws IllegalArgumentException, IllegalStateException {
    initialize();
    Arguments.notNull(spec);

    var type = Asserts.notNull(getFamilyType());
    var sType = spec.getStringReq(PARAM_FAMILY_TYPE);
    Arguments.isTrue(type.equals(sType), "family type does not match.");

    var family = spec.getStringReq(PARAM_FAMILY);
    Arguments.isTrue(this.family.equals(family), "family does not match.");

    return newInstance(spec);
  }

  protected abstract T newInstance(ValueMap spec) throws IllegalArgumentException, IllegalStateException;

  public String getFamily() {
    initialize();
    return family;
  }

  public CryptoFactory<T> setFamily(String family) {
    assertNotInitialized();
    this.family = family;
    return this;
  }
}
