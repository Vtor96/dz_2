package userService.dao.impl;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.cfg.Configuration;
import org.hibernate.dialect.PostgreSQLDialect;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import userService.exception.UserDaoException;
import userService.model.User;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class UserDaoIT {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    static SessionFactory sessionFactory;

    private UserDaoImpl userDao;

    @BeforeAll
    static void initFactory() {
        sessionFactory = new Configuration()
                .addAnnotatedClass(User.class)
                .setProperty("hibernate.connection.driver_class", "org.postgresql.Driver")
                .setProperty("hibernate.connection.url", postgres.getJdbcUrl())
                .setProperty("hibernate.connection.username", postgres.getUsername())
                .setProperty("hibernate.connection.password", postgres.getPassword())
                .setProperty(AvailableSettings.DIALECT, PostgreSQLDialect.class.getName())
                .setProperty(AvailableSettings.HBM2DDL_AUTO, "update")
                .setProperty(AvailableSettings.SHOW_SQL, "false")
                .setProperty(AvailableSettings.POOL_SIZE, "5")
                .buildSessionFactory();
    }

    @BeforeEach
    void setUp() {
        try (Session session = sessionFactory.openSession()) {
            session.beginTransaction();
            session.createMutationQuery("DELETE FROM User").executeUpdate();
            session.getTransaction().commit();
        }
        userDao = new UserDaoImpl(sessionFactory);
    }

    @AfterAll
    static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @Test
    @DisplayName("create: пользователь сохраняется и получает id из БД")
    void create_newUser_getsGeneratedId() {
        User saved = userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));

        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
    }

    @Test
    @DisplayName("create: запись реально попадает в таблицу")
    void create_newUser_persistedInDatabase() {
        userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));

        List<User> all = userDao.findAll();
        assertEquals(1, all.size());
        assertEquals("anna@mail.ru", all.get(0).getEmail());
    }

    @Test
    @DisplayName("create: дубликат email — UserDaoException, первая запись не пострадала")
    void create_duplicateEmail_throws() {
        userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));

        assertThrows(UserDaoException.class,
                () -> userDao.create(new User("Другая Анна", "anna@mail.ru", 30)));

        assertEquals(1, userDao.findAll().size());
    }

    @Test
    @DisplayName("findById: находит сохранённого пользователя")
    void findById_savedUser_returnsUser() {
        User saved = userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));

        Optional<User> found = userDao.findById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("Анна Петрова", found.get().getName());
        assertNotNull(found.get().getCreatedAt());
    }

    @Test
    @DisplayName("findById: несуществующий id — пустой Optional")
    void findById_missingUser_returnsEmpty() {
        assertTrue(userDao.findById(9999L).isEmpty());
    }

    @Test
    @DisplayName("findAll: возвращает всех в порядке возрастания id")
    void findAll_returnsAllUsersSortedById() {
        User first = userDao.create(new User("Первый", "first@mail.ru", 20));
        User second = userDao.create(new User("Второй", "second@mail.ru", 40));

        List<User> all = userDao.findAll();

        assertEquals(2, all.size());
        assertEquals(first.getId(), all.get(0).getId());
        assertEquals(second.getId(), all.get(1).getId());
    }

    @Test
    @DisplayName("update: изменение имени и возраста отражается в БД")
    void update_existingUser_changesPersisted() {
        User saved = userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));
        saved.setName("Анна Смирнова");
        saved.setAge(26);

        userDao.update(saved);

        User reloaded = userDao.findById(saved.getId()).orElseThrow();
        assertEquals("Анна Смирнова", reloaded.getName());
        assertEquals(26, reloaded.getAge());
    }

    @Test
    @DisplayName("update: обновление не порождает дубликатов")
    void update_existingUser_doesNotDuplicate() {
        User saved = userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));
        saved.setName("Анна Смирнова");

        userDao.update(saved);

        assertEquals(1, userDao.findAll().size());
    }

    @Test
    @DisplayName("delete: после удаления пользователь не находится")
    void delete_existingUser_notFoundAfterwards() {
        User saved = userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));

        userDao.delete(saved.getId());

        assertTrue(userDao.findById(saved.getId()).isEmpty());
        assertFalse(userDao.existsById(saved.getId()));
    }

    @Test
    @DisplayName("delete: несуществующий id не бросает исключения")
    void delete_missingUser_noException() {
        assertDoesNotThrow(() -> userDao.delete(9999L));
    }

    @Test
    @DisplayName("existsById: true для существующего, false для удалённого")
    void existsById_reflectsDatabaseState() {
        User saved = userDao.create(new User("Анна Петрова", "anna@mail.ru", 25));

        assertTrue(userDao.existsById(saved.getId()));

        userDao.delete(saved.getId());
        assertFalse(userDao.existsById(saved.getId()));
    }
}
