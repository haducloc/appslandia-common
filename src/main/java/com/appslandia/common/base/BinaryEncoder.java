// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public class BinaryEncoder {

  private final ByteArrayOutputStream buf;
  private final DataOutputStream out;

  public BinaryEncoder() {
    this(32);
  }

  public BinaryEncoder(int capacity) {
    Arguments.isTrue(capacity >= 0, "capacity must be >= 0.");

    this.buf = new ByteArrayOutputStream(capacity);
    this.out = new DataOutputStream(buf);
  }

  private boolean writePresent(Object value) throws IOException {
    var present = value != null;

    out.writeBoolean(present);
    return present;
  }

  private void writeStringValue(String value) throws IOException {
    var data = value.getBytes(StandardCharsets.UTF_8);

    out.writeInt(data.length);
    out.write(data);
  }

  private void writeBytesValue(byte[] value) throws IOException {
    out.writeInt(value.length);
    out.write(value);
  }

  public BinaryEncoder reset() {
    buf.reset();
    return this;
  }

  // boolean

  public BinaryEncoder writeBoolean(boolean value) {
    try {
      out.writeBoolean(value);
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  public BinaryEncoder writeBoolean(Boolean value) {
    try {
      if (writePresent(value)) {
        out.writeBoolean(value);
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // int

  public BinaryEncoder writeInt(int value) {
    try {
      out.writeInt(value);
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  public BinaryEncoder writeInt(Integer value) {
    try {
      if (writePresent(value)) {
        out.writeInt(value);
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // long

  public BinaryEncoder writeLong(long value) {
    try {
      out.writeLong(value);
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  public BinaryEncoder writeLong(Long value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value);
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // double

  public BinaryEncoder writeDouble(double value) {
    try {
      out.writeDouble(value);
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  public BinaryEncoder writeDouble(Double value) {
    try {
      if (writePresent(value)) {
        out.writeDouble(value);
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // String

  public BinaryEncoder writeString(String value) {
    try {
      if (writePresent(value)) {
        writeStringValue(value);
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // byte[]

  public BinaryEncoder writeBytes(byte[] value) {
    try {
      if (writePresent(value)) {
        writeBytesValue(value);
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // UUID

  public BinaryEncoder writeUuid(UUID value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.getMostSignificantBits());
        out.writeLong(value.getLeastSignificantBits());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // Instant

  public BinaryEncoder writeInstant(Instant value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.getEpochSecond());
        out.writeInt(value.getNano());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // LocalDate

  public BinaryEncoder writeLocalDate(LocalDate value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.toEpochDay());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // LocalTime

  public BinaryEncoder writeLocalTime(LocalTime value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.toNanoOfDay());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // LocalDateTime

  public BinaryEncoder writeLocalDateTime(LocalDateTime value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.toLocalDate().toEpochDay());
        out.writeLong(value.toLocalTime().toNanoOfDay());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // ZoneOffset

  public BinaryEncoder writeZoneOffset(ZoneOffset value) {
    try {
      if (writePresent(value)) {
        out.writeInt(value.getTotalSeconds());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // OffsetDateTime

  public BinaryEncoder writeOffsetDateTime(OffsetDateTime value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.toLocalDate().toEpochDay());
        out.writeLong(value.toLocalTime().toNanoOfDay());
        out.writeInt(value.getOffset().getTotalSeconds());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // Duration

  public BinaryEncoder writeDuration(Duration value) {
    try {
      if (writePresent(value)) {
        out.writeLong(value.getSeconds());
        out.writeInt(value.getNano());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // BigInteger

  public BinaryEncoder writeBigInteger(BigInteger value) {
    try {
      if (writePresent(value)) {
        writeBytesValue(value.toByteArray());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // BigDecimal

  public BinaryEncoder writeBigDecimal(BigDecimal value) {
    try {
      if (writePresent(value)) {
        out.writeInt(value.scale());
        writeBytesValue(value.unscaledValue().toByteArray());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  // Enum

  public BinaryEncoder writeEnum(Enum<?> value) {
    try {
      if (writePresent(value)) {
        writeStringValue(value.name());
      }
      return this;

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  public int size() {
    return buf.size();
  }

  public byte[] toByteArray() {
    return buf.toByteArray();
  }
}
