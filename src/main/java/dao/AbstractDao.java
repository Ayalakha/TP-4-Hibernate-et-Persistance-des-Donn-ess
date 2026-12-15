package dao;

import org.hibernate.Session;
import org.hibernate.Transaction;
import util.HibernateUtil;

import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

abstract class AbstractDao<T> implements IDao<T> {
    private static final Logger LOGGER = Logger.getLogger(AbstractDao.class.getName());

    private final Class<T> entityClass;

    AbstractDao(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    @Override
    public boolean create(T entity) {
        return write(session -> session.save(entity));
    }

    @Override
    public boolean delete(T entity) {
        return write(session -> session.delete(session.merge(entity)));
    }

    @Override
    public boolean update(T entity) {
        return write(session -> session.merge(entity));
    }

    @Override
    public T getById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(entityClass, id);
        }
    }

    @Override
    public List<T> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from " + entityClass.getSimpleName(), entityClass).list();
        }
    }

    protected boolean write(Consumer<Session> operation) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            operation.accept(session);
            transaction.commit();
            return true;
        } catch (RuntimeException exception) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            LOGGER.log(Level.SEVERE, "Hibernate write failed for " + entityClass.getSimpleName(), exception);
            return false;
        }
    }
}
