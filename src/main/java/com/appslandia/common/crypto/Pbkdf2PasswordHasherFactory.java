// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import com.appslandia.common.base.Config;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.STR;
import com.appslandia.common.utils.ValueUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class Pbkdf2PasswordHasherFactory extends CryptoFactory<PasswordHasher> {
  private static final String FAMILY_TYPE = "pbkdf2";

  protected String kdfAlgorithm;
  protected String kdfProvider;

  protected Integer saltSize;
  protected Integer iterationCount;
  protected Integer keySize;

  @Override
  protected void init() throws Exception {
    Asserts.notNull(kdfAlgorithm, "kdfAlgorithm is required.");
    Asserts.notNull(saltSize, "saltSize is required.");
    Asserts.notNull(iterationCount, "iterationCount is required.");
    Asserts.notNull(keySize, "keySize is required.");

    Asserts.isTrue(saltSize > 0, "saltSize must be greater than 0.");
    Asserts.isTrue(iterationCount > 0, "iterationCount must be greater than 0.");
    Asserts.isTrue(keySize > 0, "keySize must be greater than 0.");

    super.init();
  }

  @Override
  public Pbkdf2PasswordHasherFactory initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  @Override
  public String getFamilyType() {
    initialize();
    return FAMILY_TYPE;
  }

  @Override
  protected void configureSpec(ValueMap spec) {
    spec.set(PbeKeyDeriver.PARAM_KDF_ALGORITHM, kdfAlgorithm);

    if (kdfProvider != null) {
      spec.set(PbeKeyDeriver.PARAM_KDF_PROVIDER, kdfProvider);
    }

    spec.set(PbeKeyDeriver.PARAM_SALT_SIZE, saltSize);
    spec.set(PbeKeyDeriver.PARAM_ITERATION_COUNT, iterationCount);
    spec.set(PbeKeyDeriver.PARAM_KEY_SIZE, keySize);
  }

  @Override
  protected PasswordHasher newInstance(ValueMap spec) throws IllegalArgumentException, IllegalStateException {
    var impl = new Pbkdf2PasswordHasher();

    var deriver = new PbeKeyDeriver();
    deriver.setKdfAlgorithm(spec.getStringReq(PbeKeyDeriver.PARAM_KDF_ALGORITHM));
    deriver.setKdfProvider(spec.getString(PbeKeyDeriver.PARAM_KDF_PROVIDER));

    deriver.setSaltSize(spec.getInt(PbeKeyDeriver.PARAM_SALT_SIZE));
    deriver.setIterationCount(spec.getInt(PbeKeyDeriver.PARAM_ITERATION_COUNT));
    deriver.setKeySize(spec.getInt(PbeKeyDeriver.PARAM_KEY_SIZE));

    impl.setPbeKeyDeriver(deriver);
    return impl;
  }

  @Override
  public Pbkdf2PasswordHasherFactory setFamily(String family) {
    super.setFamily(family);
    return this;
  }

  public Pbkdf2PasswordHasherFactory setKdfAlgorithm(String kdfAlgorithm) {
    assertNotInitialized();

    this.kdfAlgorithm = kdfAlgorithm;
    return this;
  }

  public Pbkdf2PasswordHasherFactory setKdfProvider(String kdfProvider) {
    assertNotInitialized();

    this.kdfProvider = kdfProvider;
    return this;
  }

  public Pbkdf2PasswordHasherFactory setSaltSize(Integer saltSize) {
    assertNotInitialized();

    this.saltSize = saltSize;
    return this;
  }

  public Pbkdf2PasswordHasherFactory setIterationCount(Integer iterationCount) {
    assertNotInitialized();

    this.iterationCount = iterationCount;
    return this;
  }

  public Pbkdf2PasswordHasherFactory setKeySize(Integer keySize) {
    assertNotInitialized();

    this.keySize = keySize;
    return this;
  }

  @Override
  public String toString() {
    initialize();

    var provider = ValueUtils.valueOrAlt(kdfProvider, "");
    return STR.fmt("family={},familyType={},kdfAlgorithm={},kdfProvider={},saltSize={},iterationCount={},keySize={}",
        getFamily(), getFamilyType(), kdfAlgorithm, provider, saltSize, iterationCount, keySize);
  }

  public static Pbkdf2PasswordHasherFactory from(Config spec) {
    var familyType = spec.getStringReq(PARAM_FAMILY_TYPE);
    Arguments.isTrue(FAMILY_TYPE.equals(familyType), "family type does not match.");

    // @formatter:off
    return new Pbkdf2PasswordHasherFactory()
        .setFamily(spec.getStringReq(PARAM_FAMILY))
        .setKdfAlgorithm(spec.getStringReq(PbeKeyDeriver.PARAM_KDF_ALGORITHM))
        .setKdfProvider(spec.getString(PbeKeyDeriver.PARAM_KDF_PROVIDER))
        .setSaltSize(spec.getInt(PbeKeyDeriver.PARAM_SALT_SIZE))
        .setIterationCount(spec.getInt(PbeKeyDeriver.PARAM_ITERATION_COUNT))
        .setKeySize(spec.getInt(PbeKeyDeriver.PARAM_KEY_SIZE))
        .initialize();
    // @formatter:on
  }
}
