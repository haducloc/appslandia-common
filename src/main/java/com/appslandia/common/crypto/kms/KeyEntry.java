// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import javax.crypto.SecretKey;

import com.appslandia.common.crypto.CryptoUtils;
import com.appslandia.common.crypto.ProtectedData;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
final class KeyEntry {

  private final ManagedSecretKey metadata;
  private final SecretKey plainKey;
  private final ProtectedData wrappedKey;

  private KeyEntry(ManagedSecretKey metadata, SecretKey plainKey, ProtectedData wrappedKey) {
    Arguments.notNull(metadata, "metadata is required.");
    Arguments.isTrue((plainKey == null) != (wrappedKey == null), "Exactly one key representation is required.");

    this.metadata = metadata;
    this.plainKey = plainKey;
    this.wrappedKey = wrappedKey;
  }

  static KeyEntry plain(ManagedSecretKey metadata, SecretKey key) {
    Arguments.notNull(key, "key is required.");
    return new KeyEntry(metadata, key, null);
  }

  static KeyEntry wrapped(ManagedSecretKey metadata, ProtectedData key) {
    Arguments.notNull(key, "key is required.");
    return new KeyEntry(metadata, null, key);
  }

  ManagedSecretKey metadata() {
    return metadata;
  }

  SecretKey plainKey() {
    Asserts.notNull(plainKey, "Entry is memory-wrapped.");
    return plainKey;
  }

  ProtectedData wrappedKey() {
    Asserts.notNull(wrappedKey, "Entry is not memory-wrapped.");
    return wrappedKey;
  }

  void destroy() {
    CryptoUtils.destroy(plainKey);
  }
}
