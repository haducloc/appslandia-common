// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.jpa;

import java.sql.Connection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.appslandia.common.jdbc.DbDialect;
import com.appslandia.common.threading.LazyValue;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;

import jakarta.persistence.CacheRetrieveMode;
import jakarta.persistence.CacheStoreMode;
import jakarta.persistence.ConnectionConsumer;
import jakarta.persistence.ConnectionFunction;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.FindOption;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockOption;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Query;
import jakarta.persistence.RefreshOption;
import jakarta.persistence.StoredProcedureQuery;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.TypedQueryReference;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.CriteriaSelect;
import jakarta.persistence.criteria.CriteriaUpdate;
import jakarta.persistence.metamodel.Metamodel;

/**
 *
 * @author Loc Ha
 *
 */
public class JpaEntityManagerImpl implements JpaEntityManager {

  protected final EntityManager em;

  public JpaEntityManagerImpl(EntityManager em) {
    this.em = Asserts.notNull(em, "em is required.");
  }

  // jakarta.persistence.EntityManager

  @Override
  public void persist(Object entity) {
    em.persist(entity);
  }

  @Override
  public <T> T merge(T entity) {
    return em.merge(entity);
  }

  @Override
  public void remove(Object entity) {
    em.remove(entity);
  }

  @Override
  public <T> T find(Class<T> entityClass, Object primaryKey) {
    return em.find(entityClass, primaryKey);
  }

  @Override
  public <T> T find(Class<T> entityClass, Object primaryKey, Map<String, Object> properties) {
    return em.find(entityClass, primaryKey, properties);
  }

  @Override
  public <T> T find(Class<T> entityClass, Object primaryKey, LockModeType lockMode) {
    return em.find(entityClass, primaryKey, lockMode);
  }

  @Override
  public <T> T find(Class<T> entityClass, Object primaryKey, LockModeType lockMode, Map<String, Object> properties) {
    return em.find(entityClass, primaryKey, lockMode, properties);
  }

  @Override
  public <T> T getReference(Class<T> entityClass, Object primaryKey) {
    return em.getReference(entityClass, primaryKey);
  }

  @Override
  public void flush() {
    em.flush();
  }

  @Override
  public void setFlushMode(FlushModeType flushMode) {
    em.setFlushMode(flushMode);
  }

  @Override
  public FlushModeType getFlushMode() {
    return em.getFlushMode();
  }

  @Override
  public void lock(Object entity, LockModeType lockMode) {
    em.lock(entity, lockMode);
  }

  @Override
  public void lock(Object entity, LockModeType lockMode, Map<String, Object> properties) {
    em.lock(entity, lockMode, properties);
  }

  @Override
  public void refresh(Object entity) {
    em.refresh(entity);
  }

  @Override
  public void refresh(Object entity, Map<String, Object> properties) {
    em.refresh(entity, properties);
  }

  @Override
  public void refresh(Object entity, LockModeType lockMode) {
    em.refresh(entity, lockMode);
  }

  @Override
  public void refresh(Object entity, LockModeType lockMode, Map<String, Object> properties) {
    em.refresh(entity, lockMode, properties);
  }

  @Override
  public void clear() {
    em.clear();
  }

  @Override
  public void detach(Object entity) {
    em.detach(entity);
  }

  @Override
  public boolean contains(Object entity) {
    return em.contains(entity);
  }

  @Override
  public LockModeType getLockMode(Object entity) {
    return em.getLockMode(entity);
  }

  @Override
  public void setProperty(String propertyName, Object value) {
    em.setProperty(propertyName, value);
  }

  @Override
  public Map<String, Object> getProperties() {
    return em.getProperties();
  }

  // Query

  @Override
  public QueryImpl createQuery(String qlString) {
    return wrap(em.createQuery(qlString));
  }

  @SuppressWarnings("rawtypes")
  @Override
  public QueryImpl createQuery(CriteriaUpdate updateQuery) {
    return wrap(em.createQuery(updateQuery));
  }

  @SuppressWarnings("rawtypes")
  @Override
  public QueryImpl createQuery(CriteriaDelete deleteQuery) {
    return wrap(em.createQuery(deleteQuery));
  }

  @Override
  public QueryImpl createNamedQuery(String name) {
    return wrap(em.createNamedQuery(name));
  }

  @Override
  public QueryImpl createNativeQuery(String sqlString) {
    return wrap(em.createNativeQuery(sqlString));
  }

  @Override
  public <T> QueryImpl createNativeQuery(String sqlString, Class<T> resultClass) {
    return wrap(em.createNativeQuery(sqlString, resultClass));
  }

  @Override
  public QueryImpl createNativeQuery(String sqlString, String resultSetMapping) {
    return wrap(em.createNativeQuery(sqlString, resultSetMapping));
  }

  // TypedQuery

  @Override
  public <T> TypedQueryImpl<T> createQuery(String qlString, Class<T> resultClass) {
    return wrap(em.createQuery(qlString, resultClass));
  }

  @Override
  public <T> TypedQueryImpl<T> createQuery(CriteriaQuery<T> criteriaQuery) {
    return wrap(em.createQuery(criteriaQuery));
  }

  @Override
  public <T> TypedQueryImpl<T> createNamedQuery(String name, Class<T> resultClass) {
    return wrap(em.createNamedQuery(name, resultClass));
  }

  // StoredProcedureQuery

  @Override
  public StoredProcedureQuery createNamedStoredProcedureQuery(String name) {
    return em.createNamedStoredProcedureQuery(name);
  }

  @Override
  public StoredProcedureQuery createStoredProcedureQuery(String procedureName) {
    return em.createStoredProcedureQuery(procedureName);
  }

  @Override
  public StoredProcedureQuery createStoredProcedureQuery(String procedureName, Class<?>... resultClasses) {
    return em.createStoredProcedureQuery(procedureName, resultClasses);
  }

  @Override
  public StoredProcedureQuery createStoredProcedureQuery(String procedureName, String... resultSetMappings) {
    return em.createStoredProcedureQuery(procedureName, resultSetMappings);
  }

  @Override
  public void joinTransaction() {
    em.joinTransaction();
  }

  @Override
  public boolean isJoinedToTransaction() {
    return em.isJoinedToTransaction();
  }

  @Override
  public <T> T unwrap(Class<T> cls) {
    return em.unwrap(cls);
  }

  @Override
  public Object getDelegate() {
    return em.getDelegate();
  }

  @Override
  public void close() {
    em.close();
  }

  @Override
  public boolean isOpen() {
    return em.isOpen();
  }

  @Override
  public EntityTransaction getTransaction() {
    return em.getTransaction();
  }

  @Override
  public EntityManagerFactory getEntityManagerFactory() {
    return em.getEntityManagerFactory();
  }

  @Override
  public CriteriaBuilder getCriteriaBuilder() {
    return em.getCriteriaBuilder();
  }

  @Override
  public Metamodel getMetamodel() {
    return em.getMetamodel();
  }

  @Override
  public <T> EntityGraph<T> createEntityGraph(Class<T> rootType) {
    return em.createEntityGraph(rootType);
  }

  @Override
  public EntityGraph<?> createEntityGraph(String graphName) {
    return em.createEntityGraph(graphName);
  }

  @Override
  public EntityGraph<?> getEntityGraph(String graphName) {
    return em.getEntityGraph(graphName);
  }

  @Override
  public <T> List<EntityGraph<? super T>> getEntityGraphs(Class<T> entityClass) {
    return em.getEntityGraphs(entityClass);
  }

  /* JPA 3.2 */

  @Override
  public <T> T find(Class<T> entityClass, Object primaryKey, FindOption... options) {
    return em.find(entityClass, primaryKey, options);
  }

  @Override
  public <T> T find(EntityGraph<T> entityGraph, Object primaryKey, FindOption... options) {
    return em.find(entityGraph, primaryKey, options);
  }

  @Override
  public <T> T getReference(T entity) {
    return em.getReference(entity);
  }

  @Override
  public void lock(Object entity, LockModeType lockMode, LockOption... options) {
    em.lock(entity, lockMode, options);
  }

  @Override
  public void refresh(Object entity, RefreshOption... options) {
    em.refresh(entity, options);
  }

  @Override
  public void setCacheRetrieveMode(CacheRetrieveMode cacheRetrieveMode) {
    em.setCacheRetrieveMode(cacheRetrieveMode);
  }

  @Override
  public void setCacheStoreMode(CacheStoreMode cacheStoreMode) {
    em.setCacheStoreMode(cacheStoreMode);
  }

  @Override
  public CacheRetrieveMode getCacheRetrieveMode() {
    return em.getCacheRetrieveMode();
  }

  @Override
  public CacheStoreMode getCacheStoreMode() {
    return em.getCacheStoreMode();
  }

  @Override
  public <T> TypedQueryImpl<T> createQuery(CriteriaSelect<T> selectQuery) {
    return wrap(em.createQuery(selectQuery));
  }

  @Override
  public <T> TypedQueryImpl<T> createQuery(TypedQueryReference<T> reference) {
    return wrap(em.createQuery(reference));
  }

  @Override
  public <C> void runWithConnection(ConnectionConsumer<C> action) {
    em.runWithConnection(action);
  }

  @Override
  public <C, T> T callWithConnection(ConnectionFunction<C, T> function) {
    return em.callWithConnection(function);
  }

  // JpaQuery

  @Override
  public QueryImpl createQuery(JpaQuery pQuery) {
    Arguments.notNull(pQuery, "pQuery is required.");

    return wrap(em.createQuery(pQuery.getTranslatedQuery()), pQuery);
  }

  @Override
  public <T> TypedQueryImpl<T> createQuery(JpaQuery pQuery, Class<T> resultClass) {
    Arguments.notNull(pQuery, "pQuery is required.");

    return wrap(em.createQuery(pQuery.getTranslatedQuery(), resultClass), pQuery);
  }

  @Override
  public QueryImpl createNativeQuery(JpaQuery pNativeQuery) {
    Arguments.notNull(pNativeQuery, "pNativeQuery is required.");

    return wrap(em.createNativeQuery(pNativeQuery.getTranslatedQuery()), pNativeQuery);
  }

  @Override
  public QueryImpl createNativeQuery(JpaQuery pNativeQuery, Class<?> resultClass) {
    Arguments.notNull(pNativeQuery, "pNativeQuery is required.");

    return wrap(em.createNativeQuery(pNativeQuery.getTranslatedQuery(), resultClass), pNativeQuery);
  }

  @Override
  public QueryImpl createNativeQuery(JpaQuery pNativeQuery, String resultSetMapping) {
    Arguments.notNull(pNativeQuery, "pNativeQuery is required.");

    return wrap(em.createNativeQuery(pNativeQuery.getTranslatedQuery(), resultSetMapping), pNativeQuery);
  }

  // Query wrappers

  protected QueryImpl wrap(Query query) {
    return wrap(query, null);
  }

  protected QueryImpl wrap(Query query, JpaQuery pQuery) {
    return new QueryImpl(query, pQuery, getDbDialect());
  }

  protected <T> TypedQueryImpl<T> wrap(TypedQuery<T> query) {
    return wrap(query, null);
  }

  protected <T> TypedQueryImpl<T> wrap(TypedQuery<T> query, JpaQuery pQuery) {
    return new TypedQueryImpl<>(query, pQuery, getJpaProvider(), getDbDialect());
  }

  // JpaProvider

  private final LazyValue<JpaProvider> jpaProvider = new LazyValue<>();

  @Override
  public JpaProvider getJpaProvider() {
    return jpaProvider.get(this::doGetJpaProvider);
  }

  protected JpaProvider doGetJpaProvider() {
    var providerValue = em.getEntityManagerFactory().getProperties().get("jakarta.persistence.provider");
    if (providerValue == null) {
      return JpaProvider.OTHER;
    }
    var provider = providerValue.toString().toLowerCase(Locale.ROOT);

    if (provider.contains("hibernate")) {
      return JpaProvider.HIBERNATE;
    }

    if (provider.contains("eclipse")) {
      return JpaProvider.ECLIPSE_LINK;
    }
    return JpaProvider.OTHER;
  }

  // DbDialect

  private static final ConcurrentMap<String, DbDialect> DB_DIALECTS = new ConcurrentHashMap<>();

  @Override
  public DbDialect getDbDialect() throws IllegalStateException, PersistenceException {
    var puName = Asserts.notNull(em.getEntityManagerFactory().getName(), "Persistence unit name is required.");

    return DB_DIALECTS.computeIfAbsent(puName, name -> DbDialect.parse(resolveURL()));
  }

  private String resolveURL() throws IllegalStateException, PersistenceException {
    return em.getEntityManagerFactory().callInTransaction(aem -> aem.callWithConnection(c -> {
      if (!(c instanceof Connection conn)) {
        throw new IllegalStateException("callWithConnection() must supply a java.sql.Connection, but got: "
            + (c == null ? "null" : c.getClass().getName()));
      }

      return conn.getMetaData().getURL();
    }));
  }
}
