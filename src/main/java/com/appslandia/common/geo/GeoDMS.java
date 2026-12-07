// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.geo;

import java.io.Serializable;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.DecimalUtils;
import com.appslandia.common.utils.STR;

/**
 *
 * @author Loc Ha
 *
 */
public class GeoDMS implements Serializable {
  private static final long serialVersionUID = 1L;

  final int degrees;
  final int minutes;
  final double seconds;

  final double decimalDegrees;
  final Direction direction;
  final int secondFractionDigits = 3;

  GeoDMS(double decimalDegrees, Direction direction) {
    var degrees = (int) decimalDegrees;
    var minutes = (int) ((decimalDegrees - degrees) * 60);
    var seconds = (decimalDegrees - degrees - minutes / 60.0) * 3600;

    seconds = DecimalUtils.round(seconds, secondFractionDigits, RoundingMode.HALF_EVEN);

    if (seconds >= 60.0) {
      seconds = 0.0;
      minutes++;
    }

    if (minutes >= 60) {
      minutes = 0;
      degrees++;
    }

    this.degrees = degrees;
    this.minutes = minutes;
    this.seconds = seconds;

    this.direction = direction;
    this.decimalDegrees = decimalDegrees;
  }

  GeoDMS(int degrees, int minutes, double seconds, Direction direction) {
    this.degrees = degrees;
    this.minutes = minutes;
    this.seconds = seconds;

    this.direction = direction;
    decimalDegrees = GeoUtils.toDecimalDegrees(degrees, minutes, seconds);
  }

  public int getDegrees() {
    return degrees;
  }

  public int getMinutes() {
    return minutes;
  }

  public double getSeconds() {
    return seconds;
  }

  public Direction getDirection() {
    return direction;
  }

  public boolean isLatitude() {
    return direction.isY();
  }

  public boolean isLongitude() {
    return direction.isX();
  }

  public double toDecimalDegrees() {
    if ((direction == Direction.NORTH) || (direction == Direction.EAST)) {
      return decimalDegrees;
    }
    return -decimalDegrees;
  }

  @Override
  public int hashCode() {
    return Objects.hash(decimalDegrees, direction);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }

    var that = (GeoDMS) o;
    return decimalDegrees == that.decimalDegrees && direction == that.direction;
  }

  @Override
  public String toString() {
    var format = STR.fmt("%d°%02d'%.{}f\"%s", secondFractionDigits);
    return String.format(Locale.ROOT, format, degrees, minutes, seconds, direction.symbol());
  }

  public static GeoDMS toLatDMS(double latitude) {
    Arguments.isTrue(latitude >= -90.0 && latitude <= 90.0, "latitude is invalid.");
    return new GeoDMS(Math.abs(latitude), Double.compare(latitude, 0.0) >= 0 ? Direction.NORTH : Direction.SOUTH);
  }

  public static GeoDMS toLongDMS(double longitude) {
    Arguments.isTrue(longitude >= -180.0 && longitude <= 180.0, "longitude is invalid.");
    return new GeoDMS(Math.abs(longitude), Double.compare(longitude, 0.0) >= 0 ? Direction.EAST : Direction.WEST);
  }

  static final Pattern DMS_PATTERN = Pattern.compile("\\d+°\\s*\\d{1,2}'\\s*\\d+(\\.\\d+)?\"\\s*(N|E|S|W)",
      Pattern.CASE_INSENSITIVE);
  static final Pattern DMS_SYMBOLS = Pattern.compile("(°|'|\")");

  public static GeoDMS toGeoDMS(String dms) {
    Arguments.notNull(dms);
    Arguments.isTrue(DMS_PATTERN.matcher(dms).matches(), "dms {} is invalid.", dms);
    var items = DMS_SYMBOLS.split(dms);

    var degrees = Integer.parseInt(items[0].strip());
    var minutes = Integer.parseInt(items[1].strip());
    var seconds = Double.parseDouble(items[2].strip());
    var direction = Direction.parseValue(items[3].strip());

    var invalidDms1 = (direction.isY() & (degrees > 90 || minutes >= 60 || seconds >= 60.0))
        || (direction.isX() & (degrees > 180 || minutes >= 60 || seconds >= 60.0));

    var invalidDms2 = (direction.isY() & (degrees == 90 && (minutes != 0 || seconds != 0.0)))
        || (direction.isX() & (degrees == 180 && (minutes != 0 || seconds != 0.0)));

    Arguments.isTrue(!invalidDms1 && !invalidDms2, "dms {} is invalid.", dms);
    return new GeoDMS(degrees, minutes, seconds, direction);
  }
}
