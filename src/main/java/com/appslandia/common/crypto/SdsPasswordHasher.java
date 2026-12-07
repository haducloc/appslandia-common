// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import com.appslandia.common.base.BaseEncoder;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.json.JsonException;
import com.appslandia.common.json.JsonProcessor;
import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class SdsPasswordHasher implements PasswordHasher {

  private static final BaseEncoder ENCODER = BaseEncoder.BASE64_URL_NP;
  private static final int MAX_LENGTH_HASH = 4096;

  protected abstract JsonProcessor getJsonProcessor();

  protected abstract CryptoFactoryManager<PasswordHasher> getFactoryManager();

  @Override
  public SdsPasswordHasher initialize() throws InitializingException {
    return this;
  }

  @Override
  public String hash(char[] password) throws CryptoException {
    Arguments.notNull(password, "password is required.");

    var factory = getFactoryManager().getCurrentFactory();
    PasswordHasher hasher = null;

    try {
      var header = factory.createSpec();
      var base64Header = ENCODER.encode(getJsonProcessor().toByteArray(header));

      hasher = factory.create(header);
      var hash = hasher.hash(password);

      return base64Header + "." + hash;

    } catch (JsonException | IllegalArgumentException ex) {
      throw new CryptoException("Failed to encode password hash header.", ex);

    } finally {
      if (hasher != null) {
        CryptoUtils.destroy(hasher);
      }
    }
  }

  @Override
  public boolean verify(char[] password, String hash) throws CryptoException {
    Arguments.notNull(password, "password is required.");
    Arguments.notNull(hash, "hash is required.");

    if (hash.length() > MAX_LENGTH_HASH) {
      return false;
    }

    final ValueMap header;
    final String actualHash;
    final String family;
    final CryptoFactory<PasswordHasher> factory;

    try {
      var parts = hash.split("\\.", -1);

      if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
        return false;
      }

      actualHash = parts[1];

      var headerJson = ENCODER.decodeToStringUtf8(parts[0]);
      header = getJsonProcessor().read(headerJson, ValueMap.class);
      if (header == null) {
        return false;
      }

      family = header.getStringReq(CryptoFactory.PARAM_FAMILY);
      factory = getFactoryManager().getFactory(family);

    } catch (JsonException | IllegalArgumentException | IllegalStateException ex) {
      return false;
    }

    PasswordHasher hasher = null;
    try {
      hasher = factory.create(header);
      return hasher.verify(password, actualHash);

    } catch (IllegalArgumentException | IllegalStateException ex) {
      return false;

    } finally {
      if (hasher != null) {
        CryptoUtils.destroy(hasher);
      }
    }
  }
}
