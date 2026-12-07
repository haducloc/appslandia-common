// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.jose.JoseGson;
import com.appslandia.common.json.JsonProcessor;
import com.appslandia.common.utils.ConfigUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class SdsPasswordHasherTest {

  @Test
  public void test_hash() {
    var hasher = new TestSdsPasswordHasher();
    var password = "secret".toCharArray();

    try {
      var hash = hasher.hash(password);

      Assertions.assertNotNull(hash);
      Assertions.assertTrue(hash.contains("."));

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  @Test
  public void test_verify() {
    var hasher = new TestSdsPasswordHasher();
    var password = "secret".toCharArray();

    try {
      var hash = hasher.hash(password);
      Assertions.assertNotNull(hash);

      var success = hasher.verify(password, hash);
      Assertions.assertTrue(success);

    } catch (Exception ex) {
      Assertions.fail(ex);
    }
  }

  private static final class TestSdsPasswordHasher extends SdsPasswordHasher {

    private final JsonProcessor jsonProcessor = JoseGson.newJsonProcessor();

    private final CryptoFactoryManager<PasswordHasher> factoryManager = new CryptoFactoryManager<PasswordHasher>()
        .registerFactory(Pbkdf2PasswordHasherFactory.from(ConfigUtils.toConfig(
            "family=pbkdf2_v1,familyType=pbkdf2,kdfAlgorithm=PBKDF2WithHmacSHA256,saltSize=16,iterationCount=50000,keySize=32")));

    @Override
    protected JsonProcessor getJsonProcessor() {
      return jsonProcessor;
    }

    @Override
    protected CryptoFactoryManager<PasswordHasher> getFactoryManager() {
      return factoryManager;
    }
  }
}
