// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jpa;

import com.appslandia.common.jdbc.DbDialect;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQueryReference;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.CriteriaSelect;
import jakarta.persistence.criteria.CriteriaUpdate;

/**
 *
 * @author Loc Ha
 *
 */
@SuppressWarnings("rawtypes")
public interface JpaEntityManager extends EntityManager {

  // Query

  QueryImpl createQuery(String qlString);

  QueryImpl createQuery(CriteriaUpdate updateQuery);

  QueryImpl createQuery(CriteriaDelete deleteQuery);

  QueryImpl createNamedQuery(String name);

  QueryImpl createNativeQuery(String sqlString);

  <T> QueryImpl createNativeQuery(String sqlString, Class<T> resultClass);

  QueryImpl createNativeQuery(String sqlString, String resultSetMapping);

  // TypedQuery

  <T> TypedQueryImpl<T> createQuery(String qlString, Class<T> resultClass);

  <T> TypedQueryImpl<T> createQuery(CriteriaQuery<T> criteriaQuery);

  <T> TypedQueryImpl<T> createNamedQuery(String name, Class<T> resultClass);

  <T> TypedQueryImpl<T> createQuery(CriteriaSelect<T> selectQuery);

  <T> TypedQueryImpl<T> createQuery(TypedQueryReference<T> reference);

  // JpaQuery

  QueryImpl createQuery(JpaQuery pQuery);

  <T> TypedQueryImpl<T> createQuery(JpaQuery pQuery, Class<T> resultClass);

  QueryImpl createNativeQuery(JpaQuery pNativeQuery);

  QueryImpl createNativeQuery(JpaQuery pNativeQuery, Class<?> resultClass);

  QueryImpl createNativeQuery(JpaQuery pNativeQuery, String resultSetMapping);

  // Other

  default void persistAndFlush(Object entity) {
    persist(entity);
    flush();
  }

  default <T> void removeByPk(Class<T> type, Object primaryKey) throws EntityNotFoundException {
    var reference = getReference(type, primaryKey);
    remove(reference);
  }

  JpaProvider getJpaProvider();

  DbDialect getDbDialect() throws IllegalStateException, PersistenceException;
}
