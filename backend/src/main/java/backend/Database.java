package backend;

import simulation.Simulation;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Database {
    static String url = env("DB_URL", "jdbc:mysql://localhost:3306/virussim?rewriteBatchedStatements=true");
    static String user = env("DB_USER", "virus");
    static String password = env("DB_PASSWORD", "virus");

    static String env(String name, String fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) return fallback;
        return value;
    }

    static Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    static void createTables() throws SQLException {
        try (Connection con = connect(); Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS simulations ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL, "
                    + "infection_rate DOUBLE NOT NULL, "
                    + "turn INT NOT NULL, "
                    + "grid LONGTEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS turns ("
                    + "sim_id INT NOT NULL, "
                    + "turn INT NOT NULL, "
                    + "healthy INT NOT NULL, "
                    + "infected INT NOT NULL, "
                    + "vaccinated INT NOT NULL, "
                    + "PRIMARY KEY (sim_id, turn), "
                    + "FOREIGN KEY (sim_id) REFERENCES simulations(id) ON DELETE CASCADE)");
        }
    }

    static void insert(Simulation sim) throws SQLException {
        String sql = "INSERT INTO simulations (name, infection_rate, turn, grid) VALUES (?, ?, ?, ?)";
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sim.name);
            ps.setDouble(2, sim.getInfectionRate());
            ps.setInt(3, sim.turn);
            ps.setString(4, sim.getGrid());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            keys.next();
            sim.id = keys.getInt(1);
        }
    }

    static void update(Simulation sim) throws SQLException {
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement("UPDATE simulations SET turn = ?, grid = ? WHERE id = ?")) {
            ps.setInt(1, sim.turn);
            ps.setString(2, sim.getGrid());
            ps.setInt(3, sim.id);
            ps.executeUpdate();
        }
    }

    //Returns null if there is no simulation with this id
    static Simulation load(int id) throws SQLException {
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement("SELECT * FROM simulations WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return null;
            return new Simulation(rs.getInt("id"), rs.getString("name"), rs.getInt("turn"),
                    rs.getDouble("infection_rate"), rs.getString("grid"));
        }
    }

    static List<Map<String, Object>> list() throws SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection con = connect(); Statement st = con.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT id, name, turn FROM simulations ORDER BY id");
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("name", rs.getString("name"));
                row.put("turn", rs.getInt("turn"));
                result.add(row);
            }
        }
        return result;
    }

    static boolean delete(int id) throws SQLException {
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement("DELETE FROM simulations WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    static void saveTurns(List<int[]> turns, int simId) throws SQLException {
        String sql = "INSERT INTO turns (sim_id, turn, healthy, infected, vaccinated) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            for (int[] t : turns) {
                ps.setInt(1, simId);
                ps.setInt(2, t[0]);
                ps.setInt(3, t[1]);
                ps.setInt(4, t[2]);
                ps.setInt(5, t[3]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    static List<Map<String, Object>> turns(int simId) throws SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection con = connect(); PreparedStatement ps = con.prepareStatement("SELECT * FROM turns WHERE sim_id = ? ORDER BY turn")) {
            ps.setInt(1, simId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("turn", rs.getInt("turn"));
                row.put("healthy", rs.getInt("healthy"));
                row.put("infected", rs.getInt("infected"));
                row.put("vaccinated", rs.getInt("vaccinated"));
                result.add(row);
            }
        }
        return result;
    }
}
