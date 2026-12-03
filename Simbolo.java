import java.util.ArrayList;
import java.util.List;

/**
 * Entrada de la Tabla de Símbolos (puede ser variable, parámetro o función).
 */
public class Simbolo {
    public String nombre;
    public String tipo;          // ENTERO, DECIMAL, CADENA, BOOLEANO o VACIO (funciones)
    public String categoria;     // VARIABLE, PARAMETRO o FUNCION
    public String ambito;        // Nombre del ámbito donde se declaró
    public int linea;            // Línea del código fuente donde aparece
    public boolean inicializada; // Para detectar uso antes de asignar valor
    public List<String> parametrosTipos; // Tipos de parámetros (solo si es FUNCION)

    // Inicializa la entrada del símbolo con sus datos básicos
    public Simbolo(String nombre, String tipo, String categoria, String ambito, int linea, boolean inicializada) {
        this.nombre = nombre;
        this.tipo = tipo;
        this.categoria = categoria;
        this.ambito = ambito;
        this.linea = linea;
        this.inicializada = inicializada;
        this.parametrosTipos = new ArrayList<>(); // Lista vacía por defecto para no manejar nulos
    }
}
