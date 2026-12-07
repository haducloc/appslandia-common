// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.UUID;

/**
 *
 * @author Loc Ha
 *
 */
public class KeyAttributeUtils {

  private static final String UUID_BASED_OID = "2.25.339774222389831235997985925828478747145";

  public static String newAttributeOid(int suffix) {
    return UUID_BASED_OID + "." + suffix;
  }

  public static String generateOid() {
    var uuid = UUID.randomUUID();
    var bytes = ByteBuffer.allocate(16).putLong(uuid.getMostSignificantBits()).putLong(uuid.getLeastSignificantBits())
        .array();

    return "2.25." + new BigInteger(1, bytes);
  }
}
