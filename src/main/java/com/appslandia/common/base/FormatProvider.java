// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.math.RoundingMode;
import java.text.NumberFormat;

/**
 *
 * @author Loc Ha
 *
 */
public interface FormatProvider {

  Language getLanguage();

  NumberFormat getIntegerFormat(boolean grouping);

  NumberFormat getNumberFormat(int fractionDigits, RoundingMode roundingMode, boolean grouping);

  NumberFormat getPercentFormat(int fractionDigits, RoundingMode roundingMode, boolean grouping);

  NumberFormat getCurrencyFormat(int fractionDigits, RoundingMode roundingMode, boolean grouping);
}
