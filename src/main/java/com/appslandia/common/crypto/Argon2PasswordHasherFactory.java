// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import org.bouncycastle.crypto.params.Argon2Parameters;

import com.appslandia.common.base.Config;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.STR;

/**
 *
 * @author Loc Ha
 *
 */
public class Argon2PasswordHasherFactory extends CryptoFactory<PasswordHasher> {
  private static final String FAMILY_TYPE = "argon2";
  protected int version = Argon2Parameters.ARGON2_VERSION_13;

  public static final String PARAM_VERSION = "version";
  public static final String PARAM_SALT_SIZE = "saltSize";
  public static final String PARAM_ITERATION_COUNT = "iterationCount";
  public static final String PARAM_MEMORY_SIZE_KB = "memorySizeKb";
  public static final String PARAM_PARALLELISM = "parallelism";
  public static final String PARAM_KEY_SIZE = "keySize";

  protected Integer saltSize;
  protected Integer iterationCount;
  protected Integer memorySizeKb;
  protected Integer parallelism;
  protected Integer keySize;

  @Override
  public Argon2PasswordHasherFactory initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  @Override
  protected void init() throws Exception {
    Asserts.isTrue(version == Argon2Parameters.ARGON2_VERSION_10 || version >= Argon2Parameters.ARGON2_VERSION_13,
        "Argon2 version is invalid.");

    Asserts.notNull(saltSize, "saltSize is required.");
    Asserts.notNull(iterationCount, "iterationCount is required.");
    Asserts.notNull(memorySizeKb, "memorySizeKb is required.");
    Asserts.notNull(parallelism, "parallelism is required.");
    Asserts.notNull(keySize, "keySize is required.");

    Asserts.isTrue(saltSize >= 16, "saltSize must be at least 16 bytes.");
    Asserts.isTrue(iterationCount > 0, "iterationCount must be greater than 0.");
    Asserts.isTrue(parallelism > 0, "parallelism must be greater than 0.");
    Asserts.isTrue(memorySizeKb >= 8L * parallelism, "memorySizeKb must be at least 8 times parallelism.");
    Asserts.isTrue(memorySizeKb % (4L * parallelism) == 0, "memorySizeKb must be divisible by 4 times parallelism.");
    Asserts.isTrue(keySize >= 16, "keySize must be at least 16 bytes.");

    super.init();
  }

  @Override
  public String getFamilyType() {
    initialize();
    return FAMILY_TYPE;
  }

  @Override
  protected void configureSpec(ValueMap spec) {
    spec.set(PARAM_VERSION, version);
    spec.set(PARAM_SALT_SIZE, saltSize);
    spec.set(PARAM_ITERATION_COUNT, iterationCount);
    spec.set(PARAM_MEMORY_SIZE_KB, memorySizeKb);
    spec.set(PARAM_PARALLELISM, parallelism);
    spec.set(PARAM_KEY_SIZE, keySize);
  }

  @Override
  protected PasswordHasher newInstance(ValueMap spec) throws IllegalArgumentException, IllegalStateException {
    // @formatter:off
    return new Argon2PasswordHasher()
        .setVersion(spec.getInt(PARAM_VERSION))
        .setSaltSize(spec.getInt(PARAM_SALT_SIZE))
        .setIterationCount(spec.getInt(PARAM_ITERATION_COUNT))
        .setMemorySizeKb(spec.getInt(PARAM_MEMORY_SIZE_KB))
        .setParallelism(spec.getInt(PARAM_PARALLELISM))
        .setKeySize(spec.getInt(PARAM_KEY_SIZE));
    // @formatter:on
  }

  @Override
  public Argon2PasswordHasherFactory setFamily(String family) {
    super.setFamily(family);
    return this;
  }

  public Argon2PasswordHasherFactory setVersion(int version) {
    assertNotInitialized();
    this.version = version;
    return this;
  }

  public Argon2PasswordHasherFactory setSaltSize(Integer saltSize) {
    assertNotInitialized();
    this.saltSize = saltSize;
    return this;
  }

  public Argon2PasswordHasherFactory setIterationCount(Integer iterationCount) {
    assertNotInitialized();
    this.iterationCount = iterationCount;
    return this;
  }

  public Argon2PasswordHasherFactory setMemorySizeKb(Integer memorySizeKb) {
    assertNotInitialized();
    this.memorySizeKb = memorySizeKb;
    return this;
  }

  public Argon2PasswordHasherFactory setParallelism(Integer parallelism) {
    assertNotInitialized();
    this.parallelism = parallelism;
    return this;
  }

  public Argon2PasswordHasherFactory setKeySize(Integer keySize) {
    assertNotInitialized();
    this.keySize = keySize;
    return this;
  }

  @Override
  public String toString() {
    initialize();
    return STR.fmt(
        "family={},familyType={},version={},saltSize={},iterationCount={},memorySizeKb={},parallelism={},keySize={}",
        getFamily(), getFamilyType(), version, saltSize, iterationCount, memorySizeKb, parallelism, keySize);
  }

  public static Argon2PasswordHasherFactory from(Config spec) {
    var familyType = spec.getStringReq(PARAM_FAMILY_TYPE);
    Arguments.isTrue(FAMILY_TYPE.equals(familyType), "family type does not match.");

    // @formatter:off
    return new Argon2PasswordHasherFactory()
        .setFamily(spec.getStringReq(PARAM_FAMILY))
        .setVersion(spec.getIntOpt(PARAM_VERSION))
        .setSaltSize(spec.getIntOpt(PARAM_SALT_SIZE))
        .setIterationCount(spec.getIntOpt(PARAM_ITERATION_COUNT))
        .setMemorySizeKb(spec.getIntOpt(PARAM_MEMORY_SIZE_KB))
        .setParallelism(spec.getIntOpt(PARAM_PARALLELISM))
        .setKeySize(spec.getIntOpt(PARAM_KEY_SIZE))
        .initialize();
    // @formatter:on
  }
}
