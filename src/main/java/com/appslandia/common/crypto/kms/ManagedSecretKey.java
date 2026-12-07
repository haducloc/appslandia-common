// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Instant;

import com.appslandia.common.base.BinaryEncoder;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.StringUtils;

/**
 * Represents metadata for a managed secret key.
 *
 * @param family      the key family
 * @param purpose     the key purpose
 * @param sequence    the key sequence number
 * @param keyId       the key identifier
 * @param algorithm   the key algorithm
 * @param keySize     the key size, in bytes
 * @param createdAt   the time the key was created
 * @param activeUntil the exclusive end of eligibility for new cryptographic operations
 * @param retainUntil the exclusive end of all cryptographic usability; at/after this instant the key is expired
 *
 * @author Loc Ha
 */
public record ManagedSecretKey(String family, KeyPurpose purpose, long sequence, String keyId, String algorithm,
    int keySize, Instant createdAt, Instant activeUntil, Instant retainUntil) {

  public ManagedSecretKey {
    Arguments.notNull(family, "family is required.");
    Arguments.notNull(purpose, "purpose is required.");
    Arguments.isTrue(sequence > 0, "sequence must be > 0.");
    Arguments.notNull(keyId, "keyId is required.");
    Arguments.notNull(algorithm, "algorithm is required.");
    Arguments.isTrue(keySize > 0, "keySize must be > 0.");
    Arguments.notNull(createdAt, "createdAt is required.");
    Arguments.notNull(activeUntil, "activeUntil is required.");
    Arguments.notNull(retainUntil, "retainUntil is required.");
    Arguments.isTrue(activeUntil.isAfter(createdAt), "activeUntil must be after createdAt.");
    Arguments.isTrue(!retainUntil.isBefore(activeUntil), "retainUntil must be >= activeUntil.");
  }

  public boolean isActive(Instant now) {
    Arguments.notNull(now, "now is required.");
    return now.isBefore(activeUntil);
  }

  public boolean isRetained(Instant now) {
    Arguments.notNull(now, "now is required.");
    return now.isBefore(retainUntil);
  }

  /**
   * Returns whether this key is cryptographically expired. Expiration and physical-removal eligibility occur at
   * {@code retainUntil}.
   *
   * @param now the current instant
   * @return {@code true} when {@code now >= retainUntil}
   */
  public boolean isExpired(Instant now) {
    Arguments.notNull(now, "now is required.");
    return !now.isBefore(retainUntil);
  }

  public boolean matches(SecretKeySpec keySpec) {
    Arguments.notNull(keySpec, "keySpec is required.");
    return keySize == keySpec.keySize() && algorithm.equalsIgnoreCase(keySpec.algorithm());
  }

  public byte[] toAad(String aadDomain) {
    Arguments.notNull(aadDomain, "aadDomain is required.");
    var capacity = StringUtils.computeLength(aadDomain, family, purpose.name(), keyId, algorithm) + 160;

    return new BinaryEncoder(capacity).writeString(aadDomain).writeString(family).writeEnum(purpose).writeLong(sequence)
        .writeString(keyId).writeString(algorithm).writeInt(keySize).writeInstant(createdAt).writeInstant(activeUntil)
        .writeInstant(retainUntil).toByteArray();
  }
}
