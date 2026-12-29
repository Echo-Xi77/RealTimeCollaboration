import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.mindrot.jbcrypt.BCrypt;

/** Run once from the release directory using a protected configuration directory. */
class Setup {
    private static final SecureRandom RANDOM = new SecureRandom();

    static String secret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    static void create(Path dir, String name, String value) throws Exception {
        Files.writeString(dir.resolve(name), value, StandardOpenOption.CREATE_NEW);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !args[0].matches("fresh|restore")
                || args[1].length() > 253
                || !args[1].matches("([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}")) {
            throw new IllegalArgumentException("Usage: Setup.java fresh|restore rtc.example.com NEW_PRIVATE_DIR");
        }
        String domain = args[1];
        Path dir = Files.createDirectory(Path.of(args[2]));
        boolean windowsKit = Files.exists(Path.of("Caddyfile.template"));
        String password = secret();
        create(dir, "rtc.env", """
                SERVER_ADDRESS=127.0.0.1
                SERVER_PORT=8080
                SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/collab?serverTimezone=Asia/Shanghai&useUnicode=true&characterEncoding=utf8&allowPublicKeyRetrieval=true&useSSL=false
                SPRING_DATASOURCE_USERNAME=rtc_app
                DB_PASSWORD=%s
                JWT_SECRET=%s
                COLLAB_ALLOWED_ORIGINS=https://%s
                COLLAB_BOOT_ASSET_PATH=%s
                KAFKA_BOOTSTRAP_SERVERS=127.0.0.1:9092
                # 2GB Windows/Linux server profile. Override this line if the host has more memory.
                JAVA_TOOL_OPTIONS=-Xms128m -Xmx512m -XX:+UseSerialGC -XX:MaxMetaspaceSize=192m
                SPRINGDOC_API_DOCS_ENABLED=false
                SPRINGDOC_SWAGGER_UI_ENABLED=false
                """.formatted(password, secret(), domain, windowsKit ? "../config/boot-background.webp" : "/etc/rtc/boot-background.webp"));
        if (windowsKit) {
            create(dir, "Caddyfile", Files.readString(Path.of("Caddyfile.template")).replace("RTC_DOMAIN", domain));
        } else {
            create(dir, "rtc.conf", Files.readString(Path.of("nginx.conf.template")).replace("RTC_DOMAIN", domain));
        }
        create(dir, "grant.sql", """
                CREATE USER 'rtc_app'@'127.0.0.1' IDENTIFIED BY '%s';
                GRANT SELECT, INSERT, UPDATE, DELETE ON collab.* TO 'rtc_app'@'127.0.0.1';
                """.formatted(password));
        if (args[0].equals("fresh")) {
            String admin = secret().substring(0, 32);
            String data = Files.readString(Path.of("sql/data.sql.template"));
            create(dir, "admin-password", admin + "\n");
            create(dir, "data.sql", data.replace("RTC_ADMIN_HASH", BCrypt.hashpw(admin, BCrypt.gensalt(12))));
        }
        System.out.println("Configuration generated in " + dir);
    }
}
