// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto.kms;

import java.time.Duration;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.ConfigUtils;
import com.appslandia.common.utils.STR;

/**
 *
 * @author Loc Ha
 *
 */
public record KeyFamilyConfig(String family, KeyPurpose purpose, int activeKeyCount, Duration keyActiveTtl,
    Duration keyRetainTtl, SecretKeySpec keySpec, boolean enabled) {

  public KeyFamilyConfig {
    Arguments.notNull(family, "family is required.");
    Arguments.notNull(purpose, "purpose is required.");

    Arguments.isTrue(activeKeyCount > 0, "activeKeyCount must be > 0.");

    Arguments.notNull(keyActiveTtl, "keyActiveTtl is required.");
    Arguments.isTrue(!keyActiveTtl.isZero() && !keyActiveTtl.isNegative(), "keyActiveTtl must be positive.");

    Arguments.notNull(keyRetainTtl, "keyRetainTtl is required.");
    Arguments.isTrue(!keyRetainTtl.isNegative(), "keyRetainTtl must be >= 0.");

    Arguments.notNull(keySpec, "keySpec is required.");
  }

  public KeyFamilyConfig withKeySpec(SecretKeySpec keySpec) {
    Arguments.notNull(keySpec, "keySpec is required.");
    return new KeyFamilyConfig(family, purpose, activeKeyCount, keyActiveTtl, keyRetainTtl, keySpec, enabled);
  }

  public KeyFamilyConfig withEnabled(boolean enabled) {
    return new KeyFamilyConfig(family, purpose, activeKeyCount, keyActiveTtl, keyRetainTtl, keySpec, enabled);
  }

  @Override
  public String toString() {
    return STR.fmt(
        "family={},purpose={},activeKeyCount={},keyActiveTtl={},keyRetainTtl={},keySize={},algorithm={},enabled={}",
        family, purpose, activeKeyCount, keyActiveTtl, keyRetainTtl, keySpec.keySize(), keySpec.algorithm(), enabled);
  }

  public static KeyFamilyConfig from(String config) {
    var spec = ConfigUtils.toConfig(config);

    var family = spec.getStringReq("family");
    var purpose = spec.getEnumReq("purpose", KeyPurpose.class);
    var activeKeyCount = spec.getInt("activeKeyCount");
    var keyActiveTtl = spec.getDurationReq("keyActiveTtl");
    var keyRetainTtl = spec.getDurationReq("keyRetainTtl");

    var keySize = spec.getInt("keySize");
    var keyAlg = spec.getStringReq("algorithm");
    var keySpec = new SecretKeySpec(keySize, keyAlg);
    var enabled = spec.getBool("enabled", false);

    return new KeyFamilyConfig(family, purpose, activeKeyCount, keyActiveTtl, keyRetainTtl, keySpec, enabled);
  }
}
