// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.json;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.base.ValueMap;

/**
 *
 * @author Loc Ha
 *
 */
public class JsonbProcessorTest {

  @Test
  public void test() {
    try {
      JsonProcessor json = new JsonbProcessor().setConfig(JsonbProcessor.newConfig(false, false));

      var user = new ValueMap();
      user.set("username", "user1");
      user.set("dob", LocalDate.of(2022, 1, 1));

      var address = new ValueMap();
      user.set("address", address);
      address.set("city", "city1");
      address.set("when", LocalDate.of(2022, 1, 1));

      var jsonStr = json.toString(user);
      var readUser = json.read(jsonStr, ValueMap.class);

      Assertions.assertTrue(readUser.get("username") instanceof String);
      Assertions.assertTrue(readUser.get("address") instanceof ValueMap);

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  @Test
  public void test_ListValueMap() {
    JsonProcessor json = new JsonbProcessor().setConfig(JsonbProcessor.newConfig(false, false));

    var user1 = new ValueMap();
    user1.set("username", "user1");
    user1.set("dob", LocalDate.of(2022, 1, 1));

    var address1 = new ValueMap();
    address1.set("city", "Lincoln");
    address1.set("when", LocalDate.of(2023, 1, 1));
    user1.set("address", address1);

    var user2 = new ValueMap();
    user2.set("username", "user2");
    user2.set("dob", LocalDate.of(2024, 1, 1));

    var address2 = new ValueMap();
    address2.set("city", "Omaha");
    address2.set("when", LocalDate.of(2025, 1, 1));
    user2.set("address", address2);

    var users = List.of(user1, user2);
    var jsonStr = json.toString(users);

    Type type = new ArrayList<ValueMap>() {
    }.getClass().getGenericSuperclass();

    List<ValueMap> readUsers = json.read(jsonStr, type);
    Assertions.assertEquals(2, readUsers.size());

    Assertions.assertInstanceOf(ValueMap.class, readUsers.get(0));
    Assertions.assertInstanceOf(ValueMap.class, readUsers.get(1));

    var readUser1 = readUsers.get(0);
    var readUser2 = readUsers.get(1);

    Assertions.assertEquals("user1", readUser1.get("username"));
    Assertions.assertEquals("2022-01-01", readUser1.get("dob"));
    Assertions.assertInstanceOf(ValueMap.class, readUser1.get("address"));

    Assertions.assertEquals("user2", readUser2.get("username"));
    Assertions.assertEquals("2024-01-01", readUser2.get("dob"));
    Assertions.assertInstanceOf(ValueMap.class, readUser2.get("address"));

    var readAddress1 = (ValueMap) readUser1.get("address");
    var readAddress2 = (ValueMap) readUser2.get("address");

    Assertions.assertEquals("Lincoln", readAddress1.get("city"));
    Assertions.assertEquals("2023-01-01", readAddress1.get("when"));

    Assertions.assertEquals("Omaha", readAddress2.get("city"));
    Assertions.assertEquals("2025-01-01", readAddress2.get("when"));
  }
}
