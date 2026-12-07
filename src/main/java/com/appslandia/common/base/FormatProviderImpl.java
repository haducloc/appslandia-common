// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.NumberFormat;

/**
 *
 * @author Loc Ha
 *
 */
public class FormatProviderImpl implements FormatProvider {

  protected final Language language;

  protected ProviderMap<NumberFormatKey, NumberFormat> integerFormats;
  protected ProviderMap<NumberFormatKey, NumberFormat> numberFormats;
  protected ProviderMap<NumberFormatKey, NumberFormat> percentFormats;
  protected ProviderMap<NumberFormatKey, NumberFormat> currencyFormats;

  protected ProviderMap<NumberFormatKey, DecimalFormat> invariantDecimalFormats;

  /**
   * Constructs a FormatProviderImpl using the default language provided by
   * {@link com.appslandia.common.base.Language#getDefault()} as the underlying language.
   */
  public FormatProviderImpl() {
    this(Language.getDefault());
  }

  public FormatProviderImpl(Language language) {
    this.language = language;
  }

  @Override
  public Language getLanguage() {
    return language;
  }

  @Override
  public NumberFormat getIntegerFormat(boolean grouping) {
    return getIntegerFormats().get(new NumberFormatKey(0, null, grouping));
  }

  public ProviderMap<NumberFormatKey, NumberFormat> getIntegerFormats() {
    if (integerFormats != null) {
      return integerFormats;
    }
    return integerFormats = new ProviderMap<>((key) -> {
      var impl = NumberFormat.getIntegerInstance(language.getLocale());

      impl.setGroupingUsed(key.grouping);

      return impl;
    });
  }

  @Override
  public NumberFormat getNumberFormat(int fractionDigits, RoundingMode roundingMode, boolean grouping) {
    return getNumberFormats().get(new NumberFormatKey(fractionDigits, roundingMode, grouping));
  }

  protected ProviderMap<NumberFormatKey, NumberFormat> getNumberFormats() {
    if (numberFormats != null) {
      return numberFormats;
    }
    return numberFormats = new ProviderMap<>((key) -> {
      var impl = NumberFormat.getNumberInstance(language.getLocale());

      impl.setMaximumFractionDigits(key.fractionDigits);
      impl.setMinimumFractionDigits(key.fractionDigits);

      if (key.roundingMode != null) {
        impl.setRoundingMode(key.roundingMode);
      }
      impl.setGroupingUsed(key.grouping);

      return impl;
    });
  }

  @Override
  public NumberFormat getPercentFormat(int fractionDigits, RoundingMode roundingMode, boolean grouping) {
    return getPercentFormats().get(new NumberFormatKey(fractionDigits, roundingMode, grouping));
  }

  protected ProviderMap<NumberFormatKey, NumberFormat> getPercentFormats() {
    if (percentFormats != null) {
      return percentFormats;
    }
    return percentFormats = new ProviderMap<>((key) -> {
      var impl = NumberFormat.getPercentInstance(language.getLocale());

      impl.setMaximumFractionDigits(key.fractionDigits);
      impl.setMinimumFractionDigits(key.fractionDigits);

      if (key.roundingMode != null) {
        impl.setRoundingMode(key.roundingMode);
      }
      impl.setGroupingUsed(key.grouping);

      return impl;
    });
  }

  @Override
  public NumberFormat getCurrencyFormat(int fractionDigits, RoundingMode roundingMode, boolean grouping) {
    return getCurrencyFormats().get(new NumberFormatKey(fractionDigits, roundingMode, grouping));
  }

  protected ProviderMap<NumberFormatKey, NumberFormat> getCurrencyFormats() {
    if (currencyFormats != null) {
      return currencyFormats;
    }
    return currencyFormats = new ProviderMap<>((key) -> {
      var impl = NumberFormat.getCurrencyInstance(language.getLocale());

      impl.setMaximumFractionDigits(key.fractionDigits);
      impl.setMinimumFractionDigits(key.fractionDigits);

      if (key.roundingMode != null) {
        impl.setRoundingMode(key.roundingMode);
      }
      impl.setGroupingUsed(key.grouping);

      return impl;
    });
  }

  private record NumberFormatKey(int fractionDigits, RoundingMode roundingMode, boolean grouping) {
  }
}
