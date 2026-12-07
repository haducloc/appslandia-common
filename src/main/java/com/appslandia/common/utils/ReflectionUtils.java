// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.utils;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

import com.appslandia.common.base.Out;

/**
 *
 * @author Loc Ha
 *
 */
public class ReflectionUtils {

  public static final Annotation[] EMPTY_ANNOTATIONS = {};

  public interface FieldHandler {

    boolean matches(Field field);

    boolean handle(Field field) throws ReflectionException;
  }

  public interface MethodHandler {

    boolean matches(Method m);

    boolean handle(Method m) throws ReflectionException;
  }

  public static Field findField(Class<?> clazz, final String property) throws ReflectionException {
    return findField(clazz, property, false);
  }

  public static Field findField(Class<?> clazz, final String property, boolean isStatic) throws ReflectionException {
    return findField(clazz, property, modifier -> Modifier.isStatic(modifier) == isStatic, isStatic);
  }

  public static Field findField(Class<?> clazz, final String property, Predicate<Integer> modifierMatcher)
      throws ReflectionException {

    return findField(clazz, property, modifierMatcher, true);
  }

  private static Field findField(Class<?> clazz, final String property, Predicate<Integer> modifierMatcher,
      boolean includeInterfaces) throws ReflectionException {

    return traverse(clazz, new FieldHandler() {

      @Override
      public boolean matches(Field f) {
        if (!f.getName().equals(property)) {
          if (f.getType() != boolean.class
              || !f.getName().equals("is" + StringUtils.firstUpperCase(property, Locale.ROOT))) {
            return false;
          }
        }

        if (!modifierMatcher.test(f.getModifiers())) {
          return false;
        }

        return true;
      }

      @Override
      public boolean handle(Field field) throws ReflectionException {
        return false;
      }
    }, includeInterfaces);
  }

  public static List<Field> findFields(Class<?> clazz, final String property) throws ReflectionException {
    return findFields(clazz, property, false);
  }

  public static List<Field> findFields(Class<?> clazz, final String property, boolean isStatic)
      throws ReflectionException {

    return findFields(clazz, property, modifier -> Modifier.isStatic(modifier) == isStatic, isStatic);
  }

  public static List<Field> findFields(Class<?> clazz, final String property, Predicate<Integer> modifierMatcher)
      throws ReflectionException {

    return findFields(clazz, property, modifierMatcher, true);
  }

  private static List<Field> findFields(Class<?> clazz, final String property, Predicate<Integer> modifierMatcher,
      boolean includeInterfaces) throws ReflectionException {

    final List<Field> fields = new ArrayList<>();

    traverse(clazz, new FieldHandler() {

      @Override
      public boolean matches(Field f) {
        if (!f.getName().equals(property)) {
          if (f.getType() != boolean.class
              || !f.getName().equals("is" + StringUtils.firstUpperCase(property, Locale.ROOT))) {
            return false;
          }
        }

        if (!modifierMatcher.test(f.getModifiers())) {
          return false;
        }

        return true;
      }

      @Override
      public boolean handle(Field field) throws ReflectionException {
        fields.add(field);
        return true;
      }
    }, includeInterfaces);

    return fields;
  }

  public static Method findMethod(Class<?> clazz, final String methodName, final Class<?>... parameterTypes)
      throws ReflectionException {

    return findMethod(clazz, methodName, false, parameterTypes);
  }

  public static Method findMethod(Class<?> clazz, final String methodName, boolean isStatic,
      final Class<?>... parameterTypes) throws ReflectionException {

    return findMethod(clazz, methodName, modifier -> Modifier.isStatic(modifier) == isStatic, parameterTypes);
  }

  public static Method findMethod(Class<?> clazz, final String methodName, Predicate<Integer> modifierMatcher,
      final Class<?>... parameterTypes) throws ReflectionException {

    return traverse(clazz, new MethodHandler() {

      @Override
      public boolean matches(Method m) {
        if (!m.getName().equals(methodName) || !Arrays.equals(m.getParameterTypes(), parameterTypes)
            || !modifierMatcher.test(m.getModifiers())) {
          return false;
        }

        return true;
      }

      @Override
      public boolean handle(Method m) throws ReflectionException {
        return false;
      }
    });
  }

  public static List<Method> findMethods(Class<?> clazz, final String methodName, final Class<?>... parameterTypes)
      throws ReflectionException {

    return findMethods(clazz, methodName, false, parameterTypes);
  }

  public static List<Method> findMethods(Class<?> clazz, final String methodName, boolean isStatic,
      final Class<?>... parameterTypes) throws ReflectionException {

    return findMethods(clazz, methodName, modifier -> Modifier.isStatic(modifier) == isStatic, parameterTypes);
  }

  public static List<Method> findMethods(Class<?> clazz, final String methodName, Predicate<Integer> modifierMatcher,
      final Class<?>... parameterTypes) throws ReflectionException {

    final List<Method> methods = new ArrayList<>();

    traverse(clazz, new MethodHandler() {

      @Override
      public boolean matches(Method m) {
        if (!m.getName().equals(methodName) || !Arrays.equals(m.getParameterTypes(), parameterTypes)
            || !modifierMatcher.test(m.getModifiers())) {
          return false;
        }

        return true;
      }

      @Override
      public boolean handle(Method m) throws ReflectionException {
        methods.add(m);
        return true;
      }
    });

    return methods;
  }

  public static Field traverse(Class<?> clazz, FieldHandler handler) throws ReflectionException {
    return traverse(clazz, handler, true);
  }

  public static Field traverse(Class<?> clazz, FieldHandler handler, boolean includeInterfaces)
      throws ReflectionException {

    var matched = new Out<Field>();

    // Search class hierarchy first
    for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
      for (Field field : c.getDeclaredFields()) {
        if (handler.matches(field)) {

          matched.value = field;
          if (!handler.handle(field)) {
            return matched.value;
          }
        }
      }
    }

    if (!includeInterfaces) {
      return matched.value;
    }

    // Interface fields are always public static final
    Set<Class<?>> visited = new HashSet<>();

    for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
      for (Class<?> interfaceClass : c.getInterfaces()) {
        if (!traverseInterface(interfaceClass, handler, matched, visited)) {
          return matched.value;
        }
      }
    }

    return matched.value;
  }

  private static boolean traverseInterface(Class<?> clazz, FieldHandler handler, Out<Field> matched,
      Set<Class<?>> visited) throws ReflectionException {

    if (!visited.add(clazz)) {
      return true;
    }

    for (Field field : clazz.getDeclaredFields()) {
      if (handler.matches(field)) {

        matched.value = field;
        if (!handler.handle(field)) {
          return false;
        }
      }
    }

    for (Class<?> interfaceClass : clazz.getInterfaces()) {
      if (!traverseInterface(interfaceClass, handler, matched, visited)) {
        return false;
      }
    }

    return true;
  }

  public static Method traverse(Class<?> clazz, MethodHandler handler) throws ReflectionException {
    var matched = new Out<Method>();

    // Search class hierarchy first
    for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
      for (Method m : c.getDeclaredMethods()) {
        if (handler.matches(m)) {

          matched.value = m;
          if (!handler.handle(m)) {
            return matched.value;
          }
        }
      }
    }

    // Search implemented / extended interfaces recursively
    Set<Class<?>> visited = new HashSet<>();

    for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
      for (Class<?> interfaceClass : c.getInterfaces()) {
        if (!traverseInterface(interfaceClass, handler, matched, visited)) {
          return matched.value;
        }
      }
    }

    return matched.value;
  }

  private static boolean traverseInterface(Class<?> clazz, MethodHandler handler, Out<Method> matched,
      Set<Class<?>> visited) throws ReflectionException {

    if (!visited.add(clazz)) {
      return true;
    }

    for (Method m : clazz.getDeclaredMethods()) {
      if (handler.matches(m)) {

        matched.value = m;
        if (!handler.handle(m)) {
          return false;
        }
      }
    }

    for (Class<?> interfaceClass : clazz.getInterfaces()) {
      if (!traverseInterface(interfaceClass, handler, matched, visited)) {
        return false;
      }
    }

    return true;
  }

  public static <T extends Annotation> T findAnnotation(Class<?> clazz, Class<T> annotationClass) {
    // Search class hierarchy first
    for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
      var t = c.getAnnotation(annotationClass);
      if (t != null) {
        return t;
      }
    }

    // Search implemented / extended interfaces recursively
    Set<Class<?>> visited = new HashSet<>();

    for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
      for (Class<?> interfaceClass : c.getInterfaces()) {
        var t = findAnnotationInInterface(interfaceClass, annotationClass, visited);
        if (t != null) {
          return t;
        }
      }
    }

    return null;
  }

  private static <T extends Annotation> T findAnnotationInInterface(Class<?> clazz, Class<T> annotationClass,
      Set<Class<?>> visited) {

    if (!visited.add(clazz)) {
      return null;
    }

    var t = clazz.getAnnotation(annotationClass);
    if (t != null) {
      return t;
    }

    for (Class<?> interfaceClass : clazz.getInterfaces()) {
      t = findAnnotationInInterface(interfaceClass, annotationClass, visited);
      if (t != null) {
        return t;
      }
    }

    return null;
  }

  public static <T> T newInstance(Class<T> clazz) throws ReflectionException {
    try {
      var c = clazz.getDeclaredConstructor();

      if (c.trySetAccessible()) {
        return c.newInstance();
      } else {
        throw new InaccessibleObjectException(STR.fmt("The constructor {} is inaccessible for reflection.", c));
      }

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static Object newInstance(Constructor<?> c, Object... args) throws ReflectionException {
    try {
      if (c.trySetAccessible()) {
        return c.newInstance(args);
      } else {
        throw new InaccessibleObjectException(STR.fmt("The constructor {} is inaccessible for reflection.", c));
      }

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static Object invoke(Method m, Object obj, Object... args) throws ReflectionException {
    try {
      if (m.trySetAccessible()) {
        return m.invoke(obj, args);
      } else {
        throw new InaccessibleObjectException(STR.fmt("The method {} is inaccessible for reflection.", m));
      }

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static void set(Field m, Object obj, Object value) throws ReflectionException {
    try {
      if (m.trySetAccessible()) {
        m.set(obj, value);
      } else {
        throw new InaccessibleObjectException(STR.fmt("The field {} is inaccessible for reflection.", m));
      }

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static Object get(Field m, Object obj) throws ReflectionException {
    try {
      if (m.trySetAccessible()) {
        return m.get(obj);
      } else {
        throw new InaccessibleObjectException(STR.fmt("The field {} is inaccessible for reflection.", m));
      }

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static Class<?> getArgTypes1(Type genericType) {
    if (!(genericType instanceof ParameterizedType)) {
      return null;
    }

    var types = ((ParameterizedType) genericType).getActualTypeArguments();
    if (types.length != 1) {
      return null;
    }

    var type = types[0];
    if (!(type instanceof Class)) {
      return null;
    }

    return (Class<?>) type;
  }

  public static Class<?>[] getArgTypes2(Type genericType) {
    if (!(genericType instanceof ParameterizedType)) {
      return null;
    }

    var types = ((ParameterizedType) genericType).getActualTypeArguments();
    if (types.length != 2) {
      return null;
    }

    var kt = types[0];
    if (!(kt instanceof Class)) {
      return null;
    }

    var vt = types[1];
    if (!(vt instanceof Class)) {
      return null;
    }

    return new Class<?>[] { (Class<?>) kt, (Class<?>) vt };
  }

  public static <T> Class<? extends T> loadClass(String className, ClassLoader loader) throws ReflectionException {

    var cl = (loader != null) ? loader : getDefaultClassLoader();

    try {
      return ObjectUtils.cast(cl.loadClass(className));

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static ClassLoader getDefaultClassLoader() {
    ClassLoader cl = null;

    try {
      cl = Thread.currentThread().getContextClassLoader();
    } catch (Exception ex) {
      // Ignore
    }

    if (cl == null) {
      cl = ReflectionUtils.class.getClassLoader();

      if (cl == null) {
        try {
          cl = ClassLoader.getSystemClassLoader();
        } catch (Exception ex) {
          // Ignore
        }
      }
    }

    return cl;
  }

  public static boolean isImplOf(Method implMth, Method interfaceMth) {
    return interfaceMth.getDeclaringClass().isAssignableFrom(implMth.getDeclaringClass())
        && interfaceMth.getName().equals(implMth.getName())
        && Arrays.equals(interfaceMth.getParameterTypes(), implMth.getParameterTypes());
  }

  public static Method getDeclaredMethod(Class<?> clazz, String name, Class<?>... parameterTypes) {
    try {
      return clazz.getDeclaredMethod(name, parameterTypes);

    } catch (ReflectiveOperationException ex) {
      throw new ReflectionException(ex);
    }
  }

  public static boolean isPublicStaticFinal(int modifier) {
    return Modifier.isPublic(modifier) && Modifier.isStatic(modifier) && Modifier.isFinal(modifier);
  }
}
