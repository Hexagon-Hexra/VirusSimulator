package backend;

import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;
import simulation.Simulation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {

    //Body of POST /api/simulations
    public static class NewSimulation {
        public String name;
        public int width;
        public int height;
        public long population;
        public double startInfected;
        public double startVacinated;
        public double infectionRate;
    }

    public static void main(String[] args) {
        try {
            Database.createTables();
        } catch (Exception e) {
            System.out.println("Could not connect to MySQL at " + Database.url + ": " + e.getMessage());
            return;
        }

        int port = Integer.parseInt(Database.env("PORT", "7070"));
        Javalin app = Javalin.create(config -> {
            config.bundledPlugins.enableCors(cors -> cors.addRule(rule -> rule.anyHost()));
            config.routes.get("/api/simulations", Main::list);
            config.routes.post("/api/simulations", Main::create);
            config.routes.get("/api/simulations/{id}", Main::get);
            config.routes.delete("/api/simulations/{id}", Main::delete);
            config.routes.post("/api/simulations/{id}/step", Main::step);
            config.routes.get("/api/simulations/{id}/turns", Main::turns);
        });
        app.start(port);
        System.out.println("Server running on http://localhost:" + port + "/api/simulations");
    }

    static void list(Context ctx) throws Exception {
        ctx.json(Database.list());
    }

    static void create(Context ctx) throws Exception {
        NewSimulation body;
        try {
            body = ctx.bodyAsClass(NewSimulation.class);
        } catch (Exception e) {
            throw new BadRequestResponse("Invalid JSON body");
        }

        if (body.width < 1 || body.width > 1000 || body.height < 1 || body.height > 1000) {
            throw new BadRequestResponse("width and height must be between 1 and 1000");
        }
        if (body.population < 0) throw new BadRequestResponse("population can't be negative");
        if (!isPercent(body.startInfected) || !isPercent(body.startVacinated) || !isPercent(body.infectionRate)) {
            throw new BadRequestResponse("startInfected, startVacinated and infectionRate must be between 0 and 100");
        }
        if (body.startInfected + body.startVacinated > 100) {
            throw new BadRequestResponse("startInfected + startVacinated can't be more than 100");
        }
        String name = body.name;
        if (name == null || name.isBlank()) name = "Simulation";
        if (name.length() > 100) name = name.substring(0, 100);

        Simulation sim = new Simulation(name, body.width, body.height, body.population,
                body.startInfected, body.startVacinated, body.infectionRate);
        Database.insert(sim);
        List<int[]> turns = new ArrayList<>();
        turns.add(new int[]{0, sim.count('H'), sim.count('I'), sim.count('V')});
        Database.saveTurns(turns, sim.id);

        ctx.status(201).json(info(sim));
    }

    static void get(Context ctx) throws Exception {
        ctx.json(info(find(ctx)));
    }
    static void delete(Context ctx) throws Exception {
        int id = toInt(ctx.pathParam("id"), "id");
        if (!Database.delete(id)) throw new NotFoundResponse("Simulation " + id + " not found");
        ctx.status(204);
    }

    //synchronized so two step requests can't run at the same time
    static synchronized void step(Context ctx) throws Exception {
        Simulation sim = find(ctx);
        int count = 1;
        if (ctx.queryParam("turns") != null) count = toInt(ctx.queryParam("turns"), "turns");
        if (count < 1 || count > 1000) throw new BadRequestResponse("turns must be between 1 and 1000");

        List<int[]> turns = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (isFinished(sim)) break;
            sim.nextTurn();
            turns.add(new int[]{sim.turn, sim.count('H'), sim.count('I'), sim.count('V')});
        }
        if (!turns.isEmpty()) {
            Database.update(sim);
            Database.saveTurns(turns, sim.id);
        }

        ctx.json(info(sim));
    }

    static void turns(Context ctx) throws Exception {
        Simulation sim = find(ctx);
        ctx.json(Database.turns(sim.id));
    }

    static Simulation find(Context ctx) throws Exception {
        int id = toInt(ctx.pathParam("id"), "id");
        Simulation sim = Database.load(id);
        if (sim == null) throw new NotFoundResponse("Simulation " + id + " not found");
        return sim;
    }

    static Map<String, Object> info(Simulation sim) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", sim.id);
        data.put("name", sim.name);
        data.put("turn", sim.turn);
        data.put("healthy", sim.count('H'));
        data.put("infected", sim.count('I'));
        data.put("vaccinated", sim.count('V'));
        data.put("finished", isFinished(sim));
        data.put("grid", sim.getGrid().split("\n"));
        return data;
    }

    //Nothing can change anymore if nobody is infected or nobody is healthy
    static boolean isFinished(Simulation sim) {
        return sim.count('I') == 0 || sim.count('H') == 0;
    }

    static boolean isPercent(double value) {
        return value >= 0 && value <= 100;
    }

    static int toInt(String text, String name) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new BadRequestResponse(name + " must be a whole number");
        }
    }
}
