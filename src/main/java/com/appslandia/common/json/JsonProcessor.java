// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.io.FilterWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.StringReader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;

import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.LimitedReader;
import com.appslandia.common.base.MemoryStream;
import com.appslandia.common.base.StringOutput;
import com.appslandia.common.base.ValueMap;
import com.appslandia.common.utils.IOUtils;

/**
 *
 * @author Loc Ha
 *
 */
public abstract class JsonProcessor extends InitializingObject {

  public void write(Writer out, Object obj) throws JsonException {
    initialize();
    writeJson(new NonClosingWriter(out), obj);
  }

  public <T> T read(Reader reader, Class<T> resultClass) throws JsonException {
    initialize();
    return readJson(IOUtils.nonClosing(reader), resultClass);
  }

  public <T> T read(Reader reader, Class<T> resultClass, long limit) throws JsonException {
    return read((limit <= 0) ? reader : new LimitedReader(reader, limit), resultClass);
  }

  public <T> T read(Reader reader, Type type) throws JsonException {
    initialize();
    return readJson(IOUtils.nonClosing(reader), type);
  }

  public <T> T read(Reader reader, Type type, long limit) throws JsonException {
    return read((limit <= 0) ? reader : new LimitedReader(reader, limit), type);
  }

  protected abstract void writeJson(Writer out, Object obj) throws JsonException;

  protected abstract <T> T readJson(Reader reader, Class<T> resultClass) throws JsonException;

  protected abstract <T> T readJson(Reader reader, Type type) throws JsonException;

  public ValueMap readAsMap(Reader reader) throws JsonException {
    return read(reader, ValueMap.class);
  }

  public ValueMap readAsMap(Reader reader, long limit) throws JsonException {
    return read(reader, ValueMap.class, limit);
  }

  public <T> T read(String jsonString, Class<T> resultClass) throws JsonException {
    return read(new StringReader(jsonString), resultClass);
  }

  public <T> T read(String jsonString, Class<T> resultClass, long limit) throws JsonException {
    return read(new StringReader(jsonString), resultClass, limit);
  }

  public <T> T read(String jsonString, Type type) throws JsonException {
    return read(new StringReader(jsonString), type);
  }

  public <T> T read(String jsonString, Type type, long limit) throws JsonException {
    return read(new StringReader(jsonString), type, limit);
  }

  public String toString(Object obj) throws JsonException {
    return toString(obj, new StringOutput(1024));
  }

  public String toString(Object obj, StringOutput newBuffer) throws JsonException {
    write(newBuffer, obj);
    return newBuffer.toString();
  }

  public byte[] toByteArray(Object obj) throws JsonException {
    return toByteArray(obj, new MemoryStream(1024));
  }

  public byte[] toByteArray(Object obj, MemoryStream buffer) throws JsonException {
    try (var out = new OutputStreamWriter(buffer, StandardCharsets.UTF_8)) {
      write(out, obj);
    } catch (IOException ex) {
      throw new JsonException(ex);
    }
    return buffer.toByteArray();
  }

  private static final class NonClosingWriter extends FilterWriter {

    private NonClosingWriter(Writer out) {
      super(out);
    }

    @Override
    public void close() throws IOException {
      flush();
    }
  }
}
