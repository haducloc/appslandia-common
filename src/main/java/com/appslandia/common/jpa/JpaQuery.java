// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jpa;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.appslandia.common.base.CaseInsensitiveMap;
import com.appslandia.common.base.InitializingException;
import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.base.Out;
import com.appslandia.common.jdbc.SqlQuery;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

/**
 *
 * @author Loc Ha
 *
 */
public class JpaQuery extends InitializingObject implements Serializable {
  private static final long serialVersionUID = 1L;

  private String pQuery;
  private Map<String, Integer> arrayLens;

  private transient Map<String, Integer> paramsMap;
  private transient String translatedQuery;

  /**
   * Constructs an instance of JpaQuery with the specified JPQL query string. This constructor supports JPQL with
   * parameterized queries, where parameters are prefixed with a colon (':'). For array parameters, use the syntax 'IN
   * :parameters' or 'LIKE_ANY :parameters'.
   *
   * @param pQuery The JPQL query string, with parameters prefixed by ':'.
   */
  public JpaQuery(String pQuery) {
    this.pQuery = pQuery;
  }

  @Override
  public JpaQuery initialize() throws InitializingException {
    super.initialize();
    return this;
  }

  @Override
  protected void init() throws Exception {
    Asserts.notNull(pQuery, "pQuery is required.");
    translateQuery();
  }

  public JpaQuery arrayLen(String parameterName, int maxLength) {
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
    Map<String, Integer> paramsMap = new CaseInsensitiveMap<>(new LinkedHashMap<>());

    var start = 0;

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
            var delimiter = SqlQuery.findDollarQuoteDelimiter(sb, paramIdx);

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

      var isParamContext = SqlQuery.isParamContext(sb, paramIdx, paramEnd, paramName);
      if (!isParamContext) {
        start = paramIdx + 1;
        continue;
      }

      // IN or LIKE_ANY?
      var fieldIdx = new Out<Integer>();
      var fieldName = new Out<String>();

      var isInContext = SqlQuery.isContext(sb, paramIdx, "IN", fieldIdx, fieldName);
      var isLikeAnyContext = SqlQuery.isContext(sb, paramIdx, "LIKE_ANY", fieldIdx, fieldName);

      var isArrayParam = isInContext || isLikeAnyContext;
      var arrayLen = (arrayLens != null) ? arrayLens.get(paramName.value) : null;

      if (arrayLen != null) {
        Asserts.isTrue(isArrayParam, "Array parameter '{}' is required.", paramName.value);
      } else {
        arrayLen = SqlQuery.DEFAULT_ARRAY_MAX_LENGTH;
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
        start = paramEnd.value + 1;
        continue;
      }

      // IN
      if (isInContext) {
        sb.replace(paramIdx, paramEnd.value + 1, "()");

        var insertedLen = 0;

        for (var subIdx = arrayLen - 1; subIdx >= 0; subIdx--) {
          var subParam = SqlQuery.toParamName(paramName.value, subIdx);
          String expr;

          if (subIdx == arrayLen - 1) {
            expr = String.format(":%s", subParam);
          } else {
            expr = String.format(":%s, ", subParam);
          }

          sb.insert(paramIdx + 1, expr);
          insertedLen += expr.length();
        }

        start = paramIdx + insertedLen + 2;
        continue;
      }

      // LIKE_ANY
      sb.delete(fieldIdx.value, paramEnd.value + 1);

      var insertedLen = 0;

      for (var subIdx = arrayLen - 1; subIdx >= 0; subIdx--) {
        var subParam = SqlQuery.toParamName(paramName.value, subIdx);
        String expr;

        if (subIdx == arrayLen - 1) {
          expr = String.format("%s LIKE :%s", fieldName.value, subParam);
        } else {
          expr = String.format("%s LIKE :%s OR ", fieldName.value, subParam);
        }

        sb.insert(fieldIdx.value, expr);
        insertedLen += expr.length();
      }

      start = fieldIdx.value + insertedLen;
    }

    translatedQuery = sb.toString();
    arrayLens = (arrayLens != null) ? Collections.unmodifiableMap(arrayLens) : null;
    this.paramsMap = Collections.unmodifiableMap(paramsMap);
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

  public boolean isArrayParam(String parameterName) {
    initialize();
    return paramsMap.get(parameterName) != null;
  }

  public int getArrayLen(String parameterName) {
    initialize();

    var len = paramsMap.get(parameterName);
    return Arguments.notNull(len, "Array parameter '{}' is not found.", parameterName);
  }
}
