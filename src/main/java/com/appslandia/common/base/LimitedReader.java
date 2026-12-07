// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.io.IOException;
import java.io.Reader;
import java.util.Objects;

import com.appslandia.common.utils.Arguments;

/**
 *
 * @author Loc Ha
 *
 */
public class LimitedReader extends Reader {

  private final Reader reader;
  private final long limit;

  private long count;
  private boolean exceeded;

  public LimitedReader(Reader reader, long limit) {
    this.reader = Arguments.notNull(reader);
    this.limit = limit;
  }

  @Override
  public int read() throws IOException {
    checkExceeded();

    if (limit > 0 && count == limit) {
      return checkEndOfInput();
    }

    int value = reader.read();

    if (value != -1) {
      count++;
    }
    return value;
  }

  @Override
  public int read(char[] buffer, int offset, int length) throws IOException {
    Objects.checkFromIndexSize(offset, length, buffer.length);

    if (length == 0) {
      return 0;
    }

    checkExceeded();

    if (limit > 0 && count == limit) {
      return checkEndOfInput();
    }

    int allowed = (limit <= 0) ? length : (int) Math.min(length, limit - count);
    int result = reader.read(buffer, offset, allowed);

    if (result > 0) {
      count += result;
    }
    return result;
  }

  private int checkEndOfInput() throws IOException {
    if (reader.read() == -1) {
      return -1;
    }

    exceeded = true;
    throw new IOException("Input size limit exceeded: " + limit);
  }

  private void checkExceeded() throws IOException {
    if (exceeded) {
      throw new IOException("Input size limit exceeded: " + limit);
    }
  }

  @Override
  public boolean ready() throws IOException {
    return reader.ready();
  }

  @Override
  public boolean markSupported() {
    return false;
  }

  @Override
  public void close() throws IOException {
    reader.close();
  }
}
