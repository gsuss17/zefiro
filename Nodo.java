import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Nodo del Árbol de Sintaxis Abstracta (AST).
 * Cada nodo guarda su etiqueta gramatical, lexema (si aplica), posición y sus hijos.
 */
public class Nodo {
    public String etiqueta;
    public String valor;
    public int linea;
    public int columna;
    public List<Nodo> hijos;
    public int id; // Identificador (ID) único para que Graphviz no mezcle nodos con igual texto
    private static int contadorId = 0;

    // Reinicia el contador de identificadores (ID) antes de analizar otro archivo
    public static void resetearContador() {
        contadorId = 0;
    }

    public Nodo(String etiqueta) {
        this(etiqueta, "", 0, 0);
    }

    public Nodo(String etiqueta, String valor) {
        this(etiqueta, valor, 0, 0);
    }

    public Nodo(String etiqueta, int linea, int columna) {
        this(etiqueta, "", linea, columna);
    }

    // Constructor base: evita valores nulos y asigna un ID único autoincremental
    public Nodo(String etiqueta, String valor, int linea, int columna) {
        this.etiqueta = (etiqueta != null) ? etiqueta : "NODO";
        this.valor = (valor != null) ? valor : "";
        this.linea = linea;
        this.columna = columna;
        this.hijos = new ArrayList<>();
        this.id = ++contadorId;
    }

    // Agrega un subnodo hijo al AST ignorando referencias nulas
    public void agregarHijo(Nodo hijo) {
        if (hijo != null) {
            this.hijos.add(hijo);
        }
    }

    // Busca el primer hijo directo con esa etiqueta (útil para extraer partes fijas de una regla)
    public Nodo buscarHijo(String etiqueta) {
        for (Nodo h : hijos) {
            if (etiqueta.equals(h.etiqueta)) return h;
        }
        return null;
    }

    // Devuelve todos los hijos directos con esa etiqueta (ej. varias SENTENCIA o LISTAS en SI/SINO)
    public List<Nodo> buscarHijos(String etiqueta) {
        List<Nodo> encontrados = new ArrayList<>();
        for (Nodo h : hijos) {
            if (etiqueta.equals(h.etiqueta)) {
                encontrados.add(h);
            }
        }
        return encontrados;
    }

    // =========================================================================
    // 1. EXPORTACIÓN A GRAPHVIZ (FORMATO DE GRAFOS DOT) CON UTF-8 Y ORDEN ESTRICTO
    // =========================================================================
    // Genera el archivo .dot completo que luego Graphviz convierte en imagen (PNG/SVG)
    public void exportarDot(String rutaArchivo) throws IOException {
        // Se escribe en Formato de Transformación Unicode de 8 bits (UTF-8) para soportar acentos
        try (PrintWriter out = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(rutaArchivo), StandardCharsets.UTF_8))) {
            out.println("digraph AST {");
            out.println("    rankdir=TB;");     // Dibuja el árbol de arriba hacia abajo (Top-Bottom)
            out.println("    ordering=out;");   // Mantiene el orden exacto de hijos de izquierda a derecha
            out.println("    node [shape=box, style=\"rounded,filled\", fillcolor=\"#EBF5FB\", fontname=\"Consolas\", fontsize=11, color=\"#2874A6\"];");
            out.println("    edge [color=\"#566573\", arrowsize=0.7];");
            generarNodosDot(out);
            out.println("}");
        }
    }

    // Recorre el árbol en preorden escribiendo cada nodo y sus aristas al archivo .dot
    private void generarNodosDot(PrintWriter out) {
        String textoMostrar = sanitizarTextoDot(etiqueta);
        if (!valor.isEmpty()) {
            textoMostrar += "\\n(" + sanitizarTextoDot(valor) + ")"; // Muestra el lexema debajo de la etiqueta
        }

        // Las hojas llevan tono amarillo y los nodos internos tono azul para distinguirlos rápido
        String colorRelleno = !hijos.isEmpty() ? "#EBF5FB" : "#FEF9E7";
        String colorBorde   = !hijos.isEmpty() ? "#2874A6" : "#B7950B";

        out.printf("    n%d [label=\"%s\", fillcolor=\"%s\", color=\"%s\"];%n",
                   this.id, textoMostrar, colorRelleno, colorBorde);

        // Llama recursivamente a cada hijo y dibuja la flecha padre -> hijo
        for (Nodo hijo : hijos) {
            if (hijo != null) {
                hijo.generarNodosDot(out);
                out.printf("    n%d -> n%d;%n", this.id, hijo.id);
            }
        }
    }

    // Escapa comillas, saltos y barras para que Graphviz no rompa la sintaxis del .dot
    private String sanitizarTextoDot(String entrada) {
        if (entrada == null) return "";
        return entrada.replace("\\", "\\\\")
                      .replace("\"", "\\\"")
                      .replace("\r", "")
                      .replace("\n", "\\n")
                      .replace("\t", "\\t");
    }

    // =========================================================================
    // 2. IMPRESIÓN EN CONSOLA (ASCII)
    // =========================================================================
    // Dibuja el árbol en consola con ramas ├── y └── para inspección rápida
    public void imprimirConsola(String prefijo, boolean esUltimo) {
        String textoMostrar = etiqueta + (valor.isEmpty() ? "" : ": " + valor);
        System.out.println(prefijo + (esUltimo ? "└── " : "├── ") + textoMostrar);
        for (int i = 0; i < hijos.size(); i++) {
            if (hijos.get(i) != null) {
                hijos.get(i).imprimirConsola(prefijo + (esUltimo ? "    " : "│   "), i == hijos.size() - 1);
            }
        }
    }
}