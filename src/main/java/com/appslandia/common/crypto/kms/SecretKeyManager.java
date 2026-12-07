// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.util.List;

import com.appslandia.common.base.DestroyingSupport;

/**
 * Application-scoped secret-key manager for managing and using configured key families.
 * <p>
 * This implementation is intended to be shared by all application callers within one JVM.
 * <p>
 *
 * @author Loc Ha
 */
public interface SecretKeyManager extends DestroyingSupport {

  /**
   * Acquires metadata for a current key within its active window and suitable for a new cryptographic operation.
   *
   * @param family the key family
   * @return the key metadata
   */
  ManagedSecretKey acquire(String family) throws SecretKeyManagementException;

  /**
   * Gets a retained key by ID. The key may be CURRENT or LEGACY and is intended for historical operations.
   *
   * @param family the key family
   * @param keyId  the key ID
   * @return the key metadata
   */
  ManagedSecretKey require(String family, String keyId) throws SecretKeyManagementException;

  /**
   * Gets a retained key by sequence. The key may be CURRENT or LEGACY and is intended for historical operations.
   *
   * @param family   the key family
   * @param sequence the key sequence
   * @return the key metadata
   */
  ManagedSecretKey requireBySequence(String family, long sequence) throws SecretKeyManagementException;

  /**
   * Uses a current key within its active window and suitable for a new cryptographic operation.
   *
   * @param family   the key family
   * @param function the key function
   * @return the function result
   */
  <R> R withKey(String family, SecretKeyFunction<R> function) throws SecretKeyManagementException;

  /**
   * Uses a retained key by ID. The key may be LEGACY and is intended for operations on previously protected data.
   *
   * @param family   the key family
   * @param keyId    the key ID
   * @param function the key function
   * @return the function result
   */
  <R> R withKey(String family, String keyId, SecretKeyFunction<R> function) throws SecretKeyManagementException;

  /**
   * Uses a retained key by sequence. The key may be LEGACY and is intended for operations on previously protected data.
   *
   * @param family   the key family
   * @param sequence the key sequence
   * @param function the key function
   * @return the function result
   */
  <R> R withKeyBySequence(String family, long sequence, SecretKeyFunction<R> function)
      throws SecretKeyManagementException;

  /**
   * Rotates a family by making all existing keys legacy for new operations and creating a fresh current active pool.
   * Legacy keys remain available for exact historical lookup while now < retainUntil.
   *
   * @param family the key family
   * @return metadata for the newest generated key
   */
  ManagedSecretKey rotate(String family) throws SecretKeyManagementException;

  /**
   * Changes the key specification used for future keys. Existing keys remain unchanged and become legacy for new
   * operations when a new specification is applied.
   * <p>
   * Startup family configuration remains authoritative. Update that external configuration as well when this
   * specification is intended to remain in effect after restart.
   *
   * @param family  the key family
   * @param keySpec the new key spec
   */
  void changeKeySpec(String family, SecretKeySpec keySpec) throws SecretKeyManagementException;

  /**
   * Removes keys whose retention boundary has been reached from durable storage and runtime state. A key is eligible
   * for physical removal when {@code now >= retainUntil}. Repository snapshot loading applies the same boundary
   * automatically.
   *
   * @param family the key family
   * @return the number of keys removed
   */
  int purgeExpiredKeys(String family) throws SecretKeyManagementException;

  /**
   * Gets the current configuration of a key family.
   *
   * @param family the key family
   * @return the family configuration, or {@code null} if the family is not configured
   */
  KeyFamilyConfig getConfig(String family) throws SecretKeyManagementException;

  /**
   * Gets the status of a key family. {@code totalRetainedKeys} counts keys still within their cryptographic retention
   * window. Expired keys are counted separately if they remain in runtime state until cleanup runs. The active pool is
   * replenished on initialization/acquisition, not by this status operation.
   *
   * @param family the key family
   * @return the family status, or {@code null} if the family is not configured
   */
  KeyFamilyStatus getStatus(String family) throws SecretKeyManagementException;

  /**
   * Gets the configured key families.
   *
   * @return the key families in name order
   */
  List<String> getFamilies() throws SecretKeyManagementException;

  /**
   * Gets metadata and management status for all retained keys in a family. No secret-key material is exposed.
   *
   * @param family the key family
   * @return the retained keys in sequence order
   */
  List<ManagedSecretKeyStatus> getKeys(String family) throws SecretKeyManagementException;
}
