// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import javax.crypto.SecretKey;

/**
 *
 * @author Loc Ha
 *
 */
@FunctionalInterface
public interface SecretKeyFunction<R> {

  /**
   * Applies an operation to a temporary usable secret key.
   * <p>
   * The key is valid only for the duration of this callback. The callback must not retain, cache, or destroy the
   * supplied key.
   * <p>
   * The callback is synchronous and must not start asynchronous use of this key. Once the temporary key has been
   * acquired, rotation, specification changes, purge, or close may proceed concurrently; those operations do not revoke
   * the independently owned key already admitted to this callback. Keep blocking I/O and unrelated locks outside this
   * callback. An operation admitted before a failure may finish; failure and later active/retention boundary changes do
   * not cancel cryptographic work already executing inside a callback.
   *
   * @param metadata the key metadata
   * @param key      the temporary usable secret key
   * @return the operation result
   */
  R apply(ManagedSecretKey metadata, SecretKey key) throws Exception;
}
