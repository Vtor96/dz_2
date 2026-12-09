package userService.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import userService.dao.UserDao;
import userService.exception.UserNotFoundException;
import userService.model.User;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserDao userDao;

    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        userService = new UserService(userDao);
        user = new User("Иван Иванов", "ivan@mail.ru", 30);
    }

    @Test
    @DisplayName("create: валидный пользователь передаётся в DAO")
    void create_validUser_delegatesToDao() {
        when(userDao.create(user)).thenReturn(user);

        User result = userService.create(user);

        assertSame(user, result);
        verify(userDao).create(user);
        verifyNoMoreInteractions(userDao);
    }

    @Test
    @DisplayName("create: некорректный email — исключение, DAO не вызывается")
    void create_invalidEmail_throwsWithoutDaoCall() {
        user.setEmail("сломанный-емейл");

        assertThrows(IllegalArgumentException.class, () -> userService.create(user));
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("create: пустое имя — исключение, DAO не вызывается")
    void create_blankName_throwsWithoutDaoCall() {
        user.setName("  ");

        assertThrows(IllegalArgumentException.class, () -> userService.create(user));
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("create: возраст вне диапазона 0–150 — исключение")
    void create_invalidAge_throws() {
        user.setAge(200);

        assertThrows(IllegalArgumentException.class, () -> userService.create(user));
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("getById: существующий пользователь возвращается")
    void getById_existingUser_returnsUser() {
        user.setId(1L);
        when(userDao.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("Иван Иванов", userService.getById(1L).getName());
    }

    @Test
    @DisplayName("getById: несуществующий id — UserNotFoundException")
    void getById_missingUser_throws() {
        when(userDao.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getById(99L));
    }

    @Test
    @DisplayName("getAll: возвращает список из DAO")
    void getAll_returnsListFromDao() {
        when(userDao.findAll()).thenReturn(List.of(user));

        assertEquals(1, userService.getAll().size());
    }

    @Test
    @DisplayName("update: существующий пользователь обновляется")
    void update_existingUser_delegatesToDao() {
        user.setId(1L);
        when(userDao.existsById(1L)).thenReturn(true);
        when(userDao.update(user)).thenReturn(user);

        User result = userService.update(user);

        assertSame(user, result);
        verify(userDao).update(user);
    }

    @Test
    @DisplayName("update: несуществующий id — UserNotFoundException, update не вызывается")
    void update_missingUser_throwsWithoutDaoCall() {
        user.setId(1L);
        when(userDao.existsById(1L)).thenReturn(false);

        assertThrows(UserNotFoundException.class, () -> userService.update(user));
        verify(userDao, never()).update(any());
    }

    @Test
    @DisplayName("delete: существующий пользователь удаляется")
    void delete_existingUser_deleted() {
        when(userDao.existsById(5L)).thenReturn(true);

        userService.delete(5L);

        verify(userDao).delete(5L);
    }

    @Test
    @DisplayName("delete: несуществующий id — исключение, delete не вызывается")
    void delete_missingUser_throws() {
        when(userDao.existsById(5L)).thenReturn(false);

        assertThrows(UserNotFoundException.class, () -> userService.delete(5L));
        verify(userDao, never()).delete(any());
    }
}
