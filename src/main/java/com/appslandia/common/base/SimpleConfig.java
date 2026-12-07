// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.base;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Properties;

import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.StringUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class SimpleConfig implements Config {

  protected final Map<String, String> cfg;

  public SimpleConfig() {
    this(new HashMap<>());
  }

  public SimpleConfig(Map<String, String> newCfg) {
    cfg = newCfg;
  }

  @Override
  public Iterator<String> getKeys() {
    return new UnmodifiableIterator<>(cfg.keySet().iterator());
  }

  @Override
  public String getString(String key) {
    Arguments.notNull(key);

    return cfg.get(key);
  }

  public SimpleConfig putIfAbsent(String key, String value) {
    Arguments.notNull(key);

    value = StringUtils.trimToNull(value);
    cfg.putIfAbsent(key, value);
    return this;
  }

  // String

  public SimpleConfig set(String key, String value) {
    Arguments.notNull(key);

    value = StringUtils.trimToNull(value);
    cfg.put(key, value);
    return this;
  }

  // Boolean

  public SimpleConfig set(String key, boolean value) {
    Arguments.notNull(key);

    cfg.put(key, Boolean.toString(value));
    return this;
  }

  // Integer

  public SimpleConfig set(String key, int value) {
    Arguments.notNull(key);

    cfg.put(key, Integer.toString(value));
    return this;
  }

  // Long

  public SimpleConfig set(String key, long value) {
    Arguments.notNull(key);

    cfg.put(key, Long.toString(value));
    return this;
  }

  // Double

  public SimpleConfig set(String key, double value) {
    Arguments.notNull(key);

    cfg.put(key, Double.toString(value));
    return this;
  }

  // BigDecimal

  public SimpleConfig set(String key, BigDecimal value) {
    Arguments.notNull(key);

    cfg.put(key, (value != null) ? value.toPlainString() : null);
    return this;
  }

  // Duration

  public SimpleConfig set(String key, Duration value) {
    Arguments.notNull(key);

    cfg.put(key, (value != null) ? value.toString() : null);
    return this;
  }

  // Enum

  public SimpleConfig set(String key, Enum<?> value) {
    Arguments.notNull(key);

    cfg.put(key, (value != null) ? value.name() : null);
    return this;
  }

  public void load(Reader reader) throws IOException {
    var props = new Properties();
    props.load(reader);

    fromProperties(props);
  }

  public void load(InputStream inStream) throws IOException {
    var props = new Properties();
    props.load(inStream);

    fromProperties(props);
  }

  public void store(Writer writer, String comments) throws IOException {
    toProperties().store(writer, comments);
  }

  public void store(OutputStream outStream, String comments) throws IOException {
    toProperties().store(outStream, comments);
  }

  protected void fromProperties(Properties props) {
    for (Entry<Object, Object> prop : props.entrySet()) {

      var key = (String) prop.getKey();
      var value = StringUtils.trimToNull((String) prop.getValue());

      cfg.put(key, value);
    }
  }

  protected Properties toProperties() {
    var props = new Properties(cfg.size());
    for (Entry<String, String> entry : cfg.entrySet()) {

      props.put(entry.getKey(), (entry.getValue() != null) ? entry.getValue() : StringUtils.EMPTY_STRING);
    }
    return props;
  }

  @Override
  public String toString() {
    try {
      var out = new StringOutput(cfg.size() * 64);
      store(out, getClass().getName());

      return out.toString();

    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }
}
