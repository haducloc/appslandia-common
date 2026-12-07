// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.security.SecureRandom;

/**
 *
 * @author Loc Ha
 *
 */
public class SecureRandoms {

  private static class Holder {
    private static final SecureRandom INSTANCE = new SecureRandom();
  }

  public static SecureRandom getInstance() {
    return Holder.INSTANCE;
  }

  public static void nextBytes(byte[] bytes) {
    Holder.INSTANCE.nextBytes(bytes);
  }

  public static byte[] nextBytes(int length) {
    var bytes = new byte[length];
    nextBytes(bytes);

    return bytes;
  }

  public static int nextInt(int min, int max) {
    return RandomUtils.nextInt(min, max, Holder.INSTANCE);
  }
}
