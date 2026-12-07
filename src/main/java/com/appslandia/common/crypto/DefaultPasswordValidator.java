// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.util.regex.Pattern;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.CharUtils;
import com.appslandia.common.utils.SecureRandoms;

/**
 *
 * @author Loc Ha
 *
 */
public class DefaultPasswordValidator implements PasswordValidator {

  private static final String SYMBOLS = "$@&#!?*%:+-";

  // @formatter:off
  private static final char[][] PASSWORD_GROUPS = new char[][] { 
    CharUtils.toCharRanges("0-9"),
    CharUtils.toCharRanges("a-z"), 
    CharUtils.toCharRanges("A-Z"), 
    SYMBOLS.toCharArray() 
  };
  // @formatter:on

  private final int minLength;
  private final int maxLength;
  private final Pattern passwordPattern;

  public DefaultPasswordValidator(int minLength, int maxLength) {
    Arguments.isTrue(minLength >= 8, "minLength must be >= 8");
    Arguments.isTrue(maxLength <= 128, "maxLength must be <= 128");
    Arguments.isTrue(minLength <= maxLength, "minLength <= maxLength");

    this.minLength = minLength;
    this.maxLength = maxLength;
    this.passwordPattern = createPasswordPattern(minLength, maxLength);
  }

  @Override
  public boolean validate(String password) {
    Arguments.notNull(password);
    return this.passwordPattern.matcher(password).matches();
  }

  @Override
  public char[] generatePassword() {
    var length = SecureRandoms.nextInt(minLength, maxLength);
    return CharUtils.randomChars(length, PASSWORD_GROUPS, SecureRandoms.getInstance());
  }

  // must contain one digit from 0-9
  // must contain one lowercase character
  // must contain one uppercase character
  // must contain one special symbol from SYMBOLS
  private static Pattern createPasswordPattern(int minLength, int maxLength) {
    return Pattern.compile("^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[" + Pattern.quote(SYMBOLS) + "]).{" + minLength + ","
        + maxLength + "}$");
  }
}
