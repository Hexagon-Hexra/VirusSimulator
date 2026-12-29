import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

class Map_Data {
    //Chance that a person tries to move in a turn (%)
    static final double MOVE_CHANCE = 50;

    int width;
    int height;
    long population; //Just in case

    //Percentages
    double start_infected;
    double start_vacinated;
    double infection_rate;

    Ember[][] Human_map;

    Random rnd = new Random();

    public Map_Data(int width, int height, long population, double start_infected,
                    double start_vacinated, double infection_rate) {
        this.width = width;
        this.height = height;
        this.population = Math.max(0, Math.min(population, (long) width * height));
        this.start_infected = start_infected;
        this.start_vacinated = start_vacinated;
        this.infection_rate = infection_rate;
    }

    public void generateMap() {
        Human_map = new Ember[height][width];

        List<int[]> cells = new ArrayList<>();
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                cells.add(new int[]{r, c});
            }
        }
        Collections.shuffle(cells, rnd);

        long infectedCount = Math.round(population * start_infected / 100.0);
        long vacinatedCount = Math.round(population * start_vacinated / 100.0);

        for (int i = 0; i < population; i++) {
            boolean infected = i < infectedCount;
            boolean vacinated = !infected && i < infectedCount + vacinatedCount;
            int[] cell = cells.get(i);
            Human_map[cell[0]][cell[1]] = new Ember(infected, vacinated, false);
        }
    }

    public void showMap() {
        for (Ember[] row : Human_map) {
            StringBuilder sb = new StringBuilder();
            for (Ember e : row) {
                char symbol = '.';
                if (e != null) symbol = e.infected ? 'I' : e.vacinated ? 'V' : 'H';
                sb.append(symbol).append(' ');
            }
            System.out.println(sb);
        }
    }

    public void nextTurn() {
        movePeople();
        spreadInfection();
    }

    private void movePeople() {
        //Collect positions first, so nobody moves twice in one turn
        List<int[]> people = new ArrayList<>();
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                if (Human_map[r][c] != null) people.add(new int[]{r, c});
            }
        }
        Collections.shuffle(people, rnd);

        for (int[] p : people) {
            if (!roll(MOVE_CHANCE)) continue;

            //Free neighbouring cells in all 8 directions
            List<int[]> free = new ArrayList<>();
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int r = p[0] + dr;
                    int c = p[1] + dc;
                    if (inside(r, c) && Human_map[r][c] == null) free.add(new int[]{r, c});
                }
            }
            if (free.isEmpty()) continue;

            int[] target = free.get(rnd.nextInt(free.size()));
            Human_map[target[0]][target[1]] = Human_map[p[0]][p[1]];
            Human_map[p[0]][p[1]] = null;
        }
    }

    private void spreadInfection() {
        List<Ember> newlyInfected = new ArrayList<>();

        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                Ember e = Human_map[r][c];
                if (e == null || e.infected || e.vacinated) continue;

                if (caughtIt(r, c)) newlyInfected.add(e);
            }
        }

        for (Ember e : newlyInfected) {
            e.infected = true;
        }
    }

    private boolean caughtIt(int row, int col) {
        for (int r = row - 1; r <= row + 1; r++) {
            for (int c = col - 1; c <= col + 1; c++) {
                if (inside(r, c) && Human_map[r][c] != null && Human_map[r][c].infected && roll(infection_rate)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean inside(int r, int c) {
        return r >= 0 && r < height && c >= 0 && c < width;
    }

    private boolean roll(double percent) {
        return rnd.nextDouble() * 100 < percent;
    }
}