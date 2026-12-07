// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import com.appslandia.common.utils.Arguments;

/**
 * Status counts for a managed key family.
 * <p>
 * {@code totalRetainedKeys} counts keys still within their cryptographic retention window and therefore equals
 * {@code currentActiveKeys + legacyActiveKeys}. Keys at or beyond {@code retainUntil} are counted separately as expired
 * keys if they remain in runtime state until cleanup runs.
 *
 * @author Loc Ha
 */
public record KeyFamilyStatus(String family, KeyPurpose purpose, boolean enabled, SecretKeySpec keySpec,
    long lastIssuedSequence, int totalRetainedKeys, int currentActiveKeys, int legacyActiveKeys, int expiredKeys) {

  public KeyFamilyStatus {
    Arguments.notNull(family, "family is required.");
    Arguments.notNull(purpose, "purpose is required.");
    Arguments.notNull(keySpec, "keySpec is required.");
    Arguments.isTrue(lastIssuedSequence >= 0, "lastIssuedSequence must be >= 0.");

    Arguments.isTrue(totalRetainedKeys >= 0, "totalRetainedKeys must be >= 0.");
    Arguments.isTrue(currentActiveKeys >= 0, "currentActiveKeys must be >= 0.");
    Arguments.isTrue(legacyActiveKeys >= 0, "legacyActiveKeys must be >= 0.");
    Arguments.isTrue(expiredKeys >= 0, "expiredKeys must be >= 0.");

    Arguments.isTrue(currentActiveKeys + legacyActiveKeys == totalRetainedKeys,
        "Retained key counts must equal current + legacy.");
    Arguments.isTrue(enabled || currentActiveKeys == 0, "Disabled families must not have current active keys.");
  }
}
