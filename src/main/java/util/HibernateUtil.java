package util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public final class HibernateUtil {
    private static final SessionFactory SESSION_FACTORY = buildSessionFactory();

    private HibernateUtil() {
    }

    private static SessionFactory buildSessionFactory() {
        try {
            Configuration configuration = new Configuration().configure();
            overrideFromEnvironment(configuration, "hibernate.connection.url", "HIBERNATE_DB_URL");
            overrideFromEnvironment(configuration, "hibernate.connection.username", "HIBERNATE_DB_USERNAME");
            overrideFromEnvironment(configuration, "hibernate.connection.password", "HIBERNATE_DB_PASSWORD");
            return configuration.buildSessionFactory();
        } catch (Throwable exception) {
            System.err.println("Échec de la création de la SessionFactory : " + exception);
            throw new ExceptionInInitializerError(exception);
        }
    }

    private static void overrideFromEnvironment(Configuration configuration, String property, String variable) {
        String value = System.getenv(variable);
        if (value != null && !value.isEmpty()) {
            configuration.setProperty(property, value);
        }
    }

    public static SessionFactory getSessionFactory() {
        return SESSION_FACTORY;
    }

    public static void shutdown() {
        SESSION_FACTORY.close();
    }
}
