package AE2;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Main {
    // ======= Ajustes =======
    private static final String NOMBRES_FILE   = "nombres.txt";
    private static final String RUBRICA_FILE   = "rubrica.txt";
    private static final String RESPUESTAS_DIR = "respuestas";

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        boolean guardarPrimeraRespuesta = preguntarSi(sc,
                "¿Guardar también la primera respuesta s o n: ");

        try {
            
            List<String> lineasAlumnos = leerLineas(Paths.get(NOMBRES_FILE));
            if (lineasAlumnos.isEmpty()) {
                System.out.println("No hay alumnos AÑADELOS");
                return;
            }

            List<Integer> puntuaciones = new ArrayList<>();
            List<String>  titulosPreguntas = new ArrayList<>();
            List<List<String>> explicacionesPorPregunta = new ArrayList<>();
            cargarRubrica(Paths.get(RUBRICA_FILE), puntuaciones, titulosPreguntas, explicacionesPorPregunta);

            Files.createDirectories(Paths.get(RESPUESTAS_DIR));

           //Menu
            System.out.println("\nAlumnos disponibles:");
            for (int i = 0; i < lineasAlumnos.size(); i++) {
                String[] base = baseDeAlumno(lineasAlumnos.get(i));
                System.out.println((i + 1) + " " + String.join(" ", base));
            }
            System.out.println("0) Evaluar a TODOS en orden");

            int opcion = leerEntero(sc, "\nSelecciona un alumno por numero (o 0 para todos): ",
                    0, lineasAlumnos.size());

            if (opcion == 0) {
                for (int i = 0; i < lineasAlumnos.size(); i++) {
                    lineasAlumnos.set(i, evaluarYDevolverLinea(sc, lineasAlumnos.get(i), puntuaciones,
                            titulosPreguntas, explicacionesPorPregunta, guardarPrimeraRespuesta));
                }
            } else {
                int idx = opcion - 1;
                lineasAlumnos.set(idx, evaluarYDevolverLinea(sc, lineasAlumnos.get(idx), puntuaciones,
                        titulosPreguntas, explicacionesPorPregunta, guardarPrimeraRespuesta));
            }

            // 3) Escribir de vuelta nombres.txt
            escribirLineas(Paths.get(NOMBRES_FILE), lineasAlumnos);
            System.out.println("\n evaluación finalizada. Se ha actualizado " + NOMBRES_FILE + ".");

        } catch (IOException e) {
            System.err.println("Error de E/S: " + e.getMessage());
        } catch (IllegalArgumentException fre) {
            System.err.println("Error la forma de " + RUBRICA_FILE + ": " + fre.getMessage());
        } finally {
            sc.close();
        }
    }

  
    private static String evaluarYDevolverLinea(Scanner sc,
                                                String lineaAlumno,
            List<Integer> puntuaciones,
            List<String> titulosPreguntas,
            List<List<String>> explicacionesPorPregunta,
        boolean guardarPrimeraRespuesta) {
        String[] base = baseDeAlumno(lineaAlumno);
        String nombreCompleto = base[0] + " " + base[1] + " " + base[2];

        System.out.println("\n Evaluando a tal " + nombreCompleto + " \n");

        List<Integer> notas = new ArrayList<>();
        List<String> respuestas = new ArrayList<>();

        for (int i = 0; i < titulosPreguntas.size(); i++) {
            System.out.println("Pregunta " + (i + 1) + ": " + titulosPreguntas.get(i));
            System.out.println("Puntuaciones disponibles: " + puntuaciones);

            List<String> exps = explicacionesPorPregunta.get(i);
            for (int j = 0; j < puntuaciones.size(); j++) {
                String exp = (j < exps.size()) ? exps.get(j) : "sin esatr explicación";
                System.out.println("  - " + puntuaciones.get(j) + " → " + exp);
            }

            System.out.print("\nRespuesta libre opcional. Enter para saltar: ");
            String resp = sc.nextLine().trim();
            respuestas.add(resp);

            int nota = leerNotaValida(sc, puntuaciones, "Elige la nota para esta pregunta: ");
            notas.add(nota);
            System.out.println();
        }

        // Guardar todas las respuestas
        try {
            String fileSafe = (base[0] + "_" + base[1] + "_" + base[2])
                    .replaceAll("\\s+", "_")
                    .replaceAll("[^a-zA-Z0-9_\\-]", "");
            Path p = Paths.get(RESPUESTAS_DIR, fileSafe + ".txt");
            try (BufferedWriter bw = Files.newBufferedWriter(p)) {
                for (int i = 0; i < titulosPreguntas.size(); i++) {
                    bw.write("P" + (i + 1) + " (" + titulosPreguntas.get(i) + "): ");
                    bw.write(i < respuestas.size() && respuestas.get(i) != null ? respuestas.get(i) : "");
                    bw.newLine();
                }
            }
            System.out.println("💾 Respuestas guardadas en: " + p.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("⚠ No se pudo guardar el archivo de respuestas: " + e.getMessage());
        }

        // Nueva línea en nombres.txt
        StringBuilder sb = new StringBuilder();
        sb.append(base[0]).append(';').append(base[1]).append(';').append(base[2]);
        for (Integer n : notas) sb.append(';').append(n);
        if (guardarPrimeraRespuesta && !respuestas.isEmpty() && !respuestas.get(0).isEmpty()) {
            String r1 = respuestas.get(0).replace(';', ',');
            sb.append(';').append("R1=").append(r1);
        }
        return sb.toString();
    }

    private static String[] baseDeAlumno(String linea) {
        String[] parts = linea.split(";");
        if (parts.length < 3)
            throw new IllegalArgumentException("Cada línea de '" + NOMBRES_FILE + "' debe tener al menos 3 campos.");
        return new String[]{parts[0].trim(), parts[1].trim(), parts[2].trim()};
    }

    // ======= I/O =======
    private static List<String> leerLineas(Path path) throws IOException {
        if (!Files.exists(path)) return new ArrayList<>();
        return Files.readAllLines(path);
    }

    private static void escribirLineas(Path path, List<String> lineas) throws IOException {
        try (BufferedWriter bw = Files.newBufferedWriter(path)) {
            for (String l : lineas) {
                bw.write(l == null ? "" : l.trim());
                bw.newLine();
            }
        }
    }

    // ======= Cargar rúbrica =======
    private static void cargarRubrica(Path path,
                                      List<Integer> puntuaciones,
                                      List<String> titulos,
                                      List<List<String>> explicacionesPorPregunta) throws IOException {
        if (!Files.exists(path)) throw new FileNotFoundException("No existe '" + path + "'");
        List<String> lines = Files.readAllLines(path);
        if (lines.isEmpty()) throw new IllegalArgumentException("La rúbrica está vacía.");

        int idx = 0;
        String primera = lines.get(0).trim();
        String[] tokens = primera.split(";");
        boolean sonEnteros = true;

        for (String t : tokens) {
            try { puntuaciones.add(Integer.parseInt(t.trim())); }
            catch (NumberFormatException e) { sonEnteros = false; break; }
        }
        if (!sonEnteros) {
            puntuaciones.clear();
            puntuaciones.addAll(Arrays.asList(100, 66, 33, 0));
        } else idx = 1;

        for (; idx < lines.size(); idx++) {
            String l = lines.get(idx).trim();
            if (l.isEmpty()) continue;
            String[] parts = l.split(";");
            if (parts.length < 2)
                throw new IllegalArgumentException("Línea " + (idx + 1) + ": falta titulo y explicacion.");

            String titulo = parts[0].trim();
            List<String> exps = new ArrayList<>();
            for (int i = 1; i < parts.length; i++) exps.add(parts[i].trim());
            if (exps.size() != puntuaciones.size())
                throw new IllegalArgumentException("En " + titulo + " hay " + exps.size() +
                        " explicaciones  " + puntuaciones.size() + "pero  puntuaciones.");

            titulos.add(titulo);
            explicacionesPorPregunta.add(exps);
        }
        if (titulos.isEmpty()) throw new IllegalArgumentException("No se hicieron definidas las preguntas en la rubrica.");
    }

    // ======= Entrada segura =======
    private static int leerEntero(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String in = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(in);
                if (v < min || v > max) throw new NumberFormatException();
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Valor no vale. Debe estar entre " + min + " y " + max + ".");
            }
        }
    }

    private static int leerNotaValida(Scanner sc, List<Integer> validas, String prompt) {
        while (true) {
            System.out.print(prompt);
            String in = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(in);
                if (validas.contains(v)) return v;
            } catch (NumberFormatException ignored) {}
            System.out.println("NO bale nota");
        }
    }

    private static boolean preguntarSi(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String in = sc.nextLine().trim().toLowerCase();
            if (in.equals("s") || in.equals("si") || in.equals("sí")) return true;
            if (in.equals("n") || in.equals("no")) return false;
            System.out.println("Responde 's' o 'n'");
        }
    }
}
