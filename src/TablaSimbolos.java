import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla de Símbolos con pila de ámbitos anidados y registro histórico
 * para su impresión al finalizar el análisis semántico.
 */
public class TablaSimbolos {
    // Pila de ámbitos activos (el tope es el bloque más interno)
    private final Deque<Map<String, Simbolo>> ambitos = new ArrayDeque<>();
    private final Deque<String> nombresAmbitos = new ArrayDeque<>();
    // Guarda todos los símbolos que existieron para imprimir la tabla al final
    private final List<Simbolo> historial = new ArrayList<>();

    // Al iniciar se abre el ámbito global donde viven funciones y variables principales
    public TablaSimbolos() {
        entrarAmbito("global");
    }

    // Crea un nuevo ámbito al entrar a una función o bloque (SI, MIENTRAS, PARA)
    public void entrarAmbito(String nombre) {
        ambitos.push(new LinkedHashMap<>()); // LinkedHashMap mantiene el orden de inserción
        nombresAmbitos.push(nombre);
    }

    // Cierra el ámbito actual sin eliminar el ámbito global
    public void salirAmbito() {
        if (ambitos.size() > 1) { // Protege el ámbito global para que nunca quede vacío
            ambitos.pop();
            nombresAmbitos.pop();
        }
    }

    // Devuelve el nombre del bloque o función en la cima de la pila
    public String ambitoActual() {
        return nombresAmbitos.peek();
    }

    // Registra un símbolo en el ámbito actual; devuelve false si ya existe
    public boolean declarar(Simbolo simbolo) {
        Map<String, Simbolo> actual = ambitos.peek();
        // Si ya existe en el mismo bloque, es redeclaración inválida
        if (actual == null || actual.containsKey(simbolo.nombre)) {
            return false;
        }
        // Regla estilo Java: no se permite sombrear variables/parámetros de bloques contenedores
        if (!"FUNCION".equals(simbolo.categoria)) {
            Simbolo existente = buscar(simbolo.nombre);
            if (existente != null && !"FUNCION".equals(existente.categoria)) {
                return false;
            }
        }
        actual.put(simbolo.nombre, simbolo); // Se guarda en el ámbito activo
        historial.add(simbolo);              // Se guarda también para imprimirlo al final
        return true;
    }

    // Busca desde el ámbito más interno hacia afuera hasta llegar al global
    public Simbolo buscar(String nombre) {
        for (Map<String, Simbolo> ambito : ambitos) {
            if (ambito.containsKey(nombre)) {
                return ambito.get(nombre);
            }
        }
        return null; // No se encontró en ningún ámbito visible
    }

    // Devuelve la lista completa de símbolos declarados durante todo el análisis
    public List<Simbolo> obtenerHistorial() {
        return historial;
    }

    // Imprime la tabla de símbolos formateada en consola (Fase 3)
    public void imprimirTabla() {
        System.out.printf("%-20s | %-10s | %-12s | %-15s | %-6s%n",
                          "IDENTIFICADOR", "TIPO", "CATEGORÍA", "ÁMBITO", "LÍNEA");
        System.out.println("--------------------------------------------------------------------------");
        for (Simbolo s : historial) {
            String tipoMostrar = "FUNCION".equals(s.categoria)
                                 ? s.tipo + "(" + String.join(", ", s.parametrosTipos) + ")"
                                 : s.tipo;
            System.out.printf("%-20s | %-10s | %-12s | %-15s | %-6d%n",
                              s.nombre, tipoMostrar, s.categoria, s.ambito, s.linea);
        }
    }
}
