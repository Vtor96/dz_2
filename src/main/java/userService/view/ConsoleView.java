package userService.view;

import userService.dao.UserDao;
import userService.exception.UserDaoException;
import userService.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ConsoleView {

    private static final Logger log = LoggerFactory.getLogger(ConsoleView.class);

    private static class InputClosedException extends RuntimeException {}

    private final UserDao userDao;
    private final Scanner scanner = new Scanner(System.in);

    public ConsoleView(UserDao userDao) {
        this.userDao = userDao;
    }

    public void run() {
        System.out.println("=== User Service ===");
        while (true) {
            printMenu();
            try {
                String choice = readLine("Выберите действие: ");
                switch (choice) {
                    case "1" -> create();
                    case "2" -> findById();
                    case "3" -> listAll();
                    case "4" -> update();
                    case "5" -> delete();
                    case "0" -> {
                        System.out.println("Выход. Пока!");
                        return;
                    }
                    default -> System.out.println("Нет такого пункта меню.");
                }
            } catch (InputClosedException e) {
                System.out.println("\nВвод закрыт. Выход.");
                log.info("stdin закрыт, завершение работы консоли");
                return;
            } catch (UserDaoException e) {
                System.out.println("Ошибка при работе с БД: " + e.getMessage());
                log.error("DAO-ошибка в пункте меню", e);
            }
        }
    }

    private void printMenu() {
        System.out.println("""
                
                --------- Меню ---------
                1. Создать пользователя
                2. Найти пользователя по id
                3. Список всех пользователей
                4. Обновить пользователя
                5. Удалить пользователя
                0. Выход
                -------------------------""");
    }

    private void create() {
        String name = readNonEmpty("Имя: ");
        String email = readEmail();
        Integer age = readAge();

        User user = new User(name, email, age);
        User saved = userDao.create(user);
        System.out.println("Создан пользователь: " + saved);
    }

    private void findById() {
        Long id = readLong("id пользователя: ");
        userDao.findById(id).ifPresentOrElse(
                System.out::println,
                () -> System.out.println("Пользователь с id=" + id + " не найден")
        );
    }

    private void listAll() {
        List<User> users = userDao.findAll();
        if (users.isEmpty()) {
            System.out.println("Пользователей пока нет.");
        } else {
            users.forEach(System.out::println);
        }
    }

    private void update() {
        Long id = readLong("id пользователя для обновления: ");
        User user = userDao.findById(id).orElse(null);
        if (user == null) {
            System.out.println("Пользователь с id=" + id + " не найден");
            return;
        }
        System.out.println("Текущие данные: " + user);

        String name = readLine("Новое имя (Enter — оставить '" + user.getName() + "'): ");
        if (!name.isBlank()) {
            user.setName(name);
        }

        String email = readLine("Новый email (Enter — оставить '" + user.getEmail() + "'): ");
        if (!email.isBlank()) {
            if (isValidEmail(email)) {
                user.setEmail(email);
            } else {
                System.out.println("Email некорректный — поле не изменено.");
            }
        }

        String ageInput = readLine("Новый возраст (Enter — оставить '" + user.getAge() + "'): ");
        if (!ageInput.isBlank()) {
            try {
                int age = Integer.parseInt(ageInput);
                if (age >= 0 && age <= 150) {
                    user.setAge(age);
                } else {
                    System.out.println("Возраст должен быть от 0 до 150 — поле не изменено.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Возраст не число — поле не изменено.");
            }
        }

        User updated = userDao.update(user);
        System.out.println("Обновлено: " + updated);
    }

    private void delete() {
        Long id = readLong("id пользователя для удаления: ");
        if (userDao.existsById(id)) {
            String confirm = readLine("Удалить пользователя id=" + id + "? (y/n): ");
            if (confirm.equalsIgnoreCase("y")) {
                userDao.delete(id);
                System.out.println("Удалено.");
            } else {
                System.out.println("Отменено.");
            }
        } else {
            System.out.println("Пользователь с id=" + id + " не найден");
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException e) {
            throw new InputClosedException();
        }
    }

    private String readNonEmpty(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isBlank()) return value;
            System.out.println("Значение не может быть пустым.");
        }
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$");
    }

    private String readEmail() {
        while (true) {
            String value = readNonEmpty("Email: ");
            if (isValidEmail(value)) return value;
            System.out.println("Некорректный email, попробуйте снова.");
        }
    }

    private Integer readAge() {
        while (true) {
            String value = readLine("Возраст (Enter — пропустить): ");
            if (value.isBlank()) return null;
            try {
                int age = Integer.parseInt(value);
                if (age >= 0 && age <= 150) return age;
                System.out.println("Возраст должен быть от 0 до 150.");
            } catch (NumberFormatException e) {
                System.out.println("Введите целое число.");
            }
        }
    }

    private Long readLong(String prompt) {
        while (true) {
            String value = readNonEmpty(prompt);
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                System.out.println("id должен быть целым числом.");
            }
        }
    }
}
