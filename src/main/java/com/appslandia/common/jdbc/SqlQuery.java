// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jdbc;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.appslandia.common.base.CaseInsensitiveMap;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.Out;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public class SqlQuery extends InitializingObject implements Serializable {
  private static final long serialVersionUID = 1L;

  public static final int DEFAULT_ARRAY_MAX_LENGTH = 32;

  private String pQuery;
  private Map<String, Integer> arrayLens;
  private transient Map<String, Integer> paramsMap;

  private transient String translatedQuery;
  private transient Map<String, List<Integer>> indexesMap;

  /**
   * Constructs an instance of SqlQuery with a given SQL query string. This constructor supports native SQL with
   * parameterized queries, where parameters are prefixed with a colon (':'). For array parameters, use the syntax 'IN
   * :parameters' or 'LIKE_ANY :parameters'.
   *
   * @param pQuery The SQL query string with parameters prefixed by ':'.
   */
  public SqlQuery(String pQuery) {
    this.pQuery = pQuery;
  }

  @Override
  public SqlQuery initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  @Override
  protected void init() throws Exception {
    Asserts.notNull(pQuery, "pQuery is required.");
    translateQuery();
  }

  public SqlQuery arrayLen(String parameterName, int maxLength) {
    assertNotInitialized();
    Arguments.isTrue(maxLength > 0, "maxLength is required.");

    if (arrayLens == null) {
      arrayLens = new CaseInsensitiveMap<>(new LinkedHashMap<>());
    }

    arrayLens.put(parameterName, maxLength);
    return this;
  }

  private void translateQuery() {
    var sb = new StringBuilder(pQuery);
    Map<String, List<Integer>> indexesMap = new CaseInsensitiveMap<>(new LinkedHashMap<>());
    Map<String, Integer> paramsMap = new CaseInsensitiveMap<>(new LinkedHashMap<>());

    var start = 0;
    var index = 0;

    while (true) {
      var paramIdx = start;
      var inSingleQuote = false;
      var inDoubleQuote = false;

      while (paramIdx < sb.length()) {
        var ch = sb.charAt(paramIdx);

        if (ch == '\'' && !inDoubleQuote) {
          if (inSingleQuote && paramIdx + 1 < sb.length() && sb.charAt(paramIdx + 1) == '\'') {
            paramIdx += 2;
            continue;
          }

          inSingleQuote = !inSingleQuote;
          paramIdx++;
          continue;
        }

        if (ch == '"' && !inSingleQuote) {
          if (inDoubleQuote && paramIdx + 1 < sb.length() && sb.charAt(paramIdx + 1) == '"') {
            paramIdx += 2;
            continue;
          }

          inDoubleQuote = !inDoubleQuote;
          paramIdx++;
          continue;
        }

        if (!inSingleQuote && !inDoubleQuote) {
          // PostgreSQL dollar-quoted string: $$...$$ or $tag$...$tag$
          if (ch == '$') {
            var delimiter = findDollarQuoteDelimiter(sb, paramIdx);

            if (delimiter != null) {
              var endIdx = sb.indexOf(delimiter, paramIdx + delimiter.length());

              if (endIdx < 0) {
                paramIdx = sb.length();
              } else {
                paramIdx = endIdx + delimiter.length();
              }
              continue;
            }
          }

          // -- line comment
          if (ch == '-' && paramIdx + 1 < sb.length() && sb.charAt(paramIdx + 1) == '-') {
            paramIdx += 2;

            while (paramIdx < sb.length() && sb.charAt(paramIdx) != '\n' && sb.charAt(paramIdx) != '\r') {
              paramIdx++;
            }
            continue;
          }

          // /* block comment */
          if (ch == '/' && paramIdx + 1 < sb.length() && sb.charAt(paramIdx + 1) == '*') {
            paramIdx += 2;

            while (paramIdx + 1 < sb.length() && !(sb.charAt(paramIdx) == '*' && sb.charAt(paramIdx + 1) == '/')) {
              paramIdx++;
            }

            if (paramIdx + 1 < sb.length()) {
              paramIdx += 2;
            } else {
              paramIdx = sb.length();
            }
            continue;
          }

          if (ch == ':') {
            // PostgreSQL cast operator ::
            if (paramIdx + 1 < sb.length() && sb.charAt(paramIdx + 1) == ':') {
              paramIdx += 2;
              continue;
            }

            if (paramIdx > 0 && sb.charAt(paramIdx - 1) == ':') {
              paramIdx++;
              continue;
            }

            break;
          }
        }

        paramIdx++;
      }

      if (paramIdx >= sb.length()) {
        break;
      }

      // Parse parameter
      var paramEnd = new Out<Integer>();
      var paramName = new Out<String>();

      var isParamContext = isParamContext(sb, paramIdx, paramEnd, paramName);
      if (!isParamContext) {
        start = paramIdx + 1;
        continue;
      }

      // IN or LIKE_ANY?
      var fieldIdx = new Out<Integer>();
      var fieldName = new Out<String>();

      var isInContext = isContext(sb, paramIdx, "IN", fieldIdx, fieldName);
      var isLikeAnyContext = isContext(sb, paramIdx, "LIKE_ANY", fieldIdx, fieldName);

      var isArrayParam = isInContext || isLikeAnyContext;
      var arrayLen = (arrayLens != null) ? arrayLens.get(paramName.value) : null;

      if (arrayLen != null) {
        Asserts.isTrue(isArrayParam, "Array parameter '{}' is required.", paramName.value);
      } else {
        arrayLen = DEFAULT_ARRAY_MAX_LENGTH;
      }

      // Register parameter
      if (paramsMap.containsKey(paramName.value)) {
        var registeredArrayParam = paramsMap.get(paramName.value) != null;

        Asserts.isTrue(registeredArrayParam == isArrayParam,
            "Parameter '{}' cannot be used as both a scalar and an array parameter.", paramName.value);
      } else {
        paramsMap.put(paramName.value, isArrayParam ? arrayLen : null);
      }

      // Normal parameter
      if (!isArrayParam) {
        sb.replace(paramIdx, paramEnd.value + 1, "?");

        putIndex(indexesMap, paramName.value, ++index);
        start = paramIdx + 1;
        continue;
      }

      // IN
      if (isInContext) {
        sb.replace(paramIdx, paramEnd.value + 1, "()");

        for (var subIdx = 0; subIdx < arrayLen; subIdx++) {
          if (subIdx == 0) {
            sb.insert(paramIdx + 1, '?');
          } else {
            sb.insert(paramIdx + 1, "?, ");
          }

          putIndex(indexesMap, toParamName(paramName.value, subIdx), ++index);
        }

        start = paramIdx + 1;
        continue;
      }

      // LIKE_ANY
      sb.delete(fieldIdx.value, paramEnd.value + 1);

      for (var subIdx = 0; subIdx < arrayLen; subIdx++) {
        if (subIdx == 0) {
          sb.insert(fieldIdx.value, String.format("%s LIKE ?", fieldName.value));
        } else {
          sb.insert(fieldIdx.value, String.format("%s LIKE ? OR ", fieldName.value));
        }

        putIndex(indexesMap, toParamName(paramName.value, subIdx), ++index);
      }

      start = fieldIdx.value + 1;
    }

    translatedQuery = sb.toString();
    arrayLens = (arrayLens != null) ? Collections.unmodifiableMap(arrayLens) : null;
    this.paramsMap = Collections.unmodifiableMap(paramsMap);

    indexesMap.entrySet().forEach(e -> e.setValue(Collections.unmodifiableList(e.getValue())));
    this.indexesMap = Collections.unmodifiableMap(indexesMap);
  }

  public static String findDollarQuoteDelimiter(StringBuilder sb, int index) {
    if (sb.charAt(index) != '$') {
      return null;
    }

    if (index > 0) {
      var prev = sb.charAt(index - 1);

      if (Character.isLetterOrDigit(prev) || prev == '_' || prev == '$') {
        return null;
      }
    }

    var i = index + 1;

    // $$...$$
    if (i < sb.length() && sb.charAt(i) == '$') {
      return "$$";
    }

    // $tag$...$tag$
    if (i >= sb.length() || !(Character.isLetter(sb.charAt(i)) || sb.charAt(i) == '_')) {
      return null;
    }

    i++;

    while (i < sb.length()) {
      var ch = sb.charAt(i);

      if (ch == '$') {
        return sb.substring(index, i + 1);
      }

      if (!(Character.isLetterOrDigit(ch) || ch == '_')) {
        return null;
      }

      i++;
    }
    return null;
  }

  private void putIndex(Map<String, List<Integer>> indexesMap, String paramName, int index) {
    indexesMap.compute(paramName, (p, l) -> {
      if (l == null) {
        l = new ArrayList<>(5);
      }

      l.add(index);
      return l;
    });
  }

  public String getPQuery() {
    initialize();
    return pQuery;
  }

  public String getTranslatedQuery() {
    initialize();
    return translatedQuery;
  }

  public Map<String, Integer> getParamsMap() {
    initialize();
    return paramsMap;
  }

  public boolean isParam(String parameterName) {
    initialize();
    return paramsMap.containsKey(parameterName);
  }

  public Map<String, List<Integer>> getIndexesMap() {
    initialize();
    return indexesMap;
  }

  public List<Integer> getIndexes(String parameterName) {
    initialize();

    var indexes = indexesMap.get(parameterName);
    return Arguments.notNull(indexes, "Parameter '{}' is not found.", parameterName);
  }

  public boolean isArrayParam(String parameterName) {
    initialize();
    return paramsMap.get(parameterName) != null;
  }

  public int getArrayLen(String parameterName) {
    initialize();

    var len = paramsMap.get(parameterName);
    return Arguments.notNull(len, "Array parameter '{}' is not found.", parameterName);
  }

  public static boolean isContext(StringBuilder sb, int paramIdx, String context, Out<Integer> fieldIdx,
      Out<String> fieldName) {
    var i = paramIdx - 1;

    while (i >= 0 && Character.isWhitespace(sb.charAt(i))) {
      i--;
    }

    if (i < 0) {
      return false;
    }

    var j = i;
    while (j >= 0 && !Character.isWhitespace(sb.charAt(j))) {
      j--;
    }

    if (!sb.substring(j + 1, i + 1).equalsIgnoreCase(context) || (j < 0)) {
      return false;
    }

    var k = j;
    while (k >= 0 && Character.isWhitespace(sb.charAt(k))) {
      k--;
    }

    if (k < 0) {
      return false;
    }

    var h = k;
    while (h >= 0 && !Character.isWhitespace(sb.charAt(h)) && sb.charAt(h) != '(') {
      h--;
    }

    fieldName.value = sb.substring(h + 1, k + 1);
    if (fieldName.value.isEmpty()) {
      return false;
    }

    fieldIdx.value = h + 1;
    return true;
  }

  public static boolean isParamContext(StringBuilder sb, int paramIdx, Out<Integer> paramEnd, Out<String> paramName) {
    var k = paramIdx + 1;

    if ((k == sb.length()) || (!Character.isDigit(sb.charAt(k)) && !Character.isJavaIdentifierStart(sb.charAt(k)))) {
      return false;
    }

    k++;

    while (k < sb.length() && Character.isJavaIdentifierPart(sb.charAt(k))) {
      k++;
    }

    paramName.value = sb.substring(paramIdx + 1, k);
    paramEnd.value = k - 1;
    return true;
  }

  public static String toParamName(String parameterName, int subIdx) {
    return parameterName + "__" + subIdx;
  }
}
