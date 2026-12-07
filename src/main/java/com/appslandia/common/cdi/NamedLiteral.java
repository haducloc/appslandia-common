// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.cdi;

import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.inject.Named;

/**
 *
 * @author Loc Ha
 *
 */
@SuppressWarnings("all")
public class NamedLiteral extends AnnotationLiteral<Named> implements Named {
  private static final long serialVersionUID = 1L;

  private final String value;

  public NamedLiteral(String value) {
    this.value = value;
  }

  @Override
  public String value() {
    return value;
  }
}
