package userService.service;

import userService.dao.UserDao;
import userService.exception.UserNotFoundException;
import userService.model.User;

import java.util.List;

public class UserService {

    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User create(User user) {
        validate(user);
        return userDao.create(user);
    }

    public User getById(Long id) {
        return userDao.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Пользователь с id=" + id + " не найден"));
    }

    public List<User> getAll() {
        return userDao.findAll();
    }

    public User update(User user) {
        validate(user);
        if (user.getId() == null || !userDao.existsById(user.getId())) {
            throw new UserNotFoundException("Пользователь с id=" + user.getId() + " не найден");
        }
        return userDao.update(user);
    }

    public void delete(Long id) {
        if (!userDao.existsById(id)) {
            throw new UserNotFoundException("Пользователь с id=" + id + " не найден");
        }
        userDao.delete(id);
    }

    private void validate(User user) {
        if (user.getName() == null || user.getName().isBlank()) {
            throw new IllegalArgumentException("Имя не может быть пустым");
        }
        if (user.getEmail() == null || !user.getEmail().matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            throw new IllegalArgumentException("Некорректный email");
        }
        if (user.getAge() != null && (user.getAge() < 0 || user.getAge() > 150)) {
            throw new IllegalArgumentException("Возраст должен быть от 0 до 150");
        }
    }
}
