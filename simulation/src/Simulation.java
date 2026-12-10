import java.util.Arrays;
import java.util.HashMap;
import java.util.Random;
import java.util.Scanner;

public class Simulation {
    //Temp
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        boolean simulation = true;
        int x,y;
        long population;
        double infection_rate,start_infected,start_vacinated;

        System.out.println("Gimmme map size 1");
        x = sc.nextInt();
        System.out.println("Gimme map size 2");
        y = sc.nextInt();

        System.out.println("Gimme population (0-" + (x*y) + ")");
        population = sc.nextLong();

        System.out.println("Gimme start infacted (%)");
        start_infected = sc.nextDouble();

        System.out.println("Gimme start vacniated (%)");
        start_vacinated = sc.nextDouble();

        //Virus
        //System.out.println("Gimme infection rate (%)");
        //infection_rate = sc.nextDouble();

        Map_Data md = new Map_Data(x,y,population,start_infected,start_vacinated);

        md.generateMap();

    }
}

class Map_Data {
    int width;
    int height;
    long population; //Just in case

    //Percentages
    double start_infected;
    double start_vacinated;

    Ember[][] Human_map;
    HashMap<Ember, int[]> emberHashMap = new HashMap<>();

    Random rnd = new Random();

    public Map_Data(int width, int height, long population, double start_infected, double start_vacinated) {
        this.width = width;
        this.height = height;
        this.population = population;
        this.start_infected = start_infected;
        this.start_vacinated = start_vacinated;
    }

    public void generateMap() {
        Human_map = new Ember[height][width];

        long temp = population;
        int turn = 1;

        while (temp != 0) {
            int x = rnd.nextInt(0,height);
            int y = rnd.nextInt(0,width);

            if (Human_map[x][y] == null) {
                boolean infected = start_infected % turn == 0;
                boolean vacinated = start_vacinated % turn == 0;
                Human_map[x][y] = new Ember(infected,vacinated, false);
                turn++;
                temp--;
            }
        }
    }


    public void showMap() {
        for (Ember[] embers : Human_map) {
            System.out.println(Arrays.toString(embers));
        }
    }

    //TODO: Implement (duh doy)
    public void nextTurn() {

    }

    private void GenerateHashmap() {
        for (int i = 0; i < Human_map.length; i++) {
            for (int j = 0; j < Human_map[i].length; j++) {
                if (Human_map[i][j] != null) {
                    emberHashMap.put(Human_map[i][j], new int[]{i,j});
                }
            }
        }
    }
}