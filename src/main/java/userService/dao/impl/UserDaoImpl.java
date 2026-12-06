package userService.dao.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.HibernateException;
import org.hibernate.exception.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import userService.dao.UserDao;
import userService.exception.UserDaoException;
import userService.model.User;

import java.util.List;
import java.util.Optional;

public class UserDaoImpl implements UserDao {

    private static final Logger log = LoggerFactory.getLogger(UserDaoImpl.class);

    private final SessionFactory sessionFactory;

    public UserDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public User create(User user) {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                session.persist(user);
                transaction.commit();
                log.info("Создан пользователь id={} email={}", user.getId(), user.getEmail());
                return user;
            } catch (RuntimeException e) {
                rollbackQuietly(transaction);
                throw mapException(e, "Не удалось создать пользователя");
            }
        }
    }

    @Override
    public Optional<User> findById(Long id) {
        try (Session session = sessionFactory.openSession()) {
            return Optional.ofNullable(session.find(User.class, id));
        } catch (HibernateException e) {
            throw new UserDaoException("Ошибка поиска пользователя по id=" + id, e);
        }
    }

    @Override
    public List<User> findAll() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("FROM User ORDER BY id", User.class).getResultList();
        } catch (HibernateException e) {
            throw new UserDaoException("Ошибка получения списка пользователей", e);
        }
    }

    @Override
    public User update(User user) {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                User merged = session.merge(user);
                transaction.commit();
                log.info("Обновлён пользователь id={}", merged.getId());
                return merged;
            } catch (RuntimeException e) {
                rollbackQuietly(transaction);
                throw mapException(e, "Не удалось обновить пользователя id=" + user.getId());
            }
        }
    }

    @Override
    public void delete(Long id) {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                User user = session.find(User.class, id);
                if (user != null) {
                    session.remove(user);
                }
                transaction.commit();
                log.info("Удалён пользователь id={} ({})", id, user != null ? "существовал" : "не найден");
            } catch (RuntimeException e) {
                rollbackQuietly(transaction);
                throw mapException(e, "Не удалось удалить пользователя id=" + id);
            }
        }
    }

    @Override
    public boolean existsById(Long id) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "select 1 from User u where u.id = :id", Integer.class)
                    .setParameter("id", id)
                    .uniqueResult() != null;
        } catch (HibernateException e) {
            throw new UserDaoException("Ошибка проверки существования пользователя id=" + id, e);
        }
    }

    private void rollbackQuietly(Transaction tx) {
        if (tx != null && tx.isActive()) {
            try {
                tx.rollback();
                log.warn("Откат транзакции");
            } catch (RuntimeException ex) {
                log.error("Ошибка при откате транзакции: {}", ex.getMessage(), ex);
            }
        }
    }

    private RuntimeException mapException(RuntimeException e, String prefix) {
        if (e instanceof ConstraintViolationException) {
            return new UserDaoException("Нарушено ограничение БД (например, email уже занят)", e);
        }
        if (e instanceof HibernateException) {
            return new UserDaoException(prefix + ": " + e.getMessage(), e);
        }
        return e;
    }
}
