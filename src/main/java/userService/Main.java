    package userService;

    import org.slf4j.Logger;
    import org.slf4j.LoggerFactory;
    import userService.config.HibernateUtil;
    import userService.dao.UserDao;
    import userService.dao.impl.UserDaoImpl;
    import userService.view.ConsoleView;

    public class Main {

        private static final Logger log = LoggerFactory.getLogger(Main.class);

        public static void main(String[] args) {

            log.info("Запуск user-service");
            try {
                UserDao userDao = new UserDaoImpl(HibernateUtil.getSessionFactory());
                new ConsoleView(userDao).run();
            } catch (Exception | Error e) {
                log.error("Критическая ошибка приложения: {}", e.getMessage(), e);
                System.err.println("Критическая ошибка: " + e.getMessage());
            } finally {
                HibernateUtil.shutdown();
                log.info("Приложение остановлено");
            }
        }
    }
