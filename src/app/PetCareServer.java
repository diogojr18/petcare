package app;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

public class PetCareServer {
    private static final Path PROJECT_ROOT = Paths.get("").toAbsolutePath();
    private static final Path SCHEMA_PATH = PROJECT_ROOT.resolve("database/petcare.sql");
    private static final String DATABASE_URL = System.getenv().getOrDefault(
            "PETCARE_DB_URL",             "jdbc:mysql://localhost:3306/petcare?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC");
    private static final String DATABASE_USER = System.getenv().getOrDefault("PETCARE_DB_USER", "root");
    private static final String DATABASE_PASSWORD = System.getenv().getOrDefault("PETCARE_DB_PASSWORD", "");

    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        initializeDatabase();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        server.createContext("/", PetCareServer::handleRequest);
        server.start();
        System.out.println("PetCare disponivel em http://127.0.0.1:8080");
    }

    private static void initializeDatabase() throws Exception {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            if (!databaseHasSchema(connection)) {
                String schema = Files.readString(SCHEMA_PATH, StandardCharsets.UTF_8);
                for (String sql : schema.split(";")) {
                    String command = sql.trim();
                    if (!command.isEmpty()) {
                        statement.execute(command);
                    }
                }
            }
            ensureTutorProfileColumns(connection, statement);
            seedDemoData(connection);
        }
    }

    private static void ensureTutorProfileColumns(Connection connection, Statement statement) throws Exception {
        String[][] columns = {
            {"nif", "VARCHAR(9) NULL"},
            {"telefone", "VARCHAR(30) NULL"},
            {"morada", "TEXT NULL"}
        };
        for (String[] column : columns) {
            boolean exists;
            try (ResultSet result = connection.getMetaData().getColumns(
                    connection.getCatalog(), null, "utilizadores", column[0])) {
                exists = result.next();
            }
            if (!exists) {
                statement.execute("ALTER TABLE utilizadores ADD COLUMN " + column[0] + " " + column[1]);
            }
        }
    }

    private static boolean databaseHasSchema(Connection connection) throws Exception {
        try (ResultSet tables = connection.getMetaData().getTables(null, null, "utilizadores", null)) {
            return tables.next();
        }
    }

    private static void seedDemoData(Connection connection) throws Exception {
        try (Statement statement = connection.createStatement();
             PreparedStatement findUser = connection.prepareStatement(
                     "SELECT 1 FROM utilizadores WHERE email = ? LIMIT 1")) {
            findUser.setString(1, "tutor@petcare.local");
            try (ResultSet result = findUser.executeQuery()) {
                if (!result.next()) {
                    try (PreparedStatement insertUser = connection.prepareStatement(
                            "INSERT INTO utilizadores(nome, email, password_hash, tipo) "
                            + "VALUES (?, ?, ?, 'tutor')")) {
                        insertUser.setString(1, "Tutor PetCare");
                        insertUser.setString(2, "tutor@petcare.local");
                        insertUser.setString(3, "local-demo");
                        insertUser.executeUpdate();
                    }
                }
            }
        }
    }

    private static Connection getConnection() throws Exception {
        return DriverManager.getConnection(DATABASE_URL, DATABASE_USER, DATABASE_PASSWORD);
    }

    private static int createTutor(String name, String email, String nif, String phone, String address,
            String passwordHash) throws Exception {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO utilizadores (nome, email, nif, telefone, morada, password_hash, tipo) "
                     + "VALUES (?, ?, ?, ?, ?, ?, 'tutor')",
                     Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, nif.isEmpty() ? null : nif);
            statement.setString(4, phone.isEmpty() ? null : phone);
            statement.setString(5, address.isEmpty() ? null : address);
            statement.setString(6, passwordHash);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new java.sql.SQLException("A base de dados não devolveu o ID do novo utilizador.");
                }
                return keys.getInt(1);
            }
        }
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        try {
            if (path.equals("/api/users") && "POST".equals(method)) {
                Map<String, String> data = parseJsonObject(
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                String name = value(data, "name").trim();
                String email = value(data, "email").trim().toLowerCase();
                String nif = value(data, "nif").trim();
                String phone = value(data, "phone").trim();
                String address = value(data, "address").trim();
                String password = value(data, "password");

                if (name.isEmpty() || name.length() > 150) {
                    respond(exchange, 400, "{\"error\":\"Indique um nome até 150 caracteres.\"}");
                    return;
                }
                if (email.length() > 191 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                    respond(exchange, 400, "{\"error\":\"Indique um endereço de email válido.\"}");
                    return;
                }
                if (!nif.isEmpty() && !nif.matches("\\d{9}")) {
                    respond(exchange, 400, "{\"error\":\"O NIF deve conter 9 dígitos.\"}");
                    return;
                }
                if (phone.length() > 30) {
                    respond(exchange, 400, "{\"error\":\"O telemóvel não pode exceder 30 caracteres.\"}");
                    return;
                }
                if (password.length() < 8) {
                    respond(exchange, 400, "{\"error\":\"A palavra-passe deve ter pelo menos 8 caracteres.\"}");
                    return;
                }

                try {
                    int id = createTutor(name, email, nif, phone, address, PasswordUtil.hash(password));
                    respond(exchange, 201, "{\"id\":" + id + ",\"message\":\"Conta criada com sucesso.\"}");
                } catch (java.sql.SQLException exception) {
                    if ("23000".equals(exception.getSQLState())) {
                        respond(exchange, 409, "{\"error\":\"Já existe uma conta com este email.\"}");
                        return;
                    }
                    throw exception;
                }
            } else if (path.equals("/api/login") && "POST".equals(method)) {
                Map<String, String> data = parseJsonObject(
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                String email = value(data, "email").trim().toLowerCase();
                String password = value(data, "password");
                if (email.isEmpty() || email.length() > 191 || password.isEmpty()) {
                    respond(exchange, 400, "{\"error\":\"Indique o email e a palavra-passe.\"}");
                    return;
                }

                try (Connection connection = getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "SELECT id_utilizador, nome, tipo, password_hash "
                             + "FROM utilizadores WHERE email = ? LIMIT 1")) {
                    statement.setString(1, email);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next() || !PasswordUtil.verify(password, result.getString("password_hash"))) {
                            respond(exchange, 401, "{\"error\":\"Email ou palavra-passe incorretos.\"}");
                            return;
                        }
                        respond(exchange, 200, "{\"id\":" + result.getInt("id_utilizador")
                                + ",\"name\":\"" + jsonEscape(result.getString("nome"))
                                + "\",\"role\":\"" + jsonEscape(result.getString("tipo")) + "\"}");
                    }
                }
            } else if (path.equals("/api/animals") && "GET".equals(method)) {
                respond(exchange, 200, listAnimalsJson());
            } else if (path.equals("/api/animals") && "POST".equals(method)) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Map<String, String> data = parseJsonObject(body);
                String name = value(data, "name").trim();
                String species = value(data, "species").trim();
                String breed = value(data, "breed").trim();
                String sex = value(data, "sex").trim();
                String birth = value(data, "birth").trim();
                String photo = value(data, "photo").trim();

                if (name.isEmpty() || breed.isEmpty() || (!species.equals("Cão") && !species.equals("Gato"))) {
                    respond(exchange, 400, "{\"error\":\"Dados do animal inválidos.\"}");
                    return;
                }

                if (animalExists(name)) {
                    respond(exchange, 409, "{\"error\":\"Já existe um animal com esse nome na base de dados.\"}");
                    return;
                }

                int id = insertAnimal(name, species, breed, sex, birth, photo);
                respond(exchange, 201, "{\"id\":" + id + ",\"message\":\"Animal guardado na base de dados.\"}");
            } else if (path.matches("/api/animals/\\d+") && "DELETE".equals(method)) {
                int id = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
                deleteAnimal(id);
                respond(exchange, 200, "{\"message\":\"Animal removido da base de dados.\"}");
            } else if (path.matches("/api/animals/\\d+/microchip") && "PUT".equals(method)) {
                int id = Integer.parseInt(path.substring(
                        path.indexOf("/api/animals/") + "/api/animals/".length(),
                        path.lastIndexOf('/')));
                Map<String, String> data = parseJsonObject(
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                String chip = value(data, "chip").trim();
                if (!chip.matches("[A-Za-z0-9\\-]{5,20}") || microchipExists(chip, id)) {
                    respond(exchange, 400, "{\"error\":\"Número de microchip inválido ou já associado.\"}");
                    return;
                }
                saveMicrochip(id, chip);
                respond(exchange, 200, "{\"message\":\"Microchip associado com sucesso.\"}");
            } else if (!path.startsWith("/api/")) {
                serveStaticFile(exchange, path);
            } else {
                respond(exchange, 404, "{\"error\":\"Recurso não encontrado.\"}");
            }
        } catch (Exception exception) {
            exception.printStackTrace();
            respond(exchange, 500, "{\"error\":\"Erro ao comunicar com a base de dados.\"}");
        }
    }

    private static void serveStaticFile(HttpExchange exchange, String path) throws IOException {
        if (path.equals("/")) path = "/index.html";
        Path file = PROJECT_ROOT.resolve(path.substring(1)).normalize();
        if (!file.startsWith(PROJECT_ROOT) || !Files.isRegularFile(file)) {
            respond(exchange, 404, "404");
            return;
        }

        String contentType = "application/octet-stream";
        if (path.endsWith(".html")) contentType = "text/html; charset=UTF-8";
        else if (path.endsWith(".js")) contentType = "text/javascript; charset=UTF-8";
        else if (path.endsWith(".css")) contentType = "text/css; charset=UTF-8";
        exchange.getResponseHeaders().set("Content-Type", contentType);
        byte[] bytes = Files.readAllBytes(file);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private static String listAnimalsJson() throws Exception {
        StringBuilder json = new StringBuilder("[");
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT a.id_animal, a.nome, a.especie, a.raca, a.sexo, "
                     + "a.data_nascimento, a.fotografia, m.numero AS microchip "
                     + "FROM animais a LEFT JOIN microchips m ON m.id_animal = a.id_animal "
                     + "ORDER BY a.id_animal");
             ResultSet result = statement.executeQuery()) {
            boolean first = true;
            while (result.next()) {
                if (!first) json.append(',');
                first = false;
                boolean cat = "gato".equals(result.getString("especie"));
                json.append('{')
                    .append("\"id\":").append(result.getInt("id_animal")).append(',')
                    .append("\"name\":\"").append(jsonEscape(result.getString("nome"))).append("\",")
                    .append("\"species\":\"").append(cat ? "Gato" : "Cão").append("\",")
                    .append("\"breed\":\"").append(jsonEscape(result.getString("raca"))).append("\",")
                    .append("\"sex\":\"").append(jsonEscape(displaySex(result.getString("sexo")))).append("\",")
                    .append("\"birth\":\"").append(jsonEscape(result.getString("data_nascimento"))).append("\",")
                    .append("\"photo\":\"").append(jsonEscape(result.getString("fotografia"))).append("\",")
                    .append("\"age\":\"Novo registo\",")
                    .append("\"emoji\":\"").append(cat ? "🐈" : "🐕").append("\",")
                    .append("\"color\":\"").append(cat ? "lilac" : "orange").append("\",")
                    .append("\"owner\":\"Diogo\",")
                    .append("\"chip\":\"").append(jsonEscape(
                            result.getString("microchip") == null ? "Por atribuir" : result.getString("microchip")))
                    .append("\"")
                    .append('}');
            }
        }
        json.append(']');
        return json.toString();
    }

    private static int insertAnimal(String name, String species, String breed, String sex, String birth, String photo) throws Exception {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO animais(id_utilizador, nome, especie, raca, sexo, data_nascimento, fotografia) "
                     + "VALUES ((SELECT id_utilizador FROM utilizadores ORDER BY id_utilizador LIMIT 1), ?, ?, ?, ?, ?, ?) ",
                     Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setString(2, "Gato".equals(species) ? "gato" : "cao");
            statement.setString(3, breed);
            statement.setString(4, sex.equalsIgnoreCase("Fêmea") ? "femea" : sex.equalsIgnoreCase("Macho") ? "macho" : "desconhecido");
            statement.setString(5, birth.isEmpty() ? null : birth);
            statement.setString(6, photo.isEmpty() ? null : photo);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    private static boolean animalExists(String name) throws Exception {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM animais WHERE LOWER(nome) = LOWER(?) LIMIT 1")) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private static boolean microchipExists(String chip, int animalId) throws Exception {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM microchips WHERE numero = ? AND id_animal <> ? LIMIT 1")) {
            statement.setString(1, chip);
            statement.setInt(2, animalId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private static void saveMicrochip(int animalId, String chip) throws Exception {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO microchips(id_animal, numero) VALUES (?, ?) "
                     + "ON DUPLICATE KEY UPDATE numero = VALUES(numero)")) {
            statement.setInt(1, animalId);
            statement.setString(2, chip);
            statement.executeUpdate();
        }
    }

    private static void deleteAnimal(int id) throws Exception {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM animais WHERE id_animal = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    private static String displaySex(String sex) {
        if ("macho".equals(sex)) return "Macho";
        if ("femea".equals(sex)) return "Fêmea";
        return "Desconhecido";
    }

    private static Map<String, String> parseJsonObject(String body) {
        Map<String, String> values = new LinkedHashMap<>();
        String trimmed = body.trim();
        if (trimmed.startsWith("{")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}")) trimmed = trimmed.substring(0, trimmed.length() - 1);
        int position = 0;
        while (position < trimmed.length()) {
            while (position < trimmed.length() && (trimmed.charAt(position) == ' ' || trimmed.charAt(position) == ',')) position++;
            if (position >= trimmed.length()) break;
            if (trimmed.charAt(position) != '"') break;
            int keyEnd = findJsonQuote(trimmed, position + 1);
            String key = unescapeJson(trimmed.substring(position + 1, keyEnd));
            position = keyEnd + 1;
            while (position < trimmed.length() && trimmed.charAt(position) != ':') position++;
            position++;
            while (position < trimmed.length() && trimmed.charAt(position) == ' ') position++;
            if (position >= trimmed.length()) break;
            if (trimmed.charAt(position) == '"') {
                int valueEnd = findJsonQuote(trimmed, position + 1);
                values.put(key, unescapeJson(trimmed.substring(position + 1, valueEnd)));
                position = valueEnd + 1;
            } else {
                int valueEnd = position;
                while (valueEnd < trimmed.length() && trimmed.charAt(valueEnd) != ',') valueEnd++;
                values.put(key, trimmed.substring(position, valueEnd).trim());
                position = valueEnd;
            }
        }
        return values;
    }

    private static int findJsonQuote(String text, int start) {
        boolean escaped = false;
        for (int index = start; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '"' && !escaped) return index;
            escaped = character == '\\' && !escaped;
            if (character != '\\') escaped = false;
        }
        return text.length();
    }

    private static String unescapeJson(String value) {
        return value.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n");
    }

    private static String jsonEscape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String value(Map<String, String> data, String key) {
        return data.getOrDefault(key, "");
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
