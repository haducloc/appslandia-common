// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jdbc;

import java.io.Serializable;

import com.appslandia.common.utils.Arguments;

/**
 *
 *
 * @author Loc Ha
 *
 */
public class SqlLikeEscaper implements Serializable {
  private static final long serialVersionUID = 1L;

  final char escapeMarker;
  final char[] charsToEscape;

  public SqlLikeEscaper(char escapeMarker) {
    this.escapeMarker = escapeMarker;
    charsToEscape = new char[] { escapeMarker, '%', '_' };
  }

  public SqlLikeEscaper(char escapeMarker, char[] charsToEscape) {
    this.escapeMarker = escapeMarker;

    var containsEscapeMarker = false;
    for (char c : charsToEscape) {
      if (c == escapeMarker) {
        containsEscapeMarker = true;
        break;
      }
    }

    if (containsEscapeMarker) {
      this.charsToEscape = charsToEscape.clone();
    } else {
      this.charsToEscape = new char[charsToEscape.length + 1];
      this.charsToEscape[0] = escapeMarker;
      System.arraycopy(charsToEscape, 0, this.charsToEscape, 1, charsToEscape.length);
    }
  }

  public String toLikeEscape(String value) {
    if (value == null) {
      return null;
    }
    var sb = new StringBuilder(value.length() + value.length() / 5);
    sb.append(value);

    var i = -1;
    while (true) {
      i++;
      if (i == sb.length()) {
        break;
      }
      for (char c : charsToEscape) {
        if (c == sb.charAt(i)) {
          sb.insert(i, escapeMarker);
          i++;
          break;
        }
      }
    }
    return sb.length() > 0 ? sb.toString() : value;
  }

  public String toLikePattern(String value, LikeType likeType) {
    Arguments.notNull(likeType);

    if (value == null) {
      return null;
    }
    var escapedValue = toLikeEscape(value);

    if (likeType == LikeType.CONTAINS) {
      return "%" + escapedValue + "%";
    }

    if (likeType == LikeType.STARTS_WITH) {
      return escapedValue + "%";
    }
    return "%" + escapedValue;
  }
}
