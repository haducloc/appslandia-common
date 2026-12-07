// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.security.MessageDigest;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.Out;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.ArrayUtils;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public class Pbkdf2PasswordHasher extends InitializingObject implements PasswordHasher {
  static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  static final int MAX_LENGTH_HASH = 1024;

  protected PbeKeyDeriver pbeKeyDeriver;

  @Override
  protected void init() throws Exception {
    Asserts.notNull(pbeKeyDeriver, "pbeKeyDeriver is required.");
  }

  @Override
  public String hash(char[] password) throws CryptoException {
    initialize();
    Arguments.notNull(password, "password is required.");

    var salt = new Out<byte[]>();
    var derived = pbeKeyDeriver.derive(() -> password.clone(), salt);

    var hash = ArrayUtils.append(salt.value, derived);
    return ENCODER.encode(hash);
  }

  @Override
  public boolean verify(char[] password, String hash) throws CryptoException {
    initialize();
    Arguments.notNull(password, "password is required.");
    Arguments.notNull(hash, "hash is required.");

    if (hash.length() > MAX_LENGTH_HASH) {
      return false;
    }

    var saltSize = pbeKeyDeriver.getSaltSize();
    var keySize = pbeKeyDeriver.getKeySize();

    final byte[] hashBytes;
    try {
      hashBytes = ENCODER.decode(hash);
    } catch (IllegalArgumentException ex) {
      return false;
    }

    if (hashBytes.length != saltSize + keySize) {
      return false;
    }

    var salt = new byte[saltSize];
    var inputDerived = new byte[keySize];
    ArrayUtils.copy(hashBytes, salt, inputDerived);

    var derived = pbeKeyDeriver.derive(() -> password.clone(), salt);
    return MessageDigest.isEqual(inputDerived, derived);
  }

  public PbeKeyDeriver getPbeKeyDeriver() {
    initialize();
    return pbeKeyDeriver;
  }

  public Pbkdf2PasswordHasher setPbeKeyDeriver(PbeKeyDeriver pbeKeyDeriver) {
    assertNotInitialized();
    this.pbeKeyDeriver = pbeKeyDeriver;
    return this;
  }
}
