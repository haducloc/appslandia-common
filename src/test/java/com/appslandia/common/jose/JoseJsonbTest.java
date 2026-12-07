// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jose;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.appslandia.common.json.JsonProcessor;

/**
 *
 * @author Loc Ha
 *
 */
public class JoseJsonbTest {

  @Test
  public void test() {
    try {
      JsonProcessor json = JoseJsonb.newJsonProcessor();

      var user = new JoseMap();
      user.set("username", "user1");
      user.set("dob", LocalDate.of(2022, 1, 1));

      var address = new JoseMap();
      user.set("address", address);
      address.set("city", "city1");
      address.set("when", LocalDate.of(2022, 1, 1));

      var jsonStr = json.toString(user);
      var readUser = json.read(jsonStr, JoseMap.class);

      Assertions.assertTrue(readUser.get("username") instanceof String);
      Assertions.assertTrue(readUser.get("address") instanceof JoseMap);

    } catch (Exception ex) {
      Assertions.fail(ex.getMessage());
    }
  }

  @Test
  public void test_ListJoseMap() {
    JsonProcessor json = JoseJsonb.newJsonProcessor();

    var user1 = new JoseMap();
    user1.set("username", "user1");
    user1.set("dob", LocalDate.of(2022, 1, 1));

    var address1 = new JoseMap();
    address1.set("city", "Lincoln");
    address1.set("when", LocalDate.of(2023, 1, 1));
    user1.set("address", address1);

    var user2 = new JoseMap();
    user2.set("username", "user2");
    user2.set("dob", LocalDate.of(2024, 1, 1));

    var address2 = new JoseMap();
    address2.set("city", "Omaha");
    address2.set("when", LocalDate.of(2025, 1, 1));
    user2.set("address", address2);

    var users = List.of(user1, user2);
    var jsonStr = json.toString(users);

    Type type = new ArrayList<JoseMap>() {
    }.getClass().getGenericSuperclass();

    List<JoseMap> readUsers = json.read(jsonStr, type);
    Assertions.assertEquals(2, readUsers.size());

    Assertions.assertInstanceOf(JoseMap.class, readUsers.get(0));
    Assertions.assertInstanceOf(JoseMap.class, readUsers.get(1));

    var readUser1 = readUsers.get(0);
    var readUser2 = readUsers.get(1);

    Assertions.assertEquals("user1", readUser1.get("username"));
    Assertions.assertEquals("2022-01-01", readUser1.get("dob"));
    Assertions.assertInstanceOf(JoseMap.class, readUser1.get("address"));

    Assertions.assertEquals("user2", readUser2.get("username"));
    Assertions.assertEquals("2024-01-01", readUser2.get("dob"));
    Assertions.assertInstanceOf(JoseMap.class, readUser2.get("address"));

    var readAddress1 = (JoseMap) readUser1.get("address");
    var readAddress2 = (JoseMap) readUser2.get("address");

    Assertions.assertEquals("Lincoln", readAddress1.get("city"));
    Assertions.assertEquals("2023-01-01", readAddress1.get("when"));

    Assertions.assertEquals("Omaha", readAddress2.get("city"));
    Assertions.assertEquals("2025-01-01", readAddress2.get("when"));
  }
}
