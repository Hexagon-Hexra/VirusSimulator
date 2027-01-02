# Backend

A backend egy webszerver, amely vírusszimulációkat hoz létre, körönként futtatja őket, és MySQL-ben menti el őket.

## Végpontok

Minden végpont a `/api/simulations` címmel kezdődik.

| Metódus | Útvonal | Mit csinál |
|---|---|---|
| GET | `/` | Kilistázza az összes szimulációt az azonosítójával, nevével és körével |
| POST | `/` | Létrehoz egy új szimulációt |
| GET | `/{id}` | Visszaad egy szimulációt |
| POST | `/{id}/step?turns=N` | Lefuttat N kört (1–1000, alapból 1), és visszaadja a szimulációt |
| GET | `/{id}/turns` | Minden körhöz visszaadja az egészségesek, fertőzöttek és oltottak számát |
| DELETE | `/{id}` | Törli a szimulációt és a köreit |

### Szimuláció létrehozása

A POST kérés törzse:

```json
{
  "name": "Teszt",
  "width": 10,
  "height": 5,
  "population": 30,
  "startInfected": 10,
  "startVacinated": 20,
  "infectionRate": 30
}
```

- A `width` és a `height` 1 és 1000 között lehet.
- A `population` nem lehet negatív. Ha nagyobb, mint `width * height`, a rács egyszerűen megtelik.
- A `startInfected`, a `startVacinated` és az `infectionRate` 0 és 100 közötti százalék.
- A `startInfected + startVacinated` nem lehet több 100-nál.
- Ha a `name` üres, a név "Simulation" lesz.

### Egy szimuláció

```json
{
  "id": 1,
  "name": "Teszt",
  "turn": 5,
  "healthy": 4,
  "infected": 20,
  "vaccinated": 6,
  "finished": false,
  "grid": ["..II.VIIHH", "I.I..I.VV.", ".V.III.HI.", ".IV.II.IV.", "HII..III.."]
}
```

A `grid` minden szövege egy sor. A `H` egészséges, az `I` fertőzött, a `V` oltott embert jelent, a `.` pedig üres mezőt.

A `finished` akkor igaz, ha már senki sem fertőzött, vagy senki sem egészséges. Ezután a léptetés már nem futtat több kört.

### Hibák

Hibás bemenetre `400`, nem létező szimulációra `404` a válasz. A válasz törzse mindkét esetben egy sima szöveges üzenet.

## Egy kör

1. Minden ember 50% eséllyel átlép egy szabad szomszédos mezőre. Mind a 8 irányba léphet.
2. Minden fertőzött szomszéd `infectionRate`% eséllyel megfertőzhet egy egészséges embert. Az oltott emberek soha nem fertőződnek meg.

## Adatbázis

| Tábla | Oszlopok |
|---|---|
| `simulations` | id, name, infection_rate, turn, grid |
| `turns` | sim_id, turn, healthy, infected, vaccinated |

A rács szövegként van elmentve, soronként egy sorban. A szerver semmit sem tart a memóriában. Minden kérés betölti a szimulációt az adatbázisból, léptetés után pedig visszamenti.
