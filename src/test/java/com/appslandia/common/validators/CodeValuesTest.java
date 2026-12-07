// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.validators;

import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.base.CodeGroup;

/**
 *
 * @author Loc Ha
 *
 */
public class CodeValuesTest {

  @Test
  public void test() {
    var m = new TestModel();
    Set<?> errors = ValidatorUtils.getValidator().validate(m);
    Assertions.assertTrue(errors.isEmpty());

    m.gender = 1;
    errors = ValidatorUtils.getValidator().validate(m);
    Assertions.assertTrue(errors.isEmpty());

    m.gender = 2;
    errors = ValidatorUtils.getValidator().validate(m);
    Assertions.assertTrue(errors.isEmpty());
  }

  @Test
  public void test_invalid() {
    var m = new TestModel();

    m.gender = 3;
    Set<?> errors = ValidatorUtils.getValidator().validate(m);
    Assertions.assertTrue(!errors.isEmpty());
  }

  private static class TestModel {

    @CodeValues(source = GenderTypes.class, codeGroup = "gender_types")
    public Integer gender;
  }

  private static class GenderTypes {

    @CodeGroup("gender_types")
    public static final int MALE = 1;

    @CodeGroup("gender_types")
    public static final int FEMALE = 2;
  }
}
